//! The symbol table shared by the library and the user's program, and small byte helpers.

/// A type: base in the low 24 bits, array dimensions in the high 8.
pub type Ty = u32;
pub const VOID: Ty = 0;
pub const BOOL: Ty = 1;
pub const BYTE: Ty = 2;
pub const CHAR: Ty = 3;
pub const INT: Ty = 4;
pub const LONG: Ty = 5;
pub const DOUBLE: Ty = 6;
pub const NULL: Ty = 7;
pub const CLS: Ty = 8;
pub const DIM: Ty = 1 << 24;
pub const NONE: u32 = u32::MAX;
/// Classes with fixed numbers, because the compiler itself refers to them.
pub const OBJECT: u32 = 0;
pub const STRING: u32 = 1;

pub fn is_ref(t: Ty) -> bool { t >= NULL }
pub fn dims(t: Ty) -> u32 { t >> 24 }
pub fn base(t: Ty) -> u32 { t & (DIM - 1) }

/// Array element kind: 0 boolean, 1 byte, 2 char, 3 int, 4 long, 5 double, 6 reference.
pub fn kind(elem: Ty) -> u32 { if elem >= DIM || elem >= NULL { 6 } else { elem - 1 } }

#[derive(Clone, Debug, PartialEq)]
pub enum Konst { I(i32), L(i64), D(f64), S(u32) }

#[derive(Clone, Debug, Default)]
pub struct Class {
    pub name: u32,
    pub sup: u32,
    pub ifs: Vec<u32>,
    pub iface: bool,
    pub flags: u8,
    pub fields: Vec<u32>,
    pub methods: Vec<u32>,
    pub clinit: u32,
}
#[derive(Clone, Debug)]
pub struct Method { pub name: u32, pub class: u32, pub flags: u8, pub ret: Ty, pub params: Vec<Ty>, pub sel: u32 }
#[derive(Clone, Debug)]
pub struct Field { pub name: u32, pub class: u32, pub flags: u8, pub ty: Ty, pub konst: Option<Konst> }

/// Open-addressing table from a hash to an id. Smaller and faster in Wasm than the standard HashMap.
#[derive(Default)]
pub struct Table { slots: Vec<u32>, n: usize }
impl Table {
    pub fn find(&self, h: u32, eq: impl Fn(u32) -> bool) -> Option<u32> {
        if self.slots.is_empty() { return None }
        let m = self.slots.len() - 1;
        let mut i = h as usize & m;
        while self.slots[i] != 0 {
            if eq(self.slots[i] - 1) { return Some(self.slots[i] - 1) }
            i = (i + 1) & m;
        }
        None
    }
    pub fn add(&mut self, h: u32, id: u32, hash_of: impl Fn(u32) -> u32) {
        if self.n * 2 >= self.slots.len() {
            let old = std::mem::take(&mut self.slots);
            self.slots = vec![0; (old.len() * 2).max(64)];
            for s in old { if s != 0 { self.put(hash_of(s - 1), s) } }
        }
        self.put(h, id + 1);
        self.n += 1;
    }
    fn put(&mut self, h: u32, v: u32) {
        let m = self.slots.len() - 1;
        let mut i = h as usize & m;
        while self.slots[i] != 0 { i = (i + 1) & m }
        self.slots[i] = v;
    }
}

pub fn hash(b: &[u8]) -> u32 {
    let mut h = 0x811c9dc5u32;
    for c in b { h = (h ^ *c as u32).wrapping_mul(0x01000193) }
    h ^ h >> 15
}
fn hash_sel(name: u32, params: &[Ty]) -> u32 { params.iter().fold(name.wrapping_mul(0x9E3779B1), |h, p| (h ^ p).wrapping_mul(0x01000193)) }

#[derive(Default)]
pub struct World {
    /// All names in one buffer, with the end of each.
    pub name_bytes: Vec<u8>,
    pub name_ends: Vec<u32>,
    name_table: Table,
    /// Name number to class number.
    pub class_of_name: Vec<u32>,
    pub classes: Vec<Class>,
    pub methods: Vec<Method>,
    pub fields: Vec<Field>,
    pub strs: Vec<Vec<u16>>,
    str_table: Table,
    /// Selectors: a name with parameter types.
    pub sels: Vec<(u32, Vec<Ty>)>,
    sel_table: Table,
    /// Typed tree of each method, in dense preorder bytes. Empty when there is none.
    pub trees: Vec<Vec<u8>>,
    /// The same method as macro tokens.
    pub tokens: Vec<Vec<u8>>,
    pub lib_classes: u32,
    pub lib_methods: u32,
    pub lib_strs: u32,
}

