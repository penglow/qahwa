//! Names, types and constants. The results are one type, one symbol and one constant per tree node.
//! Errors have the key, the place and, for the first one, the order of `javac`.
//!
//! This file has the data, the classes and the statements; `declare.rs` has the declarations, `resolve.rs`
//! names and calls, `expr.rs` the other expressions. Anything that is left out so far is reported through
//! `todo`, which is a different answer from "your program is wrong".
use crate::declare::Imports;
use crate::errors::Error as E;
use crate::flow;
use crate::fold::*;
use crate::generic::Generics;
use crate::lambda::Lambda;
use crate::literal::Value;
use crate::parse::place;
use crate::patterns::*;
use crate::refs::Ref;
use crate::source::Program;
use crate::stored::{STORED, Stored, Unread};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

pub const NONE: u32 = u32::MAX;
/// No tree node.
pub const NOWHERE: usize = usize::MAX;
/// In `sym`: the rest is the number of a field, not of a local variable.
pub const FIELD: u32 = 1 << 31;
/// The `sym` of the `length` of an array.
pub const LENGTH: u32 = NONE - 1;
/// The first class of the library.
pub const OBJECT: u32 = 0;
/// `Iterable` and `Iterator`, by their places in `lib/files`. Their first methods are the ones that a loop calls.
pub const ITERABLE: u32 = 13;
pub const ITERATOR: u32 = 14;

// Flags of classes, variables and methods.
pub const STAT: u16 = 1;
pub const FIN: u16 = 2;
pub const HAS_INIT: u16 = 4;
pub const PRIV: u16 = 8;
pub const PARAM: u16 = 16;
/// The type of a `var` is not known yet.
pub const PENDING: u16 = 32;
pub const PUB: u16 = 64;
pub const PROT: u16 = 128;
pub const ABS: u16 = 256;
pub const FACE: u16 = 512;
/// A `default` method.
pub const DEFAULTS: u16 = 1024;
/// The last parameter takes any number of arguments.
pub const VARIABLE: u16 = 2048;
/// A `native` method: written by the emitter, or not supported yet.
pub const LATER: u16 = 4096;
/// Of local variables: a class in the method uses it, and it gets a value more than once.
pub const HELD: u16 = 8192;
pub const CHANGED: u16 = 16384;
/// Of local variables: that of a `catch` for several types, and that of a resource.
pub const UNION: u16 = ABS;
pub const RESOURCE: u16 = FACE;
/// Of the variable of a pattern, until a statement gives it to those after it.
pub const BOUND: u16 = PRIV;
/// A variable of a pattern that the statements after its own can use.
pub const KEPT: u16 = PROT;
/// Of fields: a constant of an enum.
pub const CONSTANT: u16 = DEFAULTS;

// Sorts of classes.
pub const IS_ENUM: u8 = 1;
pub const IS_RECORD: u8 = 2;
pub const IS_SEALED: u8 = 4;
/// `non-sealed`
pub const IS_OPEN: u8 = 8;
/// An annotation interface.
pub const IS_ANNOT: u8 = 16;
/// An annotation element with a default value.
pub const HAS_DEFAULT: u16 = 1 << 15;
/// A class declared in a switch expression.
pub const IN_SWITCH: u8 = 32;
/// Its simple name is the whole one: the class of a lambda, and one declared in the value of a field.
pub const LONG_NAME: u8 = 64;

// Marks of nodes.
/// The value goes into a box, or comes out of one, where it is used.
pub const BOX: u8 = 8;
pub const UNBOX: u8 = 16;
/// Of calls: the last arguments go into a new array.
pub const SPREAD: u8 = 2;
/// Exactly this method, not one that overrides it.
pub const EXACT: u8 = 4;
/// A raw type was taken for one with arguments, so the result has none when they are known.
pub const RAW: u8 = 32;
/// For an invalid generic call, `need` holds the result class for diagnostics only.
pub const RECOVERED: u8 = 64;

/// What a type is; its number is the place in the table.
#[derive(Clone, Copy, PartialEq)]
pub enum Kind {
    Basic,
    /// A class without type arguments: raw if it has parameters.
    Class(u32),
    Array(Ty),
    /// A class with type arguments, which start at this place in a list.
    Of(u32, u32),
    /// An argument that stands for many: `ANY`, `EXTENDS` or `SUPER`, and its bound.
    Wild(u8, Ty),
    Var(u32),
    /// Several types at once, with a class that has the members of all.
    Mix(u32),
}
pub struct Class {
    /// Those of its header and members, until it is checked.
    pub errors: Vec<(E, u32)>,
    /// `NONE` for a class without a declaration around its methods.
    pub name: u32,
    /// The name of its package, or `NONE`.
    pub package: u32,
    /// Its name in the source.
    pub tok: usize,
    pub node: usize,
    pub file: usize,
    /// The declarations in it.
    pub body: Vec<usize>,
    /// Range in `members`.
    pub members: (usize, usize),
    pub flags: u16,
    /// What else the class is: `ENUM` and so on.
    pub sort: u8,
    pub library: bool,
    /// The class of a file without a class around its methods.
    pub implicit: bool,
    /// The class around this one.
    pub outer: u32,
    pub ty: Ty,
    pub sup: u32,
    pub interfaces: Vec<u32>,
    /// Of a sealed class: the classes that may extend it.
    pub permits: Vec<u32>,
    /// The variables of its own type parameters, then those of the classes around it, and how many are its own.
    pub params: Vec<u32>,
    pub own: usize,
    /// The superclass and the interfaces as types.
    pub direct: Vec<Ty>,
    /// The type of each class in `above`, if some of them are generic.
    pub supers: Vec<Ty>,
    /// `supers` waits until something asks for it, because a program uses few classes of the library.
    pub unset: bool,
    /// Does it have a generic class above it twice, with different arguments?
    pub torn: bool,
    /// The number of steps on the longest way up to `Object`.
    pub rank: u32,
    /// Whether the supertypes are being read (1) or known (2).
    pub state: u8,
    pub checked: bool,
    /// Where it is declared. The `code` is 0 for a member, and `NONE` after the block of a class in a method.
    pub place: Level,
    /// The type parameters of the methods around it, up to the next class.
    pub vars: Vec<u32>,
    /// Tells classes in methods with one name apart, from 1 on. 0 for others.
    pub number: u32,
    /// The fields that its objects have although nobody wrote them: `OUTER`, `ABOVE` or a local variable, and the field.
    pub hidden: Vec<(u32, u32)>,
    /// Was it made for `new C<>(...) { ... }`?
    pub diamond: bool,
    /// The next class with the same name.
    pub next: u32,
    /// The first field and method of a class of the library. Classes made later have the highest numbers, because
    /// `read_owner` searches here.
    pub firsts: (u32, u32),
    /// Set until something asks for its members.
    pub unread: Option<Unread>,
    /// Of an annotation interface: targets, retention, Documented, Inherited, and kind.
    pub anno: u32,
    /// Of a repeatable annotation interface: its containing annotation interface, or `NONE`.
    pub container: u32,
}
impl Default for Class {
    fn default() -> Class {
        Class {
            errors: Vec::new(),
            name: NONE,
            package: NONE,
            tok: 0,
            node: NOWHERE,
            file: 0,
            body: Vec::new(),
            members: (0, 0),
            flags: 0,
            sort: 0,
            rank: 0,
            library: false,
            implicit: false,
            outer: NONE,
            ty: ERR,
            sup: NONE,
            interfaces: Vec::new(),
            permits: Vec::new(),
            params: Vec::new(),
            own: 0,
            direct: Vec::new(),
            torn: false,
            supers: Vec::new(),
            unset: false,
            state: 0,
            checked: false,
            place: Level::default(),
            vars: Vec::new(),
            number: 0,
            hidden: Vec::new(),
            diamond: false,
            next: NONE,
            firsts: (NONE, NONE),
            unread: None,
            anno: 0,
            container: NONE,
        }
    }
}
/// The hidden field with the object of the class around.
pub const OUTER: u32 = NONE;
/// In an anonymous class: that object for its superclass, if the program names it.
pub const ABOVE: u32 = NONE - 1;
/// In an enum and the classes of its constants: the three fields of `Enum`. They have their values before any code runs.
pub const NAME: u32 = NONE - 2;
pub const DECLARING: u32 = NONE - 3;
pub const ORDINAL: u32 = NONE - 4;
/// How the code being checked sees one of the classes around it.
#[derive(Clone, Copy, Default)]
pub struct Level {
    pub class: u32,
    /// The number of the method or initializer that the code is in, or 0.
    pub code: u32,
    /// Is there no object of the class?
    pub stat: bool,
    /// Can the local variables of that method not be used, because something static is in between?
    pub cut: bool,
    /// Has the object not been set up yet?
    pub early: bool,
    /// Is it an initializer?
    pub init: bool,
    /// The block that the code is in.
    pub block: u32,
}
#[derive(Clone, Copy)]
pub enum Member {
    Field(u32),
    /// A block, static or not, by its node.
    Init(usize, bool),
    Method(u32),
    /// A class inside this one.
    Class(u32),
}
#[derive(Default)]
pub struct Method {
    pub class: u32,
    /// `<init>` for a constructor.
    pub name: u32,
    /// The declaration; the class for a constructor that is not written down, or `NOWHERE`.
    pub node: usize,
    pub body: Option<usize>,
    /// Range in `params`.
    pub params: (usize, usize),
    pub ret: Ty,
    /// The types after `throws`.
    pub throws: Vec<Ty>,
    /// Its parameters and result with their generics, once `params` and `ret` are without them.
    pub full: Option<((usize, usize), Ty)>,
    /// Its type parameters.
    pub vars: Vec<u32>,
    pub flags: u16,
    /// The `@Override`.
    pub over: Option<usize>,
    /// In a constructor: its `this(...)` or `super(...)`.
    pub call: Option<usize>,
    /// In a constructor without one: the constructor of the superclass that runs first.
    pub sup: Option<u32>,
    pub checked: bool,
    pub next: u32,
}
pub struct Var {
    pub name: u32,
    pub tok: usize,
    pub ty: Ty,
    pub flags: u16,
    /// The `VarDecl` or `Param`.
    pub node: usize,
    pub cst: u32,
    /// The class of a field, or that of the code with the variable.
    pub class: u32,
    /// The method or initializer with the variable: see `Level`.
    pub code: u32,
    /// The lambda with the variable, like `Env::lambda`.
    pub lambda: u32,
    /// Its place in the sets of flow analysis, while that runs.
    pub slot: u32,
    pub busy: bool,
    /// The next field with the same name, or the variable that this one hides.
    pub next: u32,
}
impl Default for Var {
    fn default() -> Var {
        Var {
            name: NONE,
            tok: 0,
            ty: ERR,
            flags: 0,
            node: NOWHERE,
            cst: 0,
            class: NONE,
            code: 0,
            lambda: 0,
            slot: NONE,
            busy: false,
            next: NONE,
        }
    }
}

