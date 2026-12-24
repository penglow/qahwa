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
fn signed(out: &mut Vec<u8>, v: i64) {
    number(out, (v << 1 ^ v >> 63) as u64)
}
/// 0 for `NONE`.
fn maybe(out: &mut Vec<u8>, v: u32) {
    number(out, v.wrapping_add(1) as u64)
}
fn text(out: &mut Vec<u8>, t: &[u8]) {
    number(out, t.len() as u64);
    out.extend_from_slice(t)
}

pub fn store(c: &mut Checker) -> Vec<u8> {
    for m in 0..c.methods.len() as u32 {
        c.method(m)
    }
    for f in 0..c.fields.len() as u32 {
        c.initializer(f)
    }
    assert!(
        c.p.errors.is_empty(),
        "{:?}",
        c.p.diagnostics().iter().map(|d| (d.error.key(), d.file, d.line)).collect::<Vec<_>>()
    );
    assert!(c.unsupported.is_none(), "{:?}", c.unsupported.map(|u| (u.0, c.p.locate(u.1))));
    let mut names = Used {
        list: Vec::new(),
        names: Names::new(),
    };
    let (mut head, mut code) = (Vec::new(), Vec::new());
    number(&mut head, c.classes.len() as u64);
    for x in &c.classes {
        assert!(x.library);
        maybe(&mut head, names.id(c, x.name));
        maybe(&mut head, names.id(c, x.package));
        number(&mut head, x.flags as u64);
        maybe(&mut head, x.outer);
        maybe(&mut head, x.sup);
        number(&mut head, x.interfaces.len() as u64);
        for i in &x.interfaces {
            number(&mut head, *i as u64)
        }
    }
    let first = T_OBJECT as usize + c.classes.len();
    number(&mut head, (c.types.len() - first) as u64);
    for t in &c.types[first..] {
        let Kind::Array(of) = t else { panic!("a class after an array") };
        number(&mut head, *of as u64)
    }
    let (mut methods, mut fields) = (0, 0);
    for class in 0..c.classes.len() as u32 {
        let (from, to) = c.classes[class as usize].members;
        number(&mut head, (to - from) as u64);
        for i in from..to {
            let start = code.len();
            match c.members[i] {
                Member::Class(k) => number(&mut head, (k as u64) << 2),
                Member::Init(..) => panic!("the stored form has no initializer blocks yet"),
                Member::Field(f) => {
                    assert_eq!(f, fields);
                    fields += 1;
                    let v = &c.fields[f as usize];
                    number(&mut head, (v.flags as u64) << 2 | 1);
                    number(&mut head, names.id(c, v.name) as u64);
                    number(&mut head, v.ty as u64);
                    if v.flags & HAS_INIT != 0 {
                        Writer::new(c, &mut names, &mut code, class).code(v.node - 1);
                        number(&mut head, (code.len() - start) as u64);
                    }
                }
                Member::Method(m) => {
                    assert_eq!(m, methods);
                    methods += 1;
                    let x = &c.methods[m as usize];
                    let ctor = x.name == c.words.init;
                    let has = x.body.is_some() && x.flags & LATER == 0 || ctor && x.flags & LATER == 0;
                    number(&mut head, (x.flags as u64) << 2 | 2 | has as u64);
                    number(&mut head, names.id(c, x.name) as u64);
                    number(&mut head, x.ret as u64);
                    number(&mut head, (x.params.1 - x.params.0) as u64);
                    for t in c.types_of(m) {
                        number(&mut head, *t as u64)
                    }
                    if !has {
                        continue;
                    }
                    if ctor {
                        maybe(&mut code, x.sup.unwrap_or(NONE))
                    }
                    let mut w = Writer::new(c, &mut names, &mut code, class);
                    let mut params = Vec::new();
                    if let Some(body) = x.body {
                        let first = body + 1 - c.p.tree.size(body);
                        params.extend((x.node + 1 - c.p.tree.size(x.node)..first).filter(|n| matches!(c.kind(*n), Param | VarParam)));
                    }
                    for p in &params {
                        w.first_local.get_or_insert(c.sym[*p]);
                        w.name(c.locals[c.sym[*p] as usize].name)
                    }
                    match x.body {
                        Some(body) => w.code(body),
                        None => w.out.extend([O_BLOCK, 0]),
                    }
                    number(&mut head, (code.len() - start) as u64);
                }
            }
        }
    }
    let mut out = Vec::new();
    number(&mut out, names.list.len() as u64);
    for n in &names.list {
        text(&mut out, n)
    }
    out.extend(head);
    out.extend(code);
    out
}

