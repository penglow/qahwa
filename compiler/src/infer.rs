//! Type arguments that a program leaves out: of generic methods, and of `new C<>()`.
//!
//! Each one gets a variable of its own, and every question about a type that has such a variable in it is
//! answered with "yes, if": it notes a bound. All bounds are in one list, which is also the list of work, as each
//! new one is compared with those before it, and the log, as giving up an attempt only cuts the list off. A call
//! that is an argument of another call keeps its variables until the outer call is done, so what is known can go
//! both ways.
use crate::check::*;
use crate::fold::*;
use crate::generic::LEFT_OUT;
use crate::resolve::{Fits, Seen};
use crate::tree::*;
use alloc::vec::Vec;

const BOUNDS: usize = 20_000;

/// Where the type of a bound is, seen from its variable.
#[derive(Clone, Copy, PartialEq)]
pub enum Rel {
    Same,
    Below,
    Above,
}
#[derive(Clone, Copy, PartialEq)]
pub struct Bound {
    var: u32,
    rel: Rel,
    ty: Ty,
}
/// The state to which an attempt can go back.
#[derive(Clone, Copy, Default)]
pub struct Mark {
    bounds: usize,
    pub free: usize,
    vars: usize,
}

impl Checker<'_, '_> {
    /// Does a type mention a type argument that is not known yet?
    pub fn is_open(&self, t: Ty) -> bool {
        t != T_MIXED && self.g.open_type(t)
    }
    /// The variable, if the type is one for a type argument that is not known yet.
    pub fn open_var(&self, t: Ty) -> Option<u32> {
        match self.types.get(t as usize) {
            Some(Kind::Var(v)) if self.g.vars[*v as usize].name == LEFT_OUT => Some(*v),
            _ => None,
        }
    }
    pub fn mark(&self) -> Mark {
        Mark {
            bounds: self.g.bounds.len(),
            free: self.g.free.len(),
            vars: self.g.vars.len(),
        }
    }
    /// Forgets only bounds.
    pub fn forget(&mut self, m: Mark) {
        self.g.bounds.truncate(m.bounds);
        self.g.done = self.g.done.min(m.bounds)
    }
    pub fn undo(&mut self, m: Mark) {
        self.forget(m);
        self.g.free.truncate(m.free);
        for v in &self.g.free {
            self.g.vars[*v as usize].lower = T_NULL
        }
    }

    // ---- bounds ----

