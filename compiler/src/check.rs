//! Names, types and constants. The results are one type, one symbol and one constant per tree node.
//! Errors have the key, the place and, for the first one, the order of `javac`.
//!
//! Anything that milestone 1 leaves out is reported through `todo`, which is a different answer from
//! "your program is wrong".
use crate::errors::Error as E;
use crate::flow;
use crate::fold::*;
use crate::literal::{Value, modified_len, utf16_len};
use crate::parse::place;
use crate::source::Program;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

pub const NONE: u32 = u32::MAX;
/// In `sym`: the rest is the number of a field, not of a local variable.
pub const FIELD: u32 = 1 << 31;

// Flags of variables and methods.
pub const STAT: u8 = 1;
pub const FIN: u8 = 2;
pub const HAS_INIT: u8 = 4;
pub const PRIV: u8 = 8;
pub const PARAM: u8 = 16;
/// The type of a `var` is not known yet.
const PENDING: u8 = 32;

pub struct Class {
    pub name: u32,
    /// The name of its package, or `NONE`.
    pub package: u32,
    pub tok: usize,
    /// Range in `members`.
    pub members: (usize, usize),
    pub library: bool,
    /// The class of a file without a class around its methods.
    pub implicit: bool,
    /// The class around this one.
    pub outer: u32,
    pub abstract_class: bool,
}
#[derive(Clone, Copy)]
pub enum Member {
    Field(u32),
    /// A block, static or not, by its node.
    Init(usize, bool),
    Method(u32),
    /// Only in the class of a file without a class around its methods.
    Class(u32),
}
pub struct Method {
    pub class: u32,
    pub name: u32,
    pub node: usize,
    pub body: Option<usize>,
    /// Range in `params`.
    pub params: (usize, usize),
    pub ret: Ty,
    pub flags: u8,
    checked: bool,
    next: u32,
}
pub struct Var {
    pub name: u32,
    pub tok: usize,
    pub ty: Ty,
    pub flags: u8,
    /// The `VarDecl` or `Param`.
    pub node: usize,
    pub cst: u32,
    /// The class of a field.
    pub class: u32,
    /// Its place in the sets of flow analysis, while that runs.
    pub slot: u32,
    busy: bool,
    /// The next field with the same name.
    next: u32,
}

#[derive(Clone, Copy, PartialEq)]
enum JumpKind {
    Label,
    Loop,
    Switch,
    SwitchExpr,
}
#[derive(Clone, Copy)]
struct Jump {
    kind: JumpKind,
    label: u32,
    node: usize,
}

/// Where the code being checked stands.
#[derive(Default)]
struct Env {
    class: u32,
    stat: bool,
    /// Inside an initializer, where fields declared later may not be read.
    init: bool,
    /// The field whose initializer this is, plus 1.
    field: u32,
    /// The result type of the method, or `None` in an initializer.
    ret: Option<Ty>,
    jumps: Vec<Jump>,
    scope: Vec<u32>,
}

struct Words {
    main: u32,
    string: u32,
    system: u32,
    out: u32,
    io: u32,
    length: u32,
    print: u32,
    println: u32,
    java: u32,
}

/// What an expression in front of a dot stands for.
enum Site {
    Value(Ty),
    Class(u32),
    System,
    Out,
    Io,
    Wrong,
}

pub struct Checker<'p, 'a> {
    pub p: &'p mut Program<'a>,
    pub ty: Vec<Ty>,
    pub sym: Vec<u32>,
    /// A call to `IO.print` or `IO.println`, which boxes each primitive as `Object` in the JDK.
    pub io: Vec<bool>,
    /// The number of the constant in `Values`, plus 1.
    pub cst: Vec<u32>,
    pub classes: Vec<Class>,
    pub members: Vec<Member>,
    pub methods: Vec<Method>,
    pub params: Vec<Ty>,
    pub fields: Vec<Var>,
    pub locals: Vec<Var>,
    /// A value that a switch expression can end with, and the previous one of the same switch, plus 1.
    /// `sym` of a switch holds the last one times 2, and 1 if there is a `default`.
    yields: Vec<(usize, u32)>,
    pub unsupported: Option<(&'static str, u32)>,
    /// The class that `java` would start.
    pub main: Option<u32>,
    env: Env,
    /// How many constants wait for each other.
    waiting: u32,
    /// The class around the ones being declared.
    outer: u32,
    /// The library class behind `System.out`.
    print: u32,
    words: Words,
    // The first class, method, field and current local with a name, by name id.
    class_of: Vec<u32>,
    method_of: Vec<u32>,
    field_of: Vec<u32>,
    local_of: Vec<u32>,
    kids: Vec<usize>,
    spine: Vec<usize>,
}

fn is_binary(k: u8) -> bool {
    matches!(k, Binary | BinShr | BinUshr | BinGe | And | Or)
}
fn plain(t: Ty) -> bool {
    primitive(t) || t == T_STRING
}

impl<'p, 'a> Checker<'p, 'a> {
    /// Checks the whole program. The files from `library` on are ours; their methods wait for `method`.
    pub fn new(p: &'p mut Program<'a>, library: usize) -> Self {
        let words = Words {
            main: p.names.id("main"),
            string: p.names.id("String"),
            system: p.names.id("System"),
            out: p.names.id("out"),
            io: p.names.id("IO"),
            length: p.names.id("length"),
            print: p.names.id("print"),
            println: p.names.id("println"),
            java: p.names.id("java"),
        };
        p.names.id("PrintStream");
        let (nodes, names) = (p.tree.len(), p.names.len());
        let mut c = Checker {
            p,
            ty: alloc::vec![ERR; nodes],
            sym: alloc::vec![NONE; nodes],
            io: alloc::vec![false; nodes],
            cst: alloc::vec![0; nodes],
            classes: Vec::new(),
            members: Vec::new(),
            methods: Vec::new(),
            params: Vec::new(),
            fields: Vec::new(),
            locals: Vec::new(),
            yields: Vec::new(),
            unsupported: None,
            main: None,
            env: Env::default(),
            waiting: 0,
            outer: NONE,
            print: NONE,
            words,
            class_of: alloc::vec![NONE; names],
            method_of: alloc::vec![NONE; names],
            field_of: alloc::vec![NONE; names],
            local_of: alloc::vec![NONE; names],
            kids: Vec::new(),
            spine: Vec::new(),
        };
        let mut bodies = Vec::new();
        for f in 0..c.p.units.len() {
            c.unit(f, f >= library, &mut bodies);
        }
        c.print = c.library("PrintStream");
        for (class, nodes) in bodies {
            c.declare(class, &nodes);
        }
        for class in 0..c.classes.len() as u32 {
            let x = &c.classes[class as usize];
            if !x.library && x.outer == NONE {
                c.class(class);
                if c.p.errors.is_empty() && c.unsupported.is_none() {
                    flow::class(&mut c, class)
                }
            }
        }
        c
    }

    // ---- helpers ----

