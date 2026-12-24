//! Three ways to find the end of a run of identifier characters, blanks, comments and strings.
//! 1. `Table`: one byte at a time, class looked up in a 256-byte table.
//! 2. `Simd`: 16 bytes at a time, at each run.
//! 3. `Bitmap`: classify the whole file first into bit masks (as simdjson does), then count bits.
use crate::at;
use crate::alloc::vec::Vec;

pub const ID: u8 = 1; // letter, digit, _, $, or part of a non-ASCII character
pub const WS: u8 = 2; // blank or line end
pub const DIGIT: u8 = 4;
pub const STR: u8 = 8; // may end a run inside a string: " \ and line ends (also ' for char literals)
pub const COM: u8 = 16; // may end a run inside a comment: * \ and line ends

pub static CLASS: [u8; 256] = {
    let mut t = [0u8; 256];
    let mut i = 0;
    while i < 256 {
        let b = i as u8;
        if b.is_ascii_alphanumeric() || b == b'_' || b == b'$' || b >= 0x80 {
            t[i] |= ID
        }
        if b.is_ascii_digit() {
            t[i] |= DIGIT
        }
        if b == b' ' || b == b'\t' || b == b'\n' || b == b'\r' || b == 12 {
            t[i] |= WS
        }
        if b == b'"' || b == b'\'' || b == b'\\' || b == b'\n' || b == b'\r' || b == 0 {
            t[i] |= STR
        }
        if b == b'*' || b == b'\\' || b == b'\n' || b == b'\r' || b == 0 {
            t[i] |= COM
        }
        i += 1;
    }
    t
};
#[inline(always)]
pub fn class(b: u8) -> u8 {
    CLASS[b as usize]
}

pub trait Scan {
    fn new(src: &[u8]) -> Self;
    fn ident(&self, src: &[u8], p: usize) -> usize;
    fn blank(&self, src: &[u8], p: usize) -> usize;
    fn string(&self, src: &[u8], p: usize) -> usize;
    fn comment(&self, src: &[u8], p: usize) -> usize;
}

pub struct Table;
impl Scan for Table {
    fn new(_: &[u8]) -> Self {
        Table
    }
    #[inline(always)]
    fn ident(&self, src: &[u8], mut p: usize) -> usize {
        while class(at(src, p)) & ID != 0 {
            p += 1
        }
        p
    }
    #[inline(always)]
    fn blank(&self, src: &[u8], mut p: usize) -> usize {
        while class(at(src, p)) & WS != 0 {
            p += 1
        }
        p
    }
    #[inline(always)]
    fn string(&self, src: &[u8], mut p: usize) -> usize {
        while class(at(src, p)) & STR == 0 {
            p += 1
        }
        p
    }
    #[inline(always)]
    fn comment(&self, src: &[u8], mut p: usize) -> usize {
        while class(at(src, p)) & COM == 0 {
            p += 1
        }
        p
    }
}

#[cfg(all(feature = "simd", any(target_arch = "aarch64", target_feature = "simd128")))]
pub use vector::{Bitmap, Simd};
#[cfg(all(feature = "simd", any(target_arch = "aarch64", target_feature = "simd128")))]
mod vector {
    use super::*;
    #[cfg(target_arch = "wasm32")]
    mod v {
        use core::arch::wasm32::*;
        pub type V = v128;
        /// The caller guarantees 16 readable bytes at `p`.
        #[inline(always)]
        pub fn load(s: &[u8; 16]) -> V {
            // Sound: the reference covers 16 bytes; v128_load has no alignment requirement.
            unsafe { v128_load(s.as_ptr() as *const v128) }
        }
        #[inline(always)]
        pub fn splat(b: u8) -> V {
            u8x16_splat(b)
        }
        #[inline(always)]
        pub fn eq(a: V, b: V) -> V {
            u8x16_eq(a, b)
        }
        #[inline(always)]
        pub fn lt(a: V, b: V) -> V {
            u8x16_lt(a, b)
        }
        #[inline(always)]
        pub fn sub(a: V, b: V) -> V {
            u8x16_sub(a, b)
        }
        #[inline(always)]
        pub fn or(a: V, b: V) -> V {
            v128_or(a, b)
        }
        #[inline(always)]
        pub fn mask(a: V) -> u32 {
            u8x16_bitmask(a) as u32
        }
        /// Index of the first zero lane, 16 if none.
        #[inline(always)]
        pub fn first_clear(a: V) -> usize {
            (!mask(a)).trailing_zeros() as usize
        }
    }
    #[cfg(target_arch = "aarch64")]
    mod v {
        // NEON is part of the base aarch64 target, so these intrinsics are always available.
        use core::arch::aarch64::*;
        pub type V = uint8x16_t;
        #[inline(always)]
        pub fn load(s: &[u8; 16]) -> V {
            unsafe { vld1q_u8(s.as_ptr()) }
        }
        #[inline(always)]
        pub fn splat(b: u8) -> V {
            unsafe { vdupq_n_u8(b) }
        }
        #[inline(always)]
        pub fn eq(a: V, b: V) -> V {
            unsafe { vceqq_u8(a, b) }
        }
        #[inline(always)]
        pub fn lt(a: V, b: V) -> V {
            unsafe { vcltq_u8(a, b) }
        }
        #[inline(always)]
        pub fn sub(a: V, b: V) -> V {
            unsafe { vsubq_u8(a, b) }
        }
        #[inline(always)]
        pub fn or(a: V, b: V) -> V {
            unsafe { vorrq_u8(a, b) }
        }
        #[inline(always)]
        pub fn mask(a: V) -> u32 {
            unsafe {
                const W: [u8; 16] = [1, 2, 4, 8, 16, 32, 64, 128, 1, 2, 4, 8, 16, 32, 64, 128];
                let m = vandq_u8(a, vld1q_u8(W.as_ptr()));
                vaddv_u8(vget_low_u8(m)) as u32 | (vaddv_u8(vget_high_u8(m)) as u32) << 8
            }
        }
        #[inline(always)]
        pub fn first_clear(a: V) -> usize {
            unsafe {
                // Narrow to four bits per lane, the usual NEON replacement for movemask.
                let n = vshrn_n_u16::<4>(vreinterpretq_u16_u8(a));
                ((!vget_lane_u64::<0>(vreinterpret_u64_u8(n))).trailing_zeros() / 4) as usize
            }
        }
    }
    use v::*;

