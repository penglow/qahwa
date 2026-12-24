//! Trusted host ABI for the experiment. Node owns the input buffer between calls.
use crate::alloc::alloc::{alloc_zeroed, Layout};
use crate::{bench, lex::PAD};

#[link(wasm_import_module = "bench")]
unsafe extern "C" {
    fn now() -> f64;
}

static mut REPORT: bench::Report = [0.0; bench::FIELDS];

#[unsafe(no_mangle)]
extern "C" fn reserve(len: usize) -> *mut u8 {
    let layout = Layout::array::<u8>(len + PAD).unwrap();
    // Node writes exactly len bytes and leaves the padding zeroed.
    unsafe { alloc_zeroed(layout) }
}

#[unsafe(no_mangle)]
extern "C" fn run(src: *const u8, len: usize, variant: u32) -> *const bench::Report {
    #[cfg(not(feature = "dlmalloc"))]
    let mark = crate::bump::mark();
    // The trusted host passes a live allocation made by reserve.
    let input = unsafe { core::slice::from_raw_parts(src, len + PAD) };
    let result = bench::run(input, len, variant, || unsafe { now() });
    #[cfg(not(feature = "dlmalloc"))]
    crate::bump::reset(mark);
    // There is one guest thread. The host reads REPORT before calling run again.
    unsafe { REPORT = result };
    &raw const REPORT
}

/// Size measurement only. Returns pointer and length of a leaked message.
#[cfg(feature = "fmt")]
#[unsafe(no_mangle)]
extern "C" fn diagnose(code: u8, line: u32, column: u32) -> u64 {
    let s = crate::alloc::format!("Main.java:{line}:{column}: error {code:>3}").leak();
    ((s.as_ptr() as u64) << 32) | s.len() as u64
}
