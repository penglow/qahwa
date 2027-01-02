//! The library in the compiler: the signatures of all its classes, which every compilation reads first,
//! and the checked code of its methods, which is unpacked when a program needs it.
//!
//! `compiler/store.rs` writes this form when the compiler is built. Numbers have seven bits per byte, the
//! lowest first. The code is the tree in prefix order: an operation, then its parts. What follows from the
//! parts, such as the type of `a + b`, is not stored.
use crate::check::*;
use crate::fold::*;
use crate::lambda::Lambda as Function;
use crate::literal::Value;
use crate::names::Names;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// In the place of a node: the rest is where its code is stored.
pub const STORED: usize = 1 << 31;

/// The unpacked library block: the library, then what is stored behind it.
#[derive(Clone, Copy, Default)]
pub struct Data {
    /// The library itself, from its first byte, as `Reader` reads it.
    pub all: &'static [u8],
    /// Names of the JDK that it has and we do not.
    pub jdk: &'static [u8],
    /// The characters outside ASCII that names may have.
    pub identifiers: &'static [u8],
    /// The keys of errors, one per line.
    pub keys: &'static [u8],
}
/// The bytes before `all` in the unpacked block hold the starts of the three parts behind it.
pub const HEAD: usize = 12;
#[cfg(not(target_arch = "wasm32"))]
fn number_at(block: &[u8], at: usize) -> usize {
    match block.get(at..).and_then(|b| b.first_chunk::<4>()) {
        Some(b) => u32::from_le_bytes(*b) as usize,
        None => 0,
    }
}
#[cfg(not(target_arch = "wasm32"))]
fn part(block: &'static [u8], from: usize, to: usize) -> &'static [u8] {
    if from <= to { block.get(from..to).unwrap_or(&[]) } else { &[] }
}
/// Separates the unpacked block into the library and the parts behind it.
#[cfg(not(target_arch = "wasm32"))]
pub fn open(block: &'static [u8]) -> Data {
    if block.len() < HEAD {
        return Data::default();
    }
    let (jdk, identifiers, keys) = (number_at(block, 0), number_at(block, 4), number_at(block, 8));
    Data {
        all: part(block, HEAD, jdk),
        jdk: part(block, jdk, identifiers),
        identifiers: part(block, identifiers, keys),
        keys: part(block, keys, block.len()),
    }
}
/// Puts the library and the parts behind it together, with their starts before them. The build script calls this.
#[cfg(not(target_arch = "wasm32"))]
#[allow(dead_code)]
pub fn join(library: &[u8], jdk: &[u8], identifiers: &[u8], keys: &[u8]) -> Vec<u8> {
    let jdk_at = HEAD + library.len();
    let identifiers_at = jdk_at + jdk.len();
    let keys_at = identifiers_at + identifiers.len();
    let mut out = Vec::with_capacity(keys_at + keys.len());
    for n in [jdk_at, identifiers_at, keys_at] {
        out.extend_from_slice(&(n as u32).to_le_bytes())
    }
    out.extend_from_slice(library);
    out.extend_from_slice(jdk);
    out.extend_from_slice(identifiers);
    out.extend_from_slice(keys);
    out
}

macro_rules! ops {
    ($($n:ident $size:expr;)*) => { ops!(@ 0; $($n $size;)*); };
    (@ $i:expr; $h:ident $s:expr; $($t:tt)*) => { #[allow(dead_code)] pub const $h: u8 = $i; ops!(@ $i + $s; $($t)*); };
    (@ $i:expr;) => {  };
}
// The number behind a name is how many operations it stands for: the lowest is for the first operator or
// for the number 0.
ops! {
    // Constants: whole numbers of any type, those of type `int`, the others.
    O_WHOLE 1; O_INT 1; O_FLOAT 1; O_DOUBLE 1; O_STRING 1; O_CHAR 1; O_NULL 1;
    // Small numbers, from -1 on.
    O_NUMBER 18;
    O_LOCAL 1; O_LOCALS 16;
    O_FIELD 1; O_OF 1; O_LENGTH 1; O_INDEX 1; O_THIS 1; O_SUPER 1;
    O_CALL 1; O_ON 1; O_CALL_ANY 1; O_CONSTRUCT 2; O_NEW 1; O_NEW_ANY 1;
    O_ARRAY 1; O_ARRAYS 1; O_FILLED 1;
    // + - ! ~
    O_UNARY 4;
    // ++x --x x++ x--
    O_COUNT 4;
    O_BINARY 19; O_ASSIGN 12;
    // Without and with parentheses around them.
    O_COND 2; O_CHOOSE 2;
    O_CAST 1; O_IS 1; O_LAMBDA 1;
    // The line in the JDK's own code, for stack traces, and then what is on it.
    O_LINE 1;
    // Statements. An expression in the place of one is a statement too.
    O_BLOCK 1; O_VAR 1; O_VAR_SET 1; O_VAR_CONST 1; O_VARS 1;
    O_IF 1; O_IF_ELSE 1; O_WHILE 1; O_DO 1; O_FOR 1; O_EACH 1; O_LABEL 1; O_THROW 1; O_TRY 1;
    O_BREAK 1; O_CONTINUE 1; O_YIELD 1; O_RETURN 1; O_LEAVE 1; O_SWITCH 1; O_DEFAULT 1; O_EMPTY 1;
}
/// Bits in the first number of `O_CALL_ANY` and `O_NEW_ANY`, whose rest is how many arguments there are.
pub const WITH_OBJECT: u32 = 4;

pub struct Reader<'a> {
    pub all: &'a [u8],
    pub at: usize,
}
impl<'a> Reader<'a> {
    fn new(all: &'a [u8], at: usize) -> Reader<'a> {
        Reader { all, at }
    }
    fn byte(&mut self) -> u8 {
        self.at += 1;
        self.all.get(self.at - 1).copied().unwrap_or(0)
    }
    fn long(&mut self) -> u64 {
        let (mut v, mut shift) = (0, 0);
        loop {
            let b = self.byte();
            v |= ((b & 127) as u64) << (shift & 63);
            shift += 7;
            if b < 128 {
                return v;
            }
        }
    }
    fn number(&mut self) -> u32 {
        self.long() as u32
    }
    #[inline(never)]
    fn numbers(&mut self, count: usize) -> Vec<u32> {
        let mut values = Vec::with_capacity(count);
        self.numbers_into(count, &mut values);
        values
    }
    #[inline(never)]
    fn numbers_into(&mut self, count: usize, values: &mut Vec<u32>) {
        for _ in 0..count {
            values.push(self.number())
        }
    }
    /// A number with a sign, which is its lowest bit.
    fn signed(&mut self) -> i64 {
        let v = self.long();
        (v >> 1) as i64 ^ -((v & 1) as i64)
    }
    fn bytes(&mut self, n: usize) -> &'a [u8] {
        self.at += n;
        self.all.get(self.at - n..self.at).unwrap_or(&[])
    }
    fn text(&mut self) -> &'a [u8] {
        let n = self.number() as usize;
        self.bytes(n)
    }
    /// 0 for `NONE`.
    fn maybe(&mut self) -> u32 {
        self.number().wrapping_sub(1)
    }
}
/// Enters the names of the library, which come first in front-coded sorted order and get the first numbers.
pub fn names(library: &[u8], names: &mut Names) {
    let mut r = Reader::new(library, 0);
    let mut buf = Vec::with_capacity(128);
    for _ in 0..r.number() {
        let same = (r.number() as usize).min(buf.len());
        let rest = r.number() as usize;
        buf.truncate(same);
        buf.extend_from_slice(r.bytes(rest));
        let len = buf.len();
        buf.resize(len + 8, 0);
        names.intern(&buf, 0, len);
        buf.truncate(len)
    }
}

