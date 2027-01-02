//! What the program needs, starting from `main`: which methods and class initializers, which classes it
//! creates, and what each call can reach.
//!
//! A method of an object is only needed if some call can reach it on a class that is created. Both lists
//! grow together until nothing changes.
use crate::check::*;
use crate::closures::Closure;
use crate::fold::*;
use crate::generic::{T_CLONEABLE, T_SERIALIZABLE, has_pair, has_u32};
use crate::literal::Value;
use crate::names::Names;
use crate::patterns::NEEDS_ALL;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum Func {
    /// A method, or a constructor that works on an object that exists.
    Method(u32),
    /// `new` with this constructor.
    Create(u32),
    /// The static initializers of a class.
    Static(u32),
    /// Runs them the first time the class is used.
    First(u32),
    /// Is an object of this type? Only for interfaces and arrays.
    Test(Ty),
    /// Creates an array of this type with this many sizes, at least two.
    Array(Ty, u32),
    /// Copies an array of this type.
    Clone(Ty),
    /// May this value be put into this array?
    Store,
    /// The export that starts everything.
    Run,
    /// Calls itself until the stack is full, and adds up the bytes.
    Probe,
}
/// A call of `method` on a value of a class, when more than one method can run.
pub struct Reach {
    /// The class numbers it can meet, in order: the first of each group, and the method for the group.
    pub groups: Vec<(u32, u32)>,
    /// Which of the arrays of functions has the methods, or `NONE` for comparisons, and where, as the distance from the class number.
    pub array: u32,
    pub offset: i32,
}
/// The method of the library that the emitter needs for something Java does by itself.
#[derive(Clone, Copy)]
pub enum Need {
    None,
    Index,
    Size,
    Cast,
    Store,
    Divide,
    Remainder,
    Join,
    Hash,
    Same,
    Start,
    Again,
    Suppress,
    /// Only if some code of the program could notice that the stack is full.
    Overflow,
    Match,
    Wrapped,
    ClassOf,
    Link,
}
const NEEDS: [(&str, &str); 18] = [
    ("Fail", "none"),
    ("Fail", "index"),
    ("Fail", "size"),
    ("Fail", "cast"),
    ("Fail", "store"),
    ("Fail", "divide"),
    ("Numbers", "remainder"),
    ("Text", "join"),
    ("Text", "hash"),
    ("Text", "same"),
    ("Fail", "start"),
    ("Fail", "again"),
    ("", "addSuppressed"),
    ("Fail", "overflow"),
    ("Fail", "match"),
    ("Fail", "wrapped"),
    ("java.lang.Class", "of"),
    ("Mem", "link"),
];

/// The functions that a module can import, in their order. `write` is always there, and `frames` comes with `trace`.
pub const HOST: [&[u8]; 7] = [b"write", b"trace", b"frames", b"exit", b"clock", b"random", b"read"];

#[derive(Default)]
pub struct Links {
    pub funcs: Vec<Func>,
    /// The place in `funcs` of every method, of the `Create` of every constructor, of the `First` of every
    /// class, and of the `Test` of every type, or `NONE`.
    pub method: Vec<u32>,
    pub create: Vec<u32>,
    pub first: Vec<u32>,
    pub test: Vec<u32>,
    /// Static fields that get their value from code, not from their global's first value.
    pub late: Vec<bool>,
    /// Classes whose constructors do nothing at all.
    pub plain: Vec<bool>,
    /// Constructors that only store their parameters, in the order of the fields. The object is made in place
    /// of the call.
    pub direct: Vec<bool>,
    /// The number of each type of which there are objects, or `NONE`, and the types in that order.
    pub number: Vec<u32>,
    pub order: Vec<Ty>,
    /// The types that only class literals name, or parts of arrays in `order`, after `order`.
    pub literals: Vec<Ty>,
    /// For each type the lowest class that all its objects belong to, or `NONE` if there are no objects.
    pub lowest: Vec<u32>,
    /// The interfaces that have all objects of that class.
    pub whole: Vec<bool>,
    /// Methods called through an array of functions; those of them whose result is given as `Object`.
    pub indirect: Vec<bool>,
    pub wide: Vec<bool>,
    /// The methods that `javac` adds: the number of each, and the method that it calls.
    pub bridges: Vec<(u32, u32, u32)>,
    /// The lambdas and references, and the names of their methods in stack traces, or `NONE`.
    pub closures: Vec<Closure>,
    pub names: Vec<u32>,
    keys: Names,
    pub reach: Vec<Reach>,
    /// For each call that reaches many methods its place in `reach`, and the method for each class number.
    pub rows: Vec<(usize, Vec<(u32, u32)>)>,
    pub needs: [u32; NEEDS.len()],
    pub entry: u32,
    /// Classes whose objects have their first field, an `int`, in the place of the hidden hash, as do those of all
    /// classes below.
    pub packed: Vec<bool>,
    /// The constructor for the object that an instance `main` runs on.
    pub start: u32,
    pub throws: bool,
    /// Which functions of `HOST` it imports, one bit for each.
    pub host: u8,
    pub report: u32,
    pub flush: u32,
    pub arguments: u32,
    /// The library's method behind `intern`, if the program uses it.
    pub intern: u32,
}
impl Links {
    fn key(method: u32, class: u32) -> [u8; 8] {
        ((method as u64) << 32 | class as u64).to_le_bytes()
    }
    /// The lambda or reference whose code the method `m` is, and the one whose objects are of the class `own`.
    pub fn closure(&self, m: u32) -> Option<usize> {
        find_closure(&self.closures, false, m)
    }
    pub fn of_closure(&self, own: u32) -> Option<usize> {
        find_closure(&self.closures, true, own)
    }
    /// What a call of `method` on a value of `class` can reach.
    pub fn reached(&mut self, method: u32, class: u32) -> Option<&Reach> {
        let id = self.keys.id(Self::key(method, class));
        self.reach.get(id as usize)
    }
    /// The type with this class number: first those created, then the literals.
    pub fn ty_at(&self, i: usize) -> Ty {
        let n = self.order.len();
        if i < n { self.order[i] } else { self.literals[i - n] }
    }
    pub fn find(&self, f: Func) -> u32 {
        for i in 0..self.funcs.len() {
            if self.funcs[i] == f {
                return i as u32;
            }
        }
        NONE
    }
}

/// How a call finds its method.
#[derive(Clone, Copy, PartialEq)]
pub enum Target {
    Static(u32),
    /// On an object, but always this method.
    Exact(u32),
    /// On an object of this class or one below it.
    Virtual(u32, u32),
    /// The `clone` of an array.
    Copy(Ty),
}

