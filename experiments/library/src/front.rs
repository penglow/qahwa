//! Lexer and parser for "erased Java": Java without generics, lambdas, switch or nested classes.
//! Real Java programs written with raw types and casts fit in it, so results can be compared with the JDK.

pub type R<T> = Result<T, String>;

#[derive(Clone, Copy, PartialEq, Debug)]
pub enum K { Ident, Int, Long, Double, Char, Str, Op, Eof }

#[derive(Clone, Copy, Debug)]
pub struct Tok { pub k: K, pub start: u32, pub end: u32 }

pub fn lex(src: &str) -> R<Vec<Tok>> {
    let b = src.as_bytes();
    let mut v = Vec::with_capacity(b.len() / 4);
    let mut i = 0;
    let at = |i: usize| b.get(i).copied().unwrap_or(0);
    loop {
        while at(i).is_ascii_whitespace() { i += 1 }
        let s = i;
        let c = at(i);
        let k = if c == 0 { K::Eof }
        else if c == b'/' && at(i + 1) == b'/' { while i < b.len() && b[i] != b'\n' { i += 1 } continue }
        else if c == b'/' && at(i + 1) == b'*' {
            i += 2;
            while i < b.len() && !(b[i] == b'*' && at(i + 1) == b'/') { i += 1 }
            i += 2;
            continue
        }
        else if c.is_ascii_alphabetic() || c == b'_' || c == b'$' {
            while at(i).is_ascii_alphanumeric() || at(i) == b'_' || at(i) == b'$' { i += 1 }
            K::Ident
        }
        else if c.is_ascii_digit() {
            let hex = c == b'0' && (at(i + 1) | 32) == b'x';
            if hex { i += 2 }
            let mut k = K::Int;
            loop {
                let d = at(i);
                if d.is_ascii_digit() || d == b'_' || hex && d.is_ascii_hexdigit() { i += 1 }
                else if !hex && (d == b'.' && at(i + 1).is_ascii_digit()) { k = K::Double; i += 1 }
                else if !hex && (d | 32) == b'e' { k = K::Double; i += 1; if at(i) == b'-' || at(i) == b'+' { i += 1 } }
                else if (d | 32) == b'l' { k = K::Long; i += 1; break }
                else { break }
            }
            k
        }
        else if c == b'"' || c == b'\'' {
            i += 1;
            while at(i) != c { if at(i) == b'\\' { i += 1 } if i >= b.len() { return Err("open literal".into()) } i += 1 }
            i += 1;
            if c == b'"' { K::Str } else { K::Char }
        }
        else {
            const OPS: [&str; 26] = [">>>=", "<<=", ">>=", ">>>", "==", "!=", "<=", ">=", "&&", "||", "++", "--", "+=", "-=", "*=",
                "/=", "%=", "&=", "|=", "^=", "<<", ">>", "->", "::", "...", "@"];
            i += OPS.iter().find(|o| b[i..].starts_with(o.as_bytes())).map_or(1, |o| o.len());
            K::Op
        };
        v.push(Tok { k, start: s as u32, end: i as u32 });
        if k == K::Eof { return Ok(v) }
    }
}

#[derive(Clone, Debug)]
pub struct TypeName { pub name: String, pub dims: u8 }

