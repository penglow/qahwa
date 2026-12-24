//! The checked tree to WebAssembly. Java's control flow is structured, so every statement becomes blocks
//! and branches directly.
use crate::check::*;
use crate::fold::*;
use crate::link::{Func, Links, initializers, may_throw};
use crate::literal::Value;
use crate::names::Names;
use crate::parse::place;
use crate::tok::{AMP, BANG, EQ, GE, GT, LE, LT, MINUS, NE, PERCENT, PLUS, PLUSPLUS, SHL, SHR, SLASH, TILDE, USHR};
use crate::tree::*;
use crate::wasm::*;
use alloc::collections::BinaryHeap;
use alloc::vec::Vec;

/// Where string constants start; the library's fixed buffers are below.
const CONSTANTS: u32 = 8360;
/// Imports: `write(stream, at, count)`, and for stack traces `trace()` and `frames(trace, at, room)`.
const WRITE: u32 = 0;
const TRACE: u32 = 1;
const FRAMES: u32 = 2;
/// Tags: an exception, and one that happened inside a static initializer.
const FAILED: u32 = 0;
const FAILED_FIRST: u32 = 1;

fn wasm_type(t: Ty) -> u8 {
    match t {
        T_LONG => I64,
        T_FLOAT => F32,
        T_DOUBLE => F64,
        _ => I32,
    }
}
fn results(t: Ty) -> Vec<u8> {
    if t == T_VOID { Vec::new() } else { alloc::vec![wasm_type(t)] }
}
/// Whether a jump table for these cases, which are in order, is not much larger than their number.
fn dense(cases: &[(i32, u32)]) -> bool {
    match cases {
        [first, .., last] => cases.len() >= 4 && last.0 as i64 - (first.0 as i64) < cases.len() as i64 * 4,
        _ => false,
    }
}
fn is_complex(k: u8) -> bool {
    matches!(k, And | Or)
}

/// A place that `break`, `continue` and `yield` can jump to, as the depth of its block.
struct Target {
    node: usize,
    end: u32,
    again: u32,
}
/// Things numbered while code is written, because only code that is written needs them.
#[derive(Default)]
struct Shared {
    types: Types,
    globals: List,
    field: Vec<u32>,
    /// Whether a class has started its initializers, by class.
    started: Vec<u32>,
    /// The two stacks of an uncaught exception.
    traces: Option<u32>,
    /// The string constants, and where each is.
    constants: Names,
    addresses: Vec<u32>,
    data: Vec<u8>,
}
struct Emitter<'c, 'p, 'a> {
    c: &'c mut Checker<'p, 'a>,
    l: &'c Links,
    s: Shared,
    imports: u32,

    // The function being written.
    code: Vec<u8>,
    locals: Vec<u8>,
    params: u32,
    /// Locals whose scope has ended, by type.
    free: Vec<(u8, u32)>,
    scope: Vec<(u8, u32)>,
    depth: u32,
    targets: Vec<Target>,
    class: u32,
    /// The result type of the method.
    ret: Ty,
    /// The token whose line a failure is reported at.
    mark: usize,
    /// (offset in this function, token) of every call that can be part of a stack trace.
    sites: Vec<(u32, u32)>,
    /// The newest `local.set`: its start and end in `code`, and the local.
    last_set: (usize, usize, u32),
    /// The newest rest of a division by a power of two: its start and end in `code`, and its lowest bits.
    last_rest: (usize, usize, i64),
    spine: Vec<usize>,
    /// The switch expression being written, and the type its results are converted to.
    switch_ty: (usize, Ty),
    /// A switch expression whose results are printed by `IO.print` or `IO.println`, and which one.
    io_switch: (usize, bool),
}

pub fn emit(c: &mut Checker, l: &Links) -> Vec<u8> {
    let s = Shared {
        field: alloc::vec![NONE; c.fields.len()],
        started: alloc::vec![NONE; c.classes.len()],
        ..Shared::default()
    };
    let mut e = Emitter {
        c,
        l,
        s,
        imports: if l.throws { 3 } else { 1 },
        code: Vec::new(),
        locals: Vec::new(),
        params: 0,
        free: Vec::new(),
        scope: Vec::new(),
        depth: 0,
        targets: Vec::new(),
        class: NONE,
        ret: T_VOID,
        mark: 0,
        sites: Vec::new(),
        last_set: (0, usize::MAX, 0),
        last_rest: (0, usize::MAX, 0),
        spine: Vec::new(),
        switch_ty: (usize::MAX, T_VOID),
        io_switch: (usize::MAX, false),
    };
    e.module()
}

