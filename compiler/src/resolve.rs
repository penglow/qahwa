//! What names stand for: variables, fields, and the method a call means.
use crate::check::*;
use crate::declare::{Named, denied};
use crate::errors::Error as E;
use crate::fold::*;
use crate::generic::{EXTENDS, find_u32, has_u32};
use crate::infer::Mark;
use crate::refs::TYPED;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// What the part in front of a dot stands for.
#[derive(Clone, Copy, PartialEq)]
pub enum Place {
    Value(Ty),
    Class(u32),
    Package(u32),
    /// `super`: the object itself, seen as this class.
    Super(u32),
    /// The JDK has it, but we do not yet.
    Later,
    /// Reported already.
    Wrong,
}
/// The result of looking for a field.
pub enum Found {
    One(u32),
    Denied(E),
    Many,
    None,
}
/// A method as a call sees it: with the type arguments of what it is called on.
#[derive(Clone, Copy)]
pub struct Seen {
    pub m: u32,
    /// Range in `params`.
    pub params: (usize, usize),
    pub ret: Ty,
    /// The type of the object it is a member of.
    pub on: Ty,
    /// The variables for the type arguments that a call leaves out, and the types with them.
    pub vars: (usize, usize),
    pub asks: (usize, usize),
    pub gives: Ty,
}
/// What a call says about type arguments: `f.<A, B>g()` or `new C<>()`.
#[derive(Default)]
pub struct Given {
    pub types: Vec<Ty>,
    /// Those of them that are basic types, which `javac` reports last.
    pub basic: Vec<usize>,
    pub diamond: bool,
}
/// Errors in an argument of a call that `javac` reports after those about the call itself.
pub struct Held {
    pub arg: usize,
    /// Only that it has no value?
    pub nothing: bool,
    pub errors: Vec<(E, u32)>,
}
/// The result of choosing a method.
pub enum Pick {
    /// The last arguments go into an array if the second value is true.
    One(Seen, bool),
    /// Several; `javac` goes on with the result of this one.
    Many(Seen),
    Denied(E),
    /// None fits; this many have the name.
    Wrong(usize),
}
/// Can a value be given to a type?
#[derive(Clone, Copy, PartialEq, Eq, PartialOrd, Ord)]
pub enum Fits {
    No,
    /// It goes into a box or comes out of one.
    Boxed,
    Yes,
}

impl Checker<'_, '_> {
    // ---- types ----

    /// A bad argument leaves the call invalid. Only its result class may still
    /// show that the target is impossible, without participating in inference.
    pub fn result_conflicts(&mut self, n: usize, to: Ty) -> bool {
        if self.marks[n] & RECOVERED == 0 {
            return false;
        }
        let (from, to) = (self.need[n], self.erased(to));
        !self.assignable(from, to) && !self.loose(from, to)
    }
    /// Without boxes, and without narrowing a constant.
    pub fn assignable(&mut self, a: Ty, b: Ty) -> bool {
        widens(a, b) || self.subtype(a, b)
    }
    /// Can a value be given to a type because it goes into a box or comes out of one?
    pub fn loose(&mut self, a: Ty, b: Ty) -> bool {
        if primitive(a) {
            b > T_NULL && self.subtype(boxed(a), b)
        } else if primitive(b) {
            let a = self.unboxes(a);
            a == ERR || widens(a, b)
        } else {
            self.unchecked(a, b)
        }
    }
    /// The basic type that a value of type `t` can be unboxed to; `t` itself if there is none.
    pub fn unboxes(&self, t: Ty) -> Ty {
        let mut u = t;
        loop {
            match self.types.get(u as usize) {
                Some(Kind::Var(v)) => u = self.g.vars[*v as usize].upper,
                Some(Kind::Mix(c)) => u = self.classes[*c as usize].direct[0],
                _ => break,
            }
        }
        if is_box(u) || u == ERR { unboxed(u) } else { t }
    }
    /// The box instead of a type variable below it, as operators see it.
    pub fn as_box(&self, t: Ty) -> Ty {
        let u = self.unboxes(t);
        if u != t { boxed(u) } else { t }
    }
    fn outermost(&self, mut class: u32) -> u32 {
        while class != NONE && self.classes[class as usize].outer != NONE {
            class = self.classes[class as usize].outer
        }
        class
    }
    /// Can an import of the current file bring a member with these flags of `class`?
    fn importable(&self, flags: u16, class: u32) -> bool {
        flags & PUB != 0 || flags & PRIV == 0 && self.classes[class as usize].package == self.imports[self.env.file].package
    }
    /// May the current class use a member with these flags of `class`, through a value of the class `site`?
    pub fn accessible(&self, flags: u16, class: u32, site: u32) -> bool {
        let here = self.env.class;
        if flags & PUB != 0 || self.env.file >= self.library {
            return true;
        }
        if here == NONE {
            return self.importable(flags, class);
        }
        if flags & PRIV != 0 {
            return self.outermost(class) == self.outermost(here) && (site == NONE || site == class);
        }
        if self.classes[class as usize].package == self.classes[here as usize].package {
            return true;
        }
        let mut c = here;
        while flags & PROT != 0 && c != NONE {
            if has_u32(&self.above[c as usize], class) && (flags & STAT != 0 || site == NONE || has_u32(&self.above[site as usize], c)) {
                return true;
            }
            c = self.classes[c as usize].outer
        }
        false
    }
    /// Does a member with these flags of `class` reach `site` through its superclasses? One without any of
    /// `public`, `protected` and `private` is lost in a class of another package,
    /// except inside the library.
    fn passes(&self, flags: u16, class: u32, site: u32) -> bool {
        let mut c = site;
        while flags & (PUB | PROT | PRIV) == 0 && c != class && c != NONE {
            if !self.classes[c as usize].library && self.classes[c as usize].package != self.classes[class as usize].package {
                return false;
            }
            c = self.classes[c as usize].sup
        }
        true
    }
    /// Members of the library that only the library sees.
    fn hidden(&self, class: u32, flags: u16) -> bool {
        flags & (PUB | PROT | PRIV) == 0 && self.classes[class as usize].library && self.env.file < self.library
    }

    // ---- variables ----