#[derive(Clone, Copy, PartialEq)]
pub enum JumpKind {
    Label,
    Loop,
    Switch,
    SwitchExpr,
    /// The start of a lambda: no jump leaves it.
    Lambda,
}
#[derive(Clone, Copy)]
pub struct Jump {
    kind: JumpKind,
    label: u32,
    node: usize,
}

/// Where the code being checked stands.
#[derive(Default, Clone)]
pub struct Env {
    pub class: u32,
    /// The number of the method or initializer.
    pub code: u32,
    pub file: usize,
    pub stat: bool,
    /// Inside an initializer, where fields declared later may not be read.
    pub init: bool,
    /// The field whose initializer this is, plus 1.
    pub field: u32,
    /// The result type of the method, or `None` in an initializer.
    pub ret: Option<Ty>,
    /// In the types after `extends` and `implements`.
    pub header: bool,
    /// In a constructor.
    pub ctor: bool,
    /// The name of a compact constructor's record, or 0.
    pub compact: usize,
    /// In a constructor up to the end of its `this(...)` or `super(...)`: there is no object yet.
    pub early: bool,
    /// That call.
    pub call: Option<usize>,
    /// The statement of the constructor's body that is being checked.
    pub top: usize,
    pub jumps: Vec<Jump>,
    /// The variables that can be used here, and the classes in the method, with `FIELD`.
    pub scope: Vec<u32>,
    /// Where the innermost part of `scope` starts.
    pub floor: usize,
    /// The type parameters of the method, or of the class whose header this is.
    pub vars: Vec<u32>,
    /// The innermost block.
    pub block: u32,
    /// The class in a method whose header this is, or 0.
    pub local: u32,
    /// The number of the innermost lambda around the code, plus 1, or 0. Then `ret` is what its results must be.
    pub lambda: u32,
    /// Is a result of that lambda which does not fit an error of the call around?
    pub quiet: bool,
}

macro_rules! words {
    ($($name:ident $text:literal)*) => {
        pub struct Words { $(pub $name: u32),* }
        impl Words {
            fn new(p: &mut Program) -> Words { Words { $($name: p.names.id($text)),* } }
        }
    };
}
words! {
    main "main" length "length" init "<init>" lang "java.lang" qahwa "qahwa" clone "clone" get_class "getClass" empty ""
}

/// In which order `javac` reports the errors inside the arguments of a call. It depends on the methods with that name.
#[derive(Clone, Copy)]
pub enum Order {
    Same,
    /// From the last argument to the first: for one method without type parameters that has another number of them.
    Back,
    /// First the arguments without a value: if a method has as many parameters.
    VoidsFirst,
    /// Same number of parameters, but no candidate accepts the arguments.
    NoFit,
}

pub struct Checker<'p, 'a> {
    pub p: &'p mut Program<'a>,
    pub ty: Vec<Ty>,
    /// What a value is given to, or `ERR` if its own type is all that matters; see `lower.rs`.
    pub need: Vec<Ty>,
    pub sym: Vec<u32>,
    /// Marks of nodes.
    pub marks: Vec<u8>,
    /// The number of the constant in `Values`, plus 1.
    pub cst: Vec<u32>,
    /// Nodes that stand for a class in front of a dot, in their order, for messages about null.
    pub sites: Vec<(usize, u32)>,
    pub types: Vec<Kind>,
    /// The type of an array of each type, once there is one.
    pub arrays: Vec<Ty>,
    pub g: Generics,
    /// The expression or type being checked, for an error about too many questions.
    pub here: usize,
    /// `String[]`
    pub strings: Ty,
    pub classes: Vec<Class>,
    /// For each class: itself, its superclasses, then all its interfaces.
    pub above: Vec<Vec<u32>>,
    pub members: Vec<Member>,
    pub methods: Vec<Method>,
    pub params: Vec<Ty>,
    pub fields: Vec<Var>,
    pub locals: Vec<Var>,
    /// A value that a switch expression can end with, and the previous one of the same switch, plus 1.
    /// `sym` of a switch holds the last one times 2, and 1 if there is a `default`.
    yields: Vec<(usize, u32)>,
    pub unsupported: Option<(&'static str, u32)>,
    /// The first use of type arguments or parameters. The checker knows them, the code for them comes with step 5.
    pub generic_at: Option<u32>,
    /// The class that `java` would start.
    pub main: Option<u32>,
    /// The class of the library that stands for a raw array of characters.
    pub chars: u32,
    /// `Throwable`, and the class of the library that stands for what the host knows about a stack.
    pub throwable: u32,
    pub enumeration: u32,
    pub record: u32,
    pub trace: u32,
    /// The number of the first file of the library.
    pub library: usize,
    pub stored: Stored,
    /// Do the members of a class lose their type arguments when they are read?
    pub erasing: bool,
    pub imports: Vec<Imports>,
    pub env: Env,
    /// How many methods and initializers have a number.
    codes: u32,
    /// The constructor whose body is being written out: it has what goes to the hidden fields as parameters, too.
    pub making: u32,
    /// Is this a lambda inside a constructor? It takes the object around from the parameter, too.
    pub starting: bool,
    /// Those variables of methods around its class that the lambda being written out has as its own.
    pub inside: Vec<u32>,
    /// Names and calls that mean something of a class around the one with the code, and that class.
    pub levels: Vec<(usize, u32)>,
    /// Errors that `javac` only finds when it writes out a program without others.
    pub lowered: Vec<(E, u32)>,
    /// How many classes are having their members entered, one because of the other.
    pub entering: u32,
    /// The annotations that had errors meanwhile, with their places.
    pub late_notes: Vec<(usize, u32, bool, Env)>,
    /// The names that stand for a local variable of a method around the class.
    pub held: Vec<usize>,
    /// The variables that a `try` closes although it does not declare them.
    pub closed: Vec<usize>,
    /// What the calls and `new` can throw whose method says it with a type parameter, in the order of the nodes.
    pub thrown: Vec<(usize, Vec<Ty>)>,
    /// Those `new C<>(...) { ... }` whose type arguments are not known yet, with their place if it is in a lambda.
    pub pending: Vec<(usize, Option<Env>)>,
    pub lambdas: Vec<Lambda>,
    pub refs: Vec<Ref>,
    /// The call whose arguments get their types, or `NOWHERE`.
    pub asking: usize,
    /// The calls with a lambda whose result does not fit, and their errors.
    pub misfits: Vec<(E, usize)>,
    /// What some lambdas are for, which are read next.
    pub targets: Vec<(usize, Ty)>,
    /// The anonymous classes that `javac` numbers last of those in the arguments that were just checked.
    pub postponed: Vec<usize>,
    /// The order for the errors in the arguments of the call that was just looked up.
    pub order: Order,
    /// How many constants wait for each other.
    waiting: u32,
    /// How many class headers, or names and calls joined by dots, are being read inside each other.
    pub deep: u32,
    /// Classes whose header is read: during the outermost `header`, and those whose members are next, last first.
    pub fresh: Vec<u32>,
    pub unread: Vec<u32>,
    /// Does `used` have what the members of this class name?
    pub noted: Vec<bool>,
    /// Classes in the types of members of checked classes, which `javac` checks before the next one of the file:
    /// the last list first.
    used: Vec<Vec<u32>>,
    pub words: Words,
    /// The annotations of the declaration being read.
    pub notes: Vec<usize>,
    /// Its type parameters, or `NOWHERE`.
    pub typed: usize,
    /// The left side of the assignment being checked, if it is `=`.
    pub written: usize,
    /// Errors about the class being checked that come after all others in it.
    pub late: Vec<(E, u32)>,
    // The first class, method, field and current local with a name, by name id.
    pub class_of: Vec<u32>,
    pub method_of: Vec<u32>,
    pub field_of: Vec<u32>,
    pub local_of: Vec<u32>,
    pub kids: Vec<usize>,
    pub spine: Vec<usize>,
    /// The variables of patterns that have a value after the last expression: if it is false, and if it is true.
    pub binds: [Vec<u32>; 2],
    /// The same after the last statement.
    after: Vec<u32>,
    /// The conditionals that declare a name twice.
    pub doubles: Vec<usize>,
    /// Has the program patterns?
    pub patterns: bool,
    /// Assignments inside guards, reported after the other flow errors.
    pub guard_errors: Vec<usize>,
}

pub fn is_binary(k: u8) -> bool {
    matches!(k, Binary | BinShr | BinUshr | BinGe | And | Or)
}
/// The strength of an access: private, package, protected or public.
pub fn access_rank(f: u16) -> u8 {
    match f & (PUB | PROT | PRIV) {
        PUB => 3,
        PROT => 2,
        PRIV => 0,
        _ => 1,
    }
}
pub fn plain(t: Ty) -> bool {
    primitive(t) || t == T_STRING
}

impl<'p, 'a> Checker<'p, 'a> {
    /// Checks the whole program. The library is stored, or for the build of the compiler itself it is the files from
    /// `library` on. Its methods wait for `method`.
    pub fn new(p: &'p mut Program<'a>, library: usize) -> Self {
        let words = Words::new(p);
        let (nodes, names, files) = (p.tree.len(), p.names.len(), p.units.len());
        let stored = p.data.all;
        let mut c = Checker {
            p,
            ty: alloc::vec![ERR; nodes],
            need: alloc::vec![ERR; nodes],
            sym: alloc::vec![NONE; nodes],
            marks: alloc::vec![0; nodes],
            sites: Vec::new(),
            cst: alloc::vec![0; nodes],
            types: alloc::vec![Kind::Basic; T_OBJECT as usize],
            arrays: alloc::vec![0; T_OBJECT as usize],
            g: Generics::new(),
            here: 0,
            strings: ERR,
            classes: Vec::new(),
            above: Vec::new(),
            members: Vec::new(),
            methods: Vec::new(),
            params: Vec::new(),
            fields: Vec::new(),
            locals: Vec::new(),
            yields: Vec::new(),
            unsupported: None,
            generic_at: None,
            main: None,
            chars: NONE,
            throwable: NONE,
            enumeration: NONE,
            record: NONE,
            trace: NONE,
            library,
            stored: Stored::default(),
            erasing: false,
            imports: (0..files).map(|_| Imports::default()).collect(),
            env: Env::default(),
            codes: 0,
            making: NONE,
            starting: false,
            inside: Vec::new(),
            levels: Vec::new(),
            lowered: Vec::new(),
            entering: 0,
            late_notes: Vec::new(),
            held: Vec::new(),
            closed: Vec::new(),
            thrown: Vec::new(),
            pending: Vec::new(),
            lambdas: Vec::new(),
            refs: Vec::new(),
            asking: NOWHERE,
            misfits: Vec::new(),
            targets: Vec::new(),
            postponed: Vec::new(),
            order: Order::Same,
            waiting: 0,
            deep: 0,
            fresh: Vec::new(),
            unread: Vec::new(),
            noted: Vec::new(),
            used: Vec::new(),
            words,
            notes: Vec::new(),
            typed: NOWHERE,
            written: NOWHERE,
            late: Vec::new(),
            class_of: alloc::vec![NONE; names],
            method_of: alloc::vec![NONE; names],
            field_of: alloc::vec![NONE; names],
            local_of: alloc::vec![NONE; names],
            kids: Vec::new(),
            spine: Vec::new(),
            binds: Default::default(),
            after: Vec::new(),
            doubles: Vec::new(),
            patterns: false,
            guard_errors: Vec::new(),
        };
        // The library goes first, so that its classes have the first numbers.
        if library == files {
            c.read_library(stored);
            c.enumeration = c.library_class(c.words.lang, "Enum");
            c.record = c.library_class(c.words.lang, "Record");
            for class in 0..c.classes.len() as u32 {
                if c.is_enum(class) {
                    c.hide_enum(class)
                }
            }
        }
        for f in (library..files).chain(0..library) {
            c.unit(f);
        }
        c.notes_init();
        c.strings = c.array(T_STRING, 0);
        c.chars = c.library("Chars");
        c.trace = c.library("Trace");
        c.throwable = c.library_class(c.words.lang, "Throwable");
        c.enumeration = c.library_class(c.words.lang, "Enum");
        c.record = c.library_class(c.words.lang, "Record");
        for f in (library..files).chain(0..library) {
            c.read_imports(f);
            for class in 0..c.classes.len() as u32 {
                if c.classes[class as usize].file == f {
                    c.header(class);
                    // Without errors the order does not matter, and the stored form wants this one.
                    if c.classes[class as usize].library {
                        c.members(class)
                    }
                    c.read_members();
                    c.late_imports(f);
                }
            }
        }
        c.noted = alloc::vec![false; c.classes.len()];
        c.check_late_notes();
        for class in 0..c.classes.len() as u32 {
            let x = &c.classes[class as usize];
            if !x.library && x.outer == NONE {
                c.class_and_faces(class, true);
                while let Some(used) = c.used.pop() {
                    for class in used {
                        c.class_and_faces(class, false)
                    }
                }
                if c.p.errors.is_empty() && c.unsupported.is_none() {
                    flow::class(&mut c, class)
                }
            }
        }
        if c.p.errors.is_empty() && !c.lowered.is_empty() {
            let mut late = core::mem::take(&mut c.lowered);
            let dead = c.dead_places();
            late.retain(|e| !dead.contains(&e.1));
            late.into_iter().for_each(|(e, at)| c.error_at_pos(e, at))
        }
        c
    }

