//! The objects of lambdas and method references. Each expression gets a class of its own with one method. Its hidden
//! fields keep what the code uses of its surroundings. The code still belongs to the class around it.
use crate::check::*;
use crate::fold::*;
use crate::generic::T_SERIALIZABLE;
use crate::link::{Func, Linker, Need, Target};
use crate::tree::*;
use alloc::vec::Vec;
use core::cmp::Reverse;

pub struct Closure {
    /// The `Lambda`, `MethodRef` or `NewRef`.
    pub node: usize,
    /// The class whose code it is in, and that of its objects.
    pub class: u32,
    pub own: u32,
    pub m: u32,
    /// The method of the interface.
    pub of: u32,
    /// The parameters and the result that it has for its type. Those of its method can be more general.
    pub types: Vec<Ty>,
    pub ret: Ty,
}
/// What a method reference does when it is called.
pub struct Adapter {
    /// The method or constructor, or `NONE` for an array.
    pub m: u32,
    /// The type of the object it is called on.
    pub on: Ty,
    /// Is that the first parameter?
    pub unbound: bool,
    /// The types that the other parameters are converted to.
    pub args: Vec<Ty>,
    /// The type of the array for the last ones, and how many are not in it.
    pub list: Option<(usize, Ty)>,
    /// The result as the method declares it, and as the program knows it.
    pub ret: Ty,
    pub gives: Ty,
}

