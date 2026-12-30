//! Lambdas: the method that one stands for, its body, and when that is looked at.
//!
//! The body of every lambda is checked once. If its parameters have types, or if it has none, that happens where the
//! lambda stands, and its results stay open like the arguments of a call. Otherwise the lambda waits in a list until
//! the types of its parameters are known, together with what was visible around it.
use crate::check::*;
use crate::errors::Error as E;
use crate::expr::rotate_errors;
use crate::fold::*;
use crate::generic::{ANY, EXTENDS, find_u32, has_u32};
use crate::infer::{Mark, Rel};
use crate::literal::Value;
use crate::resolve::{Fits, Held, Seen};
use crate::tok::*;
use crate::tree::*;
use crate::{flow, thrown};
use alloc::vec::Vec;

pub struct Lambda {
    pub node: usize,
    /// The types of its parameters if they are written down, in `Checker::params`.
    typed: Option<(usize, usize)>,
    /// Does it wait although it has those, because something next to it does?
    pub joins: bool,
    /// Can it stand for a method without a result, and for one with a result?
    nothing: bool,
    value: bool,
    /// Did a method that could be meant see that it is neither of the two?
    neither: bool,
    /// Can its block end without a `return`?
    ends: bool,
    checked: bool,
    /// Did a result not fit the call that the lambda is an argument of?
    misfit: bool,
    /// Were the results compared with the type while the body was checked?
    compared: bool,
    /// How many errors there were between its parameters and its body.
    errors: usize,
    /// What is visible where it stands, until it waits or is checked.
    env: Option<Env>,
    /// The values it can give, and each `return` without one.
    results: Vec<usize>,
    pub made: Made,
}
/// What the code for a lambda or a method reference needs.
pub struct Made {
    /// Its type with type arguments.
    pub to: Ty,
    /// The class of its objects, or `NONE`.
    pub class: u32,
    /// The name of its method in stack traces, or `NONE`.
    pub name: u32,
    /// Is it in the code of a constructor?
    pub starts: bool,
}
impl Default for Made {
    fn default() -> Made {
        Made {
            to: ERR,
            class: NONE,
            name: NONE,
            starts: false,
        }
    }
}
/// A lambda or method reference that waits for the types of its parameters.
pub struct Wait {
    node: usize,
    to: Ty,
    /// The same as it was at first, before anything was known.
    first: Ty,
    env: Env,
    /// The call it is an argument of, or `NOWHERE`.
    call: usize,
}

impl Lambda {
    /// One of the library, which is checked.
    pub fn stored(node: usize, to: Ty, name: u32) -> Lambda {
        Lambda {
            node,
            typed: None,
            joins: false,
            nothing: false,
            value: false,
            neither: false,
            ends: false,
            checked: true,
            misfit: false,
            compared: false,
            errors: 0,
            env: None,
            results: Vec::new(),
            made: Made { to, name, ..Made::default() },
        }
    }
}

impl Checker<'_, '_> {
    /// The `Params` or `Param` of a lambda, and its body.
    pub fn lambda_parts(&self, n: usize) -> (usize, usize) {
        (self.p.tree.before(n - 1) - 1, n - 1)
    }
    /// The nodes of its parameters.
    pub fn lambda_params(&self, n: usize) -> Vec<usize> {
        let list = self.lambda_parts(n).0;
        let mut all = Vec::new();
        if self.kind(list) == Params {
            self.p.tree.children(list, &mut all)
        } else {
            all.push(list)
        }
        all
    }
    pub fn lambda_at(&self, n: usize) -> Option<usize> {
        (self.kind(n) == Lambda && self.sym[n] != NONE).then(|| self.sym[n] as usize)
    }

    // ---- the method it stands for ----