    /// The places in code that can never run because of a constant condition. `javac` drops it before it finds the
    /// errors in `lowered`, but it keeps the classes inside.
    fn dead_places(&self) -> Vec<u32> {
        let mut all = Vec::new();
        for n in 0..self.p.tree.len() {
            let known = |c: usize| if let Some(Value::Int(v)) = self.value(c) { Some(v != 0) } else { None };
            let dead = match self.kind(n) {
                If => {
                    let mut kids = Vec::new();
                    self.p.tree.children(n, &mut kids);
                    known(kids[0]).and_then(|yes| if yes { kids.get(4).copied() } else { Some(kids[2]) })
                }
                Cond => {
                    let (c, a, b) = self.arms(n);
                    known(c).map(|yes| if yes { b } else { a })
                }
                And | Or => known(self.left(n)).filter(|yes| *yes == (self.kind(n) == Or)).map(|_| n - 1),
                _ => None,
            };
            let Some(top) = dead else { continue };
            let mut k = top + 1;
            let first = k - self.p.tree.size(top);
            while k > first {
                k -= 1;
                if self.kind(k) == Body {
                    k = k + 1 - self.p.tree.size(k)
                } else {
                    all.push(self.pos(self.tok(k)))
                }
            }
        }
        all
    }

    // ---- helpers ----

