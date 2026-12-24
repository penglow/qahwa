//! Prototype of a Java front end, built to measure designs. See README.md.
#![cfg_attr(all(target_arch = "wasm32", not(feature = "std")), no_std)]
#![recursion_limit = "512"]
#![allow(non_upper_case_globals)] // Tree tags use the same spelling as enum variants.
extern crate alloc as alloc_crate;
use alloc_crate as alloc;

pub mod bench;
#[cfg(all(target_arch = "wasm32", not(feature = "dlmalloc")))]
mod bump;
pub mod lex;
pub mod names;
pub mod parse;
pub mod scan;
pub mod tok;
pub mod tree;
#[cfg(target_arch = "wasm32")]
mod web;

#[cfg(all(target_arch = "wasm32", not(feature = "dlmalloc")))]
#[global_allocator]
static HEAP: bump::Bump = bump::Bump;

#[cfg(all(target_arch = "wasm32", not(feature = "std")))]
#[panic_handler]
fn panic(_: &core::panic::PanicInfo) -> ! {
    core::arch::wasm32::unreachable()
}

/// Reads one byte; past the end it is 0, which every scanner stops at.
#[inline(always)]
pub fn at(s: &[u8], p: usize) -> u8 {
    #[cfg(feature = "unchecked")]
    // Measurement only: the source ends with 64 zero bytes, and no scanner skips over a zero.
    return unsafe { *s.get_unchecked(p) };
    #[cfg(not(feature = "unchecked"))]
    s.get(p).copied().unwrap_or(0)
}
#[inline(always)]
pub fn rd8(s: &[u8], p: usize) -> u64 {
    #[cfg(feature = "unchecked")]
    return unsafe { (s.as_ptr().add(p) as *const u64).read_unaligned() };
    #[cfg(not(feature = "unchecked"))]
    s.get(p..).and_then(|s| s.first_chunk::<8>()).map_or(0, |b| u64::from_le_bytes(*b))
}

pub struct Front<B: tree::Build> {
    pub p: parse::P<B>,
    pub names: names::Names,
    /// First error and its place in the (decoded) source.
    pub err: u8,
    pub err_pos: u32,
}
/// Lexes, decoding Unicode escapes first if the file has any.
pub fn lex_any<S: scan::Scan>(src: &[u8], n: usize) -> lex::Lexed {
    let l = lex::lex::<S>(src, n, names::Names::new(), false);
    if l.err != lex::E_NEEDS_DECODE {
        return l;
    }
    let mut map = alloc::vec::Vec::new();
    match lex::decode(src, n, &mut map) {
        Ok(d) => lex::lex::<S>(&d, d.len() - lex::PAD, names::Names::new(), true),
        Err(p) => lex::Lexed { err: lex::E_ESCAPE, err_pos: p, ..l },
    }
}
pub fn front<S: scan::Scan, B: tree::Build>(src: &[u8], n: usize) -> Front<B> {
    parse_lexed(lex_any::<S>(src, n))
}

fn parse_lexed<B: tree::Build>(l: lex::Lexed) -> Front<B> {
    let p = parse::parse::<B>(l.toks);
    let (mut err, mut err_pos) = (l.err, l.err_pos);
    // The parser may have stopped before the place where the lexer gave up.
    if p.err != 0 && (err == 0 || p.t.pos(p.err_tok) < err_pos) {
        err = p.err;
        err_pos = p.t.pos(p.err_tok);
    }
    Front { p, names: l.names, err, err_pos }
}