    pub fn kind(&self, n: usize) -> u8 {
        self.p.tree.kind(n)
    }
    pub fn tok(&self, n: usize) -> usize {
        self.p.tree.tok(n)
    }
    fn pos(&self, tok: usize) -> u32 {
        self.p.toks.pos(tok)
    }
    /// The name at a token.
    fn word(&self, tok: usize) -> u32 {
        self.p.toks.val(tok)
    }
    /// The children of `n`. The caller gives the list back to `done`, so that no call allocates.
    fn open(&mut self, n: usize) -> (usize, usize) {
        let from = self.kids.len();
        self.p.tree.children(n, &mut self.kids);
        (from, self.kids.len())
    }
    fn done(&mut self, from: usize) {
        self.kids.truncate(from)
    }
    /// `javac` reports one error per place, and at most 100.
    pub fn error(&mut self, e: E, tok: usize) -> Ty {
        let at = self.pos(tok);
        if self.p.errors.len() < 100 && !self.p.errors.iter().any(|x| x.1 == at) {
            self.p.errors.push((e, at))
        }
        ERR
    }
    fn error_at(&mut self, e: E, n: usize) -> Ty {
        let tok = place(&self.p.tree, n);
        self.error(e, tok)
    }
    fn error_at_pos(&mut self, e: E, at: u32) {
        if self.p.errors.len() < 100 && !self.p.errors.iter().any(|x| x.1 == at) {
            self.p.errors.push((e, at))
        }
    }
    #[cold]
    pub fn todo(&mut self, what: &'static str, n: usize) -> Ty {
        let at = self.pos(self.tok(n));
        self.unsupported.get_or_insert((what, at));
        ERR
    }
    pub fn value(&self, n: usize) -> Option<Value> {
        self.constant(self.cst[n])
    }
    pub fn constant(&self, c: u32) -> Option<Value> {
        if c == 0 { None } else { self.p.values.v.get(c as usize - 1).copied() }
    }
    fn set(&mut self, n: usize, v: Value) {
        self.cst[n] = self.p.values.add(v) + 1
    }
    /// A class of the library by name.
    pub fn library(&mut self, name: &str) -> u32 {
        let id = self.p.names.id(name);
        self.classes.iter().position(|c| c.library && c.name == id).map_or(NONE, |c| c as u32)
    }
    pub fn var(&self, sym: u32) -> &Var {
        if sym & FIELD != 0 {
            &self.fields[(sym & !FIELD) as usize]
        } else {
            &self.locals[sym as usize]
        }
    }
    /// The operator of a binary expression or compound assignment.
    pub fn op(&self, n: usize) -> u8 {
        let t = self.tok(n);
        let k = self.p.toks.kind(t);
        match self.kind(n) {
            BinShr => SHR,
            BinUshr => USHR,
            BinGe => GE,
            AssignOp if k == GT => {
                if self.p.toks.kind(t + 2) == GT {
                    USHR
                } else {
                    SHR
                }
            }
            AssignOp => PLUS + (k - PLUSEQ),
            _ => k,
        }
    }
    /// The left operand of a binary expression. The right one is the node before `n`.
    pub fn left(&self, n: usize) -> usize {
        let l = self.p.tree.before(n - 1);
        if matches!(self.kind(l), AndMark | OrMark) { l - 1 } else { l }
    }

    // ---- declarations ----

