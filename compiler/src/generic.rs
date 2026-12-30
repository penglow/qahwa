//! Types with type arguments, wildcards, type variables and mixed types, and the questions about them:
//! subtypes, captures, common supertypes, casts.
//!
//! Equal types have equal numbers. The bounds of a variable are in a table of their own, so a bound can mention
//! its own variable. Questions about types can go on without an end in Java; ours are counted, and at a limit
//! the whole compilation ends with an error. After that every answer is "yes", so that nothing else is reported.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::infer::{Bound, Mark, Rel};
use crate::lambda::Wait;
use alloc::vec::Vec;

// The kinds of wildcards.
pub const ANY: u8 = 0;
pub const EXTENDS: u8 = 1;
pub const SUPER: u8 = 2;

// Marks of types: they mention a variable; one that stands for a wildcard.
const VARIES: u8 = 1;
const CAPTURED: u8 = 2;
/// Not only classes and arrays without type arguments.
const GENERIC: u8 = 4;
/// They mention a type argument that is not known yet; see `infer.rs`.
const OPEN: u8 = 8;
/// The name of a variable for such an argument.
pub const LEFT_OUT: u32 = NONE - 1;

/// The first index of `x` in `xs`.
pub(crate) fn find_u32(xs: &[u32], x: u32) -> Option<usize> {
    for i in 0..xs.len() {
        if xs[i] == x {
            return Some(i);
        }
    }
    None
}
/// Whether `xs` has `x`.
pub(crate) fn has_u32(xs: &[u32], x: u32) -> bool {
    for i in 0..xs.len() {
        if xs[i] == x {
            return true;
        }
    }
    false
}
/// Whether `xs` has the pair `(a, b)`.
pub(crate) fn has_pair(xs: &[(u32, u32)], a: u32, b: u32) -> bool {
    for i in 0..xs.len() {
        if xs[i].0 == a && xs[i].1 == b {
            return true;
        }
    }
    false
}

/// How many questions can be nested, how many a single one can lead to, and all together.
const NESTED: usize = 100;
const STEPS: u32 = 10_000;
const ALL_STEPS: u32 = 5_000_000;
const TYPES: usize = 1_000_000;

/// A type parameter, or what stands for a wildcard while its type is used.
pub struct TyVar {
    /// `NONE` for a wildcard, `LEFT_OUT` for a type argument that the program leaves out.
    pub name: u32,
    pub ty: Ty,
    /// `T_NULL` if there is none. For a type argument that was left out: the type found for it.
    pub lower: Ty,
    /// For a type argument that was left out: its parameter.
    pub upper: Ty,
    /// Of one that was left out: does the method throw it?
    pub thrown: bool,
}
/// More about each type.
/// Every array is also one of these.
pub const T_SERIALIZABLE: Ty = T_OBJECT + 10;
pub const T_CLONEABLE: Ty = T_OBJECT + 11;

#[derive(Default, Clone, Copy)]
pub struct Info {
    /// The next type at the same place of `Generics::table`.
    next: Ty,
    /// How long it is when written out, and how deep.
    size: u16,
    deep: u8,
    marks: u8,
}
#[derive(Default)]
pub struct Generics {
    pub vars: Vec<TyVar>,
    info: Vec<Info>,
    /// The arguments of all types.
    lists: Vec<Ty>,
    /// The first type at each place, found by what it is made of.
    table: Vec<Ty>,
    /// The questions that are being answered.
    open: Vec<(Ty, Ty)>,
    /// The pairs of arguments that a common supertype is being made of.
    joining: Vec<(Ty, Ty)>,
    /// The variables that are being replaced by what is known without them.
    leaving: Vec<u32>,
    steps: u32,
    all_steps: u32,
    pub stopped: bool,
    /// What is known about type arguments that are left out, and how many of these bounds have been compared.
    pub bounds: Vec<Bound>,
    pub done: usize,
    /// The variables for them that have no type yet.
    pub free: Vec<u32>,
    /// Inside the arguments of a type, where wildcards are not captured.
    pub inner: bool,
    /// The types with wildcards that were compared, and what they became for that.
    pub caught: Vec<(Ty, Ty)>,
    /// Was a raw type taken for one with arguments?
    pub risky: bool,
    /// Does the call whose arguments are being compared leave type arguments out?
    pub leaves_out: bool,
    /// The state before the arguments of the call that is being looked at.
    pub start: Mark,
    /// All methods that the last choice could have meant because they are the same, if there are several.
    pub merged: Vec<u32>,
    /// The lambdas that wait for the types of their parameters.
    pub waits: Vec<Wait>,
    /// Interfaces, and the one method that a lambda of that type stands for.
    pub singles: Vec<(u32, u32)>,
}

impl Generics {
    /// With an entry for each basic type.
    pub fn new() -> Generics {
        Generics {
            info: alloc::vec![Info::default(); T_OBJECT as usize],
            ..Generics::default()
        }
    }
    pub fn open_type(&self, t: Ty) -> bool {
        self.info[t as usize].marks & OPEN != 0
    }
}

impl Checker<'_, '_> {
    // ---- making types ----

