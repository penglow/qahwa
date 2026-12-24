//! Sketch for docs/research/a2-type-representation.md: interned type ids, side tables for
//! everything that can be cyclic, an undo log for speculative attempts, and a bounded lub.

use std::collections::HashMap;

#[derive(Clone, Copy, PartialEq, Eq, Hash, PartialOrd, Ord, Debug)]
pub struct Ty(u32);
pub type ClassId = u32;

#[derive(Clone, PartialEq, Eq, Hash, Debug)]
pub enum Kind {
    Null,
    Class(ClassId, Box<[Ty]>),
    Any,          // ?
    Extends(Ty),  // ? extends T
    Super(Ty),    // ? super T
    And(Box<[Ty]>),
    Param(u32),   // declared type parameter; its bound lives in the class or method table
    Capture(u32), // bounds in `Types::captures`
    Infer(u32),   // bounds in `Infer::bounds`
}

pub struct Class {
    pub params: Vec<(u32, Ty)>, // parameter number, upper bound
    pub supers: Vec<Ty>,        // mention the class's own parameters
}

#[derive(Clone, Copy)]
pub struct Capture { pub lower: Ty, pub upper: Ty }

pub const NULL: Ty = Ty(0);
pub const ANY: Ty = Ty(1);
pub const LUB_DEPTH: usize = 32; // expansive classes never repeat a pair, so depth needs a cap too
pub const SUBTYPE_DEPTH: usize = 100;
pub const STEPS: u64 = 100_000;
type Pair = (Ty, Ty);
#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Cut { Cycle, Depth, Steps }

#[derive(Default)]
pub struct Types {
    kinds: Vec<Kind>,
    open: Vec<bool>, // mentions an inference variable
    ids: HashMap<Kind, Ty>,
    pub classes: Vec<Class>,
    pub captures: Vec<Capture>,
    lubs: HashMap<(Pair, Vec<Pair>), Ty>,
    active: Vec<Pair>, // sorted
    pub steps: u64, // subtype questions asked
}

impl Types {
    pub fn new() -> Self {
        let mut t = Types::default();
        t.mk(Kind::Null);
        t.mk(Kind::Any);
        t
    }
    pub fn len(&self) -> usize { self.kinds.len() }
    pub fn is_empty(&self) -> bool { self.kinds.is_empty() }
    pub fn kind(&self, t: Ty) -> &Kind { &self.kinds[t.0 as usize] }
    pub fn is_proper(&self, t: Ty) -> bool { !self.open[t.0 as usize] }

    pub fn mk(&mut self, k: Kind) -> Ty {
        if let Some(&t) = self.ids.get(&k) { return t; }
        let open = match &k {
            Kind::Infer(_) => true,
            Kind::Class(_, a) | Kind::And(a) => a.iter().any(|&t| !self.is_proper(t)),
            Kind::Extends(t) | Kind::Super(t) => !self.is_proper(*t),
            _ => false,
        };
        let t = Ty(self.kinds.len() as u32);
        self.kinds.push(k.clone());
        self.open.push(open);
        self.ids.insert(k, t);
        t
    }
    pub fn class(&mut self, c: ClassId, args: &[Ty]) -> Ty { self.mk(Kind::Class(c, args.into())) }

    pub fn subst(&mut self, t: Ty, map: &[(u32, Ty)]) -> Ty {
        match self.kind(t).clone() {
            Kind::Param(p) => map.iter().find(|m| m.0 == p).map_or(t, |m| m.1),
            Kind::Class(c, a) => { let a = a.iter().map(|&x| self.subst(x, map)).collect(); self.mk(Kind::Class(c, a)) }
            Kind::And(a) => { let a = a.iter().map(|&x| self.subst(x, map)).collect(); self.mk(Kind::And(a)) }
            Kind::Extends(b) => { let b = self.subst(b, map); self.mk(Kind::Extends(b)) }
            Kind::Super(b) => { let b = self.subst(b, map); self.mk(Kind::Super(b)) }
            _ => t,
        }
    }

