//! What the program needs, starting from `main`: which methods and class initializers, in which order.
use crate::check::*;
use crate::fold::*;
use crate::literal::Value;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Func {
    Method(u32),
    /// The static initializers of a class.
    Static(u32),
    /// Runs them the first time the class is used.
    First(u32),
    /// The other initializers of the class that `java` starts.
    Instance(u32),
    /// Throws `ArithmeticException`.
    Divide,
    /// The export that starts everything.
    Run,
}
pub struct Links {
    pub funcs: Vec<Func>,
    /// The place in `funcs` of every method, of `First` of every class, or `NONE`.
    pub method: Vec<u32>,
    pub first: Vec<u32>,
    /// Fields that get their value from code, not from their global's first value.
    pub late: Vec<bool>,
    seen: Vec<bool>,
    pub entry: u32,
    pub throws: bool,
    pub divide: u32,
    pub arithmetic: u32,
    pub initializer: u32,
    pub remainder: u32,
    pub flush: u32,
    pub instance_error: u32,
}

/// Does this initializer need code? Constants are the first value of their global.
fn needs_code(c: &Checker, m: Member) -> bool {
    match m {
        Member::Init(..) => true,
        Member::Field(f) => {
            let v = &c.fields[f as usize];
            v.flags & HAS_INIT != 0 && c.value(v.node - 1).is_none()
        }
        _ => false,
    }
}
/// The initializers, static or not, that run as code: everything from the first one that needs it.
pub fn initializers(c: &Checker, class: u32, stat: bool) -> Vec<Member> {
    let (from, to) = c.classes[class as usize].members;
    c.members[from..to]
        .iter()
        .copied()
        .filter(|m| match m {
            Member::Init(_, s) => *s == stat,
            Member::Field(f) => (c.fields[*f as usize].flags & STAT != 0) == stat,
            _ => false,
        })
        .skip_while(|m| !needs_code(c, *m))
        .collect()
}
/// Can this division fail? Only if the divisor is not a constant other than 0.
pub fn may_throw(c: &Checker, n: usize) -> bool {
    !matches!(c.value(n - 1), Some(Value::Int(1..) | Value::Int(..=-1) | Value::Long(1..) | Value::Long(..=-1)))
}