    pub fn new_type(&mut self, k: Kind) -> Ty {
        let parts = match &k {
            Kind::Array(t) | Kind::Wild(_, t) => core::slice::from_ref(t),
            Kind::Of(_, list) => self.g.lists.get(*list as usize..).unwrap_or(&[]),
            Kind::Mix(c) => &self.classes[*c as usize].direct,
            _ => &[],
        };
        let mut info = Info { size: 1, ..Info::default() };
        for i in 0..parts.len() {
            let p = self.g.info[parts[i] as usize];
            info.size = info.size.saturating_add(p.size);
            info.deep = info.deep.max(p.deep.saturating_add(1));
            info.marks |= p.marks
        }
        if (info.size > 10_000 || info.deep > 250 || self.types.len() > TYPES) && !matches!(k, Kind::Array(_)) {
            self.stop()
        }
        if let Kind::Var(v) = k {
            info.marks = match self.g.vars.get(v as usize) {
                Some(x) => match x.name {
                    NONE => VARIES | CAPTURED,
                    LEFT_OUT => VARIES | OPEN,
                    _ => VARIES,
                },
                None => VARIES,
            }
        }
        if matches!(k, Kind::Of(..) | Kind::Var(_) | Kind::Mix(_)) {
            info.marks |= GENERIC
        }
        self.types.push(k);
        self.arrays.push(0);
        self.g.info.push(info);
        self.types.len() as Ty - 1
    }
    /// The questions became too many.
    #[cold]
    pub fn stop(&mut self) {
        if !core::mem::replace(&mut self.g.stopped, true) {
            self.error_at(E::TooComplex, self.here);
        }
    }
    /// The type that is `k` with these parts, which is made only once.
    pub fn made(&mut self, k: Kind, parts: &[Ty]) -> Ty {
        if self.g.table.is_empty() {
            self.g.table.resize(1024, 0)
        }
        let first = match k {
            Kind::Of(c, _) => c << 2,
            Kind::Wild(m, t) => t << 2 | 1 + m as u32,
            _ => 0,
        };
        let mut hash = first;
        for i in 0..parts.len() {
            hash = (hash ^ parts[i]).wrapping_mul(0x9E37_79B1).rotate_left(15);
        }
        let place = (hash % self.g.table.len() as u32) as usize;
        let mut t = self.g.table[place];
        while t != 0 {
            let same = match (self.types[t as usize], k) {
                (Kind::Of(a, _), Kind::Of(b, _)) => a == b && self.args(t) == parts,
                (Kind::Mix(a), Kind::Mix(_)) => self.classes[a as usize].direct == parts,
                (a, b) => a == b,
            };
            if same {
                return t;
            }
            t = self.g.info[t as usize].next
        }
        let k = match k {
            Kind::Of(c, _) => {
                let at = self.g.lists.len() as u32;
                self.g.lists.extend_from_slice(parts);
                Kind::Of(c, at)
            }
            Kind::Mix(_) => Kind::Mix(self.mixed_class(parts)),
            k => k,
        };
        let t = self.new_type(k);
        if let Kind::Mix(c) = k {
            self.classes[c as usize].ty = t
        }
        self.g.info[t as usize].next = core::mem::replace(&mut self.g.table[place], t);
        t
    }
    /// A class with type arguments: its own, then those of the classes around it.
    pub fn generic(&mut self, class: u32, args: &[Ty]) -> Ty {
        if args.is_empty() {
            return self.classes[class as usize].ty;
        }
        if has_u32(&args, ERR) {
            return ERR;
        }
        let mut changed = false;
        let mut v: Vec<Ty> = Vec::new();
        for i in 0..args.len() {
            let a = args[i];
            // Above `Object`, or above what the parameter may be at most, there is nothing else.
            if let Kind::Wild(SUPER, of) = self.types[a as usize]
                && self.classes[class as usize].params.get(i).is_some_and(|v| self.g.vars[*v as usize].upper == of)
            {
                if !changed {
                    changed = true;
                    v.extend_from_slice(args)
                }
                v[i] = of
            }
        }
        self.made(Kind::Of(class, 0), if changed { &v } else { args })
    }
    pub fn wild(&mut self, mode: u8, of: Ty) -> Ty {
        // A wildcard in the place of a variable inside a wildcard.
        let (mode, of) = match self.types[of as usize] {
            Kind::Wild(EXTENDS, of) if mode == EXTENDS => (EXTENDS, of),
            Kind::Wild(SUPER, of) if mode == SUPER => (SUPER, of),
            // Everything is above this, but nothing is known to be the same.
            Kind::Wild(..) if mode == SUPER => (SUPER, T_NULL),
            Kind::Wild(..) => (ANY, T_OBJECT),
            _ => (mode, of),
        };
        if of == ERR { ERR } else { self.made(Kind::Wild(mode, of), &[]) }
    }
    pub fn array_of(&mut self, of: Ty) -> Ty {
        if of == ERR {
            return ERR;
        }
        if self.arrays[of as usize] == 0 {
            let id = self.new_type(Kind::Array(of));
            self.arrays[of as usize] = id
        }
        self.arrays[of as usize]
    }
    /// What is all of these types at once. A class goes first.
    pub fn mix(&mut self, parts: &[Ty]) -> Ty {
        let mut all: Vec<Ty> = Vec::new();
        for i in 0..parts.len() {
            let p = &parts[i];
            let inner = if let Kind::Mix(c) = self.types[*p as usize] {
                &self.classes[c as usize].direct
            } else {
                core::slice::from_ref(p)
            };
            for j in 0..inner.len() {
                let q = inner[j];
                if !has_u32(&all, q) && (q != T_OBJECT || parts.len() == 1) {
                    all.push(q)
                }
            }
        }
        match all[..] {
            [] => T_OBJECT,
            [one] => one,
            _ => self.made(Kind::Mix(0), &all),
        }
    }
    /// A class that has the members of all these types.
    fn mixed_class(&mut self, parts: &[Ty]) -> u32 {
        let mut classes: Vec<u32> = Vec::with_capacity(parts.len());
        for i in 0..parts.len() {
            classes.push(self.base(parts[i]))
        }
        let sup = if self.has(classes[0], FACE) { OBJECT } else { classes.remove(0) };
        let id = self.classes.len() as u32;
        self.classes.push(Class {
            flags: PUB | ABS,
            library: true,
            file: self.library,
            sup,
            interfaces: classes,
            direct: parts.to_vec(),
            state: 2,
            checked: true,
            ..Class::default()
        });
        self.above.push(Vec::new());
        self.above[id as usize] = self.all_above(id);
        self.classes[id as usize].rank = self.rank(id);
        self.set_supers(id);
        id
    }
    /// A new variable. One without a name stands for a wildcard.
    pub fn new_var(&mut self, name: u32) -> u32 {
        let v = self.g.vars.len() as u32;
        self.g.vars.push(TyVar {
            name,
            ty: ERR,
            lower: T_NULL,
            upper: T_OBJECT,
            thrown: false,
        });
        self.g.vars[v as usize].ty = self.new_type(Kind::Var(v));
        v
    }

    // ---- parts of types ----

