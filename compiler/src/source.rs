//! The files of one compilation, read into one text, one token array and one tree.
use crate::errors::Error;
use crate::lex::{self, PAD, Stop, Toks, at};
use crate::literal::{self, Values};
use crate::names::Names;
use crate::parse;
use crate::stored;
use crate::tok::*;
use crate::tree::Tree;
use alloc::vec::Vec;

#[derive(Clone, Copy)]
pub struct File<'a> {
    /// The name as it appears in messages and traces, such as `Main.java`.
    pub name: &'a [u8],
    pub text: &'a [u8],
}
/// Where a file is in the joined text.
struct Span {
    start: u32,
    end: u32,
    /// (position in the joined text, position in the file) after each Unicode escape.
    map: Vec<(u32, u32)>,
}
pub struct Diagnostic {
    pub error: Error,
    pub file: usize,
    /// Both count from 1. Columns count UTF-16 units, with tabs to the next multiple of 8, as `javac` does.
    pub line: u32,
    pub column: u32,
}

pub struct Program<'a> {
    pub files: &'a [File<'a>],
    spans: Vec<Span>,
    pub src: Vec<u8>,
    pub toks: Toks,
    pub names: Names,
    pub tree: Tree,
    pub values: Values,
    /// The `Unit` node of each file.
    pub units: Vec<usize>,
    /// The start of a module declaration in some file.
    pub module: Option<u32>,
    pub errors: Vec<(Error, u32)>,
}

/// Finds lines without reading a file from its start each time.
pub struct Lines<'p, 'a> {
    p: &'p Program<'a>,
    /// Where each line of a file starts, once it was asked for.
    starts: Vec<Vec<u32>>,
}
impl Lines<'_, '_> {
    pub fn line(&mut self, pos: u32) -> u32 {
        let f = self.p.file_of(pos);
        let span = &self.p.spans[f];
        if !span.map.is_empty() {
            return self.p.locate(pos).1;
        }
        if self.starts.is_empty() {
            self.starts.resize(self.p.files.len(), Vec::new())
        }
        let starts = &mut self.starts[f];
        if starts.is_empty() {
            let text = self.p.files[f].text;
            starts.push(0);
            for i in 0..text.len() {
                let b = text[i];
                if b == b'\n' || b == b'\r' && at(text, i + 1) != b'\n' {
                    starts.push(i as u32 + 1)
                }
            }
        }
        let target = pos - span.start;
        let (mut lo, mut hi) = (0, starts.len());
        while lo < hi {
            let mid = lo + (hi - lo) / 2;
            if starts[mid] <= target { lo = mid + 1 } else { hi = mid }
        }
        lo as u32
    }
}

/// Positions are 24 bits wide.
const MAX_SOURCE: usize = 1 << 23;