    fn unit(&mut self, file: usize, library: bool, bodies: &mut Vec<(u32, Vec<usize>)>) {
        let unit = self.p.units[file];
        let (from, to) = self.open(unit);
        let mut own = Vec::new();
        let mut first = NONE;
        let mut package = None;
        let mut package_name = NONE;
        let implicit = self.classes.len();
        self.outer = NONE;
        if (from..to).any(|i| matches!(self.kind(self.kids[i]), Method | Field)) {
            self.classes.push(Class {
                name: NONE,
                package: NONE,
                tok: 0,
                members: (0, 0),
                library,
                implicit: true,
                outer: NONE,
                abstract_class: false,
            });
            self.outer = implicit as u32;
        }
        for i in from..to {
            let n = self.kids[i];
            match self.kind(n) {
                Package => {
                    package = Some(n);
                    let mut t = self.tok(n);
                    let mut text = Vec::new();
                    while !matches!(self.p.toks.kind(t), SEMI | EOF) {
                        if self.p.toks.kind(t) == IDENT {
                            text.extend_from_slice(self.p.names.get(self.p.toks.val(t)))
                        } else if self.p.toks.kind(t) == DOT {
                            text.push(b'.')
                        }
                        t += 1
                    }
                    package_name = self.p.names.id(&text);
                }
                Import | ImportStar | ImportStatic | ImportStaticStar | ImportModule => self.import(n),
                Mods | Anno => _ = self.todo("annotations on a package", n),
                k => {
                    if first == NONE {
                        // The first token of the declaration, for the error about a missing `main`.
                        let leaf = n + 1 - self.p.tree.size(n);
                        first = self.tok(leaf).min(self.tok(n) - 1) as u32;
                    }
                    match k {
                        Class => {
                            self.class_decl(file, n, library, package_name, bodies);
                            own.push(n);
                        }
                        Method | Field => own.push(n),
                        _ => _ = self.todo("interfaces, enums and records", n),
                    }
                }
            }
        }
        if self.outer == NONE {
            own.clear()
        }
        if let (Some(n), false) = (package, own.is_empty()) {
            self.error(E::ImplicitPackage, self.tok(n) - 1);
        }
        if !own.is_empty() {
            self.classes[implicit].tok = first as usize;
            bodies.push((implicit as u32, own));
        }
        self.done(from);
    }
    fn import(&mut self, n: usize) {
        const KNOWN: [&str; 7] = ["util", "io", "lang", "math", "util.function", "util.stream", "time"];
        let t = self.tok(n);
        let start = self.pos(t) as usize;
        let mut end = t;
        while self.p.toks.kind(end) != SEMI && self.p.toks.kind(end) != EOF {
            end += 1
        }
        let text = &self.p.src[start..self.pos(end) as usize];
        let known = self.kind(n) == ImportStar
            && KNOWN
                .iter()
                .any(|k| text.strip_prefix(b"java.").and_then(|r| r.strip_suffix(b".*")) == Some(k.as_bytes()));
        if !known {
            self.todo("this import", n);
        }
    }
    /// The modifiers from token `t` on, as bits by token kind.
    fn modifiers(&self, mut t: usize) -> u64 {
        let mut m = 0;
        loop {
            let k = self.p.toks.kind(t);
            if !matches!(
                k,
                ABSTRACT | FINAL | NATIVE | PRIVATE | PROTECTED | PUBLIC | STATIC | STRICTFP | SYNCHRONIZED | TRANSIENT | VOLATILE | DEFAULT
            ) {
                return m;
            }
            m |= 1u64 << k;
            t += 1;
        }
    }
    /// Reports modifiers outside `allowed`, or two that exclude each other, at token `at`.
    fn allow(&mut self, m: u64, allowed: &[u8], at: usize) {
        let both = |a: &[u8], b: &[u8]| a.iter().any(|x| m >> x & 1 != 0) && b.iter().any(|x| m >> x & 1 != 0);
        if m & !allowed.iter().fold(0u64, |s, k| s | 1 << k) != 0 {
            self.error(E::ModifierHere, at);
        } else if both(&[PUBLIC], &[PRIVATE, PROTECTED])
            || both(&[PRIVATE], &[PROTECTED])
            || both(&[ABSTRACT], &[PRIVATE, STATIC, FINAL, NATIVE, SYNCHRONIZED])
            || both(&[FINAL], &[VOLATILE])
        {
            self.error(E::ModifierPair, at);
        }
    }
    fn class_decl(&mut self, file: usize, n: usize, library: bool, package: u32, bodies: &mut Vec<(u32, Vec<usize>)>) {
        let tok = self.tok(n);
        let name = self.word(tok);
        let (from, to) = self.open(n);
        let mut mods = 0;
        for i in from..to - 1 {
            let c = self.kids[i];
            if self.kind(c) == Mods {
                mods = self.modifiers(self.tok(c))
            } else {
                self.todo("generics, inheritance and annotations", c);
            }
        }
        if mods >> PUBLIC & 1 != 0 && self.p.files[file].name.strip_suffix(".java").map(str::as_bytes) != Some(self.p.names.get(name)) {
            self.error(E::PublicFile, tok - 1);
        }
        self.allow(mods, &[PUBLIC, ABSTRACT, FINAL, STRICTFP], tok - 1);
        if !library && self.class_of[name as usize] != NONE {
            self.error(E::DuplicateClass, tok - 1);
            return self.done(from);
        }
        let id = self.classes.len() as u32;
        if !library {
            self.class_of[name as usize] = id
        }
        self.sym[n] = id;
        self.classes.push(Class {
            name,
            package,
            tok,
            members: (0, 0),
            library,
            implicit: false,
            outer: self.outer,
            abstract_class: mods >> ABSTRACT & 1 != 0,
        });
        let body = self.kids[to - 1];
        let mut nodes = Vec::new();
        self.p.tree.children(body, &mut nodes);
        bodies.push((id, nodes));
        self.done(from);
    }
    /// A type in the source.
    fn type_of(&mut self, n: usize) -> Ty {
        match self.kind(n) {
            TyVoid => T_VOID,
            TyPrim => match self.p.toks.kind(self.tok(n)) {
                BYTE => T_BYTE,
                SHORT => T_SHORT,
                CHAR => T_CHAR,
                INT => T_INT,
                LONG => T_LONG,
                FLOAT => T_FLOAT,
                DOUBLE => T_DOUBLE,
                _ => T_BOOL,
            },
            TyName => {
                let w = self.word(self.tok(n));
                if self.class_of[w as usize] != NONE {
                    self.todo("objects", n)
                } else if w == self.words.string {
                    T_STRING
                } else if self.capital(w) {
                    self.todo("objects", n)
                } else {
                    self.error(E::CannotResolve, self.tok(n))
                }
            }
            TyArray if self.type_of(n - 1) == T_STRING => T_ARGS,
            TyArray => self.todo("arrays", n),
            _ => self.todo("this type", n),
        }
    }
    /// Until the library's names are known, a capital letter means "some class we do not have yet".
    fn capital(&self, name: u32) -> bool {
        self.p.names.get(name).first().is_none_or(|b| !b.is_ascii_lowercase())
    }
    /// The type of `name[]`, which adds dimensions to the declared type.
    fn with_dims(&mut self, ty: Ty, dims: usize) -> Ty {
        let t = self.tok(dims);
        if ty == T_STRING && self.p.toks.kind(t + 2) != LBRACK {
            T_ARGS
        } else {
            self.todo("arrays", dims)
        }
    }
    fn declare(&mut self, class: u32, nodes: &[usize]) {
        let start = self.members.len();
        let library = self.classes[class as usize].library;
        for &n in nodes {
            if self.kind(n) == Class && self.sym[n] != NONE {
                self.members.push(Member::Class(self.sym[n]));
                continue;
            }
            let (from, to) = self.open(n);
            let mut i = from;
            let mut mods = 0;
            while matches!(self.kind(self.kids[i]), Mods | Anno | TypeParams) {
                let c = self.kids[i];
                if self.kind(c) == Mods {
                    mods = self.modifiers(self.tok(c))
                } else {
                    self.todo("annotations and generic methods", c);
                }
                i += 1
            }
            let mut flags = 0;
            for (k, f) in [(STATIC, STAT), (FINAL, FIN), (PRIVATE, PRIV)] {
                if mods >> k & 1 != 0 {
                    flags |= f
                }
            }
            match self.kind(n) {
                Init => self.members.push(Member::Init(n, false)),
                StaticInit => self.members.push(Member::Init(n, true)),
                Field => {
                    let ty = self.type_of(self.kids[i]);
                    for j in i + 1..to {
                        let v = self.kids[j];
                        self.allow(mods, &[PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, TRANSIENT, VOLATILE], self.tok(v));
                        self.field(class, v, ty, flags);
                    }
                }
                Method => {
                    let ret = self.type_of(self.kids[i]);
                    let tok = self.tok(n);
                    let all = [PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, ABSTRACT, NATIVE, SYNCHRONIZED, STRICTFP];
                    self.allow(mods, &all, tok);
                    if mods & (1 << ABSTRACT | 1 << SYNCHRONIZED | 1 << NATIVE) != 0 && !library {
                        self.todo("abstract, native and synchronized methods", n);
                    }
                    let name = self.p.names.get(self.word(tok));
                    const OBJECT: &[u8] = b"toString equals hashCode clone finalize getClass wait notify notifyAll";
                    if !library && OBJECT.split(|b| *b == b' ').any(|w| w == name) {
                        self.todo("methods with the name of one in Object", n);
                    }
                    let first = self.params.len();
                    let mut body = None;
                    for j in i + 1..to {
                        let c = self.kids[j];
                        match self.kind(c) {
                            Params => self.param_types(c),
                            Block => body = Some(c),
                            Throws => _ = self.todo("a throws clause", c),
                            _ => _ = self.todo("arrays", c),
                        }
                    }
                    self.method_decl(Method {
                        class,
                        name: self.word(tok),
                        node: n,
                        body,
                        params: (first, self.params.len()),
                        ret,
                        flags,
                        checked: false,
                        next: NONE,
                    });
                }
                _ => _ = self.todo("nested classes and constructors", n),
            }
            self.done(from);
        }
        self.classes[class as usize].members = (start, self.members.len());
    }
    fn field(&mut self, class: u32, v: usize, mut ty: Ty, mut flags: u8) {
        let tok = self.tok(v);
        let name = self.word(tok);
        if self.p.tree.size(v) > 1 {
            let (from, to) = self.open(v);
            if self.kind(self.kids[from]) == Dims {
                ty = self.with_dims(ty, self.kids[from]);
            }
            if self.kind(self.kids[to - 1]) != Dims {
                flags |= HAS_INIT
            }
            self.done(from);
        }
        if self.p.toks.kind(tok) != IDENT {
            self.todo("unnamed variables", v);
            return;
        }
        if self.find_field(class, name) != NONE {
            self.error(E::AlreadyDefined, tok);
            return;
        }
        let id = self.fields.len() as u32;
        self.fields.push(Var {
            name,
            tok,
            ty,
            flags,
            node: v,
            cst: 0,
            class,
            slot: NONE,
            busy: false,
            next: self.field_of[name as usize],
        });
        self.field_of[name as usize] = id;
        self.sym[v] = id | FIELD;
        self.members.push(Member::Field(id));
    }
    fn param_types(&mut self, params: usize) {
        let (from, to) = self.open(params);
        for i in from..to {
            let p = self.kids[i];
            if self.kind(p) != Param {
                self.todo("a variable number of arguments", p);
                continue;
            }
            let (a, b) = self.open(p);
            let mut ty = ERR;
            for j in a..b {
                let c = self.kids[j];
                ty = match self.kind(c) {
                    Mods => {
                        let m = self.modifiers(self.tok(c));
                        self.allow(m, &[FINAL], self.tok(p));
                        ty
                    }
                    Dims => self.with_dims(ty, c),
                    Anno => self.todo("annotations", c),
                    TyVoid => self.error(E::VoidHere, self.tok(c)),
                    _ => self.type_of(c),
                }
            }
            self.done(a);
            self.params.push(ty);
        }
        self.done(from);
    }
    fn method_decl(&mut self, mut m: Method) {
        let tok = self.tok(m.node);
        let mut o = self.method_of[m.name as usize];
        m.next = o;
        while o != NONE {
            let other = &self.methods[o as usize];
            if other.class == m.class && self.params[other.params.0..other.params.1] == self.params[m.params.0..m.params.1] {
                self.error(E::AlreadyDefined, tok);
                return;
            }
            o = other.next;
        }
        if m.body.is_none() && !self.classes[m.class as usize].library {
            self.error(E::MissingBody, tok);
        }
        let slots: usize = self.params[m.params.0..m.params.1]
            .iter()
            .map(|&t| match t {
                T_LONG | T_DOUBLE => 2,
                _ => 1,
            })
            .sum::<usize>()
            + usize::from(m.flags & STAT == 0);
        if slots > 255 {
            self.error(E::LimitParameters, tok);
        }
        let id = self.methods.len() as u32;
        self.method_of[m.name as usize] = id;
        self.sym[m.node] = id;
        self.methods.push(m);
        self.members.push(Member::Method(id));
    }
    /// The field that a simple name means in the current class.
    fn visible(&self, name: u32) -> u32 {
        let class = self.env.class;
        match self.find_field(class, name) {
            NONE if self.classes[class as usize].outer != NONE => self.find_field(self.classes[class as usize].outer, name),
            f => f,
        }
    }
    fn find_field(&self, class: u32, name: u32) -> u32 {
        let mut f = self.field_of[name as usize];
        while f != NONE && self.fields[f as usize].class != class {
            f = self.fields[f as usize].next
        }
        f
    }