    /// JLS 5.1.10. Ids first, bounds second: `Self<?>` has a capture whose bound names itself.
    pub fn capture(&mut self, t: Ty) -> Ty {
        let Kind::Class(c, args) = self.kind(t).clone() else { return t };
        let first = self.captures.len();
        let mut caps = vec![];
        let new: Vec<Ty> = args.iter().map(|&a| match self.kind(a) {
            Kind::Any | Kind::Extends(_) | Kind::Super(_) => {
                caps.push(a);
                self.captures.push(Capture { lower: NULL, upper: NULL });
                self.mk(Kind::Capture(self.captures.len() as u32 - 1))
            }
            _ => a,
        }).collect();
        if caps.is_empty() { return t; }
        let params = self.classes[c as usize].params.clone();
        let map: Vec<_> = params.iter().map(|p| p.0).zip(new.iter().copied()).collect();
        let mut next = first;
        for (i, &a) in args.iter().enumerate() {
            if !matches!(self.kind(a), Kind::Any | Kind::Extends(_) | Kind::Super(_)) { continue; }
            let declared = self.subst(params[i].1, &map);
            self.captures[next].upper = match *self.kind(a) {
                Kind::Extends(b) if b != declared => self.mk(Kind::And([b, declared].into())),
                _ => declared,
            };
            if let Kind::Super(b) = *self.kind(a) { self.captures[next].lower = b; }
            next += 1;
        }
        self.class(c, &new)
    }

    /// All supertypes, by class, first path wins. Wildcard arguments are passed through as they are,
    /// which is enough for lub's shape but is not the full JLS rule.
    fn supers(&mut self, t: Ty, out: &mut Vec<Ty>) {
        if out.contains(&t) { return; }
        out.push(t);
        if let Kind::Class(c, args) = self.kind(t).clone() {
            let map: Vec<_> = self.classes[c as usize].params.iter().map(|p| p.0).zip(args).collect();
            for s in self.classes[c as usize].supers.clone() {
                let s = self.subst(s, &map);
                self.supers(s, out);
            }
        }
    }

    /// JLS 4.10.2 for proper types. A question that needs itself has no finite proof, and neither has
    /// one that keeps growing: `Err` says the answer was cut, so the caller can report it.
    pub fn subtype(&mut self, s: Ty, t: Ty, open: &mut Vec<Pair>) -> Result<bool, Cut> {
        if s == t || s == NULL { return Ok(true); }
        if open.contains(&(s, t)) { return Err(Cut::Cycle); }
        if open.len() == SUBTYPE_DEPTH { return Err(Cut::Depth); }
        self.steps += 1;
        if self.steps > STEPS { return Err(Cut::Steps); }
        open.push((s, t));
        let answer = self.subtype_step(s, t, open);
        open.pop();
        answer
    }
    fn subtype_step(&mut self, s: Ty, t: Ty, open: &mut Vec<Pair>) -> Result<bool, Cut> {
        if let Kind::And(all) = self.kind(t).clone() {
            for x in all { if !self.subtype(s, x, open)? { return Ok(false); } }
            return Ok(true);
        }
        if let Kind::Capture(c) = *self.kind(t) {
            let lower = self.captures[c as usize].lower;
            if lower != NULL && self.subtype(s, lower, open)? { return Ok(true); }
        }
        match self.kind(s).clone() {
            Kind::Capture(c) => { let up = self.captures[c as usize].upper; self.subtype(up, t, open) }
            Kind::And(any) => {
                for x in any { if self.subtype(x, t, open)? { return Ok(true); } }
                Ok(false)
            }
            Kind::Class(..) => {
                let Kind::Class(want, args) = self.kind(t).clone() else { return Ok(false) };
                let from = self.capture(s);
                let mut all = vec![];
                self.supers(from, &mut all);
                for x in all {
                    let Kind::Class(c, have) = self.kind(x).clone() else { continue };
                    if c != want { continue; }
                    for (&h, &w) in have.iter().zip(&args) {
                        let ok = match *self.kind(w) {
                            Kind::Any => true,
                            Kind::Extends(b) => self.subtype(h, b, open)?,
                            Kind::Super(b) => self.subtype(b, h, open)?,
                            _ => h == w,
                        };
                        if !ok { return Ok(false); }
                    }
                    return Ok(true);
                }
                Ok(false)
            }
            _ => Ok(false),
        }
    }