/// Does this initializer need code? Constants are the first value of their global.
fn needs_code(c: &Checker, m: Member) -> bool {
    match m {
        Member::Init(..) => true,
        Member::Field(f) => {
            let v = &c.fields[f as usize];
            v.flags & HAS_INIT != 0 && (c.value(v.node - 1).is_none() || c.marks[v.node - 1] & BOX != 0)
        }
        _ => false,
    }
}
fn is_initializer(c: &Checker, m: Member, stat: bool) -> bool {
    match m {
        Member::Init(_, s) => s == stat,
        Member::Field(f) => (c.fields[f as usize].flags & STAT != 0) == stat && c.fields[f as usize].flags & HAS_INIT != 0,
        _ => false,
    }
}
fn find_closure(xs: &[Closure], own: bool, key: u32) -> Option<usize> {
    let (mut lo, mut hi) = (0, xs.len());
    while lo < hi {
        let mid = lo + (hi - lo) / 2;
        let v = if own { xs[mid].own } else { xs[mid].m };
        if v < key {
            lo = mid + 1;
        } else if v > key {
            hi = mid;
        } else {
            return Some(mid);
        }
    }
    None
}
/// The initializers, static or not, in order.
pub fn all_initializers(c: &Checker, class: u32, stat: bool) -> Vec<Member> {
    let (from, to) = c.range(class);
    let mut out = Vec::new();
    for i in from..to {
        let m = c.members[i];
        if is_initializer(c, m, stat) {
            out.push(m)
        }
    }
    out
}
/// The initializers that run as code: everything from the first one that needs it.
pub fn initializers(c: &Checker, class: u32, stat: bool) -> Vec<Member> {
    let (from, to) = c.range(class);
    let mut out = Vec::new();
    let mut started = false;
    for i in from..to {
        let m = c.members[i];
        if !is_initializer(c, m, stat) {
            continue;
        }
        if !started {
            if !needs_code(c, m) {
                continue;
            }
            started = true;
        }
        out.push(m)
    }
    out
}
/// The static initializers that run as code. A field that is seen before its class starts needs code, too.
/// In the library those of the fields that the program uses: they do nothing that anybody could notice.
pub fn static_code(c: &Checker, late: &[bool], class: u32) -> Vec<Member> {
    let (from, to) = c.range(class);
    let mut out = Vec::new();
    if c.classes[class as usize].library {
        for i in from..to {
            let m = c.members[i];
            if let Member::Field(f) = m
                && is_initializer(c, m, true)
                && late[f as usize]
            {
                out.push(m)
            }
        }
        return out;
    }
    let early = |m: Member| !needs_code(c, m) && !matches!(m, Member::Field(f) if late[f as usize]);
    let mut started = false;
    for i in from..to {
        let m = c.members[i];
        if !is_initializer(c, m, true) {
            continue;
        }
        if !started {
            if early(m) {
                continue;
            }
            started = true;
        }
        out.push(m)
    }
    out
}
/// The fields of the objects of a class, the hidden ones first, without those of its superclasses.
pub fn instance_fields(c: &Checker, class: u32) -> Vec<u32> {
    let mut out = Vec::new();
    // Those of `Enum` are in the lists of the classes below it, too.
    for hidden in &c.classes[class as usize].hidden {
        if !matches!(hidden.0, NAME | ORDINAL | DECLARING) {
            out.push(hidden.1)
        }
    }
    let (from, to) = c.range(class);
    for i in from..to {
        if let Member::Field(f) = c.members[i] {
            if c.fields[f as usize].flags & STAT == 0 {
                out.push(f)
            }
        }
    }
    out
}
/// Can this division fail? Only if the divisor is not a constant other than 0.
pub fn may_throw(c: &Checker, n: usize) -> bool {
    !matches!(c.value(n - 1), Some(Value::Int(1..) | Value::Int(..=-1) | Value::Long(1..) | Value::Long(..=-1)))
}

impl Checker<'_, '_> {
    pub fn class_type(&self, t: Ty) -> Option<u32> {
        match self.types.get(t as usize) {
            Some(Kind::Class(c)) => Some(*c),
            _ => None,
        }
    }
    pub fn element(&self, t: Ty) -> Ty {
        match self.types.get(t as usize) {
            Some(Kind::Array(of)) => *of,
            _ => ERR,
        }
    }
    /// What stands in front of the dot of a call, if anything does.
    pub fn qualifier_of(&self, n: usize) -> Option<usize> {
        let (q, _) = self.in_front(n);
        (q != NOWHERE).then_some(q)
    }
    /// What a call has in front of its arguments: what it is called on, and type arguments; `NOWHERE` for none.
    pub fn in_front(&self, n: usize) -> (usize, usize) {
        let first = n + 1 - self.p.tree.size(n);
        let args = n - self.p.tree.size(n - 1);
        if args == first {
            return (NOWHERE, NOWHERE);
        }
        let q = args - 1;
        if self.kind(q) != TyArgs {
            return (q, NOWHERE);
        }
        let types = args - self.p.tree.size(q);
        (if types == first { NOWHERE } else { types - 1 }, q)
    }
    /// The type that an operator with the left side `l` works on, and that of its result.
    pub fn operator(&self, n: usize, l: usize) -> Option<(Ty, Ty)> {
        let t = self.ty[l];
        if self.kind(n) == AssignOp && t > T_NULL && !is_box(t) {
            return Some((T_STRING, T_STRING));
        }
        operator(self.op(n), t, self.ty[n - 1])
    }
    /// The local variables that are the parameters of a method with a body.
    pub fn parameters(&self, m: u32) -> Vec<usize> {
        let x = &self.methods[m as usize];
        let Some(body) = x.body else { return Vec::new() };
        let all = x.node + 1 - self.p.tree.size(x.node)..body + 1 - self.p.tree.size(body);
        let mut params = Vec::new();
        for n in all {
            if matches!(self.kind(n), Param | VarParam) {
                params.push(self.sym[n] as usize)
            }
        }
        params
    }
    fn children_of(&self, n: usize) -> usize {
        let mut kids = Vec::new();
        self.p.tree.children(n, &mut kids);
        kids.len()
    }
    /// The fields that a constructor sets before anything else, each once and to a value without a call, a
    /// conversion or another field.
    pub fn stored_first(&self, m: u32) -> Vec<(u32, usize)> {
        let x = &self.methods[m as usize];
        let mut all: Vec<(u32, usize)> = Vec::new();
        let Some(body) = x.body else { return all };
        let mut kids = Vec::new();
        self.p.tree.children(body, &mut kids);
        let params = self.parameters(m);
        for idx in 1..kids.len() {
            let n = kids[idx];
            if self.kind(n) != ExprStmt || self.kind(n - 1) != Assign {
                break;
            }
            let value = n - 2;
            let to = self.p.tree.before(value);
            let own = matches!(self.kind(to), Name | NameLv) || self.kind(to) == FieldGet && self.kind(to - 1) == This;
            let f = self.sym[to];
            let first = value + 1 - self.p.tree.size(value);
            let fine = |x: usize| match self.kind(x) {
                Name => params.contains(&(self.sym[x] as usize)),
                k => self.value(x).is_some() || matches!(k, TyPrim | Cast | LitNull | Unary | Binary),
            };
            if !own || f == NONE || f & FIELD == 0 {
                break;
            }
            let (f, at) = (f & !FIELD, &self.fields[(f & !FIELD) as usize]);
            let mut seen = false;
            for i in 0..all.len() {
                if all[i].0 == f {
                    seen = true;
                    break;
                }
            }
            let mut ok = true;
            for x in first..=value {
                if !fine(x) {
                    ok = false;
                    break;
                }
            }
            if at.class != x.class || at.flags & STAT != 0 || seen || !ok {
                break;
            }
            all.push((f, value))
        }
        all
    }
    /// Is `n` a value, not the name of a class?
    pub fn is_value(&self, n: usize) -> bool {
        self.ty[n] != ERR
    }
    /// How the call `n`, in the code of `class`, finds its method.
    pub fn target(&self, n: usize, class: u32) -> Target {
        let m = self.sym[n];
        let x = &self.methods[m as usize];
        if x.flags & STAT != 0 {
            return Target::Static(m);
        }
        let mut on = self.level(n).unwrap_or(class);
        if let Some(q) = self.qualifier_of(n)
            && self.kind(q) != Super
        {
            let t = self.ty[q];
            on = self.class_type(t).unwrap_or(OBJECT);
            if x.name == self.words.clone && x.class == OBJECT && self.element(t) != ERR {
                return Target::Copy(t);
            }
        }
        if self.marks[n] & EXACT != 0 || x.name == self.words.init || (x.flags | self.classes[x.class as usize].flags) & (FIN | PRIV) != 0 {
            return Target::Exact(m);
        }
        Target::Virtual(m, on)
    }
    /// The method that puts a value into the box `t`.
    pub fn boxing(&mut self, t: Ty) -> u32 {
        let (class, name) = (self.class_type(t), self.p.names.id("valueOf"));
        if let Some(c) = class {
            self.read(c)
        }
        for m in 0..self.methods.len() as u32 {
            if Some(self.methods[m as usize].class) == class && self.methods[m as usize].name == name && self.types_of(m) == [unboxed(t)] {
                return m;
            }
        }
        NONE
    }
    /// A value that is never null.
    pub fn never_null(&self, n: usize) -> bool {
        match self.kind(n) {
            _ if primitive(self.ty[n]) => true,
            This | New | NewArray | ArrayInit => true,
            Assign => self.never_null(n - 1),
            Binary | LitStr | LitText => true,
            Name | FieldGet => {
                let s = self.sym[n];
                self.cst[n] != 0
                    || s & FIELD != 0 && s < LENGTH && {
                        let v = &self.fields[(s & !FIELD) as usize];
                        self.classes[v.class as usize].library && v.flags & (STAT | FIN) == STAT | FIN
                    }
            }
            _ => self.cst[n] != 0,
        }
    }
    /// The types that the arguments of a call are converted to, and how many of them stay out of the array
    /// that a method with any number of arguments gets.
    pub fn spread(&self, n: usize) -> Option<(usize, Ty)> {
        if self.marks[n] & SPREAD == 0 {
            return None;
        }
        let p = self.types_of(self.sym[n]);
        let list = self.ty[self.args_of(n)];
        if p.is_empty() {
            None
        } else {
            let t = p[p.len() - 1];
            Some((p.len() - 1, if list == ERR { t } else { list }))
        }
    }
}