    pub fn args(&self, t: Ty) -> &[Ty] {
        match self.types[t as usize] {
            Kind::Of(c, at) => &self.g.lists[at as usize..][..self.classes[c as usize].params.len()],
            _ => &[],
        }
    }
    /// The class whose members a value of this type has, or `NONE` for a basic type. An array has those of `Object`.
    pub fn base(&self, t: Ty) -> u32 {
        match self.types.get(t as usize) {
            Some(Kind::Class(c) | Kind::Of(c, _) | Kind::Mix(c)) => *c,
            Some(Kind::Array(_)) => OBJECT,
            Some(Kind::Var(v)) => self.base(self.g.vars[*v as usize].upper),
            _ => NONE,
        }
    }
    /// Does it have a generic class above it twice, with different arguments? A raw type has none.
    pub fn torn(&self, t: Ty) -> bool {
        let t = self.end_of(t);
        (self.base(t) as usize) < self.classes.len() && self.classes[self.base(t) as usize].torn && !self.is_raw(t)
    }
    /// Does this type change when it is erased?
    pub fn is_generic(&self, t: Ty) -> bool {
        self.g.info[t as usize].marks & GENERIC != 0
    }
    /// A generic class without its arguments.
    pub fn is_raw(&self, t: Ty) -> bool {
        matches!(self.types[t as usize], Kind::Class(c) if !self.classes[c as usize].params.is_empty())
    }
    /// The type of `this` in a class.
    pub fn this_type(&mut self, class: u32) -> Ty {
        let params = self.classes[class as usize].params.clone();
        let mut args = Vec::with_capacity(params.len());
        for i in 0..params.len() {
            args.push(self.g.vars[params[i] as usize].ty)
        }
        self.generic(class, &args)
    }
    /// The type that is left at run time.
    pub fn erased(&mut self, t: Ty) -> Ty {
        if (t as usize) >= self.g.info.len() || self.g.info[t as usize].marks & GENERIC == 0 {
            return t;
        }
        match self.types.get(t as usize) {
            Some(Kind::Of(c, _)) => self.classes[*c as usize].ty,
            Some(Kind::Var(v)) => self.erased(self.g.vars[*v as usize].upper),
            Some(Kind::Mix(c)) => self.erased(self.classes[*c as usize].direct[0]),
            Some(Kind::Array(of)) => {
                let of = self.erased(*of);
                self.array_of(of)
            }
            _ => t,
        }
    }
    /// Puts types in the place of variables.
    pub fn subst(&mut self, t: Ty, from: &[u32], to: &[Ty]) -> Ty {
        if t == T_MIXED || from.is_empty() || self.g.info[t as usize].marks & VARIES == 0 {
            return t;
        }
        match self.types[t as usize] {
            Kind::Var(v) => find_u32(from, v).map_or(t, |i| to[i]),
            Kind::Array(of) => {
                let of = self.subst(of, from, to);
                self.array_of(of)
            }
            Kind::Wild(mode, of) => {
                let of = self.subst(of, from, to);
                self.wild(mode, of)
            }
            Kind::Of(c, _) => {
                let args = self.each(self.args(t).to_vec(), from, to);
                self.generic(c, &args)
            }
            Kind::Mix(c) => {
                let parts = self.each(self.classes[c as usize].direct.clone(), from, to);
                self.mix(&parts)
            }
            _ => t,
        }
    }
    fn each(&mut self, mut all: Vec<Ty>, from: &[u32], to: &[Ty]) -> Vec<Ty> {
        for i in 0..all.len() {
            let t = &mut all[i];
            *t = self.subst(*t, from, to)
        }
        all
    }
    /// Fills in, for each class above this one, its type in terms of the parameters of this one.
    pub fn set_supers(&mut self, class: u32) {
        let own = self.this_type(class);
        let mut supers = alloc::vec![own; self.above[class as usize].len()];
        for i in 1..supers.len() {
            let c = self.above[class as usize][i];
            let mut t = self.classes[c as usize].ty;
            if !self.classes[c as usize].params.is_empty() {
                let mut found = false;
                for j in 0..self.classes[class as usize].direct.len() {
                    let s = self.super_type(self.classes[class as usize].direct[j], c);
                    if s != ERR && !found {
                        (t, found) = (s, true)
                    } else if s != ERR && !self.same(s, t) {
                        self.classes[class as usize].torn = true
                    }
                }
            }
            supers[i] = t
        }
        self.classes[class as usize].supers = supers
    }
    /// The type of class `class` that `t` is or has above it, or `ERR`.
    pub fn super_type(&mut self, t: Ty, class: u32) -> Ty {
        let c = self.base(t);
        if c == NONE {
            return ERR;
        }
        let Some(at) = find_u32(&self.above[c as usize], class) else {
            return ERR;
        };
        if core::mem::take(&mut self.classes[c as usize].unset) {
            self.set_supers(c)
        }
        match self.types[t as usize] {
            Kind::Var(v) => self.super_type(self.g.vars[v as usize].upper, class),
            _ if self.is_raw(t) => self.classes[class as usize].ty,
            _ => {
                let s = if at < self.classes[c as usize].supers.len() {
                    self.classes[c as usize].supers[at]
                } else {
                    self.classes[class as usize].ty
                };
                let args = self.args(t).to_vec();
                let params = if args.is_empty() { Vec::new() } else { self.classes[c as usize].params.clone() };
                self.subst(s, &params, &args)
            }
        }
    }
    /// The type `t` of a member that the class `owner` declares, seen through a value of type `site`.
    pub fn seen(&mut self, t: Ty, owner: u32, site: Ty) -> Ty {
        if self.classes[owner as usize].params.is_empty() {
            return t;
        }
        // The bound of a type variable can still have wildcards.
        let s = self.super_type(site, owner);
        let s = self.capture(s);
        if self.is_raw(s) {
            return self.erased(t);
        }
        let args = self.args(s).to_vec();
        let params = if args.is_empty() {
            Vec::new()
        } else {
            self.classes[owner as usize].params.clone()
        };
        self.subst(t, &params, &args)
    }

    // ---- wildcards ----

