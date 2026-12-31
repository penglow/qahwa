//! The compiler as a WebAssembly module. It imports nothing and has two exports:
//!
//! - `alloc(len)` forgets the compilation before and returns the address for `len` bytes of input: the
//!   length of the name of the class to start and that name, empty for the first with a `main`, and then for each
//!   file the length of its name, the length of its text, the name and the text.
//! - `compile(address, len)` returns the address of the result: a status, a length, and that many bytes.
//!   With status 0 they are the module. Otherwise they are lines of text, one for each error: file index,
//!   line, column, key and message, with a tab between them. Status 1 means that the program is wrong, and 2
//!   that Qahwa cannot compile it yet. With status 3 the program is right, but `java` could not start it and would
//!   print these bytes.
//!
//! Numbers are 32 bits, little-endian. The file `host/compiler.mjs` is the other side of this.
//!
//! This is the only file with `unsafe`. Rust's interface for allocators is unsafe, and so is reading bytes
//! that something outside Rust has written. The module has one thread, so nothing here can race.
use crate::{File, Outcome, compile_with, packed_library};
use alloc::vec::Vec;
use core::alloc::{GlobalAlloc, Layout};
use core::arch::wasm32::{memory_grow, memory_size, unreachable};
use core::ptr::{copy_nonoverlapping, null_mut};

/// Takes memory from the end and gives it all back at once, when the next compilation starts. Only the
/// newest block can grow in place or be freed.
struct Bump;
#[global_allocator]
static HEAP: Bump = Bump;
static mut NEXT: usize = 0;
static mut END: usize = 0;
static mut NEWEST: usize = 0;
/// The unpacked library blocks live in one initialized, fixed buffer divided into disjoint block ranges.
/// A slice into a range is only created after that range has been completely unpacked, and is never mutated again.
static mut IMAGE: *mut u8 = null_mut();
static mut IMAGE_LEN: usize = 0;
static mut START: usize = 0;
/// Bitmask of blocks already unpacked: prefix, hot members, cold members, JDK names, identifiers, keys.
static mut FILLED: u8 = 0;
/// Returns an immutable slice over a range that is already completely filled and will never be mutated again.
fn filled_slice(start: usize, len: usize) -> &'static [u8] {
    unsafe { core::slice::from_raw_parts(IMAGE.add(start), len) }
}
/// Fills one disjoint block range. Only already-filled prior bytes are borrowed as `dict`, and only the
/// unfilled range `[start..start + len]` is borrowed mutably as `dst`. The module has one thread, so nothing races.
#[inline(never)]
fn fill(part: usize) {
    unsafe {
        if FILLED & (1 << part) != 0 {
            return;
        }
        let packed = packed_library();
        let Some((start, len)) = crate::packed::block_bounds(packed, part) else {
            return;
        };
        let end = match start.checked_add(len) {
            Some(end) if end <= IMAGE_LEN => end,
            _ => return,
        };
        let prefix_end = crate::packed::prefix_end(packed);
        let hot_end = prefix_end.saturating_add(crate::packed::hot_len(packed));
        let dict_len = match part {
            crate::packed::HOT if prefix_end <= start && (FILLED & (1 << crate::packed::PREFIX)) != 0 => prefix_end,
            crate::packed::COLD if hot_end <= start && (FILLED & (1 << crate::packed::HOT)) != 0 => hot_end,
            _ => 0,
        };
        let dict = core::slice::from_raw_parts(IMAGE, dict_len);
        let dst = core::slice::from_raw_parts_mut(IMAGE.add(start), end - start);
        crate::packed::unpack_block(packed, dict, dst, part);
        FILLED |= 1 << part
    }
}
fn start_library() {
    unsafe {
        let packed = packed_library();
        IMAGE_LEN = crate::packed::image_len(packed);
        let image = alloc::vec![0u8; IMAGE_LEN];
        IMAGE = image.leak().as_mut_ptr();
        FILLED = 0;
        fill(crate::packed::PREFIX)
    }
}
/// Returns the immutable slice containing only the completed prefix of the library.
fn prefix_data() -> crate::Data {
    let packed = packed_library();
    let head = crate::stored::HEAD;
    let prefix_end = crate::packed::prefix_end(packed);
    let len = prefix_end.saturating_sub(head);
    crate::Data {
        all: filled_slice(head, len),
        jdk: &[],
        identifiers: &[],
        keys: &[],
    }
}
/// Unpacks the members of the class at `at` (relative to `stored::HEAD`) and returns an immutable slice
/// covering the prefix plus all unpacked member blocks.
pub fn need_members(at: usize) -> &'static [u8] {
    let packed = packed_library();
    let head = crate::stored::HEAD;
    let prefix_end = crate::packed::prefix_end(packed);
    let hot_len = crate::packed::hot_len(packed);
    let hot_end = prefix_end.saturating_add(hot_len);
    let hot = head.saturating_add(at) < hot_end;
    fill(crate::packed::HOT);
    if !hot {
        fill(crate::packed::COLD)
    }
    let end = if unsafe { FILLED } & (1 << crate::packed::COLD) != 0 {
        crate::packed::block_bounds(packed, crate::packed::COLD).map_or(hot_end, |(s, l)| s.saturating_add(l))
    } else {
        hot_end
    };
    filled_slice(head, end.saturating_sub(head))
}
/// Unpacks the JDK names, the identifier table or the error keys on first use, and returns that block's slice.
pub fn need_part(part: usize) -> &'static [u8] {
    fill(part);
    match crate::packed::block_bounds(packed_library(), part) {
        Some((start, len)) => filled_slice(start, len),
        None => &[],
    }
}