pub struct Linker<'c, 'p, 'a> {
    pub c: &'c mut Checker<'p, 'a>,
    pub l: Links,
    pub seen: Vec<bool>,
    /// The types of which objects are created.
    created: Vec<Ty>,
    /// The methods called on objects, with the class of the value.
    calls: Vec<(u32, u32)>,
    /// The types tested for.
    tests: Vec<Ty>,
    /// The types of arrays and values that are put together.
    stores: Vec<(Ty, Ty)>,
    /// The number of a call, the type of an object it can meet, and the method it then runs.
    met: Vec<(u32, Ty, u32)>,
    /// Static fields of the library whose first values were not read yet.
    fields: Vec<u32>,
    /// The class whose code is read.
    pub class: u32,
    /// The newest call in the program itself.
    at: usize,
    /// Does the program use `Mem.constants`?
    constants: bool,
    /// Can the program ask for the hidden hash of an object whose class has a `hashCode`?
    asked: bool,
}
pub fn link(c: &mut Checker, entry: u32) -> Links {
    let mut l = Links {
        method: alloc::vec![NONE; c.methods.len()],
        create: alloc::vec![NONE; c.methods.len()],
        first: alloc::vec![NONE; c.classes.len()],
        late: alloc::vec![false; c.fields.len()],
        plain: alloc::vec![false; c.classes.len()],
        direct: alloc::vec![false; c.methods.len()],
        indirect: alloc::vec![false; c.methods.len()],
        wide: alloc::vec![false; c.methods.len()],
        needs: [NONE; NEEDS.len()],
        entry,
        host: 1,
        start: NONE,
        intern: NONE,
        report: NONE,
        arguments: NONE,
        ..Links::default()
    };
    l.plain[OBJECT as usize] = true;
    let seen = alloc::vec![false; c.classes.len()];
    let mut k = Linker {
        c,
        l,
        seen,
        created: Vec::new(),
        calls: Vec::new(),
        tests: Vec::new(),
        stores: Vec::new(),
        fields: Vec::new(),
        met: Vec::new(),
        class: NONE,
        at: 0,
        constants: false,
        asked: false,
    };
    for class in 0..k.c.classes.len() as u32 {
        if !k.c.classes[class as usize].library {
            k.plain(class);
        }
    }
    let class = k.c.main.unwrap_or(OBJECT);
    k.use_class(class);
    let x = &k.c.methods[entry as usize];
    if x.flags & STAT == 0 {
        k.l.start = k.c.create_with(class);
        k.create_function(k.l.start);
    }
    k.method(entry);
    if k.reads_arguments(entry) {
        k.l.arguments = k.library("Start", "arguments");
    }
    k.l.flush = k.library("Out", "flush");
    k.run();
    if k.c.unsupported.is_none() {
        k.lowest();
        let tests = core::mem::take(&mut k.tests);
        for i in 0..tests.len() {
            let t = tests[i];
            if !k.l.whole[t as usize] {
                k.l.funcs.push(Func::Test(t))
            }
        }
        k.pack();
        k.numbers();
        k.literals();
        k.reach();
        let (class, name) = (k.c.library("Pool"), k.c.p.names.id("intern"));
        for m in 0..k.l.method.len() {
            if k.c.methods[m].class == class && k.c.methods[m].name == name && k.l.method[m] != NONE {
                k.l.intern = m as u32;
                break;
            }
        }
        if k.l.needs[Need::Overflow as usize] != NONE {
            k.l.funcs.push(Func::Probe)
        }
        k.l.funcs.push(Func::Run);
    }
    k.l
}
impl Linker<'_, '_, '_> {
    /// Notes a call of exactly the method `m`. `super.hashCode()` can need the hidden hash of any object.
    pub fn asks(&mut self, m: u32) {
        let x = &self.c.methods[m as usize];
        self.asked |= x.class == OBJECT && self.c.p.names.get(x.name) == b"hashCode" && !self.c.classes[self.class as usize].library
    }
    /// Finds the classes whose objects do not need the hidden hash, as they have a `hashCode` of their own and nothing
    /// asks for the other one. If their first field is an `int`, it gets that place.
    fn pack(&mut self) {
        self.l.packed = alloc::vec![false; self.c.classes.len()];
        let (identity, hash) = (self.c.p.names.id("identityHashCode"), self.c.p.names.id("hashCode"));
        for m in 0..self.l.method.len() {
            self.asked |= self.l.method[m] != NONE && self.c.methods[m].name == identity
        }
        if self.asked {
            return;
        }
        let hash = self.c.method_named(OBJECT, hash);
        for class in 0..self.l.packed.len() {
            if self.c.classes[class].unread.is_some() || self.c.classes[class].flags & FACE != 0 {
                continue;
            }
            let Some(&first) = instance_fields(self.c, class as u32).first() else { continue };
            if self.c.fields[first as usize].ty != T_INT {
                continue;
            }
            let mut k = self.c.classes[class].sup;
            while k != NONE && instance_fields(self.c, k).is_empty() {
                k = self.c.classes[k as usize].sup
            }
            if k == NONE {
                let own = self.c.chosen(class as u32, hash, true);
                self.l.packed[class] = own != NONE && own != hash
            }
        }
    }
    /// Does `main` do anything with its parameter?
    fn reads_arguments(&self, m: u32) -> bool {
        let x = &self.c.methods[m as usize];
        let Some(body) = x.body else { return false };
        let first = body + 1 - self.c.p.tree.size(body);
        let mut param = None;
        for n in x.node + 1 - self.c.p.tree.size(x.node)..first {
            if matches!(self.c.kind(n), Param | VarParam) {
                param = Some(n);
                break;
            }
        }
        let Some(p) = param else { return false };
        for n in first..body {
            if self.c.kind(n) == Name && self.c.sym[n] == self.c.sym[p] {
                return true;
            }
        }
        false
    }
    /// Follows everything that was found, until nothing new comes up.
    fn run(&mut self) {
        let mut next = 0;
        loop {
            loop {
                if let Some(f) = self.fields.pop() {
                    let v = &self.c.fields[f as usize];
                    self.class = v.class;
                    self.scan(v.node - 1);
                    continue;
                }
                let f = if next < self.l.funcs.len() { self.l.funcs[next] } else { break };
                next += 1;
                match f {
                    Func::Method(m) => self.body(m),
                    // Its own code, unless that is also needed as a method.
                    Func::Create(m) => self.body(m),
                    Func::Static(class) if !self.c.classes[class as usize].library => self.members(class, true),
                    _ => {}
                }
            }
            if self.l.find(Func::Store) == NONE {
                let mut needed = false;
                for i in 0..self.stores.len() {
                    let (a, v) = self.stores[i];
                    if self.may_not_fit(a, v) {
                        needed = true;
                        break;
                    }
                }
                if needed {
                    self.l.funcs.push(Func::Store);
                    self.need(Need::Store);
                    self.need(Need::None);
                }
            }
            if self.l.throws {
                let mut any = false;
                for i in 0..self.l.first.len() {
                    if self.l.first[i] != NONE {
                        any = true;
                        break;
                    }
                }
                if any {
                    self.need(Need::Start);
                    self.need(Need::Again)
                }
            }
            if self.constants {
                for which in 0..2 {
                    let count = if which == 0 { self.created.len() } else { self.l.literals.len() };
                    for i in 0..count {
                        let mut t = if which == 0 { self.created[i] } else { self.l.literals[i] };
                        let mut of = self.c.element(t);
                        while of != ERR {
                            t = of;
                            of = self.c.element(t)
                        }
                        if let Some(class) = self.c.class_type(t) {
                            self.values(class)
                        }
                    }
                }
            }
            if next == self.l.funcs.len() {
                return;
            }
        }
    }
    /// Links `values` of the enum class `class`.
    fn values(&mut self, class: u32) {
        let m = self.c.enum_values(class);
        if m != NONE {
            self.use_class(class);
            self.method(m)
        }
    }
    /// Is there an array of the type `a`, or of one below it, that does not take a value of type `v`?
    fn may_not_fit(&self, a: Ty, v: Ty) -> bool {
        may_not_fit(self.c, &self.created, a, v)
    }
    fn body(&mut self, m: u32) {
        let mut bridge = None;
        for i in 0..self.l.bridges.len() {
            let b = self.l.bridges[i];
            if b.0 == m {
                bridge = Some(b);
                break;
            }
        }
        if let Some((_, to, _)) = bridge {
            let (from, own) = (self.c.types_of(m).to_vec(), self.c.types_of(to).to_vec());
            let count = from.len().min(own.len());
            for i in 0..count {
                self.cast(from[i], own[i])
            }
            self.cast(self.c.methods[to as usize].ret, self.c.methods[m as usize].ret);
            return self.method(to);
        }
        if let Some(k) = self.l.closure(m) {
            return self.closure_code(k);
        }
        self.c.method(m);
        let x = &self.c.methods[m as usize];
        let (class, body, init, call, sup) = (x.class, x.body, x.name == self.c.words.init, x.call, x.sup);
        self.class = class;
        if init {
            if let Some(s) = sup
                && !self.plain(self.c.methods[s as usize].class)
            {
                // Its only parameter can be one that takes any number of arguments.
                if self.c.types_of(s).len() > self.c.types_of(m).len() {
                    self.created(self.c.types_of(s)[0])
                }
                self.method(s)
            }
            let missed = match call {
                None => true,
                Some(n) => (self.c.sym[n] as usize) >= self.c.methods.len() || self.c.methods[self.c.sym[n] as usize].class != class,
            };
            if missed {
                self.members(class, false)
            }
        }
        if let Some(b) = body {
            self.scan(b)
        }
    }
    fn members(&mut self, class: u32, stat: bool) {
        self.class = class;
        let (from, to) = self.c.range(class);
        for i in from..to {
            let m = self.c.members[i];
            if !is_initializer(self.c, m, stat) {
                continue;
            }
            match m {
                Member::Field(f) => {
                    self.c.initializer(f);
                    let n = self.c.fields[f as usize].node - 1;
                    self.scan(n)
                }
                Member::Init(n, _) => self.scan(n - 1),
                _ => {}
            }
        }
    }
    /// Do the constructors of this class do nothing?
    fn plain(&mut self, class: u32) -> bool {
        let x = &self.c.classes[class as usize];
        if self.l.plain[class as usize] {
            return true;
        }
        let (sup, library, members) = (x.sup, x.library, x.members);
        // The first values of the library's fields are not unpacked yet.
        let mut code = false;
        for i in members.0..members.1 {
            let m = self.c.members[i];
            if is_initializer(self.c, m, false) && (library || needs_code(self.c, m)) {
                code = true;
                break;
            }
        }
        if sup == NONE || code || !self.plain(sup) {
            return false;
        }
        for i in members.0..members.1 {
            if let Member::Method(m) = self.c.members[i]
                && self.c.methods[m as usize].name == self.c.words.init
            {
                if library {
                    self.c.method(m)
                }
                let x = &self.c.methods[m as usize];
                let big = match x.body {
                    Some(b) => self.c.p.tree.size(b) > 2,
                    None => false,
                };
                if x.flags & LATER != 0 || big {
                    return false;
                }
            }
        }
        self.l.plain[class as usize] = true;
        true
    }
    /// Is this one of the constructors in `Links::direct`?
    fn direct(&mut self, m: u32) -> bool {
        self.c.method(m);
        let x = &self.c.methods[m as usize];
        let (class, sup, call, body) = (x.class, x.sup, x.call, x.body);
        let plain = match sup {
            Some(s) => self.plain(self.c.methods[s as usize].class),
            None => true,
        };
        if call.is_some() || !plain {
            return false;
        }
        let c = &*self.c;
        let (from, to) = c.range(class);
        for i in from..to {
            let m = c.members[i];
            if is_initializer(c, m, false) && needs_code(c, m) {
                return false;
            }
        }
        let mut chain = alloc::vec![class];
        loop {
            let last = match chain.last() {
                Some(k) => *k,
                None => break,
            };
            let k = c.classes[last as usize].sup;
            if k == NONE {
                break;
            }
            chain.push(k)
        }
        let mut fields: Vec<u32> = Vec::new();
        let mut at = chain.len();
        while at > 0 {
            at -= 1;
            let fs = instance_fields(c, chain[at]);
            for fi in 0..fs.len() {
                fields.push(fs[fi])
            }
        }
        let (hidden, params, stored) = (&c.classes[class as usize].hidden, c.parameters(m), c.stored_first(m));
        let count = params.len();
        if fields.len() >= 9
            || c.types_of(m).len() != count
            || stored.len() != count
            || body.map_or(0, |b| c.children_of(b)) > count + 1
            || fields.len() < hidden.len() + count
        {
            return false;
        }
        for i in 0..hidden.len() {
            if hidden[i].1 != fields[i] {
                return false;
            }
        }
        let rest = &fields[hidden.len()..];
        let many = params.len().min(rest.len());
        for i in 0..many {
            let (p, f) = (params[i], rest[i]);
            let ty = c.locals[p].ty;
            let mut found = false;
            for j in 0..stored.len() {
                let (g, n) = stored[j];
                if g == f
                    && c.kind(n) == Name
                    && c.sym[n] == p as u32
                    && c.marks[n] & (BOX | UNBOX) == 0
                    && !c.casts(n)
                    && (ty == c.fields[f as usize].ty || !primitive(ty))
                {
                    found = true;
                    break;
                }
            }
            if !found {
                return false;
            }
        }
        true
    }
    pub fn method(&mut self, m: u32) {
        let slot = m as usize;
        let x = &self.c.methods[slot];
        if self.l.method[slot] != NONE || x.flags & ABS != 0 {
            return;
        }
        if x.flags & LATER != 0 {
            let (name, class, ret) = (x.name, x.class, x.ret);
            let owner = &self.c.classes[class as usize];
            if !owner.library {
                self.l.method[slot] = self.l.funcs.len() as u32;
                self.l.funcs.push(Func::Method(m));
                self.need(Need::Link);
                return;
            }
            if self.c.p.names.get(owner.name) != b"Mem" {
                self.l.method[slot] = 0;
                self.c.todo("this method of the library", self.at);
                return;
            }
            let name = self.c.p.names.get(name);
            if name == b"constants" {
                self.constants = true;
            } else if name.starts_with(b"shared") {
                self.created(ret);
            } else {
                for i in 0..HOST.len() {
                    if HOST[i] == name {
                        self.l.host |= 1 << i;
                        if i == 1 && !self.l.throws {
                            self.l.throws = true;
                            self.l.host |= 1 << 2;
                            self.l.report = self.library("Uncaught", "report");
                        }
                        break;
                    }
                }
            }
            return;
        }
        self.l.method[slot] = self.l.funcs.len() as u32;
        self.l.funcs.push(Func::Method(m));
    }
    pub fn create(&mut self, m: u32) {
        let slot = m as usize;
        if self.l.direct[slot] {
            return;
        }
        let x = &self.c.methods[slot];
        if x.flags & LATER == 0 && self.l.create[slot] == NONE && self.direct(m) {
            self.l.direct[slot] = true;
            let class = self.c.methods[slot].class;
            return self.created(self.c.classes[class as usize].ty);
        }
        self.create_function(m)
    }
    fn create_function(&mut self, m: u32) {
        if self.l.create[m as usize] == NONE {
            let x = &self.c.methods[m as usize];
            let (class, later) = (x.class, x.flags & LATER != 0);
            if later {
                return self.method(m);
            }
            self.l.create[m as usize] = self.l.funcs.len() as u32;
            self.l.funcs.push(Func::Create(m));
            self.created(self.c.classes[class as usize].ty);
        }
    }
    /// There are objects of this type.
    pub fn created(&mut self, t: Ty) {
        if has_u32(&self.created, t) {
            return;
        }
        self.created.push(t);
        // Its fields are written even if nothing asks for a member.
        if let Some(c) = self.c.class_type(t) {
            self.c.read(c)
        }
        for i in 0..self.calls.len() {
            self.meet(t, i)
        }
    }
    /// The call number `i` may meet an object of the type `t`.
    fn meet(&mut self, t: Ty, i: usize) {
        let (m, class) = self.calls[i];
        let c = self.c.class_type(t).unwrap_or(OBJECT);
        if has_u32(&self.c.above[c as usize], class) {
            let m = self.landing(c, m);
            if m != NONE {
                self.met.push((i as u32, t, m));
                self.method(m)
            }
        }
    }
    /// The method that a call of `m` on an object of exactly this class runs first. If the one of the class
    /// has another result type, that is a method which `javac` adds; stack traces show it.
    fn landing(&mut self, class: u32, m: u32) -> u32 {
        let mut to = self.c.chosen(class, m, true);
        if let Some(k) = self.l.of_closure(class)
            && (to == NONE || self.c.methods[to as usize].flags & ABS != 0)
        {
            to = self.l.closures[k].m
        }
        if to == NONE {
            return NONE;
        }
        let (x, y) = (&self.c.methods[m as usize], &self.c.methods[to as usize]);
        let (wanted, mut on) = (x.class, y.class);
        let same = self.c.types_of(m) == self.c.types_of(to);
        // In the library only where a trace shows it: such a class has a line.
        let at = &self.c.classes[on as usize];
        if same && (x.ret == y.ret || at.library && self.c.library_line(at.tok) == 0) {
            return to;
        }
        // It is in the class of the method, or in the first one below that also has `m` above it.
        if !has_u32(&self.c.above[on as usize], wanted) {
            let mut k = class;
            while k != NONE && has_u32(&self.c.above[k as usize], wanted) {
                on = k;
                k = self.c.classes[k as usize].sup
            }
        }
        // Below a raw type, the method it goes to can be replaced by one that does not replace `m`.
        let to = self.landing(class, to);
        let (x, y) = (&self.c.methods[m as usize], &self.c.methods[to as usize]);
        let bridge = Method {
            class: on,
            name: x.name,
            node: NOWHERE,
            body: None,
            params: x.params,
            ret: x.ret,
            flags: y.flags,
            checked: true,
            ..Method::default()
        };
        for i in 0..self.l.bridges.len() {
            let b = self.l.bridges[i];
            let x = &self.c.methods[b.0 as usize];
            if b.1 == to && x.class == on && x.ret == bridge.ret && self.c.types_of(b.0) == self.c.types_of(m) {
                return b.0;
            }
        }
        let id = self.c.methods.len() as u32;
        // That of a lambda is in the interface, if the method there replaces `m`.
        let face = self.l.of_closure(on).map_or(on, |k| {
            let c = self.c.methods[self.l.closures[k].of as usize].class;
            if c != wanted && has_u32(&self.c.above[c as usize], wanted) { c } else { NONE }
        });
        self.c.methods.push(bridge);
        self.l.method.push(NONE);
        self.l.indirect.push(false);
        self.l.wide.push(false);
        self.l.bridges.push((id, to, face));
        id
    }
    pub fn call(&mut self, m: u32, class: u32) {
        let id = self.l.keys.id(Links::key(m, class)) as usize;
        if id == self.calls.len() {
            self.calls.push((m, class));
            for i in 0..self.created.len() {
                self.meet(self.created[i], id)
            }
        }
    }
    fn library(&mut self, class: &str, name: &str) -> u32 {
        let class = if class.is_empty() {
            self.c.throwable
        } else if let Some(name) = class.strip_prefix("java.lang.") {
            self.c.library_class(self.c.words.lang, name)
        } else {
            self.c.library(class)
        };
        let name = self.c.p.names.id(name);
        let m = self.c.method_named(class, name);
        if m != NONE {
            self.method(m)
        }
        m
    }
    pub fn need(&mut self, n: Need) {
        if self.l.needs[n as usize] == NONE {
            let (class, name) = NEEDS[n as usize];
            self.l.needs[n as usize] = self.library(class, name);
        }
    }
    /// The code here could notice a full stack.
    fn notices(&mut self) {
        if !self.c.classes[self.class as usize].library {
            self.need(Need::Overflow)
        }
    }
    /// The method of `Text` that turns a value of type `t` into a string.
    fn text(&mut self, t: Ty) {
        let m = text_method(self.c, t);
        if m != NONE {
            self.method(m)
        }
    }
    /// Notes the fields that code sets, and returns whether there is any code. The code that runs `before`
    /// this class starts can already look at its fields.
    fn runs(&mut self, class: u32, before: bool) -> bool {
        let (from, to) = self.c.range(class);
        for i in from..to {
            if let Member::Field(f) = self.c.members[i] {
                self.c.initializer(f);
                self.l.late[f as usize] = before && self.c.fields[f as usize].cst == 0
            }
        }
        let code = static_code(self.c, &self.l.late, class);
        for i in 0..code.len() {
            if let Member::Field(f) = code[i] {
                self.l.late[f as usize] = true
            }
        }
        !code.is_empty()
    }
    /// A class whose initializers run when it is first used, after those of its superclass and of the
    /// interfaces with default methods. Returns whether there is anything to run.
    pub fn use_class(&mut self, class: u32) -> bool {
        if core::mem::replace(&mut self.seen[class as usize], true) {
            return self.l.first[class as usize] != NONE;
        }
        let mut before = false;
        let trs = triggers(self.c, class);
        for ti in 0..trs.len() {
            let c = trs[ti];
            before |= self.use_class(c)
        }
        if self.c.classes[class as usize].library {
            let (from, to) = self.c.range(class);
            for i in from..to {
                let m = self.c.members[i];
                if is_initializer(self.c, m, false)
                    && let Member::Field(f) = m
                {
                    self.c.initializer(f)
                }
            }
            return false;
        }
        let code = self.runs(class, before);
        if before || code {
            self.l.first[class as usize] = self.l.funcs.len() as u32;
            self.l.funcs.push(Func::First(class));
            if code {
                self.l.funcs.push(Func::Static(class))
            }
        }
        before || code
    }
    /// A static field of the library gets its first value only if something uses it.
    fn use_field(&mut self, f: u32, class: u32) {
        if self.c.classes[class as usize].library && !self.l.late[f as usize] {
            self.c.initializer(f);
            if needs_code(self.c, Member::Field(f)) {
                self.l.late[f as usize] = true;
                self.fields.push(f);
                if self.l.find(Func::Static(class)) == NONE {
                    self.l.funcs.push(Func::Static(class))
                }
            }
        }
    }
    /// A value of the type `from` is checked to be a `to`.
    pub fn cast(&mut self, from: Ty, to: Ty) {
        if !self.c.is_a(from, to) {
            self.need(Need::Cast);
            self.test(to)
        }
    }
    fn test(&mut self, t: Ty) {
        if !has_u32(&self.tests, t) {
            self.tests.push(t)
        }
    }
    /// An array of the type `t` whose first `dims` sizes are given.
    pub fn array(&mut self, t: Ty, dims: u32) {
        let mut inner = t;
        let mut d = dims;
        while d > 0 {
            self.created(inner);
            if d > 1 && self.l.find(Func::Array(inner, d)) == NONE {
                self.l.funcs.push(Func::Array(inner, d))
            }
            inner = self.c.element(inner);
            d -= 1;
        }
    }
    fn store(&mut self, array: Ty, value: Ty) {
        if self.c.element(array) > T_NULL && !has_pair(&self.stores, array, value) {
            self.stores.push((array, value))
        }
    }
    pub fn scan(&mut self, root: usize) {
        let code = self.c.code_of(root);
        for i in 0..code.len() {
            let n = code[i];
            let mark = self.c.marks[n];
            let ty = self.c.ty[n];
            if mark & BOX != 0 {
                self.boxing(ty)
            }
            if mark & UNBOX != 0 {
                self.object(n)
            }
            if let Some(v) = self.c.value(n) {
                if matches!(v, Value::Str(_)) {
                    self.created(T_STRING)
                }
                continue;
            }
            let s = self.c.sym[n];
            if !self.c.classes[self.class as usize].library {
                self.at = n
            }
            let kind = self.c.kind(n);
            match kind {
                Call if s != NONE => self.scan_call(n),
                New if s != NONE => {
                    self.use_class(self.c.methods[s as usize].class);
                    if let Some((_, t)) = self.c.spread(n) {
                        self.created(t)
                    }
                    self.create(s);
                    if let Some(q) = self.c.outer_object(n) {
                        self.object(q)
                    }
                }
                Name | NameLv | FieldGet if s == LENGTH => self.object(n - 1),
                Name | NameLv | FieldGet if s != NONE && s & FIELD != 0 => {
                    let v = &self.c.fields[(s & !FIELD) as usize];
                    let (class, stat) = (v.class, v.flags & STAT != 0);
                    if stat {
                        // Reading a constant does not start its class.
                        if v.cst == 0 {
                            self.use_class(class);
                            self.use_field(s & !FIELD, class)
                        }
                    } else if kind == FieldGet {
                        self.object(n - 1)
                    }
                }
                Lambda | MethodRef | NewRef if s != NONE => self.closure(n),
                Throw => self.object(n - 1),
                Resource if s != NONE => {
                    let class = self.c.methods[s as usize].class;
                    self.call(s, class);
                    self.cast(self.c.resource_type(n), self.c.classes[class as usize].ty);
                    self.need(Need::Suppress);
                    self.notices()
                }
                Catch => {
                    let full = self.c.library_class(self.c.words.lang, "StackOverflowError");
                    let full = self.c.classes[full as usize].ty;
                    let caught = self.c.caught_types(self.c.p.tree.before(n - 1));
                    for ti in 0..caught.len() {
                        let t = caught[ti];
                        self.test(t);
                        if self.c.is_a(full, t) {
                            self.notices()
                        }
                    }
                }
                Finally => self.notices(),
                Index => {
                    self.need(Need::Index);
                    self.object(self.c.p.tree.before(n - 1))
                }
                NewArray => {
                    let from = self.c.kids.len();
                    self.c.open(n);
                    let mut dims = 0;
                    for i in from..self.c.kids.len() {
                        if self.c.kind(self.c.kids[i]) == DimExpr {
                            dims += 1
                        }
                    }
                    self.c.done(from);
                    if dims > 0 {
                        self.need(Need::Size);
                        self.array(ty, dims as u32)
                    }
                }
                // Not one of an annotation, which has no type.
                ArrayInit if ty != ERR => self.created(ty),
                InstanceOf if self.c.kind(n - 1) != RecPat => self.test(self.c.ty[n - 1]),
                TypePat | RecPat => {
                    if ty > T_NULL {
                        self.test(ty)
                    }
                    if kind == RecPat {
                        let class = self.c.base(ty);
                        let components = self.c.components(class);
                        let parts = self.c.pattern_parts(n).1;
                        let count = components.len().min(parts.len());
                        for i in 0..count {
                            let (f, p) = (components[i], parts[i]);
                            let (from, to) = (self.c.fields[f as usize].ty, self.c.ty[p]);
                            if from > T_NULL && self.c.kind(p) == TypePat {
                                self.cast(from, to)
                            }
                            if let Some(m) = self.c.accessor(f) {
                                self.need(Need::Wrapped);
                                self.method(m)
                            }
                        }
                    }
                }
                ClassLit if s != NONE && s != ERR => {
                    if !has_u32(&self.l.literals, s) {
                        self.l.literals.push(s)
                    }
                    self.need(Need::ClassOf);
                }
                Cast => {
                    let mut from = self.c.ty[n - 1];
                    if from >= T_NULL && !is_box(from) && !self.c.is_function(n - 1) {
                        let mut types = self.c.cast_types(n);
                        types.push(boxed(self.c.kept(n)));
                        for i in 0..types.len() {
                            let to = types[i];
                            self.cast(from, to);
                            from = to
                        }
                        if primitive(ty) {
                            self.object(n - 1)
                        }
                    }
                }
                ForEach => {
                    let v = self.c.each_values(n);
                    self.object(v);
                    let vt = self.c.ty[v];
                    let mut of = self.c.element(vt);
                    if of == ERR {
                        let calls = self.c.loop_calls(vt);
                        for i in 0..calls.len() {
                            let (m, on) = calls[i];
                            self.call(m, on)
                        }
                        self.need(Need::None);
                        of = T_OBJECT
                    }
                    let to = self.c.locals[self.c.sym[self.c.p.tree.before_all(n)] as usize].ty;
                    if primitive(of) && !primitive(to) {
                        self.boxing(of)
                    } else if primitive(to) && !primitive(of) {
                        self.need(Need::None);
                        self.cast(of, if of == T_OBJECT { ty } else { of })
                    } else if of > T_NULL {
                        self.cast(of, to)
                    }
                }
                Assign => {
                    let l = self.c.p.tree.before(n - 1);
                    if self.c.kind(l) == Index {
                        self.store(self.c.ty[self.c.p.tree.before(l - 1)], boxed(self.c.ty[n - 1]))
                    }
                }
                Switch | SwitchExpr => {
                    let q = self.c.p.tree.before_all(n);
                    let kids = self.c.children(n);
                    for i in 2..kids.len() {
                        let c = kids[i];
                        let labels = self.c.children(c);
                        for j in 0..labels.len() {
                            let l = labels[j];
                            if self.c.is_constant(l) {
                                self.test(self.c.ty[l])
                            }
                        }
                    }
                    if self.c.ty[q] == T_STRING {
                        self.need(Need::Hash);
                        self.need(Need::Same);
                    }
                    self.object(q);
                    if mark & NEEDS_ALL != 0 {
                        self.need(Need::Match)
                    }
                }
                Binary | AssignOp => self.scan_binary(n),
                _ => {}
            }
            if self.c.casts(n) {
                self.cast(self.c.kept(n), self.c.ty[n])
            }
        }
    }
    /// Something of the type `t`, or of its box, goes into a box.
    pub fn boxing(&mut self, t: Ty) {
        let m = self.c.boxing(boxed(t));
        if m != NONE {
            self.use_class(self.c.methods[m as usize].class);
            self.method(m)
        }
    }
    /// Something is done with this value that fails if it is null.
    pub fn object(&mut self, n: usize) {
        if !self.c.never_null(n) {
            self.need(Need::None)
        }
    }
    fn scan_call(&mut self, n: usize) {
        if let Some((_, t)) = self.c.spread(n) {
            self.created(t)
        }
        match self.c.target(n, self.class) {
            Target::Static(m) => {
                self.use_class(self.c.methods[m as usize].class);
                self.method(m);
                return;
            }
            Target::Exact(m) => {
                self.asks(m);
                let x = &self.c.methods[m as usize];
                if x.name != self.c.words.init || !self.l.plain[x.class as usize] {
                    self.method(m)
                }
            }
            Target::Virtual(m, class) => self.call(m, class),
            Target::Copy(t) => {
                if self.l.find(Func::Clone(t)) == NONE {
                    self.l.funcs.push(Func::Clone(t))
                }
            }
        }
        if let Some(q) = self.c.qualifier_of(n)
            && self.c.kind(q) != Super
        {
            self.object(q)
        }
    }
    fn scan_binary(&mut self, n: usize) {
        let l = if self.c.kind(n) == Binary { self.c.left(n) } else { self.c.p.tree.before(n - 1) };
        let op = self.c.op(n);
        let types = self.c.operator(n, l);
        if matches!(op, SLASH | PERCENT) {
            if matches!(types, Some((T_INT | T_LONG, _))) {
                if may_throw(self.c, n) {
                    self.need(Need::Divide)
                }
            } else if op == PERCENT {
                self.need(Need::Remainder)
            }
        } else if matches!(types, Some((_, T_STRING))) {
            self.created(T_STRING);
            self.need(Need::Join);
            for x in [l, n - 1] {
                if self.c.value(x).is_none() && !(self.c.kind(x) == Binary && self.c.ty[x] == T_STRING) {
                    self.text(self.c.ty[x])
                }
            }
            if self.c.kind(l) == Index {
                self.store(self.c.ty[self.c.p.tree.before(l - 1)], T_STRING)
            }
        }
    }

    // ---- after everything is found ----

    /// Finds the struct that the values of each type have.
    fn lowest(&mut self) {
        let count = self.c.types.len();
        let mut objects = alloc::vec![0; count];
        self.l.lowest = alloc::vec![NONE; count];
        let mut arrays: Vec<Ty> = Vec::new();
        for t in 0..count as Ty {
            if matches!(self.c.types[t as usize], Kind::Array(_)) {
                arrays.push(t)
            }
        }
        for ti in 0..self.created.len() {
            let t = self.created[ti];
            let class = self.c.class_type(t).unwrap_or(OBJECT);
            if matches!(self.c.types[t as usize], Kind::Array(_)) {
                for a in [T_OBJECT, T_SERIALIZABLE, T_CLONEABLE] {
                    if self.c.is_a(t, a) {
                        self.record_lowest(a, class, &mut objects);
                    }
                }
                for &a in &arrays {
                    if self.c.is_a(t, a) {
                        self.record_lowest(a, class, &mut objects);
                    }
                }
            } else {
                for i in 0..self.c.above[class as usize].len() {
                    let a = self.c.above[class as usize][i];
                    self.record_lowest(self.c.classes[a as usize].ty, class, &mut objects);
                }
            }
        }
        self.l.lowest[T_OBJECT as usize] = OBJECT;
        let mut whole = Vec::with_capacity(count);
        for t in 0..count {
            let w = match self.l.lowest[t] {
                _ if self.c.class_type(t as Ty).is_none() => false,
                NONE => true,
                k => objects[t] == objects[self.c.classes[k as usize].ty as usize],
            };
            whole.push(w)
        }
        self.l.whole = whole;
    }
    #[inline(never)]
    fn record_lowest(&mut self, a: Ty, class: u32, objects: &mut [i32]) {
        let idx = a as usize;
        objects[idx] += 1;
        let mut low = self.l.lowest[idx];
        if low == NONE {
            low = class
        }
        let above = &self.c.above[class as usize];
        while !has_u32(above, low) {
            low = self.c.classes[low as usize].sup
        }
        self.l.lowest[idx] = low;
    }
    /// Gives the classes numbers, so that each class and those below it are one range.
    fn numbers(&mut self) {
        self.l.number = alloc::vec![NONE; self.c.types.len()];
        self.l.test = alloc::vec![NONE; self.c.types.len()];
        for i in 0..self.l.funcs.len() {
            if let Func::Test(t) = self.l.funcs[i] {
                self.l.test[t as usize] = i as u32
            }
        }
        // The classes by their superclass, the last one first.
        let count = self.c.classes.len();
        let (mut child, mut sibling) = (alloc::vec![NONE; count], alloc::vec![NONE; count]);
        for c in 0..count as u32 {
            let sup = self.c.classes[c as usize].sup;
            if sup != NONE && !self.c.has(c, FACE) {
                sibling[c as usize] = child[sup as usize];
                child[sup as usize] = c;
            }
        }
        let mut open = alloc::vec![OBJECT];
        while let Some(c) = open.pop() {
            self.give_number(self.c.classes[c as usize].ty);
            let mut below = child[c as usize];
            while below != NONE {
                open.push(below);
                below = sibling[below as usize]
            }
        }
        for i in 0..self.created.len() {
            let t = self.created[i];
            if self.c.class_type(t).is_none() {
                self.give_number(t)
            }
        }
    }
    fn give_number(&mut self, t: Ty) {
        if has_u32(&self.created, t) {
            self.l.number[t as usize] = self.l.order.len() as u32;
            self.l.order.push(t);
        }
    }
    /// Gives every type that only a class literal names, and every component type of arrays, its number
    /// after those of the created types.
    fn literals(&mut self) {
        let mut all = core::mem::take(&mut self.l.literals);
        for i in 0..self.l.order.len() {
            let mut t = self.l.order[i];
            while let Kind::Array(of) = self.c.types[t as usize] {
                all.push(of);
                t = of
            }
        }
        let mut n = self.l.order.len() as u32;
        let mut i = 0;
        while i < all.len() {
            let t = all[i];
            i += 1;
            if t == ERR || t == T_MIXED || t == T_NULL || self.l.number[t as usize] != NONE {
                continue;
            }
            self.l.number[t as usize] = n;
            n += 1;
            self.l.literals.push(t);
            if let Kind::Array(of) = self.c.types[t as usize] {
                all.push(of)
            }
        }
    }
    /// Works out what each call can reach, and the rows of the calls that reach many methods.
    fn reach(&mut self) {
        let mut rows: Vec<Vec<(u32, u32)>> = Vec::with_capacity(self.calls.len());
        for _ in 0..self.calls.len() {
            rows.push(Vec::new())
        }
        for k in 0..self.met.len() {
            let (i, t, to) = self.met[k];
            let number = self.l.number[t as usize];
            let row = &mut rows[i as usize];
            let (mut lo, mut hi) = (0, row.len());
            while lo < hi {
                let mid = lo + (hi - lo) / 2;
                if row[mid].0 < number { lo = mid + 1 } else { hi = mid }
            }
            row.insert(lo, (number, to))
        }
        for ri in 0..rows.len() {
            let row = &mut rows[ri];
            let mut groups: Vec<(u32, u32)> = Vec::new();
            let mut distinct: Vec<u32> = Vec::new();
            for i in 0..row.len() {
                let (number, to) = row[i];
                if groups.is_empty() || groups[groups.len() - 1].1 != to {
                    groups.push((number, to))
                }
                if !has_u32(&distinct, to) {
                    distinct.push(to)
                }
            }
            let many = groups.len() > 5 || distinct.len() > 4;
            for i in 0..distinct.len() {
                let to = distinct[i];
                self.l.indirect[to as usize] |= many
            }
            self.l.reach.push(Reach {
                groups,
                array: if many { 0 } else { NONE },
                offset: 0,
            });
            if !many {
                row.clear()
            }
        }
        // Methods that one call can reach have one type, so their results do too.
        loop {
            let mut changed = false;
            for ri in 0..rows.len() {
                let row = &rows[ri];
                let Some(first) = row.first() else { continue };
                let ret = self.c.methods[first.1 as usize].ret;
                let mut conflict = false;
                for i in 0..row.len() {
                    let m = row[i].1;
                    if self.l.wide[m as usize] || self.c.methods[m as usize].ret != ret {
                        conflict = true;
                        break;
                    }
                }
                if conflict {
                    for i in 0..row.len() {
                        let m = row[i].1;
                        changed |= !core::mem::replace(&mut self.l.wide[m as usize], true)
                    }
                }
            }
            if !changed {
                break;
            }
        }
        // The longest rows first; the short ones then fill the holes.
        for i in 0..rows.len() {
            if !rows[i].is_empty() {
                self.l.rows.push((i, core::mem::take(&mut rows[i])))
            }
        }
        for i in 1..self.l.rows.len() {
            let mut j = i;
            while j > 0 && self.l.rows[j].1.len() > self.l.rows[j - 1].1.len() {
                self.l.rows.swap(j, j - 1);
                j -= 1
            }
        }
    }
}

