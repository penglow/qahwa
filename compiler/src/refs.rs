//! Method references: `String::length`, `x::equals`, `super::m`, `ArrayList::new`, `int[]::new`.
//!
//! What is in front and whether there is a method of that name is checked where the reference stands. If only one
//! method can be meant, the reference has types like a lambda with typed parameters. Otherwise it waits until the types
//! of its parameters are known.
use crate::check::*;
use crate::declare::Named;
use crate::errors::Error as E;
use crate::fold::*;
use crate::generic::EXTENDS;
use crate::lambda::Made;
use crate::resolve::{Fits, Given, Pick, Place, Seen};
use crate::tree::*;
use alloc::vec::Vec;

/// In a list of arguments: not a node but the type of a value.
pub const TYPED: usize = 1 << (usize::BITS - 1);

pub struct Ref {
    pub node: usize,
    /// The type in front, or that of the value or class in front; for an array, that array.
    pub on: Ty,
    /// The class whose methods count, for private and protected ones.
    site: u32,
    /// Is there a type in front, not a value?
    pub stat: bool,
    pub new: bool,
    given: Vec<Ty>,
    all: Vec<u32>,
    /// Can it mean only one method?
    exact: bool,
    /// The method, once it is known, and whether the first parameter is the object it is called on, and whether the
    /// last ones go into an array.
    pub found: Option<(Seen, bool, bool)>,
    /// What the method gives, and the type of the array for the last arguments.
    pub gives: Ty,
    pub list: Ty,
    pub made: Made,
}

