//! Checked exceptions: each must be caught, or declared by the method. The third walk over every body of a class,
//! after those in `flow.rs`.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::parse::place;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// Lists of types of which none is below another.
impl Checker<'_, '_> {
    fn covered(&mut self, t: Ty, all: &[Ty]) -> bool {
        for i in 0..all.len() {
            if self.is_below(t, all[i]) {
                return true;
            }
        }
        false
    }
    /// To compare an open type would say something about it, so its bound stands for it.
    fn is_below(&mut self, t: Ty, u: Ty) -> bool {
        let own = match self.open_var(t) {
            Some(v) => self.upper_of(v),
            None => t,
        };
        t == u || !self.is_open(own) && !self.is_open(u) && self.assignable(own, u)
    }
    fn include(&mut self, t: Ty, all: &mut Vec<Ty>) {
        if !self.covered(t, all) {
            self.exclude(t, all);
            all.push(t)
        }
    }
    fn exclude(&mut self, t: Ty, all: &mut Vec<Ty>) {
        let mut kept = 0;
        for i in 0..all.len() {
            let u = all[i];
            if !self.is_below(u, t) {
                all[kept] = u;
                kept += 1
            }
        }
        all.truncate(kept);
    }
    /// What is in both lists.
    pub fn both_thrown(&mut self, a: &[Ty], b: &[Ty]) -> Vec<Ty> {
        let mut all = Vec::new();
        for (x, y) in [(a, b), (b, a)] {
            for i in 0..x.len() {
                let t = x[i];
                if self.covered(t, y) {
                    self.include(t, &mut all)
                }
            }
        }
        all
    }
}

