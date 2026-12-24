//! Source bytes to a token array. Every `>` is its own token and the parser joins them, so types never
//! need splitting. Each bracket token stores the index of its partner, so "what follows the matching
//! parenthesis" is one array read.
use crate::names::Names;
use crate::scan::*;
use crate::tok::*;
use crate::at;
use crate::alloc::vec::Vec;

/// Bytes of zero padding a source buffer must end with.
pub const PAD: usize = 64;

// `kind | pos << 8`, so files are limited to 16 MB. The second word is a name id for identifiers, the
// partner's index for brackets, and otherwise free (the parser uses it for `<`).
#[derive(Clone, Copy)]
#[repr(C)]
pub struct Tok {
    w: u32,
    v: u32,
}
#[cfg(not(feature = "soa"))]
#[derive(Default)]
pub struct Toks {
    t: Vec<Tok>,
}
#[cfg(not(feature = "soa"))]
impl Toks {
    pub fn with_capacity(n: usize) -> Toks {
        Toks { t: Vec::with_capacity(n) }
    }
    #[inline(always)]
    pub fn push(&mut self, k: u8, pos: usize, v: u32) {
        self.t.push(Tok { w: k as u32 | (pos as u32) << 8, v })
    }
    #[inline(always)]
    pub fn len(&self) -> usize {
        self.t.len()
    }
    #[inline(always)]
    pub fn kind(&self, i: usize) -> u8 {
        #[cfg(feature = "unchecked")]
        // Measurement only: the parser never moves past the end-of-file tokens.
        return unsafe { self.t.get_unchecked(i).w as u8 };
        #[cfg(not(feature = "unchecked"))]
        self.t.get(i).map_or(EOF, |t| t.w as u8)
    }
    #[inline(always)]
    pub fn pos(&self, i: usize) -> u32 {
        self.t.get(i).map_or(0, |t| t.w >> 8)
    }
    #[inline(always)]
    pub fn val(&self, i: usize) -> u32 {
        self.t.get(i).map_or(0, |t| t.v)
    }
    #[inline(always)]
    pub fn set_val(&mut self, i: usize, v: u32) {
        if let Some(t) = self.t.get_mut(i) {
            t.v = v
        }
    }
}
/// The same with one array per field, for comparison.
#[cfg(feature = "soa")]
#[derive(Default)]
pub struct Toks {
    k: Vec<u8>,
    p: Vec<u32>,
    v: Vec<u32>,
}
#[cfg(feature = "soa")]
impl Toks {
    pub fn with_capacity(n: usize) -> Toks {
        Toks { k: Vec::with_capacity(n), p: Vec::with_capacity(n), v: Vec::with_capacity(n) }
    }
    #[inline(always)]
    pub fn push(&mut self, k: u8, pos: usize, v: u32) {
        self.k.push(k);
        self.p.push(pos as u32);
        self.v.push(v);
    }
    #[inline(always)]
    pub fn len(&self) -> usize {
        self.k.len()
    }
    #[inline(always)]
    pub fn kind(&self, i: usize) -> u8 {
        self.k.get(i).copied().unwrap_or(EOF)
    }
    #[inline(always)]
    pub fn pos(&self, i: usize) -> u32 {
        self.p.get(i).copied().unwrap_or(0)
    }
    #[inline(always)]
    pub fn val(&self, i: usize) -> u32 {
        self.v.get(i).copied().unwrap_or(0)
    }
    #[inline(always)]
    pub fn set_val(&mut self, i: usize, v: u32) {
        if let Some(t) = self.v.get_mut(i) {
            *t = v
        }
    }
}

pub const E_NONE: u8 = 0;
pub const E_CHAR: u8 = 1; // a character no token starts with
pub const E_STRING: u8 = 2; // string or character literal not closed
pub const E_COMMENT: u8 = 3; // comment not closed
pub const E_NUMBER: u8 = 4; // malformed number
pub const E_ESCAPE: u8 = 5; // malformed Unicode escape
pub const E_SYNTAX: u8 = 6;
pub const E_DEPTH: u8 = 7; // nested too deeply
pub const E_NEEDS_DECODE: u8 = 255; // not an error: the file has a Unicode escape

