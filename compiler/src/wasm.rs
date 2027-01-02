//! Writes WebAssembly: numbers, sections, and the opcodes we use.
use alloc::vec::Vec;

/// A type of a value: its code, or for a reference to a struct or array `REF` plus its number.
pub type W = u32;
pub const I32: W = 0x7f;
pub const I64: W = 0x7e;
pub const F32: W = 0x7d;
pub const F64: W = 0x7c;
pub const EXTERNREF: W = 0x6f;
/// Stands for the number of a type that has no objects. Its last byte is its code.
pub const NOTHING: W = 1 << 28 | 0x71;
/// The type of `null` alone.
pub const NULLREF: W = REF | NOTHING;
/// A block that gives nothing.
pub const EMPTY: W = 0x40;
/// A block with the function type of this number.
pub const BY_TYPE: W = 1 << 29;
pub const REF: W = 1 << 30;
/// Added to `REF`: never null.
pub const SOLID: W = 1 << 31;

macro_rules! ops {
    ($($name:ident $code:literal)*) => { $(pub const $name: u8 = $code;)* };
}
ops! {
    UNREACHABLE 0x00 BLOCK 0x02 LOOP 0x03 IF 0x04 ELSE 0x05 THROW 0x08 END 0x0b BR 0x0c BR_IF 0x0d BR_TABLE 0x0e
    RETURN 0x0f CALL 0x10 CALL_REF 0x14 DROP 0x1a SELECT 0x1b SELECT_T 0x1c TRY_TABLE 0x1f
    LOCAL_GET 0x20 LOCAL_SET 0x21 LOCAL_TEE 0x22 GLOBAL_GET 0x23 GLOBAL_SET 0x24
    I32_LOAD 0x28 I32_LOAD8_U 0x2d I32_STORE 0x36 I32_STORE8 0x3a MEMORY_GROW 0x40
    I32_CONST 0x41 I64_CONST 0x42 F32_CONST 0x43 F64_CONST 0x44
    I32_EQZ 0x45 I32_EQ 0x46 I32_LT_S 0x48 I32_LT_U 0x49 I32_GT_U 0x4b I32_LE_U 0x4d I32_GE_U 0x4f
    I64_EQZ 0x50 I64_EQ 0x51
    I32_ADD 0x6a I32_SUB 0x6b I32_AND 0x71 I32_OR 0x72 I32_XOR 0x73 I32_SHL 0x74 I32_SHR_U 0x76
    I64_SUB 0x7d I64_XOR 0x85 F32_NEG 0x8c F64_NEG 0x9a
    I32_CLZ 0x67 I32_CTZ 0x68 I32_POPCNT 0x69 I32_DIV_U 0x6e I32_REM_U 0x70 I64_CLZ 0x79 I64_DIV_U 0x80 I64_REM_U 0x82
    F32_ABS 0x8b F32_MIN 0x96 F32_MAX 0x97 F64_ABS 0x99 F64_CEIL 0x9b F64_FLOOR 0x9c F64_NEAREST 0x9e F64_SQRT 0x9f F64_MIN 0xa4
    F64_MAX 0xa5 I32_WRAP 0xa7 I64_EXTEND_S 0xac I64_REINTERPRET 0xbd I32_REINTERPRET 0xbc F32_REINTERPRET 0xbe F64_REINTERPRET 0xbf
    I32_EXTEND8 0xc0 I32_EXTEND16 0xc1
    REF_NULL 0xd0 REF_IS_NULL 0xd1 REF_FUNC 0xd2 REF_EQ 0xd3 REF_AS_NON_NULL 0xd4 BR_ON_NULL 0xd5
    // After the prefix GC:
    STRUCT_NEW 0 STRUCT_GET 2 STRUCT_SET 5
    ARRAY_NEW_DEFAULT 7 ARRAY_NEW_FIXED 8 ARRAY_NEW_DATA 9 ARRAY_GET 11 ARRAY_GET_U 13 ARRAY_SET 14 ARRAY_LEN 15
    ARRAY_COPY 17 REF_TEST 20 REF_CAST 22 REF_CAST_NULL 23 BR_ON_CAST 24
    GC 0xfb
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

/// The number of a type where `null` could stand, too.
pub fn heap_type(out: &mut Vec<u8>, t: u32) {
    if t == NOTHING { out.push(t as u8) } else { signed(out, t as i64) }
}
pub fn value_type(out: &mut Vec<u8>, t: W) {
    if t & REF != 0 {
        out.push(if t & SOLID != 0 { 0x64 } else { 0x63 });
        heap_type(out, t & !(REF | SOLID));
    } else if t & BY_TYPE != 0 {
        signed(out, (t & !BY_TYPE) as i64);
    } else {
        out.push(t as u8)
    }
}
fn list(out: &mut Vec<u8>, types: &[W]) {
    unsigned(out, types.len() as u32);
    for t in types {
        value_type(out, *t)
    }
}
/// The bytes of a function type.
pub fn function_type(params: &[W], results: &[W]) -> Vec<u8> {
    let mut t = Vec::with_capacity(params.len() + results.len() + 3);
    t.push(0x60);
    list(&mut t, params);
    list(&mut t, results);
    t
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
