//! One-pass emitter: stored compact tree -> WebAssembly function body. See ../README.md.
pub struct Sig { pub num: u16, pub alloc: u16, pub kind: u8, pub class: u8, pub ret: u8, pub params: &'static [u8] }
#[allow(dead_code)]
mod data { use super::Sig; include!("../out/lib.wasm.rs"); }
use data::*;
pub static TREES: &[u8] = include_bytes!("../out/lib.wasm.tree");
pub static STORED: &[u8] = include_bytes!("../out/lib.wasm.stored");

const V: u8 = 0; const I: u8 = 1; const L: u8 = 2; const OBJ: u8 = 3; const STR: u8 = 4;
const A16: u8 = 5; const DA16: u8 = 7; const DAREF: u8 = 8; const CHAR: u8 = 9; const CLASS0: u8 = 10;

enum Cold { Null, Index(u32, u32) }
pub struct Emitter { t: &'static [u8], p: usize, b: Vec<u8>, slots: Vec<u8>, locals: Vec<u32>, cold: Vec<Cold>, depth: u32, this: u8, ret: u8 }

pub fn uleb(o: &mut Vec<u8>, mut v: u32) { while v > 127 { o.push(v as u8 | 128); v >>= 7; } o.push(v as u8); }
fn sleb(o: &mut Vec<u8>, mut v: i64) { loop { let x = v as u8 & 127; v >>= 7; if (v == 0 && x & 64 == 0) || (v == -1 && x & 64 != 0) { o.push(x); return; } o.push(x | 128); } }
fn val_type(o: &mut Vec<u8>, t: u8) { match t { I => o.push(0x7F), L => o.push(0x7E), _ => { o.push(0x63); sleb(o, WASM_TYPE[t as usize] as i64); } } }
fn is_ref(t: u8) -> bool { t != I && t != L && t != V }
fn is_int_lit(k: u8) -> bool { k == 15 || k & 0xF0 == 128 }
fn is_shift(k: u8) -> bool { matches!(k, K_LEFT_SHIFT | K_RIGHT_SHIFT | K_UNSIGNED_RIGHT_SHIFT | K_LEFT_SHIFT_ASSIGNMENT | K_RIGHT_SHIFT_ASSIGNMENT | K_UNSIGNED_RIGHT_SHIFT_ASSIGNMENT) }

impl Emitter {
    pub fn new() -> Self { Emitter { t: TREES, p: 0, b: Vec::with_capacity(1024), slots: Vec::new(), locals: Vec::new(), cold: Vec::new(), depth: 0, this: 0, ret: 0 } }
    fn next(&mut self) -> u8 { let x = self.t[self.p]; self.p += 1; x }
    fn peek(&self) -> u8 { self.t[self.p] }
    fn num(&mut self) -> u64 { let (mut v, mut s) = (0, 0); loop { let x = self.next(); v |= ((x & 127) as u64) << s; if x < 128 { return v; } s += 7; } }
    fn sym(&mut self) -> u16 { let i = self.num(); SYMS[i as usize] }
    fn op(&mut self, x: u8) { self.b.push(x); }
    fn ops(&mut self, x: &[u8]) { self.b.extend_from_slice(x); }
    fn ty(&mut self, t: u8) { sleb(&mut self.b, WASM_TYPE[t as usize] as i64); }
    fn local(&mut self, op: u8, s: u32) { self.op(op); uleb(&mut self.b, s); }
    fn call(&mut self, f: u32) { self.op(0x10); uleb(&mut self.b, f); }
    fn iconst(&mut self, v: i64) { self.op(0x41); sleb(&mut self.b, v); }
    fn slot(&mut self, t: u8) -> u32 { self.slots.push(t); self.slots.len() as u32 - 1 }
    fn exit(&mut self, op: u8, c: Cold) { self.op(op); let k = self.cold.len() as u32 + self.depth; uleb(&mut self.b, k); self.cold.push(c); }
    fn conv(&mut self, from: u8, to: u8) { if from == I && to == L { self.op(0xAC); } }
    fn field(&mut self, op: u8, class: u8, i: u8) -> u8 { self.ops(&[0xFB, op]); self.ty(class); uleb(&mut self.b, i as u32); FIELDS[(class - CLASS0) as usize][i as usize - 2] }
    fn recv(&mut self) -> u8 { let k = self.peek(); let t = self.expr(); if k != 16 && k != 24 { self.exit(0xD5, Cold::Null); } t }

