//! Writes the library as `src/stored.rs` reads it, from the checked sources.
use crate::check::*;
use crate::fold::*;
use crate::literal::Value;
use crate::names::Names;
use crate::stored::*;
use crate::tok::*;
use crate::tree::*;

fn number(out: &mut Vec<u8>, mut v: u64) {
    while v > 127 {
        out.push(v as u8 | 128);
        v >>= 7
    }
    out.push(v as u8)
}
/// 0 for `NONE`.
fn maybe(out: &mut Vec<u8>, v: u32) {
    number(out, v.wrapping_add(1) as u64)
}
fn text(out: &mut Vec<u8>, t: &[u8]) {
    number(out, t.len() as u64);
    out.extend_from_slice(t)
}

/// Classes whose members `tools/speed/Main.java` reads, besides all enums and annotations (which `notes.rs` reads).
/// The rest stay packed until a program needs them.
const HOT: &[&[u8]] = &[
    b"Object",
    b"String",
    b"Character",
    b"Integer",
    b"Serializable",
    b"Comparable",
    b"Iterable",
    b"Iterator",
    b"Constable",
    b"ConstantDesc",
    b"Number",
    b"CharSequence",
    b"Class",
    b"System",
    b"PrintStream",
    b"Mem",
    b"Numbers",
    b"Out",
    b"Uncaught",
    b"Fail",
    b"Start",
    b"Text",
    b"Utf8",
    b"Throwable",
    b"Exception",
    b"Error",
    b"RuntimeException",
    b"IndexOutOfBoundsException",
    b"ArrayIndexOutOfBoundsException",
    b"StringIndexOutOfBoundsException",
    b"NegativeArraySizeException",
    b"NullPointerException",
    b"VirtualMachineError",
    b"OutOfMemoryError",
    b"Traces",
    b"Enum",
    b"Annotation",
];
fn hot(c: &Checker, class: usize) -> bool {
    if c.classes[class].sort & (IS_ANNOT | IS_ENUM) != 0 {
        return true;
    }
    let name = c.p.names.get(c.classes[class].name);
    HOT.iter().any(|h| *h == name)
}
/// The stored library, where its members start, and how long the hot members are.
pub struct Image {
    pub bytes: Vec<u8>,
    pub members_at: usize,
    pub hot_len: usize,
}
pub fn store(c: &mut Checker) -> Image {
    c.all_code();
    let keys = c.p.data.keys;
    assert!(
        c.p.errors.is_empty(),
        "{:?}",
        c.p.diagnostics().iter().map(|d| (d.error.key(keys), d.file, d.line)).collect::<Vec<_>>()
    );
    assert!(c.unsupported.is_none(), "{:?}", c.unsupported.map(|u| (u.0, c.p.locate(u.1))));
    for class in 0..c.classes.len() as u32 {
        c.name_functions(class)
    }
    if let Some(message) = crate::initializers::check_initializers(c) {
        panic!("{message}")
    }
    // Code only needs what is left of types at run time.
    let fields_full: Vec<Ty> = c.fields.iter().map(|f| f.ty).collect();
    c.erase();
    let (_, mut sorted) = build_image(c, &fields_full, &[]);
    sorted.sort();
    build_image(c, &fields_full, &sorted).0
}
fn build_image(c: &Checker, fields_full: &[Ty], preset: &[Vec<u8>]) -> (Image, Vec<Vec<u8>>) {
    let mut names = Used {
        list: preset.to_vec(),
        names: Names::new(),
        types: (0..T_OBJECT).chain(c.classes.iter().filter(|x| x.name != NONE).map(|x| x.ty)).collect(),
        made: Vec::new(),
    };
    for n in preset {
        names.names.id(n);
    }
    // The variables come first: those of the classes, then those of the methods.
    let own = c.classes.iter().filter(|x| x.name != NONE).flat_map(|x| &x.params[..x.own]);
    let vars: Vec<u32> = own.chain(c.methods.iter().flat_map(|m| &m.vars)).copied().collect();
    names.types.extend(vars.iter().map(|v| c.g.vars[*v as usize].ty));
    let mut head = Vec::new();
    let mut texts = Texts::new(c);
    let count = c.classes.iter().filter(|x| x.name != NONE).count();
    number(&mut head, count as u64);
    for x in &c.classes[..count] {
        assert!(x.library);
        maybe(&mut head, names.id(c, x.name));
        maybe(&mut head, names.id(c, x.package));
        number(&mut head, x.flags as u64 | ((x.sort & (IS_ENUM | IS_ANNOT)) as u64) << 16);
        maybe(&mut head, x.outer);
        number(&mut head, x.own as u64);
        number(&mut head, c.p.noted(c.p.toks.pos(x.tok)) as u64);
    }
    number(&mut head, vars.len() as u64);
    let classes = head.len();
    for v in &vars {
        let t = names.ty(c, c.g.vars[*v as usize].upper);
        number(&mut head, t as u64)
    }
    for (id, x) in c.classes[..count].iter().enumerate() {
        let sup = x.sup != NONE && x.sup != OBJECT && !x.direct.iter().any(|t| c.base(*t) == x.sup);
        assert!(!sup, "a superclass without its type");
        // Only the first classes, which the reader knows, may come before one of their supertypes.
        let late = x.direct.iter().any(|t| c.base(*t) as usize > id);
        assert!(!late || id < 16, "{} comes before a supertype in lib/files", String::from_utf8_lossy(c.p.names.get(x.name)));
        number(&mut head, x.direct.len() as u64);
        for t in &x.direct {
            assert!(id > 0);
            let t = names.ty(c, *t);
            number(&mut head, t as u64)
        }
    }
    let members = head.len();
    // How much each class has, and how long its part is, so that it can be read when a program needs it.
    let mut index = Vec::new();
    let mut parts = Vec::new();
    let (mut methods, mut fields) = (0, 0);
    for class in 0..count as u32 {
        let (from, to) = c.classes[class as usize].members;
        let first = (methods, fields);
        let mut part = Vec::new();
        number(&mut part, (to - from) as u64);
        for i in from..to {
            match c.members[i] {
                Member::Class(k) => {
                    number(&mut part, 0);
                    number(&mut part, k as u64)
                }
                Member::Init(..) => panic!("the stored form has no initializer blocks yet"),
                Member::Field(f) => {
                    assert_eq!(f, fields);
                    fields += 1;
                    let v = &c.fields[f as usize];
                    let has = v.flags & HAS_INIT != 0;
                    number(&mut part, (v.flags as u64) << 3 | (PLAIN | if has { CODE } else { 0 }) as u64);
                    number(&mut part, names.ty(c, fields_full[f as usize]) as u64);
                    number(&mut part, names.id(c, v.name) as u64);
                    if has {
                        let mut w = Writer::new(c, &mut names, &mut texts, class);
                        w.code(v.node - 1);
                        text(&mut part, &w.out)
                    }
                }
                Member::Method(m) => {
                    assert_eq!(m, methods);
                    methods += 1;
                    let x = &c.methods[m as usize];
                    let ctor = x.name == c.words.init;
                    let (params, ret) = x.full.unwrap_or((x.params, x.ret));
                    let has = x.body.is_some() && x.flags & LATER == 0 || ctor && x.flags & LATER == 0;
                    number(&mut part, (x.flags as u64) << 3 | (METHOD | if has { CODE } else { 0 }) as u64);
                    number(&mut part, names.ty(c, ret) as u64);
                    number(&mut part, ((params.1 - params.0) << 2 | (!x.throws.is_empty() as usize) << 1 | !x.vars.is_empty() as usize) as u64);
                    if !x.vars.is_empty() {
                        number(&mut part, x.vars.len() as u64)
                    }
                    for t in &c.params[params.0..params.1] {
                        number(&mut part, names.ty(c, *t) as u64)
                    }
                    if !x.throws.is_empty() {
                        number(&mut part, x.throws.len() as u64)
                    }
                    for t in &x.throws {
                        number(&mut part, names.ty(c, *t) as u64)
                    }
                    number(&mut part, names.id(c, x.name) as u64);
                    if !has {
                        continue;
                    }
                    let mut w = Writer::new(c, &mut names, &mut texts, class);
                    if ctor {
                        w.number(x.sup.map_or(0, |s| s as usize + 1))
                    }
                    let mut params = Vec::new();
                    if let Some(body) = x.body {
                        let first = body + 1 - c.p.tree.size(body);
                        params.extend((x.node + 1 - c.p.tree.size(x.node)..first).filter(|n| matches!(c.kind(*n), Param | VarParam)));
                    }
                    for p in &params {
                        w.locals.push(c.sym[*p]);
                        w.name(c.locals[c.sym[*p] as usize].name)
                    }
                    match x.body {
                        Some(body) => w.code(body),
                        None => {
                            w.op(O_BLOCK);
                            w.number(0)
                        }
                    }
                    text(&mut part, &w.out)
                }
            }
        }
        let own: usize = (first.0..methods).map(|m| c.methods[m as usize].vars.len()).sum();
        for n in [methods - first.0, fields - first.1, own as u32] {
            number(&mut index, n as u64)
        }
        parts.push(part)
    }
    let mut offsets = vec![0; count];
    let mut body = Vec::new();
    for pass in [true, false] {
        for id in 0..count {
            if hot(c, id) == pass {
                offsets[id] = body.len();
                body.extend_from_slice(&parts[id])
            }
        }
    }
    let mut hot_len = 0;
    for id in 0..count {
        if hot(c, id) {
            hot_len += parts[id].len()
        }
        number(&mut index, offsets[id] as u64)
    }
    let mut out = Vec::new();
    number(&mut out, names.list.len() as u64);
    let mut prev: &[u8] = &[];
    for n in &names.list {
        let mut same = 0;
        while same < prev.len() && same < n.len() && prev[same] == n[same] {
            same += 1
        }
        number(&mut out, same as u64);
        number(&mut out, (n.len() - same) as u64);
        out.extend_from_slice(&n[same..]);
        prev = n
    }
    out.extend(&head[..classes]);
    number(&mut out, names.made.len() as u64);
    for m in &names.made {
        out.extend(m)
    }
    out.extend(&head[classes..members]);
    text(&mut out, &texts.bytes);
    out.extend(index);
    let members_at = out.len();
    out.extend(body);
    (
        Image {
            bytes: out,
            members_at,
            hot_len,
        },
        names.list,
    )
}