    // ---- classes and bodies ----

    fn class(&mut self, class: u32) {
        let members = self.classes[class as usize].members;
        let mut main = false;
        for i in members.0..members.1 {
            match self.members[i] {
                Member::Field(f) => self.initializer(f),
                Member::Init(n, stat) => {
                    self.env = Env {
                        class,
                        stat,
                        init: true,
                        ..Env::default()
                    };
                    self.stmt(n - 1);
                }
                Member::Method(m) => {
                    self.method(m);
                    main |= self.is_main(m);
                }
                Member::Class(c) => self.class(c),
            }
        }
        let c = &self.classes[class as usize];
        if main && c.outer == NONE && self.main.is_none() {
            self.main = Some(class)
        }
        if c.implicit && !main {
            self.error(E::NoMain, c.tok);
        }
    }
    fn is_main(&self, m: u32) -> bool {
        let m = &self.methods[m as usize];
        m.name == self.words.main && m.ret == T_VOID && m.flags & PRIV == 0 && matches!(self.params[m.params.0..m.params.1], [] | [T_ARGS])
    }
    /// The method that starts the program: the one with arguments goes first.
    pub fn entry(&self) -> Option<u32> {
        let (from, to) = self.classes[self.main? as usize].members;
        let mains = self.members[from..to].iter().filter_map(|m| match m {
            Member::Method(m) if self.is_main(*m) => Some(*m),
            _ => None,
        });
        mains.max_by_key(|m| self.methods[*m as usize].params.1 - self.methods[*m as usize].params.0)
    }
    /// Checks the initializer of a field, once. It may be needed early, for the value of a constant.
    pub fn initializer(&mut self, f: u32) {
        let v = &mut self.fields[f as usize];
        if v.flags & HAS_INIT == 0 || v.busy {
            return;
        }
        v.busy = true;
        let (node, ty, flags) = (v.node, v.ty, v.flags);
        let env = Env {
            class: v.class,
            stat: v.flags & STAT != 0,
            init: true,
            field: f + 1,
            ..Env::default()
        };
        if self.waiting == 256 {
            self.todo("a chain of this many constants", node);
            return;
        }
        self.waiting += 1;
        let env = core::mem::replace(&mut self.env, env);
        // No local variable of the method that needs the constant is visible here.
        for l in &env.scope {
            self.local_of[self.locals[*l as usize].name as usize] = NONE
        }
        self.assign(node - 1, ty);
        if flags & FIN != 0
            && plain(ty)
            && let Some(x) = self.value(node - 1)
        {
            self.fields[f as usize].cst = self.p.values.add(convert(x, ty)) + 1
        }
        for l in &env.scope {
            self.local_of[self.locals[*l as usize].name as usize] = *l
        }
        self.env = env;
        self.waiting -= 1;
    }
    pub fn method(&mut self, m: u32) {
        let x = &mut self.methods[m as usize];
        if core::mem::replace(&mut x.checked, true) {
            return;
        }
        let (class, node, body, ret, stat, params) = (x.class, x.node, x.body, x.ret, x.flags & STAT != 0, x.params);
        self.env = Env {
            class,
            stat,
            ret: Some(ret),
            ..Env::default()
        };
        let Some(body) = body else { return };
        let (from, to) = self.open(node);
        for i in from..to {
            if self.kind(self.kids[i]) == Params {
                let (a, b) = self.open(self.kids[i]);
                for j in a..b {
                    let p = self.kids[j];
                    let ty = self.params.get(params.0 + j - a).copied().unwrap_or(ERR);
                    let leaf = p + 1 - self.p.tree.size(p);
                    let fin = self.kind(leaf) == Mods && self.modifiers(self.tok(leaf)) >> FINAL & 1 != 0;
                    self.local(p, ty, PARAM | if fin { FIN } else { 0 });
                }
                self.done(a);
            }
        }
        self.done(from);
        self.stmt(body);
        self.leave(0);
        let mut bytes = 0usize;
        for i in body + 1 - self.p.tree.size(body)..=body {
            bytes += match self.kind(i) {
                Name => 1,
                LitInt..=LitNull => 1,
                FieldGet => 2,
                Call => 3,
                Unary | Binary | BinShr | BinUshr | BinGe | Cond | Assign | Cast => 1,
                AssignOp | PreInc | PostInc => 3,
                Return | ReturnVoid => 1,
                If | While | Do | For => 4,
                Switch | SwitchExpr => 5,
                Break | Continue | Yield => 2,
                _ => 0,
            };
        }
        if bytes > 65535 {
            self.error(E::LimitCode, self.tok(node));
        }
    }
    /// Declares a local variable or parameter.
    fn local(&mut self, node: usize, ty: Ty, flags: u8) -> u32 {
        let tok = self.tok(node);
        let id = self.locals.len() as u32;
        let name = self.word(tok);
        self.locals.push(Var {
            name,
            tok,
            ty,
            flags,
            node,
            cst: 0,
            class: NONE,
            slot: NONE,
            busy: false,
            next: NONE,
        });
        self.sym[node] = id;
        if self.p.toks.kind(tok) != IDENT {
            self.todo("unnamed variables", node);
        } else if self.local_of[name as usize] != NONE {
            self.error(E::AlreadyDefined, tok);
        } else {
            self.local_of[name as usize] = id;
            self.env.scope.push(id);
        }
        id
    }
    fn leave(&mut self, depth: usize) {
        while self.env.scope.len() > depth {
            if let Some(l) = self.env.scope.pop() {
                self.local_of[self.locals[l as usize].name as usize] = NONE
            }
        }
    }

    // ---- statements ----

