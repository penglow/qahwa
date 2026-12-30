//! Expressions other than names and calls: operators, assignments, casts, `new` and arrays.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::generic::has_u32;
use crate::literal::{Value, modified_len, utf16_len};
use crate::resolve::{Fits, Given, Place, Seen};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

fn reverse_errors(errors: &mut [(E, u32)], mut i: usize, mut j: usize) {
    while i < j {
        errors.swap(i, j);
        i += 1;
        j -= 1;
    }
}
pub(crate) fn rotate_errors(errors: &mut [(E, u32)], n: usize) {
    let len = errors.len();
    if len == 0 {
        return;
    }
    let n = n % len;
    if n == 0 {
        return;
    }
    reverse_errors(errors, 0, len - 1);
    reverse_errors(errors, 0, n - 1);
    reverse_errors(errors, n, len - 1);
}

impl Checker<'_, '_> {
    /// Checks `n` as a value for a variable, result or condition of type `to`.
    pub fn assign(&mut self, n: usize, to: Ty) {
        let first = self.p.errors.len();
        let mark = self.mark();
        let known = self.targets.len();
        if to != ERR {
            self.aim(n, to)
        }
        let t = self.expr(n);
        self.targets.truncate(known);
        if t != ERR && to != ERR {
            let before = self.p.errors.len();
            let parts = self.kind(n) == Cond && (t == T_MIXED || self.divided(n));
            if self.fit(n, to) && !self.close(n, mark) && self.misfits.is_empty() && !self.holds_lambda(n) {
                self.incompatible(n)
            }
            if parts && !(before == first && self.holds_lambda(n)) {
                self.sort_errors(n, first, before, u32::MAX)
            }
        } else if to != ERR && self.result_conflicts(n, to) {
            self.incompatible(n)
        } else if to != ERR && matches!(self.kind(n), Cond | SwitchExpr) {
            // One part is wrong. `javac` has compared those in front of it by then.
            let before = self.p.errors.len();
            self.fit_parts(n, to);
            self.sort_errors(n, first, before, u32::MAX);
        }
        self.give_up(n, mark);
        self.bodies()
    }
    /// Notes what the lambdas among the values of `n` are for.
    fn aim(&mut self, n: usize, to: Ty) {
        match self.kind(n) {
            Lambda => self.targets.push((n, to)),
            Cond => {
                let (_, a, b) = self.arms(n);
                self.aim(a, to);
                self.aim(b, to)
            }
            _ => {}
        }
    }
    /// Where the value inside of `n` ends in which `at` is, if `n` ends at `end`.
    fn part_end(&self, n: usize, at: u32, end: u32) -> u32 {
        match self.kind(n) {
            Cond => {
                let (_, a, b) = self.arms(n);
                let mut start = u32::MAX;
                for i in self.p.tree.before(b) + 1..=b {
                    start = start.min(self.pos(self.tok(i)));
                }
                if start == u32::MAX {
                    start = end;
                }
                if at < start { self.part_end(a, at, start) } else { self.part_end(b, at, end) }
            }
            SwitchExpr => {
                let all = self.results(n);
                let mut found = None;
                let mut i = all.len();
                while i > 0 {
                    i -= 1;
                    let p = all[i];
                    let mut any = false;
                    for x in self.p.tree.before(p) + 1..=p {
                        if self.pos(self.tok(x)) <= at {
                            any = true;
                            break;
                        }
                    }
                    if any {
                        found = Some(p);
                        break;
                    }
                }
                match found {
                    Some(p) => {
                        let (mut most, mut any) = (0, false);
                        for x in self.p.tree.before(p) + 1..=p {
                            let pos = self.pos(self.tok(x));
                            if !any || pos > most {
                                most = pos;
                                any = true;
                            }
                        }
                        self.part_end(p, at, if any { most + 1 } else { at + 1 })
                    }
                    None => at + 1,
                }
            }
            _ => end,
        }
    }
    /// Moves the errors from `before` on in front of those since `first` that stand behind their part of `n`, up to
    /// `end`.
    fn sort_errors(&mut self, n: usize, first: usize, before: usize, end: u32) {
        for i in before..self.p.errors.len() {
            let at = self.p.errors[i].1;
            let behind = self.part_end(n, at, u32::MAX);
            let mut place = i;
            for j in first..i {
                let at = self.p.errors[j].1;
                if at >= behind && at < end {
                    place = j;
                    break;
                }
            }
            rotate_errors(&mut self.p.errors[place..=i], 1)
        }
    }
    fn fit_parts(&mut self, n: usize, to: Ty) {
        let parts = match self.kind(n) {
            Cond => {
                let (_, a, b) = self.arms(n);
                alloc::vec![a, b]
            }
            SwitchExpr => self.results(n),
            _ => {
                self.fit(n, to);
                return;
            }
        };
        for i in 0..parts.len() {
            self.fit_parts(parts[i], to)
        }
    }
    /// Can the checked expression `n` be given to something of type `to`? Reports it if not. A switch
    /// expression, and a conditional that is not about numbers, hand the question to their parts.
    pub fn fit(&mut self, n: usize, to: Ty) -> bool {
        let t = self.ty[n];
        if t == ERR || to == ERR || t == T_VOID && self.kind(n) == Call && self.is_constructor_call(n) && !self.env.ctor {
            return true;
        }
        match self.kind(n) {
            Lambda | MethodRef | NewRef => {
                if let Some(e) = self.denied_type(to) {
                    self.error_at(e, n);
                }
                return if self.kind(n) == Lambda {
                    self.fit_lambda(self.sym[n] as usize, to)
                } else {
                    self.fit_ref(self.sym[n] as usize, to)
                };
            }
            SwitchExpr => {
                let mut ok = true;
                let before = self.p.errors.len();
                let results = self.results(n);
                for i in 0..results.len() {
                    ok &= self.fit(results[i], to)
                }
                // `javac` compares each result when it comes to it, before it looks at the code after it.
                let end = self.pos(self.p.toks.val(self.tok(self.p.tree.before_all(n) + 1)) as usize);
                self.sort_errors(n, 0, before, end);
                self.ty[n] = to;
                return ok;
            }
            Cond if self.divided(n) || t == T_MIXED && self.accepts(n, to) != Fits::No => {
                let (_, a, b) = self.arms(n);
                let ok = self.fit(a, to) & self.fit(b, to);
                self.ty[n] = to;
                return ok;
            }
            _ => {}
        }
        let small = unboxed(to);
        if small < T_INT && t <= T_INT && matches!(self.value(n), Some(Value::Int(v)) if fits(v, small)) {
            if is_box(to) {
                self.ty[n] = small
            }
            self.boxes(n, to);
            return true;
        }
        let t = if self.is_open(to) && t != T_MIXED { self.capture(t) } else { t };
        if t != T_MIXED && self.agrees(t, to) != Fits::No {
            self.need[n] = to;
            self.boxes(n, to);
            return true;
        }
        if self.is_open(t) {
            self.incompatible(n)
        } else {
            self.error_at(E::Incompatible, n);
        }
        false
    }
    /// The type found for a call or `new` with type arguments left out does not fit.
    pub fn incompatible(&mut self, n: usize) {
        match self.diamond(n) {
            NOWHERE => self.error_at(E::Incompatible, n),
            tok => self.error(E::Incompatible, tok),
        };
    }
    /// Notes that the value of `n` goes into a box or comes out of one, if it does when it is used as a `to`.
    pub fn boxes(&mut self, n: usize, to: Ty) {
        let t = self.ty[n];
        if primitive(t) && to > T_NULL {
            self.marks[n] |= BOX
        } else if primitive(to) && (self.unboxes(t) != t || self.open_var(t).is_some()) {
            self.marks[n] |= UNBOX
        }
    }
    /// Is `n` a conditional that hands the question for its type to its two values? One about numbers or
    /// about `boolean` has a type of its own. For `javac` the word `null` counts as both.
    pub fn divided(&self, n: usize) -> bool {
        self.divides(n, &mut Vec::new())
    }
    /// The same for a conditional inside others with these conditions.
    fn divides(&self, n: usize, around: &mut Vec<usize>) -> bool {
        let (c, a, b) = self.arms(n);
        around.push(c);
        let mut own = |n: usize| match self.ty[n] {
            T_NULL => true,
            _ if self.kind(n) == Cond => !self.divides(n, around),
            T_MIXED => false,
            t => {
                primitive(self.unboxes(t))
                    && !self.is_open(t)
                    && !(is_box(t) && self.kind(n) == Call && self.gives_own(self.sym[n]))
                    && !(self.patterns && self.unknown_to(n, around))
            }
        };
        let own = own(a) && own(b);
        around.pop();
        !own
    }
    /// `javac` guesses whether a conditional is about numbers before its condition has declared the variables of its
    /// patterns. Does the type of `n` need one of them?
    fn unknown_to(&self, n: usize, conditions: &[usize]) -> bool {
        let unknown = |n: usize| self.unknown_to(n, conditions);
        match self.kind(n) {
            Name | NameLv => {
                let v = self.sym[n];
                if v & FIELD != 0 {
                    return false;
                }
                let at = self.locals[v as usize].node;
                let mut found = false;
                for i in 0..conditions.len() {
                    let c = conditions[i];
                    if at < c && at + self.p.tree.size(c) > c {
                        found = true;
                        break;
                    }
                }
                found
            }
            Binary | BinShr | BinUshr | BinGe | And | Or => unknown(self.left(n)) || unknown(n - 1),
            Assign | AssignOp | Index => unknown(self.p.tree.before(n - 1)),
            Unary | PreInc | PostInc | FieldGet => unknown(n - 1),
            Call => match self.in_front(n).0 {
                NOWHERE => false,
                // An unknown argument leaves open which of several methods is called, so also what the result has.
                q if self.kind(q) == Call => {
                    let mut args = Vec::new();
                    self.p.tree.children(self.args_of(q), &mut args);
                    if unknown(q) {
                        return true;
                    }
                    for i in 0..args.len() {
                        if unknown(args[i]) {
                            return true;
                        }
                    }
                    false
                }
                q => unknown(q),
            },
            SwitchExpr => {
                let results = self.results(n);
                for i in 0..results.len() {
                    if unknown(results[i]) {
                        return true;
                    }
                }
                false
            }
            _ => false,
        }
    }
    /// Is the result of the method `m` one of its own type parameters?
    fn gives_own(&self, m: u32) -> bool {
        let Some(m) = self.methods.get(m as usize) else { return false };
        let ret = m.full.map_or(m.ret, |f| f.1);
        matches!(self.types[ret as usize], Kind::Var(v) if has_u32(&m.vars, v))
    }
    /// The condition, and the two values.
    pub fn arms(&self, n: usize) -> (usize, usize, usize) {
        let b = n - 1;
        let a = self.p.tree.before(b) - 1;
        (self.p.tree.before(a) - 1, a, b)
    }
    /// The common type of the parts of a conditional or switch expression; `T_MIXED` for one without a name.
    fn common(&mut self, parts: &[usize]) -> Ty {
        let first = if parts.is_empty() { ERR } else { self.ty[parts[0]] };
        for i in 0..parts.len() {
            if self.ty[parts[i]] == ERR {
                return ERR;
            }
        }
        // Types that are still looked for wait until it is known what the whole is given to.
        for i in 0..parts.len() {
            let t = self.ty[parts[i]];
            if self.is_open(t) || t == T_MIXED {
                return T_MIXED;
            }
        }
        let mut all_first = true;
        for i in 0..parts.len() {
            if self.ty[parts[i]] != first {
                all_first = false;
                break;
            }
        }
        if all_first && (first <= T_NULL || self.caught(parts[0]) == first) {
            return first;
        }
        for i in 0..parts.len() {
            if self.ty[parts[i]] == T_VOID {
                return T_MIXED;
            }
        }
        let mut prim = true;
        for i in 0..parts.len() {
            if !primitive(self.unboxes(self.ty[parts[i]])) {
                prim = false;
                break;
            }
        }
        if !prim {
            return self.common_object(parts);
        }
        let first_inner = self.unboxes(self.ty[parts[0]]);
        let mut all_inner = true;
        for i in 0..parts.len() {
            if self.unboxes(self.ty[parts[i]]) != first_inner {
                all_inner = false;
                break;
            }
        }
        if all_inner {
            return first_inner;
        }
        // A narrow type wins if every other part is an `int` constant that fits it. Two equal types only
        // count as the same if neither is a constant, as in `javac`.
        for pi in 0..parts.len() {
            let p = parts[pi];
            let t = self.unboxes(self.ty[p]);
            if t >= T_INT {
                continue;
            }
            let mut ok = true;
            for qi in 0..parts.len() {
                let q = parts[qi];
                let same = q == p
                    || self.unboxes(self.ty[q]) == t && self.cst[p] == 0 && self.cst[q] == 0
                    || self.ty[q] == T_INT && matches!(self.value(q), Some(Value::Int(v)) if fits(v, t));
                if !same {
                    ok = false;
                    break;
                }
            }
            if ok {
                return t;
            }
        }
        let wide = [T_BYTE, T_CHAR, T_SHORT, T_INT, T_LONG, T_FLOAT, T_DOUBLE];
        for wi in 0..wide.len() {
            let w = wide[wi];
            let mut all = true;
            for i in 0..parts.len() {
                if !widens(self.unboxes(self.ty[parts[i]]), w) {
                    all = false;
                    break;
                }
            }
            if all {
                return w;
            }
        }
        self.common_object(parts)
    }
    /// The type of `n` with its wildcards captured. `javac` does that for these expressions only.
    pub fn caught(&mut self, n: usize) -> Ty {
        let t = self.ty[n];
        if matches!(self.kind(n), Name | NameLv | FieldGet | Call | Cast) && t != T_MIXED {
            self.capture(t)
        } else {
            t
        }
    }
    /// The common type of these values as objects. For `javac` the first one wins that all others can be given to.
    fn common_object(&mut self, parts: &[usize]) -> Ty {
        let mut types: Vec<Ty> = Vec::with_capacity(parts.len());
        for i in 0..parts.len() {
            types.push(boxed(self.caught(parts[i])))
        }
        for i in 0..types.len() {
            let t = types[i];
            if t <= T_NULL {
                continue;
            }
            let mut all = true;
            for j in 0..types.len() {
                let u = types[j];
                if !(self.subtype(u, t) || self.unchecked(u, t)) {
                    all = false;
                    break;
                }
            }
            if all {
                return t;
            }
        }
        self.common_type(&types)
    }