    /// Gives every wildcard among the arguments a variable of its own.
    pub fn capture(&mut self, t: Ty) -> Ty {
        let args = self.args(t).to_vec();
        let mut wild: Vec<Option<(u8, Ty)>> = Vec::with_capacity(args.len());
        let mut any = false;
        for i in 0..args.len() {
            let w = if let Kind::Wild(m, of) = self.types[args[i] as usize] {
                any = true;
                Some((m, of))
            } else {
                None
            };
            wild.push(w)
        }
        if !any {
            return t;
        }
        let class = self.base(t);
        let params = self.classes[class as usize].params.clone();
        let mut new = args;
        for i in 0..new.len() {
            if wild[i].is_some() {
                let v = self.new_var(NONE);
                new[i] = self.g.vars[v as usize].ty
            }
        }
        for i in 0..new.len() {
            let (Some((mode, of)), Kind::Var(v)) = (wild[i], self.types[new[i] as usize]) else {
                continue;
            };
            let bound = self.subst(self.g.vars[params[i] as usize].upper, &params, &new);
            let upper = if mode == EXTENDS { self.both(of, bound) } else { bound };
            if mode == SUPER && !self.is_open(of) && self.same(upper, of) {
                new[i] = of
            }
            let var = &mut self.g.vars[v as usize];
            var.upper = upper;
            if mode == SUPER {
                var.lower = of
            }
        }
        self.generic(class, &new)
    }
    /// The type of values that are both. Of two types with the same class the one from `a` counts. `ERR` for two
    /// classes or type variables where neither is above the other: `javac` accepts no value of both.
    pub fn both(&mut self, a: Ty, b: Ty) -> Ty {
        if self.subtype(a, b) {
            return a;
        }
        if self.subtype(b, a) {
            return b;
        }
        let parts = |c: &Self, t: Ty| {
            if let Kind::Mix(m) = c.types[t as usize] {
                c.classes[m as usize].direct.clone()
            } else {
                alloc::vec![t]
            }
        };
        let mut all = parts(self, a);
        let right = parts(self, b);
        for i in 0..right.len() {
            let p = right[i];
            let class = self.base(p);
            let mut push = matches!(self.types[p as usize], Kind::Var(_));
            if !push {
                push = true;
                for i in 0..all.len() {
                    let q = all[i];
                    if has_u32(&self.above[self.base(q) as usize], class) {
                        push = false;
                        break;
                    }
                }
            }
            if push {
                all.push(p)
            }
        }
        let every = all.clone();
        let mut kept = 0;
        for i in 0..all.len() {
            let p = all[i];
            let mut drop = false;
            for j in 0..every.len() {
                let q = every[j];
                if q != p && self.subtype(q, p) {
                    drop = true;
                    break;
                }
            }
            if !drop {
                all[kept] = p;
                kept += 1;
            }
        }
        all.truncate(kept);
        // No array is also an interface.
        if all.len() > 1 {
            for i in 0..all.len() {
                if self.element(all[i]) != ERR {
                    return ERR;
                }
            }
        }
        let mut many = 0;
        for i in 0..all.len() {
            let p = all[i];
            if matches!(self.types[p as usize], Kind::Var(_)) || !self.has(self.base(p), FACE) {
                many += 1;
                if many > 1 {
                    break;
                }
            }
        }
        if many > 1 {
            // What is below a wildcard takes its place.
            let mut lower: Vec<Ty> = Vec::with_capacity(all.len());
            for i in 0..all.len() {
                let t = self.lowest(all[i]);
                lower.push(if t == T_NULL { ERR } else { t })
            }
            if lower == all || has_u32(&lower, ERR) {
                return ERR;
            }
            let mut t = T_OBJECT;
            for i in 0..lower.len() {
                if t == ERR {
                    break;
                }
                t = self.both(t, lower[i]);
            }
            return t;
        }
        let all = self.in_order(&all);
        self.mix(&all)
    }
    /// These types in the order of `javac`: a class first, then those with the longest way up, then by name.
    fn in_order(&self, all: &[Ty]) -> Vec<Ty> {
        let place = |t: Ty| {
            let c = self.base(t);
            let x = &self.classes[c as usize];
            (self.has(c, FACE), u32::MAX - x.rank, self.p.names.get(x.package), self.p.names.get(x.name))
        };
        let mut sorted: Vec<Ty> = Vec::new();
        for i in 0..all.len() {
            let t = all[i];
            let mut at = sorted.len();
            for j in 0..sorted.len() {
                if place(sorted[j]) > place(t) {
                    at = j;
                    break;
                }
            }
            sorted.insert(at, t)
        }
        sorted
    }
    /// The type below a variable made for a wildcard, or `t` itself.
    pub fn lowest(&self, t: Ty) -> Ty {
        match self.types[t as usize] {
            Kind::Var(v) if self.g.info[t as usize].marks & CAPTURED != 0 => self.g.vars[v as usize].lower,
            _ => t,
        }
    }
    /// The type above a variable made for a wildcard, or `t` itself.
    pub fn highest(&self, t: Ty) -> Ty {
        match self.types[t as usize] {
            Kind::Var(v) if self.g.info[t as usize].marks & CAPTURED != 0 => self.highest(self.g.vars[v as usize].upper),
            _ => t,
        }
    }
    /// The most special type above `t` that does not mention a variable made for a wildcard.
    pub fn upward(&mut self, t: Ty) -> Ty {
        if t == T_MIXED || self.g.info[t as usize].marks & CAPTURED == 0 {
            return t;
        }
        match self.types[t as usize] {
            Kind::Var(v) => {
                self.g.leaving.push(v);
                let u = self.upward(self.g.vars[v as usize].upper);
                self.g.leaving.pop();
                u
            }
            Kind::Array(of) => {
                let of = self.upward(of);
                self.array_of(of)
            }
            Kind::Mix(c) => {
                let direct = self.classes[c as usize].direct.clone();
                let mut parts = Vec::with_capacity(direct.len());
                for i in 0..direct.len() {
                    parts.push(self.upward(direct[i]))
                }
                self.mix(&parts)
            }
            Kind::Of(c, _) => {
                let mut args = self.args(t).to_vec();
                for i in 0..args.len() {
                    let a = args[i];
                    if self.g.info[a as usize].marks & CAPTURED != 0 {
                        args[i] = self.argument_above(a, c, i)
                    }
                }
                self.generic(c, &args)
            }
            _ => t,
        }
    }
    /// The type with wildcards again where it has variables made for them; or only with those that were `?`.
    pub fn uncaptured(&mut self, t: Ty, all: bool) -> Ty {
        if t == T_MIXED || self.g.info[t as usize].marks & CAPTURED == 0 {
            return t;
        }
        match self.types[t as usize] {
            Kind::Array(of) => {
                let of = self.uncaptured(of, all);
                self.array_of(of)
            }
            Kind::Of(c, _) => {
                let mut args = self.args(t).to_vec();
                for i in 0..args.len() {
                    let a = args[i];
                    args[i] = match self.types[a as usize] {
                        Kind::Var(v) if self.g.info[a as usize].marks & CAPTURED != 0 => {
                            let v = &self.g.vars[v as usize];
                            if all || v.upper == T_OBJECT && v.lower == T_NULL {
                                self.argument_above(a, c, i)
                            } else {
                                a
                            }
                        }
                        _ => self.uncaptured(a, all),
                    }
                }
                self.generic(c, &args)
            }
            Kind::Mix(_) => self.upward(t),
            Kind::Wild(mode, of) if all => {
                let of = match self.types[of as usize] {
                    Kind::Var(v) if mode == EXTENDS => self.g.vars[v as usize].upper,
                    Kind::Var(v) => self.g.vars[v as usize].lower,
                    _ => of,
                };
                let of = self.uncaptured(of, all);
                self.wild(mode, of)
            }
            _ => t,
        }
    }
    /// `javac` does not cast `A<A<T>>`, where `T` stands for a wildcard, to the type with that wildcard, `from`,
    /// only to those near it. A `?` is an exception.
    pub fn known_apart(&mut self, t: Ty, from: Ty, to: Ty) -> bool {
        let (Kind::Of(..), Kind::Of(c, _)) = (self.types[t as usize], self.types[to as usize]) else {
            return false;
        };
        let below = has_u32(&self.above[self.base(t) as usize], c);
        let c = if below { c } else { self.base(t) };
        if from == t || !has_u32(&self.above[self.base(to) as usize], c) {
            return false;
        }
        let plain = self.uncaptured(t, false);
        let t = self.super_type(t, c);
        let t = self.args(t).to_vec();
        let from = self.super_type(from, c);
        let from = self.args(from).to_vec();
        let to = self.super_type(to, c);
        let to = self.args(to).to_vec();
        let plain = self.super_type(plain, c);
        let plain = self.args(plain).to_vec();
        let count = to.len().min(t.len());
        for i in 0..count {
            if to[i] == from[i] && to[i] != plain[i] && !matches!(self.types[t[i] as usize], Kind::Var(_)) {
                return true;
            }
        }
        false
    }
    /// The wildcard that stands for the argument `a`, which mentions a captured one, of parameter `i`.
    fn argument_above(&mut self, a: Ty, class: u32, i: usize) -> Ty {
        let any = self.wild(ANY, T_OBJECT);
        let (mode, of) = match self.types[a as usize] {
            Kind::Wild(mode, of) => (mode, of),
            _ => (EXTENDS, a),
        };
        if matches!(self.types[of as usize], Kind::Var(v) if has_u32(&self.g.leaving, v)) {
            return any;
        }
        if mode == SUPER {
            return match self.downward(of) {
                ERR => any,
                l => self.wild(SUPER, l),
            };
        }
        let up = self.upward(of);
        if of != a {
            return self.wild(EXTENDS, up);
        }
        let v = self.classes[class as usize].params[i];
        let bound = self.g.vars[v as usize].upper;
        let own = self.g.info[bound as usize].marks & VARIES != 0;
        if up != T_OBJECT && (own || !self.subtype(bound, up)) {
            return self.wild(EXTENDS, up);
        }
        match self.downward(a) {
            ERR => any,
            l => self.wild(SUPER, l),
        }
    }
    /// The most general type below `t` that does not mention a captured wildcard, or `ERR` if there is none.
    fn downward(&mut self, t: Ty) -> Ty {
        if self.g.info[t as usize].marks & CAPTURED == 0 {
            return t;
        }
        match self.types[t as usize] {
            Kind::Var(v) if self.g.vars[v as usize].lower != T_NULL && !has_u32(&self.g.leaving, v) => {
                self.g.leaving.push(v);
                let of = self.downward(self.g.vars[v as usize].lower);
                self.g.leaving.pop();
                of
            }
            Kind::Array(of) => {
                let of = self.downward(of);
                self.array_of(of)
            }
            _ => ERR,
        }
    }

    // ---- subtypes ----