    /// Notes a bound. Returns false if no type can have it.
    pub fn bound(&mut self, var: u32, rel: Rel, ty: Ty) -> bool {
        if ty == ERR || ty == self.g.vars[var as usize].ty || rel == Rel::Above && ty == T_OBJECT || rel == Rel::Below && ty == T_NULL {
            return true;
        }
        if ty <= T_NULL || matches!(self.types[ty as usize], Kind::Wild(..)) {
            return false;
        }
        let b = Bound { var, rel, ty };
        if !self.g.bounds.contains(&b) {
            if self.g.bounds.len() >= BOUNDS { self.stop() } else { self.g.bounds.push(b) }
        }
        true
    }
    /// Compares the new bounds with the others, which can lead to more of them. Can they all be true?
    pub fn consistent(&mut self) -> bool {
        while let Some(&Bound { var, rel, ty }) = self.g.bounds.get(self.g.done) {
            let at = self.g.done;
            self.g.done += 1;
            let other = self.open_var(ty);
            if let Some(w) = other {
                let back = match rel {
                    Rel::Same => Rel::Same,
                    Rel::Below => Rel::Above,
                    Rel::Above => Rel::Below,
                };
                self.bound(w, back, self.g.vars[var as usize].ty);
            }
            let known = !self.is_open(ty);
            for i in 0..at {
                let b = self.g.bounds[i];
                if b.var == var && (other.is_none() || self.open_var(b.ty).is_none()) {
                    let yes = match (rel, b.rel) {
                        (Rel::Same, Rel::Same) => self.same(ty, b.ty),
                        (Rel::Below, Rel::Below) => true,
                        (Rel::Above, Rel::Above) => self.both_above(ty, b.ty),
                        (Rel::Below, _) | (_, Rel::Above) => self.subtype(ty, b.ty),
                        _ => self.subtype(b.ty, ty),
                    };
                    if !yes {
                        return false;
                    }
                }
                // A known type takes the place of its variable in the other bounds.
                if known && rel == Rel::Same && self.is_open(b.ty) {
                    let t = self.subst(b.ty, &[var], &[ty]);
                    if !self.bound(b.var, b.rel, t) {
                        return false;
                    }
                }
                if !known && other.is_none() && b.rel == Rel::Same && !self.is_open(b.ty) {
                    let t = self.subst(ty, &[b.var], &[b.ty]);
                    if !self.bound(var, rel, t) {
                        return false;
                    }
                }
            }
        }
        true
    }
    /// Can a type be below both? If they have the same generic class above them, it needs the same arguments.
    fn both_above(&mut self, a: Ty, b: Ty) -> bool {
        let (x, y) = (self.base(a), self.base(b));
        if self.open_var(a).is_some() || self.open_var(b).is_some() {
            return true;
        }
        for i in 0..self.above[x as usize].len() {
            let c = self.above[x as usize][i];
            if self.classes[c as usize].params.is_empty() || !self.above[y as usize].contains(&c) {
                continue;
            }
            let (s, t) = (self.super_type(a, c), self.super_type(b, c));
            let (s, t) = (self.args(s).to_vec(), self.args(t).to_vec());
            let wild = |c: &Self, t: Ty| matches!(c.types[t as usize], Kind::Wild(..));
            if !s.into_iter().zip(t).all(|(s, t)| wild(self, s) || wild(self, t) || self.same(s, t)) {
                return false;
            }
        }
        true
    }
    /// Can a value of type `t` be given to a `to`? Notes the bounds this needs.
    pub fn agrees(&mut self, mut t: Ty, to: Ty) -> Fits {
        let m = self.mark();
        if self.assignable(t, to) && self.consistent() {
            return Fits::Yes;
        }
        self.undo(m);
        if self.unchecked(t, to) {
            return Fits::Yes;
        }
        if let Some(v) = self.open_var(t) {
            let own: Vec<Ty> = self.g.bounds.iter().filter(|b| b.var == v).map(|b| b.ty).collect();
            let boxes = primitive(to) && !own.iter().any(|t| self.unboxes(*t) != *t);
            if boxes {
                if self.bound(v, Rel::Same, boxed(to)) && self.consistent() {
                    return Fits::Boxed;
                }
            } else if (primitive(to) || own.into_iter().any(|t| self.unchecked(t, to))) && self.solve(&[v]) {
                // What the call gives is known without what it is given to.
                t = self.capture(self.g.vars[v as usize].lower);
                if self.unchecked(t, to) {
                    return Fits::Yes;
                }
            }
        }
        if !self.is_open(t) || !primitive(to) {
            if self.loose(t, to) && self.consistent() {
                return Fits::Boxed;
            }
        }
        self.undo(m);
        Fits::No
    }

    // ---- choosing the types ----