pub struct Lexed {
    pub toks: Toks,
    pub names: Names,
    pub err: u8,
    pub err_pos: u32,
}

/// `src` ends with `PAD` zero bytes; `n` is its length without them.
pub fn lex<S: Scan>(src: &[u8], n: usize, names: Names, decoded: bool) -> Lexed {
    // After decoding, a backslash and `u` are two ordinary characters. 0xff never occurs in UTF-8.
    let u = if decoded { 0xff } else { b'u' };
    let scan = S::new(src);
    let mut names = names;
    let mut toks = Toks::with_capacity(n / 3 + 16);
    let mut open: Vec<u32> = Vec::with_capacity(64);
    let mut p = 0usize;
    let mut err = E_NONE;
    loop {
        let b = at(src, p);
        let c = class(b);
        if c & ID != 0 {
            if c & DIGIT != 0 {
                let (e, k) = number(src, p);
                if k == BAD {
                    err = E_NUMBER;
                    break;
                }
                toks.push(k, p, 0);
                p = e;
            } else {
                let e = scan.ident(src, p + 1);
                let id = names.intern(src, p, e);
                toks.push(if id < N_KEYWORDS { id as u8 } else { IDENT }, p, id);
                p = e;
            }
            if at(src, p) == b' ' {
                p += 1
            }
            continue;
        }
        if c & WS != 0 {
            p = scan.blank(src, p + 1);
            continue;
        }
        let d = at(src, p + 1);
        // Single character, with `=`, doubled.
        let (one, eq, dbl) = match b {
            b'(' | b'[' | b'{' => {
                open.push(toks.len() as u32);
                toks.push(if b == b'(' { LPAREN } else if b == b'[' { LBRACK } else { LBRACE }, p, 0);
                p += 1;
                continue;
            }
            b')' | b']' | b'}' => {
                let k = if b == b')' { RPAREN } else if b == b']' { RBRACK } else { RBRACE };
                // On a mismatch the partner stays 0; the parser then reports the place.
                let mut partner = 0;
                if let Some(o) = open.last().copied()
                    && toks.kind(o as usize) + 1 == k
                {
                    open.pop();
                    toks.set_val(o as usize, toks.len() as u32);
                    partner = o;
                }
                toks.push(k, p, partner);
                p += 1;
                continue;
            }
            b';' => (SEMI, BAD, BAD),
            b',' => (COMMA, BAD, BAD),
            b'.' => {
                if class(d) & DIGIT != 0 {
                    let (e, k) = number(src, p);
                    if k == BAD {
                        err = E_NUMBER;
                        break;
                    }
                    toks.push(k, p, 0);
                    p = e;
                    continue;
                }
                if d == b'.' && at(src, p + 2) == b'.' {
                    toks.push(ELLIPSIS, p, 0);
                    p += 3;
                    continue;
                }
                (DOT, BAD, BAD)
            }
            b'@' => (AT, BAD, BAD),
            b'?' => (QUESTION, BAD, BAD),
            b'~' => (TILDE, BAD, BAD),
            b':' => (COLON, BAD, COLONCOLON),
            b'=' => (ASSIGN, EQ, EQ),
            b'!' => (BANG, NE, BAD),
            b'+' => (PLUS, PLUSEQ, PLUSPLUS),
            b'-' => {
                if d == b'>' {
                    toks.push(ARROW, p, 0);
                    p += 2;
                    continue;
                }
                (MINUS, MINUSEQ, MINUSMINUS)
            }
            b'*' => (STAR, STAREQ, BAD),
            b'%' => (PERCENT, PERCENTEQ, BAD),
            b'&' => (AMP, AMPEQ, ANDAND),
            b'|' => (BAR, BAREQ, OROR),
            b'^' => (CARET, CARETEQ, BAD),
            b'<' => {
                if d == b'<' && at(src, p + 2) == b'=' {
                    toks.push(SHLEQ, p, 0);
                    p += 3;
                    continue;
                }
                (LT, LE, SHL)
            }
            b'>' => (GT, BAD, BAD),
            b'/' => {
                if d == b'/' {
                    p += 2;
                    loop {
                        p = scan.comment(src, p);
                        match at(src, p) {
                            b'\n' | b'\r' => break,
                            0 if p >= n => break,
                            b'\\' if at(src, p + 1) == u => {
                                err = E_NEEDS_DECODE;
                                break;
                            }
                            b'\\' if at(src, p + 1) == b'\\' => p += 2,
                            _ => p += 1,
                        }
                    }
                    if err != E_NONE {
                        break;
                    }
                    continue;
                }
                if d == b'*' {
                    let start = p;
                    p += 2;
                    loop {
                        p = scan.comment(src, p);
                        match at(src, p) {
                            b'*' if at(src, p + 1) == b'/' => {
                                p += 2;
                                break;
                            }
                            0 if p >= n => {
                                err = E_COMMENT;
                                p = start;
                                break;
                            }
                            b'\\' if at(src, p + 1) == u => {
                                err = E_NEEDS_DECODE;
                                break;
                            }
                            // Two backslashes: the second cannot begin an escape.
                            b'\\' if at(src, p + 1) == b'\\' => p += 2,
                            _ => p += 1,
                        }
                    }
                    if err != E_NONE {
                        break;
                    }
                    continue;
                }
                (SLASH, SLASHEQ, BAD)
            }
            b'"' | b'\'' => {
                let block = b == b'"' && d == b'"' && at(src, p + 2) == b'"';
                let start = p;
                p += if block { 3 } else { 1 };
                loop {
                    p = scan.string(src, p);
                    match at(src, p) {
                        b'\\' if at(src, p + 1) == u => {
                            err = E_NEEDS_DECODE;
                            break;
                        }
                        b'\\' if block || at(src, p + 1) != b'\n' && at(src, p + 1) != b'\r' => p += 2,
                        0 if p >= n => {
                            err = E_STRING;
                            break;
                        }
                        b'\n' | b'\r' if !block => {
                            err = E_STRING;
                            break;
                        }
                        q if q == b && !block => {
                            p += 1;
                            break;
                        }
                        b'"' if block && at(src, p + 1) == b'"' && at(src, p + 2) == b'"' => {
                            p += 3;
                            break;
                        }
                        _ => p += 1,
                    }
                }
                if err != E_NONE {
                    if err == E_STRING {
                        p = start
                    }
                    break;
                }
                toks.push(if block { TEXTBLOCK } else if b == b'"' { STRLIT } else { CHARLIT }, start, 0);
                continue;
            }
            b'\\' if d == u => {
                err = E_NEEDS_DECODE;
                break;
            }
            0 if p >= n => break,
            // Control-Z is ignored as the last character.
            26 if p + 1 == n => break,
            _ => {
                err = E_CHAR;
                break;
            }
        };
        let (k, w) = if d == b'=' && eq != BAD {
            (eq, 2)
        } else if d == b && dbl != BAD {
            (dbl, 2)
        } else {
            (one, 1)
        };
        toks.push(k, p, 0);
        p += w;
        if at(src, p) == b' ' {
            p += 1
        }
    }
    // Enough end-of-file tokens for any fixed lookahead.
    for _ in 0..4 {
        toks.push(EOF, p.min(n), 0)
    }
    Lexed { toks, names, err, err_pos: p.min(n) as u32 }
}