    #[inline(never)]
    pub fn kind(&self, n: usize) -> u8 {
        self.p.tree.kind(n)
    }
    #[inline(never)]
    pub fn tok(&self, n: usize) -> usize {
        self.p.tree.tok(n)
    }
    pub fn pos(&self, tok: usize) -> u32 {
        self.p.toks.pos(tok)
    }
    /// The name at a token.
    pub fn word(&self, tok: usize) -> u32 {
        self.p.toks.val(tok)
    }
    /// Makes room in the tables by name for a name that is not in the source.
    pub fn grow(&mut self, name: u32) {
        for t in [&mut self.class_of, &mut self.method_of, &mut self.field_of, &mut self.local_of] {
            if t.len() <= name as usize {
                t.resize(name as usize + 1, NONE)
            }
        }
    }
    /// The children of `n`. The caller gives the list back to `done`, so that no call allocates.
    pub fn open(&mut self, n: usize) -> (usize, usize) {
        let from = self.kids.len();
        self.p.tree.children(n, &mut self.kids);
        (from, self.kids.len())
    }
    pub fn done(&mut self, from: usize) {
        self.kids.truncate(from)
    }
    /// `javac` reports one error per place, and at most 100.
    pub fn error(&mut self, e: E, tok: usize) -> Ty {
        self.error_at_pos(e, self.pos(tok));
        ERR
    }
    pub fn error_at(&mut self, e: E, n: usize) -> Ty {
        let tok = place(&self.p.tree, n);
        self.error(e, tok)
    }
    /// The same, but at the parenthesis around the value if there is one.
    pub fn error_before(&mut self, e: E, n: usize) {
        match self.p.tree.open_paren(n) {
            Some(tok) => _ = self.error(e, tok),
            None => _ = self.error_at(e, n),
        }
    }
    pub fn error_at_pos(&mut self, e: E, at: u32) {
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
    pub fn gate(&mut self, n: usize) {
        let at = self.pos(self.tok(n));
        self.generic_at.get_or_insert(at);
    }
    pub fn value(&self, n: usize) -> Option<Value> {
        self.constant(self.cst[n])
    }
    pub fn constant(&self, c: u32) -> Option<Value> {
        if c == 0 { None } else { self.p.values.v.get(c as usize - 1).copied() }
    }
    pub fn set(&mut self, n: usize, v: Value) {
        self.cst[n] = self.p.values.add(v) + 1
    }
    /// A class of the library's own part by name.
    pub fn library(&mut self, name: &str) -> u32 {
        self.library_class(self.words.qahwa, name)
    }
    pub fn library_class(&mut self, package: u32, name: &str) -> u32 {
        let id = self.p.names.id(name);
        let mut c = self.class_of.get(id as usize).copied().unwrap_or(NONE);
        let mut found = NONE;
        while c != NONE {
            let x = &self.classes[c as usize];
            if x.library && x.package == package {
                found = c
            }
            c = x.next
        }
        found
    }
    /// Is this the type of a checked exception?
    pub fn checked(&mut self, t: Ty) -> bool {
        let lang = self.words.lang;
        // Of an open one nobody knows; and to ask would say something about it.
        t > T_NULL
            && !self.is_open(t)
            && ["RuntimeException", "Error"].iter().all(|n| {
                let class = self.library_class(lang, n);
                !self.assignable(t, self.classes[class as usize].ty)
            })
    }
    /// Can a value of this type be thrown?
    pub fn throwable(&mut self, t: Ty) -> bool {
        t == T_NULL || self.assignable(t, self.classes[self.throwable as usize].ty)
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
    /// The level of the code being checked.
    pub fn here(&self) -> Level {
        let e = &self.env;
        Level {
            class: e.class,
            code: e.code,
            stat: e.stat,
            cut: false,
            early: e.early,
            init: e.init,
            block: e.block,
        }
    }
    /// The next one: how code at the level `l` sees the class around.
    pub fn outward(&self, l: Level) -> Level {
        let x = &self.classes[l.class as usize];
        let cut = l.stat || x.flags & STAT != 0;
        Level {
            class: x.outer,
            code: x.place.code,
            stat: cut || x.place.stat,
            cut,
            early: x.place.early,
            init: x.place.init,
            block: x.place.block,
        }
    }
    /// Have the objects of this class one of the class around?
    pub fn inner(&self, class: u32) -> bool {
        let x = &self.classes[class as usize];
        x.outer != NONE && x.flags & STAT == 0 && !x.place.stat
    }
    /// Is this a class in a method?
    pub fn in_method(&self, class: u32) -> bool {
        self.classes[class as usize].place.code != 0
    }
    /// Is it inside a method, perhaps with classes between them? An initializer only counts if not `method`.
    pub fn below_code(&self, mut class: u32, method: bool) -> bool {
        while class != NONE {
            let place = &self.classes[class as usize].place;
            if place.code != 0 && !(method && place.init) {
                return true;
            }
            class = self.classes[class as usize].outer
        }
        false
    }
    /// The nodes below `root` and itself, without those of the classes inside.
    pub fn code_in(&self, root: usize) -> Vec<usize> {
        self.nodes_in(root, false)
    }
    /// The same without the bodies of lambdas, which are code of their own.
    pub fn code_of(&self, root: usize) -> Vec<usize> {
        self.nodes_in(root, true)
    }
    fn nodes_in(&self, root: usize, own: bool) -> Vec<usize> {
        let mut all = Vec::with_capacity(self.p.tree.size(root));
        let (mut n, end) = (root + 1, root + 1 - self.p.tree.size(root));
        while n > end {
            n -= 1;
            let k = self.kind(n);
            if matches!(k, LocalClass | Body) || own && k == Assert {
                n = n + 1 - self.p.tree.size(n)
            } else {
                all.push(n);
                if own && k == Lambda {
                    n = n + 1 - self.p.tree.size(n)
                }
            }
        }
        all.reverse();
        all
    }
    /// The arguments of a call or a `new`.
    pub fn args_of(&self, n: usize) -> usize {
        if self.kind(n - 1) == Body { self.p.tree.before(n - 1) } else { n - 1 }
    }
    /// Where javac points for the constructor call of an enum constant.
    pub fn constant_init_tok(&self, n: usize) -> usize {
        let args = self.args_of(n);
        if self.kind(self.p.tree.before(args)) != TyOwn {
            return self.tok(n);
        }
        let at = self.tok(args);
        if self.kind(n - 1) == Body {
            if self.p.toks.kind(at) == LPAREN { at } else { self.tok(n - 1) }
        } else if self.p.tree.size(args) > 1 {
            at
        } else {
            self.tok(n)
        }
    }
    /// The object in front of `.new`. A `new` of the stored library has only its arguments.
    pub fn outer_object(&self, n: usize) -> Option<usize> {
        let q = self.p.tree.before_all(n);
        (!matches!(self.kind(q), TyOwn | TyName | TyQual | TyArgs | TyPrim | TyVoid | TyArray | TyInter | Args | Anno)).then_some(q)
    }
    /// Notes that `n` means something of the class around the code.
    pub fn at_level(&mut self, n: usize, class: u32) {
        if class != self.env.class {
            let i = self.levels.partition_point(|l| l.0 < n);
            if self.levels.get(i).is_none_or(|l| l.0 != n) {
                self.levels.insert(i, (n, class))
            }
        }
    }
    /// That class, if `n` was noted.
    pub fn level(&self, n: usize) -> Option<u32> {
        self.levels.binary_search_by_key(&n, |l| l.0).ok().map(|i| self.levels[i].1)
    }
    /// The class whose object is the outer one of a new `class`, seen from the code of the class `from`: the first
    /// that is the one around it, or below that. `javac` wants the one around it itself if a method is around both.
    pub fn holder(&self, class: u32, from: u32) -> u32 {
        self.holder_like(class, from, self.below_code(class, false))
    }
    pub fn holder_like(&self, class: u32, mut from: u32, exact: bool) -> u32 {
        let outer = self.classes[class as usize].outer;
        while from != NONE && from != outer && (exact || !self.above[from as usize].contains(&outer)) {
            from = self.classes[from as usize].outer
        }
        from
    }
    /// The hidden field of a class for `OUTER`, `ABOVE` or a variable.
    pub fn hidden_field(&self, class: u32, what: u32) -> Option<u32> {
        self.classes[class as usize].hidden.iter().find(|h| h.0 == what).map(|h| h.1)
    }
    /// Gives the objects of a class a hidden field.
    pub fn hide_in(&mut self, class: u32, what: u32, ty: Ty) {
        if self.hidden_field(class, what).is_none() {
            let f = self.fields.len() as u32;
            self.fields.push(Var {
                ty,
                class,
                flags: FIN,
                ..Var::default()
            });
            self.classes[class as usize].hidden.push((what, f))
        }
    }
    /// The objects of an enum, and of the classes of its constants, get their name, number and enum when they are made.
    pub fn hide_enum(&mut self, class: u32) {
        let x = &self.classes[self.enumeration as usize];
        let f = if x.unread.is_some() { x.firsts.0 } else { self.firsts(self.enumeration).0 };
        self.classes[class as usize].hidden.extend([(NAME, f), (ORDINAL, f + 1), (DECLARING, f + 2)])
    }
    pub fn is_enum(&self, class: u32) -> bool {
        self.classes.get(class as usize).is_some_and(|c| c.sort & IS_ENUM != 0)
    }
    pub fn is_record(&self, class: u32) -> bool {
        self.classes.get(class as usize).is_some_and(|c| c.sort & IS_RECORD != 0)
    }
    /// The code at the level `l` uses the local variable `v` of a method around. The outermost class between them
    /// keeps a copy, which the others reach through it.
    pub fn keep_var(&mut self, v: u32, mut l: Level) {
        let mut inside = NONE;
        while l.class != NONE && l.code != self.locals[v as usize].code {
            inside = l.class;
            l = self.outward(l)
        }
        if inside != NONE && l.class != NONE && self.locals[v as usize].cst == 0 {
            self.locals[v as usize].flags |= HELD;
            self.hide_in(inside, v, self.locals[v as usize].ty)
        }
    }
    /// The same for all variables that a new object of `class` needs.
    pub fn keep_vars(&mut self, class: u32, l: Level) {
        for (what, _) in self.classes[class as usize].hidden.clone() {
            if what < ORDINAL {
                self.keep_var(what, l)
            }
        }
    }
    /// The left operand of a binary expression. The right one is the node before `n`.
    pub fn left(&self, n: usize) -> usize {
        let l = self.p.tree.before(n - 1);
        if matches!(self.kind(l), AndMark | OrMark) { l - 1 } else { l }
    }
    /// What a `for (x : values)` goes over.
    pub fn each_values(&self, n: usize) -> usize {
        self.p.tree.before(n - 1) - 1
    }
    /// The methods that a loop over the `Iterable` of the type `t` calls, each with the class it is called on.
    pub fn loop_calls(&self, t: Ty) -> [(u32, u32); 3] {
        let next = self.firsts(ITERATOR).1;
        let on = self.class_type(t).unwrap_or(ITERABLE);
        [(self.firsts(ITERABLE).1, on), (next, ITERATOR), (next + 1, ITERATOR)]
    }
    /// The range in `members` of a class. `read` has to come first.
    pub fn range(&self, class: u32) -> (usize, usize) {
        let x = &self.classes[class as usize];
        debug_assert!(
            x.unread.is_none(),
            "members of {} before they are read",
            core::str::from_utf8(self.p.names.get(x.name)).unwrap_or("")
        );
        x.members
    }
    /// The first field and method that belong to a class, or 0.
    pub fn firsts(&self, class: u32) -> (u32, u32) {
        let (from, to) = self.range(class);
        let of = |f: fn(&Member) -> Option<u32>| self.members[from..to].iter().find_map(f).unwrap_or(0);
        (
            of(|m| if let Member::Field(f) = m { Some(*f) } else { None }),
            of(|m| if let Member::Method(m) = m { Some(*m) } else { None }),
        )
    }
    /// The types of a method's parameters.
    pub fn types_of(&self, m: u32) -> &[Ty] {
        let p = self.methods[m as usize].params;
        &self.params[p.0..p.1]
    }

    // ---- classes and bodies ----

    /// Checks a class, then the interfaces above it, and notes the classes that its members name. With `inner`,
    /// also those that the members of its inner classes name.
    fn class_and_faces(&mut self, class: u32, inner: bool) {
        self.class(class);
        let mut parts = Vec::new();
        self.parts(class, inner, &mut parts);
        for &c in &parts {
            for i in self.classes[c as usize].interfaces.clone() {
                self.class_and_faces(i, false)
            }
        }
        let mut types = Vec::new();
        for c in parts {
            let x = &self.classes[c as usize];
            let bounds = |vars: &[u32]| vars.iter().map(|v| self.g.vars[*v as usize].upper).collect::<Vec<Ty>>();
            types.extend(bounds(&x.params[..x.own]));
            types.extend(&x.direct);
            for i in x.members.0..x.members.1 {
                match self.members[i] {
                    Member::Field(f) => types.push(self.fields[f as usize].ty),
                    Member::Method(m) => {
                        let x = &self.methods[m as usize];
                        let (params, ret) = x.full.unwrap_or((x.params, x.ret));
                        types.extend(bounds(&x.vars));
                        types.extend(&self.params[params.0..params.1]);
                        types.push(ret)
                    }
                    _ => {}
                }
            }
        }
        // Each type, then its arguments.
        let mut used = Vec::new();
        types.reverse();
        while let Some(t) = types.pop() {
            match self.types[t as usize] {
                Kind::Class(c) => used.push(c),
                Kind::Of(c, _) => {
                    used.push(c);
                    types.extend(self.args(t).iter().rev())
                }
                Kind::Array(of) | Kind::Wild(_, of) => types.push(of),
                Kind::Mix(c) => types.extend(self.classes[c as usize].direct.iter().rev()),
                _ => {}
            }
        }
        self.used.push(used)
    }
    /// The class, its superclass and the class around it, without those that were noted before.
    fn parts(&mut self, class: u32, inner: bool, to: &mut Vec<u32>) {
        let x = &self.classes[class as usize];
        let (sup, outer, members) = (x.sup, x.outer, x.members);
        if !x.library && !core::mem::replace(&mut self.noted[class as usize], true) {
            to.push(class);
            for c in [sup, outer] {
                if c != NONE {
                    self.parts(c, false, to)
                }
            }
        }
        for i in members.0..if inner { members.1 } else { members.0 } {
            if let Member::Class(c) = self.members[i] {
                self.parts(c, true, to)
            }
        }
    }
    /// Checks a class, after its superclass and the class around it.
    pub fn class(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        if x.checked || x.library {
            return;
        }
        let around = [x.sup, x.outer];
        self.waited(class);
        self.local_sealed(class, around[0]);
        for c in around {
            if c != NONE && !self.classes[c as usize].checked {
                self.class(c)
            }
        }
        if core::mem::replace(&mut self.classes[class as usize].checked, true) {
            return;
        }
        let sup = self.classes[class as usize].sup;
        if sup != NONE {
            let inside = Level { class, ..Level::default() };
            self.keep_vars(sup, inside)
        }
        let late = core::mem::take(&mut self.late);
        self.class_notes(class);
        self.annotation_cycles(class);
        if !self.classes[class as usize].implicit {
            self.torn_params(self.classes[class as usize].node);
            self.validate_parts(self.classes[class as usize].node, &[TypeParams, Extends, Implements])
        }
        self.sealed(class);
        let before = self.p.errors.len();
        self.owes(class);
        let whole = self.p.errors.len() == before;
        if self.above[class as usize].contains(&self.throwable) && !self.classes[class as usize].params.is_empty() {
            let node = self.classes[class as usize].node;
            let above = if self.kind(node) == Body {
                Some(self.p.tree.before(self.args_of(node + 1)))
            } else {
                let mut parts = Vec::new();
                self.p.tree.children(node, &mut parts);
                parts.into_iter().find(|n| self.kind(*n) == Extends).map(|n| n - 1)
            };
            if let Some(n) = above {
                self.error(E::GenericThrowable, self.type_place(n));
            }
        }
        let members = self.classes[class as usize].members;
        // A constructor that nobody wrote is the last member here, but the first for `javac`.
        if let Some(&Member::Method(m)) = self.members[members.0..members.1].last()
            && self.methods[m as usize].name == self.words.init
            && matches!(self.methods[m as usize].node, node if node == NOWHERE || self.kind(node) != Ctor)
        {
            self.method(m)
        }
        for i in members.0..members.1 {
            match self.members[i] {
                Member::Field(f) => {
                    // The type stands before the first name. The fields of an enum that nobody wrote have none.
                    let v = &self.fields[f as usize];
                    if v.flags & CONSTANT == 0 && v.tok != 0 {
                        self.validate(self.p.tree.before(v.node))
                    }
                    self.initializer(f)
                }
                Member::Init(n, stat) => {
                    let code = self.new_code();
                    self.env = Env {
                        class,
                        code,
                        file: self.classes[class as usize].file,
                        stat,
                        init: true,
                        ..Env::default()
                    };
                    self.stmt(n - 1);
                }
                Member::Method(m) => self.method(m),
                Member::Class(c) => self.class(c),
            }
        }
        if whole {
            self.promised(class)
        }
        let late = core::mem::replace(&mut self.late, late);
        late.into_iter().for_each(|(e, at)| self.error_at_pos(e, at));
        self.endless(class);
        if self.classes[class as usize].implicit && self.main_of(class) == NONE {
            self.error(E::NoMain, self.classes[class as usize].tok);
        }
    }
    /// Reports constructors that call each other in a circle.
    fn endless(&mut self, class: u32) {
        let (from, to) = self.classes[class as usize].members;
        // A constructor whose circle was reported counts as finished.
        let mut done = Vec::new();
        for i in from..to {
            let Member::Method(first) = self.members[i] else { continue };
            let (mut m, mut path) = (first, Vec::new());
            while !done.contains(&m) {
                if path.contains(&m) {
                    // At the first call of the constructor that comes round again.
                    let call = (from..to).find_map(|i| match self.members[i] {
                        Member::Method(o) => self.methods[o as usize].call.filter(|n| self.calls_this(*n) == Some(m)),
                        _ => None,
                    });
                    if let Some(n) = call {
                        self.error(E::EndlessConstructor, self.tok(n));
                    }
                    break;
                }
                path.push(m);
                match self.methods[m as usize].call.and_then(|n| self.calls_this(n)) {
                    Some(next) => m = next,
                    None => break,
                }
            }
            done.extend(path);
        }
    }
    /// The constructor that `this(...)` calls.
    fn calls_this(&self, n: usize) -> Option<u32> {
        (self.p.toks.kind(self.tok(n)) == THIS && self.sym[n] != NONE).then(|| self.sym[n])
    }
    /// Checks the initializer of a field, once. It may be needed early, for the value of a constant.
    pub fn initializer(&mut self, f: u32) {
        let v = &mut self.fields[f as usize];
        if v.flags & HAS_INIT == 0 || v.busy {
            return;
        }
        v.busy = true;
        if v.node & STORED != 0 {
            self.unpack_field(f);
            return self.keep_constant(f);
        }
        let (node, ty) = (v.node, v.ty);
        let code = self.new_code();
        let v = &self.fields[f as usize];
        let env = Env {
            class: v.class,
            code,
            file: self.classes[v.class as usize].file,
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
        self.first_value(node - 1, ty);
        self.keep_constant(f);
        self.env = env;
        self.waiting -= 1;
    }
    /// Is this field a constant? Then every use has its value.
    fn keep_constant(&mut self, f: u32) {
        let v = &self.fields[f as usize];
        let ty = v.ty;
        if v.flags & FIN != 0
            && plain(ty)
            && let Some(x) = self.value(v.node - 1)
        {
            self.fields[f as usize].cst = self.p.values.add(convert(x, ty)) + 1
        }
    }
    /// The value a variable is declared with, which can be `{ ... }`.
    pub fn first_value(&mut self, n: usize, ty: Ty) {
        if self.kind(n) == ArrayInit {
            self.array_values(n, ty);
            self.made_array(ty, n)
        } else {
            self.assign(n, ty)
        }
    }
    /// Checks all code, also that of the library, which is otherwise only checked when it is used.
    pub fn all_code(&mut self) {
        for c in 0..self.classes.len() as u32 {
            self.read(c)
        }
        for m in 0..self.methods.len() as u32 {
            self.method(m)
        }
        for f in 0..self.fields.len() as u32 {
            self.initializer(f)
        }
    }
    pub fn method(&mut self, m: u32) {
        let x = &mut self.methods[m as usize];
        if core::mem::replace(&mut x.checked, true) {
            return;
        }
        if x.node != NOWHERE && x.node & STORED != 0 {
            return self.unpack_method(m);
        }
        let (class, node, body, ret, flags, params) = (x.class, x.node, x.body, x.ret, x.flags, x.params);
        let ctor = x.name == self.words.init;
        let compact = if node != NOWHERE && self.kind(node) == CompactCtor { self.tok(node) } else { 0 };
        let code = self.new_code();
        self.env = Env {
            class,
            code,
            file: self.classes[class as usize].file,
            stat: flags & STAT != 0,
            ret: Some(ret),
            ctor,
            compact,
            vars: self.methods[m as usize].vars.clone(),
            ..Env::default()
        };
        if ctor && body.is_none() && node != NOWHERE && self.kind(node) == Ctor {
            self.error(E::MissingBody, self.tok(node));
            return;
        }
        let written = !self.classes[class as usize].library && node != NOWHERE && matches!(self.kind(node), Method | AnnoMethod | Ctor | CompactCtor);
        if written {
            self.annotation_element(m);
            self.torn_params(node);
        }
        if written {
            let (from, to) = self.open(node);
            let list = (from..to).map(|i| self.kids[i]).find(|c| self.kind(*c) == Params);
            self.done(from);
            list.into_iter().for_each(|l| self.void_params(l))
        }
        if !ctor {
            if written && self.is_accessor(m) {
                let x = &self.methods[m as usize];
                let (aflags, empty, throws, ret, name) = (x.flags, x.vars.is_empty(), x.throws.is_empty(), x.ret, x.name);
                let mut cty = ERR;
                for f in self.components(class) {
                    let v = &self.fields[f as usize];
                    if v.name == name {
                        cty = v.ty
                    }
                }
                if aflags & PUB == 0 || aflags & STAT != 0 || !empty || !throws || ret != cty {
                    self.error(E::InvalidAccessor, self.tok(node));
                }
            }
            self.clashes(m);
            if (self.is_enum(class) || self.is_enum(self.classes[class as usize].sup))
                && params.1 == params.0
                && self.p.names.get(self.methods[m as usize].name) == b"finalize"
            {
                self.error(E::EnumNoFinalize, self.tok(node));
            } else {
                self.overrides(m)
            }
        }
        if written && !self.is_annotation(class) {
            // `@SafeVarargs` promises something about a method that takes any number and that no other can replace.
            let safe = self.library_class(self.words.lang, "SafeVarargs");
            if (flags & VARIABLE == 0 || !ctor && flags & (STAT | FIN | PRIV) == 0) && self.has_note(node, safe).is_some() {
                self.error(E::SafeVarargsHere, self.tok(node));
            }
        }
        if written {
            self.validate_parts(node, &[Params, TypeParams, TyArgs, TyArray, TyQual]);
            for (n, t) in self.throws_of(node).into_iter().zip(self.methods[m as usize].throws.clone()) {
                if t != ERR && !self.throwable(t) {
                    self.error(E::Incompatible, self.type_place(n));
                }
            }
        }
        if !ctor {
            if !self.classes[class as usize].library {
                let tok = self.tok(node);
                match body {
                    None if flags & (ABS | LATER) == 0 => _ = self.error(E::MissingBody, tok),
                    Some(b) if self.has(class, FACE) && flags & ABS != 0 => _ = self.error(E::InterfaceBody, self.tok(b)),
                    Some(_) if flags & ABS != 0 => _ = self.error(E::AbstractBody, tok),
                    Some(_) if flags & LATER != 0 => _ = self.error(E::NativeBody, tok),
                    _ => {}
                }
            }
        }
        let Some(body) = body else {
            if ctor {
                let at = self.classes[class as usize].tok;
                self.first_constructor(m, at - usize::from(!self.classes[class as usize].implicit));
            }
            return;
        };
        let (from, to) = self.open(node);
        let mut pi = params.0;
        let mut i = from;
        while i < to {
            let list = self.kids[i];
            if self.kind(list) == Params {
                let (a, b) = self.open(list);
                let mut j = a;
                while j < b {
                    let p = self.kids[j];
                    if self.kind(p) != Receiver {
                        let ty = self.params.get(pi).copied().unwrap_or(ERR);
                        pi += 1;
                        let mut fin = false;
                        if self.p.tree.size(p) > 1 {
                            let (f, t) = self.open(p);
                            let mut q = f;
                            while q < t {
                                let c = self.kids[q];
                                if self.kind(c) == Mods && self.modifiers(self.tok(c)) >> FINAL & 1 != 0 {
                                    fin = true;
                                }
                                q += 1;
                            }
                            self.done(f);
                        }
                        self.local(p, ty, PARAM | if fin { FIN } else { 0 });
                    }
                    j += 1;
                }
                self.done(a);
            }
            i += 1;
        }
        self.done(from);
        if ctor {
            self.constructor(m, body)
        } else {
            self.stmt(body)
        }
        self.leave(0);
        let mut bytes = 0usize;
        for i in self.code_of(body) {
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
    /// The types after `throws` in the declaration `node` of a method.
    pub fn throws_of(&mut self, node: usize) -> Vec<usize> {
        let mut all = Vec::new();
        let (from, to) = self.open(node);
        for i in from..to {
            if self.kind(self.kids[i]) == Throws {
                self.p.tree.children(self.kids[i], &mut all)
            }
        }
        self.done(from);
        all
    }
    /// Does this declaration have a child of this kind?
    pub fn child_of(&mut self, n: usize, kind: u8) -> Option<usize> {
        let (from, to) = self.open(n);
        let found = (from..to).map(|i| self.kids[i]).find(|c| self.kind(*c) == kind);
        self.done(from);
        found
    }
    /// The rules for constructors of a record: which are canonical, and what each must do.
    fn record_ctor(&mut self, m: u32) {
        let x = &self.methods[m as usize];
        let (class, node, flags, params) = (x.class, x.node, x.flags, x.params);
        let (vars, throws) = (x.vars.is_empty(), x.throws.is_empty());
        let call = x.call;
        let tok = self.tok(node);
        let compact = self.kind(node) == CompactCtor;
        let fields = self.components(class);
        let n = params.1 - params.0;
        let mut canonical = compact || n == fields.len();
        if canonical && !compact {
            for i in 0..n {
                if self.erased(self.params[params.0 + i]) != self.erased(self.fields[fields[i] as usize].ty) {
                    canonical = false;
                    break;
                }
            }
        }
        if !canonical {
            if !call.is_some_and(|c| self.p.toks.kind(self.tok(c)) == THIS) {
                self.error(E::NonCanonical, tok);
            }
            return;
        }
        if access_rank(flags) < access_rank(self.classes[class as usize].flags) || !vars {
            self.error(E::InvalidCanonical, tok);
            return;
        }
        if compact {
            if !throws || call.is_some() {
                let at = if !throws { self.child_of(node, Throws).map_or(tok, |t| self.tok(t)) } else { tok };
                self.error(E::InvalidCanonical, at);
            }
            return;
        }
        if call.is_some() {
            self.error(E::InvalidCanonical, tok);
            return;
        }
        let mut names = true;
        if let Some(p) = self.child_of(node, Params) {
            let (a, b) = self.open(p);
            let pc = b - a;
            names = n == pc;
            for i in 0..n.min(pc) {
                let pn = self.kids[a + i];
                let f = fields[i] as usize;
                if self.params[params.0 + i] != self.fields[f].ty {
                    self.error(E::InvalidCanonical, self.tok(pn));
                }
                if self.word(self.tok(pn)) != self.fields[f].name {
                    names = false;
                }
            }
            if (flags & VARIABLE != 0) != (self.classes[class as usize].flags & VARIABLE != 0) {
                self.error(E::InvalidCanonical, self.tok(self.kids[b - 1]));
            }
            self.done(a);
        }
        if !names || !throws {
            self.error(E::InvalidCanonical, tok);
        }
    }
    /// The body of a constructor. Its `this(...)` or `super(...)` can only be one of the statements.
    fn constructor(&mut self, m: u32, body: usize) {
        let (from, to) = self.open(body);
        for i in from..to {
            let n = self.kids[i];
            if self.kind(n) == ExprStmt && self.is_constructor_call(n - 1) {
                self.env.call = Some(n - 1);
                self.env.early = true;
                break;
            }
        }
        self.methods[m as usize].call = self.env.call;
        if self.is_record(self.methods[m as usize].class) {
            self.record_ctor(m);
        }
        if self.env.call.is_none() && !self.code_in(body).into_iter().any(|n| self.is_constructor_call(n)) {
            self.first_constructor(m, self.tok(body));
        }
        for i in from..to {
            let n = self.kids[i];
            self.env.top = n;
            self.stmt(n);
            self.keep_after();
            if n > 0 && self.env.call == Some(n - 1) {
                self.env.early = false
            }
        }
        self.done(from);
    }
    pub fn is_constructor_call(&self, n: usize) -> bool {
        self.kind(n) == Call && matches!(self.p.toks.kind(self.tok(n)), THIS | SUPER)
    }
    /// Finds the constructor of the superclass that runs when none is named.
    fn first_constructor(&mut self, m: u32, tok: usize) {
        let class = self.methods[m as usize].class;
        let sup = self.classes[class as usize].sup;
        if sup != NONE && !self.has(class, FACE) && !self.is_enum(class) {
            self.outer_above(tok);
            let on = self.this_type(class);
            let on = self.super_type(on, sup);
            self.g.start = self.mark();
            let found = self.find_constructor(on, &[], tok, NOWHERE, &Default::default()).map(|s| s.m);
            self.undo(self.g.start);
            self.methods[m as usize].sup = found
        }
    }
    /// Declares a local variable or parameter.
    pub fn local(&mut self, node: usize, ty: Ty, flags: u16) -> u32 {
        let id = self.new_local(node, ty, flags);
        let (name, tok) = (self.locals[id as usize].name, self.tok(node));
        let before = self.local_of[name as usize];
        if self.p.toks.kind(tok) != IDENT {
            // `_` names nothing.
        } else if before != NONE && self.locals[before as usize].code == self.env.code {
            self.twice(tok);
        } else {
            self.enter_scope(id)
        }
        id
    }
    fn enter_scope(&mut self, id: u32) {
        let v = &mut self.locals[id as usize];
        v.next = core::mem::replace(&mut self.local_of[v.name as usize], id);
        self.env.scope.push(id);
    }
    /// Declares the variable of the pattern `n`. Where it can be used is up to the code around it.
    pub fn bind(&mut self, n: usize, ty: Ty, flags: u16, owner: u32) {
        let tok = self.tok(n);
        if self.p.toks.kind(tok) != IDENT {
            return;
        }
        let id = self.new_local(n, ty, flags | HAS_INIT | BOUND);
        let before = self.local_of[self.locals[id as usize].name as usize];
        if before != NONE && self.locals[before as usize].code == self.env.code {
            if owner == NONE && self.locals[before as usize].flags & BOUND != 0 && self.env.scope[self.env.floor..].contains(&before) {
                self.error(E::BindingExists, tok);
            } else {
                self.twice(tok)
            }
        } else if let Some(&v) = self.binds[1].iter().rev().find(|v| self.locals[**v as usize].name == self.locals[id as usize].name) {
            // `javac` compares the variables of one record pattern when it is done with the parts, and those of the
            // patterns around it before.
            let first = self.locals[v as usize].node;
            let inside = owner != NONE && first + self.p.tree.size(owner as usize) > owner as usize;
            self.error(if inside { E::BindingExists } else { E::AlreadyDefined }, tok);
        }
        self.binds[1].push(id);
        self.patterns = true
    }
    /// Does something where these variables of patterns can be used.
    pub fn with<R>(&mut self, vars: &[u32], act: impl FnOnce(&mut Self) -> R) -> R {
        let depth = self.env.scope.len();
        let floor = core::mem::replace(&mut self.env.floor, depth);
        vars.iter().for_each(|v| self.enter_scope(*v));
        let r = act(self);
        self.leave(depth);
        self.env.floor = floor;
        r
    }
    /// Do all these variables of patterns have different names?
    pub fn no_double(&self, a: &[u32], b: &[u32]) -> bool {
        let name = |v: &u32| self.locals[*v as usize].name;
        !a.iter().any(|v| b.iter().any(|w| name(v) == name(w)))
    }
    /// Checks a condition and returns the variables that have a value if it is false, and if it is true.
    fn condition(&mut self, n: usize) -> [Vec<u32>; 2] {
        self.assign(n, T_BOOL);
        core::mem::take(&mut self.binds)
    }
    fn new_local(&mut self, node: usize, ty: Ty, flags: u16) -> u32 {
        let tok = self.tok(node);
        let id = self.locals.len() as u32;
        let name = self.word(tok);
        self.locals.push(Var {
            name,
            tok,
            ty,
            flags,
            node,
            class: self.env.class,
            code: self.env.code,
            lambda: self.env.lambda,
            ..Var::default()
        });
        self.sym[node] = id;
        id
    }
    pub fn leave(&mut self, depth: usize) {
        while self.env.scope.len() > depth {
            match self.env.scope.pop() {
                Some(c) if c & FIELD != 0 => self.classes[(c & !FIELD) as usize].place.code = NONE,
                Some(l) => self.local_of[self.locals[l as usize].name as usize] = self.locals[l as usize].next,
                None => {}
            }
        }
    }

    /// Reports a second variable or class with the same name in a method.
    pub fn twice(&mut self, tok: usize) {
        let block = self.env.init && (self.env.field == 0 || self.env.stat && self.env.lambda != 0);
        self.error(if block { E::DefinedInBlock } else { E::AlreadyDefined }, tok);
    }
    fn new_code(&mut self) -> u32 {
        self.codes += 1;
        self.codes
    }
    /// Checks a class in a method as if nothing were around it.
    pub fn nested(&mut self, check: impl FnOnce(&mut Self)) {
        let env = core::mem::take(&mut self.env);
        let (deep, start, written) = (core::mem::take(&mut self.deep), self.g.start, self.written);
        check(self);
        (self.env, self.deep, self.g.start, self.written) = (env, deep, start, written);
    }
    fn local_class(&mut self, n: usize) {
        let place = self.here();
        self.sym[n] = NONE;
        self.enter(n, self.env.file, place);
        let class = self.sym[n];
        if class == NONE {
            return;
        }
        if self.in_switch_expr() {
            self.classes[class as usize].sort |= IN_SWITCH;
        }
        if self.env.field != 0 && self.env.lambda == 0 {
            self.classes[class as usize].sort |= LONG_NAME;
        }
        self.env.scope.push(class | FIELD);
        self.nested(|c| {
            c.header(class);
            c.read_members();
            c.inner_headers(class);
            c.class(class)
        })
    }
    /// Reports the errors of the header and members of a class.
    pub fn waited(&mut self, class: u32) {
        let errors = core::mem::take(&mut self.classes[class as usize].errors);
        errors.into_iter().for_each(|(e, at)| self.error_at_pos(e, at))
    }
    /// Reads the headers and members of the classes inside one in a method. `javac` does this when it checks them or
    /// first needs them, so their errors wait until then.
    pub fn inner_headers(&mut self, class: u32) {
        for n in self.classes[class as usize].body.clone() {
            if matches!(self.kind(n), Class | Interface | Enum | Record) && self.sym[n] != NONE {
                let (inner, before) = (self.sym[n], self.p.errors.len());
                self.header(inner);
                self.read_members();
                self.inner_headers(inner);
                let late = self.p.errors.split_off(before);
                self.classes[inner as usize].errors.extend(late)
            }
        }
    }

    // ---- statements ----

    /// Checks both parts of an assert statement. Assertions are off, so it leaves no pattern variables.
    fn assert_stmt(&mut self, n: usize) {
        let (cond, value) = if self.p.tree.size(n) == self.p.tree.size(n - 1) + 1 {
            (n - 1, None)
        } else {
            (self.p.tree.before(n - 1), Some(n - 1))
        };
        self.assign(cond, T_BOOL);
        if let Some(v) = value {
            if self.known(v) == T_VOID {
                self.error_before(E::VoidHere, v);
            }
        }
        self.binds = Default::default();
    }
    /// Checks `synchronized (e) { ... }`: `e` must be a reference, and the block is a block.
    fn sync_stmt(&mut self, n: usize) {
        let block = n - 1;
        let t = self.known(self.p.tree.before(block));
        if t != ERR {
            if t == T_VOID {
                self.error(E::StartOfType, self.tok(n));
            } else if primitive(t) || t == T_NULL {
                self.error(E::TypeNeeded, self.tok(n));
            }
        }
        self.stmt(block);
        self.binds = Default::default();
    }
    fn stmts(&mut self, from: usize, to: usize) {
        for i in from..to {
            self.stmt(self.kids[i]);
            self.keep_after()
        }
    }
    /// The variables of patterns that the last statement leaves can be used in the rest of the block.
    fn keep_after(&mut self) {
        for v in core::mem::take(&mut self.after) {
            self.locals[v as usize].flags &= !BOUND;
            self.enter_scope(v)
        }
    }
    pub fn stmt(&mut self, n: usize) {
        let k = self.kind(n);
        // Only what the statement itself leaves counts, not what one inside it does.
        let after = self.statement(n, k);
        for v in &after {
            self.locals[*v as usize].flags |= KEPT
        }
        self.after = after
    }
    /// Checks a statement and returns the variables of patterns that those after it can use.
    fn statement(&mut self, n: usize, k: u8) -> Vec<u32> {
        match k {
            Empty | BlockMark => {}
            ExprStmt => _ = self.known(n - 1),
            Assert => self.assert_stmt(n),
            Sync => self.sync_stmt(n),
            Block => {
                let depth = self.env.scope.len();
                let (from, to) = self.open(n);
                let block = self.new_code();
                let around = core::mem::replace(&mut self.env.block, block);
                let floor = core::mem::replace(&mut self.env.floor, depth);
                self.stmts(from, to);
                (self.env.block, self.env.floor) = (around, floor);
                self.done(from);
                self.leave(depth);
            }
            LocalVar => self.local_var(n),
            If => {
                let mut n = n;
                let (depth, floor) = (self.env.scope.len(), self.env.floor);
                // The variables of each condition, and the statements after it.
                let mut parts = Vec::new();
                loop {
                    let (from, to) = self.open(n);
                    let (cond, then, other) = (self.kids[from], self.kids[from + 2], self.kids[to - 1]);
                    self.done(from);
                    let [no, yes] = self.condition(cond);
                    self.with(&yes, |c| c.stmt(then));
                    self.env.floor = self.env.scope.len();
                    no.iter().for_each(|v| self.enter_scope(*v));
                    let more = to - from == 5;
                    parts.push((no, yes, then, (more && self.kind(other) != If).then_some(other)));
                    if !more {
                        break;
                    }
                    if self.kind(other) != If {
                        self.stmt(other);
                        break;
                    }
                    n = other;
                }
                self.leave(depth);
                self.env.floor = floor;
                // Behind an `else` this only decides which places the JVM would use.
                if parts.iter().any(|p| !(p.0.is_empty() && p.1.is_empty())) {
                    let mut after = Vec::new();
                    let mut other_ends = true;
                    while let Some((no, yes, then, other)) = parts.pop() {
                        let other = other.map_or(other_ends, |n| flow::completes(self, n));
                        let ends = flow::completes(self, then);
                        after = match (ends, other) {
                            (false, true) => no,
                            (true, false) => yes,
                            _ => Vec::new(),
                        };
                        for v in &after {
                            self.locals[*v as usize].flags |= KEPT
                        }
                        other_ends = ends || other
                    }
                    return after;
                }
            }
            While | Do => {
                let (from, _) = self.open(n);
                let (a, b) = (self.kids[from + 1], self.kids[from + 3]);
                self.done(from);
                self.jump(JumpKind::Loop, NONE, n);
                let [no, _] = if k == While {
                    let [no, yes] = self.condition(a);
                    self.with(&yes, |c| c.stmt(b));
                    [no, yes]
                } else {
                    self.stmt(a);
                    self.condition(b)
                };
                self.env.jumps.pop();
                return self.unless_left(no, n, if k == While { b } else { a });
            }
            For => {
                let depth = self.env.scope.len();
                let floor = core::mem::replace(&mut self.env.floor, depth);
                let (from, to) = self.open(n);
                let mark = (from..to).find(|i| self.kind(self.kids[*i]) == LoopMark).unwrap_or(from);
                for i in from..mark {
                    if self.kind(self.kids[i]) != ForNone {
                        self.stmt(self.kids[i])
                    }
                }
                let cond = self.kids[mark + 1];
                let [no, yes] = if self.kind(cond) != ForNone { self.condition(cond) } else { Default::default() };
                self.jump(JumpKind::Loop, NONE, n);
                let (update, body) = (self.kids[mark + 3], self.kids[to - 1]);
                self.with(&yes, |c| {
                    let (a, b) = c.open(update);
                    c.stmts(a, b);
                    c.done(a);
                    c.stmt(body)
                });
                self.env.jumps.pop();
                self.done(from);
                self.leave(depth);
                self.env.floor = floor;
                return self.unless_left(no, n, body);
            }
            Label => {
                let name = self.word(self.tok(n));
                if self.env.jumps.iter().any(|j| j.kind == JumpKind::Label && j.label == name) {
                    self.error(E::LabelInUse, self.tok(n));
                }
                self.jump(JumpKind::Label, name, n);
                self.stmt(n - 1);
                self.env.jumps.pop();
                let after = core::mem::take(&mut self.after);
                return self.unless_left(after, n, n - 1);
            }
            Switch => self.switch(n),
            Break | Continue => self.leave_to(n, k),
            Yield => {
                if let Some(j) = self.jumps().iter().rev().find(|j| j.kind == JumpKind::SwitchExpr) {
                    let target = j.node;
                    self.sym[n] = target as u32;
                    self.result(target, n - 1);
                } else {
                    let t = self.tok(n) + 1;
                    let paren = self.p.toks.kind(t) == LPAREN && self.p.toks.kind(self.word(t) as usize + 1) == SEMI;
                    let inside = self.env.init && self.env.field == 0 && self.classes[self.env.class as usize].sort & IN_SWITCH != 0;
                    let e = if inside {
                        E::UnknownLabel
                    } else if paren {
                        E::YieldParen
                    } else {
                        E::YieldOutside
                    };
                    self.error(e, self.tok(n));
                }
                self.expr(n - 1);
            }
            Return | ReturnVoid => {
                let inside = self.jumps().iter().any(|j| j.kind == JumpKind::SwitchExpr);
                if self.env.lambda != 0 && !inside {
                    self.lambda_result(if k == Return { n - 1 } else { n });
                    return Vec::new();
                }
                if self.env.compact != 0 && self.env.lambda == 0 {
                    _ = self.error(E::InvalidCanonical, self.env.compact);
                }
                if self.env.early {
                    self.error(E::EarlyReturn, self.tok(n));
                }
                match self.env.ret {
                    None => _ = self.error(E::ReturnOutside, self.tok(n)),
                    Some(_) if inside => {
                        self.error(E::ReturnOutOfSwitch, self.tok(n));
                        if k == Return {
                            self.known(n - 1);
                        }
                    }
                    Some(T_VOID) if k == Return => {
                        self.error_before(E::Incompatible, n - 1);
                        self.known(n - 1);
                    }
                    Some(ret) if k == Return => self.assign(n - 1, ret),
                    Some(ret) if ret != T_VOID => _ = self.error(E::Incompatible, self.tok(n)),
                    _ => {}
                }
            }
            LocalClass => self.local_class(n - 1),
            Throw => {
                let t = self.known(n - 1);
                if t != ERR && !self.throwable(t) {
                    self.error(E::Incompatible, self.tok(n));
                }
            }
            Try => self.try_stmt(n),
            ForEach => {
                let depth = self.env.scope.len();
                let (from, _) = self.open(n);
                let (p, values, body) = (self.kids[from], self.kids[from + 1], self.kids[from + 3]);
                self.done(from);
                let t = self.known(values);
                let of = match self.types[t as usize] {
                    Kind::Array(of) => of,
                    _ if t == T_VOID => self.error(E::VoidHere, self.tok(n)),
                    _ if self.unboxes(t) == ERR => ERR,
                    _ => match self.super_type(t, ITERABLE) {
                        ERR => {
                            self.error_before(E::ForEachType, values);
                            ERR
                        }
                        all => {
                            let all = self.capture(all);
                            let of = self.args(all).first().map_or(T_OBJECT, |t| self.highest(*t));
                            // The code needs it to know which box to open.
                            self.ty[n] = of;
                            of
                        }
                    },
                };
                let _ = self.notes_of(p, crate::notes::T_LOCAL, true);
                let (a, b) = self.open(p);
                let mut flags = 0;
                let mut ty = ERR;
                for i in a..b {
                    let c = self.kids[i];
                    ty = match self.kind(c) {
                        Mods => {
                            if self.modifiers(self.tok(c)) >> FINAL & 1 != 0 {
                                flags |= FIN
                            }
                            ty
                        }
                        Anno => ty,
                        TyName if self.word(self.tok(c)) == W_VAR => of,
                        Dims => self.with_dims(ty, c),
                        _ => {
                            let t = self.type_of(c);
                            self.validate(c);
                            t
                        }
                    }
                }
                self.done(a);
                self.local(p, ty, flags);
                if of != ERR && ty != ERR && !self.assignable(of, ty) && !self.loose(of, ty) {
                    self.error_before(E::Incompatible, values);
                }
                self.jump(JumpKind::Loop, NONE, n);
                self.with(&[], |c| c.stmt(body));
                self.env.jumps.pop();
                self.leave(depth);
            }
            _ => _ = self.todo("this statement", n),
        }
        Vec::new()
    }
    /// These variables, if no `break` in `body` leaves the statement `n`.
    fn unless_left(&mut self, vars: Vec<u32>, n: usize, body: usize) -> Vec<u32> {
        if vars.is_empty() || flow::leaves(self, n, body) { Vec::new() } else { vars }
    }
    #[inline(never)]
    fn try_stmt(&mut self, n: usize) {
        let depth = self.env.scope.len();
        let (from, to) = self.open(n);
        for i in from..to {
            let k = self.kids[i];
            match self.kind(k) {
                Resource => self.resource(k, k - 1),
                Block => {
                    self.stmt(k);
                    self.leave(depth)
                }
                Catch => {
                    self.catch_param(self.p.tree.before(k - 1));
                    self.stmt(k - 1);
                    self.leave(depth)
                }
                _ => self.stmt(k - 1),
            }
        }
        self.done(from)
    }
    fn resource(&mut self, resource: usize, n: usize) {
        let closeable = self.library_class(self.words.lang, "AutoCloseable");
        let closeable = self.classes[closeable as usize].ty;
        if self.kind(n) == LocalVar {
            self.local_var(n);
            let v = &mut self.locals[self.sym[n - 1] as usize];
            v.flags |= FIN | RESOURCE;
            let t = v.ty;
            if t != ERR && !self.assignable(t, closeable) {
                self.error(E::Incompatible, self.tok(n - 1));
            } else if t != ERR {
                self.closes(resource, t)
            }
            return;
        }
        let t = self.known(n);
        if t == ERR {
            return;
        }
        if !self.assignable(t, closeable) {
            self.error_at(E::Incompatible, n);
            return;
        }
        self.closes(resource, t);
        let v = self.sym[n];
        if v != NONE && v & FIELD == 0 {
            self.locals[v as usize].flags |= HELD
        }
        self.closed.push(n)
    }
    pub fn resource_type(&self, n: usize) -> Ty {
        if self.kind(n - 1) == LocalVar {
            self.locals[self.sym[n - 2] as usize].ty
        } else {
            self.ty[n - 1]
        }
    }
    /// The variable of a `catch`, for one type or for several.
    fn catch_param(&mut self, p: usize) {
        let _ = self.notes_of(p, crate::notes::T_PARAM, true);
        let (from, to) = self.open(p);
        let mut fin = false;
        let mut i = from;
        while i < to {
            let c = self.kids[i];
            if self.kind(c) == Mods && self.modifiers(self.tok(c)) >> FINAL & 1 != 0 {
                fin = true;
            }
            i += 1;
        }
        let last = self.kids[to - 1];
        self.done(from);
        if self.kind(last) != TyUnion {
            let t = self.type_of(last);
            let id = self.local(p, t, PARAM | if fin { FIN } else { HELD });
            self.locals[id as usize].ty = self.caught_type(last, t);
            return;
        }
        let mut all: Vec<Ty> = Vec::new();
        let (from, to) = self.open(last);
        for i in from..to {
            let n = self.kids[i];
            let t = self.type_of(n);
            let t = self.caught_type(n, t);
            if t != ERR {
                if all.clone().into_iter().any(|u| self.assignable(t, u) || self.assignable(u, t)) {
                    self.error(E::CatchRelated, self.type_place(n));
                }
                all.push(t)
            }
        }
        self.done(from);
        let t = self.common_type(&all);
        self.local(p, t, PARAM | FIN | UNION);
    }
    /// Checks the type at `n` of a `catch` or `throws`, and notes it for the code.
    fn caught_type(&mut self, n: usize, t: Ty) -> Ty {
        self.ty[n] = if t == ERR {
            ERR
        } else if primitive(t) || matches!(self.types[t as usize], Kind::Array(_)) || matches!(self.types[t as usize], Kind::Var(_)) {
            self.error(E::TypeNeeded, self.type_place(n))
        } else if !self.throwable(t) {
            self.error(E::Incompatible, self.type_place(n))
        } else {
            t
        };
        self.ty[n]
    }
    /// The statements that code can leave from here.
    fn jumps(&self) -> &[Jump] {
        let all = &self.env.jumps;
        &all[all.iter().rposition(|j| j.kind == JumpKind::Lambda).map_or(0, |i| i + 1)..]
    }
    pub fn in_switch_expr(&self) -> bool {
        let mut i = self.env.jumps.len();
        while i > 0 {
            i -= 1;
            let k = self.env.jumps[i].kind;
            if k == JumpKind::Lambda {
                return false;
            }
            if k == JumpKind::SwitchExpr {
                return true;
            }
        }
        false
    }
    pub fn jump(&mut self, kind: JumpKind, label: u32, node: usize) {
        self.env.jumps.push(Jump { kind, label, node })
    }
    /// Finds the statement that a `break` or `continue` leaves or repeats.
    fn leave_to(&mut self, n: usize, k: u8) {
        let t = self.tok(n);
        let label = if self.p.toks.kind(t + 1) == IDENT { self.word(t + 1) } else { NONE };
        let mut pending = None;
        let mut target = None;
        for j in self.jumps().to_vec().into_iter().rev() {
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
    /// Does `n`, the first value of a `var`, contain a lambda or an array in plain braces? `javac` refuses both, however deep
    /// they are in a switch, but does not look into calls, casts and what follows `new`.
    fn needs_target(&self, n: usize) -> bool {
        let end = n + 1 - self.p.tree.size(n);
        let mut i = n + 1;
        while i > end {
            match self.kind(i - 1) {
                Lambda | MethodRef | NewRef | ArrayInit => return true,
                Call | New | Cast | NewArray => i -= self.p.tree.size(i - 1),
                _ => i -= 1,
            }
        }
        false
    }
    fn local_var(&mut self, n: usize) {
        let (from, to) = self.open(n);
        let mut i = from;
        let mut flags = 0;
        while i < to && matches!(self.kind(self.kids[i]), Mods | Anno) {
            let c = self.kids[i];
            if self.kind(c) == Mods && self.modifiers(self.tok(c)) >> FINAL & 1 != 0 {
                flags = FIN
            }
            i += 1
        }
        let t = self.kids[i];
        let infer = self.kind(t) == TyName && self.word(self.tok(t)) == W_VAR;
        let _ = self.notes_of(n, crate::notes::T_LOCAL, !infer);
        let ty = if infer { ERR } else { self.type_of(t) };
        if !infer {
            self.inadmissible(n, t, crate::notes::T_LOCAL);
        }
        self.validate(t);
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
            let untyped = infer && init.is_some_and(|e| self.needs_target(e));
            if untyped {
                self.error(E::CannotInfer, self.tok(v));
            }
            let id = self.local(v, ty, flags | if infer { PENDING } else { 0 });
            if infer {
                let t = match init {
                    Some(e) if self.holds_lambda(e) => {
                        self.expr(e);
                        self.recover(e);
                        ERR
                    }
                    Some(e) if self.kind(e) != ArrayInit => {
                        self.known(e);
                        if untyped { ERR } else { self.caught(e) }
                    }
                    _ => T_VOID,
                };
                let t = match t {
                    T_VOID | T_NULL => self.error(E::CannotInfer, self.tok(v)),
                    _ => self.upward(t),
                };
                let l = &mut self.locals[id as usize];
                l.flags &= !PENDING;
                l.ty = t;
            } else if let Some(e) = init {
                self.first_value(e, ty)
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
    pub fn switch(&mut self, n: usize) {
        let statement = self.kind(n) == Switch;
        self.sym[n] = 0;
        let (from, to) = self.open(n);
        let object = self.known(self.kids[from]);
        let mut sel = self.unboxes(object);
        self.boxes(self.kids[from], sel);
        // The parenthesis of the selector.
        let at = self.tok(n) + 1;
        let (text, before) = (object != T_STRING && self.base(object) == self.base(T_STRING), self.p.errors.len());
        // Neither a number nor a text: an enum, or anything else that patterns can tell apart.
        let mut other = false;
        if !matches!(sel, ERR | T_BYTE..=T_INT | T_STRING) {
            if primitive(object) {
                self.error(E::Preview, at);
                sel = ERR
            } else if self.unboxes(object) == object && !text {
                other = true
            }
        }
        if text || self.as_box(object) != object {
            // No constant fits a type variable.
            sel = object
        }
        self.jump(if statement { JumpKind::Switch } else { JumpKind::SwitchExpr }, NONE, n);
        let (depth, block) = (self.env.scope.len(), self.env.block);
        let floor = core::mem::replace(&mut self.env.floor, depth);
        let mut seen: Vec<i32> = Vec::new();
        let (mut default, mut total, mut null) = (false, false, false);
        let mut labels = Vec::new();
        let class = self.base(object);
        if other && !self.is_enum(class) {
            self.marks[n] |= NEEDS_ALL
        }
        if !statement && from + 2 == to {
            self.error(E::SwitchEmpty, self.tok(n));
        }
        for i in from + 2..to {
            let c = self.kids[i];
            let arrow = self.kind(c) == CaseArrow;
            let (a, b) = self.open(c);
            let mut j = a;
            let labels_before = labels.len();
            while self.kind(self.kids[j]) != CaseMark {
                let l = self.kids[j];
                j += 1;
                match self.kind(l) {
                    CaseDefault => {
                        if default {
                            self.error(E::DuplicateDefault, self.tok(l));
                        } else if total {
                            self.error(E::TotalAndDefault, self.tok(l));
                        }
                        default = true;
                        labels.push((l, false))
                    }
                    LitNull => {
                        self.marks[n] |= NEEDS_ALL;
                        self.expr(l);
                        if object != ERR && object < T_NULL {
                            self.error_at(E::Incompatible, l);
                        } else if core::mem::replace(&mut null, true) {
                            self.duplicate(l)
                        }
                        labels.push((l, false))
                    }
                    Guard => {
                        let own = core::mem::take(&mut self.binds[1]);
                        let more = self.with(&own, |c| {
                            let own = c.locals.len();
                            c.assign(l - 1, T_BOOL);
                            c.guard_scan(l - 1, own);
                            core::mem::take(&mut c.binds)
                        });
                        match self.value(l - 1) {
                            Some(Value::Int(0)) => self.error_before(E::GuardFalse, l - 1),
                            Some(_) => {}
                            None => labels[labels_before..].iter_mut().for_each(|l| l.1 = true),
                        }
                        self.binds[1] = own;
                        self.binds[1].extend(&more[1])
                    }
                    TypePat | RecPat | AnyPat => {
                        self.marks[n] |= NEEDS_ALL;
                        let prev = if j == a + 1 {
                            self.binds = Default::default();
                            Vec::new()
                        } else {
                            core::mem::take(&mut self.binds[1])
                        };
                        self.pattern(l, object, false, None, NONE);
                        if !prev.is_empty() && !self.no_double(&prev, &self.binds[1]) {
                            self.error(E::BindingExists, self.tok(l + 1 - self.p.tree.size(l)));
                        }
                        self.binds[1].extend(prev);
                        labels.push((l, false))
                    }
                    _ if other => {
                        if self.label(l, object, &mut seen) {
                            self.marks[n] |= NEEDS_ALL
                        }
                        labels.push((l, false))
                    }
                    _ => {
                        self.case(l, sel, object, &mut seen);
                        labels.push((l, false))
                    }
                }
            }
            for (l, guarded) in &labels[labels_before..] {
                if !guarded && self.is_pattern(*l) && self.marks[*l] & TOTAL != 0 {
                    if default || total {
                        self.error_at(if total { E::TwoTotals } else { E::TotalAndDefault }, *l);
                    }
                    total = true
                }
            }
            let own = core::mem::take(&mut self.binds)[1].clone();
            if arrow {
                let inner = self.env.scope.len();
                own.iter().for_each(|v| self.enter_scope(*v));
                let s = self.kids[b - 1];
                if !statement && self.kind(s) == ExprStmt {
                    self.result(n, s - 1);
                    self.expr(s - 1);
                } else {
                    self.stmt(s)
                }
                self.leave(inner);
            } else {
                self.env.block = self.new_code();
                own.iter().for_each(|v| self.enter_scope(*v));
                self.stmts(j + 1, b);
                // Later groups can use the variables of this one, but not those of its patterns.
                for i in (depth..self.env.scope.len()).rev() {
                    let v = self.env.scope[i];
                    if v & FIELD == 0 && self.kind(self.locals[v as usize].node) == TypePat {
                        let v = &self.locals[v as usize];
                        self.local_of[v.name as usize] = v.next;
                        self.env.scope.remove(i);
                    }
                }
            }
            self.done(a);
        }
        if object == T_VOID && !labels.is_empty() && self.p.errors.len() == before {
            self.error(E::UnaryOperator, at);
        }
        if text && self.p.errors.len() == before {
            self.todo("switch on this type", n);
        }
        if labels.iter().any(|l| self.is_pattern(l.0) || self.kind(l.0) == LitNull) {
            flow::falls(self, n);
            self.dominated(&labels)
        }
        if total {
            self.marks[n] |= HAS_ALL
        }
        self.sym[n] |= default as u32;
        (self.env.block, self.env.floor) = (block, floor);
        self.leave(depth);
        self.env.jumps.pop();
        self.done(from);
    }
    fn result(&mut self, switch: usize, value: usize) {
        self.yields.push((value, self.sym[switch] >> 1));
        self.sym[switch] = (self.yields.len() as u32) << 1;
    }
    /// The values a switch expression can end with, in order.
    pub fn results(&self, switch: usize) -> Vec<usize> {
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
    /// Has a switch a `default`, or a case for every value without one?
    pub fn complete(&self, switch: usize) -> bool {
        self.has_default(switch) || self.marks[switch] & HAS_ALL != 0
    }
    /// Does a switch have a `default`?
    pub fn has_default(&self, switch: usize) -> bool {
        self.sym[switch] & 1 != 0
    }
    /// The value of a label has been there before.
    pub fn duplicate(&mut self, l: usize) {
        let mut t = self.tok(l + 1 - self.p.tree.size(l));
        if self.value(l).is_none() {
            self.error(E::DuplicateCase, t);
            return;
        }
        // `javac` points at the word `case`.
        while self.p.toks.kind(t) != CASE {
            t -= 1
        }
        self.error(E::DuplicateCase, t);
    }
    fn case(&mut self, l: usize, sel: Ty, object: Ty, seen: &mut Vec<i32>) {
        if self.kind(l) == Name
            && self.lookup(l).is_none()
            && let crate::declare::Named::Class(c) = self.find_class(self.word(self.tok(l)))
        {
            let t = self.classes[c as usize].ty;
            if sel != ERR {
                let fits = sel > T_NULL && self.castable(sel, t);
                self.error_at(if fits { E::PatternExpected } else { E::Incompatible }, l);
            }
            return;
        }
        let t = self.known_label(l);
        if t == ERR || sel == ERR {
            return;
        }
        let fit_to = if is_box(object) && matches!(sel, T_LONG..=T_BOOL) { object } else { sel };
        if !self.fit(l, fit_to) {
            return;
        }
        if matches!(sel, T_LONG..=T_BOOL) {
            self.error_at(E::Preview, l);
            return;
        }
        let v = match self.value(l) {
            Some(Value::Int(v)) => Some(v),
            // Equal strings have one name.
            Some(Value::Str(s)) => Some(self.p.names.id(self.p.values.strings[s as usize].clone()) as i32),
            _ => None,
        };
        match v {
            Some(v) => {
                // Sorted, so that thousands of cases stay fast.
                match seen.binary_search(&v) {
                    Ok(_) => self.duplicate(l),
                    Err(i) => seen.insert(i, v),
                }
            }
            _ => {
                let at = self.p.tree.open_paren(l).unwrap_or(place(&self.p.tree, l));
                self.error(if sel == T_STRING { E::StringNeeded } else { E::ConstantNeeded }, at);
            }
        }
    }
}