    /// The one method that a class which implements this interface has to have, or `NONE`.
    pub fn single(&mut self, class: u32) -> u32 {
        for i in 0..self.g.singles.len() {
            if self.g.singles[i].0 == class {
                return self.g.singles[i].1;
            }
        }
        self.read(class);
        let x = &self.classes[class as usize];
        if x.sort & IS_SEALED != 0 {
            self.g.singles.push((class, NONE));
            return NONE;
        }
        let mut found: Vec<u32> = Vec::new();
        if x.flags & FACE != 0 || x.name == NONE && x.sup == OBJECT {
            let mut names = Vec::new();
            for i in 0..self.methods.len() {
                let m = &self.methods[i];
                if m.flags & ABS != 0 && has_u32(&self.above[class as usize], m.class) && !has_u32(&names, m.name) {
                    names.push(m.name)
                }
            }
            for ni in 0..names.len() {
                let name = names[ni];
                let methods = self.methods_in(class, name, ERR);
                for mi in 0..methods.len() {
                    let m = methods[mi];
                    if self.methods[m as usize].flags & ABS != 0 && !self.of_object(m, class) {
                        found.push(m)
                    }
                }
            }
        }
        // Of several, one must be able to replace the others.
        let mut one = NONE;
        for i in 0..found.len() {
            let m = found[i];
            let mut ok = true;
            for j in 0..found.len() {
                let o = found[j];
                if !(m == o || self.same_signature(m, o, class) && self.result_fits(m, o, class)) {
                    ok = false;
                    break;
                }
            }
            if ok {
                one = m;
                break;
            }
        }
        self.g.singles.push((class, one));
        one
    }
    /// Reports `@FunctionalInterface` in front of something else.
    pub fn promised(&mut self, class: u32) {
        let node = self.classes[class as usize].node;
        if self.classes[class as usize].implicit {
            return;
        }
        let func = self.library_class(self.words.lang, "FunctionalInterface");
        if let Some(n) = self.has_note(node, func)
            && self.single(class) == NONE
        {
            self.error(E::NotFunctional, self.tok(n));
        }
    }
    /// Has every object this method already?
    fn of_object(&mut self, m: u32, class: u32) -> bool {
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let next = x.next;
            if x.class == OBJECT && x.flags & PUB != 0 && self.same_signature(m, o, class) {
                return true;
            }
            o = next
        }
        false
    }
    /// The method that a lambda of the type `t` stands for, with the types it has there. `typed` are those that the
    /// lambda names; whether these fit the wildcards of `t` does not count for the choice of a method.
    pub fn function(&mut self, t: Ty, typed: Option<(usize, usize)>) -> Option<Seen> {
        let (Kind::Class(class) | Kind::Of(class, _) | Kind::Mix(class)) = *self.types.get(t as usize)? else {
            return None;
        };
        let m = match self.single(class) {
            NONE => return None,
            m => m,
        };
        // In the place of a wildcard comes its bound.
        let mut args = self.args(t).to_vec();
        let mut wild = false;
        for i in 0..args.len() {
            let Kind::Wild(mode, of) = self.types[args[i] as usize] else { continue };
            wild = true;
            let upper = self.g.vars[self.classes[class as usize].params[i] as usize].upper;
            // `T extends Comparable<T>` says nothing about a wildcard.
            let fixed = upper == T_OBJECT || {
                let params = self.classes[class as usize].params.clone();
                let other = alloc::vec![T_OBJECT; params.len()];
                self.subst(upper, &params, &other) == upper
            };
            args[i] = match mode {
                ANY if !fixed => T_OBJECT,
                ANY => upper,
                _ => of,
            };
            if mode == EXTENDS && fixed && !self.is_open(of) {
                args[i] = match self.both(of, upper) {
                    ERR => of,
                    t => t,
                }
            }
        }
        // If there was one, everything that the lambda says counts more.
        if let Some((from, to)) = typed
            && wild
        {
            let this = self.this_type(class);
            let s = self.seen_method(m, this);
            if to - from != s.params.1 - s.params.0 {
                return None;
            }
            for j in 0..(to - from).min(s.params.1 - s.params.0) {
                let (own, t) = (self.params[s.params.0 + j], self.params[from + j]);
                if let Some(i) = find_u32(self.args(this), own) {
                    if primitive(t) {
                        return None;
                    }
                    args[i] = if t == ERR { args[i] } else { t }
                }
            }
        }
        let on = if wild { self.generic(class, &args) } else { t };
        let mut bounded = false;
        for i in 0..self.classes[class as usize].params.len() {
            let v = self.classes[class as usize].params[i];
            if self.g.vars[v as usize].upper != T_OBJECT {
                bounded = true;
                break;
            }
        }
        if wild && bounded && !self.is_open(on) && self.out_of_bounds(on).is_some() {
            return None;
        }
        Some(self.seen_method(m, on))
    }
    /// The method that a lambda or reference with a type stands for.
    pub fn stands_for(&mut self, n: usize) -> Option<Seen> {
        let typed = match self.lambda_at(n) {
            Some(id) => self.lambdas[id].typed,
            None => None,
        };
        let to = self.function_of(n).to;
        self.function(to, typed)
    }
    /// The same, if the lambda has as many parameters.
    fn function_for(&mut self, id: usize, t: Ty) -> Option<Seen> {
        let count = self.lambda_params(self.lambdas[id].node).len();
        let f = self.function(t, self.lambdas[id].typed)?;
        (f.params.1 - f.params.0 == count && self.vars_in(f.m, f.on).is_empty()).then_some(f)
    }
    /// What the method that a lambda stands for can throw.
    pub fn lambda_throws(&mut self, n: usize) -> Vec<Ty> {
        match self.function(self.ty[n], None) {
            Some(f) => self.throws_on(f.m, f.on),
            None => Vec::new(),
        }
    }

    // ---- where it stands ----

    /// Reads a lambda. One with typed parameters is checked now.
    pub fn lambda(&mut self, n: usize) -> Ty {
        let (list, body) = self.lambda_parts(n);
        let id = self.lambdas.len();
        let mut target = T_MIXED;
        for i in 0..self.targets.len() {
            if self.targets[i].0 == n {
                target = self.targets[i].1;
                break;
            }
        }
        let block = self.kind(body) == Block;
        let written = self.written(n);
        let mut typed = None;
        if written {
            let from = self.params.len();
            self.param_types(list, false, false);
            typed = Some((from, self.params.len()))
        }
        if !written && self.kind(list) == Params {
            let (from, to) = self.open(list);
            let mut i = from;
            while i < to {
                let p = self.kids[i];
                if self.kind(p) == Param {
                    let _ = self.notes_of(p, crate::notes::T_PARAM, true);
                }
                i += 1;
            }
            self.done(from);
        }
        self.sym[n] = id as u32;
        self.lambdas.push(Lambda {
            node: n,
            typed,
            joins: false,
            nothing: !block && self.is_statement(body),
            value: true,
            neither: false,
            ends: false,
            checked: false,
            misfit: false,
            compared: false,
            errors: 0,
            env: if typed.is_none() { Some(self.env.clone()) } else { None },
            results: Vec::new(),
            made: Made::default(),
        });
        if let Some((from, to)) = typed {
            let types = self.params[from..to].to_vec();
            // Where the type is known, `javac` compares each result with it when it comes to it.
            let ret = match target {
                T_MIXED => T_MIXED,
                t => match self.function(t, typed) {
                    Some(f) if self.vars_in(f.m, f.on).is_empty() => f.ret,
                    _ => T_MIXED,
                },
            };
            self.lambdas[id].compared = ret != T_MIXED;
            self.lambda_body(id, &types, ret, false);
        }
        if block {
            let (mut gives, mut leaves) = (false, false);
            let (mut i, end) = (body, body - self.p.tree.size(body));
            while i > end {
                gives |= self.kind(i) == Return;
                leaves |= self.kind(i) == ReturnVoid;
                i -= if matches!(self.kind(i), Lambda | Body | LocalClass) {
                    self.p.tree.size(i)
                } else {
                    1
                }
            }
            if typed.is_none() {
                self.lambdas[id].ends = flow::completes(self, body)
            }
            let l = &mut self.lambdas[id];
            l.nothing = !gives;
            l.value = !leaves && !l.ends
        }
        T_MIXED
    }
    /// Has a lambda types for all its parameters?
    fn written(&mut self, n: usize) -> bool {
        let list = self.lambda_parts(n).0;
        self.kind(list) == Params && {
            let last = list - 1;
            // The names alone have no nodes inside; `var` is as good as no type.
            self.p.tree.size(list) == 1 || self.p.tree.size(last) > 1 && !self.infers(last)
        }
    }
    /// The values that a lambda gives, also if it was not checked yet.
    fn given_back(&self, n: usize) -> Vec<usize> {
        let body = self.lambda_parts(n).1;
        if self.kind(body) != Block {
            return alloc::vec![body];
        }
        let (mut all, mut i, end) = (Vec::new(), body, body - self.p.tree.size(body));
        while i > end {
            if self.kind(i) == Return {
                all.push(i - 1)
            }
            i -= if matches!(self.kind(i), Lambda | Body | LocalClass) {
                self.p.tree.size(i)
            } else {
                1
            }
        }
        all
    }
    /// Is the type of this parameter `var`?
    fn infers(&mut self, p: usize) -> bool {
        let (from, to) = self.open(p);
        let mut yes = false;
        for i in from..to {
            if self.kind(self.kids[i]) == TyName && self.word(self.tok(self.kids[i])) == W_VAR {
                yes = true;
                break;
            }
        }
        self.done(from);
        yes
    }
    /// Can this expression be a statement?
    fn is_statement(&self, n: usize) -> bool {
        matches!(self.kind(n), Call | New | Assign | AssignOp | PreInc | PostInc) && self.p.tree.open_paren(n).is_none()
    }
    /// Reports each block among these arguments that can be used neither as a method with a result nor as one without.
    /// `javac` sees this only when it compares it with the parameter of a method.
    pub fn report_neither(&mut self, args: &[usize]) {
        for i in 0..args.len() {
            let a = args[i];
            if let Some(id) = self.lambda_at(a) {
                if core::mem::take(&mut self.lambdas[id].neither) {
                    self.error(E::LambdaNeither, self.tok(a - 1));
                }
            } else if let Some(parts) = self.values_of(a) {
                self.report_neither(&parts)
            }
        }
    }
    /// Does a lambda fit the parameter `to` of a method, as far as this counts for the choice?
    pub fn accepts_lambda(&mut self, id: usize, to: Ty) -> Fits {
        if self.open_var(to).is_some() {
            return Fits::Yes;
        }
        let Some(f) = self.function_for(id, to) else { return Fits::No };
        if !self.has_result(id, f) {
            return Fits::No;
        }
        let l = &self.lambdas[id];
        if let Some((from, _)) = l.typed {
            let results = l.results.clone();
            // What the lambda says counts also if it is not what the wildcards allow, which is reported later.
            if !self.args(to).is_empty() {
                self.assignable(f.on, to);
            }
            if !self.same_types(from, f) {
                return Fits::No;
            }
            if f.ret != T_VOID {
                for i in 0..results.len() {
                    if !self.gives(results[i], f.ret) {
                        return Fits::No;
                    }
                }
            }
        }
        Fits::Yes
    }
    fn has_result(&self, id: usize, f: Seen) -> bool {
        let l = &self.lambdas[id];
        if f.ret == T_VOID { l.nothing } else { l.value }
    }
    /// Is there a lambda or a reference among the values of `n` that says nothing before the types of its parameters
    /// are known, if they are for a `to`? A result counts if it is for an interface with one method too.
    pub fn waits_for_types(&mut self, n: usize, to: Ty) -> bool {
        match (self.lambda_at(n), self.ref_at(n)) {
            (Some(_), _) | (_, Some(_)) if self.open_var(to).is_some() => true,
            (Some(id), _) => {
                let l = &self.lambdas[id];
                let (typed, results) = (l.typed, l.results.clone());
                if typed.is_none() {
                    return true;
                }
                match self.function(to, None) {
                    Some(f) => {
                        for i in 0..results.len() {
                            if self.waits_for_types(results[i], f.ret) {
                                return true;
                            }
                        }
                        false
                    }
                    None => false,
                }
            }
            (_, Some(id)) => !self.is_exact(id),
            _ => match self.values_of(n) {
                Some(parts) => {
                    for i in 0..parts.len() {
                        if self.waits_for_types(parts[i], to) {
                            return true;
                        }
                    }
                    false
                }
                None => false,
            },
        }
    }
    /// Could the lambdas and references among the values of `n` be for `to`, by the number of their parameters and by
    /// whether they have a result?
    pub fn has_form(&mut self, n: usize, to: Ty) -> bool {
        if self.open_var(to).is_some() {
            return true;
        }
        if let Some(id) = self.lambda_at(n) {
            let Some(f) = self.function(to, None) else { return false };
            if f.params.1 - f.params.0 != self.lambda_params(n).len() {
                return false;
            }
            let l = &mut self.lambdas[id];
            l.neither |= f.ret != T_VOID && !l.nothing && !l.value;
            return self.has_result(id, f);
        }
        if let Some(id) = self.ref_at(n) {
            return match self.function(to, None) {
                Some(f) => self.arity_fits(id, f.params.1 - f.params.0),
                None => false,
            };
        }
        match self.values_of(n) {
            Some(parts) => {
                for i in 0..parts.len() {
                    if !self.has_form(parts[i], to) {
                        return false;
                    }
                }
                true
            }
            None => true,
        }
    }
    /// The same as `risky` for what a lambda gives, if its body is checked.
    pub fn risky_result(&mut self, n: usize, to: Ty) -> bool {
        let results = match self.lambda_at(n) {
            Some(id) => self.lambdas[id].results.clone(),
            None => Vec::new(),
        };
        if results.is_empty() {
            return false;
        }
        match self.function(to, None) {
            Some(f) if f.ret != T_VOID => {
                for i in 0..results.len() {
                    if self.risky(results[i], f.ret) {
                        return true;
                    }
                }
                false
            }
            _ => false,
        }
    }
    /// Are the types that a lambda names, from `from` on in `params`, those of the method?
    fn same_types(&mut self, from: usize, f: Seen) -> bool {
        for i in 0..f.params.1 - f.params.0 {
            let (a, b) = (self.params[from + i], self.params[f.params.0 + i]);
            if !(a == ERR || self.same(a, b)) {
                return false;
            }
        }
        self.consistent()
    }
    /// Can the result `n` be returned as a `to`?
    fn gives(&mut self, n: usize, to: Ty) -> bool {
        let small = unboxed(to);
        small < T_INT && self.ty[n] <= T_INT && matches!(self.value(n), Some(Value::Int(v)) if fits(v, small)) || self.accepts(n, to) != Fits::No
    }
    /// Is the interface `a` a better type for the argument `n` than `b`? Only a lambda with typed parameters can tell.
    pub fn better_function(&mut self, n: usize, a: Ty, b: Ty) -> bool {
        if let Some(parts) = self.values_of(n) {
            for i in 0..parts.len() {
                if !self.better_function(parts[i], a, b) {
                    return false;
                }
            }
            return true;
        }
        let (id, reference) = (self.lambda_at(n), self.ref_at(n));
        if self.waits_for_types(n, a) || self.waits_for_types(n, b) || id.is_none() && reference.is_none() || self.open_var(a).is_some() || self.open_var(b).is_some() {
            return false;
        }
        let typed = match id {
            Some(i) => self.lambdas[i].typed,
            None => None,
        };
        let (Some(f), Some(g)) = (self.function(a, typed), self.function(b, typed)) else {
            return false;
        };
        if f.params.1 - f.params.0 != g.params.1 - g.params.0 {
            return false;
        }
        if has_u32(&self.above[self.base(a) as usize], self.base(b)) || has_u32(&self.above[self.base(b) as usize], self.base(a)) {
            return false;
        }
        if !self.same_types(f.params.0, g) {
            return false;
        }
        let (r, s) = (f.ret, g.ret);
        if s == T_VOID || r != T_VOID && self.assignable(r, s) {
            return true;
        }
        let Some(id) = id else {
            return r != T_VOID
                && match reference {
                    Some(id) => self.better_ref(id, r, s),
                    None => false,
                };
        };
        let results = self.lambdas[id].results.clone();
        match (primitive(r), primitive(s)) {
            _ if r == T_VOID => false,
            (true, false) => {
                for i in 0..results.len() {
                    let e = results[i];
                    if !(self.stands_alone(e) && primitive(self.ty[e])) {
                        return false;
                    }
                }
                true
            }
            (false, true) => {
                for i in 0..results.len() {
                    let e = results[i];
                    if self.stands_alone(e) && primitive(self.ty[e]) {
                        return false;
                    }
                }
                true
            }
            (false, false) => {
                for i in 0..results.len() {
                    if !self.better_function(results[i], r, s) {
                        return false;
                    }
                }
                true
            }
            _ => false,
        }
    }
    /// Has this expression a type that does not depend on what it is given to?
    fn stands_alone(&mut self, n: usize) -> bool {
        self.ty[n] != T_MIXED && !self.is_open(self.ty[n])
    }

    // ---- once its type is known ----

    /// Gives a lambda its type, or lets it wait for that. Returns false after an error.
    pub fn fit_lambda(&mut self, id: usize, to: Ty) -> bool {
        let n = self.lambdas[id].node;
        self.ty[n] = to;
        if self.lambdas[id].typed.is_some() && !self.lambdas[id].joins && self.open_var(to).is_none() {
            return self.fit_typed(id, to);
        }
        self.wait(n, to);
        true
    }
    pub fn wait(&mut self, node: usize, to: Ty) {
        // The lambda around it may be left by now.
        let env = match self.lambda_at(node) {
            Some(id) => self.lambdas[id].env.take(),
            None => None,
        };
        let env = match env {
            Some(env) => env,
            None => self.env.clone(),
        };
        let call = self.asking;
        self.g.waits.push(Wait { node, to, first: to, env, call })
    }
    /// Compares a lambda whose body is checked with its type.
    fn fit_typed(&mut self, id: usize, to: Ty) -> bool {
        let n = self.lambdas[id].node;
        let f = match (self.function_for(id, to), self.lambdas[id].typed) {
            (Some(f), Some((from, _))) if self.same_types(from, f) && self.assignable(f.on, to) => f,
            _ => return self.no_function(id, to),
        };
        if self.lambdas[id].compared {
            return !self.lambdas[id].misfit;
        }
        let mut ok = true;
        let results = self.lambdas[id].results.clone();
        for ri in 0..results.len() {
            let r = results[ri];
            if self.kind(r) == ReturnVoid {
                if f.ret != T_VOID {
                    self.error(E::Incompatible, self.tok(r));
                    ok = false
                }
            } else if f.ret != T_VOID {
                ok &= self.fit(r, f.ret)
            } else if self.kind(r + 1) == Return || !self.is_statement(r) {
                if self.kind(r + 1) == Return {
                    self.error_before(E::Incompatible, r)
                } else if self.ty[r] != ERR {
                    self.error_at(E::Incompatible, r);
                }
                ok = false
            }
        }
        if ok && f.ret != T_VOID && self.lambdas[id].ends {
            self.error_at(E::Incompatible, n);
            ok = false
        }
        self.body_bounds(id, f);
        ok
    }
    /// Reports a lambda in the place of something that is no interface for it.
    fn no_function(&mut self, id: usize, to: Ty) -> bool {
        let n = self.lambdas[id].node;
        let (typed, known) = (self.lambdas[id].typed.is_some(), self.function(to, self.lambdas[id].typed).is_some());
        // `javac` reads types that are written before it looks for the method, and other parameters after that.
        if typed || known {
            self.recover_lambda(id)
        }
        let before = self.p.errors.len();
        self.error_at(E::Incompatible, n);
        if typed != known {
            // It finds this between the parameters and the body.
            let (at, from) = (self.pos(self.tok(n)), self.lambdas[id].errors.min(before));
            let mut first = before;
            for i in from..before {
                if self.p.errors[i].1 > at {
                    first = i;
                    break;
                }
            }
            let new = self.p.errors.len() - before;
            rotate_errors(&mut self.p.errors[first..], new)
        }
        self.recover_lambda(id);
        self.ty[n] = ERR;
        false
    }
    /// The checked exceptions of a body say what a type parameter after `throws` is. Are all others allowed?
    pub fn lambda_bounds(&mut self, f: Seen, thrown: Vec<Ty>) -> bool {
        let throws = self.throws_on(f.m, f.on);
        let (mut open, mut known) = (Vec::new(), Vec::new());
        for i in 0..throws.len() {
            let t = throws[i];
            if let Some(v) = self.open_var(t) { open.push(v) } else { known.push(t) }
        }
        let mut any = false;
        for i in 0..thrown.len() {
            let t = thrown[i];
            let later = self.open_var(t).is_some();
            let mut fits = later;
            if !fits && self.checked(t) {
                fits = true;
                for j in 0..known.len() {
                    if self.assignable(t, known[j]) {
                        fits = false;
                        break;
                    }
                }
            }
            if fits {
                any |= !later;
                for j in 0..open.len() {
                    let v = open[j];
                    self.bound(v, Rel::Below, t);
                }
            }
        }
        for i in 0..open.len() {
            let v = open[i];
            self.g.vars[v as usize].thrown |= !any
        }
        self.consistent();
        !any || !open.is_empty()
    }
    fn body_bounds(&mut self, id: usize, f: Seen) {
        let throws = self.throws_on(f.m, f.on);
        let mut any = false;
        for i in 0..throws.len() {
            if self.is_open(throws[i]) {
                any = true;
                break;
            }
        }
        if any {
            let thrown = thrown::body(self, self.lambdas[id].node);
            self.lambda_bounds(f, thrown);
        }
    }
    /// Checks the body of a lambda. `ret` is `T_MIXED` if the results are to stay open, `ERR` if nobody knows what they
    /// should be. If `quiet`, a result that does not fit is noted and not reported.
    fn lambda_body(&mut self, id: usize, params: &[Ty], ret: Ty, quiet: bool) {
        let n = self.lambdas[id].node;
        let body = self.lambda_parts(n).1;
        let depth = self.env.scope.len();
        let around = (self.env.lambda, self.env.ret, self.env.quiet, self.env.floor);
        self.env.floor = depth;
        self.jump(JumpKind::Lambda, NONE, n);
        (self.env.lambda, self.env.ret, self.env.quiet) = (id as u32 + 1, Some(ret), quiet);
        let kept = (
            self.order,
            core::mem::take(&mut self.postponed),
            self.written,
            self.g.start,
            core::mem::take(&mut self.misfits),
            core::mem::take(&mut self.binds),
        );
        let asking = core::mem::replace(&mut self.asking, NOWHERE);
        let deep = self.deep;
        self.lambdas[id].checked = true;
        let list = self.lambda_params(n);
        for i in 0..list.len() {
            let p = list[i];
            let leaf = p + 1 - self.p.tree.size(p);
            let fin = self.kind(leaf) == Mods && self.modifiers(self.tok(leaf)) >> FINAL & 1 != 0;
            let t = if i < params.len() { params[i] } else { ERR };
            self.local(p, t, PARAM | if fin { FIN } else { 0 });
        }
        if self.lambdas[id].typed.is_some() {
            self.void_params(self.lambda_parts(n).0)
        }
        self.lambdas[id].errors = self.p.errors.len();
        if self.kind(body) == Block {
            self.stmt(body);
            let ends = flow::completes(self, body);
            self.lambdas[id].ends = ends;
            if ends && !matches!(ret, ERR | T_VOID | T_MIXED) {
                self.lambdas[id].misfit = true;
                if !quiet {
                    self.error_at(E::Incompatible, n);
                }
            }
        } else {
            self.lambda_result(body)
        }
        self.leave(depth);
        self.env.jumps.pop();
        (self.env.lambda, self.env.ret, self.env.quiet, self.env.floor) = around;
        (self.order, self.postponed, self.written, self.g.start, self.misfits, self.binds) = kept;
        (self.asking, self.deep) = (asking, deep)
    }
    /// `return` in a lambda, or the expression that is its body.
    pub fn lambda_result(&mut self, r: usize) {
        let id = self.env.lambda as usize - 1;
        self.lambdas[id].results.push(r);
        let ret = self.env.ret.unwrap_or(ERR);
        if self.kind(r) == ReturnVoid {
            if !matches!(ret, ERR | T_VOID | T_MIXED) {
                self.lambdas[id].misfit = true;
                if !self.env.quiet {
                    self.error(E::Incompatible, self.tok(r));
                }
            }
            return;
        }
        if ret == T_MIXED {
            self.expr(r);
            return;
        }
        if ret == T_VOID {
            let wrong = self.kind(r + 1) == Return || !self.is_statement(r);
            if wrong && self.kind(r + 1) == Return && !self.env.quiet {
                self.error_before(E::Incompatible, r);
            }
            let lambda = self.holds_lambda(r);
            if lambda {
                self.expr(r);
                self.recover(r)
            }
            if lambda || self.known(r) != ERR && wrong {
                self.lambdas[id].misfit = true;
                if !self.env.quiet {
                    self.error_at(E::Incompatible, r);
                }
            }
            return;
        }
        if ret != ERR && !self.is_open(ret) && !self.env.quiet {
            return self.assign(r, ret);
        }
        let mark = self.mark();
        let t = self.expr(r);
        let parts = matches!(self.kind(r), Cond | SwitchExpr);
        if ret != ERR && (t != ERR || parts) {
            // If the call around the lambda takes the blame for a result, then also for one that is a lambda.
            let (asking, misfits) = (self.asking, self.misfits.len());
            if self.env.quiet {
                self.asking = r
            }
            let fits = self.quietly(|c| c.fit(r, ret));
            self.asking = asking;
            if !fits || !self.is_open(ret) && !self.close(r, mark) {
                self.lambdas[id].misfit = true
            }
            self.misfits.truncate(misfits)
        }
        if !self.is_open(ret) {
            self.give_up(r, mark)
        }
        self.bodies()
    }

    // ---- waiting ----

    /// The type with what is known by now about the type arguments in it.
    fn known_by_now(&mut self, t: Ty) -> Ty {
        let mut vars = Vec::new();
        self.mentions(t, &mut vars);
        let (mut from, mut to) = (Vec::new(), Vec::new());
        for i in 0..vars.len() {
            let v = vars[i];
            if let Some(t) = self.found(v) {
                from.push(v);
                to.push(t);
            }
        }
        self.subst(t, &from, &to)
    }
    /// The type arguments that must be known before the body of a waiting lambda can be checked.
    fn needed(&mut self, i: usize) -> Vec<u32> {
        let to = self.known_by_now(self.g.waits[i].to);
        self.g.waits[i].to = to;
        let mut vars = Vec::new();
        self.needs_for(self.g.waits[i].node, to, &mut vars);
        vars
    }
    /// The same for a value `n` that is for a `to`; for a lambda also what its results need.
    fn needs_for(&mut self, n: usize, to: Ty, vars: &mut Vec<u32>) {
        match self.kind(n) {
            Cond => {
                let (_, a, b) = self.arms(n);
                self.needs_for(a, to, vars);
                return self.needs_for(b, to, vars);
            }
            Lambda | MethodRef | NewRef => {}
            _ => return,
        }
        if self.open_var(to).is_some() {
            return self.mentions(to, vars);
        }
        let Some(f) = self.function(to, None) else { return };
        let lambda = self.kind(n) == Lambda;
        if lambda && self.lambda_params(n).len() != f.params.1 - f.params.0 {
            return;
        }
        let known = if lambda {
            let mut joins = false;
            if let Some(id) = self.lambda_at(n) {
                joins = self.lambdas[id].joins;
            }
            self.written(n) && !joins
        } else {
            match self.ref_at(n) {
                Some(id) => self.is_exact(id),
                None => false,
            }
        };
        if !known {
            for p in f.params.0..f.params.1 {
                self.mentions(self.params[p], vars)
            }
        }
        if lambda {
            let back = self.given_back(n);
            for i in 0..back.len() {
                self.needs_for(back[i], f.ret, vars)
            }
        }
    }
    /// Which of the lambdas that wait from `first` on is next: one that needs nothing, or else one whose needs do not
    /// depend on what another one gives.
    fn next_wait(&mut self, first: usize) -> usize {
        let count = self.g.waits.len() - first;
        let mut needs: Vec<Vec<u32>> = Vec::new();
        for i in 0..count {
            needs.push(self.needed(first + i));
            if needs[i].is_empty() {
                return first + i;
            }
        }
        // From the first one to what it depends on, and so on. In a circle the first one has to do.
        let (mut i, mut seen) = (0, alloc::vec![false; count]);
        while count > 1 && !core::mem::replace(&mut seen[i], true) {
            let all = self.leads_to(&needs[i]);
            let mut choice = None;
            for j in 0..count {
                if j == i {
                    continue;
                }
                let mut own = Vec::new();
                self.mentions(self.g.waits[first + j].to, &mut own);
                let mut gives = false;
                for k in 0..own.len() {
                    let v = own[k];
                    if has_u32(&all, v) && !has_u32(&needs[j], v) {
                        gives = true;
                        break;
                    }
                }
                if gives {
                    choice = Some(j);
                    break;
                }
            }
            match choice {
                Some(j) if seen[j] => return first,
                Some(j) => i = j,
                None => return first + i,
            }
        }
        first
    }
    /// Checks the lambdas that wait since `m`, in the expression `n`.
    pub fn run_waits(&mut self, n: usize, m: Mark) -> bool {
        let mut ok = true;
        while self.g.waits.len() > m.waits {
            let next = if ok { self.next_wait(m.waits) } else { m.waits };
            let vars = self.needed(next);
            let mut w = self.g.waits.remove(next);
            ok = ok && self.solve(&vars);
            let to = if ok { self.known_by_now(w.to) } else { ERR };
            self.ty[w.node] = to;
            let env = core::mem::take(&mut w.env);
            let quiet = w.call != NOWHERE;
            if !self.in_env(env, |c| c.run(w.node, to, quiet)) && ok {
                ok = false;
                if quiet {
                    self.note_misfit(&w, n)
                }
            }
        }
        ok
    }
    /// Does something that returns false after an error, but forgets that error.
    pub fn quietly(&mut self, act: impl FnOnce(&mut Self) -> bool) -> bool {
        let before = core::mem::take(&mut self.p.errors);
        let ok = act(self);
        let new = core::mem::replace(&mut self.p.errors, before);
        if ok {
            for i in 0..new.len() {
                self.p.errors.push(new[i])
            }
        }
        ok
    }
    /// Checks one lambda that waited. Returns whether it fits its type.
    fn run(&mut self, n: usize, to: Ty, quiet: bool) -> bool {
        if to == ERR {
            self.recover(n);
            return false;
        }
        let Some(id) = self.lambda_at(n) else {
            let Some(id) = self.ref_at(n) else { return true };
            return if quiet {
                self.quietly(|c| c.fit_ref_now(id, to))
            } else {
                self.fit_ref_now(id, to)
            };
        };
        if self.lambdas[id].typed.is_some() {
            return if quiet { self.quietly(|c| c.fit_typed(id, to)) } else { self.fit_typed(id, to) };
        }
        if self.lambdas[id].checked {
            // After an error.
            return true;
        }
        let few = |c: &mut Self| match c.function(to, None) {
            Some(f) if c.lambda_params(n).len() < f.params.1 - f.params.0 && c.vars_in(f.m, f.on).is_empty() => Some(f),
            _ => None,
        };
        let found = match self.function_for(id, to) {
            Some(f) => Some(f),
            None => {
                if quiet {
                    None
                } else {
                    few(self)
                }
            }
        };
        let Some(f) = found else {
            if quiet {
                self.recover_lambda(id);
                return false;
            }
            return self.no_function(id, to);
        };
        let types = self.params[f.params.0..f.params.1].to_vec();
        self.lambda_body(id, &types, f.ret, quiet);
        if self.lambda_params(n).len() != types.len() {
            self.error_at(E::Incompatible, n);
            self.ty[n] = ERR;
            return false;
        }
        self.body_bounds(id, f);
        !self.lambdas[id].misfit
    }
    /// Checks a body whose lambda has no type, for its other errors.
    fn recover_lambda(&mut self, id: usize) {
        if !self.lambdas[id].checked {
            match self.lambdas[id].env.take() {
                Some(env) => self.in_env(env, |c| c.lambda_body(id, &[], ERR, false)),
                None => self.lambda_body(id, &[], ERR, false),
            }
        } else {
            let results = self.lambdas[id].results.clone();
            for i in 0..results.len() {
                self.recover(results[i])
            }
        }
    }
    /// The same for all lambdas among the values of `n`.
    pub fn recover(&mut self, n: usize) {
        if let Some(parts) = self.values_of(n) {
            for i in 0..parts.len() {
                self.recover(parts[i])
            }
            return;
        }
        if let Some(id) = self.lambda_at(n) {
            self.recover_lambda(id)
        }
    }
    /// Does `n` have a lambda among its values?
    pub fn holds_lambda(&self, n: usize) -> bool {
        match self.kind(n) {
            Lambda | MethodRef | NewRef => true,
            Cond => {
                let (_, a, b) = self.arms(n);
                self.holds_lambda(a) || self.holds_lambda(b)
            }
            SwitchExpr if self.sym[n] != NONE => {
                let results = self.results(n);
                for i in 0..results.len() {
                    if self.holds_lambda(results[i]) {
                        return true;
                    }
                }
                false
            }
            _ => false,
        }
    }
    /// With a bad argument, deferred lambdas inside calls are checked before the held errors are reported.
    pub fn recover_args(&mut self, held: &mut [Held], wrong: bool) {
        for hi in 0..held.len() {
            let h = &mut held[hi];
            let before = self.p.errors.len();
            let (a, from) = (h.arg, h.arg + 1 - self.p.tree.size(h.arg));
            let mut early = wrong && matches!(self.order, Order::NoFit) && h.errors.is_empty();
            if early {
                early = false;
                for i in 0..self.g.waits.len() {
                    if self.g.waits[i].call == a {
                        early = true;
                        break;
                    }
                }
            }
            loop {
                let mut found = None;
                for i in 0..self.g.waits.len() {
                    let node = self.g.waits[i].node;
                    if node >= from && node <= a {
                        found = Some(i);
                        break;
                    }
                }
                let Some(i) = found else { break };
                let w = self.g.waits.remove(i);
                self.in_env(w.env, |c| c.recover(w.node))
            }
            self.recover(a);
            if !early {
                let mut at = before;
                while at < self.p.errors.len() {
                    let e = self.p.errors[at];
                    h.errors.push(e);
                    at += 1;
                }
                self.p.errors.truncate(before);
            }
        }
    }
    /// Forgets everything since `mark` about the expression `n`, after looking at the lambdas that still wait.
    pub fn give_up(&mut self, n: usize, mark: Mark) {
        let before = self.p.errors.len();
        while self.g.waits.len() > mark.waits {
            let w = self.g.waits.remove(mark.waits);
            self.in_env(w.env, |c| c.recover(w.node))
        }
        self.recover(n);
        // After the target ruled out the call, javac checks names in its deferred
        // lambdas without reporting clashes with their parameters.
        let mut has = false;
        if self.kind(n) == Call {
            let at = self.pos(self.tok(n - 1));
            for i in 0..before {
                if self.p.errors[i] == (E::Incompatible, at) {
                    has = true;
                    break;
                }
            }
        }
        if has {
            let mut kept = before;
            for i in before..self.p.errors.len() {
                let e = self.p.errors[i];
                if e.0 != E::AlreadyDefined {
                    self.p.errors[kept] = e;
                    kept += 1;
                }
            }
            self.p.errors.truncate(kept);
        }
        self.undo(mark);
        self.report_misfits()
    }
    /// Notes that the result of a lambda does not fit the call it is an argument of, for `report_misfits`. `n` is the
    /// expression whose types were being looked for.
    fn note_misfit(&mut self, w: &Wait, n: usize) {
        let mut open = n;
        if !self.leaves_out(n) {
            // The outermost call that takes part in the search. What is around one whose type is known does not.
            let lambda = w.node;
            for k in lambda..n {
                if k + 1 - self.p.tree.size(k) <= lambda && self.leaves_out(k) {
                    open = k;
                    if !self.is_open(self.ty[k]) {
                        break;
                    }
                }
            }
            // The outer call only takes the blame if its parameter says something about the result.
            let ret = self.function(w.first, None).map_or(ERR, |f| f.ret);
            let (mut asked, mut given) = (Vec::new(), Vec::new());
            self.mentions(ret, &mut asked);
            self.mentions(self.ty[open], &mut given);
            let given = self.leads_to(&given);
            // `Object` says nothing.
            let mut any = self.sym[n] != NONE;
            if any {
                let types = self.types_of(self.sym[n]);
                for i in 0..types.len() {
                    if types[i] != T_OBJECT {
                        any = false;
                        break;
                    }
                }
            }
            let mut outer = false;
            if !any {
                let leads = self.leads_to(&asked);
                for i in 0..leads.len() {
                    if has_u32(&given, leads[i]) {
                        outer = true;
                        break;
                    }
                }
            }
            if matches!(self.kind(n), Call | New) && (outer || !self.leaves_out(open)) {
                self.misfits.push((E::CannotApply, n));
                return;
            }
            if !self.leaves_out(open) {
                return;
            }
        }
        self.misfits.push((E::Incompatible, open))
    }
    /// Is this a call that leaves type arguments out?
    fn leaves_out(&self, n: usize) -> bool {
        if !matches!(self.kind(n), Call | New) || self.sym[n] == NONE {
            return false;
        }
        let (q, given) = self.in_front(n);
        let raw = self.kind(n) == Call && q != NOWHERE && self.ty[q] > T_OBJECT && self.is_raw(self.ty[q]);
        self.diamond(n) != NOWHERE || !self.methods[self.sym[n] as usize].vars.is_empty() && given == NOWHERE && !raw
    }
    pub fn report_misfits(&mut self) {
        let misfits = core::mem::take(&mut self.misfits);
        for i in 0..misfits.len() {
            let (e, n) = misfits[i];
            if e == E::Incompatible {
                self.incompatible(n)
            } else {
                self.error_at(e, n);
            }
        }
    }

    // ---- what is visible ----

    /// Does something as if the code were at the place that `env` describes.
    pub fn in_env<R>(&mut self, env: Env, act: impl FnOnce(&mut Self) -> R) -> R {
        let (around, moved) = self.swap_env(env);
        let r = act(self);
        self.restore_env(around, moved);
        r
    }
    #[inline(never)]
    fn swap_env(&mut self, env: Env) -> (Env, bool) {
        let around = core::mem::replace(&mut self.env, env);
        let moved = self.env.scope != around.scope;
        if moved {
            self.hide(&around.scope);
            self.show_again()
        }
        (around, moved)
    }
    #[inline(never)]
    fn restore_env(&mut self, around: Env, moved: bool) {
        let env = core::mem::replace(&mut self.env, around);
        if moved {
            self.hide(&env.scope);
            self.show_again()
        }
    }
    fn hide(&mut self, scope: &[u32]) {
        let mut i = scope.len();
        while i > 0 {
            i -= 1;
            let s = scope[i];
            if s & FIELD != 0 {
                self.classes[(s & !FIELD) as usize].place.code = NONE
            } else {
                let v = &self.locals[s as usize];
                self.local_of[v.name as usize] = v.next
            }
        }
    }
    fn show_again(&mut self) {
        for i in 0..self.env.scope.len() {
            let s = self.env.scope[i];
            if s & FIELD != 0 {
                self.classes[(s & !FIELD) as usize].place.code = self.env.code
            } else {
                let name = self.locals[s as usize].name as usize;
                self.locals[s as usize].next = core::mem::replace(&mut self.local_of[name], s)
            }
        }
    }
}
