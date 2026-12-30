//! What the program needs, starting from `main`: which methods and class initializers, which classes it
//! creates, and what each call can reach.
//!
//! A method of an object is only needed if some call can reach it on a class that is created. Both lists
//! grow together until nothing changes.
use crate::check::*;
use crate::closures::Closure;
use crate::fold::*;
use crate::generic::{T_CLONEABLE, T_SERIALIZABLE};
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
    /// Where the table has the methods, as the distance from the class number, or `NONE` for comparisons.
    pub offset: u32,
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
    /// Methods called through the table; those of them whose result is given as `Object`.
    pub indirect: Vec<bool>,
    pub wide: Vec<bool>,
    /// The methods that `javac` adds: the number of each, and the method that it calls.
    pub bridges: Vec<(u32, u32, u32)>,
    /// The lambdas and references, and the names of their methods in stack traces, or `NONE`.
    pub closures: Vec<Closure>,
    pub names: Vec<u32>,
    keys: Names,
    reach: Vec<Reach>,
    /// The table: methods, or `NONE` where no call looks.
    pub table: Vec<u32>,
    pub needs: [u32; NEEDS.len()],
    pub entry: u32,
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
        self.closures.binary_search_by_key(&m, |c| c.m).ok()
    }
    pub fn of_closure(&self, own: u32) -> Option<usize> {
        self.closures.binary_search_by_key(&own, |c| c.own).ok()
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
        self.funcs.iter().position(|x| *x == f).map_or(NONE, |i| i as u32)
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
/// The initializers, static or not, in order.
pub fn all_initializers(c: &Checker, class: u32, stat: bool) -> impl Iterator<Item = Member> {
    let (from, to) = c.range(class);
    c.members[from..to].iter().copied().filter(move |m| match m {
        Member::Init(_, s) => *s == stat,
        Member::Field(f) => (c.fields[*f as usize].flags & STAT != 0) == stat && c.fields[*f as usize].flags & HAS_INIT != 0,
        _ => false,
    })
}
/// The initializers that run as code: everything from the first one that needs it.
pub fn initializers(c: &Checker, class: u32, stat: bool) -> Vec<Member> {
    all_initializers(c, class, stat).skip_while(|m| !needs_code(c, *m)).collect()
}
/// The static initializers that run as code. A field that is seen before its class starts needs code, too.
/// In the library those of the fields that the program uses: they do nothing that anybody could notice.
pub fn static_code(c: &Checker, late: &[bool], class: u32) -> Vec<Member> {
    if c.classes[class as usize].library {
        return all_initializers(c, class, true)
            .filter(|m| matches!(m, Member::Field(f) if late[*f as usize]))
            .collect();
    }
    let early = |m: &Member| !needs_code(c, *m) && !matches!(m, Member::Field(f) if late[*f as usize]);
    all_initializers(c, class, true).skip_while(early).collect()
}
/// The fields of the objects of a class, the hidden ones first, without those of its superclasses.
pub fn instance_fields(c: &Checker, class: u32) -> impl Iterator<Item = u32> {
    let (from, to) = c.range(class);
    let own = c.members[from..to].iter().filter_map(|m| match m {
        Member::Field(f) if c.fields[*f as usize].flags & STAT == 0 => Some(*f),
        _ => None,
    });
    // Those of `Enum` are in the lists of the classes below it, too.
    let hidden = c.classes[class as usize].hidden.iter().filter(|h| !matches!(h.0, NAME | ORDINAL | DECLARING));
    hidden.map(|h| h.1).chain(own)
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
        let before = |k: usize| {
            let end = k - self.p.tree.size(k);
            if k == first + self.p.tree.size(k) - 1 { NOWHERE } else { end }
        };
        match before(n - 1) {
            q if q != NOWHERE && self.kind(q) == TyArgs => (before(q), q),
            q => (q, NOWHERE),
        }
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
        all.filter(|n| matches!(self.kind(*n), Param | VarParam)).map(|n| self.sym[n] as usize).collect()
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
        for n in kids.into_iter().skip(1) {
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
            if at.class != x.class || at.flags & STAT != 0 || all.iter().any(|a| a.0 == f) || !(first..=value).all(fine) {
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
        class.into_iter().for_each(|c| self.read(c));
        (0..self.methods.len() as u32)
            .find(|m| Some(self.methods[*m as usize].class) == class && self.methods[*m as usize].name == name && self.types_of(*m) == [unboxed(t)])
            .unwrap_or(NONE)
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
        p.last().map(|t| (p.len() - 1, if list == ERR { *t } else { list }))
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
        for t in core::mem::take(&mut k.tests) {
            if !k.l.whole[t as usize] {
                k.l.funcs.push(Func::Test(t))
            }
        }
        k.numbers();
        k.literals();
        k.reach();
        let (class, name) = (k.c.library("Pool"), k.c.p.names.id("intern"));
        let used = |m: &usize| k.c.methods[*m].class == class && k.c.methods[*m].name == name && k.l.method[*m] != NONE;
        k.l.intern = (0..k.l.method.len()).find(used).map_or(NONE, |m| m as u32);
        if k.l.needs[Need::Overflow as usize] != NONE {
            k.l.funcs.push(Func::Probe)
        }
        k.l.funcs.push(Func::Run);
    }
    k.l
}
impl Linker<'_, '_, '_> {
    /// Does `main` do anything with its parameter?
    fn reads_arguments(&self, m: u32) -> bool {
        let x = &self.c.methods[m as usize];
        let Some(body) = x.body else { return false };
        let first = body + 1 - self.c.p.tree.size(body);
        let param = (x.node + 1 - self.c.p.tree.size(x.node)..first).find(|n| matches!(self.c.kind(*n), Param | VarParam));
        param.is_some_and(|p| (first..body).any(|n| self.c.kind(n) == Name && self.c.sym[n] == self.c.sym[p]))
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
                let Some(f) = self.l.funcs.get(next).copied() else { break };
                next += 1;
                match f {
                    Func::Method(m) => self.body(m),
                    // Its own code, unless that is also needed as a method.
                    Func::Create(m) => self.body(m),
                    Func::Static(class) if !self.c.classes[class as usize].library => self.members(class, true),
                    _ => {}
                }
            }
            if self.l.find(Func::Store) == NONE && self.stores.iter().any(|(a, v)| self.may_not_fit(*a, *v)) {
                self.l.funcs.push(Func::Store);
                self.need(Need::Store);
                self.need(Need::None);
            }
            if self.l.throws && self.l.first.iter().any(|f| *f != NONE) {
                self.need(Need::Start);
                self.need(Need::Again)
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
                        if let Some(class) = self.c.class_type(t)
                            && self.c.is_enum(class)
                        {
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
        if let Some(&(_, to, _)) = self.l.bridges.iter().find(|b| b.0 == m) {
            let (from, own) = (self.c.types_of(m).to_vec(), self.c.types_of(to).to_vec());
            for (from, to) in from.into_iter().zip(own) {
                self.cast(from, to)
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
            if call.is_none_or(|n| self.c.methods.get(self.c.sym[n] as usize).is_none_or(|x| x.class != class)) {
                self.members(class, false)
            }
        }
        if let Some(b) = body {
            self.scan(b)
        }
    }
    fn members(&mut self, class: u32, stat: bool) {
        self.class = class;
        let all: Vec<Member> = all_initializers(self.c, class, stat).collect();
        for m in all {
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
        let code = |m| library || needs_code(self.c, m);
        if sup == NONE || all_initializers(self.c, class, false).any(code) || !self.plain(sup) {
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
                if x.flags & LATER != 0 || x.body.is_some_and(|b| self.c.p.tree.size(b) > 2) {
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
        if call.is_some() || sup.is_some_and(|s| !self.plain(self.c.methods[s as usize].class)) {
            return false;
        }
        let c = &*self.c;
        if all_initializers(c, class, false).any(|m| needs_code(c, m)) {
            return false;
        }
        let mut chain = alloc::vec![class];
        while let Some(k) = chain.last().map(|k| c.classes[*k as usize].sup).filter(|k| *k != NONE) {
            chain.push(k)
        }
        let fields: Vec<u32> = chain.into_iter().rev().flat_map(|k| instance_fields(c, k)).collect();
        let (hidden, params, stored) = (&c.classes[class as usize].hidden, c.parameters(m), c.stored_first(m));
        let count = params.len();
        fields.len() < 9
            && c.types_of(m).len() == count
            && stored.len() == count
            && body.map_or(0, |b| c.children_of(b)) <= count + 1
            && fields.len() >= hidden.len() + count
            && hidden.iter().zip(&fields).all(|(h, f)| h.1 == *f)
            && params.iter().zip(&fields[hidden.len()..]).all(|(p, f)| {
                let ty = c.locals[*p].ty;
                stored.iter().any(|(g, n)| {
                    g == f
                        && c.kind(*n) == Name
                        && c.sym[*n] == *p as u32
                        && c.marks[*n] & (BOX | UNBOX) == 0
                        && !c.casts(*n)
                        && (ty == c.fields[*f as usize].ty || !primitive(ty))
                })
            })
    }
    pub fn method(&mut self, m: u32) {
        let x = &self.c.methods[m as usize];
        if self.l.method[m as usize] != NONE || x.flags & ABS != 0 {
            return;
        }
        if x.flags & LATER != 0 {
            let name = x.name;
            if !self.c.classes[x.class as usize].library {
                self.l.method[m as usize] = self.l.funcs.len() as u32;
                self.l.funcs.push(Func::Method(m));
                self.need(Need::Link);
                return;
            }
            if self.c.p.names.get(self.c.classes[x.class as usize].name) != b"Mem" {
                self.l.method[m as usize] = 0;
                self.c.todo("this method of the library", self.at);
            } else if self.c.p.names.get(name) == b"constants" {
                self.constants = true;
            } else if let Some(i) = HOST.iter().position(|h| *h == self.c.p.names.get(name)) {
                self.l.host |= 1 << i;
                if i == 1 && !self.l.throws {
                    self.l.throws = true;
                    self.l.host |= 1 << 2;
                    self.l.report = self.library("Uncaught", "report");
                }
            }
            return;
        }
        self.l.method[m as usize] = self.l.funcs.len() as u32;
        self.l.funcs.push(Func::Method(m));
    }
    pub fn create(&mut self, m: u32) {
        if self.l.direct[m as usize] {
            return;
        }
        let x = &self.c.methods[m as usize];
        if x.flags & LATER == 0 && self.l.create[m as usize] == NONE && self.direct(m) {
            self.l.direct[m as usize] = true;
            return self.created(self.c.classes[self.c.methods[m as usize].class as usize].ty);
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
        if self.created.contains(&t) {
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
        if self.c.above[c as usize].contains(&class) {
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
        if !self.c.above[on as usize].contains(&wanted) {
            let mut k = class;
            while k != NONE && self.c.above[k as usize].contains(&wanted) {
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
        let same = |b: &&(u32, u32, u32)| {
            let x = &self.c.methods[b.0 as usize];
            b.1 == to && x.class == on && x.ret == bridge.ret && self.c.types_of(b.0) == self.c.types_of(m)
        };
        if let Some(b) = self.l.bridges.iter().find(same) {
            return b.0;
        }
        let id = self.c.methods.len() as u32;
        // That of a lambda is in the interface, if the method there replaces `m`.
        let face = self.l.of_closure(on).map_or(on, |k| {
            let c = self.c.methods[self.l.closures[k].of as usize].class;
            if c != wanted && self.c.above[c as usize].contains(&wanted) { c } else { NONE }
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
        self.c.read(class);
        let m = self.c.methods.iter().position(|m| m.class == class && m.name == name).map_or(NONE, |m| m as u32);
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
        for m in &code {
            if let Member::Field(f) = m {
                self.l.late[*f as usize] = true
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
        for c in triggers(self.c, class) {
            before |= self.use_class(c)
        }
        if self.c.classes[class as usize].library {
            let own: Vec<Member> = all_initializers(self.c, class, false).collect();
            for m in own {
                if let Member::Field(f) = m {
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
                if !self.l.funcs.iter().any(|x| matches!(x, Func::Static(c) if *c == class)) {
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
        if !self.tests.contains(&t) {
            self.tests.push(t)
        }
    }
    /// An array of the type `t` whose first `dims` sizes are given.
    pub fn array(&mut self, t: Ty, dims: u32) {
        let mut inner = t;
        for d in (1..=dims).rev() {
            self.created(inner);
            if d > 1 && self.l.find(Func::Array(inner, d)) == NONE {
                self.l.funcs.push(Func::Array(inner, d))
            }
            inner = self.c.element(inner);
        }
    }
    fn store(&mut self, array: Ty, value: Ty) {
        if self.c.element(array) > T_NULL && !self.stores.contains(&(array, value)) {
            self.stores.push((array, value))
        }
    }
    pub fn scan(&mut self, root: usize) {
        for n in self.c.code_of(root) {
            if self.c.marks[n] & BOX != 0 {
                self.boxing(self.c.ty[n])
            }
            if self.c.marks[n] & UNBOX != 0 {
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
            match self.c.kind(n) {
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
                    } else if self.c.kind(n) == FieldGet {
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
                    for t in self.c.caught_types(self.c.p.tree.before(n - 1)) {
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
                    let t = self.c.ty[n];
                    let from = self.c.kids.len();
                    self.c.open(n);
                    let dims = self.c.kids[from..].iter().filter(|k| self.c.kind(**k) == DimExpr).count();
                    self.c.done(from);
                    if dims > 0 {
                        self.need(Need::Size);
                        self.array(t, dims as u32)
                    }
                }
                // Not one of an annotation, which has no type.
                ArrayInit if self.c.ty[n] != ERR => self.created(self.c.ty[n]),
                InstanceOf if self.c.kind(n - 1) != RecPat => self.test(self.c.ty[n - 1]),
                TypePat | RecPat => {
                    let t = self.c.ty[n];
                    if t > T_NULL {
                        self.test(t)
                    }
                    if self.c.kind(n) == RecPat {
                        let class = self.c.base(t);
                        for (f, p) in self.c.components(class).into_iter().zip(self.c.pattern_parts(n).1) {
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
                    if !self.l.literals.contains(&s) {
                        self.l.literals.push(s)
                    }
                    self.need(Need::ClassOf);
                }
                Cast if self.c.ty[n - 1] >= T_NULL && !is_box(self.c.ty[n - 1]) && !self.c.is_function(n - 1) => {
                    let mut from = self.c.ty[n - 1];
                    let mut types = self.c.cast_types(n);
                    types.push(boxed(self.c.kept(n)));
                    for to in types {
                        self.cast(from, to);
                        from = to
                    }
                    if primitive(self.c.ty[n]) {
                        self.object(n - 1)
                    }
                }
                ForEach => {
                    let v = self.c.each_values(n);
                    self.object(v);
                    let mut of = self.c.element(self.c.ty[v]);
                    if of == ERR {
                        for (m, on) in self.c.loop_calls(self.c.ty[v]) {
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
                        self.cast(of, if of == T_OBJECT { self.c.ty[n] } else { of })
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
                    for c in self.c.children(n).into_iter().skip(2) {
                        for l in self.c.children(c) {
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
                    if self.c.marks[n] & NEEDS_ALL != 0 {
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
        let arrays: Vec<Ty> = (0..count as Ty).filter(|t| matches!(self.c.types[*t as usize], Kind::Array(_))).collect();
        for t in &self.created {
            let class = self.c.class_type(*t).unwrap_or(OBJECT);
            let on: Vec<Ty> = if matches!(self.c.types[*t as usize], Kind::Array(_)) {
                let more = [T_OBJECT, T_SERIALIZABLE, T_CLONEABLE];
                more.into_iter().chain(arrays.iter().copied()).filter(|on| self.c.is_a(*t, *on)).collect()
            } else {
                self.c.above[class as usize].iter().map(|c| self.c.classes[*c as usize].ty).collect()
            };
            for on in on {
                objects[on as usize] += 1;
                let mut low = self.l.lowest[on as usize];
                if low == NONE {
                    low = class
                }
                while !self.c.above[class as usize].contains(&low) {
                    low = self.c.classes[low as usize].sup
                }
                self.l.lowest[on as usize] = low;
            }
        }
        self.l.lowest[T_OBJECT as usize] = OBJECT;
        let whole = |t: usize| match self.l.lowest[t] {
            _ if self.c.class_type(t as Ty).is_none() => false,
            NONE => true,
            k => objects[t] == objects[self.c.classes[k as usize].ty as usize],
        };
        self.l.whole = (0..count).map(whole).collect();
    }
    /// Gives the classes numbers, so that each class and those below it are one range.
    fn numbers(&mut self) {
        self.l.number = alloc::vec![NONE; self.c.types.len()];
        self.l.test = alloc::vec![NONE; self.c.types.len()];
        for (i, f) in self.l.funcs.iter().enumerate() {
            if let Func::Test(t) = f {
                self.l.test[*t as usize] = i as u32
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
        for t in self.created.clone() {
            if self.c.class_type(t).is_none() {
                self.give_number(t)
            }
        }
    }
    fn give_number(&mut self, t: Ty) {
        if self.created.contains(&t) {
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
    /// Works out what each call can reach, and builds the table for the calls that reach many methods.
    fn reach(&mut self) {
        let mut rows: Vec<Vec<(u32, u32)>> = alloc::vec![Vec::new(); self.calls.len()];
        for (i, t, to) in &self.met {
            let (row, number) = (&mut rows[*i as usize], self.l.number[*t as usize]);
            row.insert(row.partition_point(|x| x.0 < number), (number, *to))
        }
        for row in &mut rows {
            let mut groups: Vec<(u32, u32)> = Vec::new();
            let mut distinct: Vec<u32> = Vec::new();
            for &(number, to) in row.iter() {
                if groups.last().is_none_or(|g| g.1 != to) {
                    groups.push((number, to))
                }
                if !distinct.contains(&to) {
                    distinct.push(to)
                }
            }
            let many = groups.len() > 5 || distinct.len() > 4;
            for to in distinct {
                self.l.indirect[to as usize] |= many
            }
            self.l.reach.push(Reach {
                groups,
                offset: if many { 0 } else { NONE },
            });
            if !many {
                row.clear()
            }
        }
        // Methods that one call can reach have one type, so their results do too.
        loop {
            let mut changed = false;
            for row in &rows {
                let Some(first) = row.first() else { continue };
                let ret = self.c.methods[first.1 as usize].ret;
                if row.iter().any(|(_, m)| self.l.wide[*m as usize] || self.c.methods[*m as usize].ret != ret) {
                    for (_, m) in row {
                        changed |= !core::mem::replace(&mut self.l.wide[*m as usize], true)
                    }
                }
            }
            if !changed {
                break;
            }
        }
        // The longest rows first; the short ones then fill the holes.
        let mut places: Vec<usize> = (0..rows.len()).filter(|i| !rows[*i].is_empty()).collect();
        for i in 1..places.len() {
            let mut j = i;
            while j > 0 && rows[places[j]].len() > rows[places[j - 1]].len() {
                places.swap(j, j - 1);
                j -= 1
            }
        }
        for i in places {
            let row = &rows[i];
            // The offset may not be negative, so that the sum is always a place in the table.
            let mut offset = 0;
            while row
                .iter()
                .any(|(number, m)| !matches!(self.l.table.get((offset + number) as usize), None | Some(&NONE)) && self.l.table[(offset + number) as usize] != *m)
            {
                offset += 1
            }
            for (number, m) in row {
                let at = (offset + number) as usize;
                if self.l.table.len() <= at {
                    self.l.table.resize(at + 1, NONE)
                }
                self.l.table[at] = *m
            }
            self.l.reach[i].offset = offset;
        }
    }
}

/// The classes whose initializers run before those of `class`.
pub fn triggers(c: &mut Checker, class: u32) -> Vec<u32> {
    fn interfaces(c: &mut Checker, class: u32, seen: &mut Vec<u32>, all: &mut Vec<u32>) {
        for i in c.classes[class as usize].interfaces.clone() {
            if seen.contains(&i) {
                continue;
            }
            seen.push(i);
            interfaces(c, i, seen, all);
            let (from, to) = c.range(i);
            // An abstract method with another result type than the one it replaces gets a default method, too.
            let default = (from..to).any(|j| {
                let Member::Method(m) = c.members[j] else { return false };
                let x = &c.methods[m as usize];
                let (flags, ret) = (x.flags, x.ret);
                let other = |c: &Checker, o: u32| c.methods[o as usize].ret != ret || c.types_of(o) != c.types_of(m);
                flags & STAT == 0 && (flags & ABS == 0 || c.replaced(m, i).iter().any(|o| other(c, *o)))
            });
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
    v != T_NULL && created.iter().any(|t| c.element(*t) > T_NULL && c.is_a(*t, a) && !c.is_a(v, c.element(*t)))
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