    pub fn expr(&mut self, n: usize) -> Ty {
        self.here = n;
        for i in 0..self.binds.len() {
            self.binds[i].clear()
        }
        let k = self.kind(n);
        if is_binary(k) {
            return self.binary(n);
        }
        let t = match k {
            LitInt..=LitText => {
                self.cst[n] = self.word(self.tok(n)) + 1;
                [T_INT, T_LONG, T_FLOAT, T_DOUBLE, T_CHAR, T_STRING, T_STRING][(k - LitInt) as usize]
            }
            LitTrue | LitFalse => {
                self.set(n, Value::Int((k == LitTrue) as i32));
                T_BOOL
            }
            LitNull => T_NULL,
            Name | NameLv => self.name(n),
            FieldGet => self.field_get(n),
            Call => self.call(n),
            This => {
                if self.p.tree.size(n) == 1 {
                    let c = self.env.class;
                    self.this_of(c, self.tok(n), n)
                } else {
                    match self.type_site(n - 1, false) {
                        Place::Class(c) => self.this_of(c, self.tok(n) - 1, n),
                        _ => ERR,
                    }
                }
            }
            Unary => {
                let object = self.operand(n - 1);
                let a = self.unboxes(object);
                let op = self.p.toks.kind(self.tok(n));
                let ok = match op {
                    BANG => a == T_BOOL,
                    TILDE => integral(a),
                    _ => numeric(a),
                };
                if a == ERR {
                    ERR
                } else if !ok {
                    self.error(E::UnaryOperator, self.tok(n))
                } else {
                    let t = if a == T_BOOL { a } else { promote(a) };
                    self.boxes(n - 1, t);
                    if let Some(v) = self.value(n - 1) {
                        self.set(n, unary(op, convert(v, t)))
                    }
                    if op == BANG {
                        self.ty[n] = t;
                        self.binds.reverse();
                        return t;
                    }
                    t
                }
            }
            PreInc | PostInc => {
                let mut inner = n;
                while matches!(self.kind(inner - 1), PreInc | PostInc) {
                    inner -= 1
                }
                let t = self.variable(inner - 1);
                if t == ERR {
                    ERR
                } else if !numeric(self.unboxes(t)) {
                    self.error(E::UnaryOperator, self.tok(inner))
                } else if inner != n {
                    self.error_at(E::UnexpectedType, inner)
                } else {
                    self.changes(n - 1);
                    t
                }
            }
            Assign => {
                let l = self.p.tree.before(n - 1);
                self.written = l;
                let t = self.variable(l);
                self.assign(n - 1, t);
                t
            }
            AssignOp => {
                let l = self.p.tree.before(n - 1);
                let t = self.variable(l);
                let r = self.known(n - 1);
                if t == ERR || r == ERR {
                    t
                } else {
                    let (own, r) = (self.as_box(t), self.as_box(r));
                    match operator(self.op(n), own, r) {
                        None => {
                            self.error(E::BinaryOperator, self.tok(n));
                            t
                        }
                        Some((_, T_STRING)) if self.castable(T_STRING, t) => t,
                        Some((_, of)) if of == T_STRING || is_box(own) && (own != t || of != unboxed(t)) => {
                            self.error_before(E::Incompatible, n - 1);
                            t
                        }
                        Some((on, _)) => {
                            self.changes(l);
                            self.boxes(n - 1, on);
                            t
                        }
                    }
                }
            }
            Cond => {
                let (c, a, b) = self.arms(n);
                self.assign(c, T_BOOL);
                let [no, yes] = core::mem::take(&mut self.binds);
                self.with(&yes, |c| c.expr(a));
                let first = core::mem::take(&mut self.binds);
                self.with(&no, |c| c.expr(b));
                let second = core::mem::take(&mut self.binds);
                let mut clear = true;
                for i in 0..second.len() {
                    if !self.no_double(&yes, &second[i]) {
                        clear = false;
                        break;
                    }
                }
                if clear {
                    for i in 0..first.len() {
                        if !self.no_double(&no, &first[i]) {
                            clear = false;
                            break;
                        }
                    }
                }
                if clear {
                    let count = first.len().min(second.len());
                    for i in 0..count {
                        if !self.no_double(&first[i], &second[i]) {
                            clear = false;
                            break;
                        }
                    }
                }
                if !clear {
                    self.doubles.push(self.tok(n))
                }
                self.whole(n)
            }
            SwitchExpr => {
                self.switch(n);
                let parts = self.results(n);
                let empty = self.p.tree.kind(n - 1) == SwitchMark;
                if parts.is_empty() && !empty {
                    self.error(E::SwitchNoResult, self.tok(n))
                } else {
                    let t = self.common(&parts);
                    for i in 0..parts.len() {
                        self.boxes(parts[i], t)
                    }
                    t
                }
            }
            Cast => {
                let _ = self.notes_of(n, 1 << 16, true);
                let to = self.type_of(self.p.tree.before(n - 1));
                self.validate(self.p.tree.before(n - 1));
                let before = self.p.errors.len();
                if self.kind(self.p.tree.before(n - 1)) == TyInter {
                    self.check_mixed(to, self.tok(n))
                }
                let torn = self.p.errors.len() > before;
                if matches!(self.kind(n - 1), Lambda | MethodRef | NewRef) && to != T_VOID {
                    self.assign(n - 1, to);
                    self.ty[n] = to;
                    return to;
                }
                if to == T_VOID {
                    return self.error(E::VoidHere, self.tok(self.p.tree.before(n - 1)));
                }
                let t = self.known(n - 1);
                if t == ERR || to == ERR {
                    to
                } else if self.convertible(t, to) {
                    self.boxes(n - 1, to);
                    if let Some(v) = self.value(n - 1)
                        && plain(to)
                    {
                        self.set(n, convert(v, to))
                    }
                    if torn { ERR } else { to }
                } else {
                    self.error_before(E::Incompatible, n - 1);
                    ERR
                }
            }
            InstanceOf => {
                let _ = self.notes_of(n, 1 << 16, true);
                let q = self.p.tree.before(n - 1);
                let t = self.known(q);
                self.binds = Default::default();
                if self.is_pattern(n - 1) {
                    self.pattern(n - 1, t, false, Some(q), NONE)
                } else {
                    let to = self.type_of(n - 1);
                    self.validate(n - 1);
                    self.fits_test(t, to, n - 1, Some(q))
                }
                self.ty[n] = T_BOOL;
                return T_BOOL;
            }
            New => self.create(n),
            NewArray => self.create_array(n),
            Index => {
                let a = self.p.tree.before(n - 1);
                let t = self.known(a);
                self.assign(n - 1, T_INT);
                match self.types[t as usize] {
                    _ if t == ERR => ERR,
                    Kind::Array(of) => of,
                    _ => self.error(E::ArrayNeeded, self.tok(n)),
                }
            }
            ClassLit => self.class_literal(n),
            Lambda => self.lambda(n),
            MethodRef | NewRef => self.reference(n),
            Super => {
                self.site(n, false);
                ERR
            }
            _ => self.todo("this expression", n),
        };
        self.ty[n] = t;
        for i in 0..self.binds.len() {
            self.binds[i].clear()
        }
        t
    }
    /// The type of `X.class`: `Class<X>`, with the box for a primitive and `Void` for `void`.
    fn class_literal(&mut self, n: usize) -> Ty {
        let c = n - 1;
        let first = c + 1 - self.p.tree.size(c);
        let mut args = false;
        for i in first..=c {
            if self.kind(i) == TyArgs {
                args = true;
                break;
            }
        }
        if args {
            if self.kind(c) == TyArray {
                return self.error(E::StartOfExpr, self.tok(c));
            }
            return self.error(E::Expected, self.tok(n));
        }
        let base = match self.kind(c) {
            Name | FieldGet => {
                if self.kind(c) == Name {
                    let tok = self.tok(c);
                    let w = self.word(tok);
                    if matches!(w, W_VAR | W_YIELD) {
                        return self.error(E::RestrictedUse, tok);
                    }
                    if matches!(self.find_class(w), crate::declare::Named::Var(_)) {
                        return self.error(E::TypeVarDeref, self.tok(n) - 1);
                    }
                }
                match self.type_site(c, false) {
                    Place::Class(cl) => self.classes[cl as usize].ty,
                    _ => return ERR,
                }
            }
            TyPrim | TyVoid | TyName | TyQual | TyArray | TyArgs => {
                let t = self.type_of(c);
                if t == ERR {
                    return ERR;
                }
                let mut leaf = t;
                while let Kind::Array(of) = self.types[leaf as usize] {
                    leaf = of;
                }
                if matches!(self.types[leaf as usize], Kind::Var(_)) {
                    return self.error(E::TypeVarDeref, self.tok(n) - 1);
                }
                self.validate(c);
                t
            }
            _ => return self.error(E::TypeNeeded, self.tok(c)),
        };
        let arg = if primitive(base) {
            boxed(base)
        } else if base == T_VOID {
            let v = self.library_class(self.words.lang, "Void");
            self.classes[v as usize].ty
        } else {
            base
        };
        self.sym[n] = base;
        let class = self.library_class(self.words.lang, "Class");
        self.generic(class, &[arg])
    }
    /// Can a cast turn a value of one type into the other?
    fn convertible(&mut self, t: Ty, to: Ty) -> bool {
        let t = if primitive(to) { self.as_box(t) } else { t };
        match (primitive(t), primitive(to)) {
            (true, true) => t == to || numeric(t) && numeric(to),
            (false, false) => {
                t >= T_NULL && to > T_NULL && {
                    let from = self.uncaptured(t, true);
                    self.castable(from, to) && !self.known_apart(t, from, to)
                }
            }
            // An object that is not known to be a box is first cast to one.
            (false, true) if !is_box(t) => t > T_NULL && self.castable(t, boxed(to)) && self.subtype(boxed(to), self.end_of(t)),
            _ => self.loose(t, to),
        }
    }
    /// The variable `n` gets a new value that is made of its old one.
    fn changes(&mut self, n: usize) {
        if self.unboxes(self.ty[n]) != self.ty[n] {
            self.marks[n] |= BOX | UNBOX
        }
    }
    /// An expression whose own type matters.
    pub fn known(&mut self, n: usize) -> Ty {
        if self.kind(n) == Lambda {
            self.error_at(E::UnexpectedLambda, n);
            self.expr(n);
            self.recover(n);
            self.ty[n] = ERR;
            return ERR;
        }
        let mark = self.mark();
        self.expr(n);
        if !self.close(n, mark) {
            if self.misfits.is_empty() {
                self.cannot_apply(n)
            }
            self.ty[n] = ERR
        }
        self.report_misfits();
        self.bodies();
        match self.ty[n] {
            T_MIXED => self.unnamed(n),
            t => t,
        }
    }
    /// A value whose type has no name, where that type matters.
    pub fn unnamed(&mut self, n: usize) -> Ty {
        let parts = match self.kind(n) {
            MethodRef | NewRef => {
                self.ty[n] = ERR;
                return self.error_at(E::UnexpectedRef, n);
            }
            Lambda => {
                self.error_at(E::UnexpectedLambda, n);
                self.recover(n);
                self.ty[n] = ERR;
                return ERR;
            }
            Cond => {
                let (_, a, b) = self.arms(n);
                alloc::vec![a, b]
            }
            _ => self.results(n),
        };
        for i in 0..parts.len() {
            let p = parts[i];
            if self.ty[p] == T_MIXED {
                self.unnamed(p);
            } else if self.ty[p] == T_VOID {
                self.error_before(E::VoidHere, p);
                self.ty[p] = ERR
            }
        }
        self.ty[n] = match self.kind(n) {
            Cond => self.whole(n),
            _ => self.common(&parts),
        };
        self.ty[n]
    }
    /// The type of a conditional whose parts are checked.
    fn whole(&mut self, n: usize) -> Ty {
        let (c, a, b) = self.arms(n);
        let t = self.common(&[a, b]);
        if let (Some(Value::Int(c)), Some(a), Some(b)) = (self.value(c), self.value(a), self.value(b))
            && plain(t)
        {
            self.set(n, convert(if c != 0 { a } else { b }, t))
        }
        self.boxes(a, t);
        self.boxes(b, t);
        t
    }
    /// An operand must have a value.
    pub fn operand(&mut self, n: usize) -> Ty {
        match self.known(n) {
            T_VOID => {
                self.error_before(E::VoidHere, n);
                ERR
            }
            t => t,
        }
    }

