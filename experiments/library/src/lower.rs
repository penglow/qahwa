//! Typed tree to macro tokens: a postfix stream in which most tokens are Wasm opcodes, and the rest stand for
//! things that depend on the whole program (calls, fields, type tests) or that expand to many bytes (checks).
use crate::check::{IS_NULL, n};
use crate::front::{CTOR, NATIVE, STATIC};
use crate::world::*;

pub mod t {
    pub const BLOCK: u8 = 0x02;
    pub const LOOP: u8 = 0x03;
    pub const IF: u8 = 0x04;
    pub const ELSE: u8 = 0x05;
    pub const END: u8 = 0x0B;
    pub const BR: u8 = 0x0C;
    pub const BR_IF: u8 = 0x0D;
    pub const RETURN: u8 = 0x0F;
    pub const GETF: u8 = 0x10; // field
    pub const FUPD: u8 = 0x11; // field: read it but keep the object for SETF
    pub const SETF: u8 = 0x12;
    pub const GETS: u8 = 0x13;
    pub const SETS: u8 = 0x14;
    pub const NEW: u8 = 0x15; // constructor; the arguments follow, then ENDNEW
    pub const ENDNEW: u8 = 0x16;
    pub const CALL: u8 = 0x17;
    pub const RECV: u8 = 0x18; // method; the arguments follow, then VCALL
    pub const VCALL: u8 = 0x19;
    pub const DROP: u8 = 0x1A;
    pub const CAST: u8 = 0x1B; // cast code
    pub const INSTOF: u8 = 0x1C;
    pub const NEWARR: u8 = 0x1D; // kind
    pub const ADATA: u8 = 0x1E; // kind; the index follows, then ALOAD, AUPD or ASTORE
    pub const ALOAD: u8 = 0x1F;
    pub const GET: u8 = 0x20;
    pub const SET: u8 = 0x21;
    pub const TEE: u8 = 0x22;
    pub const AUPD: u8 = 0x25;
    pub const ASTORE: u8 = 0x26;
    pub const STR: u8 = 0x27;
    pub const CLINIT: u8 = 0x28; // class
    pub const THROW: u8 = 0x29;
    pub const TRY: u8 = 0x2A;
    pub const ENDTRY: u8 = 0x2B;
    pub const UCAST: u8 = 0x2C;
    pub const IFT: u8 = 0x2D; // value type
    pub const ALEN: u8 = 0x2E;
    pub const ARRLIT: u8 = 0x2F; // kind, count
    pub const RAW: u8 = 0x30; // kind: the Wasm array inside a Java array
    pub const ACOPY: u8 = 0x31; // kind
    pub const WRITE: u8 = 0x32;
    pub const CLASSID: u8 = 0x33;
    pub const CLASSNAME: u8 = 0x34;
    pub const I32: u8 = 0x41;
    pub const I64: u8 = 0x42;
    pub const F64: u8 = 0x44;
    pub const NULL: u8 = 0xD0;
}

/// What the varint operand of each token means. 0 none, 1 plain, 2 method, 3 field, 4 class, 5 cast code, 6 string,
/// 7 value type, 8 two plain, 9 eight bytes, 10 signed.
pub const OPERAND: [u8; 256] = {
    let mut a = [0u8; 256];
    let plain = [t::BR, t::BR_IF, t::GET, t::SET, t::TEE, t::NEWARR, t::ADATA, t::RAW, t::ACOPY];
    let mut i = 0;
    while i < plain.len() { a[plain[i] as usize] = 1; i += 1 }
    a[t::NEW as usize] = 2; a[t::CALL as usize] = 2; a[t::RECV as usize] = 2;
    a[t::GETF as usize] = 3; a[t::FUPD as usize] = 3; a[t::SETF as usize] = 3; a[t::GETS as usize] = 3; a[t::SETS as usize] = 3;
    a[t::CLINIT as usize] = 4;
    a[t::CAST as usize] = 5; a[t::INSTOF as usize] = 5; a[t::UCAST as usize] = 5;
    a[t::STR as usize] = 6;
    a[t::IFT as usize] = 7;
    a[t::ARRLIT as usize] = 8;
    a[t::F64 as usize] = 9;
    a[t::I32 as usize] = 10; a[t::I64 as usize] = 10;
    a
};

