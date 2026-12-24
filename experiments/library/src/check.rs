//! Names, types and conversions. Writes each method as a typed tree in dense preorder bytes.
use crate::front::*;
use crate::world::*;

/// Tree node numbers. Operands are varints unless noted; children follow in order.
pub mod n {
    pub const ICONST: u8 = 0; // signed
    pub const LCONST: u8 = 1; // signed
    pub const DCONST: u8 = 2; // 8 bytes
    pub const STR: u8 = 3;
    pub const NULL: u8 = 4;
    pub const LOCAL: u8 = 5;
    pub const GETF: u8 = 6;
    pub const GETS: u8 = 7;
    pub const ALEN: u8 = 8;
    pub const AGET: u8 = 9; // kind
    pub const BIN: u8 = 10; // wasm opcode
    pub const UN: u8 = 11; // wasm opcode
    pub const AND: u8 = 12;
    pub const OR: u8 = 13;
    pub const COND: u8 = 14; // value type
    // Stores: target, then want (0 nothing, 1 the new value, 2 the old value)
    pub const SETL: u8 = 15;
    pub const SETF: u8 = 16;
    pub const SETS: u8 = 17;
    pub const SETA: u8 = 18;
    // The same, but the value contains OLD, the value read from the target
    pub const UPDL: u8 = 19;
    pub const UPDF: u8 = 20;
    pub const UPDS: u8 = 21;
    pub const UPDA: u8 = 22;
    pub const OLD: u8 = 23;
    pub const CALL: u8 = 24; // static or special
    pub const VCALL: u8 = 25;
    pub const NEW: u8 = 26; // constructor
    pub const NEWARR: u8 = 27; // kind
    pub const ARRLIT: u8 = 28; // kind, count
    pub const CAST: u8 = 29;
    pub const UCAST: u8 = 30; // known to succeed
    pub const INSTOF: u8 = 31;
    pub const CONCAT: u8 = 32; // count, then (type, child)
    pub const DROP: u8 = 33;
    pub const EXPR: u8 = 34;
    pub const IF: u8 = 35;
    pub const IFELSE: u8 = 36;
    pub const WHILE: u8 = 37; // flags: 1 has continue, 2 no condition; cond, body, update
    pub const DO: u8 = 38; // flags
    pub const BLOCK: u8 = 39; // count
    pub const RET: u8 = 40;
    pub const RETV: u8 = 41;
    pub const BREAK: u8 = 42; // loops to leave
    pub const CONTINUE: u8 = 43;
    pub const THROW: u8 = 44;
    pub const TRY: u8 = 45; // catch count; body, then (cast code, local, body)
    pub const NOP: u8 = 46;
    pub const RANGE: u8 = 47;
}
pub const IS_NULL: u8 = 0xD1;
pub const REF_EQ: u8 = 0xD3;

pub struct Checker<'w> {
    pub w: &'w mut World,
    o: Vec<u8>,
    class: u32,
    is_static: bool,
    ret: Ty,
    scope: Vec<(String, Ty, u32)>,
    locals: Vec<u32>,
    nparams: u32,
    /// label, position of the loop's flag byte
    loops: Vec<(Option<String>, usize)>,
}

type Pending<'a> = (u32, u32, &'a ClassDecl, usize); // method, class, decl, index in decl.methods

/// Declare every class, then check every body.
pub fn compile(w: &mut World, decls: &[ClassDecl]) -> R<()> {
    let first = w.classes.len() as u32;
    for d in decls {
        let name = w.intern(&d.name);
        if w.class_of_name[name as usize] != NONE { return Err(format!("duplicate class {}", d.name)) }
        w.class_of_name[name as usize] = w.classes.len() as u32;
        w.classes.push(Class { name, sup: NONE, iface: d.iface, flags: d.flags | if d.iface { ABSTRACT } else { 0 }, clinit: NONE, ..Default::default() });
    }
    let mut todo: Vec<Pending> = vec![];
    for (k, d) in decls.iter().enumerate() {
        let c = first + k as u32;
        let find = |w: &World, n: &str| w.class(n).ok_or(format!("unknown class {n}"));
        if c != OBJECT { w.classes[c as usize].sup = match &d.sup { Some(s) => find(w, s)?, None => OBJECT } }
        for i in &d.ifs { let i = find(w, i)?; w.classes[c as usize].ifs.push(i) }
        for f in &d.fields {
            let ty = resolve_ty(w, &f.ty)?;
            let name = w.intern(&f.name);
            let konst = if f.flags & (STATIC | FINAL) == STATIC | FINAL {
                match (&f.init, ty) {
                    (Some(E::Int(v)), LONG) => Some(Konst::L(*v as i64)), (Some(E::Int(v)), DOUBLE) => Some(Konst::D(*v as f64)),
                    (Some(E::Int(v)), _) => Some(Konst::I(*v)), (Some(E::Long(v)), _) => Some(Konst::L(*v)),
                    (Some(E::Double(v)), _) => Some(Konst::D(*v)), (Some(E::Char(v)), _) => Some(Konst::I(*v as i32)),
                    (Some(E::Bool(v)), _) => Some(Konst::I(*v as i32)), (Some(E::Str(s)), _) => Some(Konst::S(w.string(s))),
                    _ => None,
                }
            } else { None };
            w.fields.push(Field { name, class: c, flags: f.flags, ty, konst });
            let id = w.fields.len() as u32 - 1;
            w.classes[c as usize].fields.push(id);
        }
        let mut add = |w: &mut World, name: &str, flags: u8, ret: Ty, params: Vec<Ty>| {
            let name = w.intern(name);
            let sel = w.selector(name, &params);
            w.methods.push(Method { name, class: c, flags, ret, params, sel });
            w.trees.push(vec![]);
            w.tokens.push(vec![]);
            let id = w.methods.len() as u32 - 1;
            w.classes[c as usize].methods.push(id);
            id
        };
        for (i, m) in d.methods.iter().enumerate() {
            let ret = resolve_ty(w, &m.ret)?;
            let params = m.params.iter().map(|p| resolve_ty(w, &p.0)).collect::<R<Vec<_>>>()?;
            let id = add(w, &m.name, m.flags, ret, params);
            if m.body.is_some() { todo.push((id, c, d, i)) }
        }
        if !d.iface && !d.methods.iter().any(|m| m.flags & CTOR != 0) { todo.push((add(w, "<init>", CTOR, VOID, vec![]), c, d, usize::MAX)) }
        if (0..d.fields.len()).any(|i| { let f = &w.fields[w.classes[c as usize].fields[i] as usize]; f.flags & STATIC != 0 && f.konst.is_none() && d.fields[i].init.is_some() }) {
            let id = add(w, "<clinit>", STATIC, VOID, vec![]);
            w.classes[c as usize].clinit = id;
            todo.push((id, c, d, usize::MAX - 1));
        }
    }
    let mut ck = Checker { w, o: vec![], class: 0, is_static: false, ret: VOID, scope: vec![], locals: vec![], nparams: 0, loops: vec![] };
    for (id, c, d, i) in todo {
        ck.method(id, c, d, i).map_err(|e| format!("{}.{}: {e}", d.name, ck.w.name(ck.w.methods[id as usize].name)))?;
    }
    Ok(())
}