impl World {
    pub fn name(&self, id: u32) -> &str {
        let s = if id == 0 { 0 } else { self.name_ends[id as usize - 1] };
        std::str::from_utf8(&self.name_bytes[s as usize..self.name_ends[id as usize] as usize]).unwrap_or("?")
    }
    pub fn find_name(&self, s: &str) -> Option<u32> { self.name_table.find(hash(s.as_bytes()), |i| self.name(i) == s) }
    pub fn intern(&mut self, s: &str) -> u32 {
        if let Some(i) = self.find_name(s) { return i }
        self.name_bytes.extend_from_slice(s.as_bytes());
        self.name_ends.push(self.name_bytes.len() as u32);
        let id = self.name_ends.len() as u32 - 1;
        self.class_of_name.push(NONE);
        let mut t = std::mem::take(&mut self.name_table);
        t.add(hash(s.as_bytes()), id, |i| hash(self.name(i).as_bytes()));
        self.name_table = t;
        id
    }
    pub fn class(&self, s: &str) -> Option<u32> { self.find_name(s).map(|n| self.class_of_name[n as usize]).filter(|c| *c != NONE) }
    pub fn string(&mut self, s: &[u16]) -> u32 {
        let h = |s: &[u16]| s.iter().fold(0x811c9dc5u32, |h, c| (h ^ *c as u32).wrapping_mul(0x01000193));
        if let Some(i) = self.str_table.find(h(s), |i| self.strs[i as usize] == s) { return i }
        self.strs.push(s.to_vec());
        let id = self.strs.len() as u32 - 1;
        let strs = &self.strs;
        self.str_table.add(h(s), id, |i| h(&strs[i as usize]));
        id
    }
    pub fn selector(&mut self, name: u32, params: &[Ty]) -> u32 {
        let h = hash_sel(name, params);
        if let Some(i) = self.sel_table.find(h, |i| { let s = &self.sels[i as usize]; s.0 == name && s.1 == params }) { return i }
        self.sels.push((name, params.to_vec()));
        let id = self.sels.len() as u32 - 1;
        let sels = &self.sels;
        self.sel_table.add(h, id, |i| hash_sel(sels[i as usize].0, &sels[i as usize].1));
        id
    }
    pub fn subclass(&self, mut c: u32, of: u32) -> bool {
        if of == OBJECT { return true }
        while c != NONE {
            if c == of { return true }
            let k = &self.classes[c as usize];
            if k.ifs.iter().any(|i| self.subclass(*i, of)) { return true }
            c = k.sup;
        }
        false
    }
    /// The implementation of a selector for an object of class c: superclasses first, then default methods.
    pub fn resolve(&self, c: u32, sel: u32) -> Option<u32> {
        let mut k = c;
        while k != NONE {
            for m in &self.classes[k as usize].methods {
                let x = &self.methods[*m as usize];
                if x.sel == sel && x.flags & (super::front::ABSTRACT | super::front::STATIC) == 0 { return Some(*m) }
            }
            k = self.classes[k as usize].sup;
        }
        let mut k = c;
        while k != NONE {
            for i in &self.classes[k as usize].ifs { if let Some(m) = self.default_method(*i, sel) { return Some(m) } }
            k = self.classes[k as usize].sup;
        }
        None
    }
    fn default_method(&self, i: u32, sel: u32) -> Option<u32> {
        let k = &self.classes[i as usize];
        k.methods.iter().copied().find(|m| { let x = &self.methods[*m as usize]; x.sel == sel && x.flags & (super::front::ABSTRACT | super::front::STATIC) == 0 })
            .or_else(|| k.ifs.iter().find_map(|j| self.default_method(*j, sel)))
    }
    /// Wasm value type: 1 i32, 2 i64, 3 f64, 4..=10 arrays by kind, 11+c an object of class c (interfaces are Object).
    pub fn vt(&self, t: Ty) -> u32 {
        match t {
            VOID => 0,
            BOOL..=INT => 1, LONG => 2, DOUBLE => 3, NULL => 11,
            _ if dims(t) > 0 => 4 + kind(t - DIM),
            _ => { let c = t - CLS; if self.classes[c as usize].iface { 11 } else { 11 + c } }
        }
    }
    /// What a cast or instanceof checks: 0..=6 an array kind, 7+c a class or interface.
    pub fn cast_code(&self, t: Ty) -> u32 { if dims(t) > 0 { kind(t - DIM) } else { 7 + t - CLS } }
}

pub fn w32(o: &mut Vec<u8>, mut v: u32) { while v > 127 { o.push(v as u8 | 128); v >>= 7 } o.push(v as u8) }
pub fn w64(o: &mut Vec<u8>, mut v: u64) { while v > 127 { o.push(v as u8 | 128); v >>= 7 } o.push(v as u8) }
/// Signed LEB128, as WebAssembly constants need it.
pub fn s64(o: &mut Vec<u8>, mut v: i64) {
    loop {
        let b = v as u8 & 127;
        v >>= 7;
        if v == 0 && b & 64 == 0 || v == -1 && b & 64 != 0 { o.push(b); return }
        o.push(b | 128);
    }
}
/// A cursor over dense bytes. Reading past the end gives zeros, so damaged data cannot crash the compiler.
#[derive(Clone, Copy)]
pub struct Cur<'a> { pub b: &'a [u8], pub i: usize }
impl<'a> Cur<'a> {
    pub fn new(b: &'a [u8]) -> Self { Cur { b, i: 0 } }
    #[inline(always)]
    pub fn u8(&mut self) -> u8 { let v = self.b.get(self.i).copied().unwrap_or(0); self.i += 1; v }
    #[inline(always)]
    pub fn u32(&mut self) -> u32 {
        let v = self.u8();
        if v < 128 { return v as u32 }
        let (mut r, mut s) = (v as u32 & 127, 7);
        loop { let b = self.u8(); r |= (b as u32 & 127) << (s & 31); s += 7; if b < 128 { return r } }
    }
    pub fn i64(&mut self) -> i64 {
        let (mut r, mut s) = (0i64, 0);
        loop {
            let b = self.u8();
            r |= (b as i64 & 127) << (s & 63);
            s += 7;
            if b < 128 { return if s < 64 && b & 64 != 0 { r | -1i64 << s } else { r } }
        }
    }
    pub fn done(&self) -> bool { self.i >= self.b.len() }
}