unsafe extern "C" {
    /// The linker puts this after the stack and the constants.
    static __heap_base: u8;
}

unsafe impl GlobalAlloc for Bump {
    unsafe fn alloc(&self, l: Layout) -> *mut u8 {
        unsafe {
            let start = (NEXT + l.align() - 1) & !(l.align() - 1);
            // Sizes stay under 2 GB, so this can pass 4 GB only when the memory is nearly full.
            let Some(end) = start.checked_add(l.size()) else {
                return null_mut();
            };
            if end > END && !more(end) {
                return null_mut();
            }
            NEXT = end;
            NEWEST = start;
            start as *mut u8
        }
    }
    unsafe fn dealloc(&self, p: *mut u8, _: Layout) {
        unsafe {
            if p as usize == NEWEST {
                NEXT = NEWEST
            }
        }
    }
    unsafe fn realloc(&self, p: *mut u8, l: Layout, size: usize) -> *mut u8 {
        unsafe {
            if p as usize == NEWEST && size <= END - NEWEST {
                NEXT = NEWEST + size;
                return p;
            }
            let q = self.alloc(Layout::from_size_align_unchecked(size, l.align()));
            if !q.is_null() {
                copy_nonoverlapping(p, q, l.size().min(size))
            }
            q
        }
    }
}
#[cold]
#[inline(never)]
unsafe fn more(end: usize) -> bool {
    unsafe {
        let pages = ((end - END) >> 16) + 16;
        let grown = memory_grow(0, pages) != usize::MAX;
        if grown {
            END += pages << 16
        }
        grown
    }
}

#[panic_handler]
fn panic(_: &core::panic::PanicInfo) -> ! {
    unreachable()
}

/// Only for measurements: the feature `clock` adds this one import.
#[cfg(feature = "clock")]
fn done(pass: &'static str) {
    #[link(wasm_import_module = "clock")]
    unsafe extern "C" {
        safe fn done(name: *const u8, len: usize);
    }
    done(pass.as_ptr(), pass.len())
}
#[cfg(not(feature = "clock"))]
fn done(_: &'static str) {}

#[unsafe(no_mangle)]
extern "C" fn alloc(len: usize) -> *mut u8 {
    unsafe {
        END = memory_size(0) << 16;
        NEWEST = 0;
        if START == 0 {
            NEXT = &raw const __heap_base as usize;
            start_library();
            START = NEXT
        }
        NEXT = START
    }
    Vec::with_capacity(len).leak().as_mut_ptr()
}

#[unsafe(export_name = "compile")]
extern "C" fn compile_files(input: *const u8, len: usize) -> *const u8 {
    let mut rest = unsafe { core::slice::from_raw_parts(input, len) };
    let mut main: &[u8] = b"";
    if let Some((size, tail)) = rest.split_first_chunk::<4>() {
        (main, rest) = tail.split_at(u32::from_le_bytes(*size) as usize)
    }
    let mut files = Vec::new();
    while let Some((head, tail)) = rest.split_first_chunk::<8>() {
        let [a, b, c, d, e, f, g, h] = *head;
        let (name, text) = tail.split_at(u32::from_le_bytes([a, b, c, d]) as usize);
        let (text, tail) = text.split_at(u32::from_le_bytes([e, f, g, h]) as usize);
        files.push(File { name, text });
        rest = tail;
    }
    let mut out = Vec::new();
    let data = prefix_data();
    let status = match compile_with(&files, main, files.len(), data, false, done) {
        Outcome::Module(module) => {
            out = module;
            0u32
        }
        Outcome::Wrong(errors) => {
            let keys = need_part(crate::packed::KEYS);
            for d in errors {
                line(&mut out, d.file, d.line, d.column, ["compiler.err.", d.error.key(keys)], "")
            }
            1
        }
        Outcome::Unsupported(what, file, at, column) => {
            line(&mut out, file, at, column, ["qahwa.", "unsupported"], what);
            2
        }
        Outcome::CannotStart(text) => {
            out = text;
            3
        }
    };
    let mut result = Vec::with_capacity(8 + out.len());
    result.extend_from_slice(&status.to_le_bytes());
    result.extend_from_slice(&(out.len() as u32).to_le_bytes());
    result.extend_from_slice(&out);
    result.leak().as_ptr()
}

fn line(out: &mut Vec<u8>, file: usize, line: u32, column: u32, key: [&str; 2], message: &str) {
    for n in [file as u32, line, column] {
        let mut unit = 1;
        while n / unit > 9 {
            unit *= 10
        }
        while unit > 0 {
            out.push(b'0' + (n / unit % 10) as u8);
            unit /= 10
        }
        out.push(b'\t')
    }
    for part in [key[0], key[1], "\t", message, "\n"] {
        out.extend(part.as_bytes())
    }
}