/// All string constants. One that is part of another one is stored once.
struct Texts {
    bytes: Vec<u8>,
    at: std::collections::HashMap<Vec<u8>, usize>,
}
impl Texts {
    fn new(c: &Checker) -> Texts {
        let used = (0..c.p.tree.len()).filter_map(|n| if let Some(Value::Str(s)) = c.value(n) { Some(s) } else { None });
        let mut all: Vec<&Vec<u8>> = used.map(|s| &c.p.values.strings[s as usize]).collect();
        all.sort_by_key(|t| (std::cmp::Reverse(t.len()), *t));
        all.dedup();
        let mut texts = Texts {
            bytes: Vec::new(),
            at: Default::default(),
        };
        for t in all {
            texts.add(t)
        }
        texts
    }
    fn add(&mut self, t: &[u8]) {
        // Pieces: bytes, or a place that has them.
        let mut pieces: Vec<Result<usize, Vec<u8>>> = Vec::new();
        let mut sizes = Vec::new();
        let mut i = 0;
        while i < t.len() {
            let found = |n: &usize| self.bytes.windows(*n).position(|w| w == &t[i..i + n]).map(|at| (*n, at));
            // Longer than what it takes to say where it is.
            let longest = (6..=t.len() - i).take_while(|n| found(n).is_some()).last().and_then(|n| found(&n));
            if let Some((n, at)) = longest {
                pieces.push(Ok(at));
                sizes.push(n);
                i += n
            } else {
                if !matches!(pieces.last(), Some(Err(_))) {
                    pieces.push(Err(Vec::new()));
                    sizes.push(0)
                }
                pieces.last_mut().unwrap().as_mut().unwrap_err().push(t[i]);
                *sizes.last_mut().unwrap() += 1;
                i += 1
            }
        }
        if pieces.is_empty() {
            pieces.push(Err(Vec::new()));
            sizes.push(0)
        }
        self.at.insert(t.to_vec(), self.bytes.len());
        for (i, (p, n)) in pieces.iter().zip(&sizes).enumerate() {
            number(&mut self.bytes, (n << 2 | ((i + 1 < sizes.len()) as usize) << 1 | p.is_ok() as usize) as u64);
            match p {
                Ok(at) => number(&mut self.bytes, *at as u64),
                Err(new) => self.bytes.extend(new),
            }
        }
    }
}