    /// The same as `subtype`, for types without type arguments and variables.
    pub fn is_a(&self, a: Ty, b: Ty) -> bool {
        if a == b || a <= T_NULL || b <= T_NULL {
            return a == b || a == ERR || b == ERR || a == T_NULL && b > T_NULL;
        }
        match (self.types[a as usize], self.types[b as usize]) {
            (_, Kind::Class(OBJECT)) => true,
            (Kind::Array(_), _) if b == T_SERIALIZABLE || b == T_CLONEABLE => true,
            (Kind::Class(a), Kind::Class(b)) => has_u32(&self.above[a as usize], b),
            (Kind::Array(a), Kind::Array(b)) => self.is_a(a, b),
            _ => false,
        }
    }

    /// Counts a question. Is there still an answer to look for?
    fn step(&mut self) -> bool {
        if self.g.open.is_empty() && self.g.joining.is_empty() {
            self.g.steps = 0
        }
        self.g.steps += 1;
        self.g.all_steps += 1;
        if self.g.steps > STEPS || self.g.all_steps > ALL_STEPS || self.g.open.len() >= NESTED {
            self.stop()
        }
        !self.g.stopped
    }
    /// Is every value of the reference type `a` also one of `b`?
    pub fn subtype(&mut self, a: Ty, b: Ty) -> bool {
        if a == b || a <= T_NULL || b <= T_NULL {
            return a == b || a == ERR || b == ERR || a == T_NULL && b > T_NULL;
        }
        if a == T_MIXED || b == T_MIXED {
            return false;
        }
        if let Some(v) = self.open_var(a) {
            return self.bound(v, Rel::Above, b);
        }
        if let Some(v) = self.open_var(b) {
            return self.bound(v, Rel::Below, a);
        }
        match (self.types[a as usize], self.types[b as usize]) {
            (_, Kind::Class(OBJECT)) => true,
            (Kind::Array(_), _) if b == T_SERIALIZABLE || b == T_CLONEABLE => true,
            (Kind::Class(a), Kind::Class(b)) => has_u32(&self.above[a as usize], b),
            (Kind::Array(a), Kind::Array(b)) => self.subtype(a, b),
            // A question that needs its own answer has none.
            _ if has_pair(&self.g.open, a, b) => false,
            _ => {
                if !self.step() {
                    return true;
                }
                self.g.open.push((a, b));
                let yes = self.below(a, b);
                self.g.open.pop();
                yes
            }
        }
    }
    /// `subtype` where another answer comes next if this one is no.
    pub fn attempt(&mut self, a: Ty, b: Ty) -> bool {
        let m = self.mark();
        let yes = self.subtype(a, b);
        if !yes {
            self.forget(m)
        }
        yes
    }
    /// `subtype` for an argument or the bound of a variable: while type arguments are looked for, their wildcards
    /// stand for no types of their own.
    fn inner_subtype(&mut self, a: Ty, b: Ty) -> bool {
        let inner = self.is_open(b);
        let before = core::mem::replace(&mut self.g.inner, inner);
        let yes = self.subtype(a, b);
        self.g.inner = before;
        yes
    }
    fn below(&mut self, a: Ty, b: Ty) -> bool {
        match self.types[b as usize] {
            Kind::Mix(c) => {
                let direct = self.classes[c as usize].direct.clone();
                for i in 0..direct.len() {
                    if !self.subtype(a, direct[i]) {
                        return false;
                    }
                }
                return true;
            }
            Kind::Var(v) => {
                let lower = self.g.vars[v as usize].lower;
                if lower != T_NULL {
                    if let Kind::Mix(c) = self.types[a as usize] {
                        // `javac` does not look at what is below the wildcard here.
                        return has_u32(&self.classes[c as usize].direct, b);
                    }
                    return self.subtype(a, lower);
                }
            }
            _ => {}
        }
        match (self.types[a as usize], self.types[b as usize]) {
            (Kind::Var(v), _) => self.inner_subtype(self.g.vars[v as usize].upper, b),
            (Kind::Mix(c), _) => {
                let direct = self.classes[c as usize].direct.clone();
                for i in 0..direct.len() {
                    if self.attempt(direct[i], b) {
                        return true;
                    }
                }
                false
            }
            (Kind::Class(a) | Kind::Of(a, _), Kind::Class(b)) => has_u32(&self.above[a as usize], b),
            (Kind::Class(x) | Kind::Of(x, _), Kind::Of(c, _)) if has_u32(&self.above[x as usize], c) => {
                // Inside another type. The type of a whole expression is captured instead.
                let a = if x == c && self.is_open(a) && self.g.open.len() > 1 {
                    let count = self.args(a).len();
                    let mut args = Vec::with_capacity(count);
                    for i in 0..count {
                        args.push(self.at_most(c, i, self.args(a)[i], self.args(b)[i]))
                    }
                    self.generic(c, &args)
                } else {
                    a
                };
                let a = if self.g.inner { a } else { self.capture(a) };
                let s = self.super_type(a, c);
                !self.is_raw(s) && self.all_within(s, b)
            }
            _ => false,
        }
    }
    /// Are the arguments of `a` within those of `b`, of the same class?
    fn all_within(&mut self, a: Ty, b: Ty) -> bool {
        let (a, b) = (self.args(a).to_vec(), self.args(b).to_vec());
        let count = a.len().min(b.len());
        for i in 0..count {
            if !self.within(a[i], b[i]) {
                return false;
            }
        }
        true
    }
    /// Does the argument `b` stand for everything that `a` can stand for?
    fn within(&mut self, a: Ty, b: Ty) -> bool {
        match (self.types[a as usize], self.types[b as usize]) {
            _ if a == b => true,
            (_, Kind::Wild(ANY, _)) => true,
            (Kind::Wild(EXTENDS, a), Kind::Wild(EXTENDS, b)) => self.subtype(a, b),
            (Kind::Wild(..), Kind::Wild(EXTENDS, b)) => self.subtype(T_OBJECT, b),
            (Kind::Wild(SUPER, a), Kind::Wild(SUPER, b)) => self.subtype(b, a),
            (Kind::Wild(..), _) => false,
            (_, Kind::Wild(EXTENDS, b)) => self.inner_subtype(a, b),
            (_, Kind::Wild(_, b)) => self.subtype(b, a),
            _ => self.same(a, b),
        }
    }
    /// The argument `a` of parameter `i`, which must be the same as `b`. Above the most that the parameter may be is
    /// nothing else, so `? super T` can be that only if `T` is.
    fn at_most(&self, class: u32, i: usize, a: Ty, b: Ty) -> Ty {
        match self.types[a as usize] {
            Kind::Wild(SUPER, of) if self.is_open(of) && self.classes[class as usize].params.get(i).is_some_and(|v| self.g.vars[*v as usize].upper == b) => of,
            _ => a,
        }
    }
    /// Do two types mean the same? `A<?>` and `A<? extends Object>` do, for example.
    pub fn same(&mut self, a: Ty, b: Ty) -> bool {
        if a != b && a > T_NULL && b > T_NULL {
            if let Some(v) = self.open_var(a) {
                return self.bound(v, Rel::Same, b);
            }
            if let Some(v) = self.open_var(b) {
                return self.bound(v, Rel::Same, a);
            }
        }
        match (self.types[a as usize], self.types[b as usize]) {
            _ if a == b => true,
            (Kind::Of(c, _), Kind::Of(d, _)) if c == d => {
                if !self.step() {
                    return true;
                }
                let (a, b) = (self.args(a).to_vec(), self.args(b).to_vec());
                let count = a.len().min(b.len());
                for i in 0..count {
                    let (a, b) = (self.at_most(c, i, a[i], b[i]), self.at_most(c, i, b[i], a[i]));
                    // Two wildcards of one kind are first asked for the same bound.
                    let alike = match (self.types[a as usize], self.types[b as usize]) {
                        (Kind::Wild(m, x), Kind::Wild(n, y)) => m == n && (self.is_open(x) || self.is_open(y)) && self.same(x, y),
                        _ => false,
                    };
                    if !(alike || self.within(a, b) && self.within(b, a)) {
                        return false;
                    }
                }
                true
            }
            (Kind::Array(a), Kind::Array(b)) => self.same(a, b),
            (Kind::Mix(_), Kind::Mix(_)) => self.subtype(a, b) && self.subtype(b, a),
            _ => false,
        }
    }
    /// Is `a` a raw type, or an array of one, where `b` is the same class or one above it with arguments? Java
    /// allows that with a warning.
    pub fn unchecked(&mut self, a: Ty, b: Ty) -> bool {
        if a <= T_NULL || b <= T_NULL || a == T_MIXED || b == T_MIXED || self.open_var(a).is_some() {
            return false;
        }
        match (self.types[a as usize], self.types[b as usize]) {
            (Kind::Array(a), Kind::Array(b)) => self.unchecked(a, b),
            (_, Kind::Of(c, _)) => {
                let s = self.super_type(a, c);
                s != ERR && self.is_raw(s)
            }
            _ => false,
        }
    }