/// Static methods that the compiler replaces with instructions.
fn intrinsic(name: &str) -> Option<&'static [u8]> {
    Some(match name {
        "doubleBits" => &[0xBD], "bitsDouble" => &[0xBF], "sqrt" => &[0x9F], "floor" => &[0x9C], "ceil" => &[0x9B],
        "nearest" => &[0x9E], "fabs" => &[0x99], "clz" => &[0x67], "ctz" => &[0x68], "popcnt" => &[0x69],
        "clzl" => &[0x79, 0xA7], "ctzl" => &[0x7A, 0xA7], "rawDiv" => &[0x6D], "rawRem" => &[0x6F], "rawDivL" => &[0x7F], "rawRemL" => &[0x81],
        "udivL" => &[0x80], "uremL" => &[0x82],
        "write" => &[t::WRITE], "classId" => &[t::CLASSID], "className" => &[t::CLASSNAME],
        "copyChars" => &[t::ACOPY, 2], "copyRefs" => &[t::ACOPY, 6], "copyInts" => &[t::ACOPY, 3], "copyBytes" => &[t::ACOPY, 1],
        "copyLongs" => &[t::ACOPY, 4], "copyDoubles" => &[t::ACOPY, 5], "copyBools" => &[t::ACOPY, 0],
        _ => return None,
    })
}

/// Method numbers the lowering itself needs. Looked up once.
#[derive(Clone, Default)]
pub struct Special { pub sb_new: u32, pub append: [u32; 10], pub sb_string: u32 }
impl Special {
    pub fn find(w: &World) -> Option<Special> {
        let c = w.class("StringBuilder")?;
        let m = |name: &str, params: &[Ty]| {
            let id = w.find_name(name)?;
            w.classes[c as usize].methods.iter().copied().find(|m| { let m = &w.methods[*m as usize]; m.name == id && m.params == params })
        };
        let mut s = Special { sb_new: m("<init>", &[])?, sb_string: m("toString", &[])?, append: [NONE; 10] };
        for (code, ty) in [(BOOL, BOOL), (BYTE, INT), (CHAR, CHAR), (INT, INT), (LONG, LONG), (DOUBLE, DOUBLE), (8, CLS + OBJECT), (9, CLS + STRING)] {
            s.append[code as usize] = m("append", &[ty])?;
        }
        Some(s)
    }
}

pub struct Lower<'a> {
    w: &'a World,
    sp: &'a Special,
    c: Cur<'a>,
    o: Vec<u8>,
    class: u32,
    base: u32,
    extra: Vec<u32>,
    depth: u32,
    loops: Vec<(u32, u32)>,
}

pub fn lower(w: &World, sp: &Special, m: u32) -> Vec<u8> {
    let md = &w.methods[m as usize];
    let mut c = Cur::new(&w.trees[m as usize]);
    if c.b.is_empty() { return vec![] }
    let k = c.u32();
    let extra: Vec<u32> = (0..k).map(|_| c.u32()).collect();
    let base = md.params.len() as u32 + (md.flags & STATIC == 0) as u32;
    let mut l = Lower { w, sp, c, o: Vec::with_capacity(64), class: md.class, base, extra, depth: 0, loops: vec![] };
    l.stmt();
    if md.ret != VOID { l.o.push(0) }
    let mut r = Vec::with_capacity(l.o.len() + 8);
    w32(&mut r, l.extra.len() as u32);
    for v in &l.extra { w32(&mut r, *v) }
    r.extend_from_slice(&l.o);
    r
}