/// Finds the end and kind of a number. Value range and octal digits are checked when it is converted.
#[inline(never)]
fn number(src: &[u8], start: usize) -> (usize, u8) {
    let mut p = start;
    let digits = |mut p: usize, hex: bool| {
        loop {
            let b = at(src, p);
            if b.is_ascii_digit() || b == b'_' || hex && (b | 32).wrapping_sub(b'a') < 6 { p += 1 } else { return p }
        }
    };
    let mut float = false;
    let second = at(src, p + 1) | 32;
    let hex = at(src, p) == b'0' && second == b'x';
    let bin = at(src, p) == b'0' && second == b'b';
    if hex || bin {
        p += 2
    }
    let from = p;
    p = digits(p, hex);
    let mut any = p > from;
    if from > start && at(src, from) == b'_' {
        return (p, BAD);
    }
    if !bin && at(src, p) == b'.' {
        // Hexadecimal digits after the point need an exponent later.
        let q = digits(p + 1, hex);
        any |= q > p + 1;
        if at(src, p + 1) == b'_' || at(src, p.max(1) - 1) == b'_' {
            return (p, BAD);
        }
        float = true;
        p = q;
    }
    if !any || at(src, p.max(1) - 1) == b'_' {
        return (p, BAD);
    }
    let e = at(src, p) | 32;
    if (hex && e == b'p') || (!hex && !bin && e == b'e') {
        p += 1;
        if at(src, p) == b'+' || at(src, p) == b'-' {
            p += 1
        }
        let q = digits(p, false);
        if q == p || at(src, p) == b'_' || at(src, q - 1) == b'_' {
            return (p, BAD);
        }
        float = true;
        p = q;
    } else if hex && float {
        return (p, BAD);
    }
    match at(src, p) | 32 {
        b'l' if !float => (p + 1, LONGLIT),
        b'f' if float || !hex && !bin => (p + 1, FLOATLIT),
        b'd' if float || !hex && !bin => (p + 1, DOUBLELIT),
        _ => (p, if float { DOUBLELIT } else { INTLIT }),
    }
}

