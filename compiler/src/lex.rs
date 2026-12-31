//! Source bytes to a token array. Every `>` is its own token and the parser joins them, so types never
//! need splitting. Each bracket token stores the index of its partner, so "what follows the matching
//! parenthesis" is one array read.
use crate::errors::Error;
use crate::names::Names;
use crate::tok::*;
use alloc::vec::Vec;

/// Zero bytes after each file, so that reading ahead needs no length checks.
pub const PAD: usize = 64;
/// End-of-file tokens after each file: enough for any fixed lookahead.
pub const EOFS: usize = 4;

/// `kind | position << 8`, then a name id for identifiers, the partner's index for brackets, and the
/// index of the value for literals.
#[derive(Clone, Copy)]
struct Tok {
    w: u32,
    v: u32,
}
#[derive(Default)]
pub struct Toks {
    t: Vec<Tok>,
}
impl Toks {
    #[inline(always)]
    fn push(&mut self, k: u8, pos: usize, v: u32) {
        self.t.push(Tok {
            w: k as u32 | (pos as u32) << 8,
            v,
        })
    }
    #[inline(always)]
    pub fn len(&self) -> usize {
        self.t.len()
    }
    pub fn truncate(&mut self, n: usize) {
        self.t.truncate(n)
    }
    /// Adds a token of each kind, for code that has no source, and returns the first.
    pub fn signs(&mut self) -> usize {
        let first = self.len();
        for k in 0..=BAD {
            self.push(k, 0, 0)
        }
        first
    }
    /// Adds a token for library code that a stack trace shows with this line. The ones beside it are the same,
    /// because `javac` sometimes points at the token before.
    pub fn line(&mut self, line: u32) -> usize {
        for _ in 0..3 {
            self.push(IDENT, 0, line)
        }
        self.len() - 2
    }
    #[inline(always)]
    pub fn kind(&self, i: usize) -> u8 {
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

const ID: u8 = 1; // letter, digit, _, $, or part of a non-ASCII character
const WS: u8 = 2; // blank or line end
const DIGIT: u8 = 4;
const STR: u8 = 8; // may end a run inside a string or character literal
const COM: u8 = 16; // may end a run inside a comment
const CTRL: u8 = 32; // left out of a name
static CLASS: [u8; 256] = {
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
        if b < 9 || b >= 14 && b < 28 || b == 127 {
            t[i] |= CTRL
        }
        i += 1;
    }
    t
};
#[inline(always)]
fn class(b: u8) -> u8 {
    CLASS[b as usize]
}
/// Reads one byte; past the end it is 0, which every scan stops at.
#[inline(always)]
pub fn at(s: &[u8], p: usize) -> u8 {
    s.get(p).copied().unwrap_or(0)
}
/// Eight bytes as one number.
#[inline(always)]
pub fn word(s: &[u8], p: usize) -> u64 {
    s.get(p..).and_then(|s| s.first_chunk::<8>()).map_or(0, |b| u64::from_le_bytes(*b))
}
#[inline(always)]
fn skip(s: &[u8], mut p: usize, c: u8) -> usize {
    while class(at(s, p)) & c != 0 {
        p += 1
    }
    p
}
#[inline(always)]
fn until(s: &[u8], mut p: usize, c: u8) -> usize {
    while class(at(s, p)) & c == 0 {
        p += 1
    }
    p
}

pub enum Stop {
    /// The file has a Unicode escape and must be decoded first.
    Decode,
    Bad(Error, usize),
}
use Stop::*;

/// Appends the tokens of `src[start..end]`. After decoding, a backslash and `u` are ordinary characters.
/// Whatever happens, end-of-file tokens follow, so the parser can run up to the place of an error.
pub fn lex(src: &[u8], start: usize, end: usize, decoded: bool, toks: &mut Toks, names: &mut Names, identifiers: &[u8]) -> Result<usize, Stop> {
    toks.t.reserve((end - start) / 3 + 16);
    let mut r = scan(src, start, end, if decoded { 0xff } else { b'u' }, toks, names, identifiers);
    if !decoded && r.is_err() && src[start..end].windows(2).any(|w| w == b"\\u") {
        r = Err(Decode)
    }
    let p = if let Ok(p) | Err(Bad(_, p)) = r { p } else { end };
    for _ in 0..EOFS {
        toks.push(EOF, p, 0)
    }
    r
}

fn scan(src: &[u8], start: usize, n: usize, u: u8, toks: &mut Toks, names: &mut Names, identifiers: &[u8]) -> Result<usize, Stop> {
    let mut open: Vec<u32> = Vec::with_capacity(64);
    let mut p = start;
    // The last answer of `run`.
    let mut near = (0, 0, 0);
    loop {
        let b = at(src, p);
        let c = class(b);
        if c & ID != 0 {
            if c & DIGIT != 0 {
                match number(src, p, identifiers) {
                    Ok((e, k)) => {
                        toks.push(k, p, 0);
                        p = e;
                    }
                    Err(Decode) => return Err(Decode),
                    Err(Bad(e, at)) => {
                        toks.push(INTLIT, p, 0);
                        return Err(Bad(e, at));
                    }
                }
            } else {
                let mut e = skip(src, p + 1, ID);
                while class(at(src, e)) & CTRL != 0 && e < n {
                    e = skip(src, e + 1, ID)
                }
                let id = if b >= 0x80 || src[p..e].iter().any(|b| *b >= 0x7f || *b < b' ') {
                    names.id(foreign_name(src, p, e, &mut near, identifiers)?)
                } else {
                    names.intern(src, p, e)
                };
                toks.push(if id < N_KEYWORDS { id as u8 } else { IDENT }, p, id);
                p = e;
            }
            if at(src, p) == b' ' {
                p += 1
            }
            continue;
        }
        if c & WS != 0 {
            p = skip(src, p + 1, WS);
            continue;
        }
        let d = at(src, p + 1);
        // Single character, with `=`, doubled.
        let (one, eq, dbl) = match b {
            b'(' | b'[' | b'{' => {
                open.push(toks.len() as u32);
                toks.push(
                    if b == b'(' {
                        LPAREN
                    } else if b == b'[' {
                        LBRACK
                    } else {
                        LBRACE
                    },
                    p,
                    0,
                );
                p += 1;
                continue;
            }
            b')' | b']' | b'}' => {
                let k = if b == b')' {
                    RPAREN
                } else if b == b']' {
                    RBRACK
                } else {
                    RBRACE
                };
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
                    let (e, k) = number(src, p, identifiers)?;
                    toks.push(k, p, 0);
                    p = e;
                    continue;
                }
                if d == b'.' && at(src, p + 2) == b'.' {
                    toks.push(ELLIPSIS, p, 0);
                    p += 3;
                    continue;
                }
                if d == b'.' {
                    return Err(Bad(Error::IllegalDot, p + 1));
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
            b'/' if d == b'/' || d == b'*' => {
                p = comment(src, p, n, u)?;
                continue;
            }
            b'/' => (SLASH, SLASHEQ, BAD),
            b'"' => {
                let block = d == b'"' && at(src, p + 2) == b'"';
                let e = if block { text_block(src, p, n, u)? } else { string(src, p, n, u)? };
                toks.push(if block { TEXTBLOCK } else { STRLIT }, p, 0);
                p = e;
                continue;
            }
            b'\'' => {
                let e = character(src, p, n, u)?;
                toks.push(CHARLIT, p, 0);
                p = e;
                continue;
            }
            b'\\' if d == u => return Err(Decode),
            0 if p >= n => return Ok(p),
            // Control-Z ends a file.
            26 => return Ok(p),
            _ => return Err(Bad(Error::IllegalChar, p)),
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
}

/// Decodes one character of valid or almost valid UTF-8 and gives its length.
pub fn utf8(s: &[u8], p: usize) -> (u32, usize) {
    let b = |i| at(s, p + i) as u32 & 63;
    let a = at(s, p) as u32;
    match a {
        0..0x80 => (a, 1),
        0..0xe0 => ((a & 31) << 6 | b(1), 2),
        0..0xf0 => ((a & 15) << 12 | b(1) << 6 | b(2), 3),
        _ => ((a & 7) << 18 | b(1) << 12 | b(2) << 6 | b(3), 4),
    }
}

/// The run of characters of one kind around `c`: its start, its end, and the kind.
/// `identifiers` is the list that tools/Identifiers.java gives.
fn run(c: u32, identifiers: &[u8]) -> (u32, u32, u8) {
    #[cfg(target_arch = "wasm32")]
    let identifiers = {
        let _ = identifiers;
        crate::web::need_part(crate::packed::IDS)
    };
    let (mut from, mut v, mut shift) = (128, 0u32, 0);
    for b in identifiers {
        v |= (*b as u32 & 127) << shift;
        shift += 7;
        if *b < 128 {
            let to = from + v / 5;
            if c < to {
                return (from, to, (v % 5) as u8);
            }
            (from, v, shift) = (to, 0, 0)
        }
    }
    (from, u32::MAX, 0)
}

/// A name with characters outside ASCII, or with control characters, without those that Java leaves out.
#[inline(never)]
fn foreign_name(src: &[u8], start: usize, end: usize, near: &mut (u32, u32, u8), identifiers: &[u8]) -> Result<Vec<u8>, Stop> {
    let mut name = Vec::new();
    let mut p = start;
    while p < end {
        let (c, len) = utf8(src, p);
        if c >= 128 && !(near.0..near.1).contains(&c) {
            *near = run(c, identifiers)
        }
        let first = name.is_empty();
        match near.2 {
            _ if c < 128 => {
                if class(c as u8) & ID != 0 {
                    name.push(c as u8)
                }
            }
            3 if first => return Err(Bad(Error::ForeignDigit, p)),
            4 if !first => {}
            1 | 3 if !first => name.extend_from_slice(&src[p..p + len]),
            2 => name.extend_from_slice(&src[p..p + len]),
            _ => return Err(Bad(Error::IllegalChar, p)),
        }
        p += len;
    }
    Ok(name)
}

fn comment(src: &[u8], start: usize, n: usize, u: u8) -> Result<usize, Stop> {
    let line = at(src, start + 1) == b'/';
    let mut p = start + 2;
    loop {
        p = until(src, p, COM);
        match at(src, p) {
            b'\n' | b'\r' if line => return Ok(p),
            b'*' if !line && at(src, p + 1) == b'/' => return Ok(p + 2),
            0 if p >= n => return if line { Ok(p) } else { Err(Bad(Error::UnclosedComment, start)) },
            b'\\' if at(src, p + 1) == u => return Err(Decode),
            // Two backslashes: the second cannot begin an escape.
            b'\\' if at(src, p + 1) == b'\\' => p += 2,
            _ => p += 1,
        }
    }
}

/// At a backslash: checks the escape and gives the place after it.
fn escape(src: &[u8], p: usize, u: u8, block: bool) -> Result<usize, Stop> {
    let c = at(src, p + 1);
    if c == u {
        return Err(Decode);
    }
    match c {
        b'b' | b't' | b'n' | b'f' | b'r' | b's' | b'"' | b'\'' | b'\\' => Ok(p + 2),
        b'0'..=b'7' => {
            let most = if c <= b'3' { 3 } else { 2 };
            let mut q = p + 2;
            while q < p + 1 + most && matches!(at(src, q), b'0'..=b'7') {
                q += 1
            }
            Ok(q)
        }
        b'\n' if block => Ok(p + 2),
        b'\r' if block => Ok(p + 2 + (at(src, p + 2) == b'\n') as usize),
        _ => Err(Bad(Error::EscapeChar, p + 1)),
    }
}

fn string(src: &[u8], start: usize, n: usize, u: u8) -> Result<usize, Stop> {
    let mut p = start + 1;
    loop {
        p = until(src, p, STR);
        match at(src, p) {
            b'"' => return Ok(p + 1),
            b'\\' => p = escape(src, p, u, false)?,
            b'\n' | b'\r' => return Err(Bad(Error::UnclosedString, start)),
            0 if p >= n => return Err(Bad(Error::UnclosedString, start)),
            _ => p += 1,
        }
    }
}

fn text_block(src: &[u8], start: usize, n: usize, u: u8) -> Result<usize, Stop> {
    let mut p = start + 3;
    while matches!(at(src, p), b' ' | b'\t' | 12) {
        p += 1
    }
    if !matches!(at(src, p), b'\n' | b'\r') {
        return Err(if at(src, p) == b'\\' && at(src, p + 1) == u {
            Decode
        } else {
            Bad(Error::TextOpen, p)
        });
    }
    loop {
        p = until(src, p, STR);
        match at(src, p) {
            b'"' if at(src, p + 1) == b'"' && at(src, p + 2) == b'"' => return Ok(p + 3),
            b'\\' => p = escape(src, p, u, true)?,
            0 if p >= n => return Err(Bad(Error::UnclosedText, start)),
            _ => p += 1,
        }
    }
}

fn character(src: &[u8], start: usize, n: usize, u: u8) -> Result<usize, Stop> {
    let p = start + 1;
    let q = match at(src, p) {
        b'\'' => return Err(Bad(Error::EmptyChar, start)),
        b'\n' | b'\r' => return Err(Bad(Error::LineEndInChar, start)),
        b'\\' => escape(src, p, u, false)?,
        0 if p >= n => return Err(Bad(Error::UnclosedChar, start)),
        _ => {
            let (c, len) = utf8(src, p);
            if c > 0xffff && at(src, p + len) == b'\'' {
                return Err(Bad(Error::TwoSurrogates, start));
            }
            p + len
        }
    };
    if at(src, q) == b'\'' { Ok(q + 1) } else { Err(Bad(Error::UnclosedChar, start)) }
}

/// Where the token that starts at `p` ends.
pub fn token_end(src: &[u8], p: usize, kind: u8, identifiers: &[u8]) -> usize {
    match kind {
        INTLIT..=DOUBLELIT => number(src, p, identifiers).map_or(p, |r| r.0),
        CHARLIT => character(src, p, src.len(), 0xff).unwrap_or(p),
        STRLIT => string(src, p, src.len(), 0xff).unwrap_or(p),
        TEXTBLOCK => text_block(src, p, src.len(), 0xff).unwrap_or(p),
        ELLIPSIS | SHLEQ => p + 3,
        COLONCOLON | ARROW | PLUSEQ..=CARETEQ | SHL | LE | EQ | NE | ANDAND | OROR | PLUSPLUS | MINUSMINUS => p + 2,
        EOF => p,
        _ if class(at(src, p)) & ID != 0 => skip(src, p, ID),
        _ => p + 1,
    }
}

/// Is there more after the first character of the character literal at `start`?
pub fn character_ends(src: &[u8], start: usize, end: usize) -> bool {
    let p = start + 1;
    let q = if src[p] == b'\\' {
        escape(src, p, 0xff, false).unwrap_or(p)
    } else {
        p + utf8(src, p).1
    };
    q < end
}

/// Can all this text belong to one broken number, whose error at `at` only shows after its end?
pub fn number_goes_on(text: &[u8], at: usize) -> bool {
    let hex = text.get(1).is_some_and(|b| b | 32 == b'x');
    let early = if text[at] == b'_' {
        // In front of the digits.
        let before = text[at - 1] | 32;
        matches!(before, b'x' | b'.' | b'+' | b'-' | b'p') || !hex && matches!(before, b'b' | b'e')
    } else {
        text.starts_with(b"0x.p")
    };
    !early && text.iter().all(|b| class(*b) & ID != 0 || matches!(b, b'.' | b'+' | b'-'))
}

/// Finds the end and kind of a number. Its value is worked out later, in `literal`.
#[inline(never)]
fn number(src: &[u8], start: usize, identifiers: &[u8]) -> Result<(usize, u8), Stop> {
    // Digits and underscores; an underscore must not come first or last.
    let digits = |from: usize, hex: bool| -> Result<usize, Stop> {
        let mut p = from;
        loop {
            let b = at(src, p);
            if b.is_ascii_digit() || b == b'_' || hex && (b | 32).wrapping_sub(b'a') < 6 {
                p += 1
            } else {
                break;
            }
        }
        if at(src, p) >= 0x80 && run(utf8(src, p).0, identifiers).2 == 3 {
            return Err(Bad(Error::ForeignDigit, p));
        }
        if p > from && at(src, from) == b'_' {
            return Err(Bad(Error::Underscore, from));
        }
        if p > from && at(src, p - 1) == b'_' {
            return Err(Bad(Error::Underscore, p - 1));
        }
        Ok(p)
    };
    let mut p = start;
    let zero = at(src, p) == b'0';
    let hex = zero && at(src, p + 1) | 32 == b'x';
    let bin = zero && at(src, p + 1) | 32 == b'b';
    if hex || bin {
        p += 2
    }
    let from = p;
    p = digits(p, hex)?;
    let whole = p > from;
    if bin {
        // `javac` counts the place of a wrong digit without underscores and without `0b`.
        let mut before = 0;
        for i in from..p {
            if src[i] > b'1' && src[i] != b'_' {
                return Err(Bad(Error::BinaryDigit, start + before));
            }
            if src[i] != b'_' {
                before += 1
            }
        }
        if !whole {
            return Err(Bad(Error::BinaryNumber, start));
        }
    }
    let mut float = false;
    let mut any = whole;
    if !bin && at(src, p) == b'.' {
        let q = digits(p + 1, hex)?;
        any |= q > p + 1;
        float = true;
        p = q;
    }
    if hex && !any {
        return Err(Bad(Error::HexNumber, start));
    }
    let e = at(src, p) | 32;
    if hex && e == b'p' || !hex && !bin && e == b'e' {
        p += 1;
        if at(src, p) == b'+' || at(src, p) == b'-' {
            p += 1
        }
        let q = digits(p, false)?;
        if q == p {
            return Err(Bad(Error::MalformedFloat, start));
        }
        float = true;
        p = q;
    } else if hex && float {
        return Err(Bad(Error::MalformedFloat, start));
    }
    match at(src, p) | 32 {
        b'f' if float || !hex && !bin => return Ok((p + 1, FLOATLIT)),
        b'd' if float || !hex && !bin => return Ok((p + 1, DOUBLELIT)),
        _ if float => return Ok((p, DOUBLELIT)),
        _ => {}
    }
    if zero && !hex && !bin {
        let mut before = 0;
        for i in from..p {
            if src[i] > b'7' && src[i] != b'_' {
                return Err(Bad(Error::OctalDigit, start + before));
            }
            if src[i] != b'_' {
                before += 1
            }
        }
    }
    Ok(if at(src, p) | 32 == b'l' { (p + 1, LONGLIT) } else { (p, INTLIT) })
}

/// Replaces Unicode escapes (JLS 3.3). `map` gets (position in the result, position in the raw text)
/// after each escape, so that an error can still name the original column.
#[inline(never)]
pub fn decode(raw: &[u8], out: &mut Vec<u8>, map: &mut Vec<(u32, u32)>) -> Result<(), usize> {
    let mut p = 0;
    let mut high = 0u32; // a pending high surrogate, already written as three bytes
    let mut run = 0u32; // backslashes at the end of `out`
    let mut escaped = false; // the last character of `out` came from an escape
    while p < raw.len() {
        let b = at(raw, p);
        if b != b'\\' || at(raw, p + 1) != b'u' || !(escaped || run & 1 == 0) {
            out.push(b);
            p += 1;
            run = if b == b'\\' { run + 1 } else { 0 };
            escaped = false;
            high = 0;
            continue;
        }
        while at(raw, p + 1) == b'u' {
            p += 1
        }
        let mut v = 0u32;
        for k in 0..4 {
            let Some(d) = (at(raw, p + 1 + k) as char).to_digit(16) else {
                return Err(p + 1 + k);
            };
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
    Ok(())
}