/// The names that the stored form uses, in the order of their numbers after the keywords.
struct Used {
    names: Names,
    list: Vec<Vec<u8>>,
    /// The types in the order of their numbers in the stored form, and how those after the variables are made.
    types: Vec<Ty>,
    made: Vec<Vec<u8>>,
}
impl Used {
    fn ty(&mut self, c: &Checker, t: Ty) -> u32 {
        if let Some(i) = self.types.iter().position(|x| *x == t) {
            return i as u32;
        }
        let mut made = Vec::new();
        let parts = |s: &mut Self, l: &[Ty]| l.iter().map(|t| s.ty(c, *t)).collect::<Vec<_>>();
        let (first, parts) = match c.types[t as usize] {
            Kind::Array(of) => (self.ty(c, of) << 2, Vec::new()),
            Kind::Wild(mode, of) => (self.ty(c, of) << 4 | (mode as u32) << 2 | 1, Vec::new()),
            Kind::Of(class, _) => (class << 2 | 2, parts(self, c.args(t))),
            Kind::Mix(class) => {
                let direct = &c.classes[class as usize].direct;
                ((direct.len() as u32) << 2 | 3, parts(self, direct))
            }
            Kind::Var(_) => panic!("a variable of no class or method"),
            _ => panic!("a class after the others"),
        };
        number(&mut made, first as u64);
        for p in parts {
            number(&mut made, p as u64)
        }
        self.types.push(t);
        self.made.push(made);
        self.types.len() as u32 - 1
    }
    fn id(&mut self, c: &Checker, name: u32) -> u32 {
        if name == NONE {
            return NONE;
        }
        let before = self.names.len();
        let name = c.p.names.get(name);
        let id = self.names.id(name);
        if self.names.len() > before {
            self.list.push(name.to_vec())
        }
        id
    }
}

