//! Type arguments that a program leaves out: of generic methods, and of `new C<>()`.
//!
//! Each one gets a variable of its own, and every question about a type that has such a variable in it is
//! answered with "yes, if": it notes a bound. All bounds are in one list, which is also the list of work, as each
//! new one is compared with those before it, and the log, as giving up an attempt only cuts the list off. A call
//! that is an argument of another call keeps its variables until the outer call is done, so what is known can go
//! both ways.
use crate::check::*;
use crate::fold::*;
use crate::generic::{LEFT_OUT, has_u32};
use crate::resolve::{Fits, Seen};
use crate::tree::*;
use alloc::vec::Vec;

const BOUNDS: usize = 10_000;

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
    pub waits: usize,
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
            waits: self.g.waits.len(),
        }
    }
    /// Forgets only bounds.
    pub fn forget(&mut self, m: Mark) {
        self.g.bounds.truncate(m.bounds);
        self.g.done = self.g.done.min(m.bounds)
    }
    pub fn undo(&mut self, m: Mark) {
        self.forget(m);
        for v in &self.g.free {
            self.g.vars[*v as usize].lower = T_NULL
        }
        self.g.free.truncate(m.free);
        self.g.waits.truncate(m.waits);
        if m.free == 0 {
            self.g.caught.clear()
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
        let mut seen = false;
        for i in 0..self.g.bounds.len() {
            if self.g.bounds[i] == b {
                seen = true;
                break;
            }
        }
        if !seen {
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
                if b.var == var && (other.is_none() || self.open_var(b.ty).is_none()) && !self.outdated(ty) && !self.outdated(b.ty) {
                    let yes = match (rel, b.rel) {
                        (Rel::Same, Rel::Same) => self.same(ty, b.ty),
                        (Rel::Below, Rel::Below) => true,
                        (Rel::Above, Rel::Above) => self.both_above(ty, b.ty),
                        (Rel::Below, _) | (_, Rel::Above) => self.fits_below(ty, b.ty),
                        _ => self.fits_below(b.ty, ty),
                    };
                    if !yes {
                        return false;
                    }
                }
                // A known type takes the place of its variable in the other bounds.
                if known && rel == Rel::Same && self.is_open(b.ty) {
                    let t = self.subst(b.ty, &[var], &[ty]);
                    if t != b.ty && !self.bound(b.var, b.rel, t) {
                        return false;
                    }
                }
                if !known && other.is_none() && b.rel == Rel::Same && !self.is_open(b.ty) {
                    let t = self.subst(ty, &[b.var], &[b.ty]);
                    if t != ty && !self.bound(var, rel, t) {
                        return false;
                    }
                }
            }
        }
        true
    }
    /// Like in an assignment, a raw type may be below one with arguments.
    fn fits_below(&mut self, mut a: Ty, b: Ty) -> bool {
        if !self.is_open(b) {
            // The wildcards stay the same however often this is asked.
            let mut caught = None;
            for i in 0..self.g.caught.len() {
                if self.g.caught[i].0 == a {
                    caught = Some(self.g.caught[i].1);
                    break;
                }
            }
            match caught {
                Some(t) => a = t,
                None => {
                    let t = self.capture(a);
                    if t != a {
                        self.g.caught.push((a, t));
                        a = t
                    }
                }
            }
        }
        // What is known about the types of another call keeps its wildcards.
        let inner = self.is_open(b);
        let before = core::mem::replace(&mut self.g.inner, inner);
        let yes = self.attempt(a, b);
        self.g.inner = before;
        yes || self.unchecked(a, b) && {
            self.g.risky = true;
            true
        }
    }
    /// Is there a copy of this bound with the type of one of its variables?
    fn outdated(&self, t: Ty) -> bool {
        let mut all = Vec::new();
        self.mentions(t, &mut all);
        if self.open_var(t).is_some() {
            return false;
        }
        for i in 0..all.len() {
            let v = all[i];
            for j in 0..self.g.bounds.len() {
                let b = self.g.bounds[j];
                if b.var == v && b.rel == Rel::Same && !self.is_open(b.ty) {
                    return true;
                }
            }
        }
        false
    }
    /// Can a type be below both? If they have the same generic class above them, it needs the same arguments.
    fn both_above(&mut self, a: Ty, b: Ty) -> bool {
        let (x, y) = (self.base(a), self.base(b));
        if x == NONE || y == NONE || self.open_var(a).is_some() || self.open_var(b).is_some() {
            return true;
        }
        // Of two where one is below the other, only that one counts.
        if !self.is_open(a) && !self.is_open(b) && (self.attempt(a, b) || self.attempt(b, a)) {
            return true;
        }
        // No class extends two others.
        let class = |c: &Self, x: u32, t: Ty| x != OBJECT && !c.has(x, FACE) && matches!(c.types[t as usize], Kind::Class(_) | Kind::Of(..));
        if class(self, x, a) && class(self, y, b) && !has_u32(&self.above[x as usize], y) && !has_u32(&self.above[y as usize], x) {
            return false;
        }
        // Only the lowest classes that both have, as for the common type of the two.
        let mut shared = self.above[x as usize].clone();
        let mut kept = 0;
        for i in 0..shared.len() {
            let c = shared[i];
            if has_u32(&self.above[y as usize], c) {
                shared[kept] = c;
                kept += 1;
            }
        }
        shared.truncate(kept);
        for i in 0..shared.len() {
            let c = shared[i];
            let mut covered = self.classes[c as usize].params.is_empty();
            if !covered {
                for j in 0..shared.len() {
                    let d = shared[j];
                    if d != c && has_u32(&self.above[d as usize], c) {
                        covered = true;
                        break;
                    }
                }
            }
            if covered {
                continue;
            }
            let (s, t) = (self.super_type(a, c), self.super_type(b, c));
            let (s, t) = (self.args(s).to_vec(), self.args(t).to_vec());
            let wild = |c: &Self, t: Ty| matches!(c.types[t as usize], Kind::Wild(..));
            let count = s.len().min(t.len());
            for k in 0..count {
                if !(wild(self, s[k]) || wild(self, t[k]) || self.same(s[k], t[k])) {
                    return false;
                }
            }
        }
        true
    }
    /// Does the type of `v` depend only on its bounds, and not on the type `to` that it is given to? So it is if
    /// one of the bounds has wildcards and `to` has none, or if two bounds are the same class with other arguments.
    fn settles_first(&mut self, v: u32, to: Ty) -> bool {
        let wild = |c: &Self, t: Ty| {
            let args = c.args(t);
            for i in 0..args.len() {
                if matches!(c.types[args[i] as usize], Kind::Wild(..)) {
                    return true;
                }
            }
            false
        };
        let mut below = self.bounds_of(v, Rel::Below);
        let mut kept = 0;
        for i in 0..below.len() {
            let t = below[i];
            if !self.is_open(t) {
                below[kept] = t;
                kept += 1;
            }
        }
        below.truncate(kept);
        if wild(self, to) {
            return false;
        }
        let mut any_wild = false;
        for i in 0..below.len() {
            if wild(self, below[i]) {
                any_wild = true;
                break;
            }
        }
        if !any_wild {
            let same = self.bounds_of(v, Rel::Same);
            for i in 0..same.len() {
                if wild(self, same[i]) {
                    any_wild = true;
                    break;
                }
            }
        }
        if any_wild {
            return true;
        }
        for i in 1..below.len() {
            for j in 0..i {
                if !self.both_above(below[i], below[j]) {
                    return true;
                }
            }
        }
        false
    }
    /// Can a value of type `t` be given to a `to`? Notes the bounds this needs.
    pub fn agrees(&mut self, mut t: Ty, to: Ty) -> Fits {
        let m = self.mark();
        if let Some(v) = self.open_var(t)
            && to > T_NULL
            && self.settles_first(v, to)
        {
            let yes = self.solve(&[v]) && {
                t = self.capture(self.g.vars[v as usize].lower);
                self.assignable(t, to) || self.unchecked(t, to)
            };
            return if yes {
                Fits::Yes
            } else {
                self.undo(m);
                Fits::No
            };
        }
        if self.assignable(t, to) && self.consistent() {
            return Fits::Yes;
        }
        self.undo(m);
        if self.unchecked(t, to) {
            return Fits::Yes;
        }
        if let Some(v) = self.open_var(t) {
            let mut own = Vec::new();
            for i in 0..self.g.bounds.len() {
                let b = self.g.bounds[i];
                if b.var == v {
                    own.push(b.ty);
                }
            }
            let mut boxes = primitive(to);
            if boxes {
                for i in 0..own.len() {
                    let u = own[i];
                    if self.unboxes(u) != u {
                        boxes = false;
                        break;
                    }
                }
            }
            if boxes {
                if self.bound(v, Rel::Same, boxed(to)) && self.consistent() {
                    return Fits::Boxed;
                }
            } else {
                let mut unchecked = primitive(to);
                if !unchecked {
                    for i in 0..own.len() {
                        let u = own[i];
                        if self.unchecked(u, to) {
                            unchecked = true;
                            break;
                        }
                    }
                }
                if unchecked && self.solve(&[v]) {
                    // What the call gives is known without what it is given to.
                    t = self.capture(self.g.vars[v as usize].lower);
                    if self.unchecked(t, to) {
                        return Fits::Yes;
                    }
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

    /// The variables in `t`.
    pub fn mentions(&self, t: Ty, all: &mut Vec<u32>) {
        if !self.is_open(t) {
            return;
        }
        match self.types[t as usize] {
            Kind::Var(v) => {
                if !has_u32(all, v) {
                    all.push(v)
                }
            }
            Kind::Array(of) | Kind::Wild(_, of) => self.mentions(of, all),
            Kind::Mix(c) => {
                let direct = &self.classes[c as usize].direct;
                for i in 0..direct.len() {
                    let p = direct[i];
                    self.mentions(p, all)
                }
            }
            _ => {
                let args = self.args(t);
                for i in 0..args.len() {
                    let a = args[i];
                    self.mentions(a, all)
                }
            }
        }
    }
    /// These variables and all others that they depend on.
    pub fn leads_to(&self, vars: &[u32]) -> Vec<u32> {
        let mut all = vars.to_vec();
        let mut i = 0;
        while i < all.len() {
            let v = all[i];
            if self.g.vars[v as usize].lower == T_NULL {
                for j in 0..self.g.bounds.len() {
                    let b = self.g.bounds[j];
                    if b.var == v {
                        self.mentions(b.ty, &mut all)
                    }
                }
            }
            i += 1
        }
        all
    }
    /// The variables that must get their types together and before the others, starting from `v`: those that
    /// `v` needs, and that need nothing else.
    fn group(&self, v: u32) -> Vec<u32> {
        let first = self.g.free.first().map_or(0, |v| *v as usize);
        let mut needs: Vec<Vec<u32>> = Vec::with_capacity(self.g.vars.len() - first);
        for _ in 0..self.g.vars.len() - first {
            needs.push(Vec::new())
        }
        for b in &self.g.bounds {
            if self.is_open(b.ty) && self.g.vars[b.var as usize].lower == T_NULL {
                if let Some(n) = needs.get_mut((b.var as usize).wrapping_sub(first)) {
                    self.mentions(b.ty, n)
                }
            }
        }
        // Which search found a variable last.
        let mut found = alloc::vec![NONE; needs.len()];
        let mut from = |v: u32, most: usize| {
            let mut all = alloc::vec![v];
            let mut i = 0;
            while i < all.len() && all.len() < most {
                if let Some(n) = needs.get((all[i] as usize).wrapping_sub(first)) {
                    for w in n {
                        let last = found.get_mut((*w as usize).wrapping_sub(first));
                        if *w != v && self.g.vars[*w as usize].lower == T_NULL && last.is_some_and(|f| core::mem::replace(f, v) != v) {
                            all.push(*w)
                        }
                    }
                }
                i += 1
            }
            all
        };
        let mut best = from(v, usize::MAX);
        let snapshot = best.clone();
        for k in (1..snapshot.len()).rev() {
            let w = snapshot[k];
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
        if self.g.stopped {
            return true;
        }
        for &v in vars {
            while self.g.vars[v as usize].lower == T_NULL {
                let mut group = self.group(v);
                let mark = self.mark();
                if self.solve_group(&group) {
                    let mut kept = 0;
                    for i in 0..group.len() {
                        let v = group[i];
                        if self.g.vars[v as usize].lower == T_NULL {
                            group[kept] = v;
                            kept += 1;
                        }
                    }
                    group.truncate(kept);
                } else {
                    self.forget(mark);
                    for i in 0..group.len() {
                        let v = group[i];
                        self.g.vars[v as usize].lower = T_NULL
                    }
                }
                if !group.is_empty() && !self.solve_by_bounds(&group) {
                    return false;
                }
            }
        }
        true
    }
    /// Gives these variables the types that their bounds name. Returns false if that contradicts other bounds. A
    /// variable that is only below of types with variables in them can be left.
    fn solve_group(&mut self, group: &[u32]) -> bool {
        'again: loop {
            for rel in [Rel::Same, Rel::Below, Rel::Above] {
                let mut found: Vec<(u32, Ty)> = Vec::new();
                for i in 0..group.len() {
                    let v = group[i];
                    let mut all = self.bounds_of(v, rel);
                    let none = all.is_empty();
                    let mut kept = 0;
                    for j in 0..all.len() {
                        let t = all[j];
                        if !self.is_open(t) {
                            all[kept] = t;
                            kept += 1;
                        }
                    }
                    all.truncate(kept);
                    if self.g.vars[v as usize].lower != T_NULL || all.is_empty() && !(none && rel == Rel::Above) {
                        continue;
                    }
                    let t = match rel {
                        Rel::Same => all[0],
                        Rel::Below => self.common_type(&all),
                        Rel::Above => {
                            let unchecked = self.library_class(self.words.lang, "RuntimeException");
                            let unchecked = self.classes[unchecked as usize].ty;
                            let mut fits = self.g.vars[v as usize].thrown;
                            if fits {
                                for j in 0..all.len() {
                                    if !self.assignable(unchecked, all[j]) {
                                        fits = false;
                                        break;
                                    }
                                }
                            }
                            if fits { unchecked } else { self.all_of(&all) }
                        }
                    };
                    found.push((v, t))
                }
                if !found.is_empty() {
                    if self.take(&found) {
                        continue 'again;
                    }
                    return false;
                }
            }
            return true;
        }
    }
    /// The same for those that were left, or for all after a contradiction: only what the variables are below of
    /// counts. If that mentions a variable, the type is a new one that is only known by it.
    fn solve_by_bounds(&mut self, group: &[u32]) -> bool {
        let mut types: Vec<Ty> = Vec::new();
        let mut new: Vec<(u32, u32, Vec<Ty>)> = Vec::new();
        for i in 0..group.len() {
            let v = group[i];
            let all = self.bounds_of(v, Rel::Above);
            let mut open = false;
            for j in 0..all.len() {
                let t = all[j];
                if self.is_open(t) && !self.outdated(t) {
                    open = true;
                    break;
                }
            }
            types.push(if open {
                let y = self.new_var(NONE);
                new.push((v, y, all));
                self.g.vars[y as usize].ty
            } else {
                self.all_of(&all)
            })
        }
        while !new.is_empty() {
            // Those above come first.
            let mut next = 0;
            for i in 0..new.len() {
                let mut waits = false;
                for j in 0..new[i].2.len() {
                    if let Some(w) = self.open_var(new[i].2[j]) {
                        for k in 0..new.len() {
                            if new[k].0 == w {
                                waits = true;
                                break;
                            }
                        }
                    }
                    if waits {
                        break;
                    }
                }
                if !waits {
                    next = i;
                    break;
                }
            }
            let (_, y, mut all) = new.remove(next);
            for i in 0..all.len() {
                all[i] = self.subst(all[i], group, &types)
            }
            let upper = self.all_of(&all);
            if upper == ERR {
                return false;
            }
            self.g.vars[y as usize].upper = upper
        }
        let mut found = Vec::with_capacity(group.len().min(types.len()));
        let count = group.len().min(types.len());
        for i in 0..count {
            found.push((group[i], types[i]))
        }
        self.take(&found)
    }
    /// The type that was found for a variable, if it was.
    pub fn found(&self, v: u32) -> Option<Ty> {
        for i in 0..self.g.bounds.len() {
            let b = self.g.bounds[i];
            if b.var == v && b.rel == Rel::Same && !self.is_open(b.ty) {
                return Some(b.ty);
            }
        }
        None
    }
    fn bounds_of(&self, v: u32, rel: Rel) -> Vec<Ty> {
        let mut all = Vec::new();
        for i in 0..self.g.bounds.len() {
            let b = self.g.bounds[i];
            if b.var == v && b.rel == rel {
                let t = match self.open_var(b.ty) {
                    Some(w) if self.g.vars[w as usize].lower != T_NULL => self.g.vars[w as usize].lower,
                    _ => b.ty,
                };
                all.push(t)
            }
        }
        all
    }
    /// What a variable is below of, as far as it is known.
    pub fn upper_of(&mut self, v: u32) -> Ty {
        let all = self.bounds_of(v, Rel::Above);
        self.all_of(&all)
    }
    /// What is all of these types at once, as far as they are known, or `ERR`.
    fn all_of(&mut self, all: &[Ty]) -> Ty {
        let mut t = T_OBJECT;
        for &u in all {
            if t != ERR && !self.is_open(u) {
                t = self.both(t, u)
            }
        }
        t
    }
    /// Uses these types. Returns false if they contradict the bounds.
    fn take(&mut self, found: &[(u32, Ty)]) -> bool {
        for &(v, t) in found {
            if t == ERR || !self.bound(v, Rel::Same, t) {
                return false;
            }
            self.g.vars[v as usize].lower = t
        }
        self.consistent()
    }
    /// Are there types for all variables since `m`? Only what must be below several types, or below one with a
    /// variable in it, can fail so late.
    pub fn solvable(&mut self, m: Mark) -> bool {
        let all = &self.g.bounds;
        let above = |b: &Bound| b.rel == Rel::Above && self.open_var(b.ty).is_none();
        let mut needs = false;
        for i in 0..all.len() {
            let b = all[i];
            if above(&b) {
                let mut hit = self.is_open(b.ty);
                if !hit {
                    for j in 0..i {
                        let prev = all[j];
                        if prev.var == b.var && above(&prev) {
                            hit = true;
                            break;
                        }
                    }
                }
                if hit {
                    needs = true;
                    break;
                }
            }
        }
        if !needs {
            return true;
        }
        let vars = self.g.free[m.free..].to_vec();
        self.solve(&vars)
    }

    // ---- calls ----

    /// Gives each of these type parameters of a method, or of a class and its constructor, a new variable.
    pub fn opened(&mut self, mut s: Seen, vars: &[u32]) -> Seen {
        let first = self.g.vars.len();
        let mut new = Vec::with_capacity(vars.len());
        for i in 0..vars.len() {
            let v = vars[i];
            let w = self.new_var(LEFT_OUT) as usize;
            self.g.vars[w].upper = self.g.vars[v as usize].ty;
            // For a diamond the parameters of the class are not the ones that the constructor throws.
            let m = &self.methods[s.m as usize];
            self.g.vars[w].thrown = has_u32(&m.vars, v) && has_u32(&m.throws, self.g.vars[w].upper);
            new.push(self.g.vars[w].ty)
        }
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
        let mut new = Vec::with_capacity(s.vars.1.saturating_sub(s.vars.0));
        for w in s.vars.0 as u32..s.vars.1 as u32 {
            new.push(w)
        }
        let mut to = Vec::with_capacity(new.len());
        for i in 0..new.len() {
            to.push(self.g.vars[new[i] as usize].ty)
        }
        let mut old = Vec::with_capacity(new.len());
        for i in 0..new.len() {
            let w = new[i];
            let upper = self.g.vars[w as usize].upper as usize;
            old.push(match self.types[upper] {
                Kind::Var(v) => v,
                _ => 0,
            })
        }
        for i in 0..new.len() {
            self.g.free.push(new[i])
        }
        let count = new.len().min(old.len());
        for i in 0..count {
            let (w, v) = (new[i], old[i]);
            let upper = self.bound_of(v, s.m, s.on);
            let upper = self.subst(upper, &old, &to);
            let parts = match self.types[upper as usize] {
                Kind::Mix(c) => self.classes[c as usize].direct.clone(),
                _ => alloc::vec![upper],
            };
            for i in 0..parts.len() {
                self.bound(w, Rel::Above, parts[i]);
            }
        }
    }
    /// The type with what was found for its variables.
    pub fn filled(&mut self, t: Ty, m: Mark) -> Ty {
        if !self.is_open(t) {
            return t;
        }
        let free = &self.g.free[m.free..];
        let mut from = Vec::with_capacity(free.len());
        for i in 0..free.len() {
            from.push(free[i])
        }
        let mut to = Vec::with_capacity(from.len());
        for i in 0..from.len() {
            let v = from[i];
            to.push(match self.g.vars[v as usize].lower {
                T_NULL => ERR,
                t => t,
            })
        }
        self.subst(t, &from, &to)
    }
    /// Chooses the types for all variables since `m`, and writes them into the expression `n` and its parts.
    pub fn close(&mut self, n: usize, m: Mark) -> bool {
        if self.g.free.len() == m.free && self.g.waits.len() == m.waits {
            return true;
        }
        let mut ok = self.run_waits(n, m);
        let vars = self.g.free[m.free..].to_vec();
        ok &= self.solve(&vars);
        for k in n + 1 - self.p.tree.size(n)..=n {
            self.ty[k] = self.filled(self.ty[k], m);
            if self.marks[k] & RAW != 0 {
                self.ty[k] = self.erased(self.ty[k])
            }
            self.need[k] = self.filled(self.need[k], m);
            if self.kind(k) == Args {
                self.ty[k] = self.erased(self.ty[k])
            }
            if let Some(id) = self.ref_at(k) {
                let (gives, list) = (self.refs[id].gives, self.refs[id].list);
                (self.refs[id].gives, self.refs[id].list) = (self.filled(gives, m), self.filled(list, m))
            }
        }
        let (mut lo, mut hi) = (0, self.thrown.len());
        while lo < hi {
            let mid = lo + (hi - lo) / 2;
            if self.thrown[mid].0 + self.p.tree.size(n) <= n { lo = mid + 1 } else { hi = mid }
        }
        for i in lo..self.thrown.len() {
            let k = self.thrown[i].0;
            if k > n {
                break;
            }
            for j in 0..self.thrown[i].1.len() {
                let t = self.filled(self.thrown[i].1[j], m);
                self.thrown[i].1[j] = if self.marks[k] & RAW != 0 { self.erased(t) } else { t }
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
