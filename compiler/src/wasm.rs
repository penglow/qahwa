//! Writes WebAssembly: numbers, sections, and the opcodes we use.
use alloc::collections::BTreeMap;
use alloc::vec::Vec;

pub const I32: u8 = 0x7f;
pub const I64: u8 = 0x7e;
pub const F32: u8 = 0x7d;
pub const F64: u8 = 0x7c;
pub const EXTERNREF: u8 = 0x6f;
/// A block that gives nothing.
pub const EMPTY: u8 = 0x40;

macro_rules! ops {
    ($($name:ident $code:literal)*) => { $(pub const $name: u8 = $code;)* };
}
ops! {
    UNREACHABLE 0x00 BLOCK 0x02 LOOP 0x03 IF 0x04 ELSE 0x05 THROW 0x08 END 0x0b BR 0x0c BR_IF 0x0d BR_TABLE 0x0e
    RETURN 0x0f CALL 0x10 DROP 0x1a TRY_TABLE 0x1f
    LOCAL_GET 0x20 LOCAL_SET 0x21 LOCAL_TEE 0x22 GLOBAL_GET 0x23 GLOBAL_SET 0x24
    I32_LOAD 0x28 I32_LOAD8_U 0x2d I32_STORE 0x36 I32_STORE8 0x3a MEMORY_GROW 0x40
    I32_CONST 0x41 I64_CONST 0x42 F32_CONST 0x43 F64_CONST 0x44
    I32_EQZ 0x45 I32_EQ 0x46 I32_LT_S 0x48
    I64_EQZ 0x50 I64_EQ 0x51
    I32_ADD 0x6a I32_SUB 0x6b I32_AND 0x71 I32_XOR 0x73 I32_SHL 0x74 I32_SHR_U 0x76
    I64_SUB 0x7d I64_XOR 0x85 F32_NEG 0x8c F64_NEG 0x9a
    I32_WRAP 0xa7 I64_EXTEND_S 0xac I64_REINTERPRET 0xbd I32_REINTERPRET 0xbc F64_REINTERPRET 0xbf
    I32_EXTEND8 0xc0 I32_EXTEND16 0xc1
}

pub fn unsigned(out: &mut Vec<u8>, mut v: u32) {
    while v >= 0x80 {
        out.push(v as u8 | 0x80);
        v >>= 7;
    }
    out.push(v as u8);
}
pub fn signed(out: &mut Vec<u8>, mut v: i64) {
    loop {
        let b = v as u8 & 0x7f;
        v >>= 7;
        if v == 0 && b & 0x40 == 0 || v == -1 && b & 0x40 != 0 {
            return out.push(b);
        }
        out.push(b | 0x80);
    }
}
pub fn name(out: &mut Vec<u8>, s: &[u8]) {
    unsigned(out, s.len() as u32);
    out.extend_from_slice(s);
}

/// A section that is a list of entries.
#[derive(Default)]
pub struct List {
    pub count: u32,
    pub bytes: Vec<u8>,
}
impl List {
    /// Starts a new entry and returns its number.
    pub fn next(&mut self) -> u32 {
        self.count += 1;
        self.count - 1
    }
}

/// Function types, each once.
#[derive(Default)]
pub struct Types {
    list: List,
    known: BTreeMap<Vec<u8>, u32>,
}
impl Types {
    pub fn get(&mut self, params: &[u8], results: &[u8]) -> u32 {
        let mut t = Vec::with_capacity(params.len() + results.len() + 3);
        t.push(0x60);
        name(&mut t, params);
        name(&mut t, results);
        if let Some(i) = self.known.get(&t) {
            return *i;
        }
        let i = self.list.next();
        self.list.bytes.extend_from_slice(&t);
        self.known.insert(t, i);
        i
    }
    pub fn section(&self, out: &mut Vec<u8>) {
        section(out, 1, &self.list)
    }
}

/// Appends a section, unless it is empty.
pub fn section(out: &mut Vec<u8>, id: u8, list: &List) {
    if list.count == 0 {
        return;
    }
    out.push(id);
    let mut count = Vec::new();
    unsigned(&mut count, list.count);
    unsigned(out, (count.len() + list.bytes.len()) as u32);
    out.extend_from_slice(&count);
    out.extend_from_slice(&list.bytes);
}