    /// The field `name` that `class` has or inherits, used through a value of the class `site`, or `NONE` for `super`.
    fn field_in(&mut self, class: u32, name: u32, site: u32) -> Found {
        self.find_field(class, name, site, 0)
    }
    /// The same, but only a field with the flags `need` counts.
    pub fn find_field(&mut self, class: u32, name: u32, site: u32, need: u16) -> Found {
        self.read(class);
        let first = if (name as usize) < self.field_of.len() {
            self.field_of[name as usize]
        } else {
            NONE
        };
        if first == NONE {
            return Found::None;
        }
        // A class hides the fields of its supertypes, but only on the way through it.
        let mut classes = alloc::vec![class];
        let mut next = 0;
        let mut found = Found::None;
        while let Some(&c) = classes.get(next) {
            next += 1;
            let mut f = first;
            while f != NONE && self.fields[f as usize].class != c {
                f = self.fields[f as usize].next
            }
            if f != NONE && !self.hidden(c, self.fields[f as usize].flags) {
                let flags = self.fields[f as usize].flags;
                let site = if flags & PRIV != 0 { class } else { site };
                found = match found {
                    _ if flags & need != need || !self.accessible(flags, c, site) || !self.passes(flags, c, class) => {
                        if matches!(found, Found::None) {
                            Found::Denied(denied(flags))
                        } else {
                            found
                        }
                    }
                    Found::One(_) | Found::Many => Found::Many,
                    _ => Found::One(f),
                };
                continue;
            }
            let x = &self.classes[c as usize];
            if x.sup != NONE && !has_u32(&classes, x.sup) {
                classes.push(x.sup)
            }
            for i in 0..x.interfaces.len() {
                let s = x.interfaces[i];
                if s != NONE && !has_u32(&classes, s) {
                    classes.push(s)
                }
            }
        }
        found
    }
    /// The variable a simple name stands for, or `None` if there is none; `NONE` after an error.
    pub fn lookup(&mut self, n: usize) -> Option<u32> {
        let tok = self.tok(n);
        let name = self.word(tok);
        let mut l = self.here();
        let mut denied = None;
        while l.class != NONE {
            let class = l.class;
            let mut v = self.local_of[name as usize];
            while v != NONE && self.locals[v as usize].code != l.code {
                v = self.locals[v as usize].next
            }
            if v != NONE {
                if l.cut {
                    self.error(E::NonStatic, tok);
                    return Some(NONE);
                }
                if class != self.env.class {
                    self.held.push(n);
                    self.keep_var(v, self.here())
                } else if self.locals[v as usize].lambda != self.env.lambda {
                    self.held.push(n);
                    self.locals[v as usize].flags |= HELD
                }
                return Some(v);
            }
            match self.field_in(class, name, class) {
                Found::One(f) => {
                    self.use_here(f, l, tok, n);
                    self.ty[n] = self.this_type(class);
                    return Some(f | FIELD);
                }
                Found::Many => {
                    self.error(E::Ambiguous, tok);
                    return Some(NONE);
                }
                Found::Denied(e) => denied = Some(e),
                Found::None => {}
            }
            l = self.outward(l)
        }
        for all in [false, true] {
            let mut found = NONE;
            for i in 0..self.imports[self.env.file].members.len() {
                let (class, member) = self.imports[self.env.file].members[i];
                if member != if all { NONE } else { name } {
                    continue;
                }
                let f = match self.find_field(class, name, class, STAT) {
                    Found::One(f) if self.fields[f as usize].flags & PRIV == 0 => f,
                    Found::Many => NONE,
                    _ => continue,
                };
                if f == NONE || found != NONE && f != found {
                    self.error(E::Ambiguous, tok);
                    return Some(NONE);
                }
                found = f
            }
            if found != NONE {
                return Some(found | FIELD);
            }
        }
        if let Some(e) = denied {
            self.error(e, tok);
            return Some(NONE);
        }
        None
    }
    /// Reports what is wrong with using this field, found in `class`, by its simple name.
    fn use_here(&mut self, f: u32, l: Level, tok: usize, n: usize) {
        if self.fields[f as usize].flags & STAT == 0 {
            self.at_level(n, l.class)
        }
        let v = &self.fields[f as usize];
        let (flags, own) = (v.flags, self.env.field == f + 1);
        // `x = 1` may come before the declaration of `x`; `x += 1` may not.
        let written = self.written == n;
        if flags & STAT == 0 && l.stat {
            self.error(E::NonStatic, tok);
        } else if flags & STAT == 0 && l.early {
            self.early(f, tok, n);
        } else if self.env.init && v.class == self.env.class && !written && (flags & STAT != 0) == self.env.stat && (own || v.tok > tok) {
            // `javac` misses this in interfaces inside methods.
            if self.has(v.class, FACE) && self.below_code(v.class, true) {
                return;
            }
            self.error(if own { E::SelfReference } else { E::ForwardReference }, tok);
        }
    }
    /// Before `super(...)` a field of the class itself can only be given a value, once.
    fn early(&mut self, f: u32, tok: usize, n: usize) {
        let v = &self.fields[f as usize];
        if self.written != n || v.class != self.env.class || self.env.lambda != 0 {
            self.error(E::EarlyUse, tok);
        } else if v.flags & HAS_INIT != 0 {
            self.error(E::EarlyAssign, tok);
        }
    }
    /// Does this expression have only parts that a constant can have? Otherwise `javac` checks it in its place.
    fn may_be_constant(&self, n: usize) -> bool {
        let part = |k: u8| {
            matches!(
                k,
                Name | FieldGet | This | Super | Unary | Binary | BinShr | BinUshr | BinGe | And | Or | Cast | ClassLit
            ) || matches!(k, AndMark | OrMark | Cond | CondMark | CondElse | TyPrim | TyOwn | TyName | TyQual | TyArray)
                || (LitInt..=LitNull).contains(&k)
        };
        let start = n + 1 - self.p.tree.size(n);
        let mut x = n + 1;
        while x > start {
            x -= 1;
            if !part(self.kind(x)) {
                return false;
            }
        }
        true
    }
    /// Reports a static field of the enum that a constructor or instance initializer of the enum reads.
    fn enum_static(&mut self, f: u32, tok: usize) {
        let v = &self.fields[f as usize];
        if v.flags & STAT == 0 || v.cst != 0 || !(self.env.ctor || self.env.init && !self.env.stat) {
            return;
        }
        let here = self.env.class;
        let c = &self.classes[here as usize];
        let constant = c.name == self.words.empty && self.is_enum(c.sup);
        if (v.class == here && (constant || self.is_enum(here))) || (constant && v.class == c.sup) {
            self.error(E::IllegalEnumStaticRef, tok);
        }
    }
    /// The type of a field. A constant must know its value before it is used.
    fn use_field(&mut self, f: u32) -> Ty {
        let v = &self.fields[f as usize];
        if v.flags & FIN != 0 && !self.classes[v.class as usize].library {
            if !v.busy && self.may_be_constant(v.node - 1) {
                self.initializer(f)
            }
        } else if v.flags & FIN != 0 && v.flags & HAS_INIT != 0 && plain(v.ty) {
            self.initializer(f)
        }
        self.fields[f as usize].ty
    }
    /// The type of the variable that the name `n` stands for, or `None` if there is no such variable.
    fn variable_named(&mut self, n: usize) -> Option<Ty> {
        let s = self.lookup(n)?;
        if s == NONE {
            return Some(ERR);
        }
        self.sym[n] = s;
        let t = if s & FIELD != 0 {
            let site = core::mem::replace(&mut self.ty[n], ERR);
            let f = s & !FIELD;
            let t = self.use_field(f);
            self.enum_static(f, self.tok(n));
            self.seen(t, self.fields[f as usize].class, site)
        } else {
            let l = &self.locals[s as usize];
            if l.flags & PENDING != 0 {
                return Some(self.error(E::CannotInfer, l.tok));
            }
            l.ty
        };
        if t != ERR && self.kind(n) == Name {
            self.cst[n] = self.var(s).cst
        }
        Some(t)
    }
    pub fn name(&mut self, n: usize) -> Ty {
        match self.variable_named(n) {
            Some(t) => t,
            None => self.error(self.unknown(self.env.class), self.tok(n)),
        }
    }
    /// The error for a name that `class` does not have: the message has no place for a class without a name.
    pub fn unknown(&self, class: u32) -> E {
        if class == NONE || (class as usize) < self.classes.len() && self.classes[class as usize].name == self.words.empty {
            E::ResolveType
        } else {
            E::CannotResolve
        }
    }
    /// Is `n` a value of several types at once, and no variable?
    fn nameless(&self, n: usize, place: Place) -> bool {
        n != NOWHERE && !matches!(self.kind(n), Name | FieldGet) && matches!(place, Place::Value(t) if matches!(self.types[t as usize], Kind::Mix(_)))
    }
    fn place_named(&mut self, n: usize, named: Named, package: bool) -> Place {
        match named {
            Named::Class(c) => Place::Class(c),
            Named::Var(v) => self.class_of(self.g.vars[v as usize].ty),
            Named::Later => Place::Later,
            Named::Wrong(e) => Place::Value(self.error(e, self.tok(n))),
            Named::None if package => Place::Package(self.word(self.tok(n))),
            Named::None => Place::Value(self.error(self.unknown(self.env.class), self.tok(n))),
        }
    }
    pub fn site_index(&self, n: usize) -> usize {
        let (mut lo, mut hi) = (0, self.sites.len());
        while lo < hi {
            let mid = lo + (hi - lo) / 2;
            if self.sites[mid].0 < n { lo = mid + 1 } else { hi = mid }
        }
        lo
    }
    fn thrown_index(&self, n: usize) -> usize {
        let (mut lo, mut hi) = (0, self.thrown.len());
        while lo < hi {
            let mid = lo + (hi - lo) / 2;
            if self.thrown[mid].0 < n { lo = mid + 1 } else { hi = mid }
        }
        lo
    }
    /// What `n`, which stands before a dot, means. If `package`, it may be a package.
    pub fn site(&mut self, n: usize, package: bool) -> Place {
        let place = match self.kind(n) {
            _ if self.deep > 500 => {
                self.error(E::TooDeep, self.tok(n));
                Place::Wrong
            }
            Name => match self.variable_named(n) {
                Some(t) => {
                    self.ty[n] = t;
                    Place::Value(t)
                }
                None => {
                    let named = self.find_class(self.word(self.tok(n)));
                    self.place_named(n, named, package)
                }
            },
            FieldGet => {
                self.deep += 1;
                let before = self.site(n - 1, true);
                self.deep -= 1;
                let place = self.select(n, before, true, package);
                if let Place::Value(t) = place {
                    self.ty[n] = t
                }
                place
            }
            Super => self.super_site(n),
            _ => {
                self.deep += 1;
                let t = self.known(n);
                self.deep -= 1;
                Place::Value(t)
            }
        };
        if let Place::Class(c) | Place::Super(c) = place {
            // For messages about null.
            let lo = self.site_index(n);
            self.sites.insert(lo, (n, c))
        }
        match place {
            Place::Class(_) | Place::Package(_) | Place::Later if self.p.tree.open_paren(n).is_some() => {
                // At the innermost parenthesis.
                self.error(E::ParenType, self.tok(n + 1 - self.p.tree.size(n)) - 1);
                Place::Wrong
            }
            Place::Later => {
                self.todo("this class of the library", n);
                Place::Wrong
            }
            Place::Value(ERR) => Place::Wrong,
            p => p,
        }
    }
    /// What `n`, which stands before `.this` or `.super`, means: only a type counts there.
    pub fn type_site(&mut self, n: usize, package: bool) -> Place {
        let place = match self.kind(n) {
            _ if self.deep > 500 => return self.site(n, package),
            Name => {
                let named = self.find_class(self.word(self.tok(n)));
                self.place_named(n, named, package)
            }
            FieldGet => {
                self.deep += 1;
                let before = self.type_site(n - 1, true);
                self.deep -= 1;
                if let Place::Class(_) | Place::Package(_) = before {
                    let tok = self.tok(n);
                    self.inside(before, self.word(tok), tok - 1, package)
                } else {
                    before
                }
            }
            _ => return self.site(n, package),
        };
        if place == Place::Later {
            self.todo("this class of the library", n);
            return Place::Wrong;
        }
        place
    }
    /// `super` or `I.super`.
    fn super_site(&mut self, n: usize) -> Place {
        let class = self.env.class;
        let tok = self.tok(n);
        if self.p.tree.size(n) == 1 {
            if self.env.stat {
                self.error(E::NonStatic, tok);
            } else if self.env.early {
                self.error(E::EarlyUse, tok);
            } else if self.has(class, FACE) {
                self.error(self.unknown(self.env.class), tok);
                return Place::Wrong;
            }
            return match self.classes[class as usize].sup {
                NONE => Place::Wrong,
                sup => Place::Super(sup),
            };
        }
        if self.kind(n - 1) == Name && matches!(self.find_class(self.word(self.tok(n - 1))), Named::Var(_)) {
            self.error(E::TypeVarDeref, tok - 1);
            return Place::Wrong;
        }
        let Place::Class(c) = self.type_site(n - 1, false) else {
            return Place::Wrong;
        };
        let x = &self.classes[class as usize];
        if self.has(c, FACE) {
            if !has_u32(&x.interfaces, c) || self.env.stat {
                self.error(E::NotEnclosing, tok - 1);
            } else if self.env.early {
                self.error(E::EarlyUse, tok - 1);
            } else {
                let mut other = x.sup != c && has_u32(&self.above[x.sup as usize], c);
                if !other {
                    for i in 0..x.interfaces.len() {
                        let o = x.interfaces[i];
                        if o != c && has_u32(&self.above[o as usize], c) {
                            other = true;
                            break;
                        }
                    }
                }
                if other {
                    self.error(E::DefaultCall, tok - 1);
                } else {
                    return Place::Super(c);
                }
            }
            return Place::Wrong;
        }
        match self.this_of(c, tok - 1, n) {
            ERR => Place::Wrong,
            _ => {
                let at = self.site_index(n - 1);
                self.sites.insert(at, (n - 1, c));
                Place::Super(self.classes[c as usize].sup)
            }
        }
    }
    /// The type of `this`, or of `A.this` for the class `c`.
    pub fn this_of(&mut self, c: u32, tok: usize, n: usize) -> Ty {
        let mut l = self.here();
        while l.class != NONE && l.class != c {
            l = self.outward(l)
        }
        if l.class == NONE {
            return self.error(E::NotEnclosing, tok);
        }
        if l.stat {
            self.error(E::NonStatic, tok);
        } else if l.early {
            self.error(E::EarlyUse, tok);
        }
        self.at_level(n, c);
        self.this_type(c)
    }
    /// Reports at `tok` that a new object of the inner `class` has no outer one, seen from the level `l`.
    pub fn needs_outer(&mut self, class: u32, mut l: Level, tok: usize, late: usize) {
        if !self.inner(class) {
            return;
        }
        let real = self.holder(class, l.class);
        let holder = self.holder_like(class, l.class, self.in_method(class));
        while l.class != holder {
            l = self.outward(l)
        }
        if holder == NONE {
            self.error(E::OuterNeeded, tok);
        } else if l.early && self.classes[class as usize].place.early {
            // Its class was declared there, too, and can do without.
        } else if l.stat {
            self.error(E::NonStatic, tok);
        } else if l.early {
            self.error(E::EarlyUse, tok);
        } else if real == NONE {
            self.lowered.push((E::OuterInScope, self.pos(late)))
        }
    }
    /// Is something static between the code at the level `l` and the class `class` of a method around? `cut` says that
    /// the code is that of a static class. Reports it, at `late` if `javac` only finds it at the end.
    pub fn out_of_reach(&mut self, class: u32, l: Level, mut cut: bool, tok: usize, late: usize) -> bool {
        if !self.in_method(class) || self.has(class, STAT) {
            return false;
        }
        let (code, mut l, mut stat) = (self.classes[class as usize].place.code, l, false);
        while l.class != NONE && l.code != code {
            stat |= l.stat;
            let x = &self.classes[l.class as usize];
            cut |= x.flags & STAT != 0;
            l = Level { class: x.outer, ..x.place }
        }
        if stat {
            self.error(E::LocalFromStatic, tok);
        } else if cut && self.inner(class) {
            self.lowered.push((E::OuterInScope, self.pos(late)))
        } else if cut {
            let mut found = false;
            for i in 0..self.classes[class as usize].hidden.len() {
                if self.classes[class as usize].hidden[i].0 < ORDINAL {
                    found = true;
                    break;
                }
            }
            if found {
                // `javac` accepts this and writes a class that the JVM refuses, or that reads 0 instead of the variable.
                self.error(E::LocalFromStatic, tok);
            }
        }
        stat || cut
    }
    /// The same for the superclass of the class that is checked.
    pub fn outer_above(&mut self, tok: usize) {
        let class = self.env.class;
        let sup = self.classes[class as usize].sup;
        let x = &self.classes[class as usize];
        let place = Level { class: x.outer, ..x.place };
        if self.out_of_reach(sup, place, self.has(class, STAT), tok, tok) {
            return;
        }
        let around = self.outward(self.here());
        if self.has(self.env.class, STAT) && self.inner(sup) && self.holder(sup, around.class) != NONE {
            // At the parenthesis of a call.
            let tok = tok + usize::from(self.p.toks.kind(tok) == SUPER);
            return self.lowered.push((E::OuterInScope, self.pos(tok)));
        }
        self.needs_outer(sup, around, tok, tok)
    }
    /// The name after a dot: a field, or if `types` also a class, or if `package` a package.
    fn select(&mut self, n: usize, before: Place, types: bool, package: bool) -> Place {
        let tok = self.tok(n);
        let name = self.word(tok);
        let (class, site) = match before {
            Place::Later => {
                self.todo("this class of the library", n);
                return Place::Wrong;
            }
            Place::Wrong => return Place::Wrong,
            Place::Package(_) => return self.inside(before, name, tok - 1, package),
            Place::Class(c) => (c, c),
            Place::Super(c) => (c, NONE),
            Place::Value(t) => match self.types[t as usize] {
                Kind::Array(_) if name == self.words.length => {
                    self.sym[n] = LENGTH;
                    return Place::Value(T_INT);
                }
                Kind::Array(_) => return Place::Value(self.error(E::CannotResolve, tok - 1)),
                Kind::Basic => return Place::Value(self.error(E::CannotDeref, tok - 1)),
                _ if self.base(t) == NONE => return Place::Wrong,
                _ => (self.base(t), self.base(t)),
            },
        };
        match self.field_in(class, name, site) {
            Found::One(_) if matches!(before, Place::Super(c) if self.has(c, FACE)) => Place::Value(self.error(E::NotEnclosing, self.tok(n - 1) - 1)),
            Found::One(f) => {
                if let Some(e) = self.private_through(before, self.fields[f as usize].flags) {
                    return Place::Value(self.error(e, tok - 1));
                }
                if before == Place::Class(class) && self.fields[f as usize].flags & STAT == 0 {
                    self.error(E::NonStatic, tok - 1);
                }
                self.sym[n] = f | FIELD;
                let t = self.use_field(f);
                self.enum_static(f, tok - 1);
                let on = self.site_type(before);
                let t = self.seen(t, self.fields[f as usize].class, on);
                // Only a name, not the field of a value, is a constant.
                if matches!(before, Place::Class(_)) {
                    self.cst[n] = self.fields[f as usize].cst
                }
                Place::Value(t)
            }
            Found::Many => Place::Value(self.error(E::Ambiguous, tok - 1)),
            Found::Denied(e) => Place::Value(self.error(e, tok - 1)),
            Found::None if types && matches!(before, Place::Class(_)) => self.inside(before, name, tok - 1, false),
            Found::None if self.may_be_field(name) && self.known_member(class, name) => Place::Value(self.todo("this member of the library", n)),
            Found::None => {
                let bare = matches!(self.kind(n - 1), This | Super) || self.nameless(n - 1, before);
                Place::Value(self.error(if bare { E::ResolveType } else { self.unknown(class) }, tok - 1))
            }
        }
    }
    /// The error for a private member of the bound of `t`, if `t` is a type variable: it does not have those.
    fn private_through(&self, place: Place, flags: u16) -> Option<E> {
        let Place::Value(t) = place else { return None };
        match self.types[t as usize] {
            Kind::Var(v) if flags & PRIV != 0 => Some(if self.g.vars[v as usize].name == NONE { E::ClassAccess } else { E::Access }),
            _ => None,
        }
    }
    /// Can the JDK have a field with this name? The list of its members does not tell methods from fields, but
    /// apart from these the fields are constants.
    fn may_be_field(&self, name: u32) -> bool {
        let name = self.p.names.get(name);
        !name[0].is_ascii_lowercase() || matches!(name, b"in" | b"out" | b"err" | b"modCount")
    }
    /// The type of the object that a member is taken from.
    pub fn site_type(&mut self, place: Place) -> Ty {
        match place {
            Place::Value(t) => self.capture(t),
            Place::Class(c) => self.classes[c as usize].ty,
            Place::Super(c) => {
                let mut l = self.here();
                while l.class != NONE && !has_u32(&self.above[l.class as usize], c) {
                    l = self.outward(l)
                }
                let here = self.this_type(if l.class == NONE { self.env.class } else { l.class });
                let t = self.super_type(here, c);
                if t == ERR { self.classes[c as usize].ty } else { t }
            }
            _ => ERR,
        }
    }
    pub fn field_get(&mut self, n: usize) -> Ty {
        let q = n - 1;
        // `this.x = 1` is allowed where `this` is not.
        let early = self.env.early && self.env.lambda == 0 && self.written == n && matches!(self.kind(q), This | Super);
        self.env.early &= !early;
        let before = self.site(q, false);
        let place = self.select(n, before, false, false);
        if early {
            self.env.early = true;
            let f = self.sym[n] & !FIELD;
            if matches!(place, Place::Value(t) if t != ERR) && self.fields[f as usize].flags & STAT == 0 {
                self.early(f, self.tok(n) - 1, n)
            }
        }
        match place {
            Place::Value(t) => t,
            _ => ERR,
        }
    }

