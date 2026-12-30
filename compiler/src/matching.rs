//! The code of patterns, in `switch` and `instanceof`.
//!
//! Each case is a row of steps: test a type, read a component. A row begins with the steps that it has in common with
//! the row before it, whose results still hold: programs can count how often an accessor runs, and `javac` does the
//! same. When a step fails, the code goes on at the next row that does not have this step in common.
use crate::check::*;
use crate::emit::*;
use crate::fold::*;
use crate::link::Need;
use crate::objects::Act;
use crate::patterns::TOTAL;
use crate::tree::*;
use crate::wasm::*;
use alloc::vec::Vec;

#[derive(Clone, Copy, PartialEq)]
enum Step {
    /// The value at this place has to be of this type, and not null.
    Is(usize, Ty),
    /// It has to be equal to this constant.
    Equal(usize, usize),
    /// Reads this component of the record at the first place to the second one. The node is its pattern.
    Read(usize, usize, u32, Ty),
}
/// One case: its pattern or constant, its guard, and where the code goes on if both fit, or `NONE` for right here.
pub struct Row {
    pub label: usize,
    pub guard: Option<usize>,
    pub to: u32,
}
struct Steps {
    all: Vec<Step>,
    /// The line of each.
    marks: Vec<usize>,
    /// The variables, with the places of their values. They get these at the end; nothing can notice that.
    vars: Vec<(usize, usize)>,
}
/// A value that patterns look at: its local, and its type.
#[derive(Clone, Copy)]
struct Place {
    local: u32,
    w: W,
    ty: Ty,
}

impl Checker<'_, '_> {
    /// Which one of its enum the constant `f` is.
    pub fn constant_number(&self, f: u32) -> i32 {
        let class = self.fields[f as usize].class;
        let before = self.fields[..f as usize].iter().rev().take_while(|v| v.class == class);
        before.filter(|v| v.flags & CONSTANT != 0).count() as i32
    }
}

