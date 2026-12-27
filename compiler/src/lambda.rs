//! Lambdas: the method that one stands for, its body, and when that is looked at.
//!
//! The body of every lambda is checked once. If its parameters have types, or if it has none, that happens where the
//! lambda stands, and its results stay open like the arguments of a call. Otherwise the lambda waits in a list until
//! the types of its parameters are known, together with what was visible around it.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::generic::{ANY, EXTENDS};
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
    /// Can it stand for a method without a result, and for one with a result?
    nothing: bool,
    value: bool,
    /// Can its block end without a `return`?
    ends: bool,
    checked: bool,
    /// Did a result not fit the call that the lambda is an argument of?
    misfit: bool,
    /// The values it can give, and each `return` without one.
    results: Vec<usize>,
}
/// A lambda that waits for the types of its parameters.
pub struct Wait {
    lambda: u32,
    to: Ty,
    env: Env,
    /// The call it is an argument of, or `NOWHERE`.
    call: usize,
}

impl Checker<'_, '_> {
    /// The `Params` or `Param` of a lambda, and its body.
    fn lambda_parts(&self, n: usize) -> (usize, usize) {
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
        if let Some(s) = self.g.singles.iter().find(|s| s.0 == class) {
            return s.1;
        }
        let x = &self.classes[class as usize];
        let mut found: Vec<u32> = Vec::new();
        if x.flags & FACE != 0 || x.name == NONE && x.sup == OBJECT {
            let mut names = Vec::new();
            for m in &self.methods {
                if m.flags & ABS != 0 && self.above[class as usize].contains(&m.class) && !names.contains(&m.name) {
                    names.push(m.name)
                }
            }
            for name in names {
                for m in self.methods_in(class, name, ERR) {
                    if self.methods[m as usize].flags & ABS != 0 && !self.of_object(m, class) {
                        found.push(m)
                    }
                }
            }
        }
        // Of several, one must be able to replace the others.
        let one = found
            .iter()
            .copied()
            .find(|m| found.iter().all(|o| m == o || self.same_signature(*m, *o, class) && self.result_fits(*m, *o, class)))
            .unwrap_or(NONE);
        self.g.singles.push((class, one));
        one
    }
    /// Reports `@FunctionalInterface` in front of something else.
    pub fn promised(&mut self, class: u32) {
        let node = self.classes[class as usize].node;
        if self.classes[class as usize].implicit {
            return;
        }
        let (from, to) = self.open(node);
        let note = (from..to)
            .map(|i| self.kids[i])
            .find(|n| self.kind(*n) == Anno && self.p.names.get(self.word(self.tok(*n) + 1)) == b"FunctionalInterface");
        self.done(from);
        if let Some(n) = note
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
    /// lambda names.
    pub fn function(&mut self, t: Ty, typed: Option<(usize, usize)>) -> Option<Seen> {
        let (Kind::Class(class) | Kind::Of(class, _) | Kind::Mix(class)) = *self.types.get(t as usize)? else {
            return None;
        };
        let m = match self.single(class) {
            NONE => return None,
            m => m,
        };
        // In the place of a wildcard comes its bound, or what the lambda says.
        let mut args = self.args(t).to_vec();
        let mut wild = false;
        for i in 0..args.len() {
            let Kind::Wild(mode, of) = self.types[args[i] as usize] else { continue };
            wild = true;
            let v = self.classes[class as usize].params[i];
            let (own, upper) = (self.g.vars[v as usize].ty, self.g.vars[v as usize].upper);
            args[i] = if mode == ANY { upper } else { of };
            if mode == EXTENDS && !self.is_open(of) {
                args[i] = match self.both(of, upper) {
                    ERR => of,
                    t => t,
                }
            }
            if let Some((from, to)) = typed {
                let this = self.this_type(class);
                let s = self.seen_method(m, this);
                if let Some(j) = (0..to - from).find(|j| s.params.0 + j < s.params.1 && self.params[s.params.0 + j] == own) {
                    args[i] = self.params[from + j]
                }
            }
        }
        let on = if wild { self.generic(class, &args) } else { t };
        if wild && typed.is_some() && !self.assignable(on, t) {
            return None;
        }
        Some(self.seen_method(m, on))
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
        let block = self.kind(body) == Block;
        let written = self.kind(list) == Params && {
            let last = list - 1;
            // The names alone have no nodes inside; `var` is as good as no type.
            self.p.tree.size(list) == 1 || self.p.tree.size(last) > 1 && !self.infers(last)
        };
        let (mut typed, mut nothing) = (None, Vec::new());
        if written {
            let (from, before) = (self.params.len(), self.p.errors.len());
            self.param_types(list);
            // `javac` finds a parameter without a value after two with the same name.
            nothing = self.p.errors.extract_if(before.., |e| e.0 == E::VoidHere).collect();
            typed = Some((from, self.params.len()))
        }
        self.sym[n] = id as u32;
        self.lambdas.push(Lambda {
            node: n,
            typed,
            nothing: !block && self.is_statement(body),
            value: true,
            ends: false,
            checked: false,
            misfit: false,
            results: Vec::new(),
        });
        if let Some((from, to)) = typed {
            let types = self.params[from..to].to_vec();
            self.lambda_body(id, &types, T_MIXED, false);
            nothing.into_iter().for_each(|(e, at)| self.error_at_pos(e, at))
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
    /// Is the type of this parameter `var`?
    fn infers(&mut self, p: usize) -> bool {
        let (from, to) = self.open(p);
        let yes = (from..to).any(|i| self.kind(self.kids[i]) == TyName && self.word(self.tok(self.kids[i])) == W_VAR);
        self.done(from);
        yes
    }
    /// Can this expression be a statement?
    fn is_statement(&self, n: usize) -> bool {
        matches!(self.kind(n), Call | New | Assign | AssignOp | PreInc | PostInc) && self.p.tree.open_paren(n).is_none()
    }
    /// Can a block be used neither as a method with a result nor as one without? `javac` finds this in arguments only.
    pub fn neither(&mut self, n: usize) {
        if let Some(id) = self.lambda_at(n) {
            let l = &self.lambdas[id];
            if !l.nothing && !l.value && l.typed.is_none() {
                self.error(E::LambdaNeither, self.tok(n - 1));
            }
        }
    }
    /// Does a lambda fit the parameter `to` of a method, as far as this counts for the choice?
    pub fn accepts_lambda(&mut self, id: usize, to: Ty) -> Fits {
        if self.open_var(to).is_some() {
            return Fits::Yes;
        }
        let Some(f) = self.function_for(id, to) else { return Fits::No };
        let l = &self.lambdas[id];
        if !(if f.ret == T_VOID { l.nothing } else { l.value }) {
            return Fits::No;
        }
        if let Some((from, _)) = l.typed {
            let results = l.results.clone();
            if !self.same_types(from, f) {
                return Fits::No;
            }
            if f.ret != T_VOID && !results.into_iter().all(|r| self.gives(r, f.ret)) {
                return Fits::No;
            }
        }
        Fits::Yes
    }
    /// Are the types that a lambda names, from `from` on in `params`, those of the method?
    fn same_types(&mut self, from: usize, f: Seen) -> bool {
        (0..f.params.1 - f.params.0).all(|i| {
            let (a, b) = (self.params[from + i], self.params[f.params.0 + i]);
            a == ERR || self.same(a, b)
        }) && self.consistent()
    }
    /// Can the result `n` be returned as a `to`?
    fn gives(&mut self, n: usize, to: Ty) -> bool {
        let small = unboxed(to);
        small < T_INT && self.ty[n] <= T_INT && matches!(self.value(n), Some(Value::Int(v)) if fits(v, small)) || self.accepts(n, to) != Fits::No
    }
    /// Is the interface `a` a better type for the argument `n` than `b`? Only a lambda with typed parameters can tell.
    pub fn better_function(&mut self, n: usize, a: Ty, b: Ty) -> bool {
        if let Some(parts) = self.values_of(n) {
            return parts.into_iter().all(|p| self.better_function(p, a, b));
        }
        let Some(id) = self.lambda_at(n) else { return false };
        let typed = self.lambdas[id].typed;
        if typed.is_none() || self.open_var(a).is_some() || self.open_var(b).is_some() {
            return false;
        }
        let (Some(f), Some(g)) = (self.function_for(id, a), self.function_for(id, b)) else {
            return false;
        };
        if self.above[self.base(a) as usize].contains(&self.base(b)) || self.above[self.base(b) as usize].contains(&self.base(a)) {
            return false;
        }
        if !self.same_types(f.params.0, g) {
            return false;
        }
        let (r, s) = (f.ret, g.ret);
        if s == T_VOID || r != T_VOID && self.assignable(r, s) {
            return true;
        }
        let results = self.lambdas[id].results.clone();
        match (primitive(r), primitive(s)) {
            _ if r == T_VOID => false,
            (true, false) => results.into_iter().all(|e| self.stands_alone(e) && primitive(self.ty[e])),
            (false, true) => results.into_iter().all(|e| !(self.stands_alone(e) && primitive(self.ty[e]))),
            (false, false) => results.into_iter().all(|e| self.better_function(e, r, s)),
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
        if self.lambdas[id].typed.is_some() && self.open_var(to).is_none() {
            return self.fit_typed(id, to);
        }
        let wait = Wait {
            lambda: id as u32,
            to,
            env: self.env.clone(),
            call: self.asking,
        };
        self.g.waits.push(wait);
        true
    }
    /// Compares a lambda whose body is checked with its type.
    fn fit_typed(&mut self, id: usize, to: Ty) -> bool {
        let n = self.lambdas[id].node;
        let f = match (self.function_for(id, to), self.lambdas[id].typed) {
            (Some(f), Some((from, _))) if self.same_types(from, f) => f,
            _ => return self.no_function(id, to),
        };
        let mut ok = true;
        for r in self.lambdas[id].results.clone() {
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
        self.lambda_bounds(id, f);
        ok
    }
    /// Reports a lambda in the place of something that is no interface for it.
    fn no_function(&mut self, id: usize, to: Ty) -> bool {
        let n = self.lambdas[id].node;
        self.recover_lambda(id);
        let before = self.p.errors.len();
        self.error_at(E::Incompatible, n);
        if self.lambdas[id].typed.is_none() || self.function(to, None).is_none() {
            // `javac` finds this between the parameters and the body.
            let at = self.pos(self.tok(n));
            let first = self.p.errors[..before].iter().rposition(|e| e.1 < at).map_or(0, |i| i + 1);
            let new = self.p.errors.len() - before;
            self.p.errors[first..].rotate_right(new)
        }
        self.ty[n] = ERR;
        false
    }
    /// The checked exceptions in the body say what a type parameter after `throws` is.
    fn lambda_bounds(&mut self, id: usize, f: Seen) {
        let (open, known): (Vec<Ty>, Vec<Ty>) = self.throws_on(f.m, f.on).into_iter().partition(|t| self.open_var(*t).is_some());
        if open.is_empty() {
            return;
        }
        let n = self.lambdas[id].node;
        let mut any = false;
        for t in thrown::body(self, n) {
            if !self.is_open(t) && self.checked(t) && !known.iter().any(|k| self.assignable(t, *k)) {
                any = true;
                for v in &open {
                    if let Some(v) = self.open_var(*v) {
                        self.bound(v, Rel::Below, t);
                    }
                }
            }
        }
        for v in open {
            if let Some(v) = self.open_var(v) {
                self.g.vars[v as usize].thrown |= !any
            }
        }
        self.consistent();
    }
    /// Checks the body of a lambda. `ret` is `T_MIXED` if the results are to stay open, `ERR` if nobody knows what they
    /// should be. If `quiet`, a result that does not fit is noted and not reported.
    fn lambda_body(&mut self, id: usize, params: &[Ty], ret: Ty, quiet: bool) {
        let n = self.lambdas[id].node;
        let body = self.lambda_parts(n).1;
        let depth = self.env.scope.len();
        let around = (self.env.lambda, self.env.ret, self.env.quiet);
        self.jump(JumpKind::Lambda, NONE, n);
        (self.env.lambda, self.env.ret, self.env.quiet) = (id as u32 + 1, Some(ret), quiet);
        let kept = (
            self.order,
            core::mem::take(&mut self.postponed),
            self.written,
            self.g.start,
            core::mem::take(&mut self.misfits),
        );
        let asking = core::mem::replace(&mut self.asking, NOWHERE);
        let deep = self.deep;
        self.lambdas[id].checked = true;
        for (i, p) in self.lambda_params(n).into_iter().enumerate() {
            let leaf = p + 1 - self.p.tree.size(p);
            let fin = self.kind(leaf) == Mods && self.modifiers(self.tok(leaf)) >> FINAL & 1 != 0;
            self.local(p, params.get(i).copied().unwrap_or(ERR), PARAM | if fin { FIN } else { 0 });
        }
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
        (self.env.lambda, self.env.ret, self.env.quiet) = around;
        (self.order, self.postponed, self.written, self.g.start, self.misfits) = kept;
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
            let t = self.known(r);
            if wrong && t != ERR {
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
        let before = self.p.errors.len();
        let parts = matches!(self.kind(r), Cond | SwitchExpr);
        if ret != ERR && (t != ERR || parts) {
            let fits = self.fit(r, ret);
            if !fits {
                self.p.errors.truncate(before)
            }
            if !fits || !self.is_open(ret) && !self.close(r, mark) {
                self.lambdas[id].misfit = true
            }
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
        let found: Vec<(u32, Ty)> = vars.into_iter().filter_map(|v| self.found(v).map(|t| (v, t))).collect();
        let (from, to): (Vec<u32>, Vec<Ty>) = found.into_iter().unzip();
        self.subst(t, &from, &to)
    }
    /// The type arguments that must be known before the body of a waiting lambda can be checked.
    fn needed(&mut self, i: usize) -> Vec<u32> {
        let (id, to) = (self.g.waits[i].lambda as usize, self.g.waits[i].to);
        let to = self.known_by_now(to);
        self.g.waits[i].to = to;
        let mut vars = Vec::new();
        if self.open_var(to).is_some() {
            self.mentions(to, &mut vars)
        } else if self.lambdas[id].typed.is_none()
            && let Some(f) = self.function(to, None)
        {
            for p in f.params.0..f.params.1 {
                self.mentions(self.params[p], &mut vars)
            }
        }
        vars
    }
    /// Checks the lambdas that wait since `m`, in the expression `n`.
    pub fn run_waits(&mut self, n: usize, m: Mark) -> bool {
        let mut ok = true;
        while self.g.waits.len() > m.waits {
            let mut next = m.waits;
            if ok {
                next = (m.waits..self.g.waits.len()).find(|i| self.needed(*i).is_empty()).unwrap_or(next)
            }
            let vars = self.needed(next);
            let mut w = self.g.waits.remove(next);
            ok = ok && self.solve(&vars);
            let id = w.lambda as usize;
            let to = if ok { self.known_by_now(w.to) } else { ERR };
            self.ty[self.lambdas[id].node] = to;
            let env = core::mem::take(&mut w.env);
            let quiet = w.call != NOWHERE;
            if !self.in_env(env, |c| c.run(id, to, quiet)) && ok {
                ok = false;
                if quiet {
                    self.note_misfit(&w, n)
                }
            }
        }
        ok
    }
    /// Checks one lambda that waited. Returns whether it fits its type.
    fn run(&mut self, id: usize, to: Ty, quiet: bool) -> bool {
        let before = self.p.errors.len();
        if to == ERR {
            self.recover_lambda(id);
            return false;
        }
        if self.lambdas[id].typed.is_some() {
            let ok = self.fit_typed(id, to);
            if quiet && !ok {
                self.p.errors.truncate(before)
            }
            return ok;
        }
        let Some(f) = self.function_for(id, to) else {
            if quiet {
                self.recover_lambda(id);
                return false;
            }
            return self.no_function(id, to);
        };
        let types = self.params[f.params.0..f.params.1].to_vec();
        self.lambda_body(id, &types, f.ret, quiet);
        self.lambda_bounds(id, f);
        !self.lambdas[id].misfit
    }
    /// Checks a body whose lambda has no type, for its other errors.
    fn recover_lambda(&mut self, id: usize) {
        if !self.lambdas[id].checked {
            self.lambda_body(id, &[], ERR, false)
        }
    }
    /// The same for all lambdas among the values of `n`.
    pub fn recover(&mut self, n: usize) {
        if let Some(parts) = self.values_of(n) {
            return parts.into_iter().for_each(|p| self.recover(p));
        }
        if let Some(id) = self.lambda_at(n) {
            self.recover_lambda(id)
        }
    }
    /// Does `n` have a lambda among its values?
    pub fn holds_lambda(&self, n: usize) -> bool {
        match self.kind(n) {
            Lambda => true,
            Cond => {
                let (_, a, b) = self.arms(n);
                self.holds_lambda(a) || self.holds_lambda(b)
            }
            SwitchExpr if self.sym[n] != NONE => self.results(n).into_iter().any(|p| self.holds_lambda(p)),
            _ => false,
        }
    }
    /// Checks the lambdas in the arguments of a call that failed, and puts their errors with the others of the argument.
    pub fn recover_args(&mut self, held: &mut [Held]) {
        for h in held {
            let before = self.p.errors.len();
            let (a, from) = (h.arg, h.arg + 1 - self.p.tree.size(h.arg));
            let inside = |c: &Self, w: &Wait| (from..=a).contains(&c.lambdas[w.lambda as usize].node);
            while let Some(i) = (0..self.g.waits.len()).find(|i| inside(self, &self.g.waits[*i])) {
                let w = self.g.waits.remove(i);
                self.in_env(w.env, |c| c.recover_lambda(w.lambda as usize))
            }
            self.recover(a);
            h.errors.extend(self.p.errors.drain(before..))
        }
    }
    /// Forgets everything since `mark` about the expression `n`, after looking at the lambdas that still wait.
    pub fn give_up(&mut self, n: usize, mark: Mark) {
        while self.g.waits.len() > mark.waits {
            let w = self.g.waits.remove(mark.waits);
            self.in_env(w.env, |c| c.recover_lambda(w.lambda as usize))
        }
        self.recover(n);
        self.undo(mark);
        self.report_misfits()
    }
    /// Notes that the result of a lambda does not fit the call it is an argument of, for `report_misfits`. `n` is the
    /// expression whose types were being looked for.
    fn note_misfit(&mut self, w: &Wait, n: usize) {
        let mut open = n;
        if !self.leaves_out(n) {
            // The outermost call that takes part in the search.
            let lambda = self.lambdas[w.lambda as usize].node;
            let first = |c: &Self, k: usize| k + 1 - c.p.tree.size(k);
            open = (lambda..n).rev().find(|k| first(self, *k) <= lambda && self.leaves_out(*k)).unwrap_or(n);
            if self.leaves_out(open) {
                self.misfits.push((E::Incompatible, open))
            }
            if matches!(self.kind(n), Call | New) {
                self.misfits.push((E::CannotApply, n))
            }
            return;
        }
        self.misfits.push((E::Incompatible, open))
    }
    /// Is this a call that leaves type arguments out?
    fn leaves_out(&self, n: usize) -> bool {
        if !matches!(self.kind(n), Call | New) || self.sym[n] == NONE {
            return false;
        }
        self.diamond(n) != NOWHERE || !self.methods[self.sym[n] as usize].vars.is_empty() && self.in_front(n).1 == NOWHERE
    }
    pub fn report_misfits(&mut self) {
        for (e, n) in core::mem::take(&mut self.misfits) {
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
        let around = core::mem::replace(&mut self.env, env);
        let moved = self.env.scope != around.scope;
        if moved {
            self.hide(&around.scope);
            self.show_again()
        }
        let r = act(self);
        let env = core::mem::replace(&mut self.env, around);
        if moved {
            self.hide(&env.scope);
            self.show_again()
        }
        r
    }
    fn hide(&mut self, scope: &[u32]) {
        for &s in scope.iter().rev() {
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