impl Emitter<'_, '_, '_> {
    fn module(&mut self) -> Vec<u8> {
        let mut imports = List::default();
        for (n, p, r) in [
            ("write", &[I32, I32, I32][..], &[][..]),
            ("trace", &[], &[EXTERNREF]),
            ("frames", &[EXTERNREF, I32, I32], &[I32]),
        ] {
            if imports.count < self.imports {
                imports.next();
                name(&mut imports.bytes, b"host");
                name(&mut imports.bytes, n.as_bytes());
                imports.bytes.push(0);
                let t = self.s.types.get(p, r);
                unsigned(&mut imports.bytes, t);
            }
        }
        let mut functions = List::default();
        let mut code = List::default();
        let mut starts = Vec::new();
        let mut sites = Vec::new();
        for i in 0..self.l.funcs.len() {
            let (params, results) = self.function(self.l.funcs[i]);
            let t = self.s.types.get(&params, &results);
            functions.next();
            unsigned(&mut functions.bytes, t);
            // Neighbouring locals of one type are declared together.
            let mut locals = Vec::new();
            let mut groups = 0;
            for g in self.locals.chunk_by(|a, b| a == b) {
                unsigned(&mut locals, g.len() as u32);
                locals.push(g[0]);
                groups += 1;
            }
            let mut head = Vec::new();
            unsigned(&mut head, groups);
            head.extend_from_slice(&locals);
            code.next();
            unsigned(&mut code.bytes, (head.len() + self.code.len()) as u32);
            code.bytes.extend_from_slice(&head);
            let start = code.bytes.len() as u32;
            code.bytes.extend_from_slice(&self.code);
            starts.push(start);
            sites.extend(self.sites.iter().map(|s| (start + s.0, s.1)));
        }

        let mut out = Vec::with_capacity(code.bytes.len() + self.s.data.len() + 512);
        out.extend_from_slice(b"\0asm\x01\0\0\0");
        let mut tags = List::default();
        if self.l.throws {
            for n in 1..3 {
                tags.next();
                tags.bytes.push(0);
                let t = self.s.types.get(&[EXTERNREF; 2][..n], &[]);
                unsigned(&mut tags.bytes, t);
            }
        }
        self.s.types.section(&mut out);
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
        let run = self.index(self.l.funcs.len() as u32 - 1);
        let flush = self.index(self.l.method[self.l.flush as usize]);
        for (n, kind, i) in [("memory", 2, 0), ("run", 0, run), ("flush", 0, flush)] {
            exports.next();
            name(&mut exports.bytes, n.as_bytes());
            exports.bytes.push(kind);
            unsigned(&mut exports.bytes, i);
        }
        section(&mut out, 7, &exports);
        section(&mut out, 10, &code);
        let start = (out.len() - code.bytes.len()) as u32;
        if !self.s.data.is_empty() {
            let mut data = List::default();
            data.next();
            data.bytes.extend_from_slice(&[0, I32_CONST]);
            signed(&mut data.bytes, CONSTANTS as i64);
            data.bytes.push(END);
            name(&mut data.bytes, &self.s.data);
            section(&mut out, 11, &data);
        }
        self.positions(&mut out, start, &sites);
        out
    }
    /// The custom section for stack traces. The names of the files; then for every function its name, or
    /// nothing if a trace leaves it out, and its file; then the offset and line of every call, as
    /// differences to the one before.
    fn positions(&self, out: &mut Vec<u8>, start: u32, sites: &[(u32, u32)]) {
        let mut b = Vec::new();
        name(&mut b, b"java");
        unsigned(&mut b, self.c.p.files.len() as u32);
        for f in self.c.p.files {
            name(&mut b, f.name.as_bytes())
        }
        unsigned(&mut b, self.imports);
        unsigned(&mut b, self.l.funcs.len() as u32);
        for f in &self.l.funcs {
            let (class, method): (u32, &[u8]) = match f {
                Func::Method(m) => {
                    let m = &self.c.methods[*m as usize];
                    (m.class, self.c.p.names.get(m.name))
                }
                Func::Static(c) => (*c, b"<clinit>"),
                Func::Instance(c) => (*c, b"<init>"),
                _ => (NONE, b""),
            };
            if class == NONE || self.c.classes[class as usize].library {
                b.push(0);
                continue;
            }
            let class = &self.c.classes[class as usize];
            let file = self.c.p.file_of(self.c.p.toks.pos(class.tok));
            let mut full = Vec::new();
            if class.package != NONE {
                full.extend_from_slice(self.c.p.names.get(class.package));
                full.push(b'.')
            }
            if class.implicit || class.outer != NONE {
                let n = self.c.p.files[file].name;
                full.extend_from_slice(n.strip_suffix(".java").unwrap_or(n).as_bytes());
                if !class.implicit {
                    full.push(b'$')
                }
            }
            if !class.implicit {
                full.extend_from_slice(self.c.p.names.get(class.name))
            }
            full.push(b'.');
            full.extend_from_slice(method);
            name(&mut b, &full);
            unsigned(&mut b, file as u32);
        }
        unsigned(&mut b, sites.len() as u32);
        let mut lines = self.c.p.lines();
        let (mut offset, mut line) = (0, 0);
        for (at, tok) in sites {
            let l = lines.line(self.c.p.toks.pos(*tok as usize));
            unsigned(&mut b, start + at - offset);
            signed(&mut b, l as i64 - line);
            offset = start + at;
            line = l as i64;
        }
        out.push(0);
        name(out, &b);
    }

    // ---- small pieces ----

    fn op(&mut self, op: u8) {
        self.code.push(op)
    }
    fn arg(&mut self, op: u8, v: u32) {
        // Setting a local and reading it again is one instruction.
        if op == LOCAL_GET && self.last_set.1 == self.code.len() && self.last_set.2 == v {
            self.code[self.last_set.0] = LOCAL_TEE;
            return self.last_set.1 = usize::MAX;
        }
        let start = self.code.len();
        self.code.push(op);
        unsigned(&mut self.code, v);
        if op == LOCAL_SET {
            self.last_set = (start, self.code.len(), v)
        }
    }
    fn int(&mut self, v: i32) {
        self.code.push(I32_CONST);
        signed(&mut self.code, v as i64);
    }
    fn index(&self, func: u32) -> u32 {
        self.imports + func
    }
    fn open(&mut self, op: u8, ty: u8) -> u32 {
        self.code.extend_from_slice(&[op, ty]);
        self.depth += 1;
        self.depth
    }
    fn end(&mut self) {
        self.code.push(END);
        self.depth -= 1;
    }
    fn br(&mut self, op: u8, label: u32) {
        self.arg(op, self.depth - label)
    }
    /// A call that belongs in stack traces.
    fn call(&mut self, func: u32) {
        self.sites.push((self.code.len() as u32, self.mark as u32));
        self.arg(CALL, self.index(func));
    }
    fn call_method(&mut self, m: u32) {
        self.call(self.l.method[m as usize])
    }
    fn take(&mut self, ty: u8) -> u32 {
        if let Some(i) = self.free.iter().rposition(|f| f.0 == ty) {
            return self.free.swap_remove(i).1;
        }
        self.locals.push(ty);
        self.params + self.locals.len() as u32 - 1
    }
    fn give(&mut self, ty: u8, local: u32) {
        self.free.push((ty, local))
    }
    fn leave(&mut self, depth: usize) {
        while self.scope.len() > depth {
            if let Some(l) = self.scope.pop() {
                self.free.push(l)
            }
        }
    }
    fn constant(&mut self, v: Value) {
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
                let at = self.string(s);
                self.int(at as i32)
            }
        }
    }
    /// The address of a string constant: its length, negative if half a character is inside, and its text.
    fn string(&mut self, s: u32) -> u32 {
        let text = &self.c.p.values.strings[s as usize];
        let id = self.s.constants.id(text) as usize;
        if let Some(at) = self.s.addresses.get(id) {
            return *at;
        }
        let half = text.windows(2).any(|w| w[0] == 0xed && w[1] >= 0xa0);
        let n = text.len() as i32;
        let at = CONSTANTS + self.s.data.len() as u32;
        self.s.data.extend_from_slice(&if half { -n } else { n }.to_le_bytes());
        self.s.data.extend_from_slice(text);
        self.s.data.resize(self.s.data.len().next_multiple_of(4), 0);
        self.s.addresses.push(at);
        at
    }
    /// A new global variable with a first value, or zero.
    fn global(&mut self, ty: u8, first: Option<Value>) -> u32 {
        let zero = match ty {
            I64 => Value::Long(0),
            F32 => Value::Float(0.0),
            F64 => Value::Double(0.0),
            _ => Value::Int(0),
        };
        let code = core::mem::take(&mut self.code);
        self.constant(first.unwrap_or(zero));
        let first = core::mem::replace(&mut self.code, code);
        let g = &mut self.s.globals;
        g.bytes.extend_from_slice(&[ty, 1]);
        g.bytes.extend_from_slice(&first);
        g.bytes.push(END);
        g.next()
    }
    fn field(&mut self, f: u32) -> u32 {
        let i = f as usize;
        if self.s.field[i] == NONE {
            let v = &self.c.fields[i];
            let ty = v.ty;
            let first = if v.flags & HAS_INIT != 0 && !self.l.late[i] {
                self.c.value(v.node - 1).map(|x| convert(x, ty))
            } else {
                None
            };
            self.s.field[i] = self.global(wasm_type(ty), first);
        }
        self.s.field[i]
    }
    fn started(&mut self, class: u32) -> u32 {
        if self.s.started[class as usize] == NONE {
            self.s.started[class as usize] = self.global(I32, None)
        }
        self.s.started[class as usize]
    }
    fn traces(&mut self) -> u32 {
        if self.s.traces.is_none() {
            self.s.traces = Some(self.s.globals.count);
            for _ in 0..2 {
                self.s.globals.next();
                self.s.globals.bytes.extend_from_slice(&[EXTERNREF, 1, 0xd0, EXTERNREF, END]);
            }
        }
        self.s.traces.unwrap_or(0)
    }
    /// Runs the static initializers of another class if this is its first use.
    fn first_use(&mut self, class: u32) {
        let f = self.l.first[class as usize];
        if f != NONE && class != self.class {
            let g = self.started(class);
            self.arg(GLOBAL_GET, g);
            self.op(I32_EQZ);
            self.open(IF, EMPTY);
            self.call(f);
            self.end();
        }
    }

    // ---- functions ----

    /// Writes the code of a function and returns its parameters and results.
    fn function(&mut self, f: Func) -> (Vec<u8>, Vec<u8>) {
        self.code.clear();
        self.locals.clear();
        self.free.clear();
        self.scope.clear();
        self.sites.clear();
        (self.last_set.1, self.last_rest.1) = (usize::MAX, usize::MAX);
        self.depth = 0;
        self.params = 0;
        self.class = NONE;
        let mut sig = (Vec::new(), Vec::new());
        match f {
            Func::Method(m) => {
                let x = &self.c.methods[m as usize];
                let ret = x.ret;
                let (node, body, params) = (x.node, x.body.unwrap_or(0), x.params);
                self.class = x.class;
                self.ret = ret;
                sig.0 = self.c.params[params.0..params.1].iter().map(|t| wasm_type(*t)).collect();
                sig.1 = results(ret);
                self.params = sig.0.len() as u32;
                let mut i = 0;
                for n in node + 1 - self.c.p.tree.size(node)..body + 1 - self.c.p.tree.size(body) {
                    if self.c.kind(n) == Param {
                        let v = self.c.sym[n] as usize;
                        self.c.locals[v].slot = i;
                        i += 1;
                    }
                }
                self.stat(body);
                if ret != T_VOID {
                    self.op(UNREACHABLE)
                }
            }
            Func::Static(class) | Func::Instance(class) => {
                self.class = class;
                for m in initializers(self.c, class, matches!(f, Func::Static(_))) {
                    match m {
                        Member::Init(n, _) => self.stat(n - 1),
                        Member::Field(f) if self.c.fields[f as usize].flags & HAS_INIT != 0 => {
                            let v = &self.c.fields[f as usize];
                            let (node, ty, constant) = (v.node, v.ty, v.cst != 0);
                            // Every use of a constant already has its value.
                            if !constant {
                                self.mark = self.c.tok(node);
                                self.value_as(node - 1, ty);
                                let g = self.field(f);
                                self.arg(GLOBAL_SET, g);
                            }
                        }
                        _ => {}
                    }
                }
            }
            Func::First(class) => {
                let g = self.started(class);
                self.int(1);
                self.arg(GLOBAL_SET, g);
                // `Static` comes right after `First`.
                let code = self.l.first[class as usize] + 1;
                if self.l.throws {
                    let caught = self.open(BLOCK, EXTERNREF);
                    self.catch(&[(FAILED, caught)]);
                    self.call(code);
                    self.end();
                    self.op(RETURN);
                    self.end();
                    self.arg(CALL, TRACE);
                    self.arg(THROW, FAILED_FIRST);
                } else {
                    self.call(code)
                }
            }
            Func::Divide => {
                self.arg(CALL, TRACE);
                self.arg(THROW, FAILED);
            }
            Func::Run => {
                sig = (alloc::vec![I32], alloc::vec![I32]);
                self.params = 1;
                self.run();
            }
        }
        self.op(END);
        sig
    }
    /// Opens a `try_table` that sends each tag to a block.
    fn catch(&mut self, tags: &[(u32, u32)]) {
        self.code.extend_from_slice(&[TRY_TABLE, EMPTY]);
        unsigned(&mut self.code, tags.len() as u32);
        for (tag, label) in tags {
            self.code.push(0);
            unsigned(&mut self.code, *tag);
            // Counted from outside the new block.
            unsigned(&mut self.code, self.depth - label);
        }
        self.depth += 1;
    }
    fn run(&mut self) {
        let entry = self.l.entry;
        let m = &self.c.methods[entry as usize];
        let (class, args) = (m.class, m.params.1 > m.params.0);
        if self.l.instance_error != NONE {
            self.call_method(self.l.instance_error);
            self.int(1);
            return;
        }
        if self.l.throws {
            let caught = self.open(BLOCK, EXTERNREF);
            let two = self.s.types.get(&[], &[EXTERNREF; 2]);
            self.op(BLOCK);
            signed(&mut self.code, two as i64);
            self.depth += 1;
            self.catch(&[(FAILED, caught), (FAILED_FIRST, self.depth)]);
        }
        self.first_use(class);
        if let Some(i) = self.l.funcs.iter().position(|f| matches!(f, Func::Instance(_))) {
            self.call(i as u32)
        }
        if args {
            self.arg(LOCAL_GET, 0)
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
            let t = self.traces();
            self.arg(GLOBAL_SET, t + 1);
            self.arg(GLOBAL_SET, t);
            self.call_method(self.l.initializer);
            self.int(1);
            self.op(RETURN);
            self.end();
            self.arg(GLOBAL_SET, t);
            self.call_method(self.l.arithmetic);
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
    fn children(&self, n: usize) -> Vec<usize> {
        let mut v = Vec::new();
        self.c.p.tree.children(n, &mut v);
        v
    }
    fn target(&mut self, node: usize, end: u32, again: u32) {
        self.targets.push(Target { node, end, again })
    }
    fn jump(&mut self, node: usize, again: bool) {
        if let Some(t) = self.targets.iter().rev().find(|t| t.node == node) {
            self.br(BR, if again { t.again } else { t.end })
        }
    }
    /// A constant condition.
    fn known(&self, n: usize) -> Option<bool> {
        match self.c.value(n) {
            Some(Value::Int(v)) => Some(v != 0),
            _ => None,
        }
    }
    fn stat(&mut self, n: usize) {
        let k = self.c.kind(n);
        if k == BlockMark || k == Empty {
            return;
        }
        self.mark = self.c.tok(n);
        match k {
            Block => {
                let depth = self.scope.len();
                let kids = self.children(n);
                self.stats(&kids);
                self.leave(depth);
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
                let end = self.open(BLOCK, EMPTY);
                let top = self.open(LOOP, EMPTY);
                self.target(n, end, top);
                self.mark = self.c.tok(n) + 1;
                self.branch(kids[1], false, end);
                self.stat(kids[3]);
                self.br(BR, top);
                self.end();
                self.end();
                self.targets.pop();
            }
            Do => {
                let kids = self.children(n);
                let end = self.open(BLOCK, EMPTY);
                let top = self.open(LOOP, EMPTY);
                let again = self.c.sym[n] == 1;
                let next = if again { self.open(BLOCK, EMPTY) } else { 0 };
                self.target(n, end, next);
                self.stat(kids[1]);
                if again {
                    self.end()
                }
                self.mark = self.c.tok(kids[2]);
                self.branch(kids[3], true, top);
                self.end();
                self.end();
                self.targets.pop();
            }
            For => {
                let depth = self.scope.len();
                let kids = self.children(n);
                let mark = kids.iter().position(|x| self.c.kind(*x) == LoopMark).unwrap_or(0);
                if self.c.kind(kids[0]) != ForNone {
                    self.stats(&kids[..mark])
                }
                let end = self.open(BLOCK, EMPTY);
                let top = self.open(LOOP, EMPTY);
                let again = self.c.sym[n] == 1;
                let cond = kids[mark + 1];
                if self.c.kind(cond) != ForNone {
                    self.mark = place(&self.c.p.tree, cond);
                    self.branch(cond, false, end);
                }
                let next = if again { self.open(BLOCK, EMPTY) } else { 0 };
                self.target(n, end, next);
                self.stat(n - 1);
                if again {
                    self.end()
                }
                let update = self.children(kids[mark + 3]);
                self.stats(&update);
                self.br(BR, top);
                self.end();
                self.end();
                self.targets.pop();
                self.leave(depth);
            }
            Label => {
                let end = self.open(BLOCK, EMPTY);
                self.target(n, end, 0);
                self.stat(n - 1);
                self.end();
                self.targets.pop();
            }
            Switch => self.switch(n, T_VOID, None),
            Break | Continue => self.jump(self.c.sym[n] as usize, k == Continue),
            Yield => self.give_result(self.c.sym[n] as usize, n - 1),
            Return => {
                self.value_as(n - 1, self.ret);
                self.op(RETURN);
            }
            ReturnVoid => self.op(RETURN),
            _ => {}
        }
    }
    fn give_result(&mut self, switch: usize, n: usize) {
        if self.io_switch.0 == switch {
            self.io_print(n, self.io_switch.1);
        } else {
            let to = if self.switch_ty.0 == switch { self.switch_ty.1 } else { self.c.ty[switch] };
            self.value_as(n, to);
        }
        self.jump(switch, false);
    }
    fn declare(&mut self, v: usize) {
        self.mark = self.c.tok(v);
        let i = self.c.sym[v] as usize;
        let (ty, init) = (self.c.locals[i].ty, self.c.locals[i].flags & HAS_INIT != 0);
        if self.c.locals[i].cst != 0 {
            return; // every use has the value
        }
        // The slot comes first: code that never runs may read the variable in its own initializer.
        let w = wasm_type(ty);
        let local = self.take(w);
        self.scope.push((w, local));
        self.c.locals[i].slot = local;
        if init {
            self.value_as(v - 1, ty);
            self.arg(LOCAL_SET, local)
        }
    }
    fn if_stat(&mut self, n: usize) {
        let base = self.depth;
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
                    self.open(IF, EMPTY);
                    self.stat(kids[2]);
                    if other.is_some() {
                        self.op(ELSE)
                    }
                }
            }
            let Some(other) = other else { break };
            if self.c.kind(other) != If {
                self.stat(other);
                break;
            }
            n = other;
        }
        while self.depth > base {
            self.end()
        }
    }
    /// A switch statement or expression.
    fn switch(&mut self, n: usize, ty: Ty, io: Option<bool>) {
        let statement = self.c.kind(n) == Switch;
        let kids = self.children(n);
        let groups = &kids[2..];
        let end = self.open(BLOCK, if statement || ty == T_VOID { EMPTY } else { wasm_type(ty) });
        self.target(n, end, 0);
        let outer = core::mem::replace(&mut self.switch_ty, (n, ty));
        let outer_io = core::mem::replace(&mut self.io_switch, io.map_or((usize::MAX, false), |p| (n, p)));
        let depth = self.scope.len();
        let mut cases = BinaryHeap::new();
        let mut default = None;
        let mut bodies = Vec::new();
        for (i, g) in groups.iter().enumerate() {
            let mut parts = self.children(*g);
            let mark = parts.iter().position(|x| self.c.kind(*x) == CaseMark).unwrap_or(0);
            for l in &parts[..mark] {
                if self.c.kind(*l) == CaseDefault {
                    default = Some(i as u32)
                } else if let Some(Value::Int(v)) = self.c.value(*l) {
                    cases.push((v, i as u32))
                }
            }
            parts.drain(..=mark);
            bodies.push(parts);
        }
        // The library's `sort` would add 9 KB to the compiler.
        let cases = cases.into_sorted_vec();
        let count = groups.len() as u32;
        for _ in groups {
            self.open(BLOCK, EMPTY);
        }
        // Group i starts at the end of the block that is i levels out.
        let label = self.depth;
        let other = default.map_or(if statement { end } else { label + 1 - count }, |d| label - d);
        self.value(kids[0]);
        if dense(&cases) {
            self.table(&cases, label, other)
        } else {
            let selector = self.take(I32);
            self.arg(LOCAL_SET, selector);
            self.choose(selector, &cases, label, other);
            self.give(I32, selector);
        }
        for (g, body) in groups.iter().zip(bodies) {
            self.end();
            let inner = self.scope.len();
            if self.c.kind(*g) == CaseArrow && !statement && self.c.kind(g - 1) == ExprStmt {
                self.mark = self.c.tok(g - 1);
                self.give_result(n, g - 2);
            } else {
                self.stats(&body);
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
        self.io_switch = outer_io;
        self.end();
        self.leave(depth);
        self.targets.pop();
        self.mark = self.c.p.toks.val(self.c.tok(kids[1])) as usize;
    }
    /// Takes the selector from the stack and jumps to its group, or to `other` if no case has it.
    fn table(&mut self, cases: &[(i32, u32)], label: u32, other: u32) {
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
    fn choose(&mut self, selector: u32, cases: &[(i32, u32)], label: u32, other: u32) {
        if dense(cases) {
            self.arg(LOCAL_GET, selector);
            self.table(cases, label, other);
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
    fn branch(&mut self, n: usize, when: bool, label: u32) {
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
            Binary if !when && self.compares_whole(n) => {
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
        let l = self.c.left(n);
        matches!(self.c.op(n), LT..=NE) && self.c.ty[l] != T_FLOAT && self.c.ty[l] != T_DOUBLE && self.c.ty[n - 1] != T_FLOAT && self.c.ty[n - 1] != T_DOUBLE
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
    fn truth(&mut self, n: usize) {
        if self.c.kind(n) == Cond && self.c.value(n).is_none() {
            self.conditional(n, T_BOOL, false)
        } else {
            self.value(n)
        }
    }

    // ---- expressions ----

    /// Runs an expression for what it does.
    fn effect(&mut self, n: usize) {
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
    fn value_as(&mut self, n: usize, to: Ty) {
        if let Some(v) = self.c.value(n) {
            return self.constant(convert(v, to));
        }
        if self.c.kind(n) == Cond && primitive(to) {
            if self.c.p.tree.open_paren(n).is_some() {
                self.value(n);
                return self.convert(self.c.ty[n], to);
            }
            return self.conditional(n, to, true);
        }
        if self.c.kind(n) == SwitchExpr && primitive(to) {
            return self.switch(n, to, None);
        }
        self.value(n);
        self.convert(self.c.ty[n], to);
    }
    fn convert(&mut self, from: Ty, to: Ty) {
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
    fn value(&mut self, n: usize) {
        if let Some(v) = self.c.value(n) {
            return self.constant(v);
        }
        let k = self.c.kind(n);
        match k {
            LitNull => self.int(0),
            Name | NameLv | FieldGet => {
                let s = self.c.sym[n];
                if s == LENGTH {
                    // The array of `main` is kept as its length.
                    self.value(n - 1);
                } else if s & FIELD != 0 {
                    let f = s & !FIELD;
                    self.first_use(self.c.fields[f as usize].class);
                    let g = self.field(f);
                    self.arg(GLOBAL_GET, g);
                } else {
                    self.arg(LOCAL_GET, self.c.locals[s as usize].slot);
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
            SwitchExpr => self.switch(n, self.c.ty[n], None),
            Cast => {
                let to = self.c.ty[n];
                if self.c.kind(n - 1) == SwitchExpr && self.c.p.tree.open_paren(n - 1).is_none() {
                    self.value_as(n - 1, to);
                } else {
                    self.value(n - 1);
                    self.convert(self.c.ty[n - 1], to);
                }
            }
            _ => self.op(UNREACHABLE),
        }
    }
    fn place_mark(&self, n: usize) -> usize {
        self.c.p.tree.open_paren(n).unwrap_or_else(|| place(&self.c.p.tree, n))
    }
    fn operand_as(&mut self, n: usize, to: Ty) {
        if matches!(self.c.kind(n), Cond | SwitchExpr) && self.c.p.tree.open_paren(n).is_some() {
            self.value(n);
            self.convert(self.c.ty[n], to);
        } else {
            self.value_as(n, to)
        }
    }
    fn conditional(&mut self, n: usize, ty: Ty, marks: bool) {
        let (c, a, b) = self.c.arms(n);
        let part = |e: &mut Self, x: usize| {
            if marks {
                e.mark = e.place_mark(x);
                e.operand_as(x, ty);
            } else {
                e.truth(x)
            }
        };
        match self.known(c) {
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
                if self.c.value(a).is_some() && self.c.value(b).is_some() {
                    // Choosing between two constants needs no jump.
                    let mark = self.mark;
                    part(self, a);
                    part(self, b);
                    let last = core::mem::replace(&mut self.mark, mark);
                    self.truth(c);
                    self.op(SELECT);
                    self.mark = last;
                } else {
                    self.truth(c);
                    self.open(IF, wasm_type(ty));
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
                if start {
                    self.truth(m)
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
    fn operate(&mut self, n: usize, op: u8, on: Ty, r: usize) {
        match op {
            SHL | SHR | USHR => {
                if let Some(v) = self.c.value(r) {
                    self.constant(convert(v, on));
                } else {
                    self.value(r);
                    let count = self.c.ty[r];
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
                self.call_method(self.l.remainder);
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
        let w = wasm_type(on);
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
        self.open(IF, EMPTY);
        self.call(self.l.divide);
        self.op(UNREACHABLE);
        self.end();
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
            (self.last_set.1, self.last_rest.1) = (usize::MAX, usize::MAX);
            self.constant(convert(Value::Long(mask), on));
            self.arithmetic(AMP, on);
        }
    }
    /// Both operands are on the stack.
    fn arithmetic(&mut self, op: u8, on: Ty) {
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
    /// Assignments, `++` and `--`, with or without their value on the stack afterwards.
    fn assign(&mut self, n: usize, keep: bool) {
        let k = self.c.kind(n);
        let step = matches!(k, PreInc | PostInc);
        let l = if step { n - 1 } else { self.c.p.tree.before(n - 1) };
        let s = self.c.sym[l];
        let ty = self.c.ty[l];
        let field = s & FIELD != 0;
        let (class, place) = if field {
            let f = s & !FIELD;
            (self.c.fields[f as usize].class, self.field(f))
        } else {
            (NONE, self.c.locals[s as usize].slot)
        };
        let (get, set) = if field { (GLOBAL_GET, GLOBAL_SET) } else { (LOCAL_GET, LOCAL_SET) };
        if k == Assign {
            self.value_as(n - 1, ty);
            if field {
                self.first_use(class)
            }
        } else {
            if field {
                self.first_use(class)
            }
            self.arg(get, place);
            if k == PostInc && keep {
                self.arg(get, place)
            }
            if step {
                let on = promote(ty);
                self.convert(ty, on);
                self.constant(convert(Value::Int(1), on));
                self.arithmetic(if self.c.p.toks.kind(self.c.tok(n)) == PLUSPLUS { PLUS } else { MINUS }, on);
                self.convert(on, ty);
            } else {
                let op = self.c.op(n);
                let on = operator(op, ty, self.c.ty[n - 1]).map_or(ty, |o| o.0);
                self.convert(ty, on);
                self.operate(n, op, on, n - 1);
                self.convert(on, ty);
            }
        }
        if !keep || k == PostInc {
            self.arg(set, place)
        } else if field {
            self.arg(set, place);
            self.arg(get, place);
        } else {
            self.arg(LOCAL_TEE, place)
        }
    }
    fn invoke(&mut self, n: usize) {
        let m = self.c.sym[n];
        let x = &self.c.methods[m as usize];
        let (class, params, native) = (x.class, x.params, x.body.is_none());
        let args = self.children(n - 1);
        if self.c.marks[n] & IO != 0 && args.len() == 1 {
            let println = self.c.p.names.get(x.name) == b"println";
            return self.io_print(args[0], println);
        }
        for (i, a) in args.into_iter().enumerate() {
            self.value_as(a, self.c.params[params.0 + i])
        }
        if native {
            return self.built_in(m);
        }
        self.mark = self.c.tok(n - 1);
        self.first_use(class);
        self.call_method(m);
    }
    fn io_print(&mut self, n: usize, println: bool) {
        if self.c.kind(n) == SwitchExpr {
            return self.switch(n, T_VOID, Some(println));
        }
        self.value(n);
        let ty = match self.c.ty[n] {
            T_BYTE | T_SHORT => T_INT,
            t => t,
        };
        let name: &[u8] = if println { b"println" } else { b"print" };
        let m = self.c.methods.iter().position(|m| {
            m.flags & STAT != 0
                && self.c.classes[m.class as usize].package == self.c.words.qahwa
                && self.c.p.names.get(m.name) == name
                && self.c.params[m.params.0..m.params.1] == [ty]
        });
        if let Some(m) = m { self.call_method(m as u32) } else { self.op(UNREACHABLE) }
    }
    /// The methods of `Mem`.
    fn built_in(&mut self, m: u32) {
        let x = &self.c.methods[m as usize];
        let first = self.c.params.get(x.params.0).copied();
        match self.c.p.names.get(x.name) {
            b"load8" => self.code.extend_from_slice(&[I32_LOAD8_U, 0, 0]),
            b"load32" => self.code.extend_from_slice(&[I32_LOAD, 2, 0]),
            b"store8" => self.code.extend_from_slice(&[I32_STORE8, 0, 0]),
            b"store32" => self.code.extend_from_slice(&[I32_STORE, 2, 0]),
            b"copy" => self.code.extend_from_slice(&[0xfc, 10, 0, 0]),
            b"address" => {}
            b"bits" => self.op(if first == Some(T_FLOAT) { I32_REINTERPRET } else { I64_REINTERPRET }),
            b"real" => self.op(F64_REINTERPRET),
            b"write" => self.arg(CALL, WRITE),
            b"more" => {
                // Whole pages; the old end of memory is the address.
                self.int(0xffff);
                self.op(I32_ADD);
                self.int(16);
                self.op(I32_SHR_U);
                self.code.extend_from_slice(&[MEMORY_GROW, 0]);
                self.int(16);
                self.op(I32_SHL);
            }
            b"frames" => {
                // The number of the trace lies below the other two arguments.
                let (at, room) = (self.take(I32), self.take(I32));
                self.arg(LOCAL_SET, room);
                self.arg(LOCAL_SET, at);
                let t = self.traces();
                self.open(IF, EXTERNREF);
                self.arg(GLOBAL_GET, t + 1);
                self.op(ELSE);
                self.arg(GLOBAL_GET, t);
                self.end();
                self.arg(LOCAL_GET, at);
                self.arg(LOCAL_GET, room);
                self.arg(CALL, FRAMES);
                self.give(I32, at);
                self.give(I32, room);
            }
            _ => self.op(UNREACHABLE),
        }
    }
}