    // ---- calls ----

    /// Checks the arguments of a call. Returns them, whether one is so wrong that there is no point in
    /// choosing a method, and the errors that `javac` reports after those about the call itself: for each
    /// argument that it has no value, and the ones inside it if it is a call, a conditional, a switch or in parentheses.
    pub fn arguments(&mut self, args: usize) -> (Vec<usize>, bool, Vec<Held>) {
        let start = self.mark();
        let (from, to) = self.open(args);
        let (mut wrong, mut held) = (false, Vec::new());
        // The anonymous classes in the arguments: those that `javac` numbers at once, and the others.
        let mut made = [Vec::new(), Vec::new()];
        for i in from..to {
            let a = self.kids[i];
            let (before, classes) = (self.p.errors.len(), self.classes.len());
            let t = self.expr(a);
            let parts = matches!(self.kind(a), Cond | SwitchExpr);
            wrong |= t == ERR && !parts;
            let calls = parts || self.kind(a) == Call && self.in_front(a).1 == NOWHERE || self.diamond(a) != NOWHERE;
            // An argument without a value comes after the errors reported by now and after what the method is called on.
            if let Some(v) = self.void_part(a) {
                let errors = alloc::vec![(E::VoidHere, self.pos(crate::parse::place(&self.p.tree, v)))];
                held.push(Held { arg: a, nothing: true, errors });
                wrong = true;
            }
            let late = calls || matches!(self.kind(a), Lambda | MethodRef | NewRef) || self.p.tree.open_paren(a).is_some();
            for c in classes..self.classes.len() {
                if self.classes[c].outer == self.env.class {
                    made[late as usize].push(c)
                }
            }
            if late {
                // `javac` reports an impossible cast at once.
                let mut casts = Vec::new();
                if !calls {
                    for n in a + 1 - self.p.tree.size(a)..=a {
                        if self.kind(n) == Cast {
                            casts.push(self.pos(self.p.tree.open_paren(n - 1).unwrap_or(crate::parse::place(&self.p.tree, n - 1))))
                        }
                    }
                }
                let mut errors = Vec::new();
                let mut kept = before;
                for i in before..self.p.errors.len() {
                    let x = self.p.errors[i];
                    if x.0 != E::Incompatible || !has_u32(&casts, x.1) {
                        errors.push(x)
                    } else {
                        self.p.errors[kept] = x;
                        kept += 1;
                    }
                }
                self.p.errors.truncate(kept);
                held.push(Held { arg: a, nothing: false, errors })
            }
        }
        let [mut all, late] = made;
        for i in 0..late.len() {
            all.push(late[i]);
        }
        self.renumber(&all);
        self.postponed = late;
        let nodes = self.kids[from..to].to_vec();
        self.done(from);
        self.g.start = start;
        (nodes, wrong, held)
    }
    /// Gives these classes in the current one their numbers in this order.
    pub fn renumber(&mut self, made: &[usize]) {
        if !made.is_sorted() {
            for i in 0..made.len() {
                let c = made[i];
                self.classes[c].number = 0
            }
            for i in 0..made.len() {
                let c = made[i];
                self.classes[c].number = self.next_number(self.env.class, self.classes[c].name)
            }
        }
    }
    /// The type arguments that a call writes, in the node `n` if there are any.
    pub fn given(&mut self, n: usize) -> Given {
        let mut given = Given::default();
        if n != NOWHERE {
            let (from, to) = self.open(n);
            let mut i = from;
            while i < to {
                let c = self.kids[i];
                if self.kind(c) != Anno {
                    let t = self.type_of(c);
                    given.types.push(t);
                    if primitive(t) {
                        given.basic.push(self.tok(c))
                    }
                }
                i += 1;
            }
            self.done(from)
        }
        given
    }
    /// Checks the type arguments of a call against their bounds.
    pub fn validate_given(&mut self, n: usize) {
        if n != NOWHERE {
            let (from, to) = self.open(n);
            let mut i = from;
            while i < to {
                let c = self.kids[i];
                if self.kind(c) != Anno {
                    self.validate(c);
                }
                i += 1;
            }
            self.done(from)
        }
    }
    /// The part of a value that is a call without a result.
    fn void_part(&self, n: usize) -> Option<usize> {
        match self.kind(n) {
            _ if self.ty[n] == T_VOID && !matches!(self.kind(n), Cond | SwitchExpr) => Some(n),
            Cond => {
                let (_, a, b) = self.arms(n);
                match self.void_part(a) {
                    Some(x) => Some(x),
                    None => self.void_part(b),
                }
            }
            SwitchExpr => {
                let results = self.results(n);
                for i in 0..results.len() {
                    if let Some(p) = self.void_part(results[i]) {
                        return Some(p);
                    }
                }
                None
            }
            _ => None,
        }
    }
    pub fn call(&mut self, n: usize) -> Ty {
        let constructor = self.is_constructor_call(n);
        let early = self.env.early;
        self.env.early |= constructor && self.env.ctor && self.env.call.is_none();
        let (args, wrong, mut held) = self.arguments(n - 1);
        self.order = Order::Same;
        let before = self.p.errors.len();
        let t = if constructor {
            self.call_constructor(n, &args, wrong);
            T_VOID
        } else {
            self.call_method(n, &args, wrong)
        };
        if constructor || t == ERR {
            self.recover_args(&mut held, wrong)
        }
        // What was found in the lambdas that waited comes after what was found before them.
        let inside = self.pos(self.tok(n - 1));
        let mut waits = false;
        if t != ERR {
            for i in 0..held.len() {
                let h = &held[i];
                if self.kind(h.arg) == Call && !h.errors.is_empty() {
                    waits = true;
                    break;
                }
            }
        }
        let mut late = Vec::new();
        let mut kept = before;
        for i in before..self.p.errors.len() {
            let e = self.p.errors[i];
            if waits && e.1 > inside {
                late.push(e)
            } else {
                self.p.errors[kept] = e;
                kept += 1;
            }
        }
        self.p.errors.truncate(kept);
        self.report(held, self.order);
        for i in 0..late.len() {
            self.p.errors.push(late[i])
        }
        self.report_misfits();
        self.validate_given(self.in_front(n).1);
        self.env.early = early;
        if constructor {
            self.constructor_call_allowed(n);
        }
        t
    }
    /// Notes the order of the errors in the arguments of a call that can mean the methods `all`.
    fn set_order(&mut self, all: &[u32], count: usize, given: &Given) {
        let mut first = false;
        for i in 0..all.len() {
            let m = all[i];
            if self.methods[m as usize].flags & VARIABLE != 0 || self.types_of(m).len() == count {
                first = true;
                break;
            }
        }
        self.order = if first {
            Order::VoidsFirst
        } else if all.len() == 1 && self.methods[all[0] as usize].vars.is_empty() && !given.diamond {
            Order::Back
        } else {
            Order::Same
        };
    }
    /// Reports the errors inside the arguments of a call.
    pub fn report(&mut self, mut held: Vec<Held>, order: Order) {
        if let Order::Back = order {
            let (mut lo, mut hi) = (0, held.len());
            while lo + 1 < hi {
                hi -= 1;
                held.swap(lo, hi);
                lo += 1;
            }
        }
        // An error is only reported once, so the second round leaves out those of the first.
        for all in [!matches!(order, Order::VoidsFirst | Order::NoFit), true] {
            for i in 0..held.len() {
                if !all && !held[i].nothing {
                    continue;
                }
                for j in 0..held[i].errors.len() {
                    let (e, at) = held[i].errors[j];
                    self.error_at_pos(e, at)
                }
            }
        }
    }
    /// `this(...)` and `super(...)` are statements of a constructor's body, and only one of them. `javac`
    /// looks at this after the rest of the class.
    fn constructor_call_allowed(&mut self, n: usize) {
        let above = self.p.toks.kind(self.tok(n)) == SUPER;
        let e = if self.env.call == Some(n) {
            if !above || !self.is_enum(self.env.class) {
                return;
            }
            // This one is at the word itself.
            return self.late.push((E::CallAboveEnum, self.pos(self.tok(n))));
        } else if !self.env.ctor || self.env.lambda != 0 {
            E::CallInConstructor
        } else if self.env.top == n + 1 {
            E::SecondCall
        } else {
            E::CallHere
        };
        self.late.push((e, self.pos(crate::parse::place(&self.p.tree, n))));
    }
    fn call_constructor(&mut self, n: usize, args: &[usize], wrong: bool) {
        let tok = self.tok(n);
        let (q, given) = self.in_front(n);
        let given = self.given(given);
        let class = self.env.class;
        let on = self.this_type(class);
        let sup = self.classes[class as usize].sup;
        if q != NOWHERE && sup != NONE {
            if self.inner(sup) {
                let above = self.super_type(on, sup);
                let to = self.type_around(above);
                self.assign(q, to)
            } else {
                self.error(E::OuterOfStatic, tok - 1);
                self.known(q);
            }
        } else if self.p.toks.kind(tok) == SUPER && sup != NONE {
            self.outer_above(tok)
        }
        // With a wrong argument `javac` says nothing about the constructor.
        let before = if wrong { self.p.errors.len() } else { usize::MAX };
        if self.p.toks.kind(tok) == THIS {
            self.find_constructor(on, args, tok, n, &given);
        } else if sup != NONE && !self.is_enum(class) {
            let on = self.super_type(on, sup);
            self.find_constructor(on, args, tok, n, &given);
        }
        self.p.errors.truncate(before)
    }
    /// The type of the outer object for objects of the type `t`.
    pub fn type_around(&mut self, t: Ty) -> Ty {
        let class = self.base(t);
        let (outer, own) = (self.classes[class as usize].outer, self.classes[class as usize].own);
        let args = self.args(t).to_vec();
        self.generic(outer, args.get(own..).unwrap_or(&[]))
    }
    pub fn constructors(&mut self, class: u32) -> Vec<u32> {
        if class as usize >= self.classes.len() {
            return Vec::new();
        }
        self.read(class);
        let (from, to) = self.range(class);
        let mut all = Vec::new();
        let mut i = to;
        while i > from {
            i -= 1;
            if let Member::Method(m) = self.members[i] {
                if self.methods[m as usize].name == self.words.init && !self.hidden(class, self.methods[m as usize].flags) {
                    all.push(m)
                }
            }
        }
        all
    }
    /// The constructor of the class type `on` for these arguments; errors are reported at `tok`.
    pub fn find_constructor(&mut self, on: Ty, args: &[usize], tok: usize, n: usize, given: &Given) -> Option<Seen> {
        let class = self.base(on);
        let all = self.constructors(class);
        // `super(...)` and `new C() { ... }` can use a protected one of another package, `new C()` cannot.
        let site = if n != NOWHERE && self.kind(n) == New && self.kind(n - 1) != Body {
            class
        } else {
            NONE
        };
        let picked = self.pick(&all, args, site, on, given);
        if matches!(picked, Pick::Wrong(_)) && matches!(self.order, Order::VoidsFirst) {
            self.order = Order::NoFit;
        }
        self.settle(picked, args, tok, n, given)
    }
    /// Reports a failed choice, or completes a good one.
    fn settle(&mut self, picked: Pick, args: &[usize], tok: usize, n: usize, given: &Given) -> Option<Seen> {
        let start = self.g.start;
        self.report_neither(args);
        let e = match picked {
            Pick::One(mut m, spread) => {
                if spread {
                    let mut t = self.params[m.asks.1 - 1];
                    while let Kind::Array(of) = self.types[t as usize] {
                        t = of
                    }
                    let c = self.base(t);
                    if c != NONE && self.denied_type(self.classes[c as usize].ty).is_some() {
                        let e = if matches!(self.types[t as usize], Kind::Var(_)) {
                            E::Incompatible
                        } else {
                            E::CannotApply
                        };
                        let at = if n == NOWHERE { tok } else { self.tok(n) + usize::from(self.kind(n) != New) };
                        self.error(e, at);
                        return None;
                    }
                }
                self.begin(m);
                // An argument whose type is known, or not known yet, is raw where it should not be.
                self.g.risky = false;
                let (mut risky, mut late, mut fits) = (false, false, true);
                for i in 0..args.len() {
                    let a = args[i];
                    // A switch expression now learns its type.
                    let t = self.parameter(m.asks, i, spread);
                    // A choice inside a choice gets the type `t` now.
                    let mut parts = alloc::vec![a];
                    let mut k = 0;
                    while k < parts.len() {
                        let p = parts[k];
                        match self.values_of(p) {
                            Some(more) => {
                                let rest = parts.split_off(k + 1);
                                parts.pop();
                                for i in 0..more.len() {
                                    parts.push(more[i])
                                }
                                for i in 0..rest.len() {
                                    parts.push(rest[i])
                                }
                            }
                            None => k += 1,
                        }
                    }
                    let raw = self.risky(a, t);
                    let asking = core::mem::replace(&mut self.asking, n);
                    let lambda = n != NOWHERE && self.holds_lambda(a);
                    if lambda && parts.len() > 1 && self.waits_for_types(a, t) {
                        // If one waits, then all next to it.
                        for j in 0..parts.len() {
                            let p = parts[j];
                            self.let_wait(p)
                        }
                    }
                    let ok = if lambda { self.quietly(|c| c.fit(a, t)) } else { self.fit(a, t) };
                    self.asking = asking;
                    if lambda && !ok {
                        fits = false;
                        // This did not count for the choice, so now the call is wrong.
                        self.misfits.push((if m.vars.0 != m.vars.1 { E::Incompatible } else { E::CannotApply }, n))
                    }
                    let mut open = false;
                    for j in 0..parts.len() {
                        let p = parts[j];
                        let t = self.ty[p];
                        if !self.holds_lambda(p) && self.is_open(t) {
                            let null = match self.open_var(t) {
                                Some(v) => self.g.vars[v as usize].lower == T_NULL,
                                None => true,
                            };
                            if null {
                                open = true;
                                break;
                            }
                        }
                    }
                    if raw || self.risky(a, t) {
                        (risky, late) = (risky || !open, late || open)
                    }
                }
                if !fits {
                    return None;
                }
                if n != NOWHERE {
                    self.note_thrown(n, m, given);
                    self.sym[n] = m.m;
                    if spread {
                        self.marks[n] |= SPREAD;
                        // The new array has the type that this call sees, not the declared one.
                        let t = self.params[m.asks.1 - 1];
                        let list = self.args_of(n);
                        self.ty[list] = if self.is_open(t) { t } else { self.erased(t) }
                    }
                }
                risky |= self.g.risky;
                if (late || self.g.risky)
                    && n != NOWHERE
                    && let Some(open) = self.misfit(args, m, spread)
                {
                    match () {
                        _ if open => self.incompatible(n),
                        _ if given.diamond => _ = self.error(E::CannotApplyDiamond, tok),
                        _ => _ = self.error(E::CannotApply, tok),
                    }
                    return None;
                }
                // `javac` compares the result with what is expected before it looks at lambdas that wait.
                let waits = m.vars.0 != m.vars.1 && self.g.waits.len() > start.waits;
                if n != NOWHERE && (risky || !self.is_open(m.gives) && !waits) {
                    if self.g.free.len() > start.free || self.g.waits.len() > start.waits {
                        // What the call is given to has nothing to say.
                        let ret = core::mem::replace(&mut self.ty[n], m.gives);
                        if !self.close(n, start) {
                            if self.misfits.is_empty() {
                                self.error(if given.diamond { E::CannotApplyDiamond } else { E::CannotApply }, tok);
                            }
                            return None;
                        }
                        m.gives = core::mem::replace(&mut self.ty[n], ret);
                        // An argument may have become raw just now.
                        if m.vars.0 == m.vars.1 {
                            for i in 0..args.len() {
                                let a = args[i];
                                if self.risky(a, self.parameter(m.asks, i, spread)) {
                                    risky = true;
                                    break;
                                }
                            }
                        }
                    }
                }
                if n != NOWHERE && (risky || late) && (given.diamond || self.kind(n) != New) {
                    // Nobody knows what is in the argument, so nothing is known about the result.
                    if self.is_open(m.gives) {
                        self.marks[n] |= RAW
                    } else {
                        m.gives = self.erased(m.gives);
                        let lo = self.thrown_index(n);
                        if lo < self.thrown.len() && self.thrown[lo].0 == n {
                            for j in 0..self.thrown[lo].1.len() {
                                self.thrown[lo].1[j] = self.erased(self.thrown[lo].1[j])
                            }
                        }
                    }
                }
                return Some(m);
            }
            Pick::Many(mut m) => {
                self.error(E::Ambiguous, tok);
                let mut any = false;
                if n != NOWHERE {
                    for i in 0..args.len() {
                        let a = args[i];
                        if self.holds_lambda(a) || self.is_open(self.ty[a]) {
                            any = true;
                            break;
                        }
                    }
                }
                if any {
                    self.begin(m);
                    self.sym[n] = m.m;
                    let asking = core::mem::replace(&mut self.asking, n);
                    let limit = args.len().min(m.asks.1 - m.asks.0);
                    for i in 0..limit {
                        let a = args[i];
                        if self.holds_lambda(a) || self.is_open(self.ty[a]) {
                            self.fit(a, self.parameter(m.asks, i, false));
                        }
                    }
                    self.asking = asking;
                    if !self.close(n, start) && self.misfits.is_empty() {
                        self.error(E::CannotApply, tok);
                    }
                }
                if self.is_open(m.gives) {
                    m.gives = ERR
                }
                return Some(m);
            }
            Pick::Denied(e) => e,
            Pick::Wrong(1) if given.diamond => E::CannotApplyDiamond,
            Pick::Wrong(_) if given.diamond => E::CannotApplyDiamonds,
            Pick::Wrong(1) => E::CannotApply,
            Pick::Wrong(0) => E::WrongTypeArguments,
            Pick::Wrong(_) => E::CannotApplyAny,
        };
        self.error(e, tok);
        None
    }
    /// Finds the method `close` for the resource `n`, whose type is `t`.
    pub fn closes(&mut self, n: usize, t: Ty) {
        let site = self.base(t);
        // A type variable that is its own bound has no class.
        if site == NONE {
            return;
        }
        let name = self.p.names.id("close");
        let all = self.methods_in(site, name, t);
        if let Pick::One(s, _) = self.pick(&all, &[], NONE, t, &Given::default()) {
            self.note_thrown(n, s, &Given::default());
            self.sym[n] = s.m
        }
    }
    /// Notes what the call `n` can throw if the declaration of the method alone does not tell.
    fn note_thrown(&mut self, n: usize, s: Seen, given: &Given) {
        let merged = core::mem::take(&mut self.g.merged);
        if merged.is_empty() {
            let throws = &self.methods[s.m as usize].throws;
            let mut found = false;
            for i in 0..throws.len() {
                if matches!(self.types[throws[i] as usize], Kind::Var(_)) {
                    found = true;
                    break;
                }
            }
            if !found {
                return;
            }
        }
        let mut all = self.thrown_by(s, given);
        // Of several methods that one object has to be, each keeps its promise.
        for i in 0..merged.len() {
            let m = merged[i];
            let other = self.throws_on(m, s.on);
            all = self.both_thrown(&all, &other)
        }
        let lo = self.thrown_index(n);
        self.thrown.insert(lo, (n, all))
    }
    /// What a method throws, with its type arguments.
    pub fn thrown_by(&mut self, s: Seen, given: &Given) -> Vec<Ty> {
        let vars = self.vars_in(s.m, s.on);
        let own = self.methods[s.m as usize].vars.clone();
        let mut all = self.throws_on(s.m, s.on);
        for i in 0..all.len() {
            let t = all[i];
            let Kind::Var(v) = self.types[t as usize] else { continue };
            let mut new = None;
            for w in s.vars.0..s.vars.1 {
                if self.g.vars[w].upper == t {
                    new = Some(w);
                    break;
                }
            }
            all[i] = match find_u32(&vars, v).and_then(|i| given.types.get(i)) {
                Some(given) => *given,
                None if new.is_some() => new.map_or(ERR, |w| self.g.vars[w].ty),
                None if has_u32(&own, v) && vars.is_empty() => self.erased(t),
                None => t,
            }
        }
        all
    }
    /// Does an argument not fit any more when all type arguments are known? A raw type can fit only before. Tells
    /// whether its own type was still open.
    fn misfit(&mut self, args: &[usize], m: Seen, spread: bool) -> Option<bool> {
        let (start, here) = (self.g.start, self.mark());
        let vars = self.g.free[start.free..].to_vec();
        let mut found = None;
        if self.solve(&vars) {
            for i in 0..args.len() {
                let a = args[i];
                let to = self.parameter(m.asks, i, spread);
                let to = self.filled(to, start);
                let values = self.values_of(a).unwrap_or(alloc::vec![a]);
                for j in 0..values.len() {
                    let p = values[j];
                    let open = self.is_open(self.ty[p]);
                    let t = self.filled(self.ty[p], start);
                    // The types that its wildcards stood for are not known here any more.
                    let to = if open { to } else { self.uncaptured(to, true) };
                    if found.is_none() && !self.assignable(t, to) && !self.loose(t, to) {
                        found = Some(open)
                    }
                }
            }
        }
        self.undo(here);
        found
    }
    /// The method `m` of a value of type `site`.
    pub fn seen_method(&mut self, m: u32, site: Ty) -> Seen {
        let x = &self.methods[m as usize];
        let class = x.class;
        let (params, mut ret) = x.full.unwrap_or((x.params, x.ret));
        if x.flags & STAT != 0 || self.classes[class as usize].params.is_empty() {
            return Seen {
                m,
                params,
                ret,
                on: site,
                vars: (0, 0),
                asks: params,
                gives: ret,
            };
        }
        let first = self.params.len();
        for i in params.0..params.1 {
            let t = self.seen(self.params[i], class, site);
            self.params.push(t)
        }
        ret = self.seen(ret, class, site);
        let params = (first, self.params.len());
        Seen {
            m,
            params,
            ret,
            on: site,
            vars: (0, 0),
            asks: params,
            gives: ret,
        }
    }
    /// The method `m` of a value of type `on` as a call with these type arguments sees it; `None` if they do not
    /// fit its type parameters.
    fn candidate(&mut self, m: u32, on: Ty, given: &Given) -> Option<Seen> {
        let mut s = self.seen_method(m, on);
        let mut vars = self.vars_in(m, on);
        let class = self.methods[m as usize].class;
        if self.methods[m as usize].name == self.words.init {
            (s.ret, s.gives) = (on, on)
        }
        if !given.types.is_empty() && !vars.is_empty() {
            if vars.len() != given.types.len() || !given.basic.is_empty() {
                return None;
            }
            let mut risky = false;
            let count = vars.len().min(given.types.len());
            for i in 0..count {
                let (v, t) = (vars[i], given.types[i]);
                let bound = self.bound_of(v, m, on);
                let bound = self.subst(bound, &vars, &given.types);
                if !self.assignable(t, bound) {
                    risky = true;
                    if !self.unchecked(t, bound) {
                        return None;
                    }
                }
            }
            // To compare it with other methods `javac` still takes the declared types.
            let first = self.params.len();
            for i in s.params.0..s.params.1 {
                let t = self.subst(self.params[i], &vars, &given.types);
                self.params.push(t)
            }
            s.asks = (first, self.params.len());
            s.gives = self.subst(s.ret, &vars, &given.types);
            if risky && self.methods[m as usize].name != self.words.init {
                s.gives = self.erased(s.gives)
            }
            vars.clear()
        }
        if given.diamond {
            let x = &self.classes[class as usize];
            for i in 0..x.own {
                vars.push(x.params[i])
            }
        }
        Some(if vars.is_empty() { s } else { self.opened(s, &vars) })
    }
    fn params_of(&self, s: Seen) -> &[Ty] {
        &self.params[s.params.0..s.params.1]
    }
    /// The type of the parameter for argument `i`.
    pub fn parameter(&self, params: (usize, usize), i: usize, spread: bool) -> Ty {
        let p = &self.params[params.0..params.1];
        match p.last() {
            Some(last) if spread && i + 1 >= p.len() => match self.types[*last as usize] {
                Kind::Array(of) => of,
                _ => ERR,
            },
            _ => {
                if i < p.len() {
                    p[i]
                } else {
                    ERR
                }
            }
        }
    }
    /// Does an argument fit a parameter? Constants are not narrowed here.
    pub fn accepts(&mut self, n: usize, to: Ty) -> Fits {
        if n & TYPED != 0 {
            return self.agrees((n & !TYPED) as Ty, to);
        }
        let t = self.ty[n];
        if to != ERR && self.waits_for_types(n, to) {
            // One that waits makes everything around it count only by its form.
            return if self.has_form(n, to) { Fits::Yes } else { Fits::No };
        }
        if let Some(id) = self.lambda_at(n) {
            return if to == ERR { Fits::Yes } else { self.accepts_lambda(id, to) };
        }
        if let Some(id) = self.ref_at(n) {
            return if to == ERR { Fits::Yes } else { self.accepts_ref(id, to) };
        }
        if let Some(parts) = self.values_of(n) {
            let mut best: Option<Fits> = None;
            for i in 0..parts.len() {
                let f = self.accepts(parts[i], to);
                best = Some(match best {
                    Some(b) => b.min(f),
                    None => f,
                });
            }
            return best.unwrap_or(Fits::Yes);
        }
        match () {
            _ if t == ERR || to == ERR => Fits::Yes,
            _ if t == T_MIXED => Fits::No,
            _ => {
                let t = if self.is_open(to) && t != T_MIXED { self.capture(t) } else { t };
                self.g.risky = false;
                match self.agrees(t, to) {
                    // `javac` compares once more when it knows the type arguments, which `settle` does for a call that
                    // leaves them out.
                    f if f != Fits::No && self.g.risky && !self.g.leaves_out && !self.is_open(to) && self.is_open(t) => {
                        let mut vars = Vec::new();
                        self.mentions(t, &mut vars);
                        let found = self.solve(&vars);
                        let t = self.filled(t, Mark::default());
                        if !found || self.assignable(t, to) || self.loose(t, to) { f } else { Fits::No }
                    }
                    f => f,
                }
            }
        }
    }
    /// The values an argument gives, if each of them must fit on its own.
    pub fn values_of(&mut self, n: usize) -> Option<Vec<usize>> {
        match self.kind(n) {
            SwitchExpr => Some(self.results(n)),
            Cond if self.ty[n] == T_MIXED || self.divided(n) => {
                let (_, a, b) = self.arms(n);
                Some(alloc::vec![a, b])
            }
            _ => None,
        }
    }
    /// Does an argument fit only because a raw type may be anything?
    pub fn risky(&mut self, n: usize, to: Ty) -> bool {
        let t = self.ty[n];
        if self.lambda_at(n).is_some() {
            return self.risky_result(n, to);
        }
        match self.values_of(n) {
            Some(parts) => {
                for i in 0..parts.len() {
                    if self.risky(parts[i], to) {
                        return true;
                    }
                }
                false
            }
            None => t != ERR && t != T_MIXED && to != ERR && !self.reifiable(to) && self.unchecked(t, to) && !self.assignable(t, to),
        }
    }
    /// Can `m` be called with these arguments?
    fn applies(&mut self, m: Seen, args: &[usize], spread: bool) -> Fits {
        let count = self.params_of(m).len();
        if spread && (self.methods[m.m as usize].flags & VARIABLE == 0 || args.len() + 1 < count) || !spread && args.len() != count {
            return Fits::No;
        }
        let mark = self.mark();
        self.begin(m);
        self.g.leaves_out = m.vars.0 != m.vars.1;
        let mut all = Fits::Yes;
        // `javac` looks at what waits after the others.
        for late in [false, true] {
            for i in 0..args.len() {
                let a = args[i];
                let to = self.parameter(m.asks, i, spread);
                if all != Fits::No && late == (a & TYPED == 0 && self.waits_for_types(a, to)) {
                    all = all.min(self.accepts(a, to))
                }
            }
        }
        self.g.leaves_out = false;
        if all != Fits::No && !self.solvable(self.g.start) {
            all = Fits::No
        }
        self.undo(mark);
        all
    }
    /// Is `a` at least as special as `b` for this many arguments?
    fn special(&mut self, a: Seen, b: Seen, args: &[usize], spread: bool) -> bool {
        let count = args.len();
        let count = if spread {
            count.max(self.params_of(a).len()).max(self.params_of(b).len())
        } else {
            count
        };
        let mark = self.mark();
        let vars = self.vars_in(b.m, b.on);
        let b = if !vars.is_empty() && b.vars == (0, 0) { self.opened(b, &vars) } else { b };
        self.begin(b);
        let mut yes = true;
        for i in 0..count {
            let from = self.parameter(a.params, i, spread);
            // For `javac`, a wildcard is no more than what it is above of.
            let from = self.lowest(from);
            let to = self.parameter(b.asks, i, spread);
            let ok = self.assignable(from, to)
                || match args.get(i) {
                    Some(&n) => n & TYPED == 0 && self.better_function(n, from, to),
                    None => false,
                };
            if !ok {
                yes = false;
                break;
            }
        }
        let yes = yes && self.consistent() && self.solvable(mark);
        self.undo(mark);
        yes
    }
    /// Do two methods have the same parameters, apart from the names of their type parameters?
    fn equal(&mut self, a: Seen, b: Seen) -> bool {
        self.params_of(a) == self.params_of(b) || a.vars != b.vars && self.same_signature(a.m, b.m, self.base(a.on))
    }
    /// Is `a` from a class below that of `b`, and has it the same parameters there?
    fn below_as(&mut self, a: u32, b: u32) -> bool {
        self.over(a, b) && self.same_signature(a, b, self.methods[a as usize].class)
    }
    /// Is the class of one method below that of the other?
    fn over(&self, a: u32, b: u32) -> bool {
        let (a, b) = (self.methods[a as usize].class, self.methods[b as usize].class);
        a != b && has_u32(&self.above[a as usize], b)
    }
    /// The value `n` of an argument and its type while `javac` looks for the method, if it is another one then: in
    /// `f(new C<>() { ... }.m())` it knows only `C.m` and not the one in the braces.
    fn bare(&mut self, n: usize, found: &mut Vec<(usize, Ty)>) {
        if self.kind(n) == Cond {
            let (_, a, b) = self.arms(n);
            self.bare(a, found);
            return self.bare(b, found);
        }
        if self.kind(n) != Call || self.ty[n] == ERR {
            return;
        }
        let (q, m) = (self.in_front(n).0, self.sym[n]);
        if q != NOWHERE && self.kind(q) == New && self.diamond(q) != NOWHERE {
            let mx = &self.methods[m as usize];
            let (class, name) = (mx.class, mx.name);
            let qtype = self.ty[q];
            if class == self.base(qtype) {
                self.read(class);
                let above = self.above[class as usize][1..].to_vec();
                let mut o = self.method_of[name as usize];
                while o != NONE {
                    let ox = &self.methods[o as usize];
                    let (oclass, next) = (ox.class, ox.next);
                    if has_u32(&above, oclass) && self.same_signature(m, o, class) {
                        let ret = self.seen_method(o, qtype).ret;
                        return found.push((n, ret));
                    }
                    o = next
                }
            }
        }
    }
    pub fn pick(&mut self, all: &[u32], args: &[usize], site: u32, on: Ty, given: &Given) -> Pick {
        let mut bare = Vec::new();
        for i in 0..args.len() {
            let a = args[i];
            if a & TYPED == 0 {
                self.bare(a, &mut bare)
            }
        }
        let mut swap = |c: &mut Self| {
            for i in 0..bare.len() {
                let (n, mut t) = bare[i];
                core::mem::swap(&mut c.ty[n], &mut t);
                bare[i].1 = t;
            }
        };
        swap(self);
        let picked = self.pick_method(all, args, site, on, given);
        swap(self);
        for i in 0..bare.len() {
            let (n, t) = bare[i];
            if !self.assignable(self.ty[n], t) {
                // This was reported at the method.
                self.ty[n] = ERR
            }
        }
        picked
    }
    /// Chooses one of the methods: first without boxes, then with them, then with arrays for extra arguments.
    /// They are members of the type `on`.
    fn pick_method(&mut self, all: &[u32], args: &[usize], site: u32, on: Ty, given: &Given) -> Pick {
        self.g.merged.clear();
        self.set_order(all, args.len(), given);
        // Of the last round: how many methods it looked at, and how many of them fit but are private.
        let mut last = None;
        let mut refused = 0;
        // Is it a constructor for a class below?
        let above = site == NONE
            && match all.first() {
                Some(m) => self.methods[*m as usize].name == self.words.init,
                None => false,
            };
        let mut seen: Vec<Seen> = Vec::new();
        for i in 0..all.len() {
            if let Some(s) = self.candidate(all[i], on, given) {
                seen.push(s)
            }
        }
        let rounds = [(false, Fits::Yes), (false, Fits::Boxed), (true, Fits::Boxed)];
        for ri in 0..rounds.len() {
            let (spread, least) = rounds[ri];
            let mut count = 0;
            for i in 0..all.len() {
                if !spread || self.methods[all[i] as usize].flags & VARIABLE != 0 {
                    count += 1
                }
            }
            let mut wrong = 0;
            let mut fit = Vec::new();
            for i in 0..seen.len() {
                let s = seen[i];
                let x = &self.methods[s.m as usize];
                let (flags, class) = (x.flags, x.class);
                if self.applies(s, args, spread) < least {
                } else if !(above && flags & PROT != 0) && !self.accessible(flags, class, site) {
                    wrong += 1;
                    refused = flags
                } else {
                    fit.push(s)
                }
            }
            if fit.is_empty() {
                if count > 0 {
                    last = Some((count, wrong))
                }
                continue;
            }
            if on > T_OBJECT && fit.len() > 1 {
                // One of an interface does not count next to the body in a class that replaces it.
                let class = self.base(on);
                let both = fit.clone();
                let mut kept = 0;
                for i in 0..fit.len() {
                    let m = fit[i];
                    let mut remove = false;
                    if self.has(self.methods[m.m as usize].class, FACE) {
                        for j in 0..both.len() {
                            let o = both[j];
                            let (xclass, xflags) = {
                                let x = &self.methods[o.m as usize];
                                (x.class, x.flags)
                            };
                            if !self.has(xclass, FACE) && xflags & ABS == 0 && self.over(o.m, m.m) && self.same_signature(o.m, m.m, class) && self.same_erasure(o.m, m.m)
                            {
                                remove = true;
                                break;
                            }
                        }
                    }
                    if !remove {
                        fit[kept] = m;
                        kept += 1;
                    }
                }
                fit.truncate(kept);
            }
            let mut best = fit.clone();
            let mut kept = 0;
            for i in 0..best.len() {
                let a = best[i];
                let mut ok = true;
                for j in 0..fit.len() {
                    let b = fit[j];
                    if a.m != b.m && !self.special(a, b, args, spread) {
                        ok = false;
                        break;
                    }
                }
                if ok {
                    best[kept] = a;
                    kept += 1;
                }
            }
            best.truncate(kept);
            // Several with the same parameters come from different supertypes.
            let Some(&first) = best.first() else { return self.many(&fit, args, spread) };
            let fflags = self.methods[first.m as usize].flags;
            // Static ones that are not related come from imports.
            for i in 1..best.len() {
                let m = best[i];
                let mx = &self.methods[m.m as usize];
                let (mflags, mclass) = (mx.flags, mx.class);
                let fclass = self.methods[first.m as usize].class;
                let both = mflags & fflags;
                let bare = both & ABS != 0 && !self.over(m.m, first.m) && !self.over(first.m, m.m) && !self.same_erasure(m.m, first.m);
                let bodies = (mflags | fflags) & ABS == 0 && !self.has(mclass, FACE) && !self.has(fclass, FACE);
                if !self.equal(m, first)
                    || both & STAT != 0 && !self.over(m.m, first.m) && !self.over(first.m, m.m)
                    // The type arguments made them the same, and none of them replaces the other.
                    || bare
                    || bodies && !self.below_as(m.m, first.m) && !self.below_as(first.m, m.m)
                {
                    return self.many(&fit, args, spread);
                }
            }
            let mut one = first;
            let rank = |c: &Self, m: Seen| {
                let x = &c.methods[m.m as usize];
                (x.flags & ABS != 0, c.has(x.class, FACE))
            };
            for i in 1..best.len() {
                let m = best[i];
                let better = rank(self, m) < rank(self, one);
                let (a, b) = (m.ret, one.ret);
                if !self.over(one.m, m.m) && (self.over(m.m, one.m) || a != b && self.subtype(a, b) || (a == b || !self.subtype(b, a)) && better) {
                    one = m
                }
            }
            let mut all_abstract = best.len() > 1;
            if all_abstract {
                for i in 0..best.len() {
                    if self.methods[best[i].m as usize].flags & ABS == 0 {
                        all_abstract = false;
                        break;
                    }
                }
            }
            if all_abstract {
                let mut merged = Vec::with_capacity(best.len());
                for i in 0..best.len() {
                    merged.push(best[i].m)
                }
                self.g.merged = merged
            }
            return Pick::One(one, spread);
        }
        if last == Some((1, 1)) {
            return Pick::Denied(denied(refused));
        }
        let mut count = 0;
        let class = self.base(on);
        for mi in 0..all.len() {
            let m = all[mi];
            let mut over = false;
            for oi in 0..all.len() {
                let o = all[oi];
                if self.over(o, m) && (self.same_signature(o, m, class) || self.same_signature(o, m, self.methods[o as usize].class)) {
                    over = true;
                    break;
                }
            }
            if !over {
                count += 1;
            }
        }
        Pick::Wrong(if count == 1 && seen.is_empty() { 0 } else { count })
    }
    /// None of several methods is the best. For what comes next, `javac` takes the one with which it noticed
    /// that: it goes from each class to those above it, and there from the last method to the first.
    fn many(&mut self, fit: &[Seen], args: &[usize], spread: bool) -> Pick {
        let mut order: Vec<Seen> = Vec::new();
        for i in 0..fit.len() {
            let m = fit[i];
            let mut at = order.len();
            for j in 0..order.len() {
                let o = order[j];
                let (a, b) = (self.methods[m.m as usize].class, self.methods[o.m as usize].class);
                let before = if a == b { m.m > o.m } else { has_u32(&self.above[a as usize], b) };
                if before {
                    at = j;
                    break;
                }
            }
            order.insert(at, m)
        }
        let mut open = alloc::vec![order[0]];
        for i in 1..order.len() {
            let m = order[i];
            let mut all = true;
            for j in 0..open.len() {
                let o = open[j];
                if !(self.special(m, o, args, spread) && !self.special(o, m, args, spread)) {
                    all = false;
                    break;
                }
            }
            if all {
                open = alloc::vec![m]
            } else {
                let mut all = true;
                for j in 0..open.len() {
                    let o = open[j];
                    if !(self.special(o, m, args, spread) && !self.special(m, o, args, spread)) {
                        all = false;
                        break;
                    }
                }
                if !all {
                    open.push(m)
                }
            }
        }
        Pick::Many(if open.len() > 1 { open[1] } else { open[0] })
    }
    /// The methods with a name that `site` has or inherits. Static ones of interfaces are not inherited.
    /// `on` is the type of the value, if there is one.
    pub fn methods_in(&mut self, site: u32, name: u32, on: Ty) -> Vec<u32> {
        let mut all = Vec::new();
        self.read(site);
        let mut m = if (name as usize) < self.method_of.len() {
            self.method_of[name as usize]
        } else {
            NONE
        };
        while m != NONE {
            let x = &self.methods[m as usize];
            let inherited = x.class == site
                || !(x.class == OBJECT && x.flags & PUB == 0 && self.has(site, FACE))
                    && has_u32(&self.above[site as usize], x.class)
                    && x.flags & PRIV == 0
                    && !(x.flags & STAT != 0 && self.has(x.class, FACE))
                    && self.passes(x.flags, x.class, site)
                    && (x.flags & ABS == 0 || self.promises(site, x.class));
            if inherited && !self.hidden(x.class, x.flags) {
                all.push(m)
            }
            m = x.next
        }
        // Leave out those that another one replaces. With type arguments, or without the ones they need, both can
        // be there with different parameters.
        let mut left = all.clone();
        let mut kept = 0;
        for i in 0..left.len() {
            let m = left[i];
            let mx = &self.methods[m as usize];
            let (a, mflags) = (mx.class, mx.flags);
            let a_face = self.has(a, FACE);
            let mut remove = false;
            for j in 0..all.len() {
                let o = all[j];
                let ox = &self.methods[o as usize];
                let (b, oflags) = (ox.class, ox.flags);
                let b_face = self.has(b, FACE);
                // An interface does not hide one with any number of arguments from its own subtypes.
                let open = a_face && b_face && b != site && mflags & !oflags & VARIABLE != 0;
                if a == b || open {
                    continue;
                }
                let b_above_a = has_u32(&self.above[b as usize], a);
                let hides = (b_above_a || a == OBJECT || b != OBJECT && a_face && !b_face && oflags & ABS == 0)
                    && self.same_signature(o, m, site)
                    && (self.result_fits(o, m, site) || !a_face && b_above_a && self.result_fits(o, m, b))
                    && (on <= T_OBJECT || self.classes[site as usize].params.is_empty() || self.still_same(o, m, on));
                if hides {
                    remove = true;
                    break;
                }
            }
            if !remove {
                left[kept] = m;
                kept += 1;
            }
        }
        left.truncate(kept);
        left
    }
    /// Does `a` still replace `b` in the type `on`?
    fn still_same(&mut self, a: u32, b: u32, mut on: Ty) -> bool {
        // Both have to see the same variables for the wildcards in the bound of a type variable.
        while let Kind::Var(v) = self.types[on as usize] {
            let upper = self.g.vars[v as usize].upper;
            on = self.capture(upper)
        }
        let (x, y) = (self.seen_method(a, on), self.seen_method(b, on));
        for i in 0..self.params_of(x).len() {
            let (p, q) = (self.parameter(x.params, i, false), self.parameter(y.params, i, false));
            if !(p == q || p == self.erased(q)) {
                return false;
            }
        }
        true
    }
    /// Does the current class inherit another method instead of `m`, which the interface `c` has?
    fn replaced_for(&mut self, m: u32, c: u32) -> bool {
        let x = &self.classes[self.env.class as usize];
        let mut direct = Vec::with_capacity(x.interfaces.len() + 1);
        direct.push(x.sup);
        for i in 0..x.interfaces.len() {
            direct.push(x.interfaces[i])
        }
        let owner = self.methods[m as usize].class;
        for i in 0..direct.len() {
            let s = direct[i];
            if s == c || s == NONE || !has_u32(&self.above[s as usize], owner) {
                continue;
            }
            let methods = self.methods_in(s, self.methods[m as usize].name, ERR);
            for j in 0..methods.len() {
                let o = methods[j];
                let k = self.methods[o as usize].class;
                if k != owner && has_u32(&self.above[k as usize], owner) && self.same_signature(o, m, s) {
                    return true;
                }
            }
        }
        false
    }
    /// Does `javac` look for abstract methods of `class` in `site`? Not in an interface without default methods
    /// that only a class which must implement everything, or one above it, names.
    fn promises(&self, mut site: u32, class: u32) -> bool {
        if !self.has(class, FACE) {
            return true;
        }
        while site != NONE && (self.has(site, FACE | ABS) || self.is_enum(site)) {
            if site == class {
                return true;
            }
            let interfaces = &self.classes[site as usize].interfaces;
            for i in 0..interfaces.len() {
                if interfaces[i] == class || has_u32(&self.above[interfaces[i] as usize], class) {
                    return true;
                }
            }
            site = self.classes[site as usize].sup
        }
        for i in 0..self.methods.len() {
            let m = &self.methods[i];
            if m.class == class && m.flags & DEFAULTS != 0 {
                return true;
            }
        }
        false
    }
    /// The static methods with a name that the file imports.
    fn imported(&mut self, name: u32) -> Vec<u32> {
        for all in [false, true] {
            let mut found: Vec<u32> = Vec::new();
            for i in 0..self.imports[self.env.file].members.len() {
                let (class, member) = self.imports[self.env.file].members[i];
                if member == if all { NONE } else { name } {
                    let methods = self.methods_in(class, name, ERR);
                    for j in 0..methods.len() {
                        let m = methods[j];
                        let (flags, owner) = {
                            let x = &self.methods[m as usize];
                            (x.flags, x.class)
                        };
                        if flags & STAT != 0 && self.importable(flags, owner) && !has_u32(&found, m) {
                            found.push(m)
                        }
                    }
                }
            }
            if !found.is_empty() {
                return found;
            }
        }
        Vec::new()
    }
    fn call_method(&mut self, n: usize, args: &[usize], wrong: bool) -> Ty {
        let tok = self.tok(n);
        let name = self.word(tok);
        let (q, given) = self.in_front(n);
        let first = if given == NOWHERE { tok } else { self.tok(given) };
        let given = self.given(given);
        let start = self.g.start;
        let alone = q == NOWHERE;
        let mut l = self.here();
        let mut at = tok;
        let mut class = l.class;
        let mut place = Place::Wrong;
        let mut array = ERR;
        let mut all;
        if alone {
            // The innermost class with a method of this name counts, whatever its parameters are.
            loop {
                all = self.methods_in(class, name, ERR);
                if !all.is_empty() {
                    break;
                }
                l = self.outward(l);
                class = l.class;
                if class == NONE {
                    all = self.imported(name);
                    break;
                }
            }
        } else {
            at = first - 1;
            let (late, made) = (core::mem::take(&mut self.postponed), self.classes.len());
            place = self.site(q, false);
            let mut new_classes = Vec::new();
            for c in made..self.classes.len() {
                if self.classes[c].outer == self.env.class {
                    new_classes.push(c)
                }
            }
            for i in 0..late.len() {
                new_classes.push(late[i])
            }
            self.renumber(&new_classes);
            class = match place {
                Place::Class(c) | Place::Super(c) => c,
                Place::Value(t) => match self.types[t as usize] {
                    Kind::Array(_) => {
                        array = t;
                        OBJECT
                    }
                    Kind::Basic => return self.error(E::CannotDeref, at),
                    _ if self.base(t) == NONE => return ERR,
                    _ => self.base(t),
                },
                _ => return ERR,
            };
            let on = self.site_type(place);
            all = self.methods_in(class, name, on);
        }
        let on = match place {
            _ if class == NONE => T_OBJECT,
            _ if alone => self.this_type(class),
            _ => self.site_type(place),
        };
        self.g.start = start;
        if wrong {
            self.set_order(&all, args.len(), &given);
            // `javac` still sees that the only methods which could be meant need an object.
            let mut kept = 0;
            for i in 0..all.len() {
                let m = all[i];
                let keep = match self.candidate(m, on, &given) {
                    Some(c) => self.applies(c, args, false) != Fits::No || self.applies(c, args, true) != Fits::No,
                    None => false,
                };
                if keep {
                    all[kept] = m;
                    kept += 1;
                }
            }
            all.truncate(kept);
            self.report_neither(args);
            if all.is_empty() && matches!(self.order, Order::VoidsFirst) {
                self.order = Order::NoFit;
            }
            let mut all_static = !all.is_empty();
            if all_static {
                for i in 0..all.len() {
                    if self.methods[all[i] as usize].flags & STAT != 0 {
                        all_static = false;
                        break;
                    }
                }
            }
            if matches!(place, Place::Class(_)) && all_static {
                self.error(E::NonStatic, at);
            }
            // A generic call can still rule out a target by the class of its result.
            if let [m] = all.as_slice() {
                let m = *m;
                let (mflags, mvars, mret) = {
                    let method = &self.methods[m as usize];
                    (method.flags, !method.vars.is_empty(), method.ret)
                };
                if self.types_of(m).len() == args.len() && mflags & VARIABLE == 0 {
                    for i in 0..args.len() {
                        let a = args[i];
                        let to = self.types_of(m)[i];
                        if self.result_conflicts(a, to) {
                            self.misfits.push((if mvars { E::Incompatible } else { E::CannotApply }, n));
                            return ERR;
                        }
                    }
                }
                if mvars && matches!(self.types[mret as usize], Kind::Of(..)) {
                    self.marks[n] |= RECOVERED;
                    self.need[n] = self.erased(mret);
                }
            }
            return ERR;
        }
        if all.is_empty() {
            let site = if class == NONE { self.env.class } else { class };
            if self.known_member(site, name) {
                return self.todo("this method of the library", n);
            }
            let plain = matches!(self.kind(q.min(n)), This | Super) && q != NOWHERE || self.nameless(q, place);
            let e = self.unknown(site);
            let e = match (plain || e == E::ResolveType, given.types.is_empty()) {
                (true, true) => E::ResolveArgs,
                (true, _) => E::ResolveParams,
                (_, true) => E::CannotResolveArgs,
                _ => E::CannotResolveParams,
            };
            return self.error(e, at);
        }
        // An array's own `clone` is public.
        let copies = array != ERR && name == self.words.clone && args.is_empty();
        let picked = if copies {
            Pick::One(self.seen_method(all[0], on), false)
        } else {
            let site = match place {
                // What a class inherits it can use through `super`.
                Place::Super(_) => NONE,
                _ if class == NONE => self.env.class,
                _ => class,
            };
            self.pick(&all, args, site, on, &given)
        };
        if matches!(picked, Pick::One(..)) && class != NONE && self.print_plain(n, class, name, args) {
            return T_VOID;
        }
        let settled = self.settle(picked, args, at, n, &given);
        for i in 0..given.basic.len() {
            self.error(E::TypeNeeded, given.basic[i]);
        }
        let Some(Seen { mut m, gives: mut ret, .. }) = settled else {
            return ERR;
        };
        // `javac` calls a default method through the class, where the JVM finds a private method of a superclass with
        // the same descriptor first.
        if class != NONE && !self.has(class, FACE) && self.methods[m as usize].flags & DEFAULTS != 0 {
            let ret = self.methods[m as usize].ret;
            let mut c = class;
            while c != NONE {
                let mut o = self.method_of.get(name as usize).copied().unwrap_or(NONE);
                while o != NONE {
                    let ox = &self.methods[o as usize];
                    let (owner, flags, oret, next) = (ox.class, ox.flags, ox.ret, ox.next);
                    if owner == c && flags & (PRIV | STAT) == PRIV && oret == ret && self.same_erasure(o, m) {
                        self.sym[n] = o;
                        m = o;
                        c = NONE;
                        break;
                    }
                    o = next;
                }
                if c != NONE {
                    c = self.classes[c as usize].sup
                }
            }
        }
        let x = &self.methods[m as usize];
        let (flags, owner) = (x.flags, x.class);
        if let Some(e) = self.private_through(place, flags) {
            return self.error(e, at);
        }
        if owner == OBJECT && name == self.words.get_class && args.is_empty() {
            // The class of a value is that of its type or one below it.
            let known = self.erased(if array == ERR { on } else { array });
            let below = self.wild(EXTENDS, known);
            ret = self.generic(self.base(ret), &[below])
        }
        let e = match place {
            Place::Class(_) if flags & STAT == 0 => E::NonStatic,
            Place::Super(_) if flags & ABS != 0 => E::AbstractCall,
            Place::Value(_) | Place::Super(_) if flags & STAT != 0 && self.has(owner, FACE) => E::StaticInterfaceCall,
            Place::Super(c) if self.has(c, FACE) && self.replaced_for(m, c) => E::DefaultCall,
            _ if alone && flags & STAT == 0 && class != NONE => {
                self.at_level(n, class);
                if l.stat {
                    E::NonStatic
                } else if l.early && class != self.env.class {
                    self.lowered.push((E::OuterInScope, self.pos(at)));
                    return ret;
                } else if l.early {
                    E::EarlyUse
                } else {
                    return ret;
                }
            }
            _ => {
                if matches!(place, Place::Super(_)) {
                    self.marks[n] |= EXACT
                }
                return if copies { array } else { ret };
            }
        };
        if matches!(e, E::StaticInterfaceCall | E::DefaultCall) {
            self.error_at(e, n)
        } else {
            self.error(e, at)
        };
        ret
    }
    /// `IO.print` and `IO.println` take an object; for a primitive we call our own method for its type.
    fn print_plain(&mut self, n: usize, class: u32, name: u32, args: &[usize]) -> bool {
        let &[a] = args else { return false };
        let t = self.ty[a];
        if !primitive(t) || self.kind(a) == SwitchExpr {
            return false;
        }
        let on = if t < T_INT && t != T_CHAR { T_INT } else { t };
        self.read(class);
        let mut m = self.method_of[name as usize];
        while m != NONE {
            let x = &self.methods[m as usize];
            if x.class == class && self.hidden(class, x.flags) && self.types_of(m) == [on] {
                self.sym[n] = m;
                return true;
            }
            m = x.next
        }
        false
    }
}
