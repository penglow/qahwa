//! The checked tree to WebAssembly. Java's control flow is structured, so every statement becomes blocks
//! and branches directly.
use crate::check::*;
use crate::exceptions::{Exit, Guard, Regions};
use crate::fold::*;
use crate::link::{Func, HOST, Links, Need, may_throw, static_code, triggers};
use crate::literal::Value;
use crate::matching::Row;
use crate::names::Names;
use crate::objects::Cold;
use crate::parse::place;
use crate::tok::{AMP, BANG, EQ, GE, GT, LE, LT, MINUS, NE, PERCENT, PLUS, SHL, SHR, SLASH, SUPER, TILDE, USHR};
use crate::tree::*;
use crate::types::*;
use crate::wasm::*;
use alloc::vec::Vec;

/// Where string constants start; the library's fixed buffers are below.
pub const CONSTANTS: u32 = 8360;
/// The tag of an exception.
pub const FAILED: u32 = 0;

/// Whether a jump table for these cases, which are in order, is not much larger than their number.
fn dense(cases: &[(i32, u32)]) -> bool {
    match cases {
        [first, .., last] => cases.len() >= 4 && last.0 as i64 - (first.0 as i64) < cases.len() as i64 * 4,
        _ => false,
    }
}
/// Marks a line in `sites` that is one of the JDK's own code.
const LIBRARY: u32 = 1 << 31;
/// How many places a variable of this type takes in the JVM.
pub fn places(t: Ty) -> u32 {
    if matches!(t, T_LONG | T_DOUBLE) { 2 } else { 1 }
}
fn is_complex(k: u8) -> bool {
    matches!(k, And | Or)
}

/// A place that `break`, `continue` and `yield` can jump to, as the depth of its block.
pub struct Target {
    pub node: usize,
    pub end: u32,
    pub again: u32,
    /// How many loops had ended before it.
    pub ended: u32,
}
/// Things numbered while code is written, because only code that is written needs them.
#[derive(Default)]
pub struct Shared {
    pub types: Types,
    pub globals: List,
    /// The global of a static field, or the place of another one in its struct.
    pub field: Vec<u32>,
    /// By class: 1 before its initializers run, 2 if they failed, else 0.
    started: Vec<u32>,
    /// The texts of constants and messages, where each is, and the global of its `String`.
    pub constants: Names,
    pub addresses: Vec<u32>,
    pub strings: Vec<u32>,
    /// For each of these texts the global with the string that `intern` gives for it, once it was used.
    pub interned: Vec<u32>,
    /// For each lambda or reference that keeps nothing the global with its object.
    pub only: Vec<u32>,
    /// What lies in memory from the start, and what arrays are filled from.
    pub data: Vec<u8>,
    pub values: Vec<u8>,
    /// Where the names of the classes are listed.
    pub names: Option<u32>,
    /// Where the facts of each class number are.
    pub facts: Option<u32>,
    /// The table of isInstance answers, if it was asked for.
    pub instance: Option<u32>,
}
/// A loop that counts through an array.
struct Count {
    node: usize,
    /// The first value of the counter.
    start: usize,
    /// The variable with the limit, or `NONE` if it is the length itself.
    limit: u32,
    array: u32,
    counter: u32,
    /// The limit as `sum` gives it.
    end: Option<(u32, i32)>,
}
/// A loop inside another one, as a function of its own: the engine can go on with better code at its next call,
/// but never inside a loop that runs.
#[derive(Default)]
struct Apart {
    /// The place in `funcs` of the function that it belongs to.
    owner: usize,
    params: Vec<W>,
    results: Vec<W>,
    locals: Vec<W>,
    code: Vec<u8>,
    sites: Vec<(u32, u32)>,
}
/// What `split` puts aside.
pub struct Part {
    /// The locals with the rounds of a call, those that are left, and the way out.
    size: u32,
    rounds: u32,
    way: u32,
    /// If the condition is simple: its variable, its operator and the local with the limit of a call.
    limit: Option<(u32, u8, u32)>,
    /// The condition, and the token that its failures are reported at.
    cond: (usize, usize),
    free: Vec<(W, u32)>,
    code: Vec<u8>,
    sites: Vec<(u32, u32)>,
    cold: Vec<(Cold, usize)>,
    solid: Vec<(usize, u32)>,
    depth: u32,
    locals: usize,
}
pub struct Emitter<'c, 'p, 'a> {
    pub c: &'c mut Checker<'p, 'a>,
    pub l: &'c mut Links,
    pub s: Shared,
    pub imports: u32,

    // The function being written.
    pub code: Vec<u8>,
    locals: Vec<W>,
    pub params: u32,
    /// The types of the parameters.
    takes: Vec<W>,
    /// Where a loop that is written as a function names a local, and which.
    uses: Vec<(usize, u32)>,
    /// Is the code in such a loop?
    looped: bool,
    /// The place in `funcs` of the function being written.
    owner: usize,
    aparts: Vec<Apart>,
    /// How many loops have ended.
    ended: u32,
    /// Has the local been set since it was last emptied?
    full: Vec<bool>,
    /// The type of the functions, the type of the array and its global, for each array of functions.
    pub arrays: Vec<(u32, u32, u32)>,
    /// How many of them, at the start of a `new`, are for hidden fields.
    first: u32,
    /// Locals whose scope has ended, by type.
    free: Vec<(W, u32)>,
    pub scope: Vec<(W, u32)>,
    pub depth: u32,
    pub targets: Vec<Target>,
    pub class: u32,
    /// For each variable with an array that a loop looks into but does not replace, the local with its raw
    /// array; else `NONE`.
    pub raws: Vec<u32>,
    /// The first node of the lambda whose code this is.
    pub lambda: Option<usize>,
    /// The newest place that gives each variable a value.
    changed: Vec<usize>,
    /// The variables that only get a value where they are declared.
    pub fixed: Vec<bool>,
    /// Those of them that were checked for null, and how deep in blocks. A check holds up to the end of its
    /// block.
    pub solid: Vec<(usize, u32)>,
    /// For each variable that starts as the length of an array variable, that variable.
    sizes: Vec<u32>,
    /// Each variable that starts as a new array, and its length: a variable, and what is added to it.
    lengths: Vec<(u32, (u32, i32))>,
    /// The rows `a[i + 1]` that the loops around keep: the variables `a` and `i`, the number, and the local with the raw
    /// array of the row, or null if there is none.
    pub rows: Vec<(u32, (u32, i32), u32)>,
    counts: Vec<Count>,
    /// The arrays and counters of the loops around the code: such a counter fits the array.
    pub fits: Vec<(u32, u32)>,
    /// The local with `this`.
    pub this: u32,
    /// Whether the function gives `this` back, because it is a `new`.
    pub creates: bool,
    /// How many places the JVM would use for the variables so far. Its messages name some by number.
    pub places: u32,
    /// How many variables of patterns stay after the last statement.
    stay: u32,
    /// Is the next statement in the head of a loop?
    head: bool,
    /// Do the variables of the patterns here have their places already?
    hosted: bool,
    /// Has the program such variables at all?
    patterned: bool,
    /// The last node of the code that `loops` has looked at.
    pub root: usize,
    /// The ways out of the function by a failure, and the token whose line each reports.
    pub cold: Vec<(Cold, usize)>,
    pub regions: Regions,
    /// The global with the bytes that are left on the stack, or `NONE` if nothing could notice that it is full.
    left: u32,
    /// The locals with its value before the function, and inside. `NONE` for a function that does not count, and
    /// the second for one without a `try`.
    frame: (u32, u32),
    /// The most values that wait during a call.
    waiting: u32,
    /// Those with a `finally` that the code is in.
    pub guards: Vec<Guard>,
    /// The result type of the method.
    pub ret: Ty,
    /// The same as the function declares it, which can be more general for a lambda.
    pub gives: Ty,
    /// The token whose line a failure is reported at.
    pub mark: usize,
    /// (offset in this function, token) of every call that can be part of a stack trace.
    sites: Vec<(u32, u32)>,
    /// The functions of the library that a trace shows.
    named: Vec<u32>,
    /// The newest `local.set`: its start and end in `code`, and the local.
    last_set: (usize, usize, u32),
    /// The same for a static field with a number, and its type.
    pub last_store: (usize, usize, u32, W),
    /// The newest cast that lets null through: its start and end in `code`, and the type.
    last_cast: (usize, usize, W),
    /// The newest rest of a division by a power of two: its start and end in `code`, and its lowest bits.
    last_rest: (usize, usize, i64),
    spine: Vec<usize>,
    /// The switch expression being written, and the type its results are converted to.
    switch_ty: (usize, Ty),
    /// The newest whole condition or selector of a statement, and the parenthesis before it.
    whole: (usize, usize),
    /// Nodes whose values are in variables that `javac` adds, and the places of these.
    pub hidden: Vec<(usize, u32)>,
}

pub fn emit(c: &mut Checker, l: &mut Links) -> Vec<u8> {
    let mut s = Shared {
        field: alloc::vec![NONE; c.fields.len()],
        started: alloc::vec![NONE; c.classes.len()],
        ..Shared::default()
    };
    s.types.lowest = l.lowest.clone();
    s.types.packed = l.packed.clone();
    s.types.changed.resize(c.fields.len(), false);
    let imports = l.host.count_ones();
    let mut e = Emitter {
        c,
        l,
        s,
        imports,
        code: Vec::new(),
        locals: Vec::new(),
        params: 0,
        takes: Vec::new(),
        uses: Vec::new(),
        looped: false,
        owner: 0,
        aparts: Vec::new(),
        ended: 0,
        full: Vec::new(),
        arrays: Vec::new(),
        first: 0,
        free: Vec::new(),
        scope: Vec::new(),
        depth: 0,
        targets: Vec::new(),
        class: NONE,
        raws: Vec::new(),
        lambda: None,
        changed: Vec::new(),
        fixed: Vec::new(),
        solid: Vec::new(),
        sizes: Vec::new(),
        lengths: Vec::new(),
        rows: Vec::new(),
        counts: Vec::new(),
        fits: Vec::new(),
        this: 0,
        creates: false,
        places: 0,
        stay: 0,
        head: false,
        hosted: false,
        patterned: false,
        root: 0,
        cold: Vec::new(),
        regions: Regions::default(),
        left: NONE,
        frame: (NONE, NONE),
        waiting: 0,
        guards: Vec::new(),
        ret: T_VOID,
        gives: T_VOID,
        mark: 0,
        sites: Vec::new(),
        named: Vec::new(),
        last_set: (0, usize::MAX, 0),
        last_store: (0, usize::MAX, 0, I32),
        last_cast: (0, usize::MAX, 0),
        last_rest: (0, usize::MAX, 0),
        spine: Vec::new(),
        switch_ty: (usize::MAX, T_VOID),
        whole: (usize::MAX, 0),
        hidden: Vec::new(),
    };
    e.raws.resize(e.c.locals.len(), NONE);
    e.changed.resize(e.c.locals.len(), 0);
    e.fixed.resize(e.c.locals.len(), false);
    e.sizes.resize(e.c.locals.len(), NONE);
    e.module()
}