struct Linker<'c, 'p, 'a> {
    c: &'c mut Checker<'p, 'a>,
    l: Links,
}
pub fn link(c: &mut Checker, entry: u32) -> Links {
    let l = Links {
        funcs: Vec::new(),
        method: alloc::vec![NONE; c.methods.len()],
        first: alloc::vec![NONE; c.classes.len()],
        late: alloc::vec![false; c.fields.len()],
        seen: alloc::vec![false; c.classes.len()],
        entry,
        throws: false,
        divide: NONE,
        arithmetic: NONE,
        initializer: NONE,
        remainder: NONE,
        flush: NONE,
        instance_error: NONE,
    };
    let mut k = Linker { c, l };
    let class = k.c.methods[entry as usize].class;
    k.class(class);
    if k.c.methods[entry as usize].flags & STAT == 0 {
        if k.c.has(class, ABS) {
            k.l.instance_error = k.library("Uncaught", "instantiation");
        } else if k.runs(class, false) {
            k.l.funcs.push(Func::Instance(class));
        }
    }
    k.method(entry);
    k.l.flush = k.library("Out", "flush");
    let mut next = 0;
    while let Some(f) = k.l.funcs.get(next).copied() {
        next += 1;
        match f {
            Func::Method(m) => {
                k.c.method(m);
                if let Some(b) = k.c.methods[m as usize].body {
                    k.scan(b)
                }
            }
            Func::Static(class) => k.members(class, true),
            Func::Instance(class) => k.members(class, false),
            _ => {}
        }
    }
    k.l.funcs.push(Func::Run);
    k.l
}
impl Linker<'_, '_, '_> {
    fn members(&mut self, class: u32, stat: bool) {
        for m in initializers(self.c, class, stat) {
            match m {
                Member::Field(f) => {
                    let v = &self.c.fields[f as usize];
                    if v.flags & HAS_INIT != 0 {
                        self.scan(v.node - 1)
                    }
                }
                Member::Init(n, _) => self.scan(n - 1),
                _ => {}
            }
        }
    }
    fn method(&mut self, m: u32) {
        if self.l.method[m as usize] == NONE && self.c.methods[m as usize].body.is_some() {
            self.l.method[m as usize] = self.l.funcs.len() as u32;
            self.l.funcs.push(Func::Method(m));
        }
    }
    fn io_printing(&mut self) {
        let class = self.c.library("Out");
        let ids: Vec<u32> = self
            .c
            .methods
            .iter()
            .enumerate()
            .filter(|(_, m)| m.class == class && m.params.1 - m.params.0 == 1 && matches!(self.c.p.names.get(m.name), b"print" | b"println"))
            .map(|(i, _)| i as u32)
            .collect();
        for m in ids {
            self.method(m)
        }
    }
    fn library(&mut self, class: &str, name: &str) -> u32 {
        let (class, name) = (self.c.library(class), self.c.p.names.id(name));
        let m = self.c.methods.iter().position(|m| m.class == class && m.name == name).map_or(NONE, |m| m as u32);
        if m != NONE {
            self.method(m)
        }
        m
    }
    fn throws(&mut self) {
        if !self.l.throws {
            self.l.throws = true;
            self.l.divide = self.l.funcs.len() as u32;
            self.l.funcs.push(Func::Divide);
            self.l.arithmetic = self.library("Uncaught", "arithmetic");
            self.l.initializer = self.library("Uncaught", "initializer");
        }
    }
    /// Notes the fields that code sets, and returns whether there is any code.
    fn runs(&mut self, class: u32, stat: bool) -> bool {
        let (from, to) = self.c.classes[class as usize].members;
        for i in from..to {
            if let Member::Field(f) = self.c.members[i] {
                self.c.initializer(f)
            }
        }
        let code = initializers(self.c, class, stat);
        for m in &code {
            if let Member::Field(f) = m {
                self.l.late[*f as usize] = true
            }
        }
        !code.is_empty()
    }
    /// A class whose initializers run when it is first used.
    fn class(&mut self, class: u32) {
        if self.c.classes[class as usize].sup != OBJECT || self.c.methods.iter().any(|m| m.class == class && m.body.is_some() && m.name == self.c.words.init) {
            self.c.todo("objects", self.c.classes[class as usize].node.min(self.c.p.tree.len() - 1));
        }
        if !core::mem::replace(&mut self.l.seen[class as usize], true) && self.runs(class, true) {
            self.l.first[class as usize] = self.l.funcs.len() as u32;
            self.l.funcs.push(Func::First(class));
            self.l.funcs.push(Func::Static(class));
        }
    }
    /// Until there are objects, the methods of `System.out` and `IO` are static ones of our own.
    fn stand_in(&mut self, n: usize) {
        let m = self.c.sym[n] as usize;
        let class = &self.c.classes[self.c.methods[m].class as usize];
        if !class.library || class.package == self.c.words.qahwa {
            return;
        }
        let mut types = self.c.types_of(m as u32).to_vec();
        let q = self.c.p.tree.before(n - 1);
        if types == [T_OBJECT] && matches!(self.c.ty[n - 2], T_STRING | T_NULL) {
            types[0] = T_STRING
        }
        let ours = self.c.library("Out");
        let name = self.c.methods[m].name;
        let printing = matches!(self.c.p.names.get(name), b"print" | b"println");
        match self.c.methods.iter().position(|x| x.class == ours && x.name == name && x.flags & STAT != 0) {
            Some(_) if printing => {}
            _ => {
                self.c.todo("this method", n);
                return;
            }
        }
        let found = (0..self.c.methods.len()).find(|i| self.c.methods[*i].class == ours && self.c.methods[*i].name == name && self.c.types_of(*i as u32) == types);
        match found {
            Some(i) => {
                self.c.sym[n] = i as u32;
                self.c.ty[q] = ERR;
                self.c.sym[q] = NONE;
            }
            None => _ = self.c.todo("printing objects", n),
        }
    }
    fn scan(&mut self, root: usize) {
        for n in root + 1 - self.c.p.tree.size(root)..=root {
            if self.c.kind(n) == Call && self.c.sym[n] != NONE {
                self.stand_in(n)
            }
        }
        for n in root + 1 - self.c.p.tree.size(root)..=root {
            let (k, t) = (self.c.kind(n), self.c.ty[n]);
            if matches!(k, This | Super | New | NewArray | Index | ArrayInit | InstanceOf | ForEach) || k >= Name && t > T_STRING && t != T_MIXED && t != self.c.strings {
                self.c.todo("objects", n);
            }
            if matches!(k, Binary | AssignOp) && t == T_STRING && self.c.cst[n] == 0 {
                self.c.todo("joining strings", n);
            }
            if matches!(k, Switch | SwitchExpr) && self.c.ty[self.c.p.tree.before_all(n)] == T_STRING {
                self.c.todo("switch on strings", n);
            }
        }
        for n in root + 1 - self.c.p.tree.size(root)..=root {
            let s = self.c.sym[n];
            match self.c.kind(n) {
                Call if s != NONE => {
                    self.class(self.c.methods[s as usize].class);
                    self.method(s);
                    if self.c.marks[n] & IO != 0 {
                        self.io_printing()
                    }
                }
                Name | NameLv | FieldGet if s != NONE && s != LENGTH && s & FIELD != 0 && self.c.cst[n] == 0 => {
                    let f = s & !FIELD;
                    self.class(self.c.fields[f as usize].class);
                }
                Binary | AssignOp if matches!(self.c.op(n), SLASH | PERCENT) && self.c.cst[n] == 0 => {
                    let l = self.c.p.tree.before(n - 1);
                    let t = promote(self.c.ty[l]).max(promote(self.c.ty[n - 1]));
                    if matches!(t, T_INT | T_LONG) {
                        if may_throw(self.c, n) {
                            self.throws()
                        }
                    } else if self.c.op(n) == PERCENT {
                        self.l.remainder = self.library("Numbers", "remainder");
                    }
                }
                _ => {}
            }
        }
    }
}