    /// JLS 4.10.4 for two class types. An argument pair that is already being joined becomes `?`,
    /// which is what javac prints. The active pairs are part of the memo key, so the answer never
    /// depends on what was asked before.
    pub fn lub(&mut self, a: Ty, b: Ty) -> Ty {
        if a == b { return a; }
        let key = ((a.min(b), a.max(b)), self.active.clone());
        if let Some(&t) = self.lubs.get(&key) { return t; }
        let (mut sa, mut sb) = (vec![], vec![]);
        self.supers(a, &mut sa);
        self.supers(b, &mut sb);
        let mut shared = vec![];
        for &x in &sa {
            for &y in &sb {
                if let (Kind::Class(c, xs), Kind::Class(d, ys)) = (self.kind(x).clone(), self.kind(y).clone())
                    && c == d
                {
                    let args: Vec<Ty> = xs.iter().zip(&ys).map(|(&x, &y)| self.lcta(x, y)).collect();
                    shared.push((c, self.class(c, &args)));
                }
            }
        }
        // Minimal erased candidates: drop a class when another candidate is below it.
        let ids: Vec<_> = shared.iter().map(|s| s.0).collect();
        let best: Vec<Ty> = shared.iter().filter(|s| !ids.iter().any(|&o| o != s.0 && self.below(o, s.0)))
            .map(|s| s.1).collect();
        let t = if best.len() == 1 { best[0] } else { self.mk(Kind::And(best.into())) };
        self.lubs.insert(key, t);
        t
    }
    fn below(&self, c: ClassId, d: ClassId) -> bool {
        c == d || self.classes[c as usize].supers.iter()
            .any(|&s| matches!(self.kind(s), Kind::Class(e, _) if self.below(*e, d)))
    }
    fn lcta(&mut self, x: Ty, y: Ty) -> Ty {
        if x == y { return x; }
        let bound = |t: &Self, a| match *t.kind(a) { Kind::Any | Kind::Super(_) => None, Kind::Extends(b) => Some(b), _ => Some(a) };
        let (Some(p), Some(q)) = (bound(self, x), bound(self, y)) else { return ANY };
        let pair = (x.min(y), x.max(y));
        let Err(at) = self.active.binary_search(&pair) else { return ANY };
        if self.active.len() == LUB_DEPTH { return ANY; }
        self.active.insert(at, pair);
        let l = self.lub(p, q);
        self.active.remove(at);
        self.mk(Kind::Extends(l))
    }

    /// Size of the type written out as a tree, against `len()` for the shared form.
    pub fn tree_size(&self, t: Ty) -> u64 {
        1 + match self.kind(t) {
            Kind::Class(_, a) | Kind::And(a) => a.iter().map(|&x| self.tree_size(x)).sum(),
            Kind::Extends(b) | Kind::Super(b) => self.tree_size(*b),
            _ => 0,
        }
    }
}

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Rel { Eq, Lower, Upper }

/// Bounds of the inference variables, plus a log that takes a failed attempt back.
#[derive(Default)]
pub struct Infer { pub bounds: Vec<Vec<(Rel, Ty)>>, log: Vec<Undo> }
enum Undo { NewVar, NewBound(u32) }
#[must_use]
pub struct Snapshot(usize);