    /// The place of the `<>` if `n` is a `new C<>()`.
    pub fn diamond(&self, n: usize) -> usize {
        let ty = if self.kind(n) == New && self.kind(self.args_of(n)) == Args {
            self.p.tree.before(self.args_of(n))
        } else {
            return NOWHERE;
        };
        if self.kind(ty) == TyArgs && self.kind(ty - 1) == Diamond {
            self.tok(ty)
        } else {
            NOWHERE
        }
    }
    /// Reports that no types were found for the type arguments that a call leaves out.
    fn cannot_apply(&mut self, n: usize) {
        if self.kind(n) == New {
            self.error(E::CannotApplyDiamond, self.tok(n));
        } else {
            let at = match self.in_front(n) {
                (NOWHERE, _) => self.tok(n),
                (_, NOWHERE) => self.tok(n) - 1,
                (_, given) => self.tok(given) - 1,
            };
            self.error(E::CannotApply, at);
        }
    }

    // ---- new ----

    fn create(&mut self, n: usize) -> Ty {
        let _ = self.notes_of(n, 1 << 16, true);
        let (from, to) = self.open(n);
        let nodes = self.kids[from..to].to_vec();
        self.done(from);
        let mut i = 0;
        let outer = self.outer_object(n);
        i += usize::from(outer.is_some());
        while i < nodes.len() && self.kind(nodes[i]) == Anno {
            i += 1;
        }
        // Type arguments for the constructor.
        let mut given = NOWHERE;
        if i < nodes.len() && self.kind(nodes[i]) == TyArgs && {
            let mut j = i + 1;
            while j < nodes.len() && self.kind(nodes[j]) == Anno {
                j += 1;
            }
            j < nodes.len() && self.kind(nodes[j]) != Args
        } {
            given = nodes[i];
            i += 1;
            while i < nodes.len() && self.kind(nodes[i]) == Anno {
                i += 1;
            }
        }
        let (Some(&ty), Some(&args)) = (nodes.get(i), nodes.get(i + 1)) else {
            return self.todo("this expression", n);
        };
        let body = if i + 2 < nodes.len() { Some(nodes[i + 2]) } else { None };
        let diamond = self.kind(ty) == TyArgs && self.kind(ty - 1) == Diamond;
        let mut t = match outer {
            Some(q) => {
                let on = self.known(q);
                self.inner_type(n, ty, q, on, diamond)
            }
            None if diamond => {
                self.gate(ty);
                let name = self.p.tree.before(ty - 1);
                match self.qualifier(name) {
                    (Place::Class(c), around) if self.classes[c as usize].own > 0 => self.any_of(c, &around, self.tok(ty)),
                    _ => self.type_of(name),
                }
            }
            None => self.type_of(ty),
        };
        self.validate(ty);
        if matches!(self.types[t as usize], Kind::Var(_)) || self.has_wildcard(ty) {
            let ty = if diamond { self.p.tree.before(ty - 1) } else { ty };
            t = self.error(E::TypeNeeded, self.type_place(ty))
        }
        let tok = self.tok(n);
        if let Kind::Class(c) | Kind::Of(c, _) = self.types[t as usize]
            && !self.no_diamond(n, c)
            && !self.both_given(diamond && given != NOWHERE, n)
        {
            self.captured_by(c, outer.is_none(), tok, body.map_or(tok, |b| self.tok(b)))
        } else {
            t = ERR
        }
        let (args, wrong, held) = self.arguments(args);
        let types = self.given(given);
        self.validate_given(given);
        self.order = Order::Same;
        let (mut held, class) = (held, t);
        let mut t = self.create_class(n, t, &args, wrong, Given { diamond, ..types });
        let order = if body.is_none() { self.order } else { Order::Same };
        if let Some(b) = body
            && t != ERR
        {
            let env = (self.env.lambda != 0).then(|| self.env.clone());
            self.pending.push((n, env));
            self.sym[b] = NONE;
            if !self.is_open(t) {
                let mut made = core::mem::take(&mut self.postponed);
                self.ty[n] = t;
                self.bodies();
                t = self.ty[n];
                if !diamond && self.sym[b] != NONE {
                    made.insert(0, self.sym[b] as usize);
                    self.renumber(&made)
                }
            }
        }
        if t == ERR {
            self.recover_args(&mut held, wrong)
        }
        self.report(held, order);
        self.report_misfits();
        if body.is_some() && t == ERR && class != ERR && !diamond {
            // The body has its own errors, also if there is no such constructor.
            self.sym[n] = NONE;
            self.anonymous(n, class);
        }
        t
    }
    /// Reports `new C<>` for a class without type parameters.
    fn no_diamond(&mut self, n: usize, class: u32) -> bool {
        let wrong = self.diamond(n) != NOWHERE && self.classes[class as usize].own == 0;
        if wrong {
            self.error(E::CannotApplyDiamond, self.diamond(n));
        }
        wrong
    }
    /// Reports `new <T>C<>`.
    fn both_given(&mut self, both: bool, n: usize) -> bool {
        if both {
            self.error(E::CannotApplyDiamond, self.diamond(n));
        }
        both
    }
    /// The type of `new C<>` at `tok`, whose own arguments are still open, in a type with the arguments `around`.
    pub fn any_of(&mut self, class: u32, around: &[Ty], tok: usize) -> Ty {
        let x = &self.classes[class as usize];
        if x.own + around.len() != x.params.len() {
            return self.error(E::RawOuter, tok);
        }
        let mut args: Vec<Ty> = Vec::with_capacity(x.own + around.len());
        for i in 0..x.own {
            let v = x.params[i];
            args.push(self.g.vars[v as usize].ty)
        }
        for i in 0..around.len() {
            args.push(around[i])
        }
        self.generic(class, &args)
    }
    /// The type of `new`, `q.new n`, where `q` is of the type `on`.
    fn inner_type(&mut self, new: usize, n: usize, q: usize, on: Ty, diamond: bool) -> Ty {
        let (from, to) = self.open(n);
        let parts = self.kids[from..to].to_vec();
        self.done(from);
        let (name, body) = (if parts.is_empty() { n } else { parts[0] }, self.kind(new - 1) == Body);
        let tok = self.tok(name);
        if on == ERR {
            return ERR;
        }
        if primitive(on) || self.base(on) == NONE {
            if primitive(on) {
                self.error_before(E::TypeNeeded, q)
            } else {
                self.error(E::CannotResolve, tok);
            }
            return ERR;
        }
        let class = match self.inside(Place::Class(self.base(on)), self.word(tok), tok, false) {
            Place::Class(c) => c,
            Place::Later => return self.todo("this class of the library", n),
            _ => return ERR,
        };
        if self.no_diamond(new, class) {
            return ERR;
        }
        if self.has(class, STAT) {
            let e = if body && self.has(class, FACE) {
                E::InterfaceWithOuter
            } else {
                E::StaticWithOuter
            };
            self.error_before(e, q);
            return ERR;
        }
        let on = self.capture(on);
        let around = self.super_type(on, self.classes[class as usize].outer);
        let mut args = Vec::new();
        if !diamond {
            for i in 1..parts.len() {
                let a = parts[i];
                let t = self.type_of(a);
                args.push(if primitive(t) { self.error(E::TypeNeeded, self.tok(a)) } else { t })
            }
        }
        let own = self.classes[class as usize].own;
        if args.len() != own && self.kind(n) == TyArgs && !diamond {
            return self.error(if own == 0 { E::NoTypeParameters } else { E::TypeCount }, self.tok(new));
        }
        let around = self.args(around).to_vec();
        let whole = own + around.len() == self.classes[class as usize].params.len();
        if self.kind(n) == TyArgs && !whole || diamond {
            return self.any_of(class, &around, self.tok(new));
        }
        let raw = args.len() < own;
        if raw && whole && !around.is_empty() {
            self.error(E::MissingArguments, tok);
        }
        for i in 0..around.len() {
            args.push(around[i])
        }
        let t = if whole && !raw {
            self.generic(class, &args)
        } else {
            self.classes[class as usize].ty
        };
        self.ty[n] = t;
        t
    }
    /// The new object of `class` needs the variables of the method around it, which must be in reach, and if it is
    /// `alone`, without `outer.` in front, an outer object.
    pub fn captured_by(&mut self, class: u32, alone: bool, tok: usize, late: usize) {
        if self.out_of_reach(class, self.here(), false, tok, late) {
            return;
        }
        if alone && !self.has(class, FACE) {
            self.needs_outer(class, self.here(), tok, late)
        }
        self.keep_vars(class, self.here())
    }
    fn create_class(&mut self, n: usize, mut t: Ty, args: &[usize], wrong: bool, given: Given) -> Ty {
        let (Kind::Class(c) | Kind::Of(c, _)) = self.types[t as usize] else {
            return ERR;
        };
        let body = self.kind(n - 1) == Body;
        if self.is_enum(c) && self.kind(self.p.tree.before(self.args_of(n))) != TyOwn {
            return self.error(E::CannotCreateEnum, self.tok(n));
        }
        if self.has(c, ABS) && !body {
            return self.error(E::CannotCreate, self.tok(n));
        }
        if body && self.has(c, FACE) {
            if !args.is_empty() || wrong {
                self.error_before(E::InterfaceArguments, if args.is_empty() { n } else { args[0] });
                return ERR;
            }
            if !given.types.is_empty() {
                let first = n + 1 - self.p.tree.size(n);
                return self.error(E::InterfaceTypeArguments, self.tok(first));
            }
        }
        // With a wrong argument `javac` still looks for a constructor, but says nothing.
        let before = if wrong { self.p.errors.len() } else { usize::MAX };
        let found = if body && self.has(c, FACE) {
            self.interface_type(n, &mut t, given.diamond)
        } else {
            match self.find_constructor(t, args, self.constant_init_tok(n), n, &given) {
                Some(s) => Some(s.gives),
                None => None,
            }
        };
        self.p.errors.truncate(before);
        if wrong && given.diamond {
            self.marks[n] |= RECOVERED;
            self.need[n] = self.erased(t);
            ERR
        } else {
            found.unwrap_or(ERR)
        }
    }
    /// The type of a `new I() { ... }`, as if the interface had a constructor.
    fn interface_type(&mut self, n: usize, t: &mut Ty, diamond: bool) -> Option<Ty> {
        let init = self.words.init;
        let mut m = self.method_of[init as usize];
        while m != NONE && self.methods[m as usize].class != OBJECT {
            m = self.methods[m as usize].next
        }
        self.sym[n] = m;
        if !diamond {
            return Some(*t);
        }
        let class = self.base(*t);
        let vars = self.classes[class as usize].params[..self.classes[class as usize].own].to_vec();
        let seen = Seen {
            m,
            params: (0, 0),
            ret: *t,
            on: *t,
            vars: (0, 0),
            asks: (0, 0),
            gives: *t,
        };
        let seen = self.opened(seen, &vars);
        self.begin(seen);
        Some(seen.gives)
    }
    /// Checks the bodies of the `new C(...) { ... }` whose types are known.
    pub fn bodies(&mut self) {
        // `javac` compares the parts of a conditional with the type they are for first.
        let doubles = core::mem::take(&mut self.doubles);
        for i in 0..doubles.len() {
            self.error(E::BindingExists, doubles[i]);
        }
        let mut i = 0;
        while let Some(&(n, _)) = self.pending.get(i) {
            let t = self.ty[n];
            if self.is_open(t) {
                i += 1;
                continue;
            }
            let env = self.pending.remove(i).1;
            if t != ERR && self.sym[n] != NONE {
                let binds = core::mem::take(&mut self.binds);
                self.ty[n] = match env {
                    Some(env) => self.in_env(env, |c| c.anonymous(n, t)),
                    None => self.anonymous(n, t),
                };
                self.binds = binds
            }
        }
    }
    /// Has the type a part that no program can write?
    fn unnamed_parts(&self, t: Ty) -> bool {
        match self.types[t as usize] {
            Kind::Mix(_) => true,
            Kind::Var(v) => self.g.vars[v as usize].name == NONE,
            Kind::Array(of) | Kind::Wild(_, of) => self.unnamed_parts(of),
            Kind::Of(..) => {
                let args = self.args(t);
                for i in 0..args.len() {
                    if self.unnamed_parts(args[i]) {
                        return true;
                    }
                }
                false
            }
            _ => false,
        }
    }
    /// Makes the class of `n`, which extends or implements the type `t`, and checks it. Returns its type.
    fn anonymous(&mut self, n: usize, t: Ty) -> Ty {
        let (b, above) = (n - 1, self.base(t));
        let diamond = self.diamond(n);
        let (place, name) = (self.here(), self.words.empty);
        let mut body = Vec::new();
        self.p.tree.children(b, &mut body);
        let interface = self.has(above, FACE);
        if !self.is_enum(above) && self.classes[above as usize].sort & IS_SEALED != 0 {
            self.error(E::LocalExtendSealed, self.tok(b));
        }
        if self.has(above, FIN) {
            self.error(E::FinalClass, self.type_place(self.p.tree.before(self.args_of(n))));
        }
        if diamond != NOWHERE
            && let Some(e) = self.denied_type(t)
        {
            self.error(e, self.tok(n) - 1);
        }
        if diamond != NOWHERE {
            let mut bad = false;
            let count = self.args(t).len();
            for i in 0..count {
                let a = self.args(t)[i];
                if !matches!(self.types[a as usize], Kind::Var(_)) && self.unnamed_parts(a) {
                    bad = true;
                    break;
                }
            }
            if bad {
                return self.error(E::CannotApplyDiamond, diamond);
            }
        }
        let (outer, file) = (place.class, self.env.file);
        let id = self.new_class(Class {
            name,
            package: self.imports[file].package,
            tok: if self.is_enum(above) { self.tok(n) } else { self.tok(b) } + 1,
            node: b,
            file,
            outer,
            params: if place.stat { Vec::new() } else { self.classes[outer as usize].params.clone() },
            place,
            vars: self.env.vars.clone(),
            number: self.next_number(outer, name),
            sup: if interface { OBJECT } else { above },
            interfaces: if interface { alloc::vec![above] } else { Vec::new() },
            direct: if interface {
                alloc::vec![self.classes[OBJECT as usize].ty, t]
            } else {
                alloc::vec![t]
            },
            diamond: diamond != NOWHERE,
            sort: if self.in_switch_expr() { IN_SWITCH } else { 0 },
            state: 2,
            ..Class::default()
        });
        self.sym[b] = id;
        self.above[id as usize] = self.all_above(id);
        self.classes[id as usize].rank = self.rank(id);
        self.set_supers(id);
        if self.inner(id) {
            self.hide_in(id, OUTER, self.classes[outer as usize].ty)
        }
        if self.outer_object(n).is_some() {
            let around = self.classes[above as usize].outer;
            self.hide_in(id, ABOVE, self.classes[around as usize].ty)
        }
        if self.is_enum(above) {
            self.hide_enum(id);
            self.classes[above as usize].permits.push(id)
        }
        for i in 0..body.len() {
            let m = body[i];
            if matches!(self.kind(m), Class | Interface | Enum | Record | AnnoType) {
                self.enter(m, file, Level { class: id, ..Level::default() })
            }
        }
        self.classes[id as usize].body = body;
        let made = core::mem::replace(&mut self.sym[n], NONE);
        self.nested(|c| {
            c.members(id);
            c.read_members();
            c.inner_headers(id);
            // Its constructor passes everything on.
            let last = c.classes[id as usize].members.1 - 1;
            if let Member::Method(m) = c.members[last]
                && made == NONE
            {
                c.methods[m as usize].checked = true
            } else if let Member::Method(m) = c.members[last] {
                let x = &c.methods[made as usize];
                let (params, full, variable) = (x.params, x.full, x.flags & VARIABLE);
                let x = &mut c.methods[m as usize];
                (x.params, x.full, x.sup, x.checked) = (params, full, Some(made), true);
                x.flags |= variable;
                c.sym[n] = m
            }
            c.class(id)
        });
        self.this_type(id)
    }
    fn create_array(&mut self, n: usize) -> Ty {
        let _ = self.notes_of(n, 1 << 16, true);
        let (from, to) = self.open(n);
        let mut base = NOWHERE;
        let mut i = from;
        while i < to {
            let c = self.kids[i];
            if crate::notes::is_type(self.kind(c)) {
                base = c;
                break;
            }
            i += 1;
        }
        let mut t = if base != NOWHERE {
            let t = self.type_of(base);
            self.validate(base);
            t
        } else {
            ERR
        };
        let mut values = None;
        i = from;
        while i < to {
            let c = self.kids[i];
            match self.kind(c) {
                Anno => {}
                DimExpr => {
                    self.assign(c - 1, T_INT);
                    t = self.array(t, n);
                }
                Dims => t = self.array(t, n),
                ArrayInit => values = Some(c),
                _ => {}
            }
            i += 1;
        }
        self.done(from);
        if let Some(v) = values {
            self.array_values(v, t)
        }
        self.made_array(t, n);
        t
    }
    /// Reports an array of type `t` whose elements the program could not check at run time.
    pub fn made_array(&mut self, t: Ty, n: usize) {
        if !self.reifiable(t) {
            self.error(E::GenericArray, self.tok(n));
        }
    }
    /// `{ a, b, c }` as a value of type `t`.
    pub fn array_values(&mut self, n: usize, t: Ty) {
        let of = match self.types[t as usize] {
            Kind::Array(of) => of,
            _ if t == ERR => ERR,
            _ => self.error(E::InitializerType, self.tok(n)),
        };
        self.ty[n] = t;
        let (from, to) = self.open(n);
        for i in from..to {
            self.first_value(self.kids[i], of)
        }
        self.done(from);
    }