pub struct Thrown<'c, 'p, 'a> {
    c: &'c mut Checker<'p, 'a>,
    /// What the code since the innermost `try` throws.
    thrown: Vec<Ty>,
    /// What can be thrown here because something around the code takes it.
    caught: Vec<Ty>,
    /// The other places where something is thrown.
    pending: Vec<(E, u32)>,
    /// The variables of the `catch` clauses around the code, and what these can really get.
    again: Vec<(u32, Vec<Ty>)>,
    class: u32,
}
/// What the body of the lambda `n` throws.
pub fn body(c: &mut Checker, n: usize) -> Vec<Ty> {
    let class = c.env.class;
    let mut t = Thrown {
        c,
        thrown: Vec::new(),
        caught: Vec::new(),
        pending: Vec::new(),
        again: Vec::new(),
        class,
    };
    let errors = t.c.p.errors.len();
    t.walk(n - 1);
    let all = t.thrown;
    c.p.errors.truncate(errors);
    all
}
/// Checks a class and those inside.
pub fn class(c: &mut Checker, class: u32) {
    let mut t = Thrown {
        c,
        thrown: Vec::new(),
        caught: Vec::new(),
        pending: Vec::new(),
        again: Vec::new(),
        class,
    };
    t.class(class, false);
}
impl Thrown<'_, '_, '_> {
    fn class(&mut self, class: u32, anonymous: bool) {
        let around = core::mem::replace(&mut self.class, class);
        let pending = core::mem::take(&mut self.pending);
        let caught = if anonymous { self.caught.clone() } else { core::mem::take(&mut self.caught) };
        let thrown = core::mem::take(&mut self.thrown);
        let (from, to) = self.c.classes[class as usize].members;
        let members = self.c.members[from..to].to_vec();
        let mut kept = Vec::new();
        for i in 0..members.len() {
            if let Member::Class(inner) = members[i] {
                self.class(inner, false)
            }
        }
        self.caught.clear();
        self.initializers(true);
        // A constructor that is not written down is the last member, but it goes first.
        let hidden = |c: &Checker, m: &Member| matches!(m, Member::Method(m) if c.methods[*m as usize].body.is_none() && c.methods[*m as usize].name == c.words.init);
        for first in [true, false] {
            for j in 0..members.len() {
                let m = &members[j];
                if let Member::Method(i) = *m
                    && hidden(self.c, m) == first
                {
                    self.caught = if first && anonymous { caught.clone() } else { Vec::new() };
                    self.thrown.clear();
                    self.method(i, anonymous);
                    if first && anonymous {
                        // Whoever makes the object gets what its initializers throw.
                        kept = core::mem::take(&mut self.thrown)
                    }
                }
            }
        }
        (self.class, self.pending, self.caught, self.thrown) = (around, pending, caught, thrown);
        for i in 0..kept.len() {
            self.c.include(kept[i], &mut self.thrown)
        }
    }
    fn initializers(&mut self, stat: bool) {
        let (from, to) = self.c.classes[self.class as usize].members;
        for i in from..to {
            match self.c.members[i] {
                Member::Init(n, s) if s == stat => self.walk(n - 1),
                Member::Field(f) if (self.c.fields[f as usize].flags & STAT != 0) == stat && self.c.fields[f as usize].flags & HAS_INIT != 0 => {
                    self.walk(self.c.fields[f as usize].node - 1)
                }
                _ => {}
            }
            self.report()
        }
    }
    fn method(&mut self, m: u32, anonymous: bool) {
        let x = &self.c.methods[m as usize];
        let (body, call, sup, ctor) = (x.body, x.call, x.sup, x.name == self.c.words.init);
        let throws = x.throws.clone();
        for i in 0..throws.len() {
            self.c.include(throws[i], &mut self.caught)
        }
        if ctor && call.is_none() {
            if let Some(sup) = sup
                && !anonymous
            {
                let (above, class) = (self.c.classes[self.class as usize].sup, &self.c.classes[self.class as usize]);
                let (e, tok) = match body {
                    Some(b) => (E::Unreported, self.c.tok(b)),
                    None => (E::UnreportedConstructor, class.tok - usize::from(!class.implicit)),
                };
                let on = self.c.this_type(self.class);
                let on = self.c.super_type(on, above);
                let all = self.c.throws_on(sup, on);
                self.throw(&all, e, tok)
            }
            self.initializers(false)
        }
        if let Some(b) = body {
            self.walk(b)
        }
        self.report()
    }
    fn report(&mut self) {
        let pending = core::mem::take(&mut self.pending);
        for i in 0..pending.len() {
            self.c.error_at_pos(pending[i].0, pending[i].1)
        }
    }
    fn throw(&mut self, all: &[Ty], e: E, tok: usize) {
        for i in 0..all.len() {
            let t = all[i];
            // What a call inside a lambda throws can still be open.
            if self.c.is_open(t) {
                self.c.include(t, &mut self.thrown)
            } else if self.c.checked(t) {
                if !self.c.covered(t, &self.caught) {
                    self.pending.push((e, self.c.pos(tok)))
                }
                self.c.include(t, &mut self.thrown)
            }
        }
    }
    /// What a call or `new` can throw.
    fn thrown_by(&mut self, n: usize) -> Vec<Ty> {
        let mut lo = 0;
        let mut hi = self.c.thrown.len();
        while lo < hi {
            let mid = lo + (hi - lo) / 2;
            let key = self.c.thrown[mid].0;
            if key < n {
                lo = mid + 1;
            } else if key > n {
                hi = mid;
            } else {
                return self.c.thrown[mid].1.clone();
            }
        }
        if self.c.sym[n] == NONE {
            return Vec::new();
        }
        // The `clone` of an array.
        if self.c.kind(n) == Call && matches!(self.c.types[self.c.ty[n] as usize], Kind::Array(_)) && self.c.methods[self.c.sym[n] as usize].class == OBJECT {
            return Vec::new();
        }
        // The constructor of an anonymous class is that of its superclass here.
        if self.c.kind(n) == New && self.c.kind(n - 1) == Body {
            let sup = self.c.methods[self.c.sym[n] as usize].sup;
            return match sup {
                Some(m) => self.c.methods[m as usize].throws.clone(),
                None => Vec::new(),
            };
        }
        self.c.methods[self.c.sym[n] as usize].throws.clone()
    }
    /// The nodes stand in the order in which the code runs, but for a few kinds.
    fn walk(&mut self, n: usize) {
        let end = n + 1 - self.c.p.tree.size(n);
        let (mut i, mut found) = (n + 1, Vec::new());
        while i > end {
            i -= 1;
            if matches!(self.c.kind(i), Try | For | Body | LocalClass | Lambda) {
                found.push(i);
                i = i + 1 - self.c.p.tree.size(i)
            }
        }
        i = end;
        while i <= n {
            if let Some(&s) = found.last()
                && s + 1 - self.c.p.tree.size(s) == i
            {
                found.pop();
                match self.c.kind(s) {
                    Try => self.tries(s),
                    For => self.repeat(s),
                    LocalClass => self.class(self.c.sym[s - 1], false),
                    Lambda => {
                        let all = self.c.lambda_throws(s);
                        let mut open = false;
                        for j in 0..all.len() {
                            if self.c.is_open(all[j]) {
                                open = true;
                                break;
                            }
                        }
                        if open {
                            i = s + 1;
                            continue;
                        }
                        let around = (
                            core::mem::take(&mut self.caught),
                            core::mem::take(&mut self.thrown),
                            core::mem::take(&mut self.pending),
                        );
                        for j in 0..all.len() {
                            self.c.include(all[j], &mut self.caught)
                        }
                        self.walk(s - 1);
                        self.report();
                        (self.caught, self.thrown, self.pending) = around
                    }
                    _ => {
                        let all = self.thrown_by(s + 1);
                        self.throw(&all, E::Unreported, self.c.constant_init_tok(s + 1));
                        let caught = self.caught.clone();
                        for j in 0..all.len() {
                            self.c.include(all[j], &mut self.caught)
                        }
                        self.class(self.c.sym[s], true);
                        self.caught = caught
                    }
                }
                i = s + 1;
                continue;
            }
            match self.c.kind(i) {
                kind @ (Call | New) if kind == Call || self.c.kind(i - 1) != Body => {
                    let all = self.thrown_by(i);
                    let tok = if kind == Call { place(&self.c.p.tree, i) } else { self.c.constant_init_tok(i) };
                    self.throw(&all, E::Unreported, tok);
                    if kind == Call && self.c.is_constructor_call(i) && self.c.p.toks.kind(self.c.tok(i)) == SUPER {
                        self.initializers(false)
                    }
                }
                Throw => {
                    let (t, v) = (self.c.ty[i - 1], self.c.sym[i - 1]);
                    // The variable of a `catch` that nothing changes is as good as what was caught.
                    let mut found = None;
                    if self.c.kind(i - 1) == Name && self.c.locals[v as usize].flags & CHANGED == 0 {
                        for j in 0..self.again.len() {
                            if self.again[j].0 == v {
                                found = Some(j);
                                break;
                            }
                        }
                    }
                    match found {
                        Some(j) => {
                            let all = self.again[j].1.clone();
                            self.throw(&all, E::Unreported, self.c.tok(i))
                        }
                        None => self.throw(core::slice::from_ref(&t), E::Unreported, self.c.tok(i)),
                    }
                }
                _ => {}
            }
            i += 1
        }
    }
    /// The step comes after the body.
    fn repeat(&mut self, n: usize) {
        let mut kids = Vec::new();
        self.c.p.tree.children(n, &mut kids);
        let body = kids.pop();
        let step = kids.pop();
        for i in 0..kids.len() {
            self.walk(kids[i])
        }
        if let Some(k) = body {
            self.walk(k)
        }
        if let Some(k) = step {
            self.walk(k)
        }
    }
    fn tries(&mut self, n: usize) {
        let mut kids = Vec::new();
        self.c.p.tree.children(n, &mut kids);
        let around = (self.caught.clone(), core::mem::take(&mut self.thrown), core::mem::take(&mut self.pending));
        let mut catches = Vec::new();
        let mut types = Vec::new();
        for i in 0..kids.len() {
            let k = kids[i];
            if self.c.kind(k) == Catch {
                let p = self.c.p.tree.before(k - 1);
                let first = types.len();
                if self.c.kind(p - 1) == TyUnion {
                    self.c.p.tree.children(p - 1, &mut types)
                } else {
                    types.push(p - 1);
                }
                for &t in &types[first..] {
                    self.c.include(self.c.ty[t], &mut self.caught)
                }
                catches.push((self.c.sym[p], first, types.len(), k))
            }
        }
        for i in 0..kids.len() {
            let k = kids[i];
            if self.c.kind(k) == Resource {
                self.walk(k - 1)
            }
        }
        for i in 0..kids.len() {
            let k = kids[i];
            if self.c.kind(k) == Resource {
                // The hidden call of `close`.
                let (e, tok) = if self.c.kind(k - 1) == LocalVar {
                    (E::UnreportedClose, self.c.tok(k - 2))
                } else {
                    (E::Unreported, place(&self.c.p.tree, k - 1))
                };
                let all = self.thrown_by(k);
                self.throw(&all, e, tok)
            }
        }
        for i in 0..kids.len() {
            let k = kids[i];
            if self.c.kind(k) == Block {
                self.walk(k)
            }
        }
        let mut inside = core::mem::replace(&mut self.thrown, around.1.clone());
        self.caught = around.0;
        for name in ["RuntimeException", "Error"] {
            let class = self.c.library_class(self.c.words.lang, name);
            self.c.include(self.c.classes[class as usize].ty, &mut inside)
        }
        // What no `catch` has taken yet.
        let mut left = inside.clone();
        let mut taken: Vec<Ty> = Vec::new();
        for &(v, first, end, k) in &catches {
            let types = &types[first..end];
            let real = left.clone();
            let mut own = Vec::new();
            for j in 0..types.len() {
                let n = types[j];
                let t = self.c.ty[n];
                own.push(t);
                let tok = if types.len() > 1 { self.c.type_place(n) } else { self.c.tok(k) };
                let base = self.c.base(t);
                let above = base == self.c.throwable || base == self.c.library_class(self.c.words.lang, "Exception");
                if self.c.covered(t, &taken) {
                    self.c.error(E::CaughtBefore, tok);
                } else if self.c.checked(t) && !above && !self.c.covered(t, &inside) {
                    let mut near = false;
                    for j in 0..inside.len() {
                        let u = inside[j];
                        if self.c.is_open(u) || self.c.is_below(u, t) {
                            near = true;
                            break;
                        }
                    }
                    if !near {
                        self.c.error(E::NeverThrown, tok);
                    }
                }
                self.c.include(t, &mut taken);
                self.c.exclude(t, &mut left)
            }
            let real = self.c.both_thrown(&own, &real);
            self.again.push((v, real));
            self.walk(k - 1);
            self.again.pop();
        }
        let last = n - 1;
        if self.c.kind(last) == Finally {
            let thrown = core::mem::take(&mut self.thrown);
            let pending = core::mem::replace(&mut self.pending, around.2);
            self.walk(last - 1);
            // What happened before is forgotten if it cannot end.
            if self.c.sym[n] == NONE {
                for i in 0..pending.len() {
                    self.pending.push(pending[i])
                }
                for i in 0..thrown.len() {
                    left.push(thrown[i])
                }
            } else {
                left = around.1
            }
        } else {
            let pending = core::mem::replace(&mut self.pending, around.2);
            for i in 0..pending.len() {
                self.pending.push(pending[i])
            }
        }
        for i in 0..left.len() {
            self.c.include(left[i], &mut self.thrown)
        }
    }
}