impl Checker<'_, '_> {
    pub fn ref_at(&self, n: usize) -> Option<usize> {
        (matches!(self.kind(n), MethodRef | NewRef) && self.sym[n] != NONE).then(|| self.sym[n] as usize)
    }
    /// Reads a reference as far as nothing about its target is needed.
    pub fn reference(&mut self, n: usize) -> Ty {
        let new = self.kind(n) == NewRef;
        self.type_notes(n);
        let (from, to) = self.open(n);
        let mut i = from;
        while i < to && self.kind(self.kids[i]) == Anno {
            i += 1;
        }
        let (q, given) = (self.kids[i], if to - i > 1 { self.kids[to - 1] } else { NOWHERE });
        self.done(from);
        let (on, stat) = if matches!(self.kind(q), TyPrim | TyArray | TyName | TyQual | TyArgs) {
            let t = self.type_of(q);
            self.validate(q);
            (t, true)
        } else {
            match self.site(q, false) {
                Place::Value(_) if new => (self.error_at(E::TypeNeeded, n), false),
                Place::Value(t) => (self.capture(t), false),
                Place::Class(c) => {
                    if new && self.kind(q) == Name && matches!(self.find_class(self.word(self.tok(q))), Named::Var(_)) {
                        return self.error_at(E::TypeNeeded, n);
                    }
                    if self.kind(q) == Name
                        && let Named::Var(v) = self.find_class(self.word(self.tok(q)))
                    {
                        (self.g.vars[v as usize].ty, true)
                    } else {
                        let around = self.args_around(c);
                        let x = &self.classes[c as usize];
                        let whole = new && x.own == 0 && !around.is_empty();
                        (if whole { self.generic(c, &around) } else { x.ty }, true)
                    }
                }
                p @ Place::Super(_) => (self.site_type(p), false),
                _ => (ERR, false),
            }
        };
        let types = self.given(given).types;
        if on == ERR {
            return ERR;
        }
        if new && self.has_wildcard(q) {
            return self.error(E::TypeNeeded, self.type_place(q));
        }
        let array = matches!(self.types[on as usize], Kind::Array(_));
        let class = self.base(on);
        // Either the class or its constructor can leave its type arguments open, not only one of them.
        if new && !types.is_empty() && self.is_raw(on) {
            return self.error(E::InvalidRef, self.type_place(q));
        }
        if class == NONE {
            return self.error_at(if new { E::TypeNeeded } else { E::InvalidRef }, n);
        }
        if new && array {
            if !self.reifiable(on) {
                return self.error(E::GenericArray, self.tok(q));
            }
        } else if new {
            if self.is_enum(class) {
                return self.error(E::CannotCreateEnum, self.type_place(q));
            }
            if self.has(class, ABS) {
                return self.error(E::CannotCreate, self.type_place(q));
            }
        }
        let name = if new { self.words.init } else { self.word(self.tok(n)) };
        let all = match new {
            true if array => Vec::new(),
            true => self.constructors(class),
            _ => self.methods_in(class, name, on),
        };
        if all.is_empty() && !(new && array) {
            if self.known_member(class, name) {
                return self.todo("this method of the library", n);
            }
            return self.error_at(E::InvalidRef, n);
        }
        let exact = new && array
            || all.len() == 1 && self.methods[all[0] as usize].flags & VARIABLE == 0 && !(stat && self.is_raw(on)) && {
                !types.is_empty() || self.methods[all[0] as usize].vars.is_empty()
            };
        self.sym[n] = self.refs.len() as u32;
        self.refs.push(Ref {
            node: n,
            on,
            site: if self.kind(q) == Super { NONE } else { class },
            stat,
            new,
            given: types,
            all,
            exact,
            found: None,
            gives: ERR,
            list: ERR,
            made: Made::default(),
        });
        T_MIXED
    }
    /// Could a method of this name have as many parameters as the one that the reference stands for?
    pub fn arity_fits(&self, id: usize, count: usize) -> bool {
        let r = &self.refs[id];
        // There is no method behind `int[]::new`.
        if r.all.is_empty() {
            return count == 1;
        }
        for &m in &r.all {
            let x = &self.methods[m as usize];
            let own = x.params.1 - x.params.0;
            let fits = |n: usize| n == own || x.flags & VARIABLE != 0 && n + 1 >= own;
            let inst = x.flags & STAT == 0 && !r.new;
            if if inst && r.stat { count > 0 && fits(count - 1) } else { fits(count) } {
                return true;
            }
        }
        false
    }
    /// Does a reference fit the parameter `to` of a method, as far as this counts for the choice?
    pub fn accepts_ref(&mut self, id: usize, to: Ty) -> Fits {
        if self.open_var(to).is_some() {
            return Fits::Yes;
        }
        let Some(f) = self.function(to, None) else { return Fits::No };
        let count = f.params.1 - f.params.0;
        let yes = if self.refs[id].exact { self.apply_ref(id, f) } else { self.arity_fits(id, count) };
        if yes { Fits::Yes } else { Fits::No }
    }
    /// Finds the method for these types of parameters, and notes what this says about open type arguments.
    fn apply_ref(&mut self, id: usize, f: Seen) -> bool {
        // The search has nothing to do with the open type arguments of the call around it.
        let start = self.mark();
        let start = core::mem::replace(&mut self.g.start, start);
        let ok = self.find_for_ref(id, f);
        self.g.start = start;
        ok
    }
    fn find_for_ref(&mut self, id: usize, f: Seen) -> bool {
        let r = &self.refs[id];
        let (on, stat, new, site, all) = (r.on, r.stat, r.new, r.site, r.all.clone());
        let mut args = Vec::with_capacity(f.params.1 - f.params.0);
        for i in f.params.0..f.params.1 {
            args.push(TYPED | self.params[i] as usize)
        }
        if new && matches!(self.types[on as usize], Kind::Array(_)) {
            return args.len() == 1 && self.accepts(args[0], T_INT) != Fits::No && (f.ret == T_VOID || self.agrees(on, f.ret) != Fits::No);
        }
        let class = self.base(on);
        let types = r.given.clone();
        let given = Given {
            types,
            // In a class below a raw one, the inner classes of that are raw, too.
            diamond: new && self.is_raw(on) && self.classes[class as usize].params.len() == self.classes[class as usize].own + self.args_around(class).len(),
            ..Given::default()
        };
        let on = if given.diamond {
            let around = self.args_around(class);
            self.any_of(class, &around, self.tok(self.refs[id].node))
        } else {
            on
        };
        if self.methods[all[0] as usize].name == self.words.clone && matches!(self.types[on as usize], Kind::Array(_)) {
            // An array's own `clone` is public.
            let mut fits = args.len() == usize::from(stat);
            if fits {
                for &a in &args {
                    if self.accepts(a, on) == Fits::No {
                        fits = false;
                        break;
                    }
                }
            }
            self.refs[id].found = Some((self.seen_method(all[0], on), stat, false));
            return fits && (f.ret == T_VOID || self.agrees(on, f.ret) != Fits::No);
        }
        let (mut one, mut unbound) = (None, false);
        let is_static = |c: &Self, s: &Seen| c.methods[s.m as usize].flags & STAT != 0;
        if let Pick::One(s, spread) = self.pick(&all, &args, site, on, &given) {
            one = Some((s, spread))
        }
        if stat && !new {
            let static_one = one.take().filter(|s| is_static(self, &s.0));
            let mut second = None;
            if let Some(&first) = args.first() {
                let t = (first & !TYPED) as Ty;
                let mark = self.mark();
                let fits = self.assignable(t, on) && self.consistent();
                let above = if self.is_raw(on) { self.super_type(t, class) } else { on };
                let above = if above == ERR { on } else { self.capture(above) };
                if fits
                    && let Pick::One(s, spread) = self.pick(&all, &args[1..], site, above, &given)
                    && !is_static(self, &s)
                {
                    second = Some((s, spread))
                }
                if second.is_none() || static_one.is_some() {
                    self.undo(mark)
                }
            }
            unbound = second.is_some();
            if unbound && static_one.is_some() {
                return false;
            }
            one = static_one.or(second)
        } else if !new {
            one = one.filter(|s| !is_static(self, &s.0))
        }
        let Some((s, spread)) = one else { return false };
        if self.refs[id].stat && !self.refs[id].new && matches!(self.types[on as usize], Kind::Of(..)) && self.methods[s.m as usize].flags & STAT != 0 {
            let n = self.refs[id].node;
            let q = if self.refs[id].given.is_empty() { n - 1 } else { self.p.tree.before(n - 1) };
            let at = self.type_place(q);
            self.error(E::InvalidRef, at);
            return true;
        }
        self.begin(s);
        let rest = &args[usize::from(unbound)..];
        for i in 0..rest.len() {
            let to = self.parameter(s.asks, i, spread);
            if self.accepts(rest[i], to) == Fits::No {
                return false;
            }
        }
        self.refs[id].found = Some((s, unbound, spread));
        if spread {
            self.refs[id].list = self.params[s.asks.1 - 1]
        }
        if f.ret == T_VOID {
            return true;
        }
        let mut ret = s.gives;
        let x = &self.methods[s.m as usize];
        if x.class == OBJECT && x.name == self.words.get_class {
            let known = if unbound { (args[0] & !TYPED) as Ty } else { on };
            let known = self.erased(known);
            let below = self.wild(EXTENDS, known);
            ret = self.generic(self.base(ret), &[below])
        }
        let ret = self.capture(ret);
        self.refs[id].gives = ret;
        ret != T_VOID && self.agrees(ret, f.ret) != Fits::No
    }
    /// Gives a reference its type, or lets it wait. Returns false after an error.
    pub fn fit_ref(&mut self, id: usize, to: Ty) -> bool {
        let n = self.refs[id].node;
        self.ty[n] = to;
        if self.refs[id].exact && self.open_var(to).is_none() {
            return self.fit_ref_now(id, to);
        }
        self.wait(n, to);
        true
    }
    pub fn fit_ref_now(&mut self, id: usize, to: Ty) -> bool {
        let n = self.refs[id].node;
        let mark = self.mark();
        let f = match self.function(to, None) {
            Some(f) if self.apply_ref(id, f) => f,
            _ => {
                self.undo(mark);
                self.error_at(E::Incompatible, n);
                self.ty[n] = ERR;
                return false;
            }
        };
        if !(f.ret != T_VOID && self.is_open(f.ret)) {
            // Its own type arguments do not concern anybody else.
            let vars = self.g.free[mark.free..].to_vec();
            if !self.solve(&vars) {
                self.error_at(E::Incompatible, n);
                return false;
            }
        }
        if let Some((s, ..)) = self.refs[id].found {
            if self.refs[id].new {
                let tok = crate::parse::place(&self.p.tree, n);
                self.captured_by(self.methods[s.m as usize].class, true, tok, tok)
            }
            if self.methods[s.m as usize].flags & ABS != 0 && self.refs[id].site == NONE {
                self.error_at(E::AbstractCall, n);
            }
            let array = matches!(self.types[s.on as usize], Kind::Array(_));
            let given = Given {
                types: self.refs[id].given.clone(),
                ..Given::default()
            };
            let mut thrown = if array { Vec::new() } else { self.thrown_by(s, &given) };
            for t in &mut thrown {
                if let Some(v) = self.open_var(*t) {
                    let v = &self.g.vars[v as usize];
                    *t = if v.lower == T_NULL { self.erased(v.upper) } else { v.lower }
                }
            }
            if !self.lambda_bounds(f, thrown) {
                self.error_at(E::RefThrows, n);
            }
        }
        true
    }
    /// Is `a` a better type for this reference than `b`, given that their parameters are the same?
    pub fn better_ref(&mut self, id: usize, r: Ty, s: Ty) -> bool {
        let r0 = &self.refs[id];
        if !r0.exact {
            return false;
        }
        let gives = match r0.all.first() {
            Some(m) if !r0.new => self.methods[*m as usize].ret,
            _ => T_OBJECT,
        };
        match (primitive(r), primitive(s)) {
            (true, false) => primitive(gives),
            (false, true) => !primitive(gives),
            _ => false,
        }
    }
    /// Says that the lambda or reference `n` has to wait for the types of its parameters.
    pub fn let_wait(&mut self, n: usize) {
        if let Some(id) = self.ref_at(n) {
            self.refs[id].exact = false
        }
        if let Some(id) = self.lambda_at(n) {
            self.lambdas[id].joins = true
        }
    }
    pub fn is_exact(&self, id: usize) -> bool {
        self.refs[id].exact
    }
}