    /// Can the program check at run time that an object has this type?
    pub fn reifiable(&self, t: Ty) -> bool {
        match self.types[t as usize] {
            Kind::Array(of) => self.reifiable(of),
            Kind::Var(_) | Kind::Mix(_) => false,
            Kind::Of(..) => {
                let args = self.args(t);
                for i in 0..args.len() {
                    if !matches!(self.types[args[i] as usize], Kind::Wild(ANY, _) | Kind::Wild(EXTENDS, T_OBJECT)) {
                        return false;
                    }
                }
                true
            }
            _ => true,
        }
    }
    /// Is every value of type `a` that has the class of `b` also of type `b`?
    pub fn safe(&mut self, a: Ty, b: Ty) -> bool {
        if self.subtype(a, b) {
            return true;
        }
        match (self.types[a as usize], self.types[b as usize]) {
            (Kind::Array(a), Kind::Array(b)) => self.safe(a, b),
            (Kind::Var(v), _) => self.safe(self.g.vars[v as usize].upper, b),
            (Kind::Class(x) | Kind::Of(x, _), Kind::Of(c, _)) if !has_u32(&self.above[x as usize], c) && !has_u32(&self.above[c as usize], x) => {
                // What both have above them counts, if there is something.
                let mut shared = self.above[c as usize].clone();
                let mut kept = 0;
                for i in 0..shared.len() {
                    let s = shared[i];
                    if s != OBJECT && has_u32(&self.above[x as usize], s) {
                        shared[kept] = s;
                        kept += 1;
                    }
                }
                shared.truncate(kept);
                if shared.is_empty() {
                    false
                } else {
                    let mut ok = true;
                    for i in 0..shared.len() {
                        let s = shared[i];
                        let (p, q) = (self.super_type(a, s), self.super_type(b, s));
                        if !self.all_within(p, q) {
                            ok = false;
                            break;
                        }
                    }
                    ok
                }
            }
            (Kind::Of(x, _), Kind::Of(c, _)) => {
                // What the arguments of `a` say about those of the other class.
                let own = self.this_type(c);
                let above = self.super_type(own, x);
                let mut known = self.args(own).to_vec();
                if !self.match_args(own, above, a, &mut known) {
                    return false;
                }
                let wanted = self.args(b).to_vec();
                for i in 0..known.len().min(wanted.len()) {
                    if !self.within(known[i], wanted[i]) {
                        return false;
                    }
                }
                true
            }
            _ => false,
        }
    }
    /// Matches the arguments of `above` (a supertype of `own`) against `to`, updating `out` with each parameter
    /// of `own` that is determined. Returns false if they cannot match.
    pub fn match_args(&mut self, own: Ty, above: Ty, to: Ty, out: &mut [Ty]) -> bool {
        let (from, to) = (self.args(above).to_vec(), self.args(to).to_vec());
        if from.len() != to.len() || out.is_empty() {
            return true;
        }
        let m = self.mark();
        let (mut old, mut new) = (Vec::with_capacity(out.len()), Vec::with_capacity(out.len()));
        for i in 0..out.len() {
            if let Kind::Var(v) = self.types[self.args(own)[i] as usize] {
                let w = self.new_var(LEFT_OUT);
                old.push(v);
                new.push(self.g.vars[w as usize].ty);
            }
        }
        let mut ok = true;
        for i in 0..from.len() {
            let f = self.subst(from[i], &old, &new);
            if !self.same(f, to[i]) {
                ok = false;
                break;
            }
        }
        let ok = ok && self.consistent();
        if ok {
            for i in 0..new.len() {
                if let Some(w) = self.open_var(new[i])
                    && let Some(t) = self.found(w)
                {
                    out[i] = t;
                }
            }
        }
        self.forget(m);
        ok
    }
    /// The first argument of a type that is not within the bound of its parameter, or an earlier equal one.
    pub fn out_of_bounds(&mut self, t: Ty) -> Option<usize> {
        let Kind::Of(c, _) = self.types.get(t as usize)? else { return None };
        let own = self.classes[*c as usize].own;
        let (params, args) = (self.classes[*c as usize].params.clone(), self.args(t).to_vec());
        for i in 0..own {
            let bound = self.subst(self.g.vars[params[i] as usize].upper, &params, &args);
            let below = match self.types[bound as usize] {
                Kind::Wild(SUPER, of) => of,
                _ => bound,
            };
            let a = args[i];
            if bound == ERR {
                continue;
            }
            let fits = match self.types[a as usize] {
                Kind::Wild(ANY, _) => true,
                // For `<T, U extends T>` the bound of the second can be the wildcard of the first.
                Kind::Wild(EXTENDS, of) if let Kind::Wild(mode, by) = self.types[bound as usize] => {
                    let by = if mode == ANY { self.end_of(self.g.vars[params[i] as usize].upper) } else { by };
                    let class = |c: &Self, t: Ty| c.base(t) != NONE && c.has(c.base(t), FACE);
                    self.subtype(by, of) || mode == SUPER && self.subtype(of, by) || class(self, of) && (mode == SUPER || self.castable(by, of))
                }
                Kind::Wild(EXTENDS, of) => self.castable(bound, of) && self.both(of, bound) != ERR,
                Kind::Wild(_, of) => self.may_be_below(of, below),
                _ => self.subtype(a, below),
            };
            if !fits {
                return Some(i);
            }
        }
        None
    }

    // ---- common supertypes ----

