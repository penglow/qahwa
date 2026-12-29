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
            LitInt => integer(s, 32, negated).map(|v| Value::Int(v as i32)),
            LitLong => integer(s, 64, negated).map(|v| Value::Long(v as i64)),
            LitFloat => float(s, &num::FLOAT).map(|v| Value::Float(f32::from_bits(v as u32))),
            LitDouble => float(s, &num::DOUBLE).map(|v| Value::Double(f64::from_bits(v))),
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
    for d in digits.iter().filter_map(|b| (*b as char).to_digit(base)) {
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
    data.iter().filter(|b| (**b & 0xc0) != 0x80).count() + data.iter().filter(|b| **b >= 0xf0).count()
}
/// Length in the modified UTF-8 bytes that a class file's constant pool holds.
pub fn modified_len(data: &[u8]) -> usize {
    data.len() + data.iter().filter(|b| **b == 0).count() + 2 * data.iter().filter(|b| **b >= 0xf0).count()
}

pub fn push_utf8(c: u32, out: &mut Vec<u8>) {
    match c {
        0..0x80 => out.push(c as u8),
        0x80..0x800 => out.extend([0xc0 | (c >> 6) as u8, 0x80 | (c & 63) as u8]),
        0x800..0x10000 => out.extend([0xe0 | (c >> 12) as u8, 0x80 | (c >> 6 & 63) as u8, 0x80 | (c & 63) as u8]),
        _ => out.extend([0xf0 | (c >> 18) as u8, 0x80 | (c >> 12 & 63) as u8, 0x80 | (c >> 6 & 63) as u8, 0x80 | (c & 63) as u8]),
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
    let (mut kept, mut count) = (0, 0);
    let text = core::str::from_utf8(l).unwrap_or_default();
    for (i, c) in text.char_indices() {
        let blank = matches!(c, '\t'..='\r' | '\x1c'..=' ' | '\u{1680}' | '\u{2000}'..='\u{200a}' | '\u{2028}' | '\u{2029}' | '\u{205f}' | '\u{3000}') && c != '\u{2007}';
        match (blank, end) {
            (true, _) => count += 1,
            (false, false) => return (i, count),
            (false, true) => kept = i + c.len_utf8(),
        }
    }
    (if end { kept } else { l.len() }, count)
}
/// JLS 3.10.6: line ends become `\n`, the common indentation and trailing blanks go, then escapes.
fn text_block(s: &[u8]) -> Vec<u8> {
    let mut body = &s[3..s.len() - 3];
    let skip = body.iter().position(|b| *b == b'\n' || *b == b'\r').unwrap_or(0);
    body = &body[skip..];
    body = if body.starts_with(b"\r\n") { &body[2..] } else { &body[1.min(body.len())..] };
    let mut text = Vec::with_capacity(body.len());
    for (i, b) in body.iter().enumerate() {
        match b {
            b'\r' => text.push(b'\n'),
            b'\n' if i > 0 && body[i - 1] == b'\r' => {}
            _ => text.push(*b),
        }
    }
    let lines: Vec<&[u8]> = text.split(|b| *b == b'\n').collect();
    let indent = |l: &[u8]| blank(l, false);
    let last = lines.len() - 1;
    let common = lines
        .iter()
        .enumerate()
        .filter(|(i, l)| *i == last || indent(l).0 < l.len())
        .map(|(_, l)| indent(l).1)
        .min()
        .unwrap_or(0);
    let mut out = Vec::with_capacity(text.len());
    for (i, l) in lines.iter().enumerate() {
        // A character of the indentation can take several bytes.
        let l = l.iter().enumerate().filter(|(_, b)| **b & 0xc0 != 0x80).nth(common).map_or(&[][..], |(i, _)| &l[i..]);
        out.extend_from_slice(&l[..blank(l, true).0]);
        if i < last {
            out.push(b'\n')
        }
    }
    let mut done = Vec::with_capacity(out.len());
    unescape(&out, 0, out.len(), &mut done);
    done
}