impl Infer {
    pub fn fresh(&mut self, t: &mut Types) -> (u32, Ty) {
        let v = self.bounds.len() as u32;
        self.bounds.push(vec![]);
        self.log.push(Undo::NewVar);
        (v, t.mk(Kind::Infer(v)))
    }
    pub fn add(&mut self, v: u32, rel: Rel, t: Ty) {
        if self.bounds[v as usize].contains(&(rel, t)) { return; }
        self.bounds[v as usize].push((rel, t));
        self.log.push(Undo::NewBound(v));
    }
    pub fn snapshot(&self) -> Snapshot { Snapshot(self.log.len()) }
    pub fn rollback(&mut self, s: Snapshot) {
        while self.log.len() > s.0 {
            match self.log.pop().unwrap() {
                Undo::NewVar => { self.bounds.pop(); }
                Undo::NewBound(v) => { self.bounds[v as usize].pop(); }
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const OBJECT: ClassId = 0;
    const COMPARABLE: ClassId = 1;

    /// Object, and Comparable<T>.
    fn world() -> (Types, Ty) {
        let mut t = Types::new();
        let object = t.class(OBJECT, &[]);
        t.classes.push(Class { params: vec![], supers: vec![] });
        t.classes.push(Class { params: vec![(0, object)], supers: vec![object] });
        (t, object)
    }

    #[test]
    fn equal_types_have_equal_ids() {
        let (mut t, object) = world();
        let a = t.class(COMPARABLE, &[object]);
        let n = t.len();
        assert_eq!(a, t.class(COMPARABLE, &[object]));
        assert_eq!(n, t.len());
    }

    #[test]
    fn capture_bound_may_name_the_capture() {
        let (mut t, _) = world();
        let p = t.mk(Kind::Param(1)); // class Self<T extends Comparable<T>>
        let bound = t.class(COMPARABLE, &[p]);
        t.classes.push(Class { params: vec![(1, bound)], supers: vec![] });
        let wild = t.class(2, &[ANY]);
        let (one, two) = (t.capture(wild), t.capture(wild));
        assert_ne!(one, two, "each use captures again");
        let Kind::Class(_, args) = t.kind(one).clone() else { panic!() };
        let upper = t.captures[0].upper;
        assert_eq!(upper, t.class(COMPARABLE, &[args[0]]));
    }

    #[test]
    fn rollback_restores_bounds_and_keeps_types() {
        let (mut t, object) = world();
        let mut i = Infer::default();
        let (a, _) = i.fresh(&mut t);
        i.add(a, Rel::Upper, object);
        let before = i.bounds.clone();
        let s = i.snapshot();
        let (b, bt) = i.fresh(&mut t);
        let list = t.class(COMPARABLE, &[bt]);
        assert!(!t.is_proper(list));
        i.add(a, Rel::Eq, list);
        i.add(b, Rel::Lower, object);
        let inner = i.snapshot();
        i.add(b, Rel::Eq, object);
        i.rollback(inner);
        i.rollback(s);
        assert_eq!(before, i.bounds);
        assert_eq!(list, t.class(COMPARABLE, &[bt]), "interned types survive");
    }

    /// Pairs of classes where class `i` implements `Comparable<class next(i)>`.
    fn ring(t: &mut Types, len: u32, next: impl Fn(u32) -> Option<u32>) -> (Ty, Ty) {
        for side in 0..2 {
            for i in 0..len {
                let supers = next(i).map(|n| { let a = t.class(2 + side * len + n, &[]); t.class(COMPARABLE, &[a]) });
                let object = t.class(OBJECT, &[]);
                t.classes.push(Class { params: vec![], supers: vec![supers.unwrap_or(object)] });
            }
        }
        (t.class(2, &[]), t.class(2 + len, &[]))
    }
    /// Comparable<? extends Comparable<? extends ... last>>
    fn nested(t: &mut Types, levels: u32, last: Ty) -> Ty {
        (0..levels).fold(last, |inner, _| {
            let arg = if inner == ANY { ANY } else { t.mk(Kind::Extends(inner)) };
            t.class(COMPARABLE, &[arg])
        })
    }

    /// The three `var` types javac gives in traces/T6Lub.java.
    #[test]
    fn lub_is_cut_where_javac_cuts_it() {
        let (mut t, _) = world();
        let (a, b) = ring(&mut t, 1, |_| Some(0));
        assert_eq!(t.lub(a, b), nested(&mut t, 2, ANY));
        let (mut t, _) = world();
        let (a, b) = ring(&mut t, 2, |i| Some(1 - i));
        assert_eq!(t.lub(a, b), nested(&mut t, 3, ANY));
        let (mut t, object) = world();
        let (a, b) = ring(&mut t, 6, |i| (i < 5).then_some(i + 1));
        assert_eq!(t.lub(a, b), nested(&mut t, 5, object));
    }

    /// Kennedy and Pierce's two examples (traces/T8Cycle.java, T8Growing.java), and a capture whose
    /// bound names itself: `self.get()` is a Comparable<?>, as in traces/T5Capture.java.
    #[test]
    fn subtype_ends() {
        let (mut t, object) = world(); // N is COMPARABLE here
        let c = t.class(2, &[]);
        let sup = t.mk(Kind::Super(c));
        let n = t.class(COMPARABLE, &[sup]);
        let nn = t.class(COMPARABLE, &[n]);
        t.classes.push(Class { params: vec![], supers: vec![nn] });
        assert_eq!(t.subtype(c, n, &mut vec![]), Err(Cut::Cycle));

        let x = t.mk(Kind::Param(1));
        let (cx, co) = (t.class(3, &[x]), t.class(3, &[object]));
        let ccx = t.class(3, &[cx]);
        let sup = t.mk(Kind::Super(ccx));
        let n = t.class(COMPARABLE, &[sup]);
        let nn = t.class(COMPARABLE, &[n]);
        t.classes.push(Class { params: vec![(1, object)], supers: vec![nn] });
        let sup = t.mk(Kind::Super(co));
        let n = t.class(COMPARABLE, &[sup]);
        assert_eq!(t.subtype(co, n, &mut vec![]), Err(Cut::Depth));

        let p = t.mk(Kind::Param(2));
        let bound = t.class(COMPARABLE, &[p]);
        t.classes.push(Class { params: vec![(2, bound)], supers: vec![object] });
        let wild = t.class(4, &[ANY]);
        let own = t.capture(wild);
        let Kind::Class(_, args) = t.kind(own).clone() else { panic!() };
        let any = t.class(COMPARABLE, &[ANY]);
        assert_eq!(t.subtype(args[0], any, &mut vec![]), Ok(true));
        assert_eq!(t.subtype(own, wild, &mut vec![]), Ok(true));
        assert_eq!(t.subtype(wild, own, &mut vec![]), Ok(false));
    }

    /// class P<T> implements Comparable<P<P<T>>>: no pair ever repeats.
    #[test]
    fn expansive_lub_ends() {
        let (mut t, object) = world();
        for c in [2, 3] {
            let p = t.mk(Kind::Param(c));
            let once = t.class(c, &[p]);
            let twice = t.class(c, &[once]);
            let sup = t.class(COMPARABLE, &[twice]);
            t.classes.push(Class { params: vec![(c, object)], supers: vec![sup] });
        }
        let (a, b) = (t.class(2, &[object]), t.class(3, &[object]));
        t.lub(a, b);
        println!("expansive: {} types", t.len());
        assert!(t.len() < 1000);
    }

    /// The family that makes javac take seconds at N = 7 (Blowup.java, "lub").
    #[test]
    fn blowup_family_stays_small() {
        for n in [4u32, 6, 7, 8, 100] {
            let (mut t, object) = world();
            let (a, b) = (2 + n, 3 + n);
            for i in 0..n { // I<X, W extends I<?, W>>: the bound plays no part in this lub
                t.classes.push(Class { params: vec![(10 + 2 * i, object), (11 + 2 * i, object)], supers: vec![object] });
            }
            let (x, y, z) = (t.mk(Kind::Param(1)), t.mk(Kind::Param(2)), t.mk(Kind::Param(3)));
            let (aw, bw) = (t.class(a, &[ANY]), t.class(b, &[y, ANY]));
            let sa = (0..n).map(|i| t.class(2 + i, &[x, aw])).collect();
            let sb = (0..n).map(|i| t.class(2 + i, &[z, bw])).collect();
            t.classes.push(Class { params: vec![(1, object)], supers: sa });
            t.classes.push(Class { params: vec![(2, object), (3, object)], supers: sb });
            let (integer, string) = (t.class(4 + n, &[]), t.class(5 + n, &[]));
            for _ in 0..2 { t.classes.push(Class { params: vec![], supers: vec![object] }); }
            let (p, q) = (t.class(a, &[string]), t.class(b, &[integer, string]));
            let before = t.len();
            let l = t.lub(p, q);
            println!("N={n}: {} new shared types, {} joins, {} nodes as a tree", t.len() - before, t.lubs.len(), t.tree_size(l));
            assert!(t.lubs.len() < 10);
            // Is the join really above both arguments? No cache here, so this shows the raw growth.
            for side in [p, q] {
                t.steps = 0;
                let caps = t.captures.len();
                let answer = t.subtype(side, l, &mut vec![]);
                println!("    side <: join: {answer:?} after {} steps, {} captures", t.steps, t.captures.len() - caps);
            }
        }
    }
}