#[derive(Debug)]
pub enum E {
    Int(i32), Long(i64), Double(f64), Char(u16), Str(Vec<u16>), Null, Bool(bool), This,
    Name(String),
    Field(Box<E>, String),
    Index(Box<E>, Box<E>),
    Call(Option<Box<E>>, String, Vec<E>),
    SuperCall(String, Vec<E>),
    New(String, Vec<E>),
    NewArr(TypeName, Box<E>),
    ArrLit(TypeName, Vec<E>),
    Un(u8, Box<E>),
    Bin(&'static str, Box<E>, Box<E>),
    Cond(Box<E>, Box<E>, Box<E>),
    /// operator without '=' ("" for plain), target, value
    Assign(&'static str, Box<E>, Box<E>),
    /// +1/-1, prefix?, target
    Inc(i8, bool, Box<E>),
    Cast(TypeName, Box<E>),
    InstOf(Box<E>, TypeName),
}

#[derive(Debug)]
pub enum S {
    Expr(E),
    Local(TypeName, Vec<(String, u8, Option<E>)>),
    If(E, Box<S>, Option<Box<S>>),
    While(E, Box<S>),
    Do(Box<S>, E),
    For(Vec<S>, Option<E>, Vec<S>, Box<S>),
    Each(TypeName, String, E, Box<S>),
    Block(Vec<S>),
    Return(Option<E>),
    Break(Option<String>),
    Continue(Option<String>),
    Label(String, Box<S>),
    Throw(E),
    Try(Box<S>, Vec<(TypeName, String, S)>),
    /// this(...) or super(...)
    Ctor(bool, Vec<E>),
}

#[derive(Debug)]
pub struct MethodDecl { pub flags: u8, pub ret: TypeName, pub name: String, pub params: Vec<(TypeName, String)>, pub body: Option<Vec<S>> }
#[derive(Debug)]
pub struct FieldDecl { pub flags: u8, pub ty: TypeName, pub name: String, pub init: Option<E> }
#[derive(Debug)]
pub struct ClassDecl {
    pub name: String, pub iface: bool, pub flags: u8, pub sup: Option<String>, pub ifs: Vec<String>,
    pub fields: Vec<FieldDecl>, pub methods: Vec<MethodDecl>,
}
pub const STATIC: u8 = 1;
pub const ABSTRACT: u8 = 2;
pub const NATIVE: u8 = 4;
pub const FINAL: u8 = 8;
pub const CTOR: u8 = 16;

struct P<'a> { src: &'a str, t: Vec<Tok>, i: usize, depth: u32 }

const PRIMS: [&str; 6] = ["boolean", "byte", "char", "int", "long", "double"];

pub fn parse(src: &str) -> R<Vec<ClassDecl>> {
    let mut p = P { src, t: lex(src)?, i: 0, depth: 0 };
    let mut out = vec![];
    while p.t[p.i].k != K::Eof {
        if p.is("import") { while !p.eat(";") { p.i += 1 } continue }
        out.push(p.class()?);
    }
    Ok(out)
}

impl<'a> P<'a> {
    fn s(&self) -> &'a str { let t = self.t[self.i]; &self.src[t.start as usize..t.end as usize] }
    fn at(&self, n: usize) -> &'a str { let t = self.t[(self.i + n).min(self.t.len() - 1)]; &self.src[t.start as usize..t.end as usize] }
    fn is(&self, x: &str) -> bool { self.s() == x }
    fn eat(&mut self, x: &str) -> bool { let y = self.is(x); if y { self.i += 1 } y }
    fn want(&mut self, x: &str) -> R<()> { if self.eat(x) { Ok(()) } else { self.err(x) } }
    fn err<T>(&self, x: &str) -> R<T> {
        let line = self.src[..self.t[self.i].start as usize].bytes().filter(|b| *b == b'\n').count() + 1;
        Err(format!("line {line}: expected {x}, found '{}'", self.s()))
    }
    fn ident(&mut self) -> R<String> {
        if self.t[self.i].k != K::Ident { return self.err("a name") }
        self.i += 1;
        Ok(self.at_back())
    }
    fn at_back(&self) -> String { let t = self.t[self.i - 1]; self.src[t.start as usize..t.end as usize].to_string() }
    fn ty(&mut self) -> R<TypeName> {
        let name = self.ident()?;
        let mut dims = 0;
        while self.is("[") && self.at(1) == "]" { self.i += 2; dims += 1 }
        Ok(TypeName { name, dims })
    }
    fn mods(&mut self) -> u8 {
        let mut f = 0;
        loop {
            match self.s() {
                "static" => f |= STATIC, "abstract" => f |= ABSTRACT, "native" => f |= NATIVE, "final" => f |= FINAL,
                "public" | "private" | "protected" | "default" => {}
                "@" => self.i += 1,
                _ => return f,
            }
            self.i += 1;
        }
    }
    fn class(&mut self) -> R<ClassDecl> {
        let flags = self.mods();
        let iface = self.is("interface");
        if !iface && !self.is("class") { return self.err("class or interface") }
        self.i += 1;
        let name = self.ident()?;
        let mut c = ClassDecl { name, iface, flags, sup: None, ifs: vec![], fields: vec![], methods: vec![] };
        if self.eat("extends") {
            let n = self.ident()?;
            if iface { c.ifs.push(n) } else { c.sup = Some(n) }
            while self.eat(",") { c.ifs.push(self.ident()?) }
        }
        if self.eat("implements") { loop { c.ifs.push(self.ident()?); if !self.eat(",") { break } } }
        self.want("{")?;
        while !self.eat("}") {
            let mut flags = self.mods();
            if self.is(&c.name) && self.at(1) == "(" {
                self.i += 1;
                let params = self.params()?;
                let body = Some(self.block()?);
                c.methods.push(MethodDecl { flags: flags | CTOR, ret: TypeName { name: "void".into(), dims: 0 }, name: "<init>".into(), params, body });
                continue
            }
            let ty = self.ty()?;
            let mut name = self.ident()?;
            if self.is("(") {
                let params = self.params()?;
                if self.eat("throws") { while !self.is("{") && !self.is(";") { self.i += 1 } }
                let body = if self.eat(";") { None } else { Some(self.block()?) };
                if body.is_none() && flags & NATIVE == 0 { flags |= ABSTRACT }
                c.methods.push(MethodDecl { flags, ret: ty, name, params, body });
                continue
            }
            loop {
                let init = if self.eat("=") { Some(self.init(&ty)?) } else { None };
                c.fields.push(FieldDecl { flags, ty: ty.clone(), name, init });
                if !self.eat(",") { break }
                name = self.ident()?;
            }
            self.want(";")?;
        }
        Ok(c)
    }
    fn params(&mut self) -> R<Vec<(TypeName, String)>> {
        self.want("(")?;
        let mut v = vec![];
        while !self.eat(")") { self.mods(); let t = self.ty()?; v.push((t, self.ident()?)); self.eat(","); }
        Ok(v)
    }
    fn init(&mut self, ty: &TypeName) -> R<E> {
        if self.is("{") { self.arr_lit(ty) } else { self.expr() }
    }
    fn arr_lit(&mut self, ty: &TypeName) -> R<E> {
        self.want("{")?;
        let el = TypeName { name: ty.name.clone(), dims: ty.dims - 1 };
        let mut v = vec![];
        while !self.eat("}") { v.push(self.init(&el)?); self.eat(","); }
        Ok(E::ArrLit(ty.clone(), v))
    }
    fn block(&mut self) -> R<Vec<S>> {
        self.want("{")?;
        let mut v = vec![];
        while !self.eat("}") { v.push(self.stmt()?) }
        Ok(v)
    }
    fn is_decl(&self) -> bool {
        let t = |n: usize| self.t[(self.i + n).min(self.t.len() - 1)].k;
        if t(0) != K::Ident { return false }
        if PRIMS.contains(&self.s()) { return true }
        let mut n = 1;
        while self.at(n) == "[" && self.at(n + 1) == "]" { n += 2 }
        t(n) == K::Ident && self.at(n) != "instanceof"
    }
    fn local(&mut self) -> R<S> {
        let ty = self.ty()?;
        let mut v = vec![];
        loop {
            let n = self.ident()?;
            let init = if self.eat("=") { Some(self.init(&ty)?) } else { None };
            v.push((n, 0, init));
            if !self.eat(",") { break }
        }
        Ok(S::Local(ty, v))
    }
    fn stmt(&mut self) -> R<S> {
        self.depth += 1;
        if self.depth > 200 { return self.err("less nesting") }
        let r = self.stmt0();
        self.depth -= 1;
        r
    }
    fn stmt0(&mut self) -> R<S> {
        let w = self.s();
        match w {
            "{" => return Ok(S::Block(self.block()?)),
            ";" => { self.i += 1; return Ok(S::Block(vec![])) }
            "if" => {
                self.i += 1;
                self.want("(")?; let c = self.expr()?; self.want(")")?;
                let a = self.stmt()?;
                let b = if self.eat("else") { Some(Box::new(self.stmt()?)) } else { None };
                return Ok(S::If(c, Box::new(a), b))
            }
            "while" => {
                self.i += 1;
                self.want("(")?; let c = self.expr()?; self.want(")")?;
                return Ok(S::While(c, Box::new(self.stmt()?)))
            }
            "do" => {
                self.i += 1;
                let b = self.stmt()?;
                self.want("while")?; self.want("(")?; let c = self.expr()?; self.want(")")?; self.want(";")?;
                return Ok(S::Do(Box::new(b), c))
            }
            "for" => {
                self.i += 1;
                self.want("(")?;
                self.mods();
                if self.is_decl() {
                    let save = self.i;
                    let ty = self.ty()?;
                    let n = self.ident()?;
                    if self.eat(":") {
                        let e = self.expr()?;
                        self.want(")")?;
                        return Ok(S::Each(ty, n, e, Box::new(self.stmt()?)))
                    }
                    self.i = save;
                }
                let mut init = vec![];
                if !self.is(";") {
                    if self.is_decl() { init.push(self.local()?) }
                    else { loop { init.push(S::Expr(self.expr()?)); if !self.eat(",") { break } } }
                }
                self.want(";")?;
                let c = if self.is(";") { None } else { Some(self.expr()?) };
                self.want(";")?;
                let mut up = vec![];
                while !self.eat(")") { up.push(S::Expr(self.expr()?)); self.eat(","); }
                return Ok(S::For(init, c, up, Box::new(self.stmt()?)))
            }
            "return" => {
                self.i += 1;
                let e = if self.is(";") { None } else { Some(self.expr()?) };
                self.want(";")?;
                return Ok(S::Return(e))
            }
            "break" | "continue" => {
                self.i += 1;
                let l = if self.is(";") { None } else { Some(self.ident()?) };
                self.want(";")?;
                return Ok(if w == "break" { S::Break(l) } else { S::Continue(l) })
            }
            "throw" => { self.i += 1; let e = self.expr()?; self.want(";")?; return Ok(S::Throw(e)) }
            "try" => {
                self.i += 1;
                let b = S::Block(self.block()?);
                let mut cs = vec![];
                while self.eat("catch") {
                    self.want("(")?; let t = self.ty()?; let n = self.ident()?; self.want(")")?;
                    cs.push((t, n, S::Block(self.block()?)));
                }
                return Ok(S::Try(Box::new(b), cs))
            }
            "this" | "super" if self.at(1) == "(" => {
                self.i += 1;
                let a = self.args()?;
                self.want(";")?;
                return Ok(S::Ctor(w == "super", a))
            }
            _ => {}
        }
        if self.t[self.i].k == K::Ident && self.at(1) == ":" {
            let l = self.ident()?;
            self.i += 1;
            return Ok(S::Label(l, Box::new(self.stmt()?)))
        }
        self.mods();
        let s = if self.is_decl() { self.local()? } else { S::Expr(self.expr()?) };
        self.want(";")?;
        Ok(s)
    }
    fn args(&mut self) -> R<Vec<E>> {
        self.want("(")?;
        let mut v = vec![];
        while !self.eat(")") { v.push(self.expr()?); if !self.is(")") { self.want(",")? } }
        Ok(v)
    }
    pub fn expr(&mut self) -> R<E> {
        self.depth += 1;
        if self.depth > 200 { return self.err("less nesting") }
        let l = self.bin(0)?;
        let r = if self.eat("?") {
            let a = self.expr()?;
            self.want(":")?;
            E::Cond(Box::new(l), Box::new(a), Box::new(self.expr()?))
        } else {
            const AS: [(&str, &str); 12] = [("=", ""), ("+=", "+"), ("-=", "-"), ("*=", "*"), ("/=", "/"), ("%=", "%"), ("&=", "&"),
                ("|=", "|"), ("^=", "^"), ("<<=", "<<"), (">>=", ">>"), (">>>=", ">>>")];
            match AS.iter().find(|a| self.is(a.0)) {
                Some(a) => { self.i += 1; E::Assign(a.1, Box::new(l), Box::new(self.expr()?)) }
                None => l,
            }
        };
        self.depth -= 1;
        Ok(r)
    }
    fn bin(&mut self, min: u8) -> R<E> {
        let mut l = self.unary()?;
        loop {
            const T: [(&str, u8); 20] = [("||", 1), ("&&", 2), ("|", 3), ("^", 4), ("&", 5), ("==", 6), ("!=", 6), ("<", 7), (">", 7),
                ("<=", 7), (">=", 7), ("instanceof", 7), ("<<", 8), (">>", 8), (">>>", 8), ("+", 9), ("-", 9), ("*", 10), ("/", 10), ("%", 10)];
            let Some(&(op, p)) = T.iter().find(|t| self.is(t.0)) else { return Ok(l) };
            if p <= min || self.t[self.i].k == K::Str { return Ok(l) }
            self.i += 1;
            l = if op == "instanceof" { E::InstOf(Box::new(l), self.ty()?) }
            else { E::Bin(op, Box::new(l), Box::new(self.bin(p)?)) };
        }
    }
    fn unary(&mut self) -> R<E> {
        self.depth += 1;
        if self.depth > 200 { return self.err("less nesting") }
        let r = self.unary0();
        self.depth -= 1;
        r
    }
    fn unary0(&mut self) -> R<E> {
        if self.t[self.i].k == K::Op {
            let o = self.s();
            match o {
                "-" | "+" | "!" | "~" => {
                    self.i += 1;
                    if o == "-" && matches!(self.t[self.i].k, K::Int | K::Long) && self.at(1) != "." {
                        let text = format!("-{}", self.s());
                        let k = self.t[self.i].k;
                        self.i += 1;
                        return number(&text, k)
                    }
                    let e = self.unary()?;
                    return Ok(if o == "+" { e } else { E::Un(o.as_bytes()[0], Box::new(e)) })
                }
                "++" | "--" => { self.i += 1; return Ok(E::Inc(if o == "++" { 1 } else { -1 }, true, Box::new(self.unary()?))) }
                "(" if self.t[self.i + 1].k == K::Ident => {
                    let mut n = 2;
                    while self.at(n) == "[" && self.at(n + 1) == "]" { n += 2 }
                    let prim = PRIMS.contains(&self.at(1));
                    let after = self.t[(self.i + n + 1).min(self.t.len() - 1)].k;
                    if self.at(n) == ")" && (prim || !matches!(after, K::Op | K::Eof) && self.at(n + 1) != "instanceof" || matches!(self.at(n + 1), "(" | "!" | "~")) {
                        self.i += 1;
                        let t = self.ty()?;
                        self.i += 1;
                        return Ok(E::Cast(t, Box::new(self.unary()?)))
                    }
                }
                _ => {}
            }
        }
        let mut e = self.primary()?;
        loop {
            if self.eat(".") {
                let n = self.ident()?;
                e = if self.is("(") { let a = self.args()?; E::Call(Some(Box::new(e)), n, a) } else { E::Field(Box::new(e), n) };
            } else if self.eat("[") {
                let i = self.expr()?;
                self.want("]")?;
                e = E::Index(Box::new(e), Box::new(i));
            } else if self.is("++") || self.is("--") {
                let d = if self.is("++") { 1 } else { -1 };
                self.i += 1;
                e = E::Inc(d, false, Box::new(e));
            } else { return Ok(e) }
        }
    }
    fn primary(&mut self) -> R<E> {
        let t = self.t[self.i];
        let s = self.s();
        self.i += 1;
        Ok(match t.k {
            K::Int | K::Long | K::Double => return number(s, t.k),
            K::Char => E::Char(unescape(&s[1..s.len() - 1])[0]),
            K::Str => E::Str(unescape(&s[1..s.len() - 1])),
            K::Op if s == "(" => { let e = self.expr()?; self.want(")")?; e }
            K::Ident => match s {
                "true" => E::Bool(true), "false" => E::Bool(false), "null" => E::Null, "this" => E::This,
                "super" => { self.want(".")?; let n = self.ident()?; E::SuperCall(n, self.args()?) }
                "new" => {
                    let name = self.ident()?;
                    if self.is("(") { return Ok(E::New(name, self.args()?)) }
                    if self.at(1) == "]" {
                        let mut dims = 0;
                        while self.eat("[") { self.want("]")?; dims += 1 }
                        return self.arr_lit(&TypeName { name, dims })
                    }
                    self.want("[")?;
                    let n = self.expr()?;
                    self.want("]")?;
                    let mut dims = 1;
                    while self.is("[") && self.at(1) == "]" { self.i += 2; dims += 1 }
                    E::NewArr(TypeName { name, dims }, Box::new(n))
                }
                _ if self.is("(") => E::Call(None, s.to_string(), self.args()?),
                _ => E::Name(s.to_string()),
            },
            _ => { self.i -= 1; return self.err("an expression") }
        })
    }
}

fn number(s: &str, k: K) -> R<E> {
    let t = s.replace('_', "");
    let (neg, u) = match t.strip_prefix('-') { Some(r) => (true, r), None => (false, &t[..]) };
    if k == K::Double { return u.parse().map(E::Double).map_err(|e| e.to_string()) }
    let u = u.trim_end_matches(['l', 'L']);
    let v = match u.strip_prefix("0x").or(u.strip_prefix("0X")) { Some(h) => u64::from_str_radix(h, 16), None => u.parse() }.map_err(|e| e.to_string())?;
    let v = if neg { (v as i64).wrapping_neg() } else { v as i64 };
    Ok(if k == K::Long { E::Long(v) } else { E::Int(v as i32) })
}

fn unescape(s: &str) -> Vec<u16> {
    let mut out = vec![];
    let mut it = s.chars();
    while let Some(c) = it.next() {
        let c = if c != '\\' { c } else {
            match it.next().unwrap_or('\\') {
                'n' => '\n', 't' => '\t', 'r' => '\r', '0' => '\0', 'b' => '\u{8}', 'f' => '\u{c}',
                'u' => { let h: String = it.by_ref().take(4).collect(); out.push(u16::from_str_radix(&h, 16).unwrap_or(0)); continue }
                o => o,
            }
        };
        let mut b = [0; 2];
        out.extend_from_slice(c.encode_utf16(&mut b));
    }
    out
}
