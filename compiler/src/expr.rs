//! Expressions other than names and calls: operators, assignments, casts, `new` and arrays.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::literal::{Value, modified_len, utf16_len};
use crate::resolve::{Fits, Place};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

impl Checker<'_, '_> {
    /// Checks `n` as a value for a variable, result or condition of type `to`.
    pub fn assign(&mut self, n: usize, to: Ty) {
        let first = self.p.errors.len();
        let t = self.expr(n);
        if t != ERR && to != ERR {
            self.fit(n, to);
        } else if to != ERR && matches!(self.kind(n), Cond | SwitchExpr) {
            // One part is wrong. `javac` has compared those in front of it by then.
            let before = self.p.errors.len();
            self.fit_parts(n, to);
            for i in before..self.p.errors.len() {
                let at = self.p.errors[i].1;
                let place = first + self.p.errors[first..i].iter().position(|e| e.1 > at).unwrap_or(i - first);
                self.p.errors[place..=i].rotate_right(1)
            }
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
        for p in parts {
            self.fit_parts(p, to)
        }
    }
    /// Can the checked expression `n` be given to something of type `to`? Reports it if not. A switch
    /// expression, and a conditional that is not about numbers, hand the question to their parts.
    pub fn fit(&mut self, n: usize, to: Ty) -> bool {
        let t = self.ty[n];
        if t == ERR || to == ERR {
            return true;
        }
        match self.kind(n) {
            SwitchExpr => {
                let mut ok = true;
                let before = self.p.errors.len();
                for v in self.results(n) {
                    ok &= self.fit(v, to)
                }
                // `javac` compares each result when it comes to it, before it looks at the code after it.
                let end = self.pos(self.p.toks.val(self.tok(self.p.tree.before_all(n) + 1)) as usize);
                for i in before..self.p.errors.len() {
                    let at = self.p.errors[i].1;
                    let place = self.p.errors[..i].iter().position(|e| e.1 > at && e.1 < end).unwrap_or(i);
                    self.p.errors[place..=i].rotate_right(1)
                }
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
        if t != T_MIXED && (self.assignable(t, to) || self.loose(t, to)) {
            self.need[n] = to;
            self.boxes(n, to);
            return true;
        }
        self.error_at(E::Incompatible, n);
        false
    }
    /// Notes that the value of `n` goes into a box or comes out of one, if it does when it is used as a `to`.
    pub fn boxes(&mut self, n: usize, to: Ty) {
        let t = self.ty[n];
        if primitive(t) && to > T_NULL {
            self.marks[n] |= BOX
        } else if self.unboxes(t) != t && primitive(to) {
            self.marks[n] |= UNBOX
        }
    }
    /// Is `n` a conditional that hands the question for its type to its two values? One about numbers or
    /// about `boolean` has a type of its own. For `javac` the word `null` counts as both.
    pub fn divided(&self, n: usize) -> bool {
        let own = |n: usize| match self.ty[n] {
            T_NULL => true,
            T_MIXED => self.kind(n) == Cond && !self.divided(n),
            t => primitive(self.unboxes(t)),
        };
        let (_, a, b) = self.arms(n);
        !(own(a) && own(b))
    }
    /// The condition, and the two values.
    pub fn arms(&self, n: usize) -> (usize, usize, usize) {
        let b = n - 1;
        let a = self.p.tree.before(b) - 1;
        (self.p.tree.before(a) - 1, a, b)
    }
    /// The common type of the parts of a conditional or switch expression; `T_MIXED` for one without a name.
    fn common(&mut self, parts: &[usize]) -> Ty {
        let ty = |n: &usize| self.ty[*n];
        let first = parts.first().map_or(ERR, ty);
        if parts.iter().any(|n| ty(n) == ERR) {
            return ERR;
        }
        if parts.iter().all(|n| ty(n) == first) && (first <= T_NULL || self.caught(parts[0]) == first) {
            return first;
        }
        let ty = |n: &usize| self.ty[*n];
        if parts.iter().any(|n| ty(n) == T_VOID) {
            return T_MIXED;
        }
        let inner = |n: &usize| self.unboxes(self.ty[*n]);
        if !parts.iter().all(|n| primitive(inner(n))) {
            return self.common_object(parts);
        }
        if parts.iter().all(|n| inner(n) == inner(&parts[0])) {
            return inner(&parts[0]);
        }
        // A narrow type wins if every other part is an `int` constant that fits it. Two equal types only
        // count as the same if neither is a constant, as in `javac`.
        for p in parts {
            let t = inner(p);
            if t < T_INT
                && parts.iter().all(|q| {
                    q == p || inner(q) == t && self.cst[*p] == 0 && self.cst[*q] == 0 || ty(q) == T_INT && matches!(self.value(*q), Some(Value::Int(v)) if fits(v, t))
                })
            {
                return t;
            }
        }
        let wide = [T_BYTE, T_CHAR, T_SHORT, T_INT, T_LONG, T_FLOAT, T_DOUBLE];
        match wide.into_iter().find(|w| parts.iter().all(|n| widens(inner(n), *w))) {
            Some(w) => w,
            None => self.common_object(parts),
        }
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
        let types: Vec<Ty> = parts.iter().map(|n| boxed(self.caught(*n))).collect();
        for &t in types.iter().filter(|t| **t > T_NULL) {
            if types.iter().all(|u| self.subtype(*u, t) || self.unchecked(*u, t)) {
                return t;
            }
        }
        self.common_type(&types)
    }

    pub fn expr(&mut self, n: usize) -> Ty {
        self.here = n;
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
                    self.this_of(c, self.tok(n))
                } else {
                    match self.type_site(n - 1, false) {
                        Place::Class(c) => self.this_of(c, self.tok(n) - 1),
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
                        None => self.error(E::BinaryOperator, self.tok(n)),
                        Some((_, T_STRING)) if self.castable(T_STRING, t) => t,
                        Some((_, of)) if of == T_STRING || is_box(own) && (own != t || of != unboxed(t)) => {
                            self.error_before(E::Incompatible, n - 1);
                            ERR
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
                self.expr(a);
                self.expr(b);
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
            SwitchExpr => {
                self.switch(n);
                let parts = self.results(n);
                let empty = self.p.tree.kind(n - 1) == SwitchMark;
                if parts.is_empty() && !empty {
                    self.error(E::SwitchNoResult, self.tok(n))
                } else {
                    let t = self.common(&parts);
                    for p in parts {
                        self.boxes(p, t)
                    }
                    t
                }
            }
            Cast => {
                let to = self.type_of(self.p.tree.before(n - 1));
                self.validate(self.p.tree.before(n - 1));
                let t = self.known(n - 1);
                if to == T_VOID {
                    self.error(E::VoidHere, self.tok(self.p.tree.before(n - 1)))
                } else if t == ERR || to == ERR {
                    to
                } else if self.convertible(t, to) {
                    self.boxes(n - 1, to);
                    if let Some(v) = self.value(n - 1)
                        && plain(to)
                    {
                        self.set(n, convert(v, to))
                    }
                    to
                } else {
                    self.error_before(E::Incompatible, n - 1);
                    ERR
                }
            }
            InstanceOf => {
                let q = self.p.tree.before(n - 1);
                let t = self.known(q);
                if matches!(self.kind(n - 1), TypePat | RecPat | AnyPat) {
                    return self.todo("patterns", n);
                }
                let to = self.type_of(n - 1);
                self.validate(n - 1);
                if t != ERR && to != ERR {
                    if t < T_NULL {
                        self.error_at(if t == T_VOID { E::Incompatible } else { E::Preview }, q);
                    } else if to < T_NULL {
                        self.error(E::Preview, self.tok(n - 1));
                    } else if !self.castable(t, to) {
                        self.error_before(E::Incompatible, q);
                    } else if !self.reifiable(to) && !self.safe(t, to) {
                        self.error_before(E::UnsafeTest, q);
                    }
                }
                T_BOOL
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
            ClassLit => self.todo("class literals", n),
            Lambda | MethodRef | NewRef => self.todo("lambdas", n),
            Super => {
                self.site(n, false);
                ERR
            }
            _ => self.todo("this expression", n),
        };
        self.ty[n] = t;
        t
    }
    /// Can a cast turn a value of one type into the other?
    fn convertible(&mut self, t: Ty, to: Ty) -> bool {
        let t = if primitive(to) { self.as_box(t) } else { t };
        match (primitive(t), primitive(to)) {
            (true, true) => t == to || numeric(t) && numeric(to),
            (false, false) => t >= T_NULL && to > T_NULL && self.castable(t, to),
            // An object that is not known to be a box is first cast to one.
            (false, true) if !is_box(t) => t > T_NULL && self.subtype(boxed(to), t),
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
        match self.expr(n) {
            T_MIXED => self.unnamed(n),
            t => t,
        }
    }
    /// A value whose type has no name, where that type matters.
    pub fn unnamed(&mut self, n: usize) -> Ty {
        let parts = match self.kind(n) {
            Cond => {
                let (_, a, b) = self.arms(n);
                alloc::vec![a, b]
            }
            _ => self.results(n),
        };
        match parts.into_iter().find(|p| self.ty[*p] == T_VOID) {
            Some(p) => {
                self.error_before(E::VoidHere, p);
                ERR
            }
            None => self.todo("a value of several types", n),
        }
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

    // ---- new ----

    fn create(&mut self, n: usize) -> Ty {
        let (from, to) = self.open(n);
        let mut i = from;
        let mut plain = true;
        while !matches!(self.kind(self.kids[i]), TyName | TyQual | TyArgs | TyPrim) && i + 1 < to {
            // An outer object or type arguments.
            plain = false;
            i += 1
        }
        let ty = self.kids[i];
        let nodes: Vec<usize> = self.kids[i + 1..to].to_vec();
        self.done(from);
        let Some(&args) = nodes.first().filter(|a| plain && nodes.len() == 1 && self.kind(**a) == Args) else {
            return self.todo("anonymous and inner classes", n);
        };
        let mut t = self.type_of(ty);
        self.validate(ty);
        if matches!(self.types[t as usize], Kind::Var(_)) || self.has_wildcard(ty) {
            t = self.error(E::TypeNeeded, self.type_place(ty))
        }
        let (args, wrong, held) = self.arguments(args);
        let t = self.create_class(n, t, &args, wrong);
        self.report(held);
        t
    }
    fn create_class(&mut self, n: usize, t: Ty, args: &[usize], wrong: bool) -> Ty {
        let (Kind::Class(c) | Kind::Of(c, _)) = self.types[t as usize] else {
            return ERR;
        };
        let outer = self.classes[c as usize].outer;
        if outer != NONE && self.classes[outer as usize].implicit && !self.has(c, STAT) && self.env.stat {
            return self.error(E::NonStatic, self.tok(n));
        }
        if self.has(c, ABS) {
            return self.error(E::CannotCreate, self.tok(n));
        }
        // With a wrong argument `javac` still looks for a constructor, but says nothing.
        let before = if wrong { self.p.errors.len() } else { usize::MAX };
        let found = self.find_constructor(t, args, self.tok(n), n).is_some();
        self.p.errors.truncate(before);
        if found { t } else { ERR }
    }
    fn create_array(&mut self, n: usize) -> Ty {
        let (from, to) = self.open(n);
        let mut t = self.type_of(self.kids[from]);
        self.validate(self.kids[from]);
        let mut values = None;
        for i in from + 1..to {
            let c = self.kids[i];
            match self.kind(c) {
                DimExpr => {
                    self.assign(c - 1, T_INT);
                    t = self.array(t, n);
                }
                Dims => t = self.array(t, n),
                ArrayInit => values = Some(c),
                _ => _ = self.todo("annotations on types", c),
            }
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
            let rt = self.operand(r);
            a = if a == ERR || rt == ERR { ERR } else { self.apply(b, l, r, a, rt) };
            self.ty[b] = a;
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
            return self.error_at(E::UnexpectedType, n);
        }
        if s == LENGTH {
            return self.error_at(E::AssignFinal, n);
        }
        let v = self.var(s);
        // A final variable without an initializer may be set once; flow analysis counts. A field only
        // counts by its simple name or as `this.x`, where its own class sets up its fields.
        let own = named || self.kind(n - 1) == This && self.p.tree.size(n - 1) == 1;
        let place = (self.env.init || self.env.ctor) && v.class == self.env.class && (v.flags & STAT != 0) == self.env.stat;
        let blank = v.flags & HAS_INIT == 0 && (s & FIELD == 0 || own && place);
        if v.flags & FIN != 0 && !blank {
            self.error_at(E::AssignFinal, n);
        }
        t
    }
}