    // ---- operators ----

    /// `a + b + c + ...` leans left and can be long, so the left side is a loop.
    fn binary(&mut self, n: usize) -> Ty {
        let from = self.spine.len();
        let mut m = n;
        while is_binary(self.kind(m)) {
            self.spine.push(m);
            m = self.left(m);
        }
        let mut a = self.operand(m);
        while self.spine.len() > from {
            let Some(b) = self.spine.pop() else { break };
            let (l, r) = (self.left(b), b - 1);
            let left = core::mem::take(&mut self.binds);
            let k = self.kind(b);
            // What the left side must be for the right one to run.
            let way = (k == And) as usize;
            let rt = if matches!(k, And | Or) {
                self.with(&left[way], |c| c.operand(r))
            } else {
                self.operand(r)
            };
            a = if a == ERR || rt == ERR { ERR } else { self.apply(b, l, r, a, rt) };
            self.ty[b] = a;
            let mut right = core::mem::take(&mut self.binds);
            if matches!(k, And | Or) {
                if !self.no_double(&left[1 - way], &right[1 - way]) {
                    self.error(E::BindingExists, self.tok(b));
                }
                right[1 - way].clear();
                let mut merged = Vec::with_capacity(left[way].len() + right[way].len());
                for i in 0..left[way].len() {
                    merged.push(left[way][i])
                }
                for i in 0..right[way].len() {
                    merged.push(right[way][i])
                }
                right[way] = merged;
                self.binds = right
            }
        }
        a
    }
    fn apply(&mut self, n: usize, l: usize, r: usize, a: Ty, b: Ty) -> Ty {
        let op = self.op(n);
        let at = self.tok(n);
        if matches!(op, EQ | NE) {
            let (x, y) = (self.unboxes(a), self.unboxes(b));
            let wrong = if primitive(a) || primitive(b) {
                primitive(x) && primitive(y) && numeric(x) != numeric(y)
            } else {
                a >= T_NULL && b >= T_NULL && !self.castable(a, b)
            };
            if wrong {
                return self.error(E::Incomparable, at);
            }
        }
        let Some((on, t)) = operator(op, self.as_box(a), self.as_box(b)) else {
            return self.error(E::BinaryOperator, at);
        };
        if primitive(on) {
            self.boxes(l, on);
            self.boxes(r, on);
        }
        let (x, y) = (self.value(l), self.value(r));
        if t == T_STRING {
            let (Some(x), Some(y)) = (x, y) else {
                return t;
            };
            let (mut s, mut u) = (Vec::new(), Vec::new());
            match x {
                // Nothing reads the constant of a left part again, so a long chain does not copy it each time.
                Value::Str(x) if self.kind(l) == Binary => s = core::mem::take(&mut self.p.values.strings[x as usize]),
                _ => text(x, a, &self.p.values, &mut s),
            }
            text(y, b, &self.p.values, &mut u);
            // A byte counts for two at most, so most strings need no closer look.
            let long = s.len() + u.len() > 65534 / 2;
            let units = if long { utf16_len(&s) + utf16_len(&u) } else { 0 };
            if units > 65534 || long && modified_len(&s) + modified_len(&u) > 65534 {
                if units > 65534 {
                    let mut p = l;
                    while is_binary(self.kind(p)) {
                        p = self.left(p);
                    }
                    let tok = if matches!(self.kind(p), LitStr | LitText) { self.tok(p) } else { at };
                    self.error(E::LongString, tok);
                } else {
                    self.error_at_pos(E::StringOverflow, 0);
                }
                // The value stays short, or fields that double each other would fill the memory.
                s.clear();
                u.clear();
            }
            let v = self.p.values.string(join(s, &u));
            self.set(n, v);
        } else if let (Some(x), Some(y)) = (x, y) {
            let v = match (x, y) {
                (Value::Str(x), Value::Str(y)) => {
                    let s = &self.p.values.strings;
                    Some(Value::Int(((s[x as usize] == s[y as usize]) == (op == EQ)) as i32))
                }
                _ if matches!(op, SHL | SHR | USHR) => binary(op, convert(x, on), y),
                _ => binary(op, convert(x, on), convert(y, on)),
            };
            if let Some(v) = v {
                self.set(n, v)
            }
        }
        t
    }
    /// The left side of an assignment, or the operand of `++`.
    fn variable(&mut self, n: usize) -> Ty {
        let t = self.expr(n);
        if t == ERR {
            return ERR;
        }
        let s = self.sym[n];
        let named = matches!(self.kind(n), Name | NameLv);
        if self.kind(n) == Index {
            return t;
        }
        if !named && self.kind(n) != FieldGet {
            return self.error_at(if self.kind(n) == This { E::AssignThis } else { E::UnexpectedType }, n);
        }
        if s == LENGTH {
            return self.error_at(E::AssignFinal, n);
        }
        let v = self.var(s);
        // A final variable without an initializer may be set once; flow analysis counts. A field only
        // counts by its simple name or as `this.x`, where its own class sets up its fields.
        let own = named || self.kind(n - 1) == This && self.p.tree.size(n - 1) == 1;
        let place = (self.env.init || self.env.ctor) && v.class == self.env.class && (v.flags & STAT != 0) == self.env.stat;
        let compact = self.env.compact != 0
            && self.kind(n) == FieldGet
            && self.kind(n - 1) == This
            && self.p.toks.kind(self.tok(n - 1)) == THIS
            && s & FIELD != 0
            && v.class == self.env.class
            && v.flags & STAT == 0;
        let blank = v.flags & HAS_INIT == 0 && if s & FIELD == 0 { v.code == self.env.code } else { own && place && !compact };
        if v.flags & FIN != 0 && !blank {
            let resource = s & FIELD == 0 && v.flags & RESOURCE != 0;
            self.error_at(if resource { E::ResourceAssigned } else { E::AssignFinal }, n);
        }
        t
    }
}