impl Emitter<'_, '_, '_> {
    /// The number of the constant that `n` gives, whose value is on the stack.
    pub fn ordinal(&mut self, n: usize) {
        let (class, name) = (self.c.enumeration, self.c.p.names.id(b"ordinal"));
        if let Some(m) = self.c.methods.iter().position(|m| m.class == class && m.name == name) {
            self.not_null(n, Act::Call(m as u32, self.c.ty[n]))
        }
        if let Some(f) = self.c.fields.iter().position(|f| f.class == class && f.name == name) {
            self.get_field(f as u32)
        }
    }
    fn new_place(&mut self, ty: Ty, places: &mut Vec<Place>) -> usize {
        let w = self.wasm(ty);
        places.push(Place { local: self.take(w), w, ty });
        places.len() - 1
    }
    /// Adds the steps for the components of the record pattern `n`, whose own test is there already. The components of
    /// those come last. `before` are the steps of the row before.
    fn components_of(&mut self, n: usize, at: usize, places: &mut Vec<Place>, before: &[Step], s: &mut Steps) {
        let class = self.c.base(self.c.ty[n]);
        let fields = self.c.components(class);
        let mut inner = Vec::new();
        for (f, p) in fields.into_iter().zip(self.c.pattern_parts(n).1) {
            let total = self.c.marks[p] & TOTAL != 0 && self.c.kind(p) != RecPat;
            let i = s.all.len();
            // Two rows share what they read only if both look at it.
            let to = match before.get(i) {
                Some(Step::Read(from, to, g, _)) if !total && (*from, *g) == (at, f) && before[..i] == s.all[..] => *to,
                _ => self.new_place(self.c.fields[f as usize].ty, places),
            };
            s.push(Step::Read(at, to, f, self.c.ty[n]), self.c.tok(n));
            if !total {
                s.push(Step::Is(to, self.c.ty[p]), self.c.tok(p))
            }
            match self.c.kind(p) {
                RecPat => inner.push((p, to)),
                TypePat if self.c.sym[p] != NONE => s.vars.push((to, self.c.sym[p] as usize)),
                _ => {}
            }
        }
        for (p, to) in inner {
            self.components_of(p, to, places, before, s)
        }
    }
    /// Looks for the first row that fits the object in `local`, a `ty`, and jumps to `other` if there is none. If the
    /// object is `known`, it is not null.
    pub fn rows(&mut self, rows: &[Row], local: u32, ty: Ty, known: bool, other: u32) {
        let w = self.wasm(ty);
        let mut places = alloc::vec![Place { local, w, ty }];
        let mut all: Vec<Steps> = Vec::new();
        // How many steps each row has in common with the one before.
        let mut common = Vec::new();
        for r in rows {
            let mut s = Steps {
                all: Vec::new(),
                marks: Vec::new(),
                vars: Vec::new(),
            };
            let before = all.last().map_or(&[][..], |b| &b.all);
            let (l, mark) = (r.label, self.c.tok(r.label));
            match self.c.kind(l) {
                RecPat => {
                    s.push(Step::Is(0, self.c.ty[l]), mark);
                    self.components_of(l, 0, &mut places, before, &mut s)
                }
                TypePat => {
                    s.push(Step::Is(0, self.c.ty[l]), mark);
                    if self.c.sym[l] != NONE {
                        s.vars.push((0, self.c.sym[l] as usize))
                    }
                }
                _ => s.push(Step::Equal(0, l), mark),
            }
            common.push(before.iter().zip(&s.all).take_while(|(a, b)| a == b).count());
            all.push(s)
        }
        for _ in 1..rows.len() {
            self.open(BLOCK, EMPTY);
        }
        // Row i starts at the end of the block that is i - 1 levels out.
        let label = self.depth + 1;
        // The records, as what they are.
        let mut records: Vec<(Step, u32, W)> = Vec::new();
        for (i, (r, s)) in rows.iter().zip(&all).enumerate() {
            if i > 0 {
                self.end()
            }
            for (j, step) in s.all.iter().enumerate().skip(common[i]) {
                self.mark = s.marks[j];
                let next = (i + 1..rows.len()).find(|r| common[*r] <= j).map_or(other, |r| label - r as u32);
                match *step {
                    Step::Is(at, t) => {
                        let p = places[at];
                        let sure = self.c.is_a(p.ty, t);
                        if !sure || at > 0 || !known {
                            self.arg(LOCAL_GET, p.local);
                            if sure {
                                self.op(REF_IS_NULL)
                            } else {
                                self.is_of(t);
                                self.op(I32_EQZ)
                            }
                            self.br(BR_IF, next)
                        }
                        if self.c.is_record(self.c.base(t)) {
                            let i = records.iter().position(|r| r.0 == *step).unwrap_or(records.len());
                            if i == records.len() {
                                let w = self.wasm(t);
                                records.push((*step, self.take(w), w))
                            }
                            self.arg(LOCAL_GET, p.local);
                            self.known_cast(p, t);
                            self.arg(LOCAL_SET, records[i].1)
                        }
                    }
                    Step::Equal(at, l) => {
                        let p = places[at];
                        self.arg(LOCAL_GET, p.local);
                        if !self.c.is_a(p.ty, self.c.ty[l]) && p.ty > T_NULL && !is_box(p.ty) {
                            // Another object does not start the class of the constant.
                            self.is_of(self.c.ty[l]);
                            self.op(I32_EQZ);
                            self.br(BR_IF, next);
                            self.arg(LOCAL_GET, p.local)
                        }
                        if p.ty == T_STRING {
                            self.value(l);
                            self.needed(Need::Same)
                        } else if is_box(p.ty) {
                            self.contents(p.ty);
                            self.value(l);
                            self.op(I32_EQ)
                        } else {
                            self.value(l);
                            self.op(REF_EQ)
                        }
                        self.op(I32_EQZ);
                        self.br(BR_IF, next)
                    }
                    Step::Read(at, to, f, t) => {
                        let record = records.iter().find(|r| r.0 == Step::Is(at, t)).map_or(0, |r| r.1);
                        self.component(f, record, places[to].local)
                    }
                }
            }
            for &(at, v) in &s.vars {
                let (p, t) = (places[at], self.c.locals[v].ty);
                if let Some(r) = records.iter().find(|r| r.0 == Step::Is(at, t) && s.all.contains(&r.0)) {
                    self.arg(LOCAL_GET, r.1)
                } else {
                    self.arg(LOCAL_GET, p.local);
                    if s.all.contains(&Step::Is(at, t)) {
                        self.known_cast(p, t)
                    } else if !self.c.is_a(p.ty, t) {
                        self.recast(p.ty, t)
                    }
                }
                self.arg(LOCAL_SET, self.c.locals[v].slot);
                self.set_raw(v);
            }
            if let Some(g) = r.guard {
                self.branch(g - 1, false, if i + 1 < rows.len() { label - i as u32 - 1 } else { other })
            }
            if r.to != NONE {
                self.br(BR, r.to)
            }
        }
        for p in places.drain(1..) {
            self.give(p.w, p.local)
        }
        for (_, local, w) in records {
            self.give(w, local)
        }
    }
    /// The object on the stack, that of `p`, is a `t`: tells the engine.
    fn known_cast(&mut self, p: Place, t: Ty) {
        let w = self.wasm(t);
        if w != p.w && !self.c.is_a(p.ty, t) {
            self.gc(REF_CAST_NULL, &[w & !REF])
        }
    }
    /// The token whose line `javac` gives to the code for an accessor that throws while the pattern at `tok` looks at a
    /// record: the last one that has to do with patterns, in the function or the body of the `try` around it.
    fn after_patterns(&self, tok: usize) -> usize {
        let nodes = self.c.code_of(self.root);
        let from = |n: usize| n + 1 - self.c.p.tree.size(n);
        let n = nodes
            .iter()
            .copied()
            .find(|n| self.c.kind(*n) == RecPat && self.c.tok(*n) == tok)
            .unwrap_or(self.root);
        let around = |b: &usize| self.c.kind(*b) == Block && from(*b) <= n && n < *b;
        let body = nodes.iter().copied().find(|t| self.c.kind(*t) == Try && self.c.children(*t).iter().any(around));
        let body = body.and_then(|t| self.c.children(t).into_iter().find(around)).unwrap_or(self.root);
        let (mut at, mut last) = (tok, NOWHERE);
        for n in nodes.into_iter().filter(|n| *n <= body && *n >= from(body)) {
            let k = self.c.kind(n);
            if matches!(k, TypePat | RecPat) {
                (at, last) = (self.c.tok(from(n)), n)
            } else if last != NOWHERE && from(n) <= last && matches!(k, And | Or | If | While | For) {
                at = self.c.tok(n)
            }
        }
        at
    }
    /// Reads the component `f` of the object in the local `record` to the local `to`.
    fn component(&mut self, f: u32, record: u32, to: u32) {
        let Some(m) = self.c.accessor(f) else {
            self.arg(LOCAL_GET, record);
            self.get_field(f);
            return self.arg(LOCAL_SET, to);
        };
        let end = self.open(BLOCK, EMPTY);
        let error = self.protect(|e| {
            e.arg(LOCAL_GET, record);
            e.op(REF_AS_NON_NULL);
            e.exact(m, m, e.c.methods[m as usize].class);
            e.arg(LOCAL_SET, to);
            e.br(BR, end)
        });
        if let Some(error) = error {
            self.mark = self.after_patterns(self.mark);
            self.arg(LOCAL_GET, error);
            self.needed(Need::Wrapped);
            self.op(UNREACHABLE);
            let w = self.thrown();
            self.give(w, error)
        }
        self.end()
    }
    /// Jumps to the group of the first case of the `switch` over `q` that fits. The value is on the stack.
    pub fn choose_row(&mut self, q: usize, rows: &[Row], null: bool, other: Option<u32>) {
        let ty = self.c.ty[q];
        let w = self.wasm(ty);
        if !null {
            self.not_null(q, Act::Known)
        }
        let (object, mark) = (self.take(w), self.mark);
        self.arg(LOCAL_SET, object);
        let none = other.unwrap_or_else(|| self.open(BLOCK, EMPTY));
        self.rows(rows, object, ty, true, none);
        if other.is_none() {
            self.end();
            self.mark = mark;
            self.needed(Need::Match);
            self.op(UNREACHABLE)
        }
        self.give(w, object)
    }
    /// `q instanceof` the record pattern `p`.
    pub fn is_record_like(&mut self, q: usize, p: usize) {
        let ty = self.c.ty[q];
        let w = self.wasm(ty);
        self.value(q);
        let object = self.take(w);
        self.arg(LOCAL_SET, object);
        let end = self.open(BLOCK, I32);
        let other = self.open(BLOCK, EMPTY);
        self.rows(&[Row { label: p, guard: None, to: NONE }], object, ty, false, other);
        self.int(1);
        self.br(BR, end);
        self.end();
        self.int(0);
        self.end();
        self.give(w, object)
    }
}
impl Steps {
    fn push(&mut self, s: Step, mark: usize) {
        self.all.push(s);
        self.marks.push(mark)
    }
}