    /// The variables without a type in `t`.
    fn waits(&self, t: Ty, all: &mut Vec<u32>) {
        if !self.is_open(t) {
            return;
        }
        match self.types[t as usize] {
            Kind::Var(v) => {
                if self.g.vars[v as usize].lower == T_NULL && !all.contains(&v) {
                    all.push(v)
                }
            }
            Kind::Array(of) | Kind::Wild(_, of) => self.waits(of, all),
            Kind::Mix(c) => self.classes[c as usize].direct.iter().for_each(|p| self.waits(*p, all)),
            _ => self.args(t).iter().for_each(|a| self.waits(*a, all)),
        }
    }
    /// The variables that must get their types together and before the others, starting from `v`: those that
    /// `v` needs, and that need nothing else.
    fn group(&self, v: u32) -> Vec<u32> {
        let mut needs: Vec<(u32, Vec<u32>)> = Vec::new();
        for b in &self.g.bounds {
            if self.is_open(b.ty) && self.g.vars[b.var as usize].lower == T_NULL {
                let i = needs.iter().position(|n| n.0 == b.var).unwrap_or_else(|| {
                    needs.push((b.var, Vec::new()));
                    needs.len() - 1
                });
                self.waits(b.ty, &mut needs[i].1)
            }
        }
        let from = |v: u32, most: usize| {
            let mut all = alloc::vec![v];
            let mut i = 0;
            while i < all.len() && all.len() < most {
                if let Some(n) = needs.iter().find(|n| n.0 == all[i]) {
                    for w in &n.1 {
                        if !all.contains(w) {
                            all.push(*w)
                        }
                    }
                }
                i += 1
            }
            all
        };
        let mut best = from(v, usize::MAX);
        for w in best.clone().into_iter().rev() {
            if best.len() == 1 {
                break;
            }
            let other = from(w, best.len());
            if other.len() < best.len() {
                best = other
            }
        }
        best
    }
    /// Finds types for these variables, and for those they need. Returns false if there are none.
    pub fn solve(&mut self, vars: &[u32]) -> bool {
        for &v in vars {
            while self.g.vars[v as usize].lower == T_NULL {
                let group = self.group(v);
                if self.g.stopped {
                    self.g.vars[v as usize].lower = T_OBJECT;
                    break;
                }
                let tied = self
                    .g
                    .bounds
                    .iter()
                    .any(|b| group.contains(&b.var) && self.open_var(b.ty).is_none() && !self.is_solved(b.ty));
                let mut found: Vec<(u32, Ty)> = Vec::new();
                for rel in [Rel::Same, Rel::Below, Rel::Above] {
                    if rel == Rel::Above && tied || !found.is_empty() {
                        break;
                    }
                    for &w in &group {
                        let all: Vec<Ty> = self
                            .g
                            .bounds
                            .iter()
                            .filter(|b| b.var == w && b.rel == rel && !self.is_open(b.ty))
                            .map(|b| b.ty)
                            .collect();
                        let t = match rel {
                            Rel::Above => all.iter().fold(T_OBJECT, |a, b| if a == ERR { a } else { self.both(a, *b) }),
                            _ if all.is_empty() => continue,
                            Rel::Same => all[0],
                            Rel::Below => self.common_type(&all),
                        };
                        if t == ERR {
                            return false;
                        }
                        found.push((w, t))
                    }
                }
                if found.is_empty() {
                    // Bounds that go around in a circle: a new type that is only known by them.
                    let new: Vec<Ty> = group
                        .iter()
                        .map(|_| {
                            let y = self.new_var(NONE);
                            self.g.vars[y as usize].ty
                        })
                        .collect();
                    for (w, y) in group.iter().zip(&new) {
                        let all: Vec<Ty> = self.g.bounds.iter().filter(|b| b.var == *w && b.rel == Rel::Above).map(|b| b.ty).collect();
                        let mut all: Vec<Ty> = all.into_iter().map(|t| self.subst(t, &group, &new)).collect();
                        all.retain(|t| !self.is_open(*t));
                        if let Kind::Var(v) = self.types[*y as usize] {
                            let upper = all.iter().fold(T_OBJECT, |a, b| if a == ERR { a } else { self.both(a, *b) });
                            if upper == ERR {
                                return false;
                            }
                            self.g.vars[v as usize].upper = upper
                        }
                        found.push((*w, *y))
                    }
                }
                for (w, t) in found {
                    self.g.vars[w as usize].lower = t;
                    if !self.bound(w, Rel::Same, t) {
                        return false;
                    }
                }
                if !self.consistent() {
                    return false;
                }
            }
        }
        true
    }
    fn is_solved(&self, t: Ty) -> bool {
        let mut all = Vec::new();
        self.waits(t, &mut all);
        all.is_empty()
    }
    /// Are there types for all variables since `m`? Only bounds that mention their own variable can fail so late.
    pub fn solvable(&mut self, m: Mark) -> bool {
        if !self
            .g
            .bounds
            .iter()
            .any(|b| b.rel == Rel::Above && self.open_var(b.ty).is_none() && !self.is_solved(b.ty))
        {
            return true;
        }
        let vars = self.g.free[m.free..].to_vec();
        self.solve(&vars)
    }