impl<'a> Program<'a> {
    /// `stored` is the library if that is not among the files, or nothing.
    pub fn read(files: &'a [File<'a>], stored: &[u8]) -> Program<'a> {
        let mut size = 0;
        for f in files {
            size += f.text.len() + PAD
        }
        let mut p = Program {
            files,
            spans: Vec::new(),
            src: Vec::with_capacity(size),
            toks: Toks::default(),
            names: Names::new(),
            tree: Tree::default(),
            values: Values::default(),
            units: Vec::new(),
            module: None,
            errors: Vec::new(),
        };
        stored::names(stored, &mut p.names);
        for f in files {
            p.file(f, size > MAX_SOURCE);
        }
        p
    }

    fn file(&mut self, f: &File, too_large: bool) {
        let start = self.src.len();
        let first = self.toks.len();
        let mut map = Vec::new();
        let mut error = None;
        let mut extra = None;
        if too_large {
            error = Some((Error::TooLarge, start as u32));
        } else {
            self.src.extend_from_slice(f.text);
            self.src.resize(start + f.text.len() + PAD, 0);
            let mut end = start + f.text.len();
            let mut r = lex::lex(&self.src, start, end, false, &mut self.toks, &mut self.names);
            if let Err(Stop::Decode) = r {
                self.toks.truncate(first);
                self.src.truncate(start);
                let bad = lex::decode(f.text, &mut self.src, &mut map).err();
                end = self.src.len();
                self.src.resize(end + PAD, 0);
                r = lex::lex(&self.src, start, end, true, &mut self.toks, &mut self.names);
                if let Some(p) = bad {
                    // Everything before the broken escape was read; an earlier error counts first. A comment or
                    // text that only ends here is none.
                    use Error::*;
                    let line = |q: usize| {
                        for b in &self.src[q..end] {
                            if matches!(b, b'\n' | b'\r') {
                                return true;
                            }
                        }
                        false
                    };
                    let cut = match r {
                        Ok(p) => p >= end,
                        Err(Stop::Bad(UnclosedComment | UnclosedText, _)) => true,
                        Err(Stop::Bad(UnclosedString, q)) => !line(q),
                        Err(Stop::Bad(UnclosedChar, q)) => !line(q) && !lex::character_ends(&self.src, q, end),
                        Err(Stop::Bad(HexNumber | BinaryNumber | BinaryDigit | MalformedFloat | Underscore, q)) => {
                            let start = self.toks.pos(self.toks.len() - lex::EOFS - 1) as usize;
                            lex::number_goes_on(&self.src[start..end], q - start)
                        }
                        Err(Stop::Bad(_, q)) => q >= end,
                        Err(Stop::Decode) => false,
                    };
                    if cut {
                        map.push((end as u32, p as u32));
                        r = Err(Stop::Bad(Error::UnicodeEscape, end));
                    }
                }
            }
            if let Err(Stop::Bad(e, p)) = r {
                error = Some((e, p as u32));
            }
            let eof = self.toks.len() - lex::EOFS;
            if self.module.is_none()
                && let Some(at) = self.module_start(first, eof)
            {
                self.module = Some(at)
            }
            let nodes = self.tree.len();
            // The parser may stop before the place where the lexer gave up, which can be a number.
            let last = self.toks.pos(eof.max(1) - 1) as usize;
            let bad = eof > first && lex::token_end(&self.src, last, self.toks.kind(eof - 1)) == last && !matches!(error, Some((Error::OctalDigit, _)));
            if let Some((e, p, at, invalid_yield)) = parse::parse(&self.src, &mut self.toks, &mut self.tree, first, eof)
                && error.is_none_or(|x| at < eof - usize::from(bad) && p < x.1)
            {
                error = Some((e, p));
                extra = invalid_yield.map(|pos| (Error::InvalidYield, pos));
            }
            if let Some((e, p)) = literal::read(&self.src, &mut self.toks, &self.tree, nodes, &mut self.values)
                && error.is_none_or(|x| p < x.1)
            {
                error = Some((e, p));
            }
        }
        self.units.push(self.tree.len().wrapping_sub(1));
        self.spans.push(Span {
            start: start as u32,
            end: self.src.len() as u32,
            map,
        });
        if let Some(error) = error {
            self.errors.push(error)
        }
        if let Some(extra) = extra {
            self.errors.push(extra)
        }
    }

    /// The start of a module declaration at the top of the file, after imports and annotations.
    fn module_start(&self, first: usize, eof: usize) -> Option<u32> {
        let mut i = first;
        loop {
            match self.toks.kind(i) {
                SEMI => i += 1,
                IMPORT => {
                    while i < eof && self.toks.kind(i) != SEMI {
                        i += 1
                    }
                    i += 1
                }
                AT => {
                    i += 1;
                    if self.toks.kind(i) != IDENT {
                        return None;
                    }
                    i += 1;
                    while self.toks.kind(i) == DOT && self.toks.kind(i + 1) == IDENT {
                        i += 2
                    }
                    if self.toks.kind(i) == LPAREN {
                        let c = self.toks.val(i) as usize;
                        if c == 0 {
                            return None;
                        }
                        i = c + 1
                    }
                }
                _ => break,
            }
        }
        let start = i;
        if self.toks.kind(i) == IDENT && self.names.get(self.toks.val(i)) == b"open" {
            i += 1
        }
        if self.toks.kind(i) != IDENT || self.names.get(self.toks.val(i)) != b"module" {
            return None;
        }
        i += 1;
        if self.toks.kind(i) != IDENT {
            return None;
        }
        i += 1;
        while self.toks.kind(i) == DOT && self.toks.kind(i + 1) == IDENT {
            i += 2
        }
        (self.toks.kind(i) == LBRACE).then(|| self.toks.pos(start))
    }
    /// Index of the file that holds a position.
    pub fn file_of(&self, pos: u32) -> usize {
        for i in 0..self.spans.len() {
            if pos < self.spans[i].end {
                return i;
            }
        }
        0
    }
    pub fn locate(&self, pos: u32) -> (usize, u32, u32) {
        let f = self.file_of(pos);
        let span = &self.spans[f];
        let mut raw = pos - span.start;
        for i in (0..span.map.len()).rev() {
            if span.map[i].0 <= pos {
                raw = pos - span.map[i].0 + span.map[i].1;
                break;
            }
        }
        let text = self.files[f].text;
        let raw = (raw as usize).min(text.len());
        let (mut line, mut start, mut p) = (1, 0, 0);
        while p < raw {
            let b = text[p];
            p += 1;
            if b == b'\r' && at(text, p) == b'\n' {
                if p == raw {
                    break;
                }
                p += 1;
            }
            if b == b'\n' || b == b'\r' {
                line += 1;
                start = p;
            }
        }
        let mut column = 0;
        for b in &text[start..raw.max(start)] {
            column = match b {
                b'\t' => column / 8 * 8 + 8,
                0x80..0xc0 => column,
                0xf0.. => column + 2,
                _ => column + 1,
            }
        }
        (f, line, column + 1)
    }
    /// The line of the JDK's own code that a comment like `//@428` in the library's source names, or 0.
    pub fn noted(&self, pos: u32) -> u32 {
        let f = self.file_of(pos);
        let text = &self.files[f].text[(pos - self.spans[f].start) as usize..];
        let mut end = 0;
        while end < text.len() && text[end] != b'\n' {
            end += 1;
        }
        let line = &text[..end];
        let mut at = line.len();
        for i in 0..line.len().saturating_sub(2) {
            if &line[i..i + 3] == b"//@" {
                at = i + 3;
                break;
            }
        }
        let mut n = 0;
        for d in &line[at..] {
            n = n * 10 + (*d - b'0') as u32;
        }
        n
    }
    /// For the lines of many positions.
    pub fn lines(&self) -> Lines<'_, 'a> {
        Lines { p: self, starts: Vec::new() }
    }
    pub fn diagnostics(&self) -> Vec<Diagnostic> {
        let mut all = Vec::with_capacity(self.errors.len());
        for i in 0..self.errors.len() {
            let (error, pos) = self.errors[i];
            let (file, line, column) = self.locate(pos);
            all.push(Diagnostic { error, file, line, column })
        }
        all
    }
}