impl Checker<'_, '_> {
    pub fn is_function(&self, n: usize) -> bool {
        matches!(self.kind(n), Lambda | MethodRef | NewRef) && self.sym[n] != NONE
    }
    pub fn function_of(&mut self, n: usize) -> &mut crate::lambda::Made {
        let id = self.sym[n] as usize;
        if self.kind(n) == Lambda {
            &mut self.lambdas[id].made
        } else {
            &mut self.refs[id].made
        }
    }
    /// Does `javac` make a method for this reference, like for a lambda?
    pub fn like_lambda(&self, n: usize) -> bool {
        let r = &self.refs[self.sym[n] as usize];
        let Some((s, _, spread)) = r.found else { return true };
        let class = self.methods[s.m as usize].class;
        spread
            || self.element(r.on) != ERR && self.methods[s.m as usize].name == self.words.clone
            || self.kind(self.p.tree.before_all(n)) == Super
            || r.new && (self.inner(class) || self.below_code(class, false))
    }
    /// The method of `Number` that turns the result `from` of what the reference `n` calls into the basic type `to`.
    /// The JDK does that if no class of a box is in sight: `Integer` for a `long` is no failure then.
    pub fn number_method(&mut self, n: usize, from: Ty, to: Ty) -> Option<u32> {
        if primitive(from) || is_box(from) || !primitive(to) || matches!(to, T_CHAR | T_BOOL) || self.like_lambda(n) {
            return None;
        }
        let class = self.library_class(self.words.lang, "Number");
        self.read(class);
        let name = match to {
            T_BYTE => "byteValue",
            T_SHORT => "shortValue",
            T_INT => "intValue",
            T_LONG => "longValue",
            T_FLOAT => "floatValue",
            _ => "doubleValue",
        };
        let name = self.p.names.id(name);
        for m in 0..self.methods.len() {
            if self.methods[m].class == class && self.methods[m].name == name {
                return Some(m as u32);
            }
        }
        None
    }
    /// The value of a condition for which `javac` writes no code, because its left side decides it.
    pub fn decided(&self, mut n: usize) -> Option<bool> {
        let k = self.kind(n);
        if let Some(crate::literal::Value::Int(v)) = self.value(n) {
            return Some(v != 0);
        }
        match k {
            Unary => self.decided(n - 1).map(|x| !x),
            Cond => {
                let (c, a, b) = self.arms(n);
                self.decided(if self.decided(c)? { a } else { b })
            }
            And | Or => {
                let mut parts = Vec::new();
                while self.kind(n) == k {
                    parts.push(n - 1);
                    n = self.left(n)
                }
                let mut left = self.decided(n)?;
                while left == (k == And)
                    && let Some(n) = parts.pop()
                {
                    left = self.decided(n)?
                }
                Some(left)
            }
            _ => None,
        }
    }
    /// Names the methods that `javac` makes for the lambdas of a class, as stack traces show them. An outer lambda
    /// comes before those in it, and code that is left out has none. A reference that is no part of a lambda has the
    /// name of the field whose first value it is in.
    pub fn name_functions(&mut self, class: u32) {
        let mut counts: Vec<(Vec<u8>, i64, bool)> = Vec::new();
        let (from, to) = self.classes[class as usize].members;
        for i in from..to {
            let mut field = NONE;
            let mut starts = false;
            let (root, stat, name) = match self.members[i] {
                Member::Field(f) if self.fields[f as usize].flags & HAS_INIT != 0 => {
                    let v = &self.fields[f as usize];
                    field = v.name;
                    (v.node - 1, v.flags & STAT != 0, NONE)
                }
                Member::Init(n, stat) => (n - 1, stat, NONE),
                Member::Method(m) => {
                    let x = &self.methods[m as usize];
                    let Some(body) = x.body else { continue };
                    starts = x.name == self.words.init;
                    (body, false, if x.name == self.words.init { NONE } else { x.name })
                }
                _ => continue,
            };
            let name = match name {
                NONE if stat => b"static",
                NONE => &b"new"[..],
                name => self.p.names.get(name),
            }
            .to_vec();
            // Rust's `sort` would add 5 KB to the compiler.
            let mut all: Vec<usize> = Vec::new();
            for n in self.functions_in(root) {
                let place = |n: usize| (n + 1 - self.p.tree.size(n), Reverse(n));
                let (mut lo, mut hi) = (0, all.len());
                while lo < hi {
                    let mid = lo + (hi - lo) / 2;
                    if place(all[mid]) < place(n) { lo = mid + 1 } else { hi = mid }
                }
                all.insert(lo, n)
            }
            // The last lambda that is not in another one.
            let mut outer = 0;
            for n in all {
                let mut name = &name;
                let own;
                if self.kind(n) == Lambda {
                    outer = outer.max(n)
                } else if field != NONE && n > outer {
                    own = self.p.names.get(field).to_vec();
                    name = &own
                }
                // Those that can be written out are counted by themselves.
                let to = self.function_of(n).to;
                let base = self.base(to);
                let apart = base != NONE && self.above[base as usize].contains(&self.base(T_SERIALIZABLE));
                let mut k = counts.len();
                for i in 0..counts.len() {
                    if counts[i].0 == *name && counts[i].2 == apart {
                        k = i;
                        break;
                    }
                }
                if k == counts.len() {
                    counts.push((name.clone(), 0, apart))
                }
                let full = [b"lambda$", &name[..], b"$", &crate::num::integer(counts[k].1)].concat();
                counts[k].1 += 1;
                let id = self.p.names.id(&full);
                let made = self.function_of(n);
                (made.name, made.starts) = (id, starts)
            }
        }
    }
    /// The lambdas below `root` and the references like them.
    fn functions_in(&self, root: usize) -> Vec<usize> {
        let (mut all, mut dead) = (Vec::new(), Vec::new());
        // `javac` keeps the choice that is never made if a class is declared in it.
        let classless = |n: usize| {
            for x in n + 1 - self.p.tree.size(n)..=n {
                if matches!(self.kind(x), LocalClass | Body) {
                    return false;
                }
            }
            true
        };
        let (mut n, end) = (root + 1, root + 1 - self.p.tree.size(root));
        while n > end {
            n -= 1;
            while dead.last().is_some_and(|d| *d > n) {
                dead.pop();
            }
            let k = self.kind(n);
            if matches!(k, LocalClass | Body) || dead.last() == Some(&n) {
                n = n + 1 - self.p.tree.size(n);
                continue;
            }
            match k {
                _ if self.is_function(n) && (k == Lambda || self.like_lambda(n)) => all.push(n),
                If => {
                    let mut kids = Vec::new();
                    self.p.tree.children(n, &mut kids);
                    let other = |c: bool| kids.get(if c { 4 } else { 2 }).copied();
                    if let Some(d) = self.decided(kids[0]).and_then(other)
                        && classless(d)
                    {
                        dead.push(d)
                    }
                }
                Cond => {
                    let (c, a, b) = self.arms(n);
                    if let Some(d) = self.decided(c).map(|c| if c { b } else { a })
                        && classless(d)
                    {
                        dead.push(d)
                    }
                }
                And | Or if self.decided(self.left(n)) == Some(k == Or) => dead.push(n - 1),
                _ => {}
            }
        }
        all
    }
    /// What the reference `n` does for `count` parameters.
    pub fn adapter(&mut self, n: usize, types: &[Ty]) -> Adapter {
        let r = &self.refs[self.sym[n] as usize];
        let (on, new, gives, list) = (r.on, r.new, r.gives, r.list);
        let Some((s, unbound, spread)) = r.found else {
            let t = self.erased(on);
            return Adapter {
                m: NONE,
                on: t,
                unbound: false,
                args: alloc::vec![T_INT],
                list: None,
                ret: t,
                gives: t,
            };
        };
        let x = &self.methods[s.m as usize];
        let (class, ret, copy) = (x.class, x.ret, x.class == OBJECT && x.name == self.words.clone);
        let mut args = self.types_of(s.m).to_vec();
        let owner = self.classes[class as usize].ty;
        let mut on = if unbound { types[0] } else { self.erased(on) };
        if !self.is_a(on, owner) {
            on = owner
        }
        let mut into = None;
        if spread {
            let list = self.erased(list);
            args.pop();
            into = Some((args.len(), list));
            args.resize(types.len() - usize::from(unbound), self.element(list))
        }
        let copy = copy && self.element(on) != ERR;
        Adapter {
            m: s.m,
            on,
            unbound,
            args,
            list: into,
            ret: match () {
                _ if new => owner,
                _ if copy => on,
                _ => ret,
            },
            gives: if new || copy { on } else { self.erased(gives) },
        }
    }
    /// How the reference `n` finds the method that it calls on an object.
    pub fn target_of(&self, n: usize, a: &Adapter) -> Target {
        let x = &self.methods[a.m as usize];
        if x.flags & STAT != 0 {
            Target::Static(a.m)
        } else if x.class == OBJECT && x.name == self.words.clone && self.element(a.on) != ERR {
            Target::Copy(a.on)
        } else if (x.flags | self.classes[x.class as usize].flags) & (FIN | PRIV) != 0 || self.kind(self.p.tree.before_all(n)) == Super {
            Target::Exact(a.m)
        } else {
            Target::Virtual(a.m, self.class_type(a.on).unwrap_or(OBJECT))
        }
    }
}