    fn stmts(&mut self, from: usize, to: usize) {
        for i in from..to {
            self.stmt(self.kids[i])
        }
    }
    fn stmt(&mut self, n: usize) {
        let k = self.kind(n);
        match k {
            Empty | BlockMark => {}
            ExprStmt => _ = self.expr(n - 1),
            Block => {
                let depth = self.env.scope.len();
                let (from, to) = self.open(n);
                self.stmts(from, to);
                self.done(from);
                self.leave(depth);
            }
            LocalVar => self.local_var(n),
            If => {
                let mut n = n;
                loop {
                    let (from, to) = self.open(n);
                    let (cond, then, other) = (self.kids[from], self.kids[from + 2], self.kids[to - 1]);
                    self.done(from);
                    self.assign(cond, T_BOOL);
                    self.stmt(then);
                    if to - from < 5 {
                        break;
                    }
                    if self.kind(other) != If {
                        self.stmt(other);
                        break;
                    }
                    n = other;
                }
            }
            While | Do => {
                let (from, _) = self.open(n);
                let (a, b) = (self.kids[from + 1], self.kids[from + 3]);
                self.done(from);
                self.jump(JumpKind::Loop, NONE, n);
                if k == While {
                    self.assign(a, T_BOOL);
                    self.stmt(b);
                } else {
                    self.stmt(a);
                    self.assign(b, T_BOOL);
                }
                self.env.jumps.pop();
            }
            For => {
                let depth = self.env.scope.len();
                let (from, to) = self.open(n);
                let mark = (from..to).find(|i| self.kind(self.kids[*i]) == LoopMark).unwrap_or(from);
                for i in from..mark {
                    if self.kind(self.kids[i]) != ForNone {
                        self.stmt(self.kids[i])
                    }
                }
                let cond = self.kids[mark + 1];
                if self.kind(cond) != ForNone {
                    self.assign(cond, T_BOOL);
                }
                self.jump(JumpKind::Loop, NONE, n);
                let (a, b) = self.open(self.kids[mark + 3]);
                self.stmts(a, b);
                self.done(a);
                self.stmt(self.kids[to - 1]);
                self.env.jumps.pop();
                self.done(from);
                self.leave(depth);
            }
            Label => {
                let name = self.word(self.tok(n));
                if self.env.jumps.iter().any(|j| j.kind == JumpKind::Label && j.label == name) {
                    self.error(E::LabelInUse, self.tok(n));
                }
                self.jump(JumpKind::Label, name, n);
                self.stmt(n - 1);
                self.env.jumps.pop();
            }
            Switch => self.switch(n),
            Break | Continue => self.leave_to(n, k),
            Yield => {
                if let Some(j) = self.env.jumps.iter().rev().find(|j| j.kind == JumpKind::SwitchExpr) {
                    let target = j.node;
                    self.sym[n] = target as u32;
                    self.result(target, n - 1);
                } else {
                    let t = self.tok(n) + 1;
                    let paren = self.p.toks.kind(t) == LPAREN && self.p.toks.kind(self.word(t) as usize + 1) == SEMI;
                    self.error(if paren { E::YieldParen } else { E::YieldOutside }, self.tok(n));
                }
                self.expr(n - 1);
            }
            Return | ReturnVoid => {
                let inside = self.env.jumps.iter().any(|j| j.kind == JumpKind::SwitchExpr);
                match self.env.ret {
                    None => _ = self.error(E::ReturnOutside, self.tok(n)),
                    Some(_) if inside => {
                        self.error(E::ReturnOutOfSwitch, self.tok(n));
                        if k == Return {
                            self.expr(n - 1);
                        }
                    }
                    Some(T_VOID) if k == Return => {
                        self.error_at(E::Incompatible, n - 1);
                        self.expr(n - 1);
                    }
                    Some(ret) if k == Return => self.assign(n - 1, ret),
                    Some(ret) if ret != T_VOID => _ = self.error(E::Incompatible, self.tok(n)),
                    _ => {}
                }
            }
            LocalClass => _ = self.todo("classes inside methods", n),
            Throw | Try => _ = self.todo("exceptions", n),
            ForEach => _ = self.todo("the enhanced for loop", n),
            _ => _ = self.todo("this statement", n),
        }
    }
    fn jump(&mut self, kind: JumpKind, label: u32, node: usize) {
        self.env.jumps.push(Jump { kind, label, node })
    }
    /// Finds the statement that a `break` or `continue` leaves or repeats.
    fn leave_to(&mut self, n: usize, k: u8) {
        let t = self.tok(n);
        let label = if self.p.toks.kind(t + 1) == IDENT { self.word(t + 1) } else { NONE };
        let mut pending = None;
        let mut target = None;
        for i in (0..self.env.jumps.len()).rev() {
            let j = self.env.jumps[i];
            match j.kind {
                JumpKind::Label if j.label == label => {
                    let body = j.node - 1;
                    if k == Continue && !matches!(self.kind(body), While | Do | For | ForEach) {
                        pending = Some(E::NotLoopLabel)
                    }
                    target = Some(if k == Continue { body } else { j.node });
                }
                JumpKind::Loop if label == NONE => target = Some(j.node),
                JumpKind::Switch if label == NONE && k == Break => target = Some(j.node),
                JumpKind::SwitchExpr => pending = Some(if k == Break { E::BreakOutOfSwitch } else { E::ContinueOutOfSwitch }),
                _ => {}
            }
            if target.is_some() {
                break;
            }
        }
        let error = match target {
            Some(_) => pending,
            None if label != NONE => Some(E::UnknownLabel),
            None => pending.or(Some(if k == Break { E::BreakOutside } else { E::ContinueOutside })),
        };
        if let Some(t) = target {
            self.sym[n] = t as u32;
            if k == Continue {
                self.sym[t] = 1 // the loop needs a place to continue at
            }
        }
        if let Some(e) = error {
            self.error(e, t);
        }
    }
    fn local_var(&mut self, n: usize) {
        let (from, to) = self.open(n);
        let mut i = from;
        let mut flags = 0;
        while matches!(self.kind(self.kids[i]), Mods | Anno) {
            let c = self.kids[i];
            if self.kind(c) == Anno {
                self.todo("annotations", c);
            } else if self.modifiers(self.tok(c)) >> FINAL & 1 != 0 {
                flags = FIN
            }
            i += 1
        }
        let t = self.kids[i];
        let infer = self.kind(t) == TyName && self.word(self.tok(t)) == W_VAR;
        let ty = if infer { ERR } else { self.type_of(t) };
        for j in i + 1..to {
            let v = self.kids[j];
            let mut ty = ty;
            let mut init = None;
            if self.p.tree.size(v) > 1 {
                let (a, b) = self.open(v);
                if self.kind(self.kids[a]) == Dims {
                    ty = self.with_dims(ty, self.kids[a]);
                }
                if self.kind(self.kids[b - 1]) != Dims {
                    init = Some(v - 1);
                    flags |= HAS_INIT
                } else {
                    flags &= !HAS_INIT
                }
                self.done(a);
            } else {
                flags &= !HAS_INIT
            }
            let id = self.local(v, ty, flags | if infer { PENDING } else { 0 });
            if infer {
                let t = match init {
                    Some(e) if self.kind(e) != ArrayInit => self.expr(e),
                    _ => T_VOID,
                };
                let t = match t {
                    T_VOID | T_NULL => self.error(E::CannotInfer, self.tok(v)),
                    T_OTHER => self.todo("objects", v),
                    _ => t,
                };
                let l = &mut self.locals[id as usize];
                l.flags &= !PENDING;
                l.ty = t;
            } else if let Some(e) = init {
                self.assign(e, ty)
            }
            if let Some(e) = init
                && flags & FIN != 0
                && let Some(x) = self.value(e)
            {
                let l = &self.locals[id as usize];
                if plain(l.ty) {
                    let c = convert(x, l.ty);
                    self.locals[id as usize].cst = self.p.values.add(c) + 1
                }
            }
        }
        self.done(from);
    }

