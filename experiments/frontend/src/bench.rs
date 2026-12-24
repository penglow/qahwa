//! The native CLI and Wasm harness use the same stage boundaries and summaries.
use crate::{lex_any, parse_lexed, scan, tree::*};

pub const FIELDS: usize = 13;
pub type Report = [f64; FIELDS];

pub fn run(src: &[u8], len: usize, variant: u32, now: impl Fn() -> f64) -> Report {
    match variant {
        0 => stages::<scan::Table, Post>(src, len, now),
        #[cfg(feature = "indexed")]
        1 => stages::<scan::Table, Indexed>(src, len, now),
        #[cfg(feature = "boxed")]
        2 => stages::<scan::Table, Boxed>(src, len, now),
        #[cfg(all(feature = "simd", any(target_arch = "aarch64", target_feature = "simd128")))]
        3 => stages::<scan::Simd, Post>(src, len, now),
        #[cfg(all(feature = "simd", any(target_arch = "aarch64", target_feature = "simd128")))]
        4 => stages::<scan::Bitmap, Post>(src, len, now),
        _ => panic!("benchmark variant unavailable"),
    }
}

fn stages<S: scan::Scan, B: Build>(src: &[u8], len: usize, now: impl Fn() -> f64) -> Report {
    let start = now();
    let lexed = lex_any::<S>(src, len);
    let lex_end = now();
    let front = parse_lexed::<B>(lexed);
    let parse_end = now();
    let mut tree_hash = 0u32;
    let mut syntax = 0u32;
    front.p.b.walk(&mut |kind, token| {
        tree_hash = mix(mix(tree_hash, kind.into()), token);
        syntax |= match kind {
            Cast => 1 << 0,
            Lambda => 1 << 1,
            MethodRef | NewRef => 1 << 2,
            TyArgs => 1 << 3,
            BinShr => 1 << 4,
            BinUshr => 1 << 5,
            BinGe => 1 << 6,
            ImportModule => 1 << 7,
            RecPat => 1 << 8,
            LitText => 1 << 9,
            _ => 0,
        };
    });
    let walk_end = now();

    // The parser may have annotated angle brackets, so this digest includes its lookahead work.
    let tokens = &front.p.t;
    let mut token_hash = 0;
    for i in 0..tokens.len() {
        token_hash = mix(token_hash, tokens.kind(i).into());
        token_hash = mix(token_hash, tokens.pos(i));
        token_hash = mix(token_hash, tokens.val(i));
    }
    [
        front.err.into(),
        front.err_pos.into(),
        front.p.deepest.into(),
        tokens.len() as f64,
        front.names.len() as f64,
        front.p.b.count() as f64,
        front.p.b.bytes() as f64,
        token_hash.into(),
        tree_hash.into(),
        syntax.into(),
        lex_end - start,
        parse_end - lex_end,
        walk_end - parse_end,
    ]
}

fn mix(hash: u32, word: u32) -> u32 {
    (hash ^ word).wrapping_mul(16_777_619)
}