    // ---- calls ----

    /// Gives each of these type parameters of a method, or of a class and its constructor, a new variable.
    pub fn opened(&mut self, mut s: Seen, vars: &[u32]) -> Seen {
        let first = self.g.vars.len();
        let new: Vec<Ty> = vars
            .iter()
            .map(|v| {
                let w = self.new_var(LEFT_OUT) as usize;
                self.g.vars[w].upper = self.g.vars[*v as usize].ty;
                self.g.vars[w].ty
            })
            .collect();
        let from = self.params.len();
        for i in s.params.0..s.params.1 {
            let t = self.subst(self.params[i], vars, &new);
            self.params.push(t)
        }
        s.asks = (from, self.params.len());
        s.gives = self.subst(s.ret, vars, &new);
        s.vars = (first, first + vars.len());
        s
    }
    /// The bound of a type parameter of the method `m` of a value of type `on`.
    pub fn bound_of(&mut self, v: u32, m: u32, on: Ty) -> Ty {
        let upper = self.g.vars[v as usize].upper;
        let x = &self.methods[m as usize];
        if x.flags & STAT != 0 || upper == ERR {
            upper
        } else {
            self.seen(upper, x.class, on)
        }
    }
    /// Notes what is known about the variables of a method before its arguments.
    pub fn begin(&mut self, s: Seen) {
        let new: Vec<u32> = (s.vars.0 as u32..s.vars.1 as u32).collect();
        let to: Vec<Ty> = new.iter().map(|w| self.g.vars[*w as usize].ty).collect();
        let old: Vec<u32> = new
            .iter()
            .map(|w| match self.types[self.g.vars[*w as usize].upper as usize] {
                Kind::Var(v) => v,
                _ => 0,
            })
            .collect();
        self.g.free.extend(&new);
        for (w, v) in new.into_iter().zip(&old) {
            let upper = self.bound_of(*v, s.m, s.on);
            let upper = self.subst(upper, &old, &to);
            let parts = match self.types[upper as usize] {
                Kind::Mix(c) => self.classes[c as usize].direct.clone(),
                _ => alloc::vec![upper],
            };
            for p in parts {
                self.bound(w, Rel::Above, p);
            }
        }
    }
    /// The type with what was found for its variables.
    pub fn filled(&mut self, t: Ty, m: Mark) -> Ty {
        if !self.is_open(t) {
            return t;
        }
        let from = self.g.free[m.free..].to_vec();
        let to: Vec<Ty> = from
            .iter()
            .map(|v| match self.g.vars[*v as usize].lower {
                T_NULL => ERR,
                t => t,
            })
            .collect();
        self.subst(t, &from, &to)
    }
    /// Chooses the types for all variables since `m`, and writes them into the expression `n` and its parts.
    pub fn close(&mut self, n: usize, m: Mark) -> bool {
        if self.g.free.len() == m.free {
            return true;
        }
        let vars = self.g.free[m.free..].to_vec();
        let ok = self.solve(&vars);
        for k in n + 1 - self.p.tree.size(n)..=n {
            self.ty[k] = self.filled(self.ty[k], m);
            self.need[k] = self.filled(self.need[k], m);
            if self.kind(k) == Args {
                self.ty[k] = self.erased(self.ty[k])
            }
        }
        // What was made for wildcards.
        for v in m.vars..self.g.vars.len() {
            if self.g.vars[v].name == NONE {
                self.g.vars[v].upper = self.filled(self.g.vars[v].upper, m);
                self.g.vars[v].lower = self.filled(self.g.vars[v].lower, m)
            }
        }
        self.undo(m);
        ok
    }
}