    /// A switch statement or expression.
    fn switch(&mut self, n: usize) {
        let statement = self.kind(n) == Switch;
        self.sym[n] = 0;
        let (from, to) = self.open(n);
        let mut sel = self.expr(self.kids[from]);
        // The parenthesis of the selector.
        let at = self.tok(n) + 1;
        if !matches!(sel, ERR | T_BYTE..=T_INT) {
            if matches!(sel, T_LONG..=T_BOOL) {
                self.error(E::Preview, at);
            } else {
                self.todo("switch on this type", n);
            }
            sel = ERR
        }
        self.jump(if statement { JumpKind::Switch } else { JumpKind::SwitchExpr }, NONE, n);
        let depth = self.env.scope.len();
        let mut seen: Vec<i32> = Vec::new();
        let mut default = false;
        if !statement && from + 2 == to {
            self.error(E::SwitchEmpty, self.tok(n));
        }
        for i in from + 2..to {
            let c = self.kids[i];
            let arrow = self.kind(c) == CaseArrow;
            let (a, b) = self.open(c);
            let mut j = a;
            while self.kind(self.kids[j]) != CaseMark {
                let l = self.kids[j];
                j += 1;
                match self.kind(l) {
                    CaseDefault => {
                        if default {
                            self.error(E::DuplicateDefault, self.tok(l));
                        }
                        default = true;
                    }
                    TypePat | RecPat | AnyPat | Guard | LitNull => _ = self.todo("patterns", l),
                    _ => self.case(l, sel, &mut seen),
                }
            }
            if arrow {
                let inner = self.env.scope.len();
                let s = self.kids[b - 1];
                if !statement && self.kind(s) == ExprStmt {
                    self.result(n, s - 1);
                }
                self.stmt(s);
                self.leave(inner);
            } else {
                self.stmts(j + 1, b)
            }
            self.done(a);
        }
        self.sym[n] |= default as u32;
        self.leave(depth);
        self.env.jumps.pop();
        self.done(from);
    }
    fn result(&mut self, switch: usize, value: usize) {
        self.yields.push((value, self.sym[switch] >> 1));
        self.sym[switch] = (self.yields.len() as u32) << 1;
    }
    /// The values a switch expression can end with, in order.
    fn results(&self, switch: usize) -> Vec<usize> {
        let mut all = Vec::new();
        let mut i = self.sym[switch] >> 1;
        while i != 0 {
            let (value, next) = self.yields[i as usize - 1];
            all.push(value);
            i = next;
        }
        all.reverse();
        all
    }
    /// Does a switch have a `default`?
    pub fn has_default(&self, switch: usize) -> bool {
        self.sym[switch] & 1 != 0
    }
    fn case(&mut self, l: usize, sel: Ty, seen: &mut Vec<i32>) {
        let t = self.expr(l);
        if t == ERR || sel == ERR {
            return;
        }
        if !self.fit(l, sel) {
            return;
        }
        match self.value(l) {
            Some(Value::Int(v)) => {
                // Sorted, so that thousands of cases stay fast.
                match seen.binary_search(&v) {
                    Ok(_) => {
                        // `javac` points at the word `case`.
                        let mut t = self.tok(l + 1 - self.p.tree.size(l));
                        while self.p.toks.kind(t) != CASE {
                            t -= 1
                        }
                        self.error(E::DuplicateCase, t);
                    }
                    Err(i) => seen.insert(i, v),
                }
            }
            _ => _ = self.error_at(E::ConstantNeeded, l),
        }
    }

    // ---- expressions ----

    /// Checks `n` as a value for a variable, result or condition of type `to`.
    fn assign(&mut self, n: usize, to: Ty) {
        if self.expr(n) != ERR && to != ERR {
            self.fit(n, to);
        }
    }
    /// Can the checked expression `n` be given to something of type `to`? Reports it if not. A switch
    /// expression, and a conditional that is not about numbers, hand the question to their parts.
    fn fit(&mut self, n: usize, to: Ty) -> bool {
        let t = self.ty[n];
        if t == ERR {
            return true;
        }
        match self.kind(n) {
            SwitchExpr => {
                let mut ok = true;
                for v in self.results(n) {
                    ok &= self.fit(v, to)
                }
                self.ty[n] = to;
                return ok;
            }
            Cond => {
                let (_, a, b) = self.arms(n);
                if !(primitive(self.ty[a]) && primitive(self.ty[b])) {
                    let ok = self.fit(a, to) & self.fit(b, to);
                    self.ty[n] = to;
                    return ok;
                }
            }
            _ => {}
        }
        if t == T_NULL && to == T_ARGS {
            self.todo("arrays", n);
            return true;
        }
        if widens(t, to) || matches!(self.value(n), Some(Value::Int(v)) if t <= T_INT && to < T_INT && fits(v, to)) {
            return true;
        }
        self.error_at(E::Incompatible, n);
        false
    }
    /// Does an argument fit a parameter? Constants are not narrowed here.
    fn accepts(&self, n: usize, to: Ty) -> bool {
        match self.kind(n) {
            SwitchExpr => self.results(n).iter().all(|v| self.accepts(*v, to)),
            _ => self.ty[n] == ERR || to == ERR || widens(self.ty[n], to),
        }
    }
    /// The condition, and the two values.
    pub fn arms(&self, n: usize) -> (usize, usize, usize) {
        let b = n - 1;
        let a = self.p.tree.before(b) - 1;
        (self.p.tree.before(a) - 1, a, b)
    }
    /// The common type of the parts of a conditional or switch expression.
    fn common(&self, parts: &[usize]) -> Ty {
        let ty = |n: &usize| self.ty[*n];
        let first = parts.first().map_or(ERR, ty);
        if parts.iter().any(|n| ty(n) == ERR) {
            return ERR;
        }
        if parts.iter().all(|n| ty(n) == first) {
            return first;
        }
        if parts.iter().all(|n| matches!(ty(n), T_STRING | T_NULL)) {
            return T_STRING;
        }
        if !parts.iter().all(|n| primitive(ty(n))) {
            return T_OTHER;
        }
        // A narrow type wins if every other part is an `int` constant that fits it. Two equal types only
        // count as the same if neither is a constant, as in `javac`.
        for p in parts {
            let t = ty(p);
            if t < T_INT
                && parts.iter().all(|q| {
                    q == p || ty(q) == t && self.cst[*p] == 0 && self.cst[*q] == 0 || ty(q) == T_INT && matches!(self.value(*q), Some(Value::Int(v)) if fits(v, t))
                })
            {
                return t;
            }
        }
        let wide = [T_BYTE, T_CHAR, T_SHORT, T_INT, T_LONG, T_FLOAT, T_DOUBLE];
        wide.into_iter().find(|w| parts.iter().all(|n| widens(ty(n), *w))).unwrap_or(T_OTHER)
    }