/// Room for the members of the library and of a program of usual size, so that the lists are not copied while they grow.
const ROOM: usize = 2048;

// The lowest bits of the first number of a shape.
pub const CODE: u32 = 1;
pub const METHOD: u32 = 2;
pub const PLAIN: u32 = 4;

impl Checker<'_, '_> {
    /// A token for library code that no stack trace shows. The ones beside it are the same.
    pub fn nowhere(&self) -> usize {
        match self.stored.signs {
            // The library is there as sources. Reserve the closing token for calls with no line.
            0 if self.stored.made > 0 => self.stored.made - 2,
            0 => self.p.toks.len() - 2,
            signs => signs + 1,
        }
    }
    /// The line of the JDK that a call in the library stands for, or 0.
    pub fn library_line(&self, tok: usize) -> u32 {
        // Without a stored library, its sources say it. That is only for tests.
        #[cfg(not(target_arch = "wasm32"))]
        if self.stored.signs == 0 {
            if tok.abs_diff(self.nowhere()) <= 1 {
                return 0;
            }
            return self.p.noted(self.p.toks.pos(tok));
        }
        self.p.toks.val(tok)
    }
    /// Enters the classes of the library with their members.
    pub fn read_library(&mut self, library: &'static [u8]) {
        let r = &mut Reader::new(library, 0);
        for _ in 0..r.number() {
            r.number();
            r.text();
        }
        self.stored.signs = self.p.toks.signs();
        let count = r.number();
        for id in 0..count {
            let (name, package) = (r.maybe(), r.maybe());
            let (flags, outer, own) = (r.number(), r.maybe(), r.number() as usize);
            // For the methods that only pass a call on.
            let line = r.number();
            let tok = if line > 0 { self.p.toks.line(line) } else { self.nowhere() };
            self.new_class(Class {
                name,
                package,
                flags: flags as u16,
                sort: (flags >> 16) as u8,
                outer,
                own,
                tok,
                library: true,
                file: self.library,
                state: 2,
                checked: true,
                next: self.class_of[name as usize],
                ..Class::default()
            });
            self.class_of[name as usize] = id;
        }
        // Any name will do for a type parameter.
        let vars = r.number();
        self.g.vars.reserve(ROOM);
        self.types.reserve(ROOM);
        self.arrays.reserve(ROOM);
        for _ in 0..vars {
            self.new_var(0);
        }
        let mut var = 0;
        for id in 0..count as usize {
            let (own, outer, flags) = (self.classes[id].own as u32, self.classes[id].outer, self.classes[id].flags);
            let mut params: Vec<u32> = Vec::new();
            for p in var..var + own {
                params.push(p)
            }
            var += own;
            if outer != NONE && flags & STAT == 0 {
                params.extend_from_slice(&self.classes[outer as usize].params)
            }
            self.classes[id].params = params
        }
        let mut scratch: Vec<u32> = Vec::new();
        for _ in 0..r.number() {
            let first = r.number();
            let rest = first >> 2;
            match first & 3 {
                0 => _ = self.array_of(rest),
                1 => _ = self.wild((rest & 3) as u8, rest >> 2),
                2 => {
                    let count = self.classes[rest as usize].params.len();
                    scratch.clear();
                    r.numbers_into(count, &mut scratch);
                    self.generic(rest, &scratch);
                }
                _ => {
                    scratch.clear();
                    r.numbers_into(rest as usize, &mut scratch);
                    self.made(Kind::Mix(0), &scratch);
                }
            }
        }
        for v in 0..vars {
            self.g.vars[v as usize].upper = r.number()
        }
        for id in 0..count {
            let count = r.number();
            let direct = r.numbers(count as usize);
            let mut all: Vec<u32> = Vec::new();
            let mut sup = if id == OBJECT { NONE } else { OBJECT };
            for i in 0..direct.len() {
                let c = self.base(direct[i]);
                if i == 0 && !self.has(c, FACE) {
                    sup = c;
                } else {
                    all.push(c);
                }
            }
            let x = &mut self.classes[id as usize];
            (x.sup, x.interfaces, x.direct) = (sup, all, direct);
        }
        // The boxes come before what is above them; all others come after it.
        let last = (T_STRING - T_OBJECT + T_BOOL + 1).min(count);
        for part in 0..3 {
            let (from, to) = match part {
                0 => (0u32, 1),
                1 => (last, count),
                _ => (1, last),
            };
            for id in from..to {
                self.above[id as usize] = self.all_above(id);
                self.classes[id as usize].rank = self.rank(id);
                let mut found = false;
                for i in 0..self.above[id as usize].len() {
                    let c = self.above[id as usize][i];
                    if !self.classes[c as usize].params.is_empty() {
                        found = true;
                        break;
                    }
                }
                if found {
                    self.classes[id as usize].unset = true
                }
            }
        }
        let texts = r.text();
        (self.stored.all, self.stored.texts) = (library, texts);
        self.params.reserve(ROOM);
        self.members.reserve(ROOM);
        let (mut methods, mut fields) = (0, 0);
        for x in &mut self.classes[..count as usize] {
            x.firsts = (fields, methods);
            x.unread = Some(Unread { at: 0, var });
            methods += r.number();
            fields += r.number();
            var += r.number();
        }
        let offsets_at = r.at;
        for _ in 0..count {
            r.number();
        }
        let members_at = r.at;
        r.at = offsets_at;
        for x in &mut self.classes[..count as usize] {
            if let Some(u) = &mut x.unread {
                u.at = members_at + r.number() as usize
            }
        }
        let none = || Method { name: NONE, ..Method::default() };
        self.methods.resize_with(methods as usize, none);
        self.fields.resize_with(fields as usize, Var::default);
        // Loops over an `Iterable` call their methods without looking for them.
        let roots = [OBJECT, ITERABLE, ITERATOR];
        for i in 0..roots.len() {
            let c = roots[i];
            if c < count {
                self.read(c)
            }
        }
    }
    /// Reads the members that a class of the library declares or inherits, unless that has happened. Everything that
    /// looks for members of a class calls this first.
    pub fn read(&mut self, class: u32) {
        for i in 0..self.above[class as usize].len() {
            let c = self.above[class as usize][i];
            if let Some(from) = self.classes[c as usize].unread.take() {
                self.read_own(c, from)
            }
        }
    }
    /// The first method of a class with this name, or `NONE`.
    #[inline(never)]
    pub fn method_named(&mut self, class: u32, name: u32) -> u32 {
        self.read(class);
        for m in 0..self.methods.len() {
            if self.methods[m].class == class && self.methods[m].name == name {
                return m as u32;
            }
        }
        NONE
    }
    /// Reads those of the class that this method or field belongs to. Stored code only names the member.
    fn read_owner(&mut self, member: u32, field: bool) {
        let known = if field {
            self.fields[member as usize].name
        } else {
            self.methods[member as usize].name
        };
        if known == NONE {
            let first = |x: &Class| if field { x.firsts.0 } else { x.firsts.1 };
            let (mut left, mut right) = (0, self.classes.len());
            while left < right {
                let mid = left + (right - left) / 2;
                if first(&self.classes[mid]) <= member { left = mid + 1 } else { right = mid }
            }
            self.read(left as u32 - 1)
        }
    }
    fn read_own(&mut self, class: u32, from: Unread) {
        #[cfg(target_arch = "wasm32")]
        {
            self.stored.all = crate::web::need_members(from.at);
        }
        let r = &mut Reader::new(self.stored.all, from.at);
        let start = self.members.len();
        let mut var = from.var;
        let (mut field, mut method) = self.classes[class as usize].firsts;
        for _ in 0..r.number() {
            let kind = r.number();
            if kind & (CODE | METHOD | PLAIN) == 0 {
                self.members.push(Member::Class(r.number()));
                continue;
            }
            let (flags, ty) = ((kind >> 3) as u16, r.number());
            let first = self.params.len();
            let (mut throws, mut own) = (Vec::new(), 0);
            if kind & METHOD != 0 {
                let count = r.number();
                if count & 1 != 0 {
                    own = r.number()
                }
                r.numbers_into((count >> 2) as usize, &mut self.params);
                if count & 2 != 0 {
                    let count = r.number();
                    throws = r.numbers(count as usize)
                }
            }
            let name = r.number();
            let mut node = NOWHERE;
            if kind & CODE != 0 {
                let size = r.number() as usize;
                node = STORED + r.at;
                r.at += size
            }
            // In the lists by name the highest number comes first.
            if kind & METHOD == 0 {
                let (mut before, mut next) = (NONE, self.field_of[name as usize]);
                while next != NONE && next > field {
                    (before, next) = (next, self.fields[next as usize].next)
                }
                match before {
                    NONE => self.field_of[name as usize] = field,
                    b => self.fields[b as usize].next = field,
                }
                self.fields[field as usize] = Var {
                    name,
                    ty,
                    flags,
                    node,
                    class,
                    next,
                    ..Var::default()
                };
                self.members.push(Member::Field(field));
                field += 1;
                continue;
            }
            let (mut before, mut next) = (NONE, self.method_of[name as usize]);
            while next != NONE && next > method {
                (before, next) = (next, self.methods[next as usize].next)
            }
            match before {
                NONE => self.method_of[name as usize] = method,
                b => self.methods[b as usize].next = method,
            }
            let mut vars = Vec::new();
            for v in var..var + own {
                vars.push(v)
            }
            self.methods[method as usize] = Method {
                class,
                name,
                node,
                params: (first, self.params.len()),
                ret: ty,
                throws,
                vars,
                flags,
                next,
                ..Method::default()
            };
            var += own;
            self.members.push(Member::Method(method));
            method += 1
        }
        self.classes[class as usize].members = (start, self.members.len());
        if self.erasing {
            self.erase_members(class)
        }
    }
    /// Unpacks the first value of a field.
    pub fn unpack_field(&mut self, f: u32) {
        let v = &self.fields[f as usize];
        let (class, from) = (v.class, self.p.tree.len());
        let mut u = Unpacker::new(self, class, v.node);
        u.code();
        u.push(VarDecl, 0, from, ERR, f | FIELD);
        self.fields[f as usize].node = self.p.tree.len() - 1;
    }
    /// Unpacks a method: its parameters, its body, and the declaration.
    pub fn unpack_method(&mut self, m: u32) {
        let x = &self.methods[m as usize];
        let (class, params, ctor, from) = (x.class, x.params, x.name == self.words.init, self.p.tree.len());
        let mut u = Unpacker::new(self, class, x.node);
        if ctor {
            let sup = u.r.maybe();
            u.c.methods[m as usize].sup = (sup != NONE).then_some(sup);
        }
        for i in params.0..params.1 {
            let (name, ty) = (u.r.number(), u.c.params[i]);
            let from = u.c.p.tree.len();
            u.local(Param, name, ty, 0, from);
        }
        u.code();
        let call = u.call;
        u.push(Method, 0, from, ERR, m);
        let end = self.p.tree.len() - 1;
        let x = &mut self.methods[m as usize];
        (x.node, x.body, x.call) = (end, Some(end - 1), call);
    }
}
/// Where the members of a class are stored that nobody has asked for yet, and the first type parameter of its methods.
#[derive(Clone, Copy)]
pub struct Unread {
    at: usize,
    var: u32,
}
/// The stored code of the library, and what it needs in the tables of a compilation.
#[derive(Default, Clone, Copy)]
pub struct Stored {
    all: &'static [u8],
    texts: &'static [u8],
    /// The first of the tokens that stand for the operators in stored code: one of each kind.
    pub signs: usize,
    /// The same for the methods of records if the library is there as sources, which is only for tests; else 0.
    pub made: usize,
}