impl Linker<'_, '_, '_> {
    /// Makes the class for the lambda or reference `n`.
    pub fn closure(&mut self, n: usize) {
        if self.c.function_of(n).class != NONE {
            return;
        }
        let lambda = self.c.kind(n) == Lambda;
        let Some(f) = self.c.stands_for(n) else { return };
        if self.c.function_of(n).name == NONE && (lambda || self.c.like_lambda(n)) {
            self.c.name_functions(self.class)
        }
        let to = self.c.function_of(n).to;
        let mut types = Vec::new();
        for i in f.params.0..f.params.1 {
            types.push(self.c.erased(self.c.params[i]))
        }
        let ret = self.c.erased(f.ret);
        let own = self.c.closure_class(n, to, self.class);
        self.c.function_of(n).class = own;
        let m = self.c.methods.len() as u32;
        let x = &self.c.methods[f.m as usize];
        let method = Method {
            class: own,
            name: x.name,
            node: NOWHERE,
            params: x.params,
            ret: x.ret,
            flags: PUB,
            checked: true,
            ..Method::default()
        };
        self.c.methods.push(method);
        self.l.method.push(NONE);
        self.l.indirect.push(false);
        self.l.wide.push(false);
        self.l.first.push(NONE);
        self.l.plain.push(false);
        self.seen.push(false);
        self.l.closures.push(Closure {
            node: n,
            class: self.class,
            own,
            m,
            of: f.m,
            types,
            ret,
        });
        let name = self.c.function_of(n).name;
        self.l.names.push(name);
        self.surroundings(n, own);
        self.l.late.resize(self.c.fields.len(), false);
        self.use_class(own);
        self.created(self.c.classes[own as usize].ty)
    }
    /// Gives the class `own` a field for `this` and for each variable that the code of `n` uses from outside.
    fn surroundings(&mut self, n: usize, own: u32) {
        let class = self.class;
        let this = |s: &mut Self| s.c.hide_in(own, OUTER, s.c.classes[class as usize].ty);
        let (mut x, mut first) = (n + 1, n + 1 - self.c.p.tree.size(n));
        if self.c.kind(n) != Lambda {
            // What is in front belongs to the code around.
            let q = self.c.p.tree.before_all(n);
            if self.c.kind(q) == Super {
                this(self)
            } else if !self.c.refs[self.c.sym[n] as usize].stat {
                self.c.hide_in(own, ABOVE, self.c.ty[q]);
                self.object(q)
            }
            first = n
        }
        while x > first {
            x -= 1;
            let (k, s) = (self.c.kind(x), self.c.sym[x]);
            if matches!(k, LocalClass | Body) {
                x = x + 1 - self.c.p.tree.size(x);
                continue;
            }
            if self.c.value(x).is_some() {
                continue;
            }
            match k {
                This | Super => this(self),
                Name | NameLv if s < FIELD => self.variable(n, own, s),
                Name | NameLv if s < LENGTH && self.c.fields[(s & !FIELD) as usize].flags & STAT == 0 => this(self),
                Call if s != NONE && self.c.methods[s as usize].flags & STAT == 0 && self.c.qualifier_of(x).is_none() => this(self),
                New | NewRef if s != NONE => {
                    let mut given = false;
                    let mut m = s;
                    if k == New {
                        given = self.c.outer_object(x).is_some() && self.c.kind(x - 1) != Body
                    } else if let Some((s, ..)) = self.c.refs[s as usize].found {
                        m = s.m
                    } else {
                        continue;
                    }
                    let made = self.c.methods[m as usize].class;
                    for (what, _) in self.c.classes[made as usize].hidden.clone() {
                        match what {
                            OUTER if !given => this(self),
                            ORDINAL.. => {}
                            v => self.variable(n, own, v),
                        }
                    }
                }
                _ => {}
            }
        }
    }
    fn variable(&mut self, n: usize, own: u32, v: u32) {
        let x = &self.c.locals[v as usize];
        let inside = x.class == self.class && (n + 1 - self.c.p.tree.size(n)..n).contains(&x.node);
        if !inside && x.cst == 0 {
            self.c.hide_in(own, v, x.ty)
        }
    }
    /// The code behind a lambda or reference.
    pub fn closure_code(&mut self, k: usize) {
        let x = &self.l.closures[k];
        let (n, m, types, ret) = (x.node, x.m, x.types.clone(), x.ret);
        self.class = x.class;
        let own = self.c.types_of(m).to_vec();
        let gives = self.c.methods[m as usize].ret;
        let count = own.len().min(types.len());
        for i in 0..count {
            self.cast(own[i], types[i])
        }
        if self.c.kind(n) == Lambda {
            self.cast(ret, gives);
            return self.scan(n - 1);
        }
        let a = self.c.adapter(n, &types);
        let from = &types[usize::from(a.unbound)..];
        let count = from.len().min(a.args.len());
        for i in 0..count {
            self.turn(from[i], a.args[i])
        }
        if let Some((_, t)) = a.list {
            self.created(t)
        }
        if a.m == NONE {
            self.need(Need::Size);
            self.array(a.ret, 1);
            return;
        }
        if a.unbound {
            self.cast(types[0], a.on);
            self.need(Need::None)
        }
        let class = self.c.methods[a.m as usize].class;
        if self.c.kind(n) == NewRef {
            self.use_class(class);
            return self.create(a.m);
        }
        match self.c.target_of(n, &a) {
            Target::Static(m) => {
                self.use_class(class);
                self.method(m)
            }
            Target::Exact(m) => self.method(m),
            Target::Virtual(m, on) => self.call(m, on),
            Target::Copy(t) => {
                if self.l.find(Func::Clone(t)) == NONE {
                    self.l.funcs.push(Func::Clone(t))
                }
            }
        }
        if gives != T_VOID {
            if let Some(m) = self.c.number_method(n, a.ret, gives) {
                let class = self.c.methods[m as usize].class;
                self.cast(a.ret, self.c.classes[class as usize].ty);
                self.call(m, class)
            } else if primitive(gives) && !primitive(a.ret) {
                self.cast(a.ret, a.gives);
            }
            self.turn(a.ret, gives)
        }
    }
    /// A value of the type `from` is used as a `to`.
    fn turn(&mut self, from: Ty, to: Ty) {
        match (primitive(from), primitive(to)) {
            (true, false) => self.boxing(from),
            (false, true) => self.need(Need::None),
            (false, false) => self.cast(from, to),
            _ => {}
        }
    }
}
impl Checker<'_, '_> {
    /// A new class for the objects of the lambda or reference `n` of the type `to` in the code of `class`.
    fn closure_class(&mut self, n: usize, to: Ty, class: u32) -> u32 {
        let direct = match self.types[to as usize] {
            Kind::Mix(c) => self.classes[c as usize].direct.clone(),
            _ => alloc::vec![to],
        };
        let x = &self.classes[class as usize];
        let (library, file) = (x.library, x.file);
        let mut interfaces = Vec::new();
        for &t in &direct {
            let c = self.base(t);
            if c != OBJECT {
                interfaces.push(c)
            }
        }
        let new = Class {
            name: self.p.names.id("$Lambda"),
            outer: class,
            flags: STAT | FIN,
            sort: LONG_NAME,
            tok: self.tok(n),
            node: n,
            library,
            file,
            sup: OBJECT,
            interfaces,
            direct,
            state: 2,
            checked: true,
            ..Class::default()
        };
        let id = self.new_class(new);
        self.above[id as usize] = self.all_above(id);
        self.set_supers(id);
        id
    }
}