    #[inline(always)]
    fn block(src: &[u8], p: usize) -> &[u8; 16] {
        static ZERO: [u8; 16] = [0; 16];
        src.get(p..).and_then(|s| s.first_chunk::<16>()).unwrap_or(&ZERO)
    }
    #[inline(always)]
    fn is_ident(x: V) -> V {
        let letter = lt(sub(or(x, splat(32)), splat(b'a')), splat(26));
        let digit = lt(sub(x, splat(b'0')), splat(10));
        let other = or(eq(x, splat(b'_')), eq(x, splat(b'$')));
        let high = lt(splat(127), x);
        or(or(letter, digit), or(other, high))
    }
    #[inline(always)]
    fn is_blank(x: V) -> V {
        // 9 tab, 10 LF, 12 FF, 13 CR; 11 is not Java white space, and the lexer reports it.
        or(eq(x, splat(b' ')), or(lt(sub(x, splat(9)), splat(2)), lt(sub(x, splat(12)), splat(2))))
    }
    #[inline(always)]
    fn is_line_or_escape(x: V) -> V {
        or(or(eq(x, splat(b'\\')), eq(x, splat(b'\n'))), or(eq(x, splat(b'\r')), eq(x, splat(0))))
    }
    #[inline(always)]
    fn is_str(x: V) -> V {
        or(is_line_or_escape(x), or(eq(x, splat(b'"')), eq(x, splat(b'\''))))
    }
    #[inline(always)]
    fn is_com(x: V) -> V {
        or(is_line_or_escape(x), eq(x, splat(b'*')))
    }

    pub struct Simd;
    macro_rules! run {
        ($src:ident, $p:ident, |$x:ident| $e:expr) => {
            loop {
                let $x = load(block($src, $p));
                let n = first_clear($e);
                $p += n;
                if n < 16 {
                    return $p;
                }
            }
        };
    }
    #[inline(always)]
    fn not(a: V) -> V {
        eq(a, splat(0))
    }
    impl Scan for Simd {
        fn new(_: &[u8]) -> Self {
            Simd
        }
        #[inline(always)]
        fn ident(&self, src: &[u8], mut p: usize) -> usize {
            run!(src, p, |x| is_ident(x))
        }
        #[inline(always)]
        fn blank(&self, src: &[u8], mut p: usize) -> usize {
            run!(src, p, |x| is_blank(x))
        }
        #[inline(always)]
        fn string(&self, src: &[u8], mut p: usize) -> usize {
            run!(src, p, |x| not(is_str(x)))
        }
        #[inline(always)]
        fn comment(&self, src: &[u8], mut p: usize) -> usize {
            run!(src, p, |x| not(is_com(x)))
        }
    }

    pub struct Bitmap {
        m: Vec<[u64; 4]>,
    }
    impl Scan for Bitmap {
        fn new(src: &[u8]) -> Self {
            let mut m = Vec::with_capacity(src.len() / 64 + 2);
            let mut p = 0;
            while p < src.len() {
                let mut r = [0u64; 4];
                let mut k = 0;
                while k < 64 {
                    let x = load(block(src, p + k));
                    r[0] |= (mask(is_ident(x)) as u64) << k;
                    r[1] |= (mask(is_blank(x)) as u64) << k;
                    r[2] |= (mask(is_str(x)) as u64) << k;
                    r[3] |= (mask(is_com(x)) as u64) << k;
                    k += 16;
                }
                m.push(r);
                p += 64;
            }
            Bitmap { m }
        }
        #[inline(always)]
        fn ident(&self, _: &[u8], p: usize) -> usize {
            self.end::<0, true>(p)
        }
        #[inline(always)]
        fn blank(&self, _: &[u8], p: usize) -> usize {
            self.end::<1, true>(p)
        }
        #[inline(always)]
        fn string(&self, _: &[u8], p: usize) -> usize {
            self.end::<2, false>(p)
        }
        #[inline(always)]
        fn comment(&self, _: &[u8], p: usize) -> usize {
            self.end::<3, false>(p)
        }
    }
    impl Bitmap {
        #[inline(always)]
        fn word<const C: usize, const INV: bool>(&self, i: usize) -> u64 {
            let w = match self.m.get(i) {
                Some(r) => r[C],
                // Past the end: stop here.
                None => return u64::MAX,
            };
            if INV { !w } else { w }
        }
        #[inline(always)]
        fn end<const C: usize, const INV: bool>(&self, p: usize) -> usize {
            let mut i = p >> 6;
            let w = self.word::<C, INV>(i) >> (p & 63);
            if w != 0 {
                return p + w.trailing_zeros() as usize;
            }
            loop {
                i += 1;
                let w = self.word::<C, INV>(i);
                if w != 0 {
                    return (i << 6) + w.trailing_zeros() as usize;
                }
            }
        }
    }
}