/// Turns the stored form of one method or value into nodes at the end of the tree.
struct Unpacker<'x, 'p, 'a> {
    c: &'x mut Checker<'p, 'a>,
    r: Reader<'static>,
    class: u32,
    first_field: u32,
    first_method: u32,
    first_local: u32,
    /// How many statements are open that `break`, `continue` or `yield` can name.
    depth: u32,
    /// Those statements that name one: their nodes, and how many others lie around it.
    jumps: Vec<(usize, u32)>,
    call: Option<usize>,
    /// The token for the line in the JDK's own code.
    line: usize,
}
impl<'x, 'p, 'a> Unpacker<'x, 'p, 'a> {
    fn new(c: &'x mut Checker<'p, 'a>, class: u32, at: usize) -> Self {
        let r = Reader::new(c.stored.all, at - STORED);
        let first_local = c.locals.len() as u32;
        let (first_field, first_method) = c.firsts(class);
        let line = c.nowhere();
        Unpacker {
            c,
            r,
            class,
            first_field,
            first_method,
            first_local,
            depth: 0,
            jumps: Vec::new(),
            call: None,
            line,
        }
    }
    fn push(&mut self, kind: u8, sign: u8, from: usize, ty: Ty, sym: u32) -> usize {
        let c = &mut *self.c;
        let tok = if sign == 0 { self.line } else { c.stored.signs + sign as usize };
        c.p.tree.node(kind, tok, from);
        c.ty.push(ty);
        c.sym.push(sym);
        c.marks.push(0);
        c.cst.push(0);
        c.p.tree.len() - 1
    }
    fn leaf(&mut self, kind: u8) {
        let from = self.len();
        self.push(kind, 0, from, ERR, NONE);
    }
    fn len(&self) -> usize {
        self.c.p.tree.len()
    }
    /// The type of the node that ends before `end`.
    fn ty(&self, end: usize) -> Ty {
        self.c.ty[end - 1]
    }
    fn constant(&mut self, ty: Ty, v: Value) {
        let from = self.len();
        let n = self.push(if ty == T_STRING { LitStr } else { LitInt }, 0, from, ty, NONE);
        self.c.set(n, v)
    }
    fn local(&mut self, kind: u8, name: u32, ty: Ty, flags: u16, from: usize) {
        let id = self.enter_local(name, ty, flags);
        self.c.locals[id].node = self.push(kind, 0, from, ERR, id as u32);
    }
    #[inline(never)]
    fn enter_local(&mut self, name: u32, ty: Ty, flags: u16) -> usize {
        let id = self.c.locals.len();
        self.c.locals.push(Var {
            name,
            ty,
            flags,
            class: self.class,
            ..Var::default()
        });
        id
    }
    /// The number of a member of the class itself, whose first one is given, or of any class.
    fn member(&mut self, first: u32) -> u32 {
        let v = self.r.number();
        if v & 1 != 0 { v >> 1 } else { first + (v >> 1) }
    }
    fn method(&mut self) -> u32 {
        let m = self.member(self.first_method);
        self.c.read_owner(m, false);
        m
    }
    fn many(&mut self, count: u32) {
        for _ in 0..count {
            self.code();
        }
    }
    fn args(&mut self, count: u32) {
        let from = self.len();
        self.many(count);
        self.push(Args, 0, from, ERR, NONE);
    }
    fn params(&self, m: u32) -> u32 {
        self.c.types_of(m).len() as u32
    }
    /// The parts of a statement that can be left, and then the statement.
    fn target(&mut self, kind: u8, from: usize, ty: Ty, sym: u32, parts: impl FnOnce(&mut Self)) {
        self.depth += 1;
        parts(self);
        self.end_target(kind, from, ty, sym)
    }
    #[inline(never)]
    fn end_target(&mut self, kind: u8, from: usize, ty: Ty, sym: u32) {
        self.depth -= 1;
        let n = self.push(kind, 0, from, ty, sym);
        let mut kept = 0;
        for i in 0..self.jumps.len() {
            let (jump, to) = self.jumps[i];
            if to != self.depth {
                self.jumps[kept] = (jump, to);
                kept += 1;
                continue;
            }
            self.c.sym[jump] = n as u32;
            if self.c.kind(jump) == Continue {
                self.c.sym[n] = 1 // the loop needs a place to continue at
            }
        }
        self.jumps.truncate(kept);
    }
    fn switch(&mut self, kind: u8, from: usize, ty: Ty) {
        self.code();
        self.leaf(SwitchMark);
        self.target(kind, from, ty, 0, |u| {
            for _ in 0..u.r.number() {
                let from = u.len();
                let labels = u.r.number();
                u.many(labels >> 1);
                u.leaf(CaseMark);
                let arrow = labels & 1 != 0;
                let count = if arrow { 1 } else { u.r.number() };
                u.statements(count);
                u.push(if arrow { CaseArrow } else { CaseGroup }, 0, from, ERR, NONE);
            }
        });
    }
    fn statements(&mut self, count: u32) {
        for _ in 0..count {
            self.statement()
        }
    }
    fn statement(&mut self) {
        let from = self.len();
        if self.code() {
            // The line has ended with the expression, but its first part still knows it.
            let line = self.c.p.tree.tok(from);
            let around = core::mem::replace(&mut self.line, line);
            self.push(ExprStmt, 0, from, ERR, NONE);
            self.line = around
        }
    }
    fn variable(&mut self, op: u8) {
        let from = self.len();
        let (name, ty) = (self.r.number(), self.r.number());
        // It gets its number before those in its first value.
        let id = self.enter_local(name, ty, if op == O_VAR { 0 } else { HAS_INIT });
        if op != O_VAR {
            self.code();
        }
        if op == O_VAR_CONST
            && let Some(v) = self.c.value(self.len() - 1)
        {
            self.c.locals[id].cst = self.c.p.values.add(convert(v, ty)) + 1
        }
        self.c.locals[id].node = self.push(VarDecl, 0, from, ERR, id as u32);
    }
    /// A text is made of pieces: new bytes, or some that are there already in another one.
    fn text(&mut self) -> Vec<u8> {
        let mut r = Reader::new(self.c.stored.texts, self.r.number() as usize);
        let mut text = Vec::new();
        loop {
            let piece = r.number();
            let size = (piece >> 2) as usize;
            text.extend_from_slice(if piece & 1 == 0 {
                r.bytes(size)
            } else {
                let at = r.number() as usize;
                Reader::new(r.all, at).bytes(size)
            });
            if piece & 2 == 0 {
                return text;
            }
        }
    }
    fn field(&mut self, kind: u8, from: usize) {
        let f = self.member(self.first_field);
        self.c.read_owner(f, true);
        let ty = self.c.fields[f as usize].ty;
        self.push(kind, 0, from, ty, f | FIELD);
    }
    /// The type of a call's result. The `clone` of an array gives the type of the array.
    fn call(&mut self, from: usize, m: u32, object: Ty, marks: u8) -> usize {
        let x = &self.c.methods[m as usize];
        let ty = if x.name == self.c.words.clone && self.c.element(object) != ERR {
            object
        } else {
            x.ret
        };
        let n = self.push(Call, 0, from, ty, m);
        self.c.marks[n] = marks;
        n
    }
    /// Unpacks one operation with its parts, and returns whether it is an expression.
    fn code(&mut self) -> bool {
        let from = self.len();
        let op = self.r.byte();
        // The operator of a group, or the number that the operation stands for.
        let nth = |first: u8| op - first;
        match op {
            O_LINE => {
                let line = self.r.number();
                let line = self.c.p.toks.line(line);
                let around = core::mem::replace(&mut self.line, line);
                let expression = self.code();
                self.line = around;
                return expression;
            }
            O_WHOLE => {
                let ty = self.r.number();
                let v = self.r.signed();
                self.constant(
                    ty,
                    if ty > T_INT && ty != T_BOOL {
                        convert(Value::Long(v), ty)
                    } else {
                        Value::Int(v as i32)
                    },
                )
            }
            O_INT => {
                let v = self.r.signed() as i32;
                self.constant(T_INT, Value::Int(v))
            }
            O_NUMBER..O_LOCAL => self.constant(T_INT, Value::Int(nth(O_NUMBER) as i32 - 1)),
            O_CHAR => {
                let v = self.r.number() as i32;
                self.constant(T_CHAR, Value::Int(v))
            }
            O_FLOAT | O_DOUBLE => {
                let (ty, value) = if op == O_FLOAT {
                    (T_FLOAT, Value::Float(self.r.bytes(4).try_into().map_or(0.0, f32::from_le_bytes)))
                } else {
                    (T_DOUBLE, Value::Double(self.r.bytes(8).try_into().map_or(0.0, f64::from_le_bytes)))
                };
                self.constant(ty, value);
            }
            O_STRING => {
                let text = self.text();
                let v = self.c.p.values.string(text);
                self.constant(T_STRING, v)
            }
            O_NULL => _ = self.push(LitNull, 0, from, T_NULL, NONE),
            O_LOCAL..O_FIELD => {
                let l = self.first_local + if op == O_LOCAL { self.r.number() } else { nth(O_LOCALS) as u32 };
                let ty = self.c.locals[l as usize].ty;
                self.push(Name, 0, from, ty, l);
            }
            O_FIELD => self.field(Name, from),
            O_OF => {
                self.code();
                self.field(FieldGet, from)
            }
            O_LENGTH => {
                self.code();
                self.push(FieldGet, 0, from, T_INT, LENGTH);
            }
            O_INDEX => {
                self.code();
                let ty = self.c.element(self.ty(self.len()));
                self.code();
                self.push(Index, 0, from, ty, NONE);
            }
            O_THIS => {
                let ty = self.c.classes[self.class as usize].ty;
                self.push(This, 0, from, ty, NONE);
            }
            O_SUPER => self.leaf(Super),
            O_CALL | O_ON | O_CALL_ANY => {
                let m = self.method();
                let how = if op == O_CALL_ANY { self.r.number() } else { 0 };
                let object = if op == O_ON || how & WITH_OBJECT != 0 {
                    self.code();
                    self.ty(self.len())
                } else {
                    ERR
                };
                self.args(if op == O_CALL_ANY { how >> 3 } else { self.params(m) });
                self.call(from, m, object, SPREAD * (how & 1) as u8 | EXACT * (how >> 1 & 1) as u8);
            }
            // `this(...)`, `super(...)`
            O_CONSTRUCT..O_NEW => {
                let m = self.method();
                self.args(self.params(m));
                let sign = if op == O_CONSTRUCT { THIS } else { SUPER };
                self.call = Some(self.push(Call, sign, from, T_VOID, m));
            }
            O_NEW | O_NEW_ANY => {
                let m = self.method();
                let count = if op == O_NEW { self.params(m) } else { self.r.number() };
                self.args(count);
                let ty = self.c.classes[self.c.methods[m as usize].class as usize].ty;
                let n = self.push(New, 0, from, ty, m);
                self.c.marks[n] = if op == O_NEW { 0 } else { SPREAD };
            }
            O_ARRAY | O_ARRAYS => {
                let ty = self.r.number();
                for _ in 0..if op == O_ARRAY { 1 } else { self.r.number() } {
                    let from = self.len();
                    self.code();
                    self.push(DimExpr, 0, from, ERR, NONE);
                }
                self.push(NewArray, 0, from, ty, NONE);
            }
            O_FILLED => {
                let (ty, count) = (self.r.number(), self.r.number());
                self.many(count);
                self.push(ArrayInit, 0, from, ty, NONE);
            }
            O_UNARY..O_BINARY => {
                self.code();
                let ty = self.ty(self.len());
                let (kind, sign, ty) = if op < O_COUNT {
                    let sign = [PLUS, MINUS, BANG, TILDE][nth(O_UNARY) as usize];
                    (Unary, sign, if ty == T_BOOL { ty } else { promote(ty) })
                } else {
                    let kind = if nth(O_COUNT) < 2 { PreInc } else { PostInc };
                    (kind, PLUSPLUS + nth(O_COUNT) % 2, ty)
                };
                self.push(kind, sign, from, ty, NONE);
            }
            O_BINARY..O_ASSIGN => {
                let sign = PLUS + nth(O_BINARY);
                self.code();
                let left = self.ty(self.len());
                match sign {
                    ANDAND => self.leaf(AndMark),
                    OROR => self.leaf(OrMark),
                    _ => {}
                }
                self.code();
                let ty = operator(sign, left, self.ty(self.len())).map_or(ERR, |t| t.1);
                let kind = match sign {
                    ANDAND => And,
                    OROR => Or,
                    SHR => BinShr,
                    USHR => BinUshr,
                    GE => BinGe,
                    _ => Binary,
                };
                self.push(kind, sign, from, ty, NONE);
            }
            O_ASSIGN..O_COND => {
                self.code();
                let ty = self.ty(self.len());
                self.code();
                let kind = if op == O_ASSIGN { Assign } else { AssignOp };
                self.push(kind, ASSIGN + nth(O_ASSIGN), from, ty, NONE);
            }
            O_COND..O_CAST => {
                let ty = self.r.number();
                let paren = if op < O_CHOOSE {
                    self.code();
                    self.leaf(CondMark);
                    self.code();
                    self.leaf(CondElse);
                    self.code();
                    self.push(Cond, 0, from, ty, NONE);
                    op != O_COND
                } else {
                    self.switch(SwitchExpr, from, ty);
                    op != O_CHOOSE
                };
                if paren {
                    self.c.p.tree.mark_paren(self.len() - 1, 0)
                }
            }
            O_CAST => {
                let ty = self.r.number();
                self.code();
                self.push(Cast, 0, from, ty, NONE);
            }
            O_IS => {
                let ty = self.r.number();
                self.code();
                let end = self.len();
                self.push(TyName, 0, end, ty, NONE);
                self.push(InstanceOf, 0, from, T_BOOL, NONE);
            }
            O_LAMBDA => {
                let (to, name) = (self.r.number(), self.r.number());
                for _ in 0..self.r.number() {
                    let (name, ty, from) = (self.r.number(), self.r.number(), self.len());
                    self.local(Param, name, ty, 0, from);
                }
                self.push(Params, 0, from, ERR, NONE);
                self.leaf(LambdaMark);
                self.code();
                let id = self.c.lambdas.len() as u32;
                let ty = self.c.erased(to);
                let node = self.push(Lambda, 0, from, ty, id);
                self.c.lambdas.push(Function::stored(node, to, name));
            }
            _ => {
                self.other(op, from);
                return false;
            }
        }
        true
    }
    /// The statements.
    fn other(&mut self, op: u8, from: usize) {
        match op {
            O_BLOCK => {
                self.leaf(BlockMark);
                let count = self.r.number();
                self.statements(count);
                self.push(Block, 0, from, ERR, NONE);
            }
            O_VAR..=O_VAR_CONST => {
                self.variable(op);
                self.push(LocalVar, 0, from, ERR, NONE);
            }
            O_VARS => {
                for _ in 0..self.r.number() {
                    let op = self.r.byte();
                    self.variable(op)
                }
                self.push(LocalVar, 0, from, ERR, NONE);
            }
            O_IF | O_IF_ELSE => {
                self.code();
                self.leaf(ThenMark);
                self.statement();
                if op == O_IF_ELSE {
                    self.leaf(ElseMark);
                    self.statement()
                }
                self.push(If, 0, from, ERR, NONE);
            }
            O_WHILE | O_DO => self.target(if op == O_WHILE { While } else { Do }, from, ERR, NONE, |u| {
                u.leaf(LoopMark);
                if op == O_WHILE {
                    u.code();
                } else {
                    u.statement();
                }
                u.leaf(BodyMark);
                if op == O_WHILE {
                    u.statement();
                } else {
                    u.code();
                }
            }),
            O_FOR => self.target(For, from, ERR, NONE, |u| {
                let head = u.r.number();
                if head < 2 {
                    u.leaf(ForNone)
                }
                u.statements(head >> 1);
                u.leaf(LoopMark);
                if head & 1 == 0 {
                    u.leaf(ForNone)
                } else {
                    u.code();
                }
                u.leaf(BodyMark);
                let from = u.len();
                let count = u.r.number();
                u.statements(count);
                u.push(ForUpdate, 0, from, ERR, NONE);
                u.statement()
            }),
            O_EACH => self.target(ForEach, from, ERR, NONE, |u| {
                let (name, ty) = (u.r.number(), u.r.number());
                u.local(Param, name, ty, 0, from);
                u.code();
                u.leaf(BodyMark);
                u.statement()
            }),
            O_LABEL => self.target(Label, from, ERR, NONE, |u| u.statement()),
            O_BREAK | O_CONTINUE | O_YIELD => {
                let to = self.depth - 1 - self.r.number();
                if op == O_YIELD {
                    self.code();
                }
                let n = self.push([Break, Continue, Yield][(op - O_BREAK) as usize], 0, from, ERR, NONE);
                self.jumps.push((n, to))
            }
            O_RETURN | O_THROW => {
                self.code();
                self.push(if op == O_RETURN { Return } else { Throw }, 0, from, ERR, NONE);
            }
            O_TRY => {
                let shape = self.r.number();
                self.statement();
                for _ in 0..shape >> 1 {
                    let first = self.len();
                    let (name, ty) = (self.r.number(), self.r.number());
                    self.push(TyName, 0, first, ty, NONE);
                    self.local(Param, name, ty, 0, first);
                    self.statement();
                    self.push(Catch, 0, first, ERR, NONE);
                }
                if shape & 1 != 0 {
                    let first = self.len();
                    self.statement();
                    self.push(Finally, 0, first, ERR, NONE);
                }
                self.push(Try, 0, from, ERR, NONE);
            }
            O_LEAVE => self.leaf(ReturnVoid),
            O_SWITCH => self.switch(Switch, from, ERR),
            O_DEFAULT => self.leaf(CaseDefault),
            _ => self.leaf(Empty),
        }
    }
}