/// Replaces Unicode escapes (JLS 3.3). `map` gets (position in the result, position in the raw text)
/// after each escape, so that an error can still name the original column.
#[inline(never)]
pub fn decode(raw: &[u8], n: usize, map: &mut Vec<(u32, u32)>) -> Result<Vec<u8>, u32> {
    let mut out: Vec<u8> = Vec::with_capacity(n + PAD);
    let mut p = 0;
    let mut high = 0u32; // a pending high surrogate, already written as three bytes
    let mut run = 0u32; // backslashes at the end of `out`
    let mut escaped = false; // the last character of `out` came from an escape
    while p < n {
        let b = at(raw, p);
        if b != b'\\' || at(raw, p + 1) != b'u' || !(escaped || run & 1 == 0) {
            out.push(b);
            p += 1;
            run = if b == b'\\' { run + 1 } else { 0 };
            escaped = false;
            high = 0;
            continue;
        }
        let start = p;
        while at(raw, p + 1) == b'u' {
            p += 1
        }
        let mut v = 0u32;
        for k in 0..4 {
            let Some(d) = (at(raw, p + 1 + k) as char).to_digit(16) else { return Err(start as u32) };
            v = v * 16 + d;
        }
        p += 5;
        if v >> 10 == 0x37 && high != 0 {
            // The pair becomes one four-byte character, the same bytes as if it had been typed.
            out.truncate(out.len() - 3);
            let c = 0x10000 + ((high & 0x3ff) << 10) + (v & 0x3ff);
            out.extend_from_slice(&[0xf0 | (c >> 18) as u8, 0x80 | (c >> 12 & 63) as u8, 0x80 | (c >> 6 & 63) as u8, 0x80 | (c & 63) as u8]);
            high = 0;
        } else {
            high = if v >> 10 == 0x36 { v } else { 0 };
            if v < 0x80 {
                out.push(v as u8)
            } else if v < 0x800 {
                out.extend_from_slice(&[0xc0 | (v >> 6) as u8, 0x80 | (v & 63) as u8])
            } else {
                // A lone surrogate is legal in a Java string; it keeps its three-byte form.
                out.extend_from_slice(&[0xe0 | (v >> 12) as u8, 0x80 | (v >> 6 & 63) as u8, 0x80 | (v & 63) as u8])
            }
        }
        run = if v == 0x5c { run + 1 } else { 0 };
        escaped = true;
        map.push((out.len() as u32, p as u32));
    }
    out.resize(out.len() + PAD, 0);
    Ok(out)
}

