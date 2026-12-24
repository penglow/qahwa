//! A bump allocator: take memory from the end, never give it back, forget everything at once.
//! It is the only `unsafe` the compiler itself would need, because Rust's allocator interface is unsafe.
use core::alloc::{GlobalAlloc, Layout};

pub struct Bump;
static mut NEXT: usize = 0;
static mut END: usize = 0;
/// The most recent block, which can grow or be freed in place.
static mut LAST: usize = 0;

#[cfg(target_arch = "wasm32")]
unsafe extern "C" {
    static __heap_base: u8;
}

// This allocator is only built for the single-threaded Wasm experiment.
unsafe impl GlobalAlloc for Bump {
    #[inline]
    unsafe fn alloc(&self, l: Layout) -> *mut u8 {
        unsafe {
            if NEXT == 0 {
                init()
            }
            let p = (NEXT + l.align() - 1) & !(l.align() - 1);
            let e = p + l.size();
            if e > END && !more(e) {
                return core::ptr::null_mut();
            }
            NEXT = e;
            LAST = p;
            p as *mut u8
        }
    }
    #[inline]
    unsafe fn dealloc(&self, p: *mut u8, _: Layout) {
        unsafe {
            if p as usize == LAST {
                NEXT = LAST
            }
        }
    }
    #[inline]
    unsafe fn realloc(&self, p: *mut u8, l: Layout, n: usize) -> *mut u8 {
        unsafe {
            if p as usize == LAST && LAST + n <= END {
                NEXT = LAST + n;
                return p;
            }
            let q = self.alloc(Layout::from_size_align_unchecked(n, l.align()));
            if !q.is_null() {
                core::ptr::copy_nonoverlapping(p, q, l.size().min(n))
            }
            q
        }
    }
}
#[cold]
#[inline(never)]
#[cfg(target_arch = "wasm32")]
unsafe fn more(e: usize) -> bool {
    unsafe {
        let pages = ((e - END) >> 16) + 16;
        if core::arch::wasm32::memory_grow(0, pages) == usize::MAX {
            return false;
        }
        END += pages << 16;
        true
    }
}
#[cold]
#[inline(never)]
unsafe fn init() {
    unsafe {
        NEXT = &raw const __heap_base as usize;
        END = core::arch::wasm32::memory_size(0) << 16;
    }
}
/// Everything allocated after `mark` is forgotten.
pub fn mark() -> usize {
    unsafe { NEXT }
}
pub fn reset(m: usize) {
    unsafe {
        NEXT = m;
        LAST = 0;
    }
}
