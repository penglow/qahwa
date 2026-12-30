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
/// A value that patterns look at: its local, and its type. The local can be that of a variable, `named`.
#[derive(Clone, Copy)]
struct Place {
    local: u32,
    w: W,
    ty: Ty,
    named: bool,
}

impl Checker<'_, '_> {
    /// Which one of its enum the constant `f` is.
    pub fn constant_number(&self, f: u32) -> i32 {
        let class = self.fields[f as usize].class;
        let mut count = 0;
        let mut i = f as usize;
        while i > 0 {
            i -= 1;
            let v = &self.fields[i];
            if v.class != class {
                break;
            }
            if v.flags & CONSTANT != 0 {
                count += 1
            }
        }
        count
    }
}

impl Emitter<'_, '_, '_> {
    /// The number of the constant that `n` gives, whose value is on the stack.
    pub fn ordinal(&mut self, n: usize) {
        let (class, name) = (self.c.enumeration, self.c.p.names.id(b"ordinal"));
        let mut method = None;
        for m in 0..self.c.methods.len() {
            if self.c.methods[m].class == class && self.c.methods[m].name == name {
                method = Some(m as u32);
                break;
            }
        }
        if let Some(m) = method {
            self.not_null(n, Act::Call(m, self.c.ty[n]))
        }
        let mut field = None;
        for f in 0..self.c.fields.len() {
            if self.c.fields[f].class == class && self.c.fields[f].name == name {
                field = Some(f as u32);
                break;
            }
        }
        if let Some(f) = field {
            self.get_field(f)
        }
    }
    /// A place for a component that the pattern `p` looks at. If a variable of the same type gets it in any case, it
    /// goes right there: nothing reads the variable before the whole pattern fits.
    fn new_place(&mut self, ty: Ty, p: usize, total: bool, places: &mut Vec<Place>) -> usize {
        let w = self.wasm(ty);
        let v = self.c.sym[p] as usize;
        let named = total && self.c.kind(p) == TypePat && self.c.sym[p] != NONE && self.c.locals[v].ty == ty;
        let local = if named { self.c.locals[v].slot } else { self.take(w) };
        places.push(Place { local, w, ty, named });
        places.len() - 1
    }
    /// Adds the steps for the components of the record pattern `n`, whose own test is there already. The components of
    /// those come last. `before` are the steps of the row before.
    fn components_of(&mut self, n: usize, at: usize, places: &mut Vec<Place>, before: &[Step], s: &mut Steps) {
        let class = self.c.base(self.c.ty[n]);
        let fields = self.c.components(class);
        let parts = self.c.pattern_parts(n).1;
        let count = fields.len().min(parts.len());
        let mut inner = Vec::new();
        for i in 0..count {
            let (f, p) = (fields[i], parts[i]);
            let total = self.c.marks[p] & TOTAL != 0 && self.c.kind(p) != RecPat;
            let i = s.all.len();
            // Two rows share what they read only if both test it. For `javac` a primitive value with a name or a type
            // is tested, too.
            let tests = !total || self.c.kind(p) == TypePat && self.c.fields[f as usize].ty < T_NULL;
            let tested = tests && matches!(before.get(i + 1), Some(Step::Is(..)));
            let to = match before.get(i) {
                Some(Step::Read(from, to, g, _)) if tested && (*from, *g) == (at, f) && before[..i] == s.all[..] => *to,
                _ => self.new_place(self.c.fields[f as usize].ty, p, total, places),
            };
            s.push(Step::Read(at, to, f, self.c.ty[n]), self.c.tok(n));
            if tests {
                s.push(Step::Is(to, self.c.ty[p]), self.c.tok(p))
            }
            match self.c.kind(p) {
                RecPat => inner.push((p, to)),
                TypePat if self.c.sym[p] != NONE => s.vars.push((to, self.c.sym[p] as usize)),
                _ => {}
            }
        }
        for i in 0..inner.len() {
            let (p, to) = inner[i];
            self.components_of(p, to, places, before, s)
        }
    }
    /// Looks for the first row that fits the object in `local`, a `ty`, and jumps to `other` if there is none. If the
    /// object is `known`, it is not null.
    pub fn rows(&mut self, rows: &[Row], local: u32, ty: Ty, known: bool, other: u32) {
        let w = self.wasm(ty);
        let mut places = alloc::vec![Place { local, w, ty, named: false }];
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
            let mut same = 0;
            let count = before.len().min(s.all.len());
            while same < count && before[same] == s.all[same] {
                same += 1
            }
            common.push(same);
            all.push(s)
        }
        // Of the rows that share a primitive value, the last one reads all that comes after it again.
        for i in (1..common.len()).rev() {
            for j in 0..common[i] {
                if let Step::Is(_, t) = all[i].all[j] {
                    if t < T_NULL && common.get(i + 1).is_none_or(|c| *c <= j) {
                        common[i] = j + 1;
                        break;
                    }
                }
            }
        }
        for _ in 1..rows.len() {
            self.open(BLOCK, EMPTY);
        }
        // Row i starts at the end of the block that is i - 1 levels out.
        let label = self.depth + 1;
        // The records, as what they are.
        let mut records: Vec<(Step, u32, W)> = Vec::new();
        let count = rows.len().min(all.len());
        for i in 0..count {
            let (r, s) = (&rows[i], &all[i]);
            if i > 0 {
                self.end()
            }
            for j in common[i]..s.all.len() {
                let step = &s.all[j];
                self.mark = s.marks[j];
                let mut next = other;
                for k in i + 1..rows.len() {
                    if common[k] <= j {
                        next = label - k as u32;
                        break;
                    }
                }
                match *step {
                    Step::Is(_, t) if t < T_NULL => {}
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
                            let mut at_record = records.len();
                            for k in 0..records.len() {
                                if records[k].0 == *step {
                                    at_record = k;
                                    break;
                                }
                            }
                            if at_record == records.len() {
                                let w = self.wasm(t);
                                records.push((*step, self.take(w), w))
                            }
                            self.arg(LOCAL_GET, p.local);
                            self.known_cast(p, t);
                            self.arg(LOCAL_SET, records[at_record].1)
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
                        let mut record = 0;
                        for k in 0..records.len() {
                            if records[k].0 == Step::Is(at, t) {
                                record = records[k].1;
                                break;
                            }
                        }
                        self.component(f, record, places[to].local)
                    }
                }
            }
            for i in 0..s.vars.len() {
                let (at, v) = s.vars[i];
                let (p, t) = (places[at], self.c.locals[v].ty);
                let mut found = None;
                for k in 0..records.len() {
                    if records[k].0 == Step::Is(at, t) && s.contains(records[k].0) {
                        found = Some(records[k].1);
                        break;
                    }
                }
                if p.local != self.c.locals[v].slot {
                    if let Some(local) = found {
                        self.arg(LOCAL_GET, local)
                    } else {
                        self.arg(LOCAL_GET, p.local);
                        if s.contains(Step::Is(at, t)) {
                            self.known_cast(p, t)
                        } else if !self.c.is_a(p.ty, t) {
                            self.recast(p.ty, t)
                        }
                    }
                    self.arg(LOCAL_SET, self.c.locals[v].slot)
                }
                self.set_raw(v);
            }
            if let Some(g) = r.guard {
                self.branch(g - 1, false, if i + 1 < rows.len() { label - i as u32 - 1 } else { other })
            }
            if r.to != NONE {
                self.br(BR, r.to)
            }
        }
        for i in 1..places.len() {
            let p = places[i];
            if !p.named {
                self.give(p.w, p.local)
            }
        }
        for i in 0..records.len() {
            self.give(records[i].2, records[i].1)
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
        let mut n = self.root;
        for i in 0..nodes.len() {
            let x = nodes[i];
            if self.c.kind(x) == RecPat && self.c.tok(x) == tok {
                n = x;
                break;
            }
        }
        let around = |b: usize| self.c.kind(b) == Block && from(b) <= n && n < b;
        let mut body = None;
        for i in 0..nodes.len() {
            let t = nodes[i];
            if self.c.kind(t) != Try {
                continue;
            }
            let kids = self.c.children(t);
            for j in 0..kids.len() {
                if around(kids[j]) {
                    body = Some(t);
                    break;
                }
            }
            if body.is_some() {
                break;
            }
        }
        let body = if let Some(t) = body {
            let kids = self.c.children(t);
            let mut found = None;
            for j in 0..kids.len() {
                if around(kids[j]) {
                    found = Some(kids[j]);
                    break;
                }
            }
            found.unwrap_or(self.root)
        } else {
            self.root
        };
        let (mut at, mut last) = (tok, NOWHERE);
        let low = from(body);
        for i in 0..nodes.len() {
            let n = nodes[i];
            if n > body || n < low {
                continue;
            }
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
        if rows.is_empty() {
            self.br(BR, none)
        }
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
    fn contains(&self, step: Step) -> bool {
        for i in 0..self.all.len() {
            if self.all[i] == step {
                return true;
            }
        }
        false
    }
}