    /// Array data and checked index on the stack; returns the data array type.
    fn element(&mut self) -> u8 {
        let a = self.expr(); self.exit(0xD5, Cold::Null);
        let data = if a == A16 { DA16 } else { DAREF };
        self.ops(&[0xFB, 2]); self.ty(a); self.op(3);
        let d = self.slot(data); let i = self.slot(I);
        self.local(0x22, d); self.expr(); self.local(0x22, i); self.local(0x20, i); self.local(0x20, d);
        self.ops(&[0xFB, 15, 0x4F]); self.exit(0x0D, Cold::Index(i, d)); data
    }
    /// `target = value` or `target op= value` (`kind` is the operator, 0 for plain assignment).
    fn assign(&mut self, kind: u8) {
        let start = self.p; let k = self.next();
        let (mut data, mut class, mut slot) = (0, 0, 0);
        let t = match k {
            19 => { data = self.element(); if data == DA16 { I } else { OBJ } }
            160..=175 => { self.ops(&[0x20, 0]); class = self.this; FIELDS[(class - CLASS0) as usize][k as usize - 162] }
            176..=191 => { class = self.recv(); FIELDS[(class - CLASS0) as usize][k as usize - 178] }
            17 => { let i = self.next(); slot = self.locals[i as usize]; self.slots[slot as usize] }
            _ => { slot = self.locals[k as usize - 144]; self.slots[slot as usize] }
        };
        if kind == 0 { let v = self.expr(); self.conv(v, t); } else {
            self.p = start; self.expr();                         // read the target again as a value
            if kind == K_POSTFIX_INCREMENT || kind == K_POSTFIX_DECREMENT { self.iconst(1); self.arith(kind, t); }
            else {
                let lit = is_int_lit(self.peek()); let v = self.expr();
                if kind == K_DIVIDE_ASSIGNMENT && !lit { self.call(IDIV); } else { if !is_shift(kind) { self.conv(v, t); } self.arith(kind, t); }
            }
        }
        match k { 19 => { self.ops(&[0xFB, 14]); self.ty(data); } 160..=191 => { self.field(5, class, k & 15); } _ => self.local(0x21, slot) }
    }
    fn arith(&mut self, k: u8, t: u8) {
        let base = match k {
            K_PLUS | K_PLUS_ASSIGNMENT | K_POSTFIX_INCREMENT => 0x6A, K_MINUS | K_MINUS_ASSIGNMENT | K_POSTFIX_DECREMENT => 0x6B,
            K_MULTIPLY | K_MULTIPLY_ASSIGNMENT => 0x6C, K_DIVIDE | K_DIVIDE_ASSIGNMENT => 0x6D, K_REMAINDER | K_REMAINDER_ASSIGNMENT => 0x6F,
            K_AND | K_AND_ASSIGNMENT => 0x71, K_OR | K_OR_ASSIGNMENT => 0x72, K_XOR | K_XOR_ASSIGNMENT => 0x73,
            K_LEFT_SHIFT | K_LEFT_SHIFT_ASSIGNMENT => 0x74, K_RIGHT_SHIFT | K_RIGHT_SHIFT_ASSIGNMENT => 0x75, K_UNSIGNED_RIGHT_SHIFT | K_UNSIGNED_RIGHT_SHIFT_ASSIGNMENT => 0x76,
            _ => panic!() };
        self.op(if t == L { base + 0x12 } else { base });
    }
    fn args(&mut self, f: &Sig) { for &p in f.params { let t = self.expr(); self.conv(t, p); } }