    /// The most special type above all of these. It can be one that Java has no name for.
    pub fn common_type(&mut self, parts: &[Ty]) -> Ty {
        let mut all: Vec<Ty> = Vec::new();
        for i in 0..parts.len() {
            let p = parts[i];
            if p == T_NULL {
                continue;
            }
            if p == ERR {
                return ERR;
            }
            if !has_u32(&all, p) {
                all.push(p)
            }
        }
        let Some(&first) = all.first() else { return T_NULL };
        if all.len() == 1 || !self.step() {
            return first;
        }
        // A type variable, if the others are variables below it. What a wildcard is above of does not count.
        for i in 0..all.len() {
            let end = self.end_of(all[i]);
            if end == ERR {
                return ERR;
            }
            if matches!(self.types[end as usize], Kind::Array(_)) {
                all[i] = end
            }
        }
        let up = |c: &Self, mut t: Ty, to: Ty| {
            while let Kind::Var(v) = c.types[t as usize]
                && t != to
            {
                t = c.g.vars[v as usize].upper
            }
            t == to
        };
        let mut p = all[0];
        while let Kind::Var(v) = self.types[p as usize] {
            let mut ok = true;
            for i in 0..all.len() {
                if !up(self, all[i], p) {
                    ok = false;
                    break;
                }
            }
            if ok {
                return p;
            }
            p = self.g.vars[v as usize].upper
        }
        let mut inner: Vec<Ty> = Vec::new();
        for i in 0..all.len() {
            if let Kind::Array(of) = self.types[all[i] as usize] {
                inner.push(of)
            }
        }
        if inner.len() == all.len() {
            let mut ok = true;
            for i in 0..inner.len() {
                if inner[i] <= T_NULL {
                    ok = false;
                    break;
                }
            }
            if ok {
                let of = self.common_type(&inner);
                return self.array_of(of);
            }
        }
        if !inner.is_empty() {
            let any = self.mix(&[T_SERIALIZABLE, T_CLONEABLE]);
            let mut kept = 0;
            for i in 0..all.len() {
                let p = all[i];
                if !matches!(self.types[p as usize], Kind::Array(_)) {
                    all[kept] = p;
                    kept += 1;
                }
            }
            all.truncate(kept);
            all.push(any)
        }
        let first = all[0];
        // The classes that all have above them, without those above another one of them.
        let mut shared = self.above[self.base(first) as usize].clone();
        let mut kept = 0;
        for i in 0..shared.len() {
            let c = shared[i];
            let mut ok = self.classes[c as usize].name != NONE;
            if ok {
                for j in 0..all.len() {
                    if !has_u32(&self.above[self.base(all[j]) as usize], c) {
                        ok = false;
                        break;
                    }
                }
            }
            if ok {
                shared[kept] = c;
                kept += 1;
            }
        }
        shared.truncate(kept);
        let mut lowest = shared.clone();
        let mut kept = 0;
        for i in 0..lowest.len() {
            let c = lowest[i];
            let mut ok = true;
            for j in 0..shared.len() {
                let d = shared[j];
                if d != c && has_u32(&self.above[d as usize], c) {
                    ok = false;
                    break;
                }
            }
            if ok {
                lowest[kept] = c;
                kept += 1;
            }
        }
        lowest.truncate(kept);
        let mut lowest_types: Vec<Ty> = Vec::with_capacity(lowest.len());
        for i in 0..lowest.len() {
            lowest_types.push(self.classes[lowest[i] as usize].ty)
        }
        let mut types = Vec::new();
        let order = self.in_order(&lowest_types);
        for oi in 0..order.len() {
            let raw = order[oi];
            let c = self.base(raw);
            let mut t = self.super_type(first, c);
            for i in 1..all.len() {
                let s = self.super_type(all[i], c);
                t = if self.is_raw(s) || self.is_raw(t) { raw } else { self.joined(t, s) }
            }
            types.push(t)
        }
        self.mix(&types)
    }
    /// The bound of a type variable that is not one itself. Other types stay.
    pub fn end_of(&self, mut t: Ty) -> Ty {
        while let Kind::Var(v) = self.types[t as usize] {
            t = self.g.vars[v as usize].upper
        }
        t
    }
    /// Two types of one class, as one with wildcards.
    fn joined(&mut self, a: Ty, b: Ty) -> Ty {
        // The same pair again would never end. `javac` writes `?` there.
        let again = has_pair(&self.g.joining, a, b) || self.g.joining.len() >= 32;
        self.g.joining.push((a, b));
        let (x, y) = (self.args(a).to_vec(), self.args(b).to_vec());
        let params = self.classes[self.base(a) as usize].params.clone();
        let count = params.len().min(x.len()).min(y.len());
        let mut args = Vec::with_capacity(count);
        for i in 0..count {
            args.push(self.joined_argument(params[i], x[i], y[i], again))
        }
        self.g.joining.pop();
        if args.is_empty() { a } else { self.generic(self.base(a), &args) }
    }
    fn joined_argument(&mut self, param: u32, a: Ty, b: Ty, again: bool) -> Ty {
        if self.within(a, b) {
            return b;
        }
        if self.within(b, a) {
            return a;
        }
        if again {
            return self.wild(ANY, T_OBJECT);
        }
        let above = |c: &Self, t: Ty| match c.types[t as usize] {
            Kind::Wild(EXTENDS, of) => of,
            Kind::Wild(..) => c.g.vars[param as usize].upper,
            _ => t,
        };
        let parts = [above(self, a), above(self, b)];
        let t = self.common_type(&parts);
        self.wild(EXTENDS, t)
    }

    // ---- casts ----