/// The names that the stored form uses, in the order of their numbers after the keywords.
struct Used {
    names: Names,
    list: Vec<Vec<u8>>,
}
impl Used {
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
    out: &'c mut Vec<u8>,
    first_field: u32,
    first_method: u32,
    first_local: Option<u32>,
    /// The statements around this place that can be left.
    around: Vec<usize>,
}
impl<'x, 'c, 'p, 'a> Writer<'x, 'c, 'p, 'a> {
    fn new(c: &'x Checker<'p, 'a>, names: &'c mut Used, out: &'c mut Vec<u8>, class: u32) -> Self {
        let (first_field, first_method) = c.firsts(class);
        Writer {
            c,
            names,
            out,
            first_field,
            first_method,
            first_local: None,
            around: Vec::new(),
        }
    }
    fn op(&mut self, op: u8) {
        self.out.push(op)
    }
    fn number(&mut self, v: usize) {
        number(self.out, v as u64)
    }
    fn name(&mut self, name: u32) {
        let id = self.names.id(self.c, name);
        self.number(id as usize)
    }
    fn near(&mut self, first: u32, v: u32) {
        signed(self.out, v as i64 - first as i64)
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
        self.first_local.get_or_insert(self.c.sym[v]);
        self.op(match l {
            _ if l.flags & HAS_INIT == 0 => O_VAR,
            _ if l.cst != 0 => O_VAR_CONST,
            _ => O_VAR_SET,
        });
        self.name(l.name);
        self.number(l.ty as usize);
        if l.flags & HAS_INIT != 0 {
            self.code(v - 1)
        }
    }
    fn code(&mut self, n: usize) {
        let c = self.c;
        let ty = c.ty[n];
        if let Some(v) = c.value(n) {
            return self.constant(ty, v);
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
                self.near(self.first_field, s & !FIELD)
            }
            Name | NameLv => {
                let l = s - self.first_local.unwrap();
                if l < 16 {
                    self.op(O_LOCALS + l as u8)
                } else {
                    self.op(O_LOCAL);
                    self.number(l as usize)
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
                self.number(ty as usize);
                if sizes.len() > 1 {
                    self.number(sizes.len())
                }
                self.many(&sizes)
            }
            ArrayInit => {
                let kids = self.kids(n);
                self.op(O_FILLED);
                self.number(ty as usize);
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
                self.number(ty as usize);
                self.many(&[a, b, d])
            }
            SwitchExpr => {
                self.op(O_CHOOSE + paren);
                self.number(ty as usize);
                self.switch(n)
            }
            Cast => {
                self.op(O_CAST);
                self.number(ty as usize);
                self.code(n - 1)
            }
            InstanceOf => {
                self.op(O_IS);
                self.number(c.ty[n - 1] as usize);
                self.code(c.p.tree.before(n - 1))
            }
            _ => self.statement(n, kind),
        }
    }
    fn constant(&mut self, ty: Ty, v: Value) {
        match v {
            Value::Int(v) if ty == T_INT && (-1..17).contains(&v) => self.op((O_NUMBER as i32 + v + 1) as u8),
            Value::Int(v) => {
                match ty {
                    T_INT => self.op(O_INT),
                    T_CHAR => {
                        self.op(O_CHAR);
                        return self.number(v as usize);
                    }
                    _ => {
                        self.op(O_SMALL);
                        self.number(ty as usize)
                    }
                }
                signed(self.out, v as i64)
            }
            Value::Long(v) => {
                self.op(O_LONG);
                signed(self.out, v)
            }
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
                text(self.out, &self.c.p.values.strings[s as usize])
            }
        }
    }
    fn call(&mut self, n: usize) {
        let c = self.c;
        let m = c.sym[n];
        let args = self.kids(n - 1);
        let spread = c.marks[n] & SPREAD;
        assert!(c.marks[n] & IO == 0);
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
        self.near(self.first_method, m);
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
                    // Its number comes first here, but the checker gives it after those in the values.
                    let within = c.sym[kids[1] + 1 - c.p.tree.size(kids[1])..=kids[1]].len();
                    assert!((kids[1] + 1 - within..=kids[1]).all(|k| c.kind(k) != VarDecl));
                    w.first_local.get_or_insert(c.sym[kids[0]]);
                    w.name(l.name);
                    w.number(l.ty as usize);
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
