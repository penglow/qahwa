//! From types with arguments to those that are left at run time. The code after this only knows erased types,
//! and where a value is kept as a more general type than its use needs, it has a cast.
//!
//! Where these casts are is decided by erased types alone, never by what the checker has proved, because
//! programs with unchecked casts can break that. The places are those of `javac`.
use crate::check::*;
use crate::fold::*;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// In `need`: nothing is done with the value that needs a type.
const ANY_TYPE: Ty = T_VOID;

impl Checker<'_, '_> {
    /// Erases the types of the fields and methods of a class.
    pub fn erase_members(&mut self, class: u32) {
        for i in 0..self.classes[class as usize].hidden.len() {
            let f = self.classes[class as usize].hidden[i].1;
            self.fields[f as usize].ty = self.erased(self.fields[f as usize].ty)
        }
        let (from, to) = self.range(class);
        for i in from..to {
            let m = match self.members[i] {
                Member::Field(f) => {
                    self.fields[f as usize].ty = self.erased(self.fields[f as usize].ty);
                    continue;
                }
                Member::Method(m) => m as usize,
                _ => continue,
            };
            let (params, ret) = (self.methods[m].params, self.methods[m].ret);
            let own = &self.params[params.0..params.1];
            let mut generic = false;
            for j in 0..own.len() {
                if self.is_generic(own[j]) {
                    generic = true;
                    break;
                }
            }
            if !self.is_generic(ret) && !generic {
                continue;
            }
            let first = self.params.len();
            for i in params.0..params.1 {
                let t = self.erased(self.params[i]);
                self.params.push(t)
            }
            let ret = self.erased(ret);
            let x = &mut self.methods[m];
            x.full = Some((x.params, x.ret));
            (x.params, x.ret) = ((first, first + params.1 - params.0), ret)
        }
    }
    /// Erases every type that the program's code uses, before it is written out.
    pub fn erase(&mut self) {
        self.unbox_streams();
        for i in 0..self.locals.len() {
            self.locals[i].ty = self.erased(self.locals[i].ty)
        }
        self.erasing = true;
        for class in 0..self.classes.len() as u32 {
            if self.classes[class as usize].unread.is_none() {
                self.erase_members(class)
            }
        }
        self.need.resize(self.ty.len(), ERR);
        for i in 0..self.lambdas.len() {
            let n = self.lambdas[i].node;
            self.lambdas[i].made.to = self.ty[n];
            // The value of a body that is an expression may have no use.
            if self.kind(n - 1) != Block && self.stands_for(n).is_some_and(|f| f.ret == T_VOID) {
                self.need[n - 1] = ANY_TYPE
            }
        }
        for r in &mut self.refs {
            r.made.to = self.ty[r.node]
        }
        // Each expression tells its parts what it needs them as.
        let mut n = self.ty.len();
        while n > 0 {
            n -= 1;
            self.lower(n)
        }
    }
    /// The type that the value of `n` is kept as, or comes back as.
    pub fn kept(&self, n: usize) -> Ty {
        let (s, t) = (self.sym[n], self.ty[n]);
        if t <= T_NULL {
            return t;
        }
        match self.kind(n) {
            Call if s != NONE => {
                let method = &self.methods[s as usize];
                // The copy of an array.
                if let Some(q) = self.qualifier_of(n)
                    && method.class == OBJECT
                    && method.name == self.words.clone
                {
                    let ty = self.ty[q];
                    if self.element(ty) != ERR {
                        return ty;
                    }
                }
                method.ret
            }
            Name | NameLv | FieldGet if s != NONE && s != LENGTH => {
                if s & FIELD != 0 {
                    self.fields[(s & !FIELD) as usize].ty
                } else {
                    self.locals[s as usize].ty
                }
            }
            Index => self.element(self.ty[self.p.tree.before(n - 1)]),
            Assign | AssignOp => self.ty[self.p.tree.before(n - 1)],
            Cast if self.p.tree.size(n) > self.p.tree.size(n - 1) + 1 => self.ty[self.p.tree.before(n - 1)],
            _ => t,
        }
    }
    /// Is there a cast between the value of `n` and its use?
    pub fn casts(&self, n: usize) -> bool {
        self.ty[n] > T_NULL && self.cst[n] == 0 && !self.is_a(self.kept(n), self.ty[n])
    }
    /// Of a cast to several types at once, all but the first.
    pub fn cast_types(&self, n: usize) -> Vec<Ty> {
        let mut all = Vec::new();
        if self.p.tree.size(n) > self.p.tree.size(n - 1) + 1 && self.kind(self.p.tree.before(n - 1)) == TyInter {
            let kids = self.children(self.p.tree.before(n - 1));
            for i in 1..kids.len() {
                all.push(self.ty[kids[i]])
            }
        }
        all
    }
    fn lower(&mut self, n: usize) {
        let k = self.kind(n);
        let own = self.erased(self.ty[n]);
        let mut t = own;
        self.ty[n] = own;
        if own > T_NULL {
            let need = match self.need[n] {
                t if t <= T_NULL => t,
                t => self.erased(t),
            };
            // The parts come later, but what they are kept as depends on them.
            match k {
                Call => {
                    if let Some(q) = self.qualifier_of(n) {
                        self.ty[q] = self.erased(self.ty[q])
                    }
                }
                Index | Assign | AssignOp | Cast => {
                    let l = self.p.tree.before(n - 1);
                    self.ty[l] = self.erased(self.ty[l]);
                    if k != Index && k != Cast && !(k == AssignOp && is_box(own)) {
                        self.need[l] = ANY_TYPE;
                        self.lower(l)
                    }
                }
                _ => {}
            }
            let kept = match k {
                Call | Name | NameLv | FieldGet | Index | Assign | AssignOp | Cast => self.kept(n),
                _ => own,
            };
            t = match need {
                ANY_TYPE => kept,
                t if t <= T_NULL => own,
                t => t,
            };
            if self.is_a(kept, t) {
                t = kept
            }
            self.ty[n] = t
        }
        self.needs(n, k, t)
    }
    /// Notes what the expression `n` of type `t` needs its parts as.
    fn needs(&mut self, n: usize, k: u8, t: Ty) {
        let text = |c: &mut Self, x: usize| {
            if c.erased(c.ty[x]) != T_STRING {
                c.need[x] = ANY_TYPE
            }
        };
        match k {
            // The value of a branch of a switch is also in one.
            ExprStmt if self.need[n - 1] == ERR => self.need[n - 1] = ANY_TYPE,
            InstanceOf => {
                let q = self.p.tree.before(n - 1);
                self.need[q] = ANY_TYPE
            }
            Cast if t > T_NULL || !is_box(self.erased(self.ty[n - 1])) => self.need[n - 1] = ANY_TYPE,
            Binary if t == T_STRING => {
                let l = self.left(n);
                text(self, l);
                text(self, n - 1)
            }
            AssignOp if t > T_NULL && !is_box(t) => text(self, n - 1),
            Binary if matches!(self.op(n), EQ | NE) => {
                let l = self.left(n);
                if self.ty[l] >= T_NULL && self.ty[n - 1] >= T_NULL {
                    self.need[l] = ANY_TYPE;
                    self.need[n - 1] = ANY_TYPE
                }
            }
            Assign if t > T_NULL => {
                // What the variable or field is kept as, not what the checker knows about it.
                self.need[n - 1] = self.ty[self.p.tree.before(n - 1)]
            }
            Cond if t > T_NULL => {
                let (_, a, b) = self.arms(n);
                self.at_least(a, t);
                self.at_least(b, t)
            }
            SwitchExpr => {
                for v in self.results(n) {
                    let own = self.erased(self.ty[v]);
                    self.need[v] = if own <= T_NULL || t <= T_NULL || self.is_a(own, t) { own } else { t }
                }
            }
            Call | New if self.sym[n] != NONE => {
                let m = self.sym[n];
                let args = self.children(self.args_of(n));
                let types = self.types_of(m).to_vec();
                let spread = self.spread(n);
                for i in 0..args.len() {
                    let a = args[i];
                    let to = match spread {
                        Some((first, t)) if i >= first => self.element(t),
                        _ => types[i],
                    };
                    self.at_least(a, to)
                }
                let x = &self.methods[m as usize];
                let (mut class, stat) = (x.class, x.flags & STAT != 0);
                let q = if k == Call { self.qualifier_of(n) } else { self.outer_object(n) };
                if let Some(q) = q {
                    if self.kind(n - 1) == Body {
                        class = self.classes[class as usize].sup
                    }
                    if k == New || self.is_constructor_call(n) {
                        class = self.classes[class as usize].outer
                    }
                    self.object(q, class, stat)
                }
            }
            MethodRef if self.sym[n] != NONE => {
                let r = &self.refs[self.sym[n] as usize];
                if let (false, Some((s, ..))) = (r.stat, r.found) {
                    self.object(self.p.tree.before_all(n), self.methods[s.m as usize].class, false)
                }
            }
            ForEach => {
                let v = self.each_values(n);
                if self.element(self.ty[v]) == ERR {
                    self.object(v, ITERABLE, false)
                }
            }
            FieldGet if self.sym[n] != NONE && self.sym[n] != LENGTH && self.sym[n] & FIELD != 0 => {
                let x = &self.fields[(self.sym[n] & !FIELD) as usize];
                self.object(n - 1, x.class, x.flags & STAT != 0)
            }
            _ => {}
        }
    }
    /// The value `n` is used as an object of `class`, or only worked out in front of something static.
    fn object(&mut self, n: usize, class: u32, stat: bool) {
        if self.ty[n] <= T_NULL || self.kind(n) == Super {
            return;
        }
        let (own, t) = (self.erased(self.ty[n]), self.classes[class as usize].ty);
        if stat {
            self.need[n] = ANY_TYPE
        } else if !self.is_a(own, t) {
            self.need[n] = t
        }
    }
    /// The value `n` goes to something of the erased type `to`, even if the checker needs less.
    fn at_least(&mut self, n: usize, to: Ty) {
        if to > T_NULL && self.ty[n] > T_NULL {
            let need = match self.need[n] {
                t if t <= T_NULL => self.erased(self.ty[n]),
                t => self.erased(t),
            };
            if !self.is_a(need, to) || self.need[n] == ERR && matches!(self.kind(n), Cond | SwitchExpr) {
                self.need[n] = to
            }
        }
    }
    /// The children of a node.
    pub fn children(&self, n: usize) -> Vec<usize> {
        let mut all = Vec::new();
        self.p.tree.children(n, &mut all);
        all
    }
}

impl Checker<'_, '_> {
    /// The types that the variable `p` of a `catch` is declared with.
    pub fn caught_types(&self, p: usize) -> Vec<Ty> {
        let mut nodes = alloc::vec![p - 1];
        if self.kind(p - 1) == TyUnion {
            nodes.clear();
            self.p.tree.children(p - 1, &mut nodes)
        }
        let mut all = Vec::with_capacity(nodes.len());
        for i in 0..nodes.len() {
            all.push(self.ty[nodes[i]])
        }
        all
    }
}
