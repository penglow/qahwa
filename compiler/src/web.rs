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
use crate::{File, Outcome, compile_with, library};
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
/// The unpacked library, which stays for all compilations, and where the memory after it starts.
static mut LIBRARY: &[u8] = &[];
static mut START: usize = 0;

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
            LIBRARY = library().leak();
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
    let data = crate::stored::open(unsafe { LIBRARY });
    let status = match compile_with(&files, main, files.len(), data, false, done) {
        Outcome::Module(module) => {
            out = module;
            0u32
        }
        Outcome::Wrong(errors) => {
            for d in errors {
                line(&mut out, d.file, d.line, d.column, ["compiler.err.", d.error.key(data.keys)], "")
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