    fn expr(&mut self) -> u8 {
        let k = self.next();
        match k {
            12 => { self.ops(&[0xD0, 0x71]); OBJ }
            13 => { let g = self.sym(); self.op(0x23); uleb(&mut self.b, g as u32); STR }
            14 => { let v = self.num(); self.op(0x42); sleb(&mut self.b, v as i64); L }
            15 => { let v = self.num(); self.iconst(v as u32 as i32 as i64); I }
            128..=143 => { self.iconst((k - 128) as i64); I }
            16 => { self.ops(&[0x20, 0]); self.this }
            17 => { let i = self.next(); let s = self.locals[i as usize]; self.local(0x20, s); self.slots[s as usize] }
            144..=159 => { let s = self.locals[k as usize - 144]; self.local(0x20, s); self.slots[s as usize] }
            160..=175 => { self.ops(&[0x20, 0]); self.field(2, self.this, k - 160) }
            176..=191 => { let c = self.recv(); self.field(2, c, k - 176) }
            18 => { let a = self.recv(); self.ops(&[0xFB, 2]); self.ty(a); self.ops(&[3, 0xFB, 15]); I }
            19 => { let d = self.element(); self.ops(&[0xFB, if d == DA16 { 13 } else { 11 }]); self.ty(d); if d == DA16 { I } else { OBJ } }
            21 => {
                let to = self.sym() as u8; let from = self.expr(); let t = if to == CHAR { I } else { to };
                if from == L && t == I { self.op(0xA7); }
                if to == CHAR { self.iconst(0xFFFF); self.op(0x71); }
                self.conv(from, t);
                if from == OBJ && t != OBJ && is_ref(t) { self.ops(&[0xFB, 23]); self.ty(t); } t
            }
            22 => { let t = self.sym() as u8; self.expr(); self.op(4); self.depth += 1; val_type(&mut self.b, t); self.expr(); self.op(5); self.expr(); self.op(11); self.depth -= 1; t }
            23 => { let t = self.sym() as u8; self.expr(); if t == A16 { self.call(NEW_CHAR); } else { self.iconst(7); self.call(NEW_REF); } t }
            24 => {
                let f = &FUNCS[self.sym() as usize];
                if f.kind == 3 { self.args(f); self.call(f.num as u32); return f.ret; }
                self.call(f.alloc as u32); let s = self.slot(f.ret); self.local(0x22, s); self.op(0xD4); self.args(f); self.call(f.num as u32); self.local(0x20, s); f.ret
            }
            25 | 26 => {
                let f = &FUNCS[self.sym() as usize];
                if k == 25 { self.ops(&[0x20, 0]); } else if f.kind == 1 { self.recv(); }
                self.args(f); self.call(f.num as u32); f.ret
            }
            K_LOGICAL_COMPLEMENT => { self.expr(); self.op(0x45); I }
            K_UNARY_MINUS => {
                let n = self.peek();
                if n == 14 { self.p += 1; let v = self.num() as i64; self.op(0x42); sleb(&mut self.b, v.wrapping_neg()); return L; }
                if is_int_lit(n) { self.p += 1; let v = if n == 15 { self.num() as u32 as i32 } else { n as i32 - 128 }; self.iconst(v.wrapping_neg() as i64); return I; }
                let at = self.b.len(); self.ops(&[0x41, 0]); let t = self.expr(); if t == L { self.b[at] = 0x42; } self.op(if t == L { 0x7D } else { 0x6B }); t
            }
            K_CONDITIONAL_AND => { self.expr(); self.ops(&[4, 0x7F]); self.depth += 1; self.expr(); self.ops(&[5, 0x41, 0, 11]); self.depth -= 1; I }
            K_CONDITIONAL_OR => { self.expr(); self.ops(&[4, 0x7F, 0x41, 1, 5]); self.depth += 1; self.expr(); self.op(11); self.depth -= 1; I }
            _ => self.binary(k),
        }
    }
    fn binary(&mut self, k: u8) -> u8 {
        let l = self.expr(); let at = self.b.len();
        if self.peek() == 12 { self.p += 1; self.op(0xD1); if k == K_NOT_EQUAL_TO { self.op(0x45); } return I; }
        let lit = is_int_lit(self.peek());
        if lit && l == L { let v = if self.next() == 15 { self.num() as u32 as i32 as i64 } else { self.t[self.p - 1] as i64 - 128 }; self.op(0x42); sleb(&mut self.b, v); }
        else {
            let r = self.expr();
            if k == K_PLUS && (l == STR || r == STR) {
                if l == I { let mut c = vec![0x10]; uleb(&mut c, TO_STR); self.b.splice(at..at, c); }
                if r == I { self.call(TO_STR); }
                self.call(CONCAT); return STR;
            }
            if r == L && l == I && !is_shift(k) { self.b.insert(at, 0xAC); }      // the left side turned out to need widening
            if l == L { self.conv(r, L); }
            if r == L { return self.operator(k, L, false, lit); }
        }
        self.operator(k, if l == L { L } else { I }, is_ref(l), lit)
    }
    fn operator(&mut self, k: u8, t: u8, r: bool, lit: bool) -> u8 {
        let w = t == L;
        let c = match k {
            K_EQUAL_TO => if r { 0xD3 } else if w { 0x51 } else { 0x46 }
            K_NOT_EQUAL_TO => if r { self.op(0xD3); 0x45 } else if w { 0x52 } else { 0x47 }
            K_LESS_THAN => if w { 0x53 } else { 0x48 } K_GREATER_THAN => if w { 0x55 } else { 0x4A }
            K_LESS_THAN_EQUAL => if w { 0x57 } else { 0x4C } K_GREATER_THAN_EQUAL => if w { 0x59 } else { 0x4E }
            K_REMAINDER if !lit => { self.call(IREM); return I; }
            _ => { self.arith(k, t); return t; }
        };
        self.op(c); I
    }
    fn block(&mut self) { while self.peek() != 2 { self.stmt(); } self.p += 1; }
    fn stmt(&mut self) {
        match self.peek() {
            1..=11 | 20 => {} K_POSTFIX_INCREMENT | K_POSTFIX_DECREMENT => { let k = self.next(); return self.assign(k); }
            k @ (K_MULTIPLY_ASSIGNMENT | K_DIVIDE_ASSIGNMENT | K_REMAINDER_ASSIGNMENT | K_PLUS_ASSIGNMENT | K_MINUS_ASSIGNMENT | K_LEFT_SHIFT_ASSIGNMENT
            | K_RIGHT_SHIFT_ASSIGNMENT | K_UNSIGNED_RIGHT_SHIFT_ASSIGNMENT | K_AND_ASSIGNMENT | K_XOR_ASSIGNMENT | K_OR_ASSIGNMENT) => { self.p += 1; return self.assign(k); }
            _ => { if self.expr() != V { self.op(0x1A); } return; }
        }
        match self.next() {
            1 => self.block(),
            3 => { let t = self.sym() as u8; let s = self.slot(t); self.locals.push(s); if self.peek() == 0 { self.p += 1; } else { let v = self.expr(); self.conv(v, t); self.local(0x21, s); } }
            k @ (4 | 5) => { self.expr(); self.ops(&[4, 0x40]); self.depth += 1; self.stmt(); if k == 5 { self.op(5); self.stmt(); } self.op(11); self.depth -= 1; }
            k @ (6 | 8) => {
                if k == 8 { self.block(); }
                self.ops(&[2, 0x40, 3, 0x40]); self.depth += 2; self.expr(); self.ops(&[0x45, 0x0D, 1]); self.stmt(); if k == 8 { self.block(); } self.ops(&[0x0C, 0, 11, 11]); self.depth -= 2;
            }
            7 => { self.ops(&[3, 0x40]); self.depth += 1; self.stmt(); self.expr(); self.ops(&[0x0D, 0, 11]); self.depth -= 1; }
            9 => self.op(15),
            10 => { let t = self.expr(); self.conv(t, self.ret); self.op(15); }
            11 => { self.expr(); self.call(THROW); self.op(0); }
            20 => self.assign(0),
            _ => panic!(),
        }
    }
    /// Decodes the tree of method `m`, which starts at `at`, and appends its code entry to `o`.
    pub fn method(&mut self, m: usize, at: usize, o: &mut Vec<u8>) {
        let s = &METHODS[m]; self.p = at; let len = self.num() as usize; let end = self.p + len;
        self.b.clear(); self.slots.clear(); self.locals.clear(); self.cold.clear(); self.this = s.class; self.ret = s.ret;
        if s.kind == 1 { self.slots.push(s.class); }
        for &p in s.params { let l = self.slot(p); self.locals.push(l); }
        let params = self.slots.len();
        self.stmt(); assert!(self.p == end && self.depth == 0);
        self.op(if s.ret == V { 15 } else { 0 });
        for i in 0..self.cold.len() {
            self.op(11);
            match self.cold[i] { Cold::Null => self.call(THROW_NULL), Cold::Index(i, d) => { self.local(0x20, i); self.local(0x20, d); self.ops(&[0xFB, 15]); self.call(THROW_INDEX); } }
            self.op(0);
        }
        self.op(11);
        // the header is known only now: locals in runs, then one block per cold exit
        let start = o.len(); let ls = &self.slots[params..];
        uleb(o, ls.chunk_by(|a, b| a == b).count() as u32); for r in ls.chunk_by(|a, b| a == b) { uleb(o, r.len() as u32); val_type(o, r[0]); }
        for _ in 0..self.cold.len() { o.extend_from_slice(&[2, 0x40]); }
        let n = (o.len() - start + self.b.len()) as u32; prefix(o, start, n); o.extend_from_slice(&self.b);
    }
}
fn prefix(o: &mut Vec<u8>, at: usize, n: u32) { let mut c = [0u8; 5]; let (mut v, mut k) = (n, 0); while v > 127 { c[k] = v as u8 | 128; v >>= 7; k += 1; } c[k] = v as u8; let e = o.len(); o.extend_from_slice(&c[..=k]); o.copy_within(at..e, at + k + 1); o[at..at + k + 1].copy_from_slice(&c[..=k]); }

fn read(t: &[u8], p: &mut usize) -> usize { let (mut v, mut s) = (0, 0); loop { let x = t[*p]; *p += 1; v |= ((x & 127) as usize) << s; if x < 128 { return v; } s += 7; } }
/// Copies ready code and fills its holes.
pub fn copy(at: usize, o: &mut Vec<u8>) {
    let t = STORED; let mut p = at; let n = read(t, &mut p); let mut from = p; let end = p + n; let mut h = end; let holes = read(t, &mut h); let start = o.len();
    for _ in 0..holes { let d = read(t, &mut h); o.extend_from_slice(&t[from..from + d]); from += d; let (v, signed) = HOLES[read(t, &mut h)]; if signed { sleb(o, v as i64) } else { uleb(o, v as u32) } }
    o.extend_from_slice(&t[from..end]); let n = (o.len() - start) as u32; prefix(o, start, n);
}
/// Start of every method in the two stored forms (a real library has this directory).
pub fn directory() -> (Vec<u32>, Vec<u32>) {
    let (mut a, mut b) = (vec![], vec![]); let mut p = 0; while p < TREES.len() { a.push(p as u32); let n = read(TREES, &mut p); p += n; }
    p = 0; while p < STORED.len() { b.push(p as u32); let n = read(STORED, &mut p); p += n; let h = read(STORED, &mut p); for _ in 0..2 * h { read(STORED, &mut p); } }
    (a, b)
}