struct Writer<'x, 'c, 'p, 'a> {
    c: &'x Checker<'p, 'a>,
    names: &'c mut Used,
    texts: &'c mut Texts,
    out: Vec<u8>,
    class: u32,
    first_field: u32,
    first_method: u32,
    /// The local variables so far.
    locals: Vec<u32>,
    /// The statements around this place that can be left.
    around: Vec<usize>,
    /// The line in the JDK's own code.
    line: u32,
}
impl<'x, 'c, 'p, 'a> Writer<'x, 'c, 'p, 'a> {
    fn new(c: &'x Checker<'p, 'a>, names: &'c mut Used, texts: &'c mut Texts, class: u32) -> Self {
        let (first_field, first_method) = c.firsts(class);
        Writer {
            c,
            names,
            texts,
            out: Vec::new(),
            class,
            first_field,
            first_method,
            locals: Vec::new(),
            around: Vec::new(),
            line: 0,
        }
    }
    fn op(&mut self, op: u8) {
        self.out.push(op)
    }
    fn number(&mut self, v: usize) {
        number(&mut self.out, v as u64)
    }
    fn signed(&mut self, v: i64) {
        number(&mut self.out, (v << 1 ^ v >> 63) as u64)
    }
    /// The type and number of a whole number.
    fn whole(&mut self, ty: Ty, v: i64) {
        self.op(O_WHOLE);
        self.ty(ty);
        self.signed(v)
    }
    fn name(&mut self, name: u32) {
        let id = self.names.id(self.c, name);
        self.number(id as usize)
    }
    fn ty(&mut self, t: Ty) {
        let id = self.names.ty(self.c, t);
        self.number(id as usize)
    }
    /// A member, of the class itself or of another one.
    fn member(&mut self, class: u32, first: u32, v: u32) {
        let own = class == self.class;
        self.number(((if own { v - first } else { v }) << 1 | !own as u32) as usize)
    }
    fn kids(&self, n: usize) -> Vec<usize> {
        let mut v = Vec::new();
        self.c.p.tree.children(n, &mut v);
        v
    }
    fn many(&mut self, nodes: &[usize]) {
        for n in nodes {
            self.code(*n)
        }
    }
    fn target(&mut self, n: usize, parts: impl FnOnce(&mut Self)) {
        self.around.push(n);
        parts(self);
        self.around.pop();
    }
    fn switch(&mut self, n: usize) {
        let kids = self.kids(n);
        self.code(kids[0]);
        self.target(n, |w| {
            w.number(kids.len() - 2);
            for g in &kids[2..] {
                let parts = w.kids(*g);
                let mark = parts.iter().position(|p| w.c.kind(*p) == CaseMark).unwrap();
                let arrow = w.c.kind(*g) == CaseArrow;
                w.number(mark << 1 | arrow as usize);
                w.many(&parts[..mark]);
                if !arrow {
                    w.number(parts.len() - mark - 1)
                }
                w.many(&parts[mark + 1..]);
            }
        })
    }
    fn variable(&mut self, v: usize) {
        let l = &self.c.locals[self.c.sym[v] as usize];
        self.locals.push(self.c.sym[v]);
        self.op(match l {
            _ if l.flags & HAS_INIT == 0 => O_VAR,
            _ if l.cst != 0 => O_VAR_CONST,
            _ => O_VAR_SET,
        });
        self.name(l.name);
        self.ty(l.ty);
        if l.flags & HAS_INIT != 0 {
            self.code(v - 1)
        }
    }
    fn code(&mut self, n: usize) {
        let c = self.c;
        let tok = match c.kind(n) {
            Call => c.tok(n - 1),
            k if matches!(k, New | ForEach) || c.ty[n] == ERR => c.tok(n),
            _ => return self.part_of(n),
        };
        let line = c.p.noted(c.p.toks.pos(tok));
        let around = core::mem::replace(&mut self.line, line);
        if line != around {
            self.op(O_LINE);
            self.number(line as usize)
        }
        self.part_of(n);
        self.line = around
    }
    fn part_of(&mut self, n: usize) {
        let c = self.c;
        let ty = c.ty[n];
        assert!(c.marks[n] & (BOX | UNBOX) == 0, "the library has to call `valueOf` itself");
        if let Some(v) = c.value(n) {
            return self.constant(ty, v);
        }
        if c.casts(n) {
            self.op(O_CAST);
            self.ty(ty)
        }
        let s = c.sym[n];
        let paren = c.p.tree.open_paren(n).is_some() as u8;
        let kind = c.kind(n);
        match kind {
            LitNull => self.op(O_NULL),
            Name | NameLv | FieldGet if s == LENGTH => {
                self.op(O_LENGTH);
                self.code(n - 1)
            }
            Name | NameLv | FieldGet if s & FIELD != 0 => {
                // The name of a class in front of a field says nothing more.
                if kind == FieldGet && (c.is_value(n - 1) || c.kind(n - 1) == Super) {
                    self.op(O_OF);
                    self.code(n - 1);
                } else {
                    self.op(O_FIELD)
                }
                self.member(c.fields[(s & !FIELD) as usize].class, self.first_field, s & !FIELD)
            }
            Name | NameLv => {
                let l = self.locals.iter().position(|l| *l == s).unwrap();
                if l < 16 {
                    self.op(O_LOCALS + l as u8)
                } else {
                    self.op(O_LOCAL);
                    self.number(l)
                }
            }
            Index => {
                self.op(O_INDEX);
                self.code(c.p.tree.before(n - 1));
                self.code(n - 1)
            }
            This => self.op(O_THIS),
            Super => self.op(O_SUPER),
            Call | New => self.call(n),
            NewArray => {
                let kids = self.kids(n);
                let sizes: Vec<usize> = kids.iter().filter(|k| c.kind(**k) == DimExpr).map(|k| k - 1).collect();
                match sizes.len() {
                    0 => return self.code(n - 1),
                    1 => self.op(O_ARRAY),
                    _ => self.op(O_ARRAYS),
                }
                self.ty(ty);
                if sizes.len() > 1 {
                    self.number(sizes.len())
                }
                self.many(&sizes)
            }
            ArrayInit => {
                let kids = self.kids(n);
                self.op(O_FILLED);
                self.ty(ty);
                self.number(kids.len());
                self.many(&kids)
            }
            Unary => {
                let sign = c.p.toks.kind(c.tok(n));
                self.op(O_UNARY + [PLUS, MINUS, BANG, TILDE].iter().position(|s| *s == sign).unwrap() as u8);
                self.code(n - 1)
            }
            PreInc | PostInc => {
                let minus = c.p.toks.kind(c.tok(n)) - PLUSPLUS;
                self.op(O_COUNT + if kind == PostInc { 2 } else { 0 } + minus);
                self.code(n - 1)
            }
            Binary | BinShr | BinUshr | BinGe | And | Or => {
                self.op(O_BINARY + c.op(n) - PLUS);
                self.code(c.left(n));
                self.code(n - 1)
            }
            Assign | AssignOp => {
                self.op(O_ASSIGN + if kind == Assign { 0 } else { c.op(n) - PLUS + 1 });
                self.code(c.p.tree.before(n - 1));
                self.code(n - 1)
            }
            Cond => {
                let (a, b, d) = c.arms(n);
                self.op(O_COND + paren);
                self.ty(ty);
                self.many(&[a, b, d])
            }
            SwitchExpr => {
                self.op(O_CHOOSE + paren);
                self.ty(ty);
                self.switch(n)
            }
            Cast => {
                self.op(O_CAST);
                self.ty(ty);
                self.code(n - 1)
            }
            InstanceOf => {
                self.op(O_IS);
                self.ty(c.ty[n - 1]);
                self.code(c.p.tree.before(n - 1))
            }
            Lambda => {
                self.op(O_LAMBDA);
                let made = &c.lambdas[s as usize].made;
                self.ty(made.to);
                self.name(made.name);
                let params = c.lambda_params(n);
                self.number(params.len());
                for p in params {
                    self.locals.push(c.sym[p]);
                    let l = &c.locals[c.sym[p] as usize];
                    self.name(l.name);
                    self.ty(l.ty)
                }
                self.code(n - 1)
            }
            _ => self.statement(n, kind),
        }
    }
    fn constant(&mut self, ty: Ty, v: Value) {
        match v {
            Value::Int(v) if ty == T_INT && (-1..17).contains(&v) => self.op((O_NUMBER as i32 + v + 1) as u8),
            Value::Int(v) if ty == T_INT => {
                self.op(O_INT);
                self.signed(v as i64)
            }
            Value::Int(v) if ty == T_CHAR => {
                self.op(O_CHAR);
                self.number(v as usize)
            }
            Value::Int(v) => self.whole(ty, v as i64),
            Value::Long(v) => self.whole(ty, v),
            Value::Float(v) if v.abs() < 1e6 && (v as i64 as f32).to_bits() == v.to_bits() => self.whole(ty, v as i64),
            Value::Double(v) if v.abs() < 1e12 && (v as i64 as f64).to_bits() == v.to_bits() => self.whole(ty, v as i64),
            Value::Float(v) => {
                self.op(O_FLOAT);
                self.out.extend(v.to_le_bytes())
            }
            Value::Double(v) => {
                self.op(O_DOUBLE);
                self.out.extend(v.to_le_bytes())
            }
            Value::Str(s) => {
                self.op(O_STRING);
                self.number(self.texts.at[&self.c.p.values.strings[s as usize]])
            }
        }
    }
    fn call(&mut self, n: usize) {
        let c = self.c;
        let m = c.sym[n];
        let args = self.kids(n - 1);
        let spread = c.marks[n] & SPREAD;
        // The stored form does not say what array a call makes.
        assert!(spread == 0 || c.types_of(m).last() == Some(&c.ty[n - 1]), "a call in the library that makes an array of its own type");
        let object = if c.kind(n) == Call {
            c.qualifier_of(n).filter(|q| c.is_value(*q) || c.kind(*q) == Super)
        } else {
            None
        };
        let any = c.marks[n] != 0;
        self.op(match () {
            _ if c.kind(n) == New => O_NEW + any as u8,
            _ if c.methods[m as usize].name == c.words.init => {
                assert!(!any);
                O_CONSTRUCT + (c.p.toks.kind(c.tok(n)) == SUPER) as u8
            }
            _ if any => O_CALL_ANY,
            _ => O_CALL + object.is_some() as u8,
        });
        self.member(c.methods[m as usize].class, self.first_method, m);
        if any && c.kind(n) == New {
            self.number(args.len())
        } else if any {
            let how = (spread != 0) as usize | ((c.marks[n] & EXACT != 0) as usize) << 1;
            self.number(args.len() << 3 | how | if object.is_some() { WITH_OBJECT as usize } else { 0 })
        }
        if let Some(q) = object {
            self.code(q)
        }
        self.many(&args)
    }
    fn statement(&mut self, n: usize, kind: u8) {
        let c = self.c;
        let kids = self.kids(n);
        match kind {
            ExprStmt => self.code(n - 1),
            Empty => self.op(O_EMPTY),
            Block => {
                self.op(O_BLOCK);
                self.number(kids.len() - 1);
                self.many(&kids[1..])
            }
            LocalVar => {
                let all: Vec<usize> = kids.into_iter().filter(|k| c.kind(*k) == VarDecl).collect();
                if all.len() > 1 {
                    self.op(O_VARS);
                    self.number(all.len());
                }
                for v in all {
                    self.variable(v)
                }
            }
            If => {
                self.op(if kids.len() > 3 { O_IF_ELSE } else { O_IF });
                self.code(kids[0]);
                self.code(kids[2]);
                if kids.len() > 3 {
                    self.code(kids[4])
                }
            }
            While | Do => {
                self.op(if kind == While { O_WHILE } else { O_DO });
                self.target(n, |w| w.many(&[kids[1], kids[3]]))
            }
            For => {
                self.op(O_FOR);
                self.target(n, |w| {
                    let mark = kids.iter().position(|k| c.kind(*k) == LoopMark).unwrap();
                    let first: &[usize] = if c.kind(kids[0]) == ForNone { &[] } else { &kids[..mark] };
                    let cond = c.kind(kids[mark + 1]) != ForNone;
                    w.number(first.len() << 1 | cond as usize);
                    w.many(first);
                    if cond {
                        w.code(kids[mark + 1])
                    }
                    let update = w.kids(kids[mark + 3]);
                    w.number(update.len());
                    w.many(&update);
                    w.code(n - 1)
                })
            }
            ForEach => {
                self.op(O_EACH);
                self.target(n, |w| {
                    let l = &c.locals[c.sym[kids[0]] as usize];
                    w.locals.push(c.sym[kids[0]]);
                    w.name(l.name);
                    w.ty(l.ty);
                    w.many(&[kids[1], kids[3]])
                })
            }
            Label => {
                self.op(O_LABEL);
                self.target(n, |w| w.code(n - 1))
            }
            Break | Continue | Yield => {
                self.op(match kind {
                    Break => O_BREAK,
                    Continue => O_CONTINUE,
                    _ => O_YIELD,
                });
                let to = self.around.iter().rev().position(|a| *a == c.sym[n] as usize).unwrap();
                self.number(to);
                if kind == Yield {
                    self.code(n - 1)
                }
            }
            Return => {
                self.op(O_RETURN);
                self.code(n - 1)
            }
            Throw => {
                self.op(O_THROW);
                self.code(n - 1)
            }
            Try => {
                self.op(O_TRY);
                let last = c.kind(n - 1) == Finally;
                self.number((kids.len() - 1 - last as usize) << 1 | last as usize);
                for &k in &kids {
                    match c.kind(k) {
                        Block => self.code(k),
                        Catch => {
                            let p = c.p.tree.before(k - 1);
                            assert!(c.kind(p - 1) != TyUnion, "the stored form has no `catch` for several types yet");
                            let l = &c.locals[c.sym[p] as usize];
                            self.locals.push(c.sym[p]);
                            self.name(l.name);
                            self.ty(l.ty);
                            self.code(k - 1)
                        }
                        Finally => self.code(k - 1),
                        _ => panic!("the stored form has no resources yet"),
                    }
                }
            }
            ReturnVoid => self.op(O_LEAVE),
            Switch => {
                self.op(O_SWITCH);
                self.switch(n)
            }
            CaseDefault => self.op(O_DEFAULT),
            k => panic!("the stored form has no node of kind {k}"),
        }
    }
}
