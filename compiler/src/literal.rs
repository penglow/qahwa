//! The values of literals. `javac` checks them while parsing, so their errors rank with syntax errors.
use crate::errors::Error;
use crate::lex::{Toks, at, token_end, utf8};
use crate::num;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// A constant. `byte`, `short`, `char` and `boolean` are kept as `int`.
#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Value {
    Int(i32),
    Long(i64),
    Float(f32),
    Double(f64),
    /// Index into the table of strings.
    Str(u32),
}

#[derive(Default)]
pub struct Values {
    pub v: Vec<Value>,
    /// Text in UTF-8, where a lone surrogate keeps its three-byte form.
    pub strings: Vec<Vec<u8>>,
}
impl Values {
    pub fn add(&mut self, v: Value) -> u32 {
        self.v.push(v);
        self.v.len() as u32 - 1
    }
    pub fn string(&mut self, s: Vec<u8>) -> Value {
        self.strings.push(s);
        Value::Str(self.strings.len() as u32 - 1)
    }
}

/// Works out every literal from node `from` on, in source order, and stores its index in the token.
pub fn read(src: &[u8], toks: &mut Toks, tree: &Tree, from: usize, values: &mut Values) -> Option<(Error, u32)> {
    for n in from..tree.len() {
        let kind = tree.kind(n);
        if !(LitInt..=LitText).contains(&kind) {
            continue;
        }
        let tok = tree.tok(n);
        let pos = toks.pos(tok);
        let start = pos as usize;
        let s = &src[start..token_end(src, start, toks.kind(tok))];
        // `-2147483648` is a minus and a number that is too large by itself.
        let negated = n + 1 < tree.len() && tree.kind(n + 1) == Unary && tree.tok(n + 1) + 1 == tok && toks.kind(tok - 1) == MINUS;
        let v = match kind {
            LitInt => match integer(s, 32, negated) {
                Ok(v) => Ok(Value::Int(v as i32)),
                Err(e) => Err(e),
            },
            LitLong => match integer(s, 64, negated) {
                Ok(v) => Ok(Value::Long(v as i64)),
                Err(e) => Err(e),
            },
            LitFloat => match float(s, &num::FLOAT) {
                Ok(v) => Ok(Value::Float(f32::from_bits(v as u32))),
                Err(e) => Err(e),
            },
            LitDouble => match float(s, &num::DOUBLE) {
                Ok(v) => Ok(Value::Double(f64::from_bits(v))),
                Err(e) => Err(e),
            },
            LitChar => {
                let mut out = Vec::new();
                unescape(s, 1, s.len() - 1, &mut out);
                Ok(Value::Int(utf8(&out, 0).0 as i32))
            }
            LitStr | LitText => {
                let mut out = Vec::new();
                if kind == LitStr {
                    out.reserve(s.len());
                    unescape(s, 1, s.len() - 1, &mut out);
                } else {
                    out = text_block(s)
                }
                if utf16_len(&out) > 65534 {
                    return Some((Error::LongString, pos));
                }
                if modified_len(&out) > 65534 {
                    return Some((Error::StringOverflow, 0));
                }
                Ok(values.string(out))
            }
            _ => unreachable!(),
        };
        match v {
            Ok(v) => {
                let i = values.add(v);
                toks.set_val(tok, i)
            }
            Err(e) => return Some((e, pos)),
        }
    }
    None
}

fn integer(s: &[u8], bits: u32, negated: bool) -> Result<u64, Error> {
    let (base, digits) = match s {
        [b'0', b'x' | b'X', d @ ..] => (16, d),
        [b'0', b'b' | b'B', d @ ..] => (2, d),
        [b'0', d @ ..] => (8, d),
        _ => (10, s),
    };
    let mut v = 0u64;
    for i in 0..digits.len() {
        let Some(d) = (digits[i] as char).to_digit(base) else { continue };
        v = v.checked_mul(base as u64).and_then(|v| v.checked_add(d as u64)).ok_or(Error::IntTooLarge)?;
    }
    let most = if base == 10 {
        (1u64 << (bits - 1)) - !negated as u64
    } else {
        u64::MAX >> (64 - bits)
    };
    if v > most { Err(Error::IntTooLarge) } else { Ok(v) }
}

fn float(s: &[u8], f: &num::Format) -> Result<u64, Error> {
    let (v, nonzero) = num::parse(s, f);
    if v == num::infinity(f) {
        Err(Error::FloatTooLarge)
    } else if v == 0 && nonzero {
        Err(Error::FloatTooSmall)
    } else {
        Ok(v)
    }
}

/// Length in Java's UTF-16 units.
pub fn utf16_len(data: &[u8]) -> usize {
    let mut n = 0;
    for i in 0..data.len() {
        let b = data[i];
        if b & 0xc0 != 0x80 {
            n += 1
        }
        if b >= 0xf0 {
            n += 1
        }
    }
    n
}
/// Length in the modified UTF-8 bytes that a class file's constant pool holds.
pub fn modified_len(data: &[u8]) -> usize {
    let mut n = data.len();
    for i in 0..data.len() {
        let b = data[i];
        if b == 0 {
            n += 1
        }
        if b >= 0xf0 {
            n += 2
        }
    }
    n
}

pub fn push_utf8(c: u32, out: &mut Vec<u8>) {
    match c {
        0..0x80 => out.push(c as u8),
        0x80..0x800 => {
            out.push(0xc0 | (c >> 6) as u8);
            out.push(0x80 | (c & 63) as u8);
        }
        0x800..0x10000 => {
            out.push(0xe0 | (c >> 12) as u8);
            out.push(0x80 | (c >> 6 & 63) as u8);
            out.push(0x80 | (c & 63) as u8);
        }
        _ => {
            out.push(0xf0 | (c >> 18) as u8);
            out.push(0x80 | (c >> 12 & 63) as u8);
            out.push(0x80 | (c >> 6 & 63) as u8);
            out.push(0x80 | (c & 63) as u8);
        }
    }
}