impl Lower<'_> {
    fn p(&mut self, op: u8, v: u32) { self.o.push(op); w32(&mut self.o, v) }
    fn tmp(&mut self, vt: u32) -> u32 { self.extra.push(vt); self.base + self.extra.len() as u32 - 1 }
    fn clinit(&mut self, c: u32) {
        let mut k = c;
        while k != NONE {
            if self.w.classes[k as usize].clinit != NONE && k != self.class { self.p(t::CLINIT, k); return }
            k = self.w.classes[k as usize].sup;
        }
    }
    fn field_vt(&self, f: u32) -> u32 { self.w.vt(self.w.fields[f as usize].ty) }
    /// Copy a signed constant without decoding it.
    fn copy_const(&mut self) { loop { let b = self.c.u8(); self.o.push(b); if b < 128 { return } } }
    /// The end of every store: keep the value if someone wants it.
    fn keep(&mut self, want: u32, vt: u32) -> u32 { if want == 1 { let x = self.tmp(vt); self.p(t::TEE, x); x } else { 0 } }

    fn e(&mut self) {
        let op = self.c.u8();
        match op {
            n::ICONST => { self.o.push(t::I32); self.copy_const() }
            n::LCONST => { self.o.push(t::I64); self.copy_const() }
            n::DCONST => { self.o.push(t::F64); for _ in 0..8 { let b = self.c.u8(); self.o.push(b) } }
            n::STR => { let v = self.c.u32(); self.p(t::STR, v) }
            n::NULL => self.o.push(t::NULL),
            n::LOCAL => { let v = self.c.u32(); self.p(t::GET, v) }
            n::GETF => { let f = self.c.u32(); self.e(); self.p(t::GETF, f) }
            n::GETS => { let f = self.c.u32(); self.clinit(self.w.fields[f as usize].class); self.p(t::GETS, f) }
            n::ALEN => { self.e(); self.o.push(t::ALEN) }
            n::AGET => { let k = self.c.u32(); self.e(); self.p(t::ADATA, k); self.e(); self.o.push(t::ALOAD) }
            n::BIN => { let op = self.c.u32(); self.e(); self.e(); self.o.push(op as u8) }
            n::UN => { let op = self.c.u32(); self.e(); self.o.push(op as u8); debug_assert!(op != 0xD0 && (op != 0 || IS_NULL != 0)) }
            n::AND => { self.e(); self.p(t::IFT, 1); self.depth += 1; self.e(); self.o.extend([t::ELSE, t::I32, 0, t::END]); self.depth -= 1 }
            n::OR => { self.e(); self.p(t::IFT, 1); self.depth += 1; self.o.extend([t::I32, 1, t::ELSE]); self.e(); self.o.push(t::END); self.depth -= 1 }
            n::COND => {
                let v = self.c.u32();
                self.e(); self.p(t::IFT, v); self.depth += 1; self.e(); self.o.push(t::ELSE); self.e(); self.o.push(t::END); self.depth -= 1
            }
            n::SETL => { let (l, want) = (self.c.u32(), self.c.u32()); self.e(); self.p(if want == 1 { t::TEE } else { t::SET }, l) }
            n::SETF => {
                let (f, want) = (self.c.u32(), self.c.u32());
                self.e(); self.e();
                let x = self.keep(want, self.field_vt(f));
                self.p(t::SETF, f);
                if want == 1 { self.p(t::GET, x) }
            }
            n::SETS => {
                let (f, want) = (self.c.u32(), self.c.u32());
                self.clinit(self.w.fields[f as usize].class);
                self.e();
                let x = self.keep(want, self.field_vt(f));
                self.p(t::SETS, f);
                if want == 1 { self.p(t::GET, x) }
            }
            n::SETA => {
                let (k, want) = (self.c.u32(), self.c.u32());
                self.e(); self.p(t::ADATA, k); self.e(); self.e();
                let x = self.keep(want, KIND_VT[k as usize % 7]);
                self.o.push(t::ASTORE);
                if want == 1 { self.p(t::GET, x) }
            }
            n::UPDL..=n::UPDA => {
                let (id, want) = (self.c.u32(), self.c.u32());
                let vt = match op {
                    n::UPDL => { self.p(t::GET, id); if want == 2 { self.p(t::GET, id) } 0 }
                    n::UPDF => { self.e(); self.p(t::FUPD, id); self.field_vt(id) }
                    n::UPDS => { self.clinit(self.w.fields[id as usize].class); self.p(t::GETS, id); self.field_vt(id) }
                    _ => { self.e(); self.p(t::ADATA, id); self.e(); self.o.push(t::AUPD); KIND_VT[id as usize % 7] }
                };
                let old = if want == 2 && op != n::UPDL { let x = self.tmp(vt); self.p(t::TEE, x); x } else { 0 };
                self.e();
                let new = if op != n::UPDL { self.keep(want, vt) } else { 0 };
                match op {
                    n::UPDL => self.p(if want == 1 { t::TEE } else { t::SET }, id),
                    n::UPDF => self.p(t::SETF, id),
                    n::UPDS => self.p(t::SETS, id),
                    _ => self.o.push(t::ASTORE),
                }
                if op != n::UPDL && want > 0 { self.p(t::GET, old.max(new)) }
            }
            n::OLD => {}
            n::CALL => {
                let m = self.c.u32();
                let md = &self.w.methods[m as usize];
                if md.flags & NATIVE != 0 {
                    for p in &md.params { self.e(); if dims(*p) > 0 { self.p(t::RAW, kind(*p - DIM)) } }
                    self.o.extend_from_slice(intrinsic(self.w.name(md.name)).unwrap_or(&[0]));
                    return
                }
                let st = md.flags & STATIC != 0;
                if st { self.clinit(md.class) }
                for _ in 0..md.params.len() + !st as usize { self.e() }
                self.p(t::CALL, m)
            }
            n::VCALL => {
                let m = self.c.u32();
                self.e();
                self.p(t::RECV, m);
                for _ in 0..self.w.methods[m as usize].params.len() { self.e() }
                self.o.push(t::VCALL)
            }
            n::NEW => {
                let m = self.c.u32();
                let md = &self.w.methods[m as usize];
                debug_assert!(md.flags & CTOR != 0);
                self.clinit(md.class);
                self.p(t::NEW, m);
                for _ in 0..md.params.len() { self.e() }
                self.o.push(t::ENDNEW)
            }
            n::NEWARR => { let k = self.c.u32(); self.e(); self.p(t::NEWARR, k) }
            n::ARRLIT => { let (k, c) = (self.c.u32(), self.c.u32()); for _ in 0..c { self.e() } self.p(t::ARRLIT, k); w32(&mut self.o, c) }
            n::CAST => { let c = self.c.u32(); self.e(); self.p(t::CAST, c) }
            n::UCAST => { let c = self.c.u32(); self.e(); self.p(t::UCAST, c) }
            n::INSTOF => { let c = self.c.u32(); self.e(); self.p(t::INSTOF, c) }
            n::CONCAT => {
                let k = self.c.u32();
                self.p(t::NEW, self.sp.sb_new);
                self.o.push(t::ENDNEW);
                for _ in 0..k { let code = self.c.u8(); self.e(); self.p(t::CALL, self.sp.append[code as usize % 10]) }
                self.p(t::CALL, self.sp.sb_string)
            }
            _ => self.o.push(0),
        }
    }

    fn stmt(&mut self) {
        let op = self.c.u8();
        match op {
            n::NOP => {}
            n::EXPR => self.e(),
            n::DROP => { self.e(); self.o.push(t::DROP) }
            n::BLOCK => { for _ in 0..self.c.u32() { self.stmt() } }
            n::IF | n::IFELSE => {
                self.e();
                self.o.push(t::IF); self.depth += 1;
                self.stmt();
                if op == n::IFELSE { self.o.push(t::ELSE); self.stmt() }
                self.o.push(t::END); self.depth -= 1;
            }
            n::WHILE | n::DO => {
                let f = self.c.u8();
                self.o.extend([t::BLOCK, t::LOOP]);
                self.depth += 2;
                let brk = self.depth - 1;
                if op == n::WHILE && f & 2 == 0 { self.e(); self.o.extend([0x45, t::BR_IF, 1]) }
                if f & 1 != 0 { self.o.push(t::BLOCK); self.depth += 1 }
                self.loops.push((brk, self.depth));
                self.stmt();
                self.loops.pop();
                if f & 1 != 0 { self.o.push(t::END); self.depth -= 1 }
                if op == n::WHILE { self.stmt(); self.o.extend([t::BR, 0]) } else { self.e(); self.o.extend([t::BR_IF, 0]) }
                self.o.extend([t::END, t::END]);
                self.depth -= 2;
            }
            n::RET => self.o.push(t::RETURN),
            n::RETV => { self.e(); self.o.push(t::RETURN) }
            n::BREAK | n::CONTINUE => {
                let k = self.c.u32() as usize;
                let Some(l) = self.loops.len().checked_sub(k + 1).map(|i| self.loops[i]) else { return };
                let to = if op == n::BREAK { l.0 } else { l.1 };
                self.p(t::BR, self.depth - to)
            }
            n::THROW => { self.e(); self.o.push(t::THROW) }
            n::TRY => {
                let k = self.c.u32();
                self.o.push(t::TRY); self.depth += 1;
                self.stmt();
                self.o.push(t::ENDTRY);
                let x = self.tmp(11);
                self.p(t::SET, x);
                for _ in 0..k {
                    let (code, l) = (self.c.u32(), self.c.u32());
                    self.p(t::GET, x); self.p(t::INSTOF, code);
                    self.o.push(t::IF); self.depth += 1;
                    self.p(t::GET, x); self.p(t::UCAST, code); self.p(t::SET, l);
                    self.stmt();
                    self.p(t::BR, 1);
                    self.o.push(t::END); self.depth -= 1;
                }
                self.p(t::GET, x);
                self.o.push(t::THROW);
                self.o.push(t::END); self.depth -= 1;
            }
            _ => self.o.push(0),
        }
    }
}
pub const KIND_VT: [u32; 7] = [1, 1, 1, 1, 2, 3, 11];