    /// Can a cast turn a value of one reference type into the other?
    pub fn castable(&mut self, a: Ty, b: Ty) -> bool {
        let args = |t: Ty| matches!(self.types[self.end_of(t) as usize], Kind::Of(..));
        // For two types with arguments `javac` does not ask this, and the answer can differ with odd wildcards.
        if !(args(a) && args(b)) && (self.subtype(a, b) || self.subtype(b, a) || self.unchecked(a, b)) {
            return true;
        }
        if a <= T_NULL || b <= T_NULL || a == T_MIXED || b == T_MIXED {
            return false;
        }
        if has_pair(&self.g.open, b, a) || !self.step() {
            return true;
        }
        self.g.open.push((b, a));
        let yes = self.may_be(a, b);
        self.g.open.pop();
        yes
    }
    fn may_be(&mut self, a: Ty, b: Ty) -> bool {
        match (self.types[a as usize], self.types[b as usize]) {
            // The place of a variable can have a wildcard.
            (Kind::Wild(..), _) | (_, Kind::Wild(..)) => false,
            (Kind::Mix(c), _) => {
                let direct = self.classes[c as usize].direct.clone();
                for i in 0..direct.len() {
                    if !self.castable(direct[i], b) {
                        return false;
                    }
                }
                true
            }
            (_, Kind::Mix(c)) => {
                let direct = self.classes[c as usize].direct.clone();
                for i in 0..direct.len() {
                    if !self.castable(a, direct[i]) {
                        return false;
                    }
                }
                true
            }
            (Kind::Var(v), _) => self.castable(self.g.vars[v as usize].upper, b),
            (_, Kind::Var(v)) => self.castable(a, self.g.vars[v as usize].upper),
            (Kind::Array(a), Kind::Array(b)) => a > T_NULL && b > T_NULL && self.castable(a, b),
            (Kind::Array(_), _) => false,
            (_, Kind::Array(_)) => self.subtype(b, a),
            _ => {
                let (x, y) = (self.base(a), self.base(b));
                let related = has_u32(&self.above[x as usize], y) || has_u32(&self.above[y as usize], x);
                if has_u32(&self.above[x as usize], y) {
                    !self.never(a, b)
                } else if related {
                    !self.never(b, a)
                } else {
                    let mut work = 4096;
                    self.overlaps(a, b, 32, &mut work)
                }
            }
        }
    }
    /// Can one object be of both unrelated types `a` and `b`?
    fn overlaps(&mut self, a: Ty, b: Ty, depth: u8, work: &mut u32) -> bool {
        if depth == 0 || *work == 0 {
            return true;
        }
        *work -= 1;
        let (x, y) = (self.base(a), self.base(b));
        if has_u32(&self.above[x as usize], y) || has_u32(&self.above[y as usize], x) {
            return true;
        }
        if !(self.has(x, FACE) || self.has(y, FACE)) || self.has(x, FIN) || self.has(y, FIN) || self.is_enum(x) || self.is_enum(y) || self.apart_above(a, b) {
            return false;
        }
        if self.classes[x as usize].sort & IS_SEALED != 0 {
            for i in 0..self.classes[x as usize].permits.len() {
                let p = self.classes[x as usize].permits[i];
                if self.overlaps(self.classes[p as usize].ty, b, depth - 1, work) {
                    return true;
                }
            }
            return false;
        }
        if self.classes[y as usize].sort & IS_SEALED != 0 {
            for i in 0..self.classes[y as usize].permits.len() {
                let p = self.classes[y as usize].permits[i];
                if self.overlaps(a, self.classes[p as usize].ty, depth - 1, work) {
                    return true;
                }
            }
            return false;
        }
        true
    }
    /// Is no object of type `a` one of type `b`, whose class is the same or above that of `a`?
    fn never(&mut self, a: Ty, b: Ty) -> bool {
        let (x, y) = (self.base(a), self.base(b));
        if self.is_raw(a) || self.args(b).is_empty() {
            return false;
        }
        let own = self.this_type(x);
        let (pat_ty, sup) = (self.super_type(own, y), self.super_type(a, y));
        let (pattern, found, wanted) = (self.args(pat_ty).to_vec(), self.args(sup).to_vec(), self.args(b).to_vec());
        let mut nested = false;
        for i in 0..found.len() {
            let p = pattern[i];
            nested |= self.g.info[p as usize].marks & VARIES != 0
                && !matches!(self.types[p as usize], Kind::Var(_))
                && !matches!(self.types[wanted[i] as usize], Kind::Wild(ANY, _));
        }
        if nested {
            let cap = self.capture(b);
            let mut matched = alloc::vec![ERR; self.args(own).len()];
            if !self.match_args(own, pat_ty, cap, &mut matched) {
                return true;
            }
            let a_args = self.args(a).to_vec();
            for i in 0..matched.len().min(a_args.len()) {
                if matched[i] != ERR && !self.within(matched[i], a_args[i]) {
                    return true;
                }
            }
            return false;
        }
        // Without arguments if the class extends the raw type.
        for i in 0..found.len() {
            if self.g.info[pattern[i] as usize].marks & VARIES != 0 {
                if self.distinct(found[i], wanted[i]) {
                    return true;
                }
                continue;
            }
            // The class has this argument for good.
            let loose = self.loose_argument(wanted[i]);
            if !self.within(found[i], wanted[i]) && !self.within(found[i], loose) {
                return true;
            }
        }
        false
    }
    /// Do two types have the same generic class above them with arguments that cannot be the same?
    pub fn apart_above(&mut self, a: Ty, b: Ty) -> bool {
        let (x, y) = (self.base(a), self.base(b));
        for i in 0..self.above[x as usize].len() {
            let c = self.above[x as usize][i];
            if self.classes[c as usize].params.is_empty() || !has_u32(&self.above[y as usize], c) {
                continue;
            }
            let (s, t) = (self.super_type(a, c), self.super_type(b, c));
            let (s, t) = (self.args(s).to_vec(), self.args(t).to_vec());
            let count = s.len().min(t.len());
            for j in 0..count {
                if self.distinct(s[j], t[j]) {
                    return true;
                }
            }
        }
        false
    }
    fn distinct(&mut self, a: Ty, b: Ty) -> bool {
        match (self.types[a as usize], self.types[b as usize]) {
            (Kind::Wild(ANY, _), _) | (_, Kind::Wild(ANY, _)) | (Kind::Wild(SUPER, _), Kind::Wild(SUPER, _)) => false,
            (Kind::Wild(_, T_NULL), _) | (_, Kind::Wild(_, T_NULL)) => true,
            (Kind::Wild(EXTENDS, a), Kind::Wild(EXTENDS, b)) => !self.castable(a, b),
            (Kind::Wild(EXTENDS, a), Kind::Wild(_, b)) | (Kind::Wild(_, b), Kind::Wild(_, a)) => !self.may_be_below(b, a),
            (Kind::Wild(EXTENDS, a), _) => !self.may_be_below(b, a),
            (Kind::Wild(_, a), _) => !self.may_be_below(a, b),
            (_, Kind::Wild(EXTENDS, b)) => !self.may_be_below(a, b),
            (_, Kind::Wild(_, b)) => !self.may_be_below(b, a),
            _ => !self.may_be_below(a, b) || !self.may_be_below(b, a),
        }
    }
    /// Can `a` be a subtype of `b`, for some choice of the type variables?
    fn may_be_below(&mut self, a: Ty, b: Ty) -> bool {
        if a == b {
            return true;
        }
        let high = self.loosened(b);
        if let Kind::Var(v) = self.types[a as usize] {
            return self.castable(self.g.vars[v as usize].upper, high);
        }
        self.subtype(a, high)
    }
    /// The bound of a type variable, with wildcards in the place of the variables in it. Other types stay.
    fn loosened(&mut self, t: Ty) -> Ty {
        let u = self.end_of(t);
        if u == t { t } else { self.without_variables(u) }
    }
    fn without_variables(&mut self, t: Ty) -> Ty {
        let Kind::Of(c, _) = self.types[t as usize] else { return t };
        let mut args = self.args(t).to_vec();
        for i in 0..args.len() {
            let a = &mut args[i];
            *a = self.loose_argument(*a)
        }
        self.generic(c, &args)
    }
    fn loose_argument(&mut self, a: Ty) -> Ty {
        if self.g.info[a as usize].marks & VARIES == 0 {
            return a;
        }
        match self.types[a as usize] {
            Kind::Var(v) => {
                let upper = self.g.vars[v as usize].upper;
                let of = if has_u32(&self.g.leaving, v) || self.subst(upper, &[v], &[T_OBJECT]) != upper {
                    self.erased(a)
                } else {
                    self.g.leaving.push(v);
                    let of = self.loose_argument(upper);
                    self.g.leaving.pop();
                    of
                };
                self.wild(EXTENDS, of)
            }
            Kind::Wild(SUPER, of) => {
                if let Kind::Var(_) = self.types[of as usize] {
                    return self.wild(ANY, T_OBJECT);
                }
                let of = self.without_variables(of);
                self.wild(SUPER, of)
            }
            Kind::Wild(EXTENDS, of) => {
                let of = self.loose_argument(of);
                self.wild(EXTENDS, of)
            }
            _ => self.without_variables(a),
        }
    }
}