/// The classes whose initializers run before those of `class`.
pub fn triggers(c: &mut Checker, class: u32) -> Vec<u32> {
    fn interfaces(c: &mut Checker, class: u32, seen: &mut Vec<u32>, all: &mut Vec<u32>) {
        let list = c.classes[class as usize].interfaces.clone();
        for idx in 0..list.len() {
            let i = list[idx];
            if has_u32(seen, i) {
                continue;
            }
            seen.push(i);
            interfaces(c, i, seen, all);
            let (from, to) = c.range(i);
            // An abstract method with another result type than the one it replaces gets a default method, too.
            let mut default = false;
            for j in from..to {
                let Member::Method(m) = c.members[j] else { continue };
                let (flags, ret) = {
                    let x = &c.methods[m as usize];
                    (x.flags, x.ret)
                };
                if flags & STAT != 0 {
                    continue;
                }
                if flags & ABS == 0 {
                    default = true;
                } else {
                    let replaced = c.replaced(m, i);
                    for k in 0..replaced.len() {
                        let o = replaced[k];
                        if c.methods[o as usize].ret != ret || c.types_of(o) != c.types_of(m) {
                            default = true;
                            break;
                        }
                    }
                }
                if default {
                    break;
                }
            }
            if default {
                all.push(i)
            }
        }
    }
    let x = &c.classes[class as usize];
    let mut all = Vec::new();
    if !c.has(class, FACE) {
        if x.sup != NONE {
            all.push(x.sup)
        }
        interfaces(c, class, &mut Vec::new(), &mut all);
    }
    all
}
/// Is there a created array of the type `a`, or of one below it, that does not take a value of type `v`?
pub fn may_not_fit(c: &Checker, created: &[Ty], a: Ty, v: Ty) -> bool {
    if v == T_NULL {
        return false;
    }
    for i in 0..created.len() {
        let t = created[i];
        if c.element(t) > T_NULL && c.is_a(t, a) && !c.is_a(v, c.element(t)) {
            return true;
        }
    }
    false
}
/// The method of `Text` that turns a value of type `t` into a string.
pub fn text_method(c: &mut Checker, t: Ty) -> u32 {
    let on = match t {
        T_BYTE | T_SHORT => T_INT,
        T_NULL => T_STRING,
        t if t > T_STRING => T_OBJECT,
        t => t,
    };
    let (class, name) = (c.library("Text"), c.p.names.id("of"));
    c.read(class);
    let mut m = c.method_of[name as usize];
    while m != NONE && !(c.methods[m as usize].class == class && c.types_of(m) == [on]) {
        m = c.methods[m as usize].next
    }
    m
}