impl Emitter<'_, '_, '_> {
    fn module(&mut self) -> Vec<u8> {
        let mut imports = List::default();
        // The parameters and results of `HOST`.
        let types: [(&[W], &[W]); HOST.len()] = [
            (&[I32, I32, I32], &[]),
            (&[], &[EXTERNREF]),
            (&[EXTERNREF, I32, I32, I32], &[I32]),
            (&[I32], &[]),
            (&[I32], &[F64]),
            (&[], &[F64]),
            (&[I32, I32], &[I32]),
        ];
        for i in 0..types.len() {
            let (p, r) = types[i];
            if self.l.host >> i & 1 != 0 {
                imports.next();
                name(&mut imports.bytes, b"host");
                name(&mut imports.bytes, HOST[i]);
                imports.bytes.push(0);
                let t = self.s.types.function(p, r);
                unsigned(&mut imports.bytes, t);
            }
        }
        if self.l.needs[Need::Overflow as usize] != NONE {
            self.left = self.global(I32, Some(Value::Int(0)))
        }
        self.tables();
        let mut functions = List::default();
        let mut code = List::default();
        let mut starts = Vec::new();
        let mut sites = Vec::new();
        for i in 0..self.l.funcs.len() {
            self.regions.known.clear();
            let (values, aparts) = (self.s.values.len(), self.aparts.len());
            self.owner = i;
            let (mut params, mut results) = self.function(self.l.funcs[i]);
            let mut found = false;
            for j in 0..self.regions.found.len() {
                if self.regions.found[j] > 0 {
                    found = true;
                    break;
                }
            }
            if found {
                self.regions.known = core::mem::take(&mut self.regions.found);
                self.s.values.truncate(values);
                self.aparts.truncate(aparts);
                (params, results) = self.function(self.l.funcs[i])
            }
            // The engines' limit.
            if self.locals.len() + params.len() > 50_000 {
                self.c.todo("a method with this many variables", self.mark.min(self.c.p.tree.len() - 1));
            }
            if self.frame.0 != NONE {
                self.spend(params.len() as u32)
            }
            let own = Apart {
                owner: i,
                params,
                results,
                locals: core::mem::take(&mut self.locals),
                code: core::mem::take(&mut self.code),
                sites: core::mem::take(&mut self.sites),
            };
            self.write(&own, i, &mut functions, &mut code, &mut starts, &mut sites);
            // The next function reuses the memory.
            (self.locals, self.code, self.sites) = (own.locals, own.code, own.sites);
            self.sites.clear()
        }
        let last = self.l.funcs.len() as u32 - 1;
        let aparts = core::mem::take(&mut self.aparts);
        for a in aparts {
            self.l.funcs.push(self.l.funcs[a.owner]);
            self.write(&a, self.l.funcs.len() - 1, &mut functions, &mut code, &mut starts, &mut sites);
        }

        let mut out = Vec::with_capacity(code.bytes.len() + self.s.data.len() + 512);
        out.extend_from_slice(b"\0asm\x01\0\0\0");
        let mut tags = List::default();
        if self.l.throws {
            tags.next();
            tags.bytes.push(0);
            let thrown = self.thrown();
            let t = self.s.types.function(&[thrown], &[]);
            unsigned(&mut tags.bytes, t);
        }
        self.s.types.section(self.c, &mut out);
        section(&mut out, 2, &imports);
        section(&mut out, 3, &functions);
        let mut memory = List::default();
        memory.next();
        memory.bytes.push(0);
        unsigned(&mut memory.bytes, (CONSTANTS + self.s.data.len() as u32).div_ceil(1 << 16));
        section(&mut out, 5, &memory);
        section(&mut out, 13, &tags);
        section(&mut out, 6, &self.s.globals);
        let mut exports = List::default();
        let run = self.index(last);
        let flush = self.index(self.l.method[self.l.flush as usize]);
        for (n, kind, i) in [("memory", 2, 0), ("run", 0, run), ("flush", 0, flush), ("probe", 0, run - 1), ("left", 3, self.left)] {
            if self.left == NONE && matches!(n, "probe" | "left") {
                continue;
            }
            exports.next();
            name(&mut exports.bytes, n.as_bytes());
            exports.bytes.push(kind);
            unsigned(&mut exports.bytes, i);
        }
        section(&mut out, 7, &exports);
        let mut data = List::default();
        if !(self.s.data.is_empty() && self.s.values.is_empty()) {
            data.next();
            data.bytes.extend_from_slice(&[0, I32_CONST]);
            signed(&mut data.bytes, CONSTANTS as i64);
            data.bytes.push(END);
            name(&mut data.bytes, &self.s.data);
        }
        if !self.s.values.is_empty() {
            data.next();
            data.bytes.push(1);
            name(&mut data.bytes, &self.s.values);
            // The number of data segments, which code that uses one needs to know first.
            out.extend_from_slice(&[12, 1, 2]);
        }
        section(&mut out, 10, &code);
        let start = (out.len() - code.bytes.len()) as u32;
        section(&mut out, 11, &data);
        self.positions(&mut out, start, &sites);
        out
    }
    /// Adds the function at `i` in `funcs` to the module.
    fn write(&mut self, f: &Apart, i: usize, functions: &mut List, code: &mut List, starts: &mut Vec<u32>, sites: &mut Vec<(u32, u32)>) {
        let t = self.s.types.function(&f.params, &f.results);
        functions.next();
        unsigned(&mut functions.bytes, t);
        // Neighbouring locals of one type are declared together.
        let mut locals = Vec::new();
        let mut groups = 0;
        let mut at = 0;
        while at < f.locals.len() {
            let ty = f.locals[at];
            let mut end = at + 1;
            while end < f.locals.len() && f.locals[end] == ty {
                end += 1;
            }
            unsigned(&mut locals, (end - at) as u32);
            value_type(&mut locals, ty);
            groups += 1;
            at = end;
        }
        let mut head = Vec::new();
        unsigned(&mut head, groups);
        head.extend_from_slice(&locals);
        code.next();
        unsigned(&mut code.bytes, (head.len() + f.code.len()) as u32);
        code.bytes.extend_from_slice(&head);
        let start = code.bytes.len() as u32;
        code.bytes.extend_from_slice(&f.code);
        starts.push(start);
        let own = self.shown(self.l.funcs[i]);
        for j in 0..f.sites.len() {
            let (at, tok) = f.sites[j];
            match own {
                Some((class, _)) if self.c.classes[class as usize].library => {
                    let line = self.c.library_line(tok as usize);
                    if line > 0 {
                        self.named.push(i as u32);
                        sites.push((start + at, line | LIBRARY))
                    }
                }
                Some(_) if tok as usize != self.c.nowhere() => sites.push((start + at, tok)),
                _ => {}
            }
        }
    }
    /// The class and method that a stack trace names for a function, if it does not leave it out. A static
    /// initializer has the method `NONE`.
    fn shown(&self, f: Func) -> Option<(u32, u32)> {
        let method = |m: u32| (self.c.methods[m as usize].class, self.c.methods[m as usize].name);
        let (class, name) = match f {
            Func::Method(m) => match self.l.closure(m) {
                Some(k) => (self.l.closures[k].class, self.l.names[k]),
                None => match self.bridge(m) {
                    Some((_, _, NONE)) => return None,
                    Some((_, _, face)) => (face, method(m).1),
                    None => method(m),
                },
            },
            Func::Create(m) if self.l.method[m as usize] == NONE => method(m),
            Func::Static(c) => (c, NONE),
            _ => return None,
        };
        (name != NONE || matches!(f, Func::Static(_))).then_some((class, name))
    }
    /// Is this code of the library? Its tokens only say lines, so there is nothing next to them.
    pub fn in_library(&self) -> bool {
        self.class != NONE && self.c.classes[self.class as usize].library
    }
    /// The custom section for stack traces. The names of the program's files; then for every function its name, or
    /// nothing if a trace leaves it out, its file, and more for a constructor of an exception; then the offset and line of every call, as
    /// differences to the one before. Of the library, only calls on a line that the JDK shows are there.
    fn positions(&self, out: &mut Vec<u8>, start: u32, sites: &[(u32, u32)]) {
        let mut b = Vec::new();
        name(&mut b, b"java");
        unsigned(&mut b, self.c.library as u32);
        for f in &self.c.p.files[..self.c.library] {
            name(&mut b, f.name)
        }
        unsigned(&mut b, self.imports);
        unsigned(&mut b, self.l.funcs.len() as u32);
        for i in 0..self.l.funcs.len() {
            let f = self.l.funcs[i];
            let Some((class, method)) = self.shown(f) else {
                b.push(0);
                continue;
            };
            if self.c.classes[class as usize].library && self.named.binary_search(&(i as u32)).is_err() {
                b.push(0);
                continue;
            }
            let mut full = self.c.full_name(class);
            full.push(b'.');
            full.extend_from_slice(if method == NONE { b"<clinit>" } else { self.c.p.names.get(method) });
            name(&mut b, &full);
            // The library's files are not in the list.
            let file = self.c.classes[class as usize].file.min(self.c.library) as u32;
            let made = method == self.c.words.init || method != NONE && self.c.p.names.get(method) == b"fillInStackTrace";
            let made = made && self.c.above[class as usize].contains(&self.c.throwable);
            unsigned(&mut b, file << 1 | made as u32);
            if made {
                // The stack of an exception starts below the code that made it: the numbers of the classes that
                // this code makes, and how many they are.
                let (mut pos, mut count) = (0, 0);
                for j in 0..self.l.order.len() {
                    let t = self.l.order[j];
                    if self.c.class_type(t).is_some_and(|c| self.c.above[c as usize].contains(&class)) {
                        if count == 0 {
                            pos = j;
                        }
                        count += 1;
                    }
                }
                unsigned(&mut b, pos as u32);
                unsigned(&mut b, count as u32);
            }
        }
        unsigned(&mut b, sites.len() as u32);
        let mut lines = self.c.p.lines();
        let (mut offset, mut line) = (0, 0);
        for (at, tok) in sites {
            let l = if tok & LIBRARY != 0 {
                tok & !LIBRARY
            } else {
                lines.line(self.c.p.toks.pos(*tok as usize))
            };
            unsigned(&mut b, start + at - offset);
            signed(&mut b, l as i64 - line);
            offset = start + at;
            line = l as i64;
        }
        out.push(0);
        name(out, &b);
    }

    // ---- small pieces ----

    /// Keeps the places that stay solid in the block that ends, or starts, here.
    fn keep_solid(&mut self, inclusive: bool) {
        let mut kept = 0;
        for i in 0..self.solid.len() {
            let s = self.solid[i];
            if s.1 < self.depth || inclusive && s.1 == self.depth {
                self.solid[kept] = s;
                kept += 1;
            }
        }
        self.solid.truncate(kept);
    }
    /// The bridge of method `m`, if it has one.
    fn bridge(&self, m: u32) -> Option<(u32, u32, u32)> {
        for i in 0..self.l.bridges.len() {
            let b = self.l.bridges[i];
            if b.0 == m {
                return Some(b);
            }
        }
        None
    }
    /// The position of the first node of kind `kind` in `nodes`.
    fn kind_at(&self, nodes: &[usize], kind: u8) -> Option<usize> {
        for i in 0..nodes.len() {
            if self.c.kind(nodes[i]) == kind {
                return Some(i);
            }
        }
        None
    }
    pub fn op(&mut self, op: u8) {
        self.code.push(op);
        if op == ELSE {
            self.keep_solid(false)
        }
    }
    /// An instruction for structs or arrays.
    pub fn gc(&mut self, op: u8, args: &[u32]) {
        let start = self.code.len();
        self.code.extend_from_slice(&[GC, op]);
        for (i, a) in args.iter().enumerate() {
            // Where a type like `null` could stand, the number of a type has a sign.
            if op >= REF_TEST && (op != BR_ON_CAST || i > 1) {
                heap_type(&mut self.code, *a)
            } else {
                unsigned(&mut self.code, *a)
            }
        }
        if op == REF_CAST_NULL {
            self.last_cast = (start, self.code.len(), args[0])
        }
    }
    /// Jumps out if the object on the stack is null. A cast right before it comes after the jump: then the engine
    /// looks for null only once.
    pub fn null_to(&mut self, label: u32) {
        let (start, end, w) = self.last_cast;
        let casts = end == self.code.len();
        if casts {
            self.code.truncate(start)
        }
        self.arg(BR_ON_NULL, label);
        if casts {
            self.gc(REF_CAST, &[w])
        }
    }
    pub fn arg(&mut self, op: u8, v: u32) {
        // Setting a local and reading it again is one instruction.
        if op == LOCAL_GET && self.last_set.1 == self.code.len() && self.last_set.2 == v {
            self.code[self.last_set.0] = LOCAL_TEE;
            return self.last_set.1 = usize::MAX;
        }
        // A static field that was just set is not read again.
        if op == GLOBAL_GET && self.last_store.1 == self.code.len() && self.last_store.2 == v {
            let (start, _, _, w) = self.last_store;
            self.code.truncate(start);
            let value = self.take(w);
            self.arg(LOCAL_TEE, value);
            self.arg(GLOBAL_SET, v);
            self.arg(LOCAL_GET, value);
            return self.give(w, value);
        }
        let start = self.code.len();
        self.code.push(op);
        if self.looped && matches!(op, LOCAL_GET..=LOCAL_TEE) {
            // Always two bytes, so that `join` can put another number there.
            self.uses.push((start, v));
            self.code.extend_from_slice(&[v as u8 | 0x80, (v >> 7) as u8 & 0x7f]);
            if v >> 14 != 0 {
                self.c.todo("a method with this many variables", self.mark.min(self.c.p.tree.len() - 1));
            }
        } else {
            unsigned(&mut self.code, v)
        }
        if op == LOCAL_SET {
            self.last_set = (start, self.code.len(), v)
        }
        if matches!(op, LOCAL_SET | LOCAL_TEE) {
            let v = v as usize;
            if v >= self.full.len() {
                self.full.resize(v + 1, false)
            }
            self.full[v] = true
        }
    }
    pub fn int(&mut self, v: i32) {
        self.code.push(I32_CONST);
        signed(&mut self.code, v as i64);
    }
    pub fn index(&self, func: u32) -> u32 {
        self.imports + func
    }
    pub fn open(&mut self, op: u8, ty: W) -> u32 {
        self.code.push(op);
        value_type(&mut self.code, ty);
        self.depth += 1;
        self.depth
    }
    pub fn end(&mut self) {
        self.code.push(END);
        self.depth -= 1;
        self.keep_solid(true);
    }
    pub fn br(&mut self, op: u8, label: u32) {
        self.arg(op, self.depth - label)
    }
    /// Notes that the next instruction is a call that belongs in stack traces.
    pub fn site(&mut self) {
        self.sites.push((self.code.len() as u32, self.mark as u32));
    }
    pub fn call(&mut self, func: u32) {
        if func == NONE {
            // The linker did not see that this is needed.
            self.c.todo("this combination", self.c.p.tree.len() - 1);
            return;
        }
        self.site();
        self.arg(CALL, self.index(func));
    }
    pub fn call_method(&mut self, m: u32) {
        self.call(self.l.method.get(m as usize).copied().unwrap_or(NONE))
    }
    pub fn needed(&mut self, n: Need) {
        self.call_method(self.l.needs[n as usize])
    }
    pub fn wasm(&mut self, t: Ty) -> W {
        self.s.types.value(self.c, t)
    }
    pub fn take(&mut self, ty: W) -> u32 {
        let mut i = self.free.len();
        while i > 0 {
            i -= 1;
            if self.free[i].0 == ty {
                return self.free.swap_remove(i).1;
            }
        }
        self.locals.push(ty);
        self.params + self.locals.len() as u32 - 1
    }
    pub fn give(&mut self, ty: W, local: u32) {
        self.free.push((ty, local))
    }
    pub fn leave(&mut self, depth: usize) {
        while self.scope.len() > depth {
            if let Some(l) = self.scope.pop() {
                // Another variable can get this local.
                let mut kept = 0;
                for i in 0..self.solid.len() {
                    let v = self.solid[i].0;
                    if self.c.locals[v].slot != l.1 && self.raws[v] != l.1 {
                        self.solid[kept] = self.solid[i];
                        kept += 1;
                    }
                }
                self.solid.truncate(kept);
                self.free.push(l)
            }
        }
    }
    /// Empties the locals that are free, at the end of a round: the first code of an engine keeps what they refer to until
    /// the function ends, and a collector would copy it again and again. Not earlier, because V8 would keep a local that
    /// was just set in a register for the whole next loop.
    fn empty(&mut self) {
        for i in 0..self.free.len() {
            let (w, local) = self.free[i];
            if w & (REF | SOLID) == REF && self.full.get(local as usize) == Some(&true) {
                self.zero(w);
                self.arg(LOCAL_SET, local);
                self.full[local as usize] = false
            }
        }
    }
    pub fn constant(&mut self, v: Value) {
        match v {
            Value::Int(i) => self.int(i),
            Value::Long(i) => {
                self.code.push(I64_CONST);
                signed(&mut self.code, i);
            }
            // Every NaN is written the same way, whatever machine the compiler runs on.
            Value::Float(f) => {
                self.code.push(F32_CONST);
                let bits = if f.is_nan() { 0x7fc0_0000 } else { f.to_bits() };
                self.code.extend_from_slice(&bits.to_le_bytes());
            }
            Value::Double(d) => {
                self.code.push(F64_CONST);
                let bits = if d.is_nan() { 0x7ff8 << 48 } else { d.to_bits() };
                self.code.extend_from_slice(&bits.to_le_bytes());
            }
            Value::Str(s) => {
                let text = core::mem::take(&mut self.c.p.values.strings[s as usize]);
                self.literal(&text);
                self.c.p.values.strings[s as usize] = text;
            }
        }
    }
    /// A new global variable with a first value, or zero.
    pub fn global(&mut self, ty: W, first: Option<Value>) -> u32 {
        let code = core::mem::take(&mut self.code);
        match first {
            // Not through `intern`, which would need code.
            Some(Value::Str(s)) => {
                let text = core::mem::take(&mut self.c.p.values.strings[s as usize]);
                let g = self.string(&text);
                self.c.p.values.strings[s as usize] = text;
                self.arg(GLOBAL_GET, g)
            }
            Some(v) => self.constant(v),
            None => self.zero(ty),
        }
        let first = core::mem::replace(&mut self.code, code);
        let g = &mut self.s.globals;
        value_type(&mut g.bytes, ty);
        g.bytes.push(1);
        g.bytes.extend_from_slice(&first);
        g.bytes.push(END);
        g.next()
    }
    /// The zero or null of a type.
    pub fn zero(&mut self, ty: W) {
        self.constant(match ty {
            I64 => Value::Long(0),
            F32 => Value::Float(0.0),
            F64 => Value::Double(0.0),
            I32 => Value::Int(0),
            EXTERNREF => return self.code.extend_from_slice(&[REF_NULL, EXTERNREF as u8]),
            _ => return self.code.extend_from_slice(&[REF_NULL, NULLREF as u8]),
        })
    }
    /// The global of a static field.
    pub fn field(&mut self, f: u32) -> u32 {
        let i = f as usize;
        if self.s.field[i] == NONE {
            let v = &self.c.fields[i];
            let ty = v.ty;
            let first = if v.flags & HAS_INIT != 0 && !self.l.late[i] {
                self.c.value(v.node - 1).map(|x| convert(x, ty))
            } else {
                None
            };
            let w = self.wasm(ty);
            self.s.field[i] = self.global(w, first);
        }
        self.s.field[i]
    }
    fn started(&mut self, class: u32) -> u32 {
        if self.s.started[class as usize] == NONE {
            self.s.started[class as usize] = self.global(I32, Some(Value::Int(1)))
        }
        self.s.started[class as usize]
    }
    /// The type of what is thrown.
    pub fn thrown(&mut self) -> W {
        self.wasm(self.c.classes[self.c.throwable as usize].ty)
    }
    /// Runs the static initializers of another class if this is its first use.
    pub fn first_use(&mut self, class: u32) {
        let f = self.l.first[class as usize];
        if f != NONE && class != self.class {
            let g = self.started(class);
            self.arg(GLOBAL_GET, g);
            self.open(IF, EMPTY);
            self.call(f);
            self.end();
        }
    }

    // ---- functions ----

    /// The bytes of a frame are an upper bound for V8's first compiler: 48, and 8 for each value. Parameters after
    /// the first eight lie on the stack twice.
    fn spend(&mut self, params: u32) {
        let size = 48 + 8 * (params + params.saturating_sub(8) + self.locals.len() as u32 + self.waiting);
        let mark = if self.in_library() || self.class == NONE {
            self.c.nowhere()
        } else {
            self.sites.first().map_or(self.c.classes[self.class as usize].tok, |s| s.1 as usize)
        };
        let code = core::mem::take(&mut self.code);
        let sites = core::mem::take(&mut self.sites);
        (self.last_set.1, self.last_store.1) = (usize::MAX, usize::MAX);
        self.arg(GLOBAL_GET, self.left);
        self.arg(LOCAL_TEE, self.frame.0);
        self.int((size + 15 & !15) as i32);
        self.op(I32_SUB);
        self.arg(GLOBAL_SET, self.left);
        self.arg(GLOBAL_GET, self.left);
        if self.frame.1 != NONE {
            self.arg(LOCAL_TEE, self.frame.1)
        }
        self.int(0);
        self.op(I32_LT_S);
        self.open(IF, EMPTY);
        // Room to make the exception. The host leaves more than that below the limit.
        self.int(1 << 14);
        self.arg(GLOBAL_SET, self.left);
        self.mark = mark;
        self.needed(Need::Overflow);
        self.end();
        let shift = self.code.len() as u32;
        self.code.extend_from_slice(&code);
        for i in 0..sites.len() {
            let (at, tok) = sites[i];
            self.sites.push((at + shift, tok))
        }
    }
    /// Starts to count the stack that a function uses, unless it calls nothing that could come back to it.
    pub fn counts(&mut self, f: Func) {
        if self.left == NONE {
            return;
        }
        let mut roots = Vec::new();
        let (mut counts, mut tries) = (false, false);
        match f {
            Func::Create(m) if self.l.method[m as usize] != NONE => counts = true,
            Func::Method(m) | Func::Create(m) => {
                let x = &self.c.methods[m as usize];
                let (class, call) = (x.class, x.call);
                let mut lambda = None;
                if let Some(k) = self.l.closure(m) {
                    let n = self.l.closures[k].node;
                    if self.c.kind(n) == Lambda {
                        lambda = Some(n);
                    }
                }
                match x.body.or(lambda.map(|n| n - 1)) {
                    Some(b) => roots.push(b),
                    None => counts = x.name != self.c.words.init,
                }
                if x.name == self.c.words.init && call.is_none() {
                    for m in self.own_initializers(class) {
                        match m {
                            Member::Init(n, _) => roots.push(n - 1),
                            Member::Field(f) => roots.push(self.c.fields[f as usize].node - 1),
                            _ => {}
                        }
                    }
                }
            }
            Func::First(_) | Func::Run => {
                let old = self.take(I32);
                self.arg(GLOBAL_GET, self.left);
                self.arg(LOCAL_SET, old);
                self.frame = (NONE, old);
                return;
            }
            _ => return,
        }
        for root in roots {
            let mut waits = alloc::vec![0; self.c.p.tree.size(root)];
            let first = root + 1 - waits.len();
            for n in self.c.code_of(root) {
                let k = self.c.kind(n);
                tries |= k == Try;
                counts |= matches!(k, Call | New | ForEach | Try) || matches!(k, Binary | AssignOp) && self.c.ty[n] == T_STRING;
                // What is worked out before a part of an expression waits for it.
                let (mut most, mut before) = (0, 0);
                for x in self.children(n) {
                    most = most.max(waits[x - first] + before);
                    before += u32::from(k >= Name && self.c.kind(x) >= Name && self.c.is_value(x))
                }
                waits[n - first] = most
            }
            self.waiting = self.waiting.max(waits[root - first] + 2)
        }
        if counts {
            self.frame.0 = self.take(I32);
            if tries {
                self.frame.1 = self.take(I32)
            }
        }
    }
    /// The function ends, so its frame is free again.
    pub fn freed(&mut self) {
        if self.frame.0 != NONE {
            self.arg(LOCAL_GET, self.frame.0);
            self.arg(GLOBAL_SET, self.left)
        }
    }
    /// The function goes on after something below it threw.
    pub fn caught(&mut self) {
        if self.frame.1 != NONE {
            self.arg(LOCAL_GET, self.frame.1);
            self.arg(GLOBAL_SET, self.left)
        }
    }
    /// Writes the code of a function and returns its parameters and results.
    fn function(&mut self, f: Func) -> (Vec<W>, Vec<W>) {
        self.code.clear();
        self.uses.clear();
        self.looped = false;
        self.locals.clear();
        self.free.clear();
        self.full.clear();
        self.scope.clear();
        self.sites.clear();
        self.cold.clear();
        self.regions.found.clear();
        self.regions.base = 0;
        self.frame = (NONE, NONE);
        self.waiting = 0;
        self.solid.clear();
        self.counts.clear();
        self.lengths.clear();
        (self.last_set.1, self.last_store.1, self.last_cast.1, self.last_rest.1) = (usize::MAX, usize::MAX, usize::MAX, usize::MAX);
        self.depth = 0;
        self.params = 0;
        self.takes.clear();
        self.first = 0;
        self.class = NONE;
        self.mark = self.c.nowhere();
        self.creates = false;
        self.places = 0;
        self.c.inside.clear();
        self.lambda = None;
        self.c.starting = false;
        let object = REF | self.s.types.class(self.c, OBJECT);
        let mut sig = (Vec::new(), Vec::new());
        match f {
            Func::Method(m) => {
                sig = self.signature(m);
                let x = &self.c.methods[m as usize];
                let (body, ret, stat, class) = (x.body, x.ret, x.flags & STAT != 0, x.class);
                self.params = sig.0.len() as u32;
                self.takes.clone_from(&sig.0);
                self.counts(f);
                if let Some(k) = self.l.closure(m) {
                    self.closure_code(k);
                    self.finish();
                    return sig;
                }
                self.begin(m);
                if !stat {
                    self.this = self.params - 1;
                    let own = self.own_type(m);
                    if self.l.indirect[m as usize] && own != SOLID | object {
                        self.arg(LOCAL_GET, self.this);
                        self.this = self.take(own);
                        self.gc(REF_CAST, &[own & !(REF | SOLID)]);
                        self.arg(LOCAL_SET, self.this);
                    }
                }
                let native = self.c.methods[m as usize].flags & LATER != 0 && !self.c.classes[class as usize].library;
                if native {
                    let msg = self.c.unsatisfied_message(m);
                    self.literal(&msg);
                    self.needed(Need::Link);
                    self.op(UNREACHABLE);
                } else if self.c.methods[m as usize].name == self.c.words.init {
                    self.constructor(m, 0)
                } else if let Some(b) = body {
                    self.stat(b)
                } else if let Some((_, to, face)) = self.bridge(m) {
                    let x = &self.c.classes[if face == NONE { class } else { face } as usize];
                    self.mark = if x.library {
                        x.tok
                    } else {
                        let first = x.node + 1 - self.c.p.tree.size(x.node);
                        self.c.tok(first).min(x.tok - 1)
                    };
                    let (from, own) = (self.c.types_of(m).to_vec(), self.c.types_of(to).to_vec());
                    // Without its first bound, a type parameter can give a class above the result of `m`.
                    self.cast_from(self.c.methods[to as usize].ret, ret, |e| {
                        let count = from.len().min(own.len());
                        for i in 0..count {
                            e.cast_from(from[i], own[i], |e| e.arg(LOCAL_GET, i as u32))
                        }
                        e.arg(LOCAL_GET, e.this);
                        e.exact(m, to, class)
                    });
                    self.freed();
                    self.op(RETURN)
                }
                if ret != T_VOID { self.op(UNREACHABLE) } else { self.freed() }
            }
            Func::Create(m) => {
                let class = self.c.methods[m as usize].class;
                sig = self.signature(m);
                sig.0.pop();
                let own = SOLID | REF | self.s.types.class(self.c, class);
                sig.1.push(own);
                let mut hidden = Vec::new();
                for i in 0..self.c.classes[class as usize].hidden.len() {
                    let f = self.c.classes[class as usize].hidden[i].1;
                    hidden.push(self.c.fields[f as usize].ty)
                }
                self.first = hidden.len() as u32;
                for i in 0..hidden.len() {
                    let w = self.wasm(hidden[i]);
                    sig.0.insert(i, w)
                }
                self.params = sig.0.len() as u32;
                self.takes.clone_from(&sig.0);
                self.counts(f);
                self.begin(m);
                self.creates = true;
                self.this = self.take(own);
                self.mark = self.c.classes[class as usize].tok;
                let known = if self.l.method[m as usize] == NONE { self.known_first(m) } else { Vec::new() };
                self.allocate(class, &known);
                self.arg(LOCAL_SET, self.this);
                if self.l.method[m as usize] != NONE {
                    for i in self.first..self.params {
                        self.arg(LOCAL_GET, i)
                    }
                    self.arg(LOCAL_GET, self.this);
                    self.call_method(m);
                } else {
                    self.constructor(m, known.len())
                }
                self.freed();
                self.arg(LOCAL_GET, self.this);
            }
            Func::Static(class) => {
                self.class = class;
                for m in static_code(self.c, &self.l.late, class) {
                    self.initialize(m)
                }
            }
            Func::First(class) => {
                self.counts(f);
                let g = self.started(class);
                let name = self.c.full_name(class);
                let name = self.text_address(&name).0 as i32;
                if self.l.throws {
                    self.arg(GLOBAL_GET, g);
                    self.int(2);
                    self.op(I32_EQ);
                    self.open(IF, EMPTY);
                    self.int(name);
                    self.needed(Need::Again);
                    self.end()
                }
                self.int(0);
                self.arg(GLOBAL_SET, g);
                if self.l.throws {
                    self.catch()
                }
                for t in triggers(self.c, class) {
                    self.first_use(t)
                }
                let code = self.l.find(Func::Static(class));
                if code != NONE {
                    self.call(code)
                }
                if self.l.throws {
                    self.end();
                    self.op(RETURN);
                    self.end();
                    self.caught();
                    self.int(2);
                    self.arg(GLOBAL_SET, g);
                    self.int(name);
                    self.needed(Need::Start)
                }
            }
            Func::Test(t) => {
                sig = (alloc::vec![object], alloc::vec![I32]);
                self.params = 1;
                self.test_function(t);
            }
            Func::Array(t, dims) => {
                sig = (alloc::vec![I32; dims as usize], alloc::vec![self.wasm(t)]);
                self.params = dims;
                self.array_function(t, dims);
            }
            Func::Clone(t) => {
                let w = self.wasm(t);
                sig = (alloc::vec![w | SOLID], alloc::vec![w]);
                self.params = 1;
                self.takes.clone_from(&sig.0);
                if w == NULLREF {
                    // There is no array that it could be called on.
                    self.op(UNREACHABLE)
                } else {
                    self.clone_function(t)
                }
            }
            Func::Store => {
                let array = REF | self.s.types.array(self.c, REFS);
                sig = (alloc::vec![object, array], Vec::new());
                self.params = 2;
                self.store_function();
            }
            Func::Run => {
                sig = (alloc::vec![I32; 2], alloc::vec![I32]);
                self.params = 2;
                self.counts(f);
                self.run();
            }
            Func::Probe => {
                sig.0.push(I32);
                self.params = 1;
                self.arg(GLOBAL_GET, self.left);
                self.int(48);
                self.op(I32_ADD);
                self.arg(GLOBAL_SET, self.left);
                self.arg(LOCAL_GET, 0);
                self.arg(CALL, self.index(self.l.funcs.len() as u32 - 2))
            }
        }
        self.finish();
        sig
    }
    /// The ways out by a failure lie after the code. Each is the end of a block around all of it, so that
    /// the code before does not depend on how many there are.
    fn finish(&mut self) {
        let cold = core::mem::take(&mut self.cold);
        if cold.is_empty() {
            return self.op(END);
        }
        self.op(RETURN);
        for (c, mark) in &cold {
            self.op(END);
            self.mark = *mark;
            self.fail(c);
        }
        self.op(END);
        let shift = cold.len() * 2;
        self.code.resize(self.code.len() + shift, 0);
        let end = self.code.len() - shift;
        self.code.copy_within(..end, shift);
        for b in self.code[..shift].chunks_mut(2) {
            b.copy_from_slice(&[BLOCK, EMPTY as u8])
        }
        for s in &mut self.sites {
            s.0 += shift as u32
        }
        for u in &mut self.uses {
            u.0 += shift
        }
        self.cold = cold;
    }
    /// Sets up the parameters of a method.
    fn begin(&mut self, m: u32) {
        let x = &self.c.methods[m as usize];
        self.class = x.class;
        (self.ret, self.gives) = (x.ret, x.ret);
        self.places = u32::from(x.flags & STAT == 0);
        let params = self.c.parameters(m);
        for i in 0..params.len() {
            let v = params[i];
            self.c.locals[v].slot = self.first + i as u32;
            self.places += places(self.c.locals[v].ty);
            self.fixed[v] = true;
        }
        if let Some(body) = self.c.methods[m as usize].body {
            self.loops(body)
        }
        for v in self.c.parameters(m) {
            self.new_raw(v);
            self.set_raw(v)
        }
    }
    /// The code of a constructor, on the object in `this`, without its first `done` statements.
    fn constructor(&mut self, m: u32, done: usize) {
        let x = &self.c.methods[m as usize];
        let (class, body, call, sup) = (x.class, x.body, x.call, x.sup);
        if let Some(s) = sup {
            let x = &self.c.classes[class as usize];
            self.mark = body.map_or(x.tok.saturating_sub(usize::from(!x.implicit)), |b| self.c.tok(b));
            let above = self.c.methods[s as usize].class;
            self.supers(above, None);
            if !self.l.plain[above as usize] {
                // Its only parameter can be one that takes any number of arguments.
                let types = self.c.types_of(s).to_vec();
                if types.len() > self.c.types_of(m).len() {
                    self.int(0);
                    self.new_array(types[0]);
                } else {
                    // An anonymous class passes everything on.
                    for i in 0..types.len() as u32 {
                        self.arg(LOCAL_GET, self.first + i)
                    }
                }
                self.arg(LOCAL_GET, self.this);
                self.call_method(s);
            }
        }
        if call.is_none() {
            self.fields_first(class)
        }
        let Some(body) = body else { return };
        self.c.making = m;
        let depth = (self.scope.len(), self.places);
        let body_children = self.children(body);
        for i in 0..body_children.len() {
            if i >= 1 && i <= done {
                continue;
            }
            let n = body_children[i];
            self.stat(n);
            if call == Some(n.wrapping_sub(1)) && self.c.p.toks.kind(self.c.tok(n - 1)) == SUPER {
                self.c.making = NONE;
                self.fields_first(class);
                self.c.making = m
            }
        }
        self.c.making = NONE;
        self.leave(depth.0);
        self.places = depth.1;
    }
    /// The initializers of an object.
    fn fields_first(&mut self, class: u32) {
        for m in self.own_initializers(class) {
            self.initialize(m)
        }
    }
    fn initialize(&mut self, m: Member) {
        match m {
            Member::Init(n, _) => {
                self.loops(n - 1);
                self.stat(n - 1)
            }
            Member::Field(f) => {
                let v = &self.c.fields[f as usize];
                let (node, ty, constant, stat) = (v.node, v.ty, v.cst != 0, v.flags & STAT != 0);
                self.mark = self.c.tok(node);
                if !stat && !self.in_library() {
                    // The first token of the declaration, which may have several fields.
                    let t = &self.c.p.tree;
                    let mut first = node;
                    for x in node + 1..t.len() {
                        if t.kind(x) == Field && x + 1 - t.size(x) <= node {
                            first = x + 1 - t.size(x);
                            break;
                        }
                    }
                    let mut mark = self.mark;
                    let mut any = false;
                    for x in first..=node {
                        let tok = t.tok(x);
                        if !any || tok < mark {
                            mark = tok;
                            any = true;
                        }
                    }
                    self.mark = mark;
                }
                if stat {
                    // Every use of a constant already has its value.
                    if !constant {
                        self.loops(node - 1);
                        self.value_as(node - 1, ty);
                        let g = self.field(f);
                        self.arg(GLOBAL_SET, g);
                    }
                } else {
                    self.loops(node - 1);
                    self.arg(LOCAL_GET, self.this);
                    self.value_as(node - 1, ty);
                    self.set_field(f);
                }
            }
            _ => {}
        }
    }
    /// Opens a block that ends with what was thrown, and in it one for the code that may throw.
    pub fn catch(&mut self) {
        let thrown = self.thrown();
        self.open(BLOCK, thrown);
        // One handler, for our tag, that goes to the block around it.
        self.code.extend_from_slice(&[TRY_TABLE, EMPTY as u8, 1, 0, FAILED as u8, 0]);
        self.depth += 1;
    }
    fn run(&mut self) {
        let entry = self.l.entry;
        self.fill_shared();
        if self.l.throws {
            self.catch()
        }
        // The library's classes start before those of the program, in the order of `lib/files`.
        let mut next = 0;
        loop {
            let (mut class, mut func) = (NONE, 0);
            for i in 0..self.l.funcs.len() {
                if let Func::Static(c) = self.l.funcs[i]
                    && self.c.classes[c as usize].library
                    && (next..class).contains(&c)
                {
                    (class, func) = (c, i as u32)
                }
            }
            if class == NONE {
                break;
            }
            self.call(func);
            next = class + 1
        }
        if let Some(c) = self.c.main {
            self.first_use(c)
        }
        let args = !self.c.types_of(entry).is_empty();
        let start = self.l.start;
        let mut object = 0;
        if start != NONE {
            let w = self.wasm(T_OBJECT);
            object = self.take(w);
            self.call(self.l.create[start as usize]);
            self.arg(LOCAL_SET, object);
        }
        if args && self.l.arguments != NONE {
            self.arg(LOCAL_GET, 0);
            self.arg(LOCAL_GET, 1);
            self.call_method(self.l.arguments);
        } else if args {
            self.code.extend_from_slice(&[REF_NULL, NULLREF as u8])
        }
        if start != NONE {
            self.arg(LOCAL_GET, object);
            let w = self.this_type(entry);
            self.gc(REF_CAST, &[w & !(REF | SOLID)]);
        }
        self.call_method(entry);
        if self.l.throws {
            self.end();
        }
        self.call_method(self.l.flush);
        self.int(0);
        if self.l.throws {
            self.op(RETURN);
            self.end();
            self.caught();
            self.call_method(self.l.report);
            self.call_method(self.l.flush);
            self.int(1);
        }
        self.sites.clear();
    }

    // ---- statements ----

    fn stats(&mut self, nodes: &[usize]) {
        for n in nodes {
            self.stat(*n)
        }
    }
    /// Statements in the head of a loop.
    fn heads(&mut self, nodes: &[usize]) {
        for n in nodes {
            self.head = true;
            self.stat(*n)
        }
    }
    pub fn children(&self, n: usize) -> Vec<usize> {
        let mut v = Vec::new();
        self.c.p.tree.children(n, &mut v);
        v
    }
    pub fn target(&mut self, node: usize, end: u32, again: u32) {
        self.targets.push(Target {
            node,
            end,
            again,
            ended: self.ended,
        })
    }
    /// A constant condition.
    pub fn known(&self, n: usize) -> Option<bool> {
        match self.c.value(n) {
            Some(Value::Int(v)) => Some(v != 0),
            _ => None,
        }
    }
    pub fn stat(&mut self, n: usize) {
        let k = self.c.kind(n);
        if k == BlockMark || k == Empty {
            return;
        }
        self.mark = self.c.tok(n);
        // `javac` declares the variables before such a statement, and else before the outermost operation with
        // two or three parts.
        let hosts = matches!(k, If | While | Do | For);
        let head = core::mem::take(&mut self.head);
        let own = if hosts { self.patterns(n) } else { (0, 0) };
        let outer = core::mem::replace(&mut self.hosted, hosts || head);
        let before = self.places;
        self.places += own.0;
        self.stay = 0;
        let (rows, scope) = (self.rows.len(), self.scope.len());
        if matches!(k, While | Do | For | ForEach) {
            self.keep_rows(n)
        }
        self.one(n, k);
        if self.rows.len() > rows {
            self.rows.truncate(rows);
            self.leave(scope)
        }
        self.hosted = outer;
        self.stay = if hosts || k == Label { self.stay + own.1 } else { 0 };
        if k != LocalVar {
            self.places = before + self.stay
        }
    }
    /// Starts to write the loop `n` as a function that does some rounds of it, if there is a loop in it.
    pub fn split(&mut self, n: usize, cond: usize, mark: usize) -> Option<Part> {
        // An engine takes at most 1000 parameters, and a catch around the loop could see the variables it sets.
        let many = self.takes.len() + self.locals.len() > 500 + self.free.len();
        if many || self.looped || self.regions.base > 0 || self.in_library() {
            return None;
        }
        // A loop with few rounds is better split further inside.
        let few = self.c.kind(cond) == Binary && matches!(self.c.value(cond - 1), Some(Value::Int(0..=64))) && matches!(self.c.op(cond), LT | LE);
        let (mut x, first) = (n, n + 1 - self.c.p.tree.size(n));
        loop {
            if few || x == first {
                return None;
            }
            x -= 1;
            match self.c.kind(x) {
                While | Do | For | ForEach => break,
                // Code of its own.
                Lambda | Body | LocalClass => x = x + 1 - self.c.p.tree.size(x),
                _ => {}
            }
        }
        let (size, way) = (self.take(I32), self.take(I32));
        self.int(1);
        self.arg(LOCAL_SET, size);
        let mut part = Part {
            size,
            way,
            rounds: 0,
            limit: None,
            cond: (cond, mark),
            free: self.free.clone(),
            code: core::mem::take(&mut self.code),
            sites: core::mem::take(&mut self.sites),
            cold: core::mem::take(&mut self.cold),
            solid: self.solid.clone(),
            depth: core::mem::take(&mut self.depth),
            locals: self.locals.len(),
        };
        self.forget();
        self.looped = true;
        part.rounds = self.take(I32);
        self.arg(LOCAL_GET, size);
        self.arg(LOCAL_SET, part.rounds);
        self.int(0);
        self.arg(LOCAL_SET, way);
        for i in 0..self.solid.len() {
            self.solid[i].1 = 0
        }
        let end = self.open(BLOCK, EMPTY);
        self.guard(end, way);
        Some(part)
    }
    /// The newest instructions are not those that the next ones follow.
    fn forget(&mut self) {
        (self.last_set.1, self.last_store.1, self.last_cast.1, self.last_rest.1) = (usize::MAX, usize::MAX, usize::MAX, usize::MAX)
    }
    /// Is `n` a variable that no code from `from` on changes?
    fn unchanged(&self, n: usize, from: usize) -> bool {
        let s = self.c.sym[n];
        self.c.kind(n) == Name && s & FIELD == 0 && !self.is_captured(s) && self.changed[s as usize] < from
    }
    /// If the condition compares a variable with a number that stays, tests it before the loop and finds the limit for
    /// this call, so that no round needs to be counted.
    fn bound(&mut self, p: &mut Part, end: u32) -> bool {
        let cond = p.cond.0;
        if self.c.kind(cond) != Binary || !matches!(self.c.op(cond), LT | LE | GT | GE) {
            return false;
        }
        let (l, r, op) = (self.c.left(cond), cond - 1, self.c.op(cond));
        let from = self.c.p.tree.before(cond);
        let s = self.c.sym[r];
        // A method of a `String` without arguments always gives the same number.
        let same = match self.c.kind(r) {
            FieldGet => s == LENGTH && self.unchanged(r - 1, from),
            Call => {
                let text = self.c.classes[self.c.methods[s as usize].class as usize].ty == T_STRING && self.c.types_of(s).is_empty();
                text && self.c.qualifier_of(r).is_some_and(|q| self.unchanged(q, from))
            }
            _ => self.c.value(r).is_some() || self.unchanged(r, from),
        };
        if !same || !self.unchanged(l, usize::MAX) || self.c.ty[l] != T_INT || self.c.ty[r] != T_INT {
            return false;
        }
        self.leave_loop(p.cond, end);
        let i = self.c.locals[self.c.sym[l] as usize].slot;
        let limit = self.take(I32);
        let up = op == LT || op == LE;
        self.operand_as(r, T_INT);
        self.arg(LOCAL_SET, limit);
        self.arg(LOCAL_GET, i);
        self.arg(LOCAL_GET, p.size);
        self.op(if up { I32_ADD } else { I32_SUB });
        self.arg(LOCAL_GET, limit);
        let (high, low) = if up { (limit, i) } else { (i, limit) };
        self.arg(LOCAL_GET, high);
        self.arg(LOCAL_GET, low);
        self.op(I32_SUB);
        self.arg(LOCAL_GET, p.size);
        self.op(I32_GT_U);
        self.op(SELECT);
        self.arg(LOCAL_SET, limit);
        p.limit = Some((i, op, limit));
        true
    }
    /// Leaves a loop if its condition is false.
    fn leave_loop(&mut self, cond: (usize, usize), end: u32) {
        (self.mark, self.whole) = (cond.1, cond);
        self.branch(cond.0, false, end)
    }
    /// Opens a loop. If it is split, tests where the rounds of this call end. Returns whether the condition is tested,
    /// too.
    pub fn top(&mut self, part: &mut Option<Part>, end: u32) -> (u32, bool) {
        let Some(p) = part else { return (self.open(LOOP, EMPTY), false) };
        let bound = self.bound(p, end);
        let out = self.open(BLOCK, EMPTY);
        let top = self.open(LOOP, EMPTY);
        if let Some((i, op, limit)) = p.limit {
            self.arg(LOCAL_GET, i);
            self.arg(LOCAL_GET, limit);
            self.arithmetic(op, T_INT);
            self.op(I32_EQZ);
            self.br(BR_IF, out)
        } else {
            self.arg(LOCAL_GET, p.rounds);
            self.op(I32_EQZ);
            self.br(BR_IF, out);
            self.arg(LOCAL_GET, p.rounds);
            self.int(1);
            self.op(I32_SUB);
            self.arg(LOCAL_SET, p.rounds)
        }
        (top, bound)
    }
    /// The end of a loop. If it is split, another call goes on, and the function ends here: it gets the locals it uses
    /// and gives back those it sets.
    pub fn join(&mut self, part: Option<Part>, top: u32, end: u32) {
        // Without a loop inside, the next round soon sets them again.
        if self.targets.pop().is_some_and(|t| t.ended != self.ended) {
            self.empty()
        }
        self.ended += 1;
        self.br(BR, top);
        self.end();
        let Some(part) = part else { return self.end() };
        self.end();
        if part.limit.is_some() {
            self.leave_loop(part.cond, end)
        }
        self.int(1);
        self.arg(LOCAL_SET, part.way);
        self.end();
        self.end();
        let mut exits = self.guards.pop().map_or(Vec::new(), |g| g.exits);
        // What the loop uses and what matters outside gets in, and out again with the values of the ways out.
        let count = self.takes.len() + part.locals;
        let total = self.takes.len() + self.locals.len();
        let mut inside = alloc::vec![true; total];
        for i in 0..self.uses.len() {
            inside[self.uses[i].1 as usize] = false
        }
        for i in 0..part.free.len() {
            inside[part.free[i].1 as usize] = true
        }
        let mut results = Vec::new();
        for i in 0..count {
            if !inside[i] {
                results.push(i as u32)
            }
        }
        let params = results.len();
        for i in 0..exits.len() {
            if let Some(x) = exits[i].1 {
                results.push(x.1)
            }
        }
        let mut own = Apart {
            owner: self.owner,
            ..Apart::default()
        };
        for i in 0..results.len() {
            self.arg(LOCAL_GET, results[i]);
            own.results.push(self.type_of(results[i]))
        }
        self.finish();
        self.looped = false;
        // Each local gets its place in the new function.
        let mut places = alloc::vec![NONE; total];
        let mut solid = alloc::vec![false; params];
        for i in 0..params {
            let p = results[i];
            places[p as usize] = i as u32;
            let mut w = own.results[i];
            // What was checked before is never null inside.
            for s in &part.solid {
                if w & REF != 0 && (self.raws[s.0] == p || self.c.locals[s.0].slot == p) {
                    w |= SOLID;
                    solid[i] = true
                }
            }
            own.params.push(w)
        }
        for i in 0..self.uses.len() {
            let (at, v) = self.uses[i];
            let mut to = places[v as usize];
            if to == NONE {
                to = (params + own.locals.len()) as u32;
                places[v as usize] = to;
                own.locals.push(self.type_of(v))
            }
            self.code[at + 1] = to as u8 | 0x80;
            self.code[at + 2] = (to >> 7) as u8;
        }
        self.uses.clear();
        // Its frame lies on that of this function.
        self.waiting += 6 + 2 * total as u32;
        own.code = core::mem::replace(&mut self.code, part.code);
        own.sites = core::mem::replace(&mut self.sites, part.sites);
        self.aparts.push(own);
        self.cold = part.cold;
        self.depth = part.depth;
        self.free = part.free;
        self.locals.truncate(part.locals);
        self.forget();
        let mut next = results.len();
        for i in (0..exits.len()).rev() {
            if let Some((w, _)) = exits[i].1 {
                let local = self.take(w);
                exits[i].1 = Some((w, local));
                next -= 1;
                results[next] = local
            }
        }
        let again = self.open(LOOP, EMPTY);
        for i in 0..params {
            self.arg(LOCAL_GET, results[i]);
            if solid[i] {
                self.op(REF_AS_NON_NULL)
            }
        }
        self.arg(CALL, self.index((self.l.funcs.len() + self.aparts.len()) as u32 - 1));
        for i in (0..results.len()).rev() {
            self.arg(LOCAL_SET, results[i])
        }
        self.arg(LOCAL_GET, part.size);
        self.int(1);
        self.op(I32_SHL);
        self.arg(LOCAL_SET, part.size);
        self.arg(LOCAL_GET, part.way);
        self.int(1);
        self.op(I32_EQ);
        self.br(BR_IF, again);
        self.end();
        self.go_on(part.way, &exits);
        self.give(I32, part.size);
        self.solid = part.solid;
    }
    fn type_of(&self, local: u32) -> W {
        let (local, params) = (local as usize, self.takes.len());
        if local < params { self.takes[local] } else { self.locals[local - params] }
    }
    /// How many variables the patterns of a statement or an expression have, without those in a statement in it,
    /// and how many of them later statements can use. `javac` gives them their places before the statement.
    fn patterns(&self, n: usize) -> (u32, u32) {
        let (k, t) = (self.c.kind(n), &self.c.p.tree);
        let (mut all, mut stay) = (0, 0);
        if !self.patterned {
            return (0, 0);
        }
        // The body of a loop with a head comes last.
        let (mut x, end) = (if k == For { t.before(n - 1) + 1 } else { n + 1 }, n + 1 - t.size(n));
        while x > end {
            x -= 1;
            match self.c.kind(x) {
                TypePat if self.c.sym[x] != NONE => {
                    all += 1;
                    stay += (self.c.locals[self.c.sym[x] as usize].flags & KEPT != 0) as u32
                }
                LocalVar | ExprStmt | ForUpdate if k == For => {}
                // The value of a `switch` is done with before the rest.
                Lambda | Body | SwitchExpr | Block..=Yield if x != n => x = x + 1 - t.size(x),
                _ => {}
            }
        }
        (all, stay)
    }
    fn one(&mut self, n: usize, k: u8) {
        match k {
            Block => {
                let depth = (self.scope.len(), self.places);
                let kids = self.children(n);
                self.stats(&kids);
                self.leave(depth.0);
                self.places = depth.1;
            }
            LocalVar => {
                for v in self.children(n) {
                    if self.c.kind(v) == VarDecl {
                        self.declare(v)
                    }
                }
            }
            ExprStmt => self.effect(n - 1),
            If => self.if_stat(n),
            While => {
                let kids = self.children(n);
                let mark = if self.in_library() { self.box_mark(kids[1]) } else { self.c.tok(n) + 1 };
                let mut parts = self.split(n, kids[1], mark);
                let end = self.open(BLOCK, EMPTY);
                let (top, bound) = self.top(&mut parts, end);
                let next = if parts.is_some() { self.open(BLOCK, EMPTY) } else { top };
                self.target(n, end, next);
                if !bound {
                    self.leave_loop((kids[1], mark), end)
                }
                self.stat(kids[3]);
                if parts.is_some() {
                    self.end()
                }
                self.join(parts, top, end)
            }
            Do => {
                let kids = self.children(n);
                let mut parts = self.split(n, n, 0);
                let end = self.open(BLOCK, EMPTY);
                let (top, _) = self.top(&mut parts, end);
                let again = self.c.sym[n] == 1;
                let next = if again { self.open(BLOCK, EMPTY) } else { 0 };
                self.target(n, end, next);
                self.stat(kids[1]);
                if again {
                    self.end()
                }
                self.leave_loop((kids[3], self.c.tok(kids[2])), end);
                self.join(parts, top, end)
            }
            For => {
                let depth = (self.scope.len(), self.places);
                let kids = self.children(n);
                let mark = self.kind_at(&kids, LoopMark).unwrap_or(0);
                if self.c.kind(kids[0]) != ForNone {
                    self.heads(&kids[..mark])
                }
                let cond = kids[mark + 1];
                let mark_of = if self.in_library() { self.box_mark(cond) } else { place(&self.c.p.tree, cond) };
                let mut parts = self.split(n, cond, mark_of);
                let end = self.open(BLOCK, EMPTY);
                let (top, bound) = self.top(&mut parts, end);
                let again = self.c.sym[n] == 1;
                if !bound && self.c.kind(cond) != ForNone {
                    self.leave_loop((cond, mark_of), end)
                }
                let next = if again { self.open(BLOCK, EMPTY) } else { 0 };
                self.target(n, end, next);
                let fits = self.fits.len();
                self.counted(n);
                self.stat(n - 1);
                self.fits.truncate(fits);
                if again {
                    self.end()
                }
                let update = self.children(kids[mark + 3]);
                self.heads(&update);
                self.join(parts, top, end);
                self.leave(depth.0);
                self.places = depth.1;
            }
            Label => {
                let end = self.open(BLOCK, EMPTY);
                self.target(n, end, 0);
                self.stat(n - 1);
                self.end();
                self.targets.pop();
            }
            Switch => self.switch(n, T_VOID),
            Break | Continue => self.exit(Exit::Jump(self.c.sym[n] as usize, k == Continue), None),
            Yield => self.give_result(self.c.sym[n] as usize, n - 1),
            Return => {
                self.result(n - 1);
                let w = self.wasm(self.gives);
                self.exit(Exit::Return, Some(w))
            }
            Throw => self.throw(n - 1),
            ReturnVoid => self.exit(Exit::Return, None),
            Try => self.try_stat(n),
            ForEach => self.for_each(n),
            Sync => self.sync_stat(n),
            _ => {}
        }
    }
    /// `synchronized (e) { ... }` with one thread: evaluate `e`, check for null, run the block.
    fn sync_stat(&mut self, n: usize) {
        let b = n - 1;
        let a = self.c.p.tree.before(b);
        self.value(a);
        self.mark = self.c.tok(n);
        self.not_null(a, crate::objects::Act::Sync);
        self.op(DROP);
        self.stat(b);
    }
    fn give_result(&mut self, switch: usize, n: usize) {
        let to = if self.switch_ty.0 == switch { self.switch_ty.1 } else { self.c.ty[switch] };
        self.value_as(n, to);
        let w = self.wasm(to);
        self.exit(Exit::Jump(switch, false), Some(w));
    }
    pub fn new_local(&mut self, i: usize, ty: Ty) {
        let w = self.wasm(ty);
        let local = self.take(w);
        self.scope.push((w, local));
        self.c.locals[i].slot = local;
        self.places += places(ty);
        self.new_raw(i);
    }
    /// Notes the variables that never change, and those with arrays that a loop looks into again and again.
    pub fn loops(&mut self, root: usize) {
        let mut patterns = Vec::new();
        self.root = root;
        for n in self.c.code_of(root) {
            let first = n + 1 - self.c.p.tree.size(n);
            match self.c.kind(n) {
                VarDecl => {
                    let s = self.c.sym[n] as usize;
                    self.changed[s] = n;
                    self.fixed[s] = self.c.locals[s].flags & HAS_INIT != 0;
                    if self.fixed[s] {
                        self.sizes[s] = self.length_of(n - 1);
                        if self.c.kind(n - 1) == NewArray {
                            let kids = self.children(n - 1);
                            if let Some(d) = self.kind_at(&kids, DimExpr)
                                && let Some(sum) = self.sum(kids[d] - 1)
                            {
                                self.lengths.push((s as u32, sum))
                            }
                        }
                    }
                }
                TypePat if self.c.sym[n] != NONE => {
                    let s = self.c.sym[n] as usize;
                    self.changed[s] = n;
                    self.fixed[s] = true;
                    patterns.push(s)
                }
                PreInc | PostInc if self.c.sym[n - 1] & FIELD == 0 => {
                    let s = self.c.sym[n - 1] as usize;
                    self.changed[s] = n;
                    self.fixed[s] = false;
                }
                Assign | AssignOp => {
                    let s = self.c.sym[self.c.p.tree.before(n - 1)];
                    if s & FIELD == 0 {
                        self.changed[s as usize] = n;
                        self.fixed[s as usize] = false;
                    }
                }
                For | While | Do | ForEach => {
                    if self.c.kind(n) == ForEach {
                        self.changed[self.c.sym[self.c.p.tree.before_all(n)] as usize] = n
                    }
                    if self.c.kind(n) == For {
                        self.count(n)
                    }
                    let mut x = n;
                    while x > first {
                        x -= 1;
                        let a = match self.c.kind(x) {
                            // A loop in this one has been looked at.
                            For | While | Do | ForEach => {
                                x = x + 1 - self.c.p.tree.size(x);
                                continue;
                            }
                            Index => self.c.p.tree.before(x - 1),
                            FieldGet if self.c.sym[x] == LENGTH => x - 1,
                            _ => continue,
                        };
                        let s = self.c.sym[a] as usize;
                        if self.c.kind(a) == Name && s < self.changed.len() && !self.is_captured(s as u32) && self.changed[s] < first {
                            self.raws[s] = 0
                        }
                    }
                }
                _ => {}
            }
        }
        // They have their places from the start: code that never runs may read one whose pattern is not written.
        let before = self.places;
        for s in patterns {
            self.patterned = true;
            self.new_local(s, self.c.locals[s].ty)
        }
        self.places = before
    }
    /// The array variable whose length `n` is, or `NONE`.
    fn length_of(&self, n: usize) -> u32 {
        if self.c.kind(n) == FieldGet && self.c.sym[n] == LENGTH && self.c.kind(n - 1) == Name && self.c.sym[n - 1] & FIELD == 0 {
            self.c.sym[n - 1]
        } else {
            NONE
        }
    }
    /// `n` as a variable and a number that is added to it, or as a number alone.
    pub fn sum(&self, n: usize) -> Option<(u32, i32)> {
        if let Some(Value::Int(v)) = self.c.value(n) {
            return Some((NONE, v));
        }
        let name = |n: usize| self.c.kind(n) == Name && self.c.ty[n] == T_INT && self.c.sym[n] & FIELD == 0;
        if name(n) {
            return Some((self.c.sym[n], 0));
        }
        let (l, op) = if self.c.kind(n) == Binary { (self.c.left(n), self.c.op(n)) } else { return None };
        match self.c.value(n - 1) {
            Some(Value::Int(v @ 0..=0xffff)) if name(l) && matches!(op, PLUS | MINUS) => Some((self.c.sym[l], if op == PLUS { v } else { -v })),
            _ => None,
        }
    }
    /// The constant that a variable starts with, if it never changes.
    pub fn start_of(&self, v: u32) -> Option<Value> {
        let (v, n) = (v as usize, self.changed[v as usize]);
        if !self.fixed[v] || self.c.kind(n) != VarDecl {
            return None;
        }
        match self.c.value(n - 1)? {
            x if primitive(self.c.locals[v].ty) => Some(convert(x, self.c.locals[v].ty)),
            _ => None,
        }
    }
    /// The length of the array in a variable, if that is a constant or another variable, and neither changes.
    pub fn known_length(&self, v: u32) -> Option<(u32, i32)> {
        for i in 0..self.lengths.len() {
            let (a, (n, d)) = self.lengths[i];
            if a == v && self.fixed[v as usize] && (n == NONE || d == 0 && self.fixed[n as usize]) {
                return Some((n, d));
            }
        }
        None
    }
    /// Is `n` a loop like `for (int i = 0; i < a.length; i++)` that changes `i` nowhere else?
    fn count(&mut self, n: usize) {
        let kids = self.children(n);
        let mark = self.kind_at(&kids, LoopMark).unwrap_or(0);
        let (start, mut cond, update, body) = (kids[0], kids[mark + 1], kids[mark + 3], n - 1);
        while self.c.kind(cond) == And {
            cond = self.c.left(cond)
        }
        if self.c.kind(start) != LocalVar || self.c.kind(cond) != Binary || !matches!(self.c.op(cond), LT | LE) || self.c.kind(self.c.left(cond)) != Name {
            return;
        }
        let i = self.c.sym[self.c.left(cond)];
        let start_children = self.children(start);
        let mut from = None;
        for k in 0..start_children.len() {
            let v = start_children[k];
            if self.c.kind(v) == VarDecl && self.c.sym[v] == i {
                from = Some(v);
                break;
            }
        }
        let Some(from) = from else { return };
        if !(self.c.ty[self.c.left(cond)] == T_INT && self.c.locals[i as usize].flags & HAS_INIT != 0) {
            return;
        }
        let steps = |x: usize| matches!(self.c.kind(x), PreInc | PostInc) && self.c.p.toks.kind(self.c.tok(x)) == crate::tok::PLUSPLUS;
        let first = |x: usize| x + 1 - self.c.p.tree.size(x);
        let mut change = None;
        let mut many = false;
        for x in first(start)..first(body) {
            let hit = match self.c.kind(x) {
                PreInc | PostInc => self.c.sym[x - 1] == i,
                Assign | AssignOp => self.c.sym[self.c.p.tree.before(x - 1)] == i,
                _ => false,
            };
            if hit {
                if change.is_some() {
                    many = true;
                    break;
                }
                change = Some(x);
            }
        }
        let Some(change) = change else { return };
        if self.changed[i as usize] >= first(body) || many || !steps(change) || change < first(update) {
            return;
        }
        let limit = cond - 1;
        let (mut array, mut held) = (self.length_of(limit), NONE);
        if array == NONE && self.c.kind(limit) == Name && self.c.sym[limit] & FIELD == 0 {
            held = self.c.sym[limit];
            array = self.sizes[held as usize];
        }
        let less = self.c.op(cond) == LT;
        if !less {
            array = NONE
        }
        let end = self.sum(limit).map(|(v, d)| (v, d.saturating_add(!less as i32)));
        if array != NONE || end.is_some() {
            self.counts.push(Count {
                node: n,
                start: from - 1,
                limit: held,
                array,
                counter: i,
                end,
            })
        }
    }
    /// If the loop `n` counts through an array: the array, and the counter, which always fits it.
    fn counted(&mut self, n: usize) {
        let mut found = None;
        for i in 0..self.counts.len() {
            if self.counts[i].node == n {
                found = Some(&self.counts[i]);
                break;
            }
        }
        let Some(c) = found else { return };
        let small = |x: usize| matches!(self.c.value(x), Some(Value::Int(0..=0xffff)));
        // Another counter is far from the largest number, because no array is that long.
        let counter = |x: usize| {
            if self.c.kind(x) != Name {
                return false;
            }
            let s = self.c.sym[x];
            for i in 0..self.fits.len() {
                if self.fits[i].1 == s {
                    return true;
                }
            }
            false
        };
        let s = c.start;
        let start = small(s) || counter(s) || self.c.kind(s) == Binary && self.c.op(s) == PLUS && counter(self.c.left(s)) && small(s - 1);
        let fixed = |v: u32| self.fixed[v as usize];
        if !start {
            return;
        }
        let mut all = Vec::new();
        if c.array != NONE && fixed(c.array) && (c.limit == NONE || fixed(c.limit)) {
            all.push((c.array, c.counter))
        }
        if let Some((v, d)) = c.end
            && (v == NONE || fixed(v))
        {
            for (a, size) in &self.lengths {
                if size.0 == v && size.1 >= d && fixed(*a) {
                    all.push((*a, c.counter))
                }
            }
        }
        self.fits.extend_from_slice(&all)
    }
    pub fn new_raw(&mut self, v: usize) {
        if self.raws[v] != NONE {
            let w = self.raw_type(self.c.locals[v].ty);
            self.raws[v] = self.take(w);
            self.scope.push((w, self.raws[v]));
        }
    }
    fn declare(&mut self, v: usize) {
        self.mark = self.c.tok(v);
        let i = self.c.sym[v] as usize;
        let (ty, init) = (self.c.locals[i].ty, self.c.locals[i].flags & HAS_INIT != 0);
        if self.c.locals[i].cst != 0 {
            self.places += places(ty);
            return; // every use has the value
        }
        // The slot comes first: code that never runs may read the variable in its own initializer.
        self.new_local(i, ty);
        let local = self.c.locals[i].slot;
        if init {
            self.value_as(v - 1, ty);
            self.arg(LOCAL_SET, local);
            self.set_raw(i);
            if self.fixed[i] && self.raws[i] != NONE && self.c.never_null(v - 1) {
                self.solid.push((i, self.depth))
            }
        }
    }
    fn if_stat(&mut self, n: usize) {
        let base = self.depth;
        let mut stay = 0;
        let mut n = n;
        loop {
            self.mark = self.c.tok(n);
            let kids = self.children(n);
            let other = kids.get(4).copied();
            if let Some(v) = self.known(kids[0]) {
                if v {
                    self.stat(kids[2]);
                    break;
                }
            } else {
                self.whole = (kids[0], self.mark + 1);
                let mut inner = kids[0];
                while self.c.kind(inner) == Unary {
                    inner -= 1
                }
                if is_complex(self.c.kind(inner)) {
                    let end = if other.is_some() { self.open(BLOCK, EMPTY) } else { 0 };
                    let not = self.open(BLOCK, EMPTY);
                    self.branch(kids[0], false, not);
                    self.stat(kids[2]);
                    if other.is_some() {
                        self.br(BR, end)
                    }
                    self.end();
                } else {
                    self.truth(kids[0]);
                    if other.is_none() && self.count_up(kids[2]) {
                        break;
                    }
                    self.open(IF, EMPTY);
                    self.stat(kids[2]);
                    if other.is_some() {
                        self.op(ELSE)
                    }
                }
            }
            stay += core::mem::take(&mut self.stay);
            let Some(other) = other else { break };
            if self.c.kind(other) != If {
                self.stat(other);
                stay += self.stay;
                break;
            }
            let own = self.patterns(other);
            self.places += own.0;
            stay += own.1;
            n = other;
        }
        self.stay = stay;
        while self.depth > base {
            self.end()
        }
    }
    /// If the statement `n` is `x++` for an `int`, adds the condition on the stack, which is 0 or 1. Without a branch,
    /// there is nothing that a processor could guess wrong.
    fn count_up(&mut self, mut n: usize) -> bool {
        if self.c.kind(n) == Block
            && let [only] = self.children(n)[..]
        {
            n = only
        }
        if self.c.kind(n) != ExprStmt || !matches!(self.c.kind(n - 1), PreInc | PostInc) || self.c.p.toks.kind(self.c.tok(n - 1)) != crate::tok::PLUSPLUS {
            return false;
        }
        let l = n - 2;
        let s = self.c.sym[l];
        if !matches!(self.c.kind(l), Name | NameLv) || self.c.ty[l] != T_INT {
            return false;
        }
        let (get, set, at) = if s < FIELD {
            (LOCAL_GET, LOCAL_SET, self.c.locals[s as usize].slot)
        } else {
            let f = s & !FIELD;
            let x = &self.c.fields[f as usize];
            if x.flags & STAT == 0 || x.class != self.class && self.l.first[x.class as usize] != NONE {
                return false;
            }
            (GLOBAL_GET, GLOBAL_SET, self.field(f))
        };
        self.arg(get, at);
        self.op(I32_ADD);
        self.arg(set, at);
        true
    }
    /// A switch statement or expression.
    fn switch(&mut self, n: usize, ty: Ty) {
        let statement = self.c.kind(n) == Switch;
        let kids = self.children(n);
        let groups = &kids[2..];
        let w = if statement { EMPTY } else { self.wasm(ty) };
        let end = self.open(BLOCK, w);
        self.target(n, end, 0);
        let outer = core::mem::replace(&mut self.switch_ty, (n, ty));
        let depth = (self.scope.len(), self.places);
        let mut cases: Vec<(i32, u32)> = Vec::new();
        let mut default = None;
        let mut null = None;
        let mut texts = Vec::new();
        let mut rows = Vec::new();
        let object = self.c.ty[kids[0]];
        let own = self.c.is_enum(self.c.base(object));
        // Constants of an enum that is not the type of the value are looked for one by one, like patterns.
        let mut patterns = object > T_NULL && object != T_STRING && !own && !(is_box(object) && unboxed(object) <= T_INT);
        let mut bodies: Vec<(Vec<usize>, usize)> = Vec::new();
        for i in 0..groups.len() {
            let g = &groups[i];
            let parts = self.children(*g);
            let mark = self.kind_at(&parts, CaseMark).unwrap_or(0);
            let guard = self.kind_at(&parts[..mark], Guard).map(|j| parts[j]);
            for j in 0..mark {
                let l = &parts[j];
                let k = self.c.kind(*l);
                if k == CaseDefault {
                    default = Some(i as u32);
                    continue;
                } else if k == LitNull {
                    null = Some(i as u32);
                    continue;
                } else if k == Guard {
                    continue;
                }
                patterns |= self.c.is_pattern(*l);
                rows.push(Row { label: *l, guard, to: i as u32 });
                if own && self.c.is_constant(*l) {
                    let v = self.c.constant_number(self.c.sym[*l] & !FIELD);
                    let (mut lo, mut hi) = (0, cases.len());
                    while lo < hi {
                        let mid = lo + (hi - lo) / 2;
                        if cases[mid].0 < v { lo = mid + 1 } else { hi = mid }
                    }
                    cases.insert(lo, (v, i as u32))
                } else if let Some(Value::Int(v)) = self.c.value(*l) {
                    // The library's `sort` would add 9 KB to the compiler.
                    let key = (v, i as u32);
                    let (mut lo, mut hi) = (0, cases.len());
                    while lo < hi {
                        let mid = lo + (hi - lo) / 2;
                        if cases[mid] < key { lo = mid + 1 } else { hi = mid }
                    }
                    cases.insert(lo, key)
                } else {
                    texts.push((*l, i as u32))
                }
            }
            bodies.push((parts, mark + 1));
        }
        let count = groups.len() as u32;
        for _ in groups {
            self.open(BLOCK, EMPTY);
        }
        // Group i starts at the end of the block that is i levels out.
        let label = self.depth;
        let other = default.map_or(if statement { end } else { label + 1 - count }, |d| label - d);
        // `javac` makes other statements of a `switch` on a text, all with its line.
        let text = self.c.ty[kids[0]] == T_STRING;
        if text {
            self.mark = self.c.tok(n)
        }
        self.value(kids[0]);
        if text {
            self.mark = self.c.tok(n)
        }
        self.whole = (kids[0], self.c.tok(n) + 1);
        if let Some(i) = null {
            let w = self.wasm(object);
            let local = self.take(w);
            self.arg(LOCAL_TEE, local);
            self.op(REF_IS_NULL);
            self.br(BR_IF, label - i);
            self.arg(LOCAL_GET, local);
            self.give(w, local)
        }
        if patterns {
            for r in &mut rows {
                r.to = label - r.to
            }
            self.places += 2;
            self.choose_row(kids[0], &rows, null.is_some(), default.map(|d| label - d));
        } else if own {
            self.ordinal(kids[0])
        } else if is_box(object) {
            self.convert_of(kids[0], T_INT)
        }
        if patterns {
        } else if text {
            self.choose_text(n, groups.is_empty(), texts, label, other);
            // The JVM has two hidden variables here.
            self.places += 2;
        } else if cases.is_empty() {
            self.op(DROP);
            self.br(BR, other)
        } else if dense(&cases) {
            self.jump_table(&cases, label, other)
        } else {
            let selector = self.take(I32);
            self.arg(LOCAL_SET, selector);
            self.choose(selector, &cases, label, other);
            self.give(I32, selector);
        }
        for i in 0..groups.len() {
            let g = &groups[i];
            let (body, start) = &bodies[i];
            self.end();
            let inner = self.scope.len();
            if self.c.kind(*g) == CaseArrow && !statement && self.c.kind(g - 1) == ExprStmt {
                self.mark = self.c.tok(g - 1);
                self.give_result(n, g - 2);
            } else {
                self.stats(&body[*start..]);
                if self.c.kind(*g) == CaseArrow && statement {
                    self.br(BR, end)
                }
            }
            if self.c.kind(*g) == CaseArrow {
                self.leave(inner)
            }
        }
        if !statement {
            self.op(UNREACHABLE)
        }
        self.switch_ty = outer;
        self.end();
        self.leave(depth.0);
        self.places = depth.1;
        self.targets.pop();
        self.mark = match self.c.p.toks.val(self.c.tok(kids[1])) {
            0 => self.c.nowhere(),
            _ if self.in_library() => self.c.nowhere(),
            _ if text && !statement => self.c.tok(n),
            tok => tok as usize,
        };
    }
    /// Takes the selector from the stack and jumps to its group, or to `other` if no case has it.
    fn jump_table(&mut self, cases: &[(i32, u32)], label: u32, other: u32) {
        let (first, last) = (cases[0].0, cases[cases.len() - 1].0);
        // A few unused entries cost less than a subtraction.
        let first = if (0..4).contains(&first) { 0 } else { first };
        if first != 0 {
            self.int(first);
            self.op(I32_SUB);
        }
        self.arg(BR_TABLE, (last as i64 - first as i64 + 1) as u32);
        let mut next = first as i64;
        for (v, group) in cases {
            while next < *v as i64 {
                unsigned(&mut self.code, self.depth - other);
                next += 1;
            }
            unsigned(&mut self.code, self.depth - (label - group));
            next += 1;
        }
        unsigned(&mut self.code, self.depth - other);
    }
    /// The same with the selector in a local.
    pub fn choose(&mut self, selector: u32, cases: &[(i32, u32)], label: u32, other: u32) {
        if dense(cases) {
            self.arg(LOCAL_GET, selector);
            self.jump_table(cases, label, other);
        } else if cases.len() <= 4 {
            for (v, group) in cases {
                self.arg(LOCAL_GET, selector);
                if *v == 0 {
                    self.op(I32_EQZ)
                } else {
                    self.int(*v);
                    self.op(I32_EQ);
                }
                self.br(BR_IF, label - group);
            }
            self.br(BR, other);
        } else {
            let (low, high) = cases.split_at(cases.len() / 2);
            self.arg(LOCAL_GET, selector);
            self.int(high[0].0);
            self.op(I32_LT_S);
            self.open(IF, EMPTY);
            self.choose(selector, low, label, other);
            self.op(ELSE);
            self.choose(selector, high, label, other);
            self.end();
        }
    }

    // ---- conditions ----

    /// Jumps to `label` if the condition is `when`; else goes on.
    pub fn branch(&mut self, n: usize, when: bool, label: u32) {
        if let Some(v) = self.known(n) {
            if v == when {
                self.br(BR, label)
            }
            return;
        }
        let k = self.c.kind(n);
        match k {
            Unary => self.branch(n - 1, !when, label),
            And | Or => {
                // `a && b && c` leans left; its parts are tested in order.
                let from = self.spine.len();
                let mut m = n;
                while self.c.kind(m) == k && self.known(m).is_none() {
                    self.spine.push(m - 1);
                    m = self.c.left(m);
                }
                // One false part decides `&&`, one true part decides `||`.
                let decides = k == Or;
                if self.known(m) == Some(decides) {
                    // The rest never runs.
                    self.spine.truncate(from);
                    return self.branch(m, when, label);
                }
                if decides == when {
                    self.branch(m, when, label);
                    while self.spine.len() > from {
                        let Some(r) = self.spine.pop() else { break };
                        self.branch(r, when, label);
                    }
                } else {
                    let skip = self.open(BLOCK, EMPTY);
                    self.branch(m, decides, skip);
                    while self.spine.len() > from {
                        let Some(r) = self.spine.pop() else { break };
                        if self.spine.len() == from {
                            self.branch(r, when, label);
                        } else {
                            self.branch(r, decides, skip);
                        }
                    }
                    self.end();
                }
            }
            Binary | BinGe if !when && self.compares_whole(n) => {
                self.compare(n, true);
                self.br(BR_IF, label);
            }
            _ => {
                self.truth(n);
                if !when {
                    self.op(I32_EQZ)
                }
                self.br(BR_IF, label);
            }
        }
    }
    fn compares_whole(&self, n: usize) -> bool {
        let on = operator(self.c.op(n), self.c.ty[self.c.left(n)], self.c.ty[n - 1]);
        matches!(self.c.op(n), LT..=NE) && !matches!(on, Some((T_FLOAT | T_DOUBLE, _)))
    }
    /// A comparison of whole numbers, booleans or references, or its opposite.
    fn compare(&mut self, n: usize, opposite: bool) {
        let l = self.c.left(n);
        let (a, b) = (self.c.ty[l], self.c.ty[n - 1]);
        let mut op = self.c.op(n);
        let on = operator(op, a, b).map_or(T_INT, |o| o.0);
        if opposite {
            op = match op {
                LT => GE,
                GE => LT,
                GT => LE,
                LE => GT,
                EQ => NE,
                _ => EQ,
            }
        }
        self.operand_as(l, on);
        self.compare_with(op, on, n - 1);
    }
    /// The left operand is on the stack.
    fn compare_with(&mut self, op: u8, on: Ty, r: usize) {
        if on == T_OBJECT {
            if self.c.kind(r) == LitNull {
                self.op(REF_IS_NULL)
            } else {
                self.value(r);
                self.op(REF_EQ)
            }
            if op == NE {
                self.op(I32_EQZ)
            }
            return;
        }
        if op == EQ && matches!(self.c.value(r), Some(Value::Int(0) | Value::Long(0))) && matches!(on, T_INT | T_LONG | T_BOOL) {
            self.only_zero(on);
            return self.op(if on == T_LONG { I64_EQZ } else { I32_EQZ });
        }
        if op == NE && matches!(self.c.value(r), Some(Value::Int(0) | Value::Long(0))) {
            self.only_zero(on)
        }
        self.operand_as(r, on);
        self.arithmetic(op, on);
    }
    /// A condition as 0 or 1. Unlike `value`, the parts of `a ? b : c` do not count as new places for the
    /// line of a failure.
    pub fn truth(&mut self, n: usize) {
        if self.c.kind(n) == Cond && self.c.ty[n] == T_BOOL && self.c.value(n).is_none() {
            self.conditional(n, T_BOOL, false)
        } else {
            self.value_as(n, T_BOOL)
        }
    }

    // ---- expressions ----

    /// Runs an expression for what it does.
    pub fn effect(&mut self, n: usize) {
        match self.c.kind(n) {
            Assign | AssignOp | PreInc | PostInc => self.assign(n, false),
            Call => {
                self.invoke(n);
                if self.c.ty[n] != T_VOID {
                    self.op(DROP)
                }
            }
            _ => {
                self.value(n);
                self.op(DROP);
            }
        }
    }
    pub fn value_as(&mut self, n: usize, to: Ty) {
        let ty = self.c.ty[n];
        if let Some(v) = self.c.value(n) {
            if primitive(ty) && !primitive(to) {
                self.constant(v);
                return self.convert_of(n, to);
            }
            return self.constant(convert(v, to));
        }
        // Whether the value goes into a box or comes out of one, it does so after the choice.
        let same = primitive(ty) == primitive(to);
        if self.c.kind(n) == Cond && same {
            if self.c.p.tree.open_paren(n).is_some() {
                self.value(n);
                return self.convert(ty, to);
            }
            return self.conditional(n, to, true);
        }
        if self.c.kind(n) == SwitchExpr && same {
            return self.switch(n, to);
        }
        self.value(n);
        self.convert_of(n, to);
    }
    /// The value of `n`, in its own type, is on the stack.
    pub fn convert_of(&mut self, n: usize, to: Ty) {
        let ty = self.c.ty[n];
        if primitive(ty) != primitive(to) {
            self.mark = self.box_mark(n)
        }
        if is_box(ty) && primitive(to) {
            // `javac` has forgotten the type of a `null` that is chosen for certain.
            let ty = if self.c.kind(self.chosen(n)) == LitNull { boxed(to) } else { ty };
            self.unbox(n, ty);
            return self.convert(unboxed(ty), to);
        }
        self.convert(ty, to)
    }
    /// Turns a number into one of another type, or puts a primitive value into its box.
    pub fn convert(&mut self, from: Ty, to: Ty) {
        if primitive(from) && to > T_NULL {
            let m = self.c.boxing(boxed(from));
            return self.call_method(m);
        }
        if from == to || !numeric(from) || !numeric(to) {
            return;
        }
        let mut from = from;
        if from > T_INT && to <= T_INT {
            match from {
                T_LONG => self.op(I32_WRAP),
                T_FLOAT => self.code.extend_from_slice(&[0xfc, 0]),
                _ => self.code.extend_from_slice(&[0xfc, 2]),
            }
            from = T_INT
        }
        match (from, to) {
            (..=T_INT, T_LONG) => self.op(I64_EXTEND_S),
            (T_FLOAT, T_LONG) => self.code.extend_from_slice(&[0xfc, 4]),
            (T_DOUBLE, T_LONG) => self.code.extend_from_slice(&[0xfc, 6]),
            (..=T_INT, T_FLOAT) => self.op(0xb2),
            (T_LONG, T_FLOAT) => self.op(0xb4),
            (T_DOUBLE, T_FLOAT) => self.op(0xb6),
            (..=T_INT, T_DOUBLE) => self.op(0xb7),
            (T_LONG, T_DOUBLE) => self.op(0xb9),
            (T_FLOAT, T_DOUBLE) => self.op(0xbb),
            _ if widens(from, to) => {}
            (_, T_BYTE) => self.op(I32_EXTEND8),
            (_, T_SHORT) => self.op(I32_EXTEND16),
            (_, T_CHAR) => {
                self.int(0xffff);
                self.op(I32_AND);
            }
            _ => {}
        }
    }
    /// Puts the value of `n`, in its own type, on the stack.
    pub fn value(&mut self, n: usize) {
        if let Some(v) = self.c.value(n) {
            return self.constant(v);
        }
        if self.c.casts(n) {
            return self.cast_from(self.c.kept(n), self.c.ty[n], |e| e.kept_value(n));
        }
        self.kept_value(n)
    }
    /// Does `act`, which writes the expression `n`, while the variables of its patterns have their places.
    fn host(&mut self, n: usize, act: impl FnOnce(&mut Self)) {
        let before = self.places;
        self.places += self.patterns(n).0;
        self.hosted = true;
        act(self);
        self.hosted = false;
        self.places = before
    }
    /// The same before a cast to the type that its use needs.
    fn kept_value(&mut self, n: usize) {
        let k = self.c.kind(n);
        if self.patterned && !self.hosted && matches!(k, Binary | BinShr | BinUshr | BinGe | And | Or | Cond | InstanceOf) {
            return self.host(n, |e| e.kept_value(n));
        }
        match k {
            LitNull => self.code.extend_from_slice(&[REF_NULL, NULLREF as u8]),
            This => self.own_or_outer(n, true),
            New => self.create(n),
            Lambda | MethodRef | NewRef => self.closure(n),
            ClassLit => {
                self.int(self.l.number[self.c.sym[n] as usize] as i32);
                self.needed(Need::ClassOf);
            }
            NewArray | ArrayInit => self.array_value(n),
            Index => self.element(n),
            InstanceOf => self.instance_of(n),
            Cast if self.c.ty[n - 1] >= T_NULL && !(is_box(self.c.ty[n - 1]) && primitive(self.c.ty[n])) => self.cast(n),
            Name | NameLv | FieldGet => {
                let s = self.c.sym[n];
                if s == LENGTH {
                    self.length(n)
                } else if s & FIELD != 0 {
                    self.read_field(n, s & !FIELD)
                } else {
                    self.variable(s);
                }
            }
            Call => self.invoke(n),
            Binary | BinShr | BinUshr | BinGe | And | Or => self.binary(n),
            Unary => {
                let t = self.c.ty[n];
                match self.c.p.toks.kind(self.c.tok(n)) {
                    BANG => {
                        self.truth(n - 1);
                        self.op(I32_EQZ);
                    }
                    MINUS if t == T_INT || t == T_LONG => {
                        self.constant(convert(Value::Int(0), t));
                        self.value_as(n - 1, t);
                        self.op(if t == T_INT { I32_SUB } else { I64_SUB });
                    }
                    TILDE => {
                        self.value_as(n - 1, t);
                        self.constant(convert(Value::Int(-1), t));
                        self.op(if t == T_INT { I32_XOR } else { I64_XOR });
                    }
                    op => {
                        self.value_as(n - 1, t);
                        if op == MINUS {
                            self.op(if t == T_FLOAT { F32_NEG } else { F64_NEG })
                        }
                    }
                }
            }
            Assign | AssignOp | PreInc | PostInc => self.assign(n, true),
            Cond => self.conditional(n, self.c.ty[n], true),
            SwitchExpr => self.switch(n, self.c.ty[n]),
            Cast => {
                let to = self.c.ty[n];
                if self.c.kind(n - 1) == SwitchExpr && self.c.p.tree.open_paren(n - 1).is_none() {
                    self.value_as(n - 1, to);
                } else {
                    self.value(n - 1);
                    self.convert_of(n - 1, to);
                }
            }
            _ => self.op(UNREACHABLE),
        }
    }
    pub fn place_mark(&self, n: usize) -> usize {
        if self.in_library() {
            return self.box_mark(n);
        }
        let n = self.chosen(n);
        self.c.p.tree.open_paren(n).unwrap_or_else(|| place(&self.c.p.tree, n))
    }
    /// Of a choice that is known, only the chosen part is left.
    fn chosen(&self, n: usize) -> usize {
        if self.c.kind(n) != Cond {
            return n;
        }
        let (c, a, b) = self.c.arms(n);
        self.c.decided(c).map_or(n, |c| self.chosen(if c { a } else { b }))
    }
    /// The token whose line `javac` gives to putting `n` into a box or taking it out: the first one.
    pub fn box_mark(&self, n: usize) -> usize {
        if self.whole.0 == n {
            return self.whole.1;
        }
        let (n, t) = (self.chosen(n), &self.c.p.tree);
        let library = self.in_library();
        // A cast that `javac` adds for a type argument hides what is in front of it.
        let first = n - t.size(n);
        let mut front = None;
        let mut x = n + 1;
        while x > first + 1 {
            x -= 1;
            if x - t.size(x) != first {
                continue;
            }
            // What is in front of an unqualified call are not its arguments.
            if t.kind(x) == Args {
                break;
            }
            if t.open_paren(x).is_some() || self.c.casts(x) {
                front = Some(x);
                break;
            }
        }
        if let Some(x) = front
            && t.open_paren(x).is_none()
            && !library
        {
            return place(t, x);
        }
        let start = n + 1 - t.size(n);
        let mut token = t.open_paren(start).unwrap_or(t.tok(start));
        for x in start + 1..=n {
            let tok = t.open_paren(x).unwrap_or(t.tok(x));
            token = if library { token.max(tok) } else { token.min(tok) };
        }
        // In the stored library the operators have the smallest tokens, and those say no line.
        token
    }
    pub fn operand_as(&mut self, n: usize, to: Ty) {
        if matches!(self.c.kind(n), Cond | SwitchExpr) && self.c.p.tree.open_paren(n).is_some() {
            self.value(n);
            self.convert_of(n, to);
        } else {
            self.value_as(n, to)
        }
    }
    /// Is `n` a constant, or a number in a variable, which can be read whether it is needed or not?
    fn at_hand(&self, n: usize) -> bool {
        let s = self.c.sym[n];
        self.c.value(n).is_some() || self.c.kind(n) == Name && primitive(self.c.ty[n]) && s != NONE && s != LENGTH && s & FIELD == 0
    }
    fn conditional(&mut self, n: usize, ty: Ty, marks: bool) {
        if self.patterned && !self.hosted {
            return self.host(n, |e| e.conditional(n, ty, marks));
        }
        let (c, a, b) = self.c.arms(n);
        let part = |e: &mut Self, x: usize| {
            if marks {
                e.mark = if primitive(e.c.ty[x]) == primitive(ty) { e.place_mark(x) } else { e.box_mark(x) };
                e.operand_as(x, ty);
            } else {
                e.truth(x)
            }
        };
        match self.c.decided(c) {
            Some(true) => {
                if marks {
                    self.operand_as(a, ty)
                } else {
                    self.truth(a)
                }
            }
            Some(false) => {
                if marks {
                    self.operand_as(b, ty)
                } else {
                    self.truth(b)
                }
            }
            _ => {
                if marks {
                    self.mark = self.place_mark(c)
                }
                let simple = self.c.kind(c) == Binary && [a, b, c - 1, self.c.left(c)].iter().all(|&x| self.at_hand(x));
                if self.c.value(a).is_some() && self.c.value(b).is_some() || simple && primitive(ty) {
                    // Choosing between two values that are there needs no jump.
                    let mark = self.mark;
                    part(self, a);
                    part(self, b);
                    let last = core::mem::replace(&mut self.mark, mark);
                    self.truth(c);
                    let w = self.wasm(ty);
                    if w & REF == 0 {
                        self.op(SELECT);
                    } else {
                        self.code.extend_from_slice(&[SELECT_T, 1]);
                        value_type(&mut self.code, w);
                    }
                    self.mark = last;
                } else {
                    self.truth(c);
                    let w = self.wasm(ty);
                    self.open(IF, w);
                    part(self, a);
                    self.op(ELSE);
                    part(self, b);
                    self.end();
                }
            }
        }
    }
    /// `a + b + c + ...` leans left and can be long, so the left side is a loop.
    fn binary(&mut self, n: usize) {
        let from = self.spine.len();
        let mut m = n;
        while matches!(self.c.kind(m), Binary | BinShr | BinUshr | BinGe | And | Or) && self.c.value(m).is_none() {
            self.spine.push(m);
            m = self.c.left(m);
        }
        let mut start = true;
        while self.spine.len() > from {
            let Some(b) = self.spine.pop() else { break };
            let (op, r) = (self.c.op(b), b - 1);
            let left = self.c.ty[m];
            if matches!(self.c.kind(b), And | Or) {
                let decides = self.c.kind(b) == Or;
                let known = if start { self.known(m) } else { None };
                if start && known.is_none() {
                    self.truth(m)
                }
                (start, m) = (false, b);
                match known {
                    Some(v) if v == decides => self.int(v as i32),
                    Some(_) => self.truth(r),
                    None => {}
                }
                if known.is_some() {
                    continue;
                }
                self.open(IF, I32);
                if self.c.kind(b) == And {
                    self.truth(r);
                    self.op(ELSE);
                    self.int(0);
                } else {
                    self.int(1);
                    self.op(ELSE);
                    self.truth(r);
                }
                self.end();
            } else if self.c.ty[b] == T_STRING {
                if start {
                    self.text(m)
                } else if left != T_STRING {
                    self.to_text(left)
                }
                self.text(r);
                self.needed(Need::Join);
            } else {
                let on = operator(op, left, self.c.ty[r]).map_or(T_INT, |o| o.0);
                if start {
                    self.operand_as(m, on)
                } else {
                    self.convert(left, on)
                }
                self.operate(b, op, on, r);
            }
            start = false;
            m = b;
        }
    }
    /// The left operand is on the stack, in the type `on`. Works out the right one and the result.
    pub fn operate(&mut self, n: usize, op: u8, on: Ty, r: usize) {
        match op {
            SHL | SHR | USHR => {
                if let Some(v) = self.c.value(r) {
                    self.constant(convert(v, on));
                } else {
                    let count = promote(unboxed(self.c.ty[r]));
                    self.value(r);
                    self.convert_of(r, count);
                    if on == T_LONG && count != T_LONG {
                        self.op(I64_EXTEND_S)
                    } else if on != T_LONG && count == T_LONG {
                        self.op(I32_WRAP)
                    }
                }
                self.arithmetic(op, on);
            }
            SLASH | PERCENT if on == T_INT || on == T_LONG => self.divide(n, op, on, r),
            PERCENT => {
                self.convert(on, T_DOUBLE);
                self.operand_as(r, on);
                self.convert(on, T_DOUBLE);
                self.needed(Need::Remainder);
                self.convert(T_DOUBLE, on);
            }
            LT..=NE => self.compare_with(op, on, r),
            _ => {
                self.operand_as(r, on);
                self.arithmetic(op, on);
            }
        }
    }
    fn divide(&mut self, n: usize, op: u8, on: Ty, r: usize) {
        let w = if on == T_INT { I32 } else { I64 };
        let (eqz, eq, sub) = if on == T_INT { (I32_EQZ, I32_EQ, I32_SUB) } else { (I64_EQZ, I64_EQ, I64_SUB) };
        let minus = convert(Value::Int(-1), on);
        if !may_throw(self.c, n) {
            if op == SLASH && self.c.value(r).map(|v| convert(v, on)) == Some(minus) {
                // The machine's division would fail for the smallest number.
                let a = self.take(w);
                self.arg(LOCAL_SET, a);
                self.constant(convert(Value::Int(0), on));
                self.arg(LOCAL_GET, a);
                self.op(sub);
                self.give(w, a);
            } else if !self.shifted(op, on, r) {
                self.operand_as(r, on);
                self.arithmetic(op, on);
            }
            return;
        }
        self.operand_as(r, on);
        let b = self.take(w);
        self.arg(LOCAL_TEE, b);
        self.op(eqz);
        self.leave_if(Cold::Divide);
        if op == PERCENT {
            self.arg(LOCAL_GET, b);
            self.arithmetic(op, on);
        } else {
            let a = self.take(w);
            self.arg(LOCAL_SET, a);
            self.arg(LOCAL_GET, b);
            self.constant(minus);
            self.op(eq);
            self.open(IF, w);
            self.constant(convert(Value::Int(0), on));
            self.arg(LOCAL_GET, a);
            self.op(sub);
            self.op(ELSE);
            self.arg(LOCAL_GET, a);
            self.arg(LOCAL_GET, b);
            self.arithmetic(op, on);
            self.end();
            self.give(w, a);
        }
        self.give(w, b);
    }
    /// Division by a power of two, if `r` is one, with shifts. Real division rounds towards zero and a shift
    /// rounds down, so a negative number first gets 2^k - 1 added.
    fn shifted(&mut self, op: u8, on: Ty, r: usize) -> bool {
        let by = match self.c.value(r) {
            Some(Value::Int(v)) => v as i64,
            Some(Value::Long(v)) => v,
            _ => return false,
        };
        if by < 2 || by & (by - 1) != 0 {
            return false;
        }
        let (w, bits) = if on == T_INT { (I32, 32) } else { (I64, 64) };
        let k = by.trailing_zeros() as i64;
        let number = |e: &mut Self, v: i64| e.constant(convert(Value::Long(v), on));
        let start = self.code.len();
        let a = self.take(w);
        self.arg(LOCAL_TEE, a);
        self.arg(LOCAL_GET, a);
        if op == PERCENT {
            self.arg(LOCAL_GET, a)
        }
        if k > 1 {
            number(self, bits - 1);
            self.arithmetic(SHR, on);
        }
        number(self, bits - k);
        self.arithmetic(USHR, on);
        self.arithmetic(PLUS, on);
        if op == SLASH {
            number(self, k);
            self.arithmetic(SHR, on);
        } else {
            number(self, -by);
            self.arithmetic(AMP, on);
            self.arithmetic(MINUS, on);
            self.last_rest = (start, self.code.len(), by - 1);
        }
        self.give(w, a);
        true
    }
    /// The number on the stack is only compared with zero. If it is the rest of a division by a power of
    /// two, its lowest bits are enough.
    fn only_zero(&mut self, on: Ty) {
        let (start, end, mask) = self.last_rest;
        if end == self.code.len() {
            self.code.truncate(start);
            while self.uses.last().is_some_and(|u| u.0 >= start) {
                self.uses.pop();
            }
            (self.last_set.1, self.last_store.1, self.last_rest.1) = (usize::MAX, usize::MAX, usize::MAX);
            self.constant(convert(Value::Long(mask), on));
            self.arithmetic(AMP, on);
        }
    }
    /// Both operands are on the stack.
    pub fn arithmetic(&mut self, op: u8, on: Ty) {
        // In the order of the token kinds from `PLUS` on: + - * / % & | ^ << >> >>> < > <= >= == !=
        const INT: [u8; 17] = [0x6a, 0x6b, 0x6c, 0x6d, 0x6f, 0x71, 0x72, 0x73, 0x74, 0x75, 0x76, 0x48, 0x4a, 0x4c, 0x4e, 0x46, 0x47];
        const LONG: [u8; 17] = [0x7c, 0x7d, 0x7e, 0x7f, 0x81, 0x83, 0x84, 0x85, 0x86, 0x87, 0x88, 0x53, 0x55, 0x57, 0x59, 0x51, 0x52];
        const FLOAT: [u8; 17] = [0x92, 0x93, 0x94, 0x95, 0, 0, 0, 0, 0, 0, 0, 0x5d, 0x5e, 0x5f, 0x60, 0x5b, 0x5c];
        const DOUBLE: [u8; 17] = [0xa0, 0xa1, 0xa2, 0xa3, 0, 0, 0, 0, 0, 0, 0, 0x63, 0x64, 0x65, 0x66, 0x61, 0x62];
        let table = match on {
            T_LONG => &LONG,
            T_FLOAT => &FLOAT,
            T_DOUBLE => &DOUBLE,
            _ => &INT,
        };
        self.op(table[(op - PLUS) as usize])
    }
}