fn resolve_ty(w: &World, t: &TypeName) -> R<Ty> {
    let b = match &t.name[..] {
        "void" => VOID, "boolean" => BOOL, "byte" => BYTE, "char" => CHAR, "int" => INT, "long" => LONG, "double" => DOUBLE,
        n => CLS + w.class(n).ok_or_else(|| format!("unknown type {n}"))?,
    };
    Ok(b + DIM * t.dims as u32)
}

const BOXES: [&str; 6] = ["Boolean", "Byte", "Character", "Integer", "Long", "Double"];
const UNBOX: [&str; 6] = ["booleanValue", "byteValue", "charValue", "intValue", "longValue", "doubleValue"];

impl Checker<'_> {
    fn op(&mut self, op: u8, a: &[u32]) { self.o.push(op); for v in a { w32(&mut self.o, *v) } }
    /// Put a node in front of what was written since p.
    fn wrap(&mut self, p: usize, op: u8, a: &[u32]) {
        let end = self.o.len();
        self.op(op, a);
        self.o[p..].rotate_left(end - p);
    }
    fn new_local(&mut self, t: Ty) -> u32 { self.locals.push(self.w.vt(t)); self.nparams + self.locals.len() as u32 - 1 }
    fn declare(&mut self, n: &str, t: Ty) -> R<u32> {
        if self.scope.iter().any(|s| s.0 == n) { return Err(format!("{n} is already defined")) }
        let l = self.new_local(t);
        self.scope.push((n.into(), t, l));
        Ok(l)
    }

    fn method(&mut self, id: u32, c: u32, d: &ClassDecl, i: usize) -> R<()> {
        self.o.clear(); self.scope.clear(); self.locals.clear(); self.loops.clear();
        let m = self.w.methods[id as usize].clone();
        self.class = c;
        self.is_static = m.flags & STATIC != 0;
        self.ret = m.ret;
        self.nparams = !self.is_static as u32;
        if let Some(md) = d.methods.get(i) {
            for (p, t) in md.params.iter().zip(&m.params) { self.scope.push((p.1.clone(), *t, self.nparams)); self.nparams += 1 }
        }
        let mut count = 0;
        let at = self.o.len();
        let body = d.methods.get(i).and_then(|m| m.body.as_ref());
        let clinit = i == usize::MAX - 1;
        let mut rest = body.map_or(&[][..], |b| &b[..]);
        if m.flags & CTOR != 0 && c != OBJECT {
            let mut inits = true;
            let args = match rest.first() {
                Some(S::Ctor(sup, a)) => { inits = *sup; rest = &rest[1..]; &a[..] }
                _ => &[],
            };
            let p = self.o.len();
            self.op(n::LOCAL, &[0]);
            let target = if inits { self.w.classes[c as usize].sup } else { c };
            self.call(target, "<init>", args, p, n::CALL)?;
            self.wrap(p, n::EXPR, &[]);
            count += 1;
            if inits { count += self.field_inits(c, d, 0)? }
        }
        if clinit { count += self.field_inits(c, d, STATIC)? }
        for s in rest { self.stmt(s)?; count += 1 }
        self.wrap(at, n::BLOCK, &[count]);
        // Header: the extra locals, as a count and one value type each.
        let mut t = vec![];
        w32(&mut t, self.locals.len() as u32);
        for l in &self.locals { w32(&mut t, *l) }
        t.extend_from_slice(&self.o);
        self.w.trees[id as usize] = t;
        Ok(())
    }
    fn field_inits(&mut self, c: u32, d: &ClassDecl, st: u8) -> R<u32> {
        let mut count = 0;
        for (k, f) in d.fields.iter().enumerate() {
            let id = self.w.classes[c as usize].fields[k];
            let fd = self.w.fields[id as usize].clone();
            let Some(e) = &f.init else { continue };
            if fd.flags & STATIC != st || fd.konst.is_some() { continue }
            let p = self.o.len();
            if st == 0 { self.op(n::LOCAL, &[0]) }
            self.ex_to(e, fd.ty)?;
            self.wrap(p, if st == 0 { n::SETF } else { n::SETS }, &[id, 0]);
            self.wrap(p, n::EXPR, &[]);
            count += 1;
        }
        Ok(count)
    }

    fn stmts(&mut self, v: &[S]) -> R<()> {
        let p = self.o.len();
        let mark = self.scope.len();
        for s in v { self.stmt(s)? }
        self.scope.truncate(mark);
        self.wrap(p, n::BLOCK, &[v.len() as u32]);
        Ok(())
    }
    fn effect(&mut self, e: &E) -> R<()> {
        let p = self.o.len();
        let t = self.ex(e, false)?;
        self.wrap(p, if t == VOID { n::EXPR } else { n::DROP }, &[]);
        Ok(())
    }
    fn cond(&mut self, e: &E) -> R<()> { self.ex_to(e, BOOL) }
    fn in_loop(&mut self, label: Option<String>, body: &S, op: u8, f: impl FnOnce(&mut Self, &S) -> R<()>) -> R<()> {
        self.o.push(op);
        self.loops.push((label, self.o.len()));
        self.o.push(0);
        f(self, body)?;
        self.loops.pop();
        Ok(())
    }
    fn stmt(&mut self, s: &S) -> R<()> { self.labeled(s, None) }
    fn labeled(&mut self, s: &S, label: Option<String>) -> R<()> {
        match s {
            S::Expr(e) => self.effect(e)?,
            S::Local(t, v) => {
                let t = resolve_ty(self.w, t)?;
                let p = self.o.len();
                for (name, _, init) in v {
                    let q = self.o.len();
                    // A local in a loop starts fresh each time only if it has a value, as Java requires before use.
                    let l = self.declare(name, t)?;
                    match init {
                        Some(e) => { self.ex_to(e, t)?; self.wrap(q, n::SETL, &[l, 0]); self.wrap(q, n::EXPR, &[]) }
                        None => self.o.push(n::NOP),
                    }
                }
                if v.len() != 1 { self.wrap(p, n::BLOCK, &[v.len() as u32]) }
            }
            S::If(c, a, b) => {
                self.o.push(if b.is_some() { n::IFELSE } else { n::IF });
                self.cond(c)?;
                self.scoped(a)?;
                if let Some(b) = b { self.scoped(b)? }
            }
            S::While(c, b) => self.in_loop(label, b, n::WHILE, |s, b| { s.loop_cond(Some(c))?; s.scoped(b)?; s.o.push(n::NOP); Ok(()) })?,
            S::Do(b, c) => self.in_loop(label, b, n::DO, |s, b| { s.scoped(b)?; s.cond(c) })?,
            S::For(init, c, up, b) => {
                let mark = self.scope.len();
                self.o.push(n::BLOCK);
                w32(&mut self.o, init.len() as u32 + 1);
                for i in init { self.stmt(i)? }
                self.in_loop(label, b, n::WHILE, |s, b| {
                    s.loop_cond(c.as_ref())?;
                    s.scoped(b)?;
                    if up.len() == 1 { s.stmt(&up[0]) } else { s.stmts(up) }
                })?;
                self.scope.truncate(mark);
            }
            S::Each(t, name, e, b) => {
                let mark = self.scope.len();
                let t = resolve_ty(self.w, t)?;
                self.o.extend([n::BLOCK, 2]);
                let p = self.o.len();
                let et = self.ex(e, true)?;
                if dims(et) > 0 {
                    let a = self.new_local(et);
                    let i = self.new_local(INT);
                    self.wrap(p, n::SETL, &[a, 0]);
                    self.wrap(p, n::EXPR, &[]);
                    self.wrap(p, n::BLOCK, &[2]);
                    self.o.extend([n::EXPR, n::SETL]);
                    w32(&mut self.o, i);
                    self.o.extend([0, n::ICONST, 0]);
                    self.in_loop(label, b, n::WHILE, |s, b| {
                        s.op(n::BIN, &[0x48]);
                        s.op(n::LOCAL, &[i]);
                        s.o.push(n::ALEN);
                        s.op(n::LOCAL, &[a]);
                        s.op(n::BLOCK, &[2]);
                        let q = s.o.len();
                        s.op(n::AGET, &[kind(et - DIM)]);
                        s.op(n::LOCAL, &[a]);
                        s.op(n::LOCAL, &[i]);
                        s.elem_cast(q, et - DIM);
                        s.conv(q, et - DIM, t, false)?;
                        let l = s.declare(name, t)?;
                        s.wrap(q, n::SETL, &[l, 0]);
                        s.wrap(q, n::EXPR, &[]);
                        s.scoped(b)?;
                        s.o.push(n::EXPR);
                        s.op(n::UPDL, &[i, 0]);
                        s.o.extend([n::BIN, 0x6A, n::OLD, n::ICONST, 1]);
                        Ok(())
                    })?;
                } else {
                    let it = CLS + self.w.class("Iterator").ok_or("no Iterator")?;
                    let l = self.new_local(it);
                    self.call(et - CLS, "iterator", &[], p, n::VCALL)?;
                    self.wrap(p, n::SETL, &[l, 0]);
                    self.wrap(p, n::EXPR, &[]);
                    self.in_loop(label, b, n::WHILE, |s, b| {
                        let q = s.o.len();
                        s.op(n::LOCAL, &[l]);
                        s.call(it - CLS, "hasNext", &[], q, n::VCALL)?;
                        s.op(n::BLOCK, &[2]);
                        let q = s.o.len();
                        s.op(n::LOCAL, &[l]);
                        let nt = s.call(it - CLS, "next", &[], q, n::VCALL)?;
                        s.conv(q, nt, t, true)?;
                        let x = s.declare(name, t)?;
                        s.wrap(q, n::SETL, &[x, 0]);
                        s.wrap(q, n::EXPR, &[]);
                        s.scoped(b)?;
                        s.o.push(n::NOP);
                        Ok(())
                    })?;
                }
                self.scope.truncate(mark);
            }
            S::Block(v) => self.stmts(v)?,
            S::Return(None) => self.o.push(n::RET),
            S::Return(Some(e)) => { self.o.push(n::RETV); self.ex_to(e, self.ret)? }
            S::Break(l) => { let k = self.find_loop(l)?; self.op(n::BREAK, &[k]) }
            S::Continue(l) => {
                let k = self.find_loop(l)?;
                let at = self.loops[self.loops.len() - 1 - k as usize].1;
                self.o[at] |= 1;
                self.op(n::CONTINUE, &[k]);
            }
            S::Label(l, b) => self.labeled(b, Some(l.clone()))?,
            S::Throw(e) => { self.o.push(n::THROW); self.ex(e, true)?; }
            S::Try(b, cs) => {
                self.op(n::TRY, &[cs.len() as u32]);
                self.scoped(b)?;
                for (t, name, b) in cs {
                    let t = resolve_ty(self.w, t)?;
                    let mark = self.scope.len();
                    let l = self.declare(name, t)?;
                    let code = self.w.cast_code(t);
                    w32(&mut self.o, code);
                    w32(&mut self.o, l);
                    self.stmt(b)?;
                    self.scope.truncate(mark);
                }
            }
            S::Ctor(..) => return Err("constructor call must come first".into()),
        }
        Ok(())
    }
    fn scoped(&mut self, s: &S) -> R<()> { let m = self.scope.len(); self.stmt(s)?; self.scope.truncate(m); Ok(()) }
    fn loop_cond(&mut self, c: Option<&E>) -> R<()> {
        match c {
            None | Some(E::Bool(true)) => { let at = self.loops.last().unwrap().1; self.o[at] |= 2; Ok(()) }
            Some(c) => self.cond(c),
        }
    }
    fn find_loop(&self, l: &Option<String>) -> R<u32> {
        let r = match l { None => if self.loops.is_empty() { None } else { Some(0) }, Some(_) => self.loops.iter().rev().position(|x| x.0 == *l) };
        r.map(|x| x as u32).ok_or("no such loop".into())
    }

    /// Check an expression and convert it to a type, as an assignment would.
    fn ex_to(&mut self, e: &E, t: Ty) -> R<()> {
        let p = self.o.len();
        let f = self.ex(e, true)?;
        if matches!(e, E::Int(_) | E::Char(_)) && matches!(t, BYTE | CHAR) { return Ok(()) }
        self.conv(p, f, t, false)
    }
    fn numeric(&mut self, p: usize, f: Ty, t: Ty) {
        let f1 = if f < INT { INT } else { f };
        let t1 = if t < INT { INT } else { t };
        let op = match (f1, t1) {
            (INT, LONG) => 0xAC, (INT, DOUBLE) => 0xB7, (LONG, DOUBLE) => 0xB9, (LONG, INT) => 0xA7,
            (DOUBLE, INT) => 0xFE, (DOUBLE, LONG) => 0xFF, // saturating, which is what Java specifies
            _ => 0,
        };
        if op != 0 { self.wrap(p, n::UN, &[op]) }
        if t == BYTE && f != BYTE { self.wrap(p, n::UN, &[0xC0]) }
        if t == CHAR && f != CHAR { self.wrap(p, n::BIN, &[0x71]); self.o.push(n::ICONST); s64(&mut self.o, 0xFFFF) }
    }
    fn assignable(&self, f: Ty, t: Ty) -> bool {
        f == t
            || f < NULL && t < NULL && f != BOOL && t != BOOL && f != VOID && f < t && t >= INT
            || f == NULL && t >= NULL
            || is_ref(f) && is_ref(t) && f != NULL && t != NULL && (t == CLS + OBJECT
                || dims(f) == 0 && dims(t) == 0 && self.w.subclass(f - CLS, t - CLS)
                || dims(f) > 0 && dims(t) > 0 && f - DIM >= CLS && t - DIM >= CLS && self.assignable(f - DIM, t - DIM))
    }
    fn boxed(&self, t: Ty) -> R<u32> { self.w.class(BOXES[t as usize - 1]).ok_or("no box class".into()) }
    fn unboxed(&self, t: Ty) -> Option<Ty> {
        if t < CLS || dims(t) > 0 { return None }
        let name = self.w.name(self.w.classes[(t - CLS) as usize].name);
        BOXES.iter().position(|b| *b == name).map(|i| i as Ty + 1)
    }
    fn conv(&mut self, p: usize, f: Ty, t: Ty, cast: bool) -> R<()> {
        if f == t { return Ok(()) }
        if f == VOID { return Err("a void value is used".into()) }
        if f < NULL && t < NULL {
            if (f == BOOL) != (t == BOOL) || !cast && !self.assignable(f, t) { return Err(self.mismatch(f, t)) }
            self.numeric(p, f, t);
        } else if f < NULL {
            let b = self.boxed(f)?;
            if !self.assignable(CLS + b, t) { return Err(self.mismatch(f, t)) }
            let m = self.find_method(b, "valueOf", &[f])?;
            self.wrap(p, n::CALL, &[m]);
        } else if t < NULL {
            let (from, prim) = match self.unboxed(f) { Some(u) => (f, u), None if cast => (CLS + self.boxed(t)?, t), None => return Err(self.mismatch(f, t)) };
            if from != f { let c = self.w.cast_code(from); self.wrap(p, n::CAST, &[c]) }
            let m = self.find_method(from - CLS, UNBOX[prim as usize - 1], &[])?;
            self.wrap(p, n::VCALL, &[m]);
            self.conv(p, prim, t, cast)?;
        } else if !self.assignable(f, t) {
            if !cast { return Err(self.mismatch(f, t)) }
            let c = self.w.cast_code(t);
            self.wrap(p, n::CAST, &[c]);
        }
        Ok(())
    }
    fn tyname(&self, t: Ty) -> String {
        const P: [&str; 8] = ["void", "boolean", "byte", "char", "int", "long", "double", "null"];
        let b = base(t);
        let mut s = if b < CLS { P[b as usize].to_string() } else { self.w.name(self.w.classes[(b - CLS) as usize].name).to_string() };
        for _ in 0..dims(t) { s += "[]" }
        s
    }
    fn mismatch(&self, f: Ty, t: Ty) -> String { format!("incompatible types: {} cannot be converted to {}", self.tyname(f), self.tyname(t)) }

    fn candidates(&self, c: u32, name: u32, out: &mut Vec<u32>) {
        let k = &self.w.classes[c as usize];
        for m in &k.methods { if self.w.methods[*m as usize].name == name && !out.iter().any(|o| self.w.methods[*o as usize].sel == self.w.methods[*m as usize].sel) { out.push(*m) } }
        if k.sup != NONE { self.candidates(k.sup, name, out) }
        for i in &k.ifs { self.candidates(*i, name, out) }
        if k.iface { self.candidates(OBJECT, name, out) }
    }
    fn find_method(&self, c: u32, name: &str, args: &[Ty]) -> R<u32> {
        let none = || format!("cannot find method {}.{name}({})", self.w.name(self.w.classes[c as usize].name), args.iter().map(|a| self.tyname(*a)).collect::<Vec<_>>().join(","));
        let id = self.w.find_name(name).ok_or_else(none)?;
        let mut v = vec![];
        if name == "<init>" { v.extend(self.w.classes[c as usize].methods.iter().copied().filter(|m| self.w.methods[*m as usize].name == id)) }
        else { self.candidates(c, id, &mut v) }
        v.retain(|m| self.w.methods[*m as usize].params.len() == args.len());
        for boxing in [false, true] {
            let ok: Vec<u32> = v.iter().copied().filter(|m| self.w.methods[*m as usize].params.iter().zip(args).all(|(p, a)| {
                self.assignable(*a, *p) || boxing && (*a < NULL && self.boxed(*a).is_ok_and(|b| self.assignable(CLS + b, *p))
                    || self.unboxed(*a).is_some_and(|u| self.assignable(u, *p)))
            })).collect();
            let best = ok.iter().copied().find(|m| ok.iter().all(|o| self.w.methods[*m as usize].params.iter().zip(&self.w.methods[*o as usize].params).all(|(a, b)| self.assignable(*a, *b))));
            if let Some(b) = best { return Ok(b) }
            if !ok.is_empty() { return Err(format!("{name} is ambiguous")) }
        }
        Err(none())
    }
    /// The receiver, if any, is already written at p.
    fn call(&mut self, c: u32, name: &str, args: &[E], p: usize, op: u8) -> R<Ty> {
        let mut pos = [0usize; 16];
        let mut tys = [VOID; 16];
        if args.len() > 16 { return Err("too many arguments".into()) }
        for (i, a) in args.iter().enumerate() { pos[i] = self.o.len(); tys[i] = self.ex(a, true)? }
        let m = self.find_method(c, name, &tys[..args.len()])?;
        for i in (0..args.len()).rev() {
            let to = self.w.methods[m as usize].params[i];
            // Arguments after this one are already converted; a conversion may append, so set them aside.
            let tail = if i + 1 < args.len() && tys[i] != to { Some(self.o.split_off(pos[i + 1])) } else { None };
            self.conv(pos[i], tys[i], to, false)?;
            if let Some(t) = tail { self.o.extend_from_slice(&t) }
        }
        let k = &self.w.methods[m as usize];
        let (ret, st) = (k.ret, k.flags & STATIC != 0);
        let direct = st || op != n::VCALL;
        self.wrap(p, if op == n::NEW { n::NEW } else if direct { n::CALL } else { n::VCALL }, &[m]);
        Ok(ret)
    }
    fn find_field(&self, mut c: u32, name: &str) -> Option<u32> {
        let id = self.w.find_name(name)?;
        while c != NONE {
            let k = &self.w.classes[c as usize];
            if let Some(f) = k.fields.iter().find(|f| self.w.fields[**f as usize].name == id) { return Some(*f) }
            for i in &k.ifs { if let Some(f) = self.find_field(*i, name) { return Some(f) } }
            c = k.sup;
        }
        None
    }
    fn local(&self, s: &str) -> Option<(Ty, u32)> { self.scope.iter().rev().find(|x| x.0 == s).map(|x| (x.1, x.2)) }
    /// A name that is a class, not a variable.
    fn as_class(&self, e: &E) -> Option<u32> {
        let E::Name(s) = e else { return None };
        if self.local(s).is_some() || self.find_field(self.class, s).is_some() { return None }
        self.w.class(s)
    }
    fn elem_cast(&mut self, p: usize, el: Ty) { if is_ref(el) && el != CLS + OBJECT { let c = self.w.cast_code(el); self.wrap(p, n::UCAST, &[c]) } }

    fn promote(&mut self, p: usize, a: Ty, q: usize, b: Ty) -> R<Ty> {
        let ua = self.unboxed(a).unwrap_or(a);
        let ub = self.unboxed(b).unwrap_or(b);
        if ua >= NULL || ub >= NULL || ua == VOID || ub == VOID { return Err("bad operand types".into()) }
        let t = if ua == BOOL && ub == BOOL { BOOL } else { ua.max(ub).max(INT) };
        self.conv(q, b, t, false)?;
        let tail = self.o.split_off(q);
        self.conv(p, a, t, false)?;
        self.o.extend_from_slice(&tail);
        Ok(t)
    }
    /// Both operands are written, at p and q.
    fn binary(&mut self, op: &str, p: usize, a: Ty, q: usize, b: Ty, divisor: Option<&E>) -> R<Ty> {
        if matches!(op, "<<" | ">>" | ">>>") {
            let t = self.unboxed(a).unwrap_or(a).max(INT);
            self.conv(q, b, if t == LONG && b != LONG { LONG } else if t == LONG { b } else { INT }, true)?;
            let tail = self.o.split_off(q);
            self.conv(p, a, t, false)?;
            self.o.extend_from_slice(&tail);
            let k = match op { "<<" => 0, ">>" => 1, _ => 2 };
            self.wrap(p, n::BIN, &[if t == LONG { 0x86 } else { 0x74 } + k]);
            return Ok(t)
        }
        let eq = matches!(op, "==" | "!=");
        if eq && is_ref(a) && is_ref(b) {
            self.wrap(p, n::BIN, &[REF_EQ as u32]);
            if op == "!=" { self.wrap(p, n::UN, &[0x45]) }
            return Ok(BOOL)
        }
        let t = self.promote(p, a, q, b)?;
        let i = ["==", "!=", "<", ">", "<=", ">="].iter().position(|o| *o == op);
        if let Some(i) = i {
            let code = match t { LONG => [0x51, 0x52, 0x53, 0x55, 0x57, 0x59][i], DOUBLE => 0x61 + i as u32, _ => [0x46, 0x47, 0x48, 0x4A, 0x4C, 0x4E][i] };
            self.wrap(p, n::BIN, &[code]);
            return Ok(BOOL)
        }
        let i = ["+", "-", "*", "/", "%", "&", "|", "^"].iter().position(|o| *o == op).ok_or("bad operator")?;
        if t == DOUBLE {
            if i == 4 { let m = self.find_method(self.w.class("Sys").unwrap(), "fmod", &[DOUBLE, DOUBLE])?; self.wrap(p, n::CALL, &[m]) }
            else if i > 4 { return Err("bad operand types".into()) }
            else { self.wrap(p, n::BIN, &[0xA0 + i as u32]) }
            return Ok(t)
        }
        let safe = matches!(divisor, Some(E::Int(v)) if *v != 0 && *v != -1) || matches!(divisor, Some(E::Long(v)) if *v != 0 && *v != -1);
        if (i == 3 || i == 4) && !safe {
            let m = self.find_method(self.w.class("Sys").unwrap(), if i == 3 { "div" } else { "rem" }, &[t, t])?;
            self.wrap(p, n::CALL, &[m]);
        } else {
            const I: [u32; 8] = [0x6A, 0x6B, 0x6C, 0x6D, 0x6F, 0x71, 0x72, 0x73];
            const L: [u32; 8] = [0x7C, 0x7D, 0x7E, 0x7F, 0x81, 0x83, 0x84, 0x85];
            self.wrap(p, n::BIN, &[if t == LONG { L[i] } else { I[i] }]);
        }
        Ok(t)
    }
    fn is_string(&self, t: Ty) -> bool { t == CLS + STRING }
    /// Flatten a + b + c into parts once the chain is known to be a String.
    fn concat(&mut self, e: &E, parts: &mut u32) -> R<()> {
        if let E::Bin("+", a, b) = e {
            let p = self.o.len();
            let ta = self.ex(a, true)?;
            self.o.truncate(p);
            let tb = self.ex(b, true)?;
            self.o.truncate(p);
            if self.is_string(ta) || self.is_string(tb) {
                if self.is_string(ta) { self.concat(a, parts)? } else { self.part(a, parts)? }
                return self.part(b, parts)
            }
        }
        self.part(e, parts)
    }
    fn part(&mut self, e: &E, parts: &mut u32) -> R<()> {
        *parts += 1;
        let p = self.o.len();
        let t = self.ex(e, true)?;
        // Which append to call: a primitive type, String, or anything else as Object.
        let code = if t < NULL { t } else if self.is_string(t) { CLS + STRING } else { CLS };
        self.wrap(p, code as u8, &[]);
        Ok(())
    }

    pub fn ex(&mut self, e: &E, want: bool) -> R<Ty> {
        let p = self.o.len();
        Ok(match e {
            E::Int(v) => { self.o.push(n::ICONST); s64(&mut self.o, *v as i64); INT }
            E::Char(v) => { self.o.push(n::ICONST); s64(&mut self.o, *v as i64); CHAR }
            E::Bool(v) => { self.o.extend([n::ICONST, *v as u8]); BOOL }
            E::Long(v) => { self.o.push(n::LCONST); s64(&mut self.o, *v); LONG }
            E::Double(v) => { self.o.push(n::DCONST); self.o.extend_from_slice(&v.to_le_bytes()); DOUBLE }
            E::Str(s) => { let i = self.w.string(s); self.op(n::STR, &[i]); CLS + STRING }
            E::Null => { self.o.push(n::NULL); NULL }
            E::This => { self.op(n::LOCAL, &[0]); CLS + self.class }
            E::Name(s) => {
                if let Some((t, l)) = self.local(s) { self.op(n::LOCAL, &[l]); return Ok(t) }
                let f = self.find_field(self.class, s).ok_or_else(|| format!("cannot find symbol {s}"))?;
                if self.w.fields[f as usize].flags & STATIC == 0 { if self.is_static { return Err(format!("{s} is not static")) } self.op(n::LOCAL, &[0]) }
                self.get_field(p, f)
            }
            E::Field(o, s) => {
                if let Some(c) = self.as_class(o) {
                    let f = self.find_field(c, s).ok_or_else(|| format!("cannot find symbol {s}"))?;
                    return Ok(self.get_field(p, f))
                }
                let t = self.ex(o, true)?;
                if dims(t) > 0 { self.wrap(p, n::ALEN, &[]); return Ok(INT) }
                if t < CLS { return Err("a primitive has no fields".into()) }
                let f = self.find_field(t - CLS, s).ok_or_else(|| format!("cannot find symbol {s}"))?;
                self.get_field(p, f)
            }
            E::Index(a, i) => {
                let t = self.ex(a, true)?;
                if dims(t) == 0 { return Err("array required".into()) }
                self.ex_to(i, INT)?;
                self.wrap(p, n::AGET, &[kind(t - DIM)]);
                self.elem_cast(p, t - DIM);
                t - DIM
            }
            E::Call(o, name, args) => match o {
                None => {
                    // Whether the target is static is only known after overload resolution, so try with a receiver.
                    if !self.is_static { self.op(n::LOCAL, &[0]) }
                    let t = self.call(self.class, name, args, p, n::VCALL)?;
                    self.fix_static(p)?;
                    t
                }
                Some(o) => {
                    if let Some(c) = self.as_class(o) { return self.call(c, name, args, p, n::CALL) }
                    let t = self.ex(o, true)?;
                    if t < CLS { return Err("a primitive has no methods".into()) }
                    if dims(t) > 0 {
                        // Arrays have only clone() here.
                        let m = self.find_method(self.w.class("Sys").unwrap(), "cloneArray", &[t])?;
                        self.wrap(p, n::CALL, &[m]);
                        let c = self.w.cast_code(t);
                        self.wrap(p, n::UCAST, &[c]);
                        return Ok(t)
                    }
                    self.call(t - CLS, name, args, p, n::VCALL)?
                }
            },
            E::SuperCall(name, args) => {
                self.op(n::LOCAL, &[0]);
                let k = &self.w.classes[self.class as usize];
                let c = if k.sup == OBJECT && !k.ifs.is_empty() && self.find_method(OBJECT, name, &[]).is_err() { k.ifs[0] } else { k.sup };
                self.call(c, name, args, p, n::CALL)?
            }
            E::New(name, args) => {
                let c = self.w.class(name).ok_or_else(|| format!("unknown class {name}"))?;
                if self.w.classes[c as usize].flags & ABSTRACT != 0 { return Err(format!("{name} is abstract")) }
                self.call(c, "<init>", args, p, n::NEW)?;
                CLS + c
            }
            E::NewArr(t, len) => {
                let t = resolve_ty(self.w, t)?;
                self.ex_to(len, INT)?;
                self.wrap(p, n::NEWARR, &[kind(t - DIM)]);
                t
            }
            E::ArrLit(t, v) => {
                let t = resolve_ty(self.w, t)?;
                for x in v { self.ex_to(x, t - DIM)? }
                self.wrap(p, n::ARRLIT, &[kind(t - DIM), v.len() as u32]);
                t
            }
            E::Un(b'!', a) => { self.ex_to(a, BOOL)?; self.wrap(p, n::UN, &[0x45]); BOOL }
            E::Un(op, a) => {
                let f = self.ex(a, true)?;
                let t = self.unboxed(f).unwrap_or(f).max(INT);
                if t > DOUBLE { return Err("bad operand type".into()) }
                self.conv(p, f, t, false)?;
                match (*op, t) {
                    (b'-', DOUBLE) => self.wrap(p, n::UN, &[0x9A]),
                    (b'-', LONG) => { self.wrap(p, n::LCONST, &[0]); self.wrap(p, n::BIN, &[0x7D]) }
                    (b'-', _) => { self.wrap(p, n::ICONST, &[0]); self.wrap(p, n::BIN, &[0x6B]) }
                    (_, LONG) => { self.wrap(p, n::BIN, &[0x85]); self.o.extend([n::LCONST, 127]) }
                    _ => { self.wrap(p, n::BIN, &[0x73]); self.o.extend([n::ICONST, 127]) }
                }
                t
            }
            E::Bin(op @ ("&&" | "||"), a, b) => {
                self.o.push(if *op == "&&" { n::AND } else { n::OR });
                self.cond(a)?;
                self.cond(b)?;
                BOOL
            }
            E::Bin(op, a, b) => {
                if matches!((*op, &**b), ("==" | "!=", E::Null)) {
                    if !is_ref(self.ex(a, true)?) { return Err("comparing a primitive with null".into()) }
                    self.wrap(p, n::UN, &[IS_NULL as u32]);
                    if *op == "!=" { self.wrap(p, n::UN, &[0x45]) }
                    return Ok(BOOL)
                }
                let ta = self.ex(a, true)?;
                let q = self.o.len();
                let tb = self.ex(b, true)?;
                if *op == "+" && (self.is_string(ta) || self.is_string(tb)) {
                    self.o.truncate(p);
                    let mut parts = 0;
                    self.concat(e, &mut parts)?;
                    self.wrap(p, n::CONCAT, &[parts]);
                    return Ok(CLS + STRING)
                }
                self.binary(op, p, ta, q, tb, Some(b))?
            }
            E::Cond(c, a, b) => {
                self.cond(c)?;
                let q = self.o.len();
                let ta = self.ex(a, true)?;
                let r = self.o.len();
                let tb = self.ex(b, true)?;
                let t = if ta == tb { ta }
                    else if ta < NULL && tb < NULL { self.promote(q, ta, r, tb)? }
                    else {
                        let t = if self.assignable(ta, tb) { tb } else if self.assignable(tb, ta) { ta } else { CLS };
                        self.conv(r, tb, t, false)?;
                        let tail = self.o.split_off(r);
                        self.conv(q, ta, t, false)?;
                        self.o.extend_from_slice(&tail);
                        t
                    };
                let vt = self.w.vt(t);
                self.wrap(p, n::COND, &[vt]);
                t
            }
            E::Assign(op, target, v) => {
                let (t, set, a, k) = self.target(target)?;
                if op.is_empty() {
                    self.ex_to(v, t)?;
                    self.wrap(p, set, &[&a[..k], &[want as u32]].concat());
                } else {
                    let q = self.o.len();
                    if self.is_string(t) {
                        if set != n::SETL { return Err("+= on a String field is not supported by this prototype".into()) }
                        self.op(n::CONCAT, &[2, CLS + STRING]);
                        self.op(n::LOCAL, &[a[0]]);
                        let mut parts = 0;
                        self.part(v, &mut parts)?;
                        self.wrap(p, set, &[a[0], want as u32]);
                        return Ok(if want { t } else { VOID })
                    }
                    self.o.push(n::OLD);
                    let r = self.o.len();
                    let tv = self.ex(v, true)?;
                    let tr = self.binary(op, q, t, r, tv, Some(v))?;
                    self.conv(q, tr, t, true)?;
                    self.wrap(p, set + (n::UPDL - n::SETL), &[&a[..k], &[want as u32]].concat());
                }
                if want { t } else { VOID }
            }
            E::Inc(d, prefix, target) => {
                let (t, set, a, k) = self.target(target)?;
                let q = self.o.len();
                self.o.push(n::OLD);
                let r = self.o.len();
                self.o.extend([n::ICONST, 1]);
                let tr = self.binary(if *d > 0 { "+" } else { "-" }, q, t, r, INT, None)?;
                self.conv(q, tr, t, true)?;
                self.wrap(p, set + (n::UPDL - n::SETL), &[&a[..k], &[if !want { 0 } else if *prefix { 1 } else { 2 }]].concat());
                if want { t } else { VOID }
            }
            E::Cast(t, a) => {
                let t = resolve_ty(self.w, t)?;
                let f = self.ex(a, true)?;
                self.conv(p, f, t, true)?;
                t
            }
            E::InstOf(a, t) => {
                let t = resolve_ty(self.w, t)?;
                self.ex(a, true)?;
                let c = self.w.cast_code(t);
                self.wrap(p, n::INSTOF, &[c]);
                BOOL
            }
        })
    }
    /// A call without a receiver that turned out to be static: drop the "this" written before it.
    fn fix_static(&mut self, p: usize) -> R<()> {
        let mut c = Cur { b: &self.o, i: p + 1 };
        let m = c.u32();
        if self.w.methods[m as usize].flags & STATIC != 0 { if !self.is_static { let i = c.i; self.o.drain(i..i + 2); } }
        else if self.is_static { return Err("an instance method is called from a static context".into()) }
        Ok(())
    }
    fn get_field(&mut self, p: usize, f: u32) -> Ty {
        let fd = self.w.fields[f as usize].clone();
        match fd.konst {
            Some(Konst::I(v)) => { self.o.push(n::ICONST); s64(&mut self.o, v as i64) }
            Some(Konst::L(v)) => { self.o.push(n::LCONST); s64(&mut self.o, v) }
            Some(Konst::D(v)) => { self.o.push(n::DCONST); self.o.extend_from_slice(&v.to_le_bytes()) }
            Some(Konst::S(v)) => self.op(n::STR, &[v]),
            None => self.wrap(p, if fd.flags & STATIC != 0 { n::GETS } else { n::GETF }, &[f]),
        }
        fd.ty
    }
    /// Type, store node, its operands before "want". Writes the object, or the array and index.
    fn target(&mut self, e: &E) -> R<(Ty, u8, [u32; 2], usize)> {
        let f = match e {
            E::Name(s) => {
                if let Some((t, l)) = self.local(s) { return Ok((t, n::SETL, [l, 0], 1)) }
                let f = self.find_field(self.class, s).ok_or_else(|| format!("cannot find symbol {s}"))?;
                if self.w.fields[f as usize].flags & STATIC == 0 { self.op(n::LOCAL, &[0]) }
                f
            }
            E::Field(o, s) => match self.as_class(o) {
                Some(c) => self.find_field(c, s),
                None => { let t = self.ex(o, true)?; if dims(t) > 0 || t < CLS { None } else { self.find_field(t - CLS, s) } }
            }.ok_or_else(|| format!("cannot find symbol {s}"))?,
            E::Index(a, i) => {
                let t = self.ex(a, true)?;
                if dims(t) == 0 { return Err("array required".into()) }
                self.ex_to(i, INT)?;
                return Ok((t - DIM, n::SETA, [kind(t - DIM), 0], 1))
            }
            _ => return Err("not a variable".into()),
        };
        let fd = &self.w.fields[f as usize];
        Ok((fd.ty, if fd.flags & STATIC != 0 { n::SETS } else { n::SETF }, [f, 0], 1))
    }
}