/// Copies `s[p..end]` with the escapes replaced. The lexer has checked them.
fn unescape(s: &[u8], mut p: usize, end: usize, out: &mut Vec<u8>) {
    while p < end {
        let b = s[p];
        p += 1;
        if b != b'\\' {
            out.push(b);
            continue;
        }
        let c = at(s, p);
        p += 1;
        match c {
            b'b' => out.push(8),
            b't' => out.push(9),
            b'n' => out.push(10),
            b'f' => out.push(12),
            b'r' => out.push(13),
            b's' => out.push(32),
            b'\n' => {}
            b'0'..=b'7' => {
                let mut v = (c - b'0') as u32;
                let most = if c <= b'3' { 2 } else { 1 };
                for _ in 0..most {
                    let d = at(s, p);
                    if p < end && matches!(d, b'0'..=b'7') {
                        v = v * 8 + (d - b'0') as u32;
                        p += 1;
                    } else {
                        break;
                    }
                }
                push_utf8(v, out)
            }
            _ => out.push(c),
        }
    }
}

/// How many bytes and characters of white space `l` starts with, or where the white space at its end starts.
fn blank(l: &[u8], end: bool) -> (usize, usize) {
    let (mut kept, mut count, mut i, mut stop, mut stopped) = (0, 0, 0, 0, false);
    while i < l.len() {
        let a = l[i];
        let (c, len) = if a < 0x80 {
            (a as u32, 1)
        } else if a < 0xe0 {
            if a < 0xc2 || i + 1 >= l.len() || l[i + 1] & 0xc0 != 0x80 {
                return (0, 0);
            }
            (((a & 0x1f) as u32) << 6 | (l[i + 1] & 0x3f) as u32, 2)
        } else if a < 0xf0 {
            if i + 2 >= l.len() {
                return (0, 0);
            }
            let (b, d) = (l[i + 1], l[i + 2]);
            let c = ((a & 0x0f) as u32) << 12 | ((b & 0x3f) as u32) << 6 | (d & 0x3f) as u32;
            if b & 0xc0 != 0x80 || d & 0xc0 != 0x80 || c < 0x800 || c >= 0xd800 && c < 0xe000 {
                return (0, 0);
            }
            (c, 3)
        } else if a < 0xf5 {
            if i + 3 >= l.len() {
                return (0, 0);
            }
            let (b, d, e) = (l[i + 1], l[i + 2], l[i + 3]);
            let c = ((a & 0x07) as u32) << 18 | ((b & 0x3f) as u32) << 12 | ((d & 0x3f) as u32) << 6 | (e & 0x3f) as u32;
            if b & 0xc0 != 0x80 || d & 0xc0 != 0x80 || e & 0xc0 != 0x80 || c < 0x10000 || c > 0x10ffff {
                return (0, 0);
            }
            (c, 4)
        } else {
            return (0, 0);
        };
        let blank = matches!(c, 0x09..=0x0d | 0x1c..=0x20 | 0x1680 | 0x2000..=0x2006 | 0x2008..=0x200a | 0x2028 | 0x2029 | 0x205f | 0x3000);
        if !stopped {
            if blank {
                count += 1
            } else if end {
                kept = i + len
            } else {
                stopped = true;
                stop = i
            }
        }
        i += len
    }
    (
        if end {
            kept
        } else if stopped {
            stop
        } else {
            l.len()
        },
        count,
    )
}
/// JLS 3.10.6: line ends become `\n`, the common indentation and trailing blanks go, then escapes.
fn text_block(s: &[u8]) -> Vec<u8> {
    let mut body = &s[3..s.len() - 3];
    let mut skip = 0;
    while skip < body.len() && body[skip] != b'\n' && body[skip] != b'\r' {
        skip += 1;
    }
    body = &body[skip..];
    body = if body.starts_with(b"\r\n") { &body[2..] } else { &body[1.min(body.len())..] };
    let mut text = Vec::with_capacity(body.len());
    for i in 0..body.len() {
        let b = body[i];
        match b {
            b'\r' => text.push(b'\n'),
            b'\n' if i > 0 && body[i - 1] == b'\r' => {}
            _ => text.push(b),
        }
    }
    let mut lines = Vec::new();
    let mut from = 0;
    for i in 0..text.len() {
        if text[i] == b'\n' {
            lines.push(&text[from..i]);
            from = i + 1
        }
    }
    lines.push(&text[from..]);
    let last = lines.len() - 1;
    let mut common = usize::MAX;
    for i in 0..lines.len() {
        let l = lines[i];
        let (kept, count) = blank(l, false);
        if i == last || kept < l.len() {
            common = common.min(count)
        }
    }
    let mut out = Vec::with_capacity(text.len());
    for i in 0..lines.len() {
        let l = lines[i];
        // A character of the indentation can take several bytes.
        let mut at = l.len();
        let mut seen = 0;
        for j in 0..l.len() {
            if l[j] & 0xc0 != 0x80 {
                if seen == common {
                    at = j;
                    break;
                }
                seen += 1
            }
        }
        let l = &l[at..];
        out.extend_from_slice(&l[..blank(l, true).0]);
        if i < last {
            out.push(b'\n')
        }
    }
    let mut done = Vec::with_capacity(out.len());
    unescape(&out, 0, out.len(), &mut done);
    done
}