    fn expr(&mut self, n: usize) -> Ty {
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
            Name | NameLv => {
                let t = self.name(n);
                let s = self.sym[n];
                if s != NONE && t != ERR && k == Name {
                    self.cst[n] = self.var(s).cst
                }
                t
            }
            FieldGet => {
                let t = self.field_get(n);
                let s = self.sym[n];
                if s != NONE && s & FIELD != 0 {
                    self.cst[n] = self.var(s).cst
                }
                t
            }
            Call => self.call(n),
            Unary => {
                let a = self.operand(n - 1);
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
                } else if !numeric(t) {
                    self.error(E::UnaryOperator, self.tok(inner))
                } else if inner != n {
                    self.error_at(E::UnexpectedType, inner)
                } else {
                    t
                }
            }
            Assign => {
                let l = self.p.tree.before(n - 1);
                let t = self.variable(l);
                self.assign(n - 1, t);
                t
            }
            AssignOp => {
                let l = self.p.tree.before(n - 1);
                let t = self.variable(l);
                let r = self.expr(n - 1);
                if t == ERR || r == ERR {
                    t
                } else {
                    match operator(self.op(n), t, r) {
                        None => self.error(E::BinaryOperator, self.tok(n)),
                        Some((_, T_STRING)) if t == T_STRING => self.todo("joining strings", n),
                        Some((_, T_STRING)) => self.error_at(E::Incompatible, n - 1),
                        Some(_) => t,
                    }
                }
            }
            Cond => {
                let (c, a, b) = self.arms(n);
                self.assign(c, T_BOOL);
                let (x, y) = (self.expr(a), self.expr(b));
                if x == T_NULL && primitive(y) || y == T_NULL && primitive(x) {
                    self.todo("objects", n);
                }
                let t = self.common(&[a, b]);
                if let (Some(Value::Int(c)), Some(a), Some(b)) = (self.value(c), self.value(a), self.value(b))
                    && plain(t)
                {
                    self.set(n, convert(if c != 0 { a } else { b }, t))
                }
                t
            }
            SwitchExpr => {
                self.switch(n);
                let parts = self.results(n);
                let empty = self.p.tree.kind(n - 1) == SwitchMark;
                if parts.is_empty() && !empty {
                    self.error(E::SwitchNoResult, self.tok(n))
                } else {
                    self.common(&parts)
                }
            }
            Cast => {
                let to = self.type_of(self.p.tree.before(n - 1));
                let t = self.expr(n - 1);
                if t == ERR || to == ERR {
                    ERR
                } else if t == T_OTHER {
                    self.todo("objects", n)
                } else if t == to || numeric(t) && numeric(to) || t == T_NULL && !primitive(to) {
                    if let Some(v) = self.value(n - 1) {
                        self.set(n, convert(v, to))
                    }
                    to
                } else {
                    self.error_at(E::Incompatible, n - 1);
                    to
                }
            }
            New | AnonBody => self.todo("objects", n),
            NewArray | ArrayInit | Index => self.todo("arrays", n),
            Lambda | MethodRef | NewRef => self.todo("lambdas", n),
            This | Super => self.todo("objects", n),
            InstanceOf => self.todo("instanceof", n),
            _ => self.todo("this expression", n),
        };
        self.ty[n] = t;
        t
    }
    /// An operand must have a value.
    fn operand(&mut self, n: usize) -> Ty {
        match self.expr(n) {
            T_VOID => self.error_at(E::VoidHere, n),
            t => t,
        }
    }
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
            if a == T_OTHER || b == T_OTHER {
                return self.todo("objects", n);
            }
            let both = primitive(a) && primitive(b);
            if both && numeric(a) != numeric(b) || a.max(b) == T_ARGS && a.min(b) == T_STRING {
                return self.error(E::Incomparable, at);
            }
            if a == T_ARGS || b == T_ARGS {
                return self.todo("arrays", n);
            }
        }
        let Some((on, t)) = operator(op, a, b) else {
            return self.error(E::BinaryOperator, at);
        };
        let (x, y) = (self.value(l), self.value(r));
        if t == T_STRING {
            let (Some(x), Some(y)) = (x, y) else {
                return self.todo("joining strings", n);
            };
            let (mut s, mut u) = (Vec::new(), Vec::new());
            match x {
                // Nothing reads the constant of a left part again, so a long chain does not copy it each time.
                Value::Str(x) if self.kind(l) == Binary => s = core::mem::take(&mut self.p.values.strings[x as usize]),
                _ => text(x, a, &self.p.values, &mut s),
            }
            text(y, b, &self.p.values, &mut u);
            let units = utf16_len(&s) + utf16_len(&u);
            if units > 65534 || modified_len(&s) + modified_len(&u) > 65534 {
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

    // ---- names ----

    /// The variable a simple name stands for, or `None` if there is none. Errors about using it here are
    /// reported.
    fn lookup(&mut self, tok: usize, assigned: bool) -> Option<u32> {
        let name = self.word(tok);
        let l = self.local_of[name as usize];
        if l != NONE {
            return Some(l);
        }
        let f = self.visible(name);
        if f == NONE {
            return None;
        }
        let v = &self.fields[f as usize];
        let stat = v.flags & STAT != 0;
        let own = self.env.field == f + 1;
        if !stat && self.env.stat {
            self.error(E::NonStatic, tok);
        } else if self.env.init && v.class == self.env.class && !assigned && stat == self.env.stat && (own || v.tok > tok) {
            self.error(if own { E::SelfReference } else { E::ForwardReference }, tok);
        }
        Some(f | FIELD)
    }
    /// A constant field must know its value before it is used.
    fn use_field(&mut self, f: u32) -> Ty {
        let v = &self.fields[f as usize];
        if v.flags & FIN != 0 {
            self.initializer(f)
        }
        self.fields[f as usize].ty
    }
    fn name(&mut self, n: usize) -> Ty {
        let tok = self.tok(n);
        // `x = 1` may come before the declaration of `x`; `x += 1` may not.
        let assigned = self.kind(n) == NameLv && self.kind_after(n) == Assign;
        let Some(s) = self.lookup(tok, assigned) else {
            return self.error(E::CannotResolve, tok);
        };
        self.sym[n] = s;
        if s & FIELD != 0 {
            return self.use_field(s & !FIELD);
        }
        let l = &self.locals[s as usize];
        if l.flags & PENDING != 0 {
            return self.error(E::CannotInfer, l.tok);
        }
        l.ty
    }
    /// The kind of the assignment whose left side is the leaf `n`.
    fn kind_after(&self, n: usize) -> u8 {
        let assign = |i: usize| self.p.toks.kind(i) == ASSIGN;
        let mut t = self.tok(n) + 1;
        while self.p.toks.kind(t) == RPAREN {
            t += 1
        }
        if assign(t) { Assign } else { AssignOp }
    }
    /// The left side of an assignment, or the operand of `++`.
    fn variable(&mut self, n: usize) -> Ty {
        let t = self.expr(n);
        if t == ERR {
            return ERR;
        }
        let s = self.sym[n];
        let named = matches!(self.kind(n), Name | NameLv);
        if !named && self.kind(n) != FieldGet {
            return self.error_at(E::UnexpectedType, n);
        }
        if s & FIELD == 0 && !named {
            return self.error_at(E::AssignFinal, n); // args.length
        }
        let v = self.var(s);
        // A final variable without an initializer may be set once; flow analysis counts. A field only
        // counts by its simple name, in an initializer of its own class.
        let blank = v.flags & HAS_INIT == 0 && (s & FIELD == 0 || named && self.env.init && v.class == self.env.class && (v.flags & STAT != 0) == self.env.stat);
        if v.flags & FIN != 0 && !blank {
            self.error_at(E::AssignFinal, n);
        }
        t
    }
    /// What stands before the dot at token `dot`.
    fn site(&mut self, q: usize) -> Site {
        match self.kind(q) {
            Name => {
                let tok = self.tok(q);
                let w = self.word(tok);
                if self.local_of[w as usize] != NONE || self.visible(w) != NONE {
                    return match self.expr(q) {
                        ERR => Site::Wrong,
                        t => Site::Value(t),
                    };
                }
                let c = self.class_of[w as usize];
                let library = self.classes[self.env.class as usize].library;
                if library && let Some(c) = self.classes.iter().position(|c| c.library && c.name == w) {
                    return Site::Class(c as u32);
                }
                if c != NONE {
                    return Site::Class(c);
                }
                if w == self.words.system {
                    return Site::System;
                }
                if w == self.words.io {
                    return Site::Io;
                }
                if self.capital(w) || w == self.words.java {
                    self.todo("this class", q);
                } else {
                    self.error(E::CannotResolve, tok);
                }
                Site::Wrong
            }
            FieldGet => {
                let inner = q - 1;
                let w = self.word(self.tok(q));
                if self.kind(inner) == Name {
                    let first = self.word(self.tok(inner));
                    let known = self.local_of[first as usize] != NONE || self.visible(first) != NONE || self.class_of[first as usize] != NONE;
                    if !known && !self.capital(first) && first != self.words.java {
                        self.error(E::DoesNotExist, self.tok(q) - 1);
                        return Site::Wrong;
                    }
                    if !known && first == self.words.system && w == self.words.out {
                        return Site::Out;
                    }
                    return match self.expr(q) {
                        ERR => Site::Wrong,
                        t => Site::Value(t),
                    };
                }
                self.todo("this expression", q);
                Site::Wrong
            }
            _ => {
                self.todo("objects", q);
                Site::Wrong
            }
        }
    }
    fn field_get(&mut self, n: usize) -> Ty {
        let tok = self.tok(n);
        let w = self.word(tok);
        match self.site(n - 1) {
            Site::Wrong => ERR,
            Site::Value(T_ARGS) if w == self.words.length => {
                self.sym[n] = self.sym[n - 1];
                T_INT
            }
            Site::Value(t) if primitive(t) || t == T_VOID => self.error(E::CannotDeref, tok - 1),
            Site::Value(_) => self.error(E::CannotResolve, tok - 1),
            Site::Class(c) => {
                let f = self.find_field(c, w);
                if f == NONE {
                    return self.error(E::CannotResolve, tok - 1);
                }
                let flags = self.fields[f as usize].flags;
                if flags & PRIV != 0 && !self.together(c) {
                    return self.error(E::Access, tok - 1);
                }
                if flags & STAT == 0 {
                    self.error(E::NonStatic, tok - 1);
                }
                self.sym[n] = f | FIELD;
                self.use_field(f)
            }
            Site::System => {
                if matches!(self.p.names.get(w), b"in" | b"out" | b"err") {
                    self.todo("System.in, System.err and streams as values", n)
                } else {
                    self.error(E::CannotResolve, tok - 1)
                }
            }
            Site::Out | Site::Io => self.todo("this field", n),
        }
    }
    /// Private members are visible within one outermost class.
    fn together(&self, class: u32) -> bool {
        let top = |c: u32| match self.classes[c as usize].outer {
            NONE => c,
            o => o,
        };
        top(class) == top(self.env.class)
    }
    fn has_method(&self, class: u32, name: u32) -> bool {
        let mut m = self.method_of[name as usize];
        while m != NONE && self.methods[m as usize].class != class {
            m = self.methods[m as usize].next
        }
        m != NONE
    }
    fn call(&mut self, n: usize) -> Ty {
        let tok = self.tok(n);
        let args = n - 1;
        let (from, to) = self.open(args);
        let mut wrong = false;
        for i in from..to {
            wrong |= self.operand(self.kids[i]) == ERR
        }
        let t = self.resolve(n, tok, from, to, wrong);
        self.done(from);
        t
    }
    fn resolve(&mut self, n: usize, tok: usize, from: usize, to: usize, wrong: bool) -> Ty {
        let name = self.word(tok);
        let q = self.p.tree.before(n - 1);
        let alone = self.p.tree.size(n) == self.p.tree.size(n - 1) + 1;
        if self.p.toks.kind(tok) != IDENT {
            return self.todo("constructors", n);
        }
        if !alone && self.kind(q) == TyArgs {
            return self.todo("generic methods", n);
        }
        let mut class = self.env.class;
        let outer = self.classes[class as usize].outer;
        if alone && outer != NONE && !self.has_method(class, name) {
            class = outer
        }
        let mut at = tok;
        let printing = name == self.words.print || name == self.words.println;
        let mut objects = false;
        let mut via_io = false;
        let own = self.classes[class as usize].library;
        if !alone {
            at = tok - 1;
            class = match self.site(q) {
                Site::Wrong => return ERR,
                Site::Value(t) if primitive(t) || t == T_VOID => return self.error(E::CannotDeref, at),
                Site::Value(_) => return self.todo("methods of objects", n),
                Site::Class(c) => c,
                Site::System => return self.todo("this method", n),
                Site::Out => {
                    let known: [&[u8]; 14] = [
                        b"printf",
                        b"format",
                        b"append",
                        b"write",
                        b"writeBytes",
                        b"flush",
                        b"close",
                        b"checkError",
                        b"charset",
                        b"equals",
                        b"hashCode",
                        b"toString",
                        b"getClass",
                        b"wait",
                    ];
                    if !printing && known.contains(&self.p.names.get(name)) {
                        return self.todo("this method", n);
                    }
                    self.print
                }
                Site::Io => {
                    if self.p.names.get(name) == b"readln" {
                        return self.todo("this method", n);
                    }
                    objects = true;
                    via_io = true;
                    self.print
                }
            };
        }
        if via_io && printing {
            self.io[n] = true;
        }
        // Widening is the only conversion here, so the first of Java's three phases decides.
        let count = to - from;
        let mut named = 0;
        let mut best: Vec<u32> = Vec::new();
        let mut hidden = false;
        let mut m = self.method_of[name as usize];
        while m != NONE {
            let x = &self.methods[m as usize];
            let id = m;
            m = x.next;
            if x.class != class || class == self.print && !printing && !own {
                continue;
            }
            named += 1;
            let params = &self.params[x.params.0..x.params.1];
            if params.len() != count || !(0..count).all(|i| self.accepts(self.kids[from + i], params[i])) {
                continue;
            }
            if x.flags & PRIV != 0 && !self.together(class) {
                hidden = true;
                continue;
            }
            best.push(id);
        }
        if wrong {
            return ERR;
        }
        let println = name == self.words.println;
        if class == self.print && printing && !own {
            let one = count == 1 || count == 0 && println;
            if one && (from..to).any(|i| matches!(self.ty[self.kids[i]], T_NULL | T_ARGS | T_OTHER)) {
                return self.todo("printing objects", n);
            }
            if objects && !println {
                named = 1
            }
        }
        if best.is_empty() {
            let e = match named {
                _ if hidden => E::Access,
                0 => E::CannotResolveArgs,
                1 => E::CannotApply,
                _ => E::CannotApplyAny,
            };
            return self.error(e, at);
        }
        let params = |m: u32| {
            let p = self.methods[m as usize].params;
            &self.params[p.0..p.1]
        };
        let more = |a: u32, b: u32| params(a).iter().zip(params(b)).all(|(x, y)| widens(*x, *y));
        let Some(&m) = best.iter().find(|a| best.iter().all(|b| more(**a, *b))) else {
            return self.error(E::Ambiguous, at);
        };
        let x = &self.methods[m as usize];
        let (stat, ret, first) = (x.flags & STAT != 0, x.ret, x.params.0);
        if !stat && (self.env.stat || !alone) {
            self.error(E::NonStatic, at);
        }
        for i in 0..count {
            // A switch expression now learns its type.
            self.fit(self.kids[from + i], self.params[first + i]);
        }
        self.sym[n] = m;
        ret
    }
}
