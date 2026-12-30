//! Reads and writes the parts of a WebAssembly module that the squeeze tool changes.
//!
//! All sections are kept in their original order. Sections that are not changed are stored as raw
//! bytes; the ones we inspect (types, imports, functions, memories, exports and code) are parsed
//! into a small tree. Unknown instructions stop the tool with their number.

pub fn read_u32(b: &[u8], pos: &mut usize) -> u32 {
    let mut result = 0u32;
    let mut shift = 0u32;
    loop {
        assert!(*pos < b.len(), "unexpected end of wasm binary");
        let x = b[*pos];
        *pos += 1;
        result |= ((x & 0x7f) as u32) << shift;
        if x < 0x80 {
            return result;
        }
        shift += 7;
        assert!(shift < 35, "unsigned LEB is too long");
    }
}

pub fn read_i64(b: &[u8], pos: &mut usize) -> i64 {
    let mut result = 0i64;
    let mut shift = 0u32;
    loop {
        assert!(*pos < b.len(), "unexpected end of wasm binary");
        let x = b[*pos];
        *pos += 1;
        result |= ((x & 0x7f) as i64) << shift;
        shift += 7;
        if x < 0x80 {
            if shift < 64 && x & 0x40 != 0 {
                result |= -1i64 << shift;
            }
            return result;
        }
        assert!(shift < 70, "signed LEB is too long");
    }
}

pub fn write_u32(out: &mut Vec<u8>, mut v: u32) {
    loop {
        let b = (v & 0x7f) as u8;
        v >>= 7;
        if v != 0 {
            out.push(b | 0x80);
        } else {
            out.push(b);
            return;
        }
    }
}

pub fn write_i64(out: &mut Vec<u8>, mut v: i64) {
    loop {
        let b = (v & 0x7f) as u8;
        v >>= 7;
        if v == 0 && b & 0x40 == 0 || v == -1 && b & 0x40 != 0 {
            out.push(b);
            return;
        }
        out.push(b | 0x80);
    }
}

fn read_str<'a>(b: &'a [u8], pos: &mut usize) -> &'a [u8] {
    let n = read_u32(b, pos) as usize;
    assert!(*pos + n <= b.len(), "string runs past the end of the section");
    let s = &b[*pos..*pos + n];
    *pos += n;
    s
}

/// Reads one value type, including a typed reference, and returns its exact bytes.
fn read_valtype(b: &[u8], pos: &mut usize) -> Vec<u8> {
    let start = *pos;
    assert!(*pos < b.len(), "missing value type");
    let first = b[*pos];
    *pos += 1;
    if first == 0x63 || first == 0x64 {
        let _ = read_i64(b, pos);
    }
    b[start..*pos].to_vec()
}

fn write_valtype(out: &mut Vec<u8>, t: &[u8]) {
    out.extend_from_slice(t);
}

#[derive(Clone, Debug, PartialEq)]
pub enum Imm {
    None,
    U32(u32),
    U32Pair(u32, u32),
    I32(i32),
    I64(i64),
    F32(u32),
    F64(u64),
    MemArg {
        align: u32,
        offset: u32,
        mem: Option<u32>,
    },
    BrTable {
        targets: Vec<u32>,
        default: u32,
    },
    SelectT(Vec<Vec<u8>>),
    /// Opcodes with the 0xfc prefix. `op` holds 0xfc00 + sub-opcode.
    Fc(Vec<u32>),
    Heaptype(i64),
}

#[derive(Clone, Debug)]
pub struct Instr {
    pub op: u32,
    pub imm: Imm,
    /// Scratch space for analysis: the flat token index.
    pub tag: usize,
}

#[derive(Clone, Debug, PartialEq)]
pub enum BlockType {
    Empty,
    Val(Vec<u8>),
    Type(u32),
}

#[derive(Clone, Debug)]
pub struct Block {
    pub op: u8,
    pub ty: BlockType,
    pub body: Vec<Node>,
    pub else_body: Option<Vec<Node>>,
    /// Scratch space for analysis: control frame id, flat start and one-past the end token.
    pub id: usize,
    pub start: usize,
    pub end: usize,
}

#[derive(Clone, Debug)]
pub enum Node {
    Instr(Instr),
    Block(Block),
}

#[derive(Clone, Debug)]
pub struct FuncType {
    pub params: Vec<Vec<u8>>,
    pub results: Vec<Vec<u8>>,
}

#[derive(Clone, Debug)]
pub struct TypeEntry {
    pub raw: Vec<u8>,
    pub func: Option<FuncType>,
}

impl TypeEntry {
    pub fn new_func(params: Vec<Vec<u8>>, results: Vec<Vec<u8>>) -> TypeEntry {
        let mut raw = Vec::new();
        raw.push(0x60);
        write_u32(&mut raw, params.len() as u32);
        for p in &params {
            write_valtype(&mut raw, p);
        }
        write_u32(&mut raw, results.len() as u32);
        for r in &results {
            write_valtype(&mut raw, r);
        }
        TypeEntry {
            raw,
            func: Some(FuncType { params, results }),
        }
    }
}

#[derive(Clone, Debug)]
pub struct Func {
    /// Local declaration groups: (count, value type bytes).
    pub locals: Vec<(u32, Vec<u8>)>,
    pub body: Vec<Node>,
}

#[derive(Clone, Debug)]
pub enum Sec {
    Types(Vec<TypeEntry>),
    Imports(Vec<Vec<u8>>),
    Functions(Vec<u32>),
    Memories(Vec<Vec<u8>>),
    Exports(Vec<Vec<u8>>),
    Code(Vec<Func>),
    Raw(u8, Vec<u8>),
}

pub struct Module {
    pub secs: Vec<Sec>,
    pub imported_func_types: Vec<u32>,
    pub imported_memories: usize,
}

fn parse_limits(b: &[u8], pos: &mut usize) -> u32 {
    let flags = read_u32(b, pos);
    let min = read_u32(b, pos);
    if flags & 1 != 0 {
        let _ = read_u32(b, pos);
    }
    if flags & 4 != 0 {
        let _ = read_u32(b, pos);
    }
    min
}

fn skip_tabletype(b: &[u8], pos: &mut usize) {
    let _ = read_valtype(b, pos);
    let _ = parse_limits(b, pos);
}

impl Module {
    pub fn parse(bytes: &[u8]) -> Module {
        assert!(bytes.len() >= 8 && &bytes[0..4] == b"\0asm", "not a WebAssembly module");
        assert!(&bytes[4..8] == b"\x01\0\0\0", "unsupported WebAssembly version");
        let mut secs = Vec::new();
        let mut imported_func_types = Vec::new();
        let mut imported_memories = 0usize;
        let mut pos = 8;
        while pos < bytes.len() {
            let id = bytes[pos];
            pos += 1;
            let len = read_u32(bytes, &mut pos) as usize;
            assert!(pos + len <= bytes.len(), "section runs past the end of the file");
            let payload = &bytes[pos..pos + len];
            pos += len;
            let sec = match id {
                1 => {
                    let mut p = 0;
                    let n = read_u32(payload, &mut p);
                    let mut types = Vec::new();
                    for _ in 0..n {
                        let start = p;
                        assert!(payload[p] == 0x60, "unsupported type form in type section");
                        p += 1;
                        let np = read_u32(payload, &mut p);
                        let mut params = Vec::new();
                        for _ in 0..np {
                            params.push(read_valtype(payload, &mut p));
                        }
                        let nr = read_u32(payload, &mut p);
                        let mut results = Vec::new();
                        for _ in 0..nr {
                            results.push(read_valtype(payload, &mut p));
                        }
                        types.push(TypeEntry {
                            raw: payload[start..p].to_vec(),
                            func: Some(FuncType { params, results }),
                        });
                    }
                    assert!(p == payload.len(), "trailing bytes in type section");
                    Sec::Types(types)
                }
                2 => {
                    let mut p = 0;
                    let n = read_u32(payload, &mut p);
                    let mut imports = Vec::new();
                    for _ in 0..n {
                        let start = p;
                        let _ = read_str(payload, &mut p);
                        let _ = read_str(payload, &mut p);
                        let kind = payload[p];
                        p += 1;
                        match kind {
                            0 => {
                                let ti = read_u32(payload, &mut p);
                                imported_func_types.push(ti);
                            }
                            1 => skip_tabletype(payload, &mut p),
                            2 => {
                                let _ = parse_limits(payload, &mut p);
                                imported_memories += 1;
                            }
                            3 => {
                                let _ = read_valtype(payload, &mut p);
                                p += 1;
                            }
                            4 => {
                                p += 1;
                                let _ = read_u32(payload, &mut p);
                            }
                            _ => panic!("unknown import kind {kind}"),
                        }
                        imports.push(payload[start..p].to_vec());
                    }
                    assert!(p == payload.len(), "trailing bytes in import section");
                    Sec::Imports(imports)
                }
                3 => {
                    let mut p = 0;
                    let n = read_u32(payload, &mut p);
                    let mut funcs = Vec::with_capacity(n as usize);
                    for _ in 0..n {
                        funcs.push(read_u32(payload, &mut p));
                    }
                    assert!(p == payload.len(), "trailing bytes in function section");
                    Sec::Functions(funcs)
                }
                5 => {
                    let mut p = 0;
                    let n = read_u32(payload, &mut p);
                    let mut memories = Vec::new();
                    for _ in 0..n {
                        let start = p;
                        let _ = parse_limits(payload, &mut p);
                        memories.push(payload[start..p].to_vec());
                    }
                    assert!(p == payload.len(), "trailing bytes in memory section");
                    Sec::Memories(memories)
                }
                7 => {
                    let mut p = 0;
                    let n = read_u32(payload, &mut p);
                    let mut exports = Vec::new();
                    for _ in 0..n {
                        let start = p;
                        let _ = read_str(payload, &mut p);
                        p += 1;
                        let _ = read_u32(payload, &mut p);
                        exports.push(payload[start..p].to_vec());
                    }
                    assert!(p == payload.len(), "trailing bytes in export section");
                    Sec::Exports(exports)
                }
                10 => {
                    let mut p = 0;
                    let n = read_u32(payload, &mut p);
                    let mut funcs = Vec::with_capacity(n as usize);
                    for _ in 0..n {
                        let size = read_u32(payload, &mut p) as usize;
                        let end = p + size;
                        assert!(end <= payload.len(), "function body runs past the section");
                        let mut q = p;
                        let nlocals = read_u32(payload, &mut q);
                        let mut locals = Vec::new();
                        for _ in 0..nlocals {
                            let count = read_u32(payload, &mut q);
                            let t = read_valtype(payload, &mut q);
                            locals.push((count, t));
                        }
                        let (body, stop) = parse_seq(payload, &mut q, end, true);
                        assert!(stop && q == end, "function body does not end where its size says");
                        funcs.push(Func { locals, body });
                        p = end;
                    }
                    assert!(p == payload.len(), "trailing bytes in code section");
                    Sec::Code(funcs)
                }
                _ => Sec::Raw(id, payload.to_vec()),
            };
            secs.push(sec);
        }
        Module {
            secs,
            imported_func_types,
            imported_memories,
        }
    }

    pub fn encode(&self) -> Vec<u8> {
        let mut out = Vec::new();
        out.extend_from_slice(b"\0asm\x01\0\0\0");
        for sec in &self.secs {
            let (id, payload) = match sec {
                Sec::Types(types) => {
                    let mut d = Vec::new();
                    write_u32(&mut d, types.len() as u32);
                    for t in types {
                        d.extend_from_slice(&t.raw);
                    }
                    (1u8, d)
                }
                Sec::Imports(imports) => {
                    let mut d = Vec::new();
                    write_u32(&mut d, imports.len() as u32);
                    for entry in imports {
                        d.extend_from_slice(entry);
                    }
                    (2, d)
                }
                Sec::Functions(funcs) => {
                    let mut d = Vec::new();
                    write_u32(&mut d, funcs.len() as u32);
                    for t in funcs {
                        write_u32(&mut d, *t);
                    }
                    (3, d)
                }
                Sec::Memories(memories) => {
                    let mut d = Vec::new();
                    write_u32(&mut d, memories.len() as u32);
                    for m in memories {
                        d.extend_from_slice(m);
                    }
                    (5, d)
                }
                Sec::Exports(exports) => {
                    let mut d = Vec::new();
                    write_u32(&mut d, exports.len() as u32);
                    for e in exports {
                        d.extend_from_slice(e);
                    }
                    (7, d)
                }
                Sec::Code(funcs) => {
                    let mut d = Vec::new();
                    write_u32(&mut d, funcs.len() as u32);
                    for f in funcs {
                        let mut body = Vec::new();
                        write_u32(&mut body, f.locals.len() as u32);
                        for (count, t) in &f.locals {
                            write_u32(&mut body, *count);
                            body.extend_from_slice(t);
                        }
                        encode_seq(&mut body, &f.body);
                        body.push(0x0b);
                        write_u32(&mut d, body.len() as u32);
                        d.extend_from_slice(&body);
                    }
                    (10, d)
                }
                Sec::Raw(id, raw) => (*id, raw.clone()),
            };
            out.push(id);
            write_u32(&mut out, payload.len() as u32);
            out.extend_from_slice(&payload);
        }
        out
    }

    pub fn memories_mut(&mut self) -> &mut Vec<Vec<u8>> {
        let at = self.secs.iter().position(|s| matches!(s, Sec::Memories(_)));
        if let Some(at) = at {
            if let Sec::Memories(m) = &mut self.secs[at] {
                return m;
            }
            unreachable!();
        }
        self.insert_section(5, Sec::Memories(Vec::new()));
        let at = self.secs.iter().position(|s| matches!(s, Sec::Memories(_))).unwrap();
        if let Sec::Memories(m) = &mut self.secs[at] { m } else { unreachable!() }
    }

    pub fn exports_mut(&mut self) -> &mut Vec<Vec<u8>> {
        let at = self.secs.iter().position(|s| matches!(s, Sec::Exports(_)));
        if let Some(at) = at {
            if let Sec::Exports(e) = &mut self.secs[at] {
                return e;
            }
            unreachable!();
        }
        self.insert_section(7, Sec::Exports(Vec::new()));
        let at = self.secs.iter().position(|s| matches!(s, Sec::Exports(_))).unwrap();
        if let Sec::Exports(e) = &mut self.secs[at] { e } else { unreachable!() }
    }

    fn section_rank(id: u8) -> u8 {
        match id {
            0 => 0,
            1 => 1,
            2 => 2,
            3 => 3,
            4 => 4,
            5 => 5,
            6 => 6,
            7 => 7,
            8 => 8,
            9 => 9,
            12 => 10,
            10 => 11,
            11 => 12,
            _ => 13,
        }
    }

    fn insert_section(&mut self, id: u8, sec: Sec) {
        let rank = Module::section_rank(id);
        let mut at = self.secs.len();
        for (i, s) in self.secs.iter().enumerate() {
            let sid = match s {
                Sec::Types(_) => 1,
                Sec::Imports(_) => 2,
                Sec::Functions(_) => 3,
                Sec::Memories(_) => 5,
                Sec::Exports(_) => 7,
                Sec::Code(_) => 10,
                Sec::Raw(id, _) => *id,
            };
            if Module::section_rank(sid) > rank {
                at = i;
                break;
            }
        }
        self.secs.insert(at, sec);
    }

    pub fn types(&self) -> &[TypeEntry] {
        for s in &self.secs {
            if let Sec::Types(t) = s {
                return t;
            }
        }
        &[]
    }

    pub fn types_mut(&mut self) -> &mut Vec<TypeEntry> {
        let at = self.secs.iter().position(|s| matches!(s, Sec::Types(_)));
        if let Some(at) = at {
            if let Sec::Types(t) = &mut self.secs[at] {
                return t;
            }
            unreachable!();
        }
        self.secs.insert(0, Sec::Types(Vec::new()));
        if let Sec::Types(t) = &mut self.secs[0] { t } else { unreachable!() }
    }

    pub fn functions(&self) -> &[u32] {
        for s in &self.secs {
            if let Sec::Functions(f) = s {
                return f;
            }
        }
        &[]
    }

    pub fn functions_mut(&mut self) -> &mut Vec<u32> {
        let at = self.secs.iter().position(|s| matches!(s, Sec::Functions(_)));
        if let Some(at) = at {
            if let Sec::Functions(f) = &mut self.secs[at] {
                return f;
            }
            unreachable!();
        }
        self.secs.push(Sec::Functions(Vec::new()));
        let at = self.secs.len() - 1;
        if let Sec::Functions(f) = &mut self.secs[at] { f } else { unreachable!() }
    }

    pub fn code_mut(&mut self) -> &mut Vec<Func> {
        let at = self.secs.iter().position(|s| matches!(s, Sec::Code(_)));
        if let Some(at) = at {
            if let Sec::Code(c) = &mut self.secs[at] {
                return c;
            }
            unreachable!();
        }
        self.secs.push(Sec::Code(Vec::new()));
        let at = self.secs.len() - 1;
        if let Sec::Code(c) = &mut self.secs[at] { c } else { unreachable!() }
    }

    pub fn code(&self) -> &[Func] {
        for s in &self.secs {
            if let Sec::Code(c) = s {
                return c;
            }
        }
        &[]
    }

    pub fn type_of_func(&self, idx: u32) -> u32 {
        if (idx as usize) < self.imported_func_types.len() {
            return self.imported_func_types[idx as usize];
        }
        let fi = idx as usize - self.imported_func_types.len();
        self.functions()[fi]
    }

    pub fn func_type(&self, idx: u32) -> &FuncType {
        let ti = self.type_of_func(idx) as usize;
        let t = &self.types()[ti];
        t.func.as_ref().expect("function has a non-function type")
    }

    pub fn func_type_by_index(&self, ty: u32) -> &FuncType {
        let t = &self.types()[ty as usize];
        t.func.as_ref().expect("function has a non-function type")
    }

    /// Reuses an equal function type or appends one. Returns its type index.
    pub fn intern_type(&mut self, params: Vec<Vec<u8>>, results: Vec<Vec<u8>>) -> u32 {
        for (i, t) in self.types().iter().enumerate() {
            if let Some(f) = &t.func {
                if f.params == params && f.results == results {
                    return i as u32;
                }
            }
        }
        let idx = self.types().len() as u32;
        self.types_mut().push(TypeEntry::new_func(params, results));
        idx
    }
}

fn parse_blocktype(b: &[u8], pos: &mut usize) -> BlockType {
    assert!(*pos < b.len(), "missing block type");
    let first = b[*pos];
    if first == 0x40 {
        *pos += 1;
        return BlockType::Empty;
    }
    if first == 0x63 || first == 0x64 || (first >= 0x41 && first <= 0x7f) {
        return BlockType::Val(read_valtype(b, pos));
    }
    if first < 0x40 {
        *pos += 1;
        return BlockType::Type(first as u32);
    }
    let v = read_i64(b, pos);
    assert!(v >= 0, "negative block type that is not a value type");
    BlockType::Type(v as u32)
}

fn encode_blocktype(out: &mut Vec<u8>, ty: &BlockType) {
    match ty {
        BlockType::Empty => out.push(0x40),
        BlockType::Val(v) => out.extend_from_slice(v),
        BlockType::Type(t) => write_i64(out, *t as i64),
    }
}

/// Parses a sequence until its final `end` (stop=true) or an `else`. At top level a function body
/// may not end at `else`.
fn parse_seq(b: &[u8], pos: &mut usize, limit: usize, top: bool) -> (Vec<Node>, bool) {
    let mut nodes = Vec::new();
    loop {
        assert!(*pos < limit, "code runs past its end");
        let op = b[*pos];
        if op == 0x0b {
            *pos += 1;
            return (nodes, true);
        }
        if op == 0x05 {
            assert!(!top, "else at the top of a function");
            *pos += 1;
            return (nodes, false);
        }
        if op == 0x02 || op == 0x03 || op == 0x04 {
            *pos += 1;
            let ty = parse_blocktype(b, pos);
            let (body, stop) = parse_seq(b, pos, limit, false);
            let else_body = if op == 0x04 && !stop {
                let (e, stop2) = parse_seq(b, pos, limit, false);
                assert!(stop2, "if without end");
                Some(e)
            } else {
                assert!(stop, "block without end");
                None
            };
            nodes.push(Node::Block(Block {
                op,
                ty,
                body,
                else_body,
                id: 0,
                start: 0,
                end: 0,
            }));
            continue;
        }
        nodes.push(Node::Instr(parse_instr(b, pos)));
    }
}

fn parse_instr(b: &[u8], pos: &mut usize) -> Instr {
    assert!(*pos < b.len(), "missing instruction");
    let op = b[*pos];
    *pos += 1;
    let mut imm = Imm::None;
    match op {
        0x00 | 0x01 | 0x0f | 0x1a | 0x1b | 0xd1 | 0xd3 | 0xd4 => {}
        0x0c | 0x0d | 0x10 | 0x12 | 0x14 | 0x15 | 0x20 | 0x21 | 0x22 | 0x23 | 0x24 | 0x25 | 0x26 | 0x3f | 0x40 | 0xd2 | 0xd5 | 0xd6 => {
            imm = Imm::U32(read_u32(b, pos));
        }
        0x0e => {
            let n = read_u32(b, pos);
            let mut targets = Vec::new();
            for _ in 0..n {
                targets.push(read_u32(b, pos));
            }
            let default = read_u32(b, pos);
            imm = Imm::BrTable { targets, default };
        }
        0x11 | 0x13 => {
            let a = read_u32(b, pos);
            let b2 = read_u32(b, pos);
            imm = Imm::U32Pair(a, b2);
        }
        0x1c => {
            let n = read_u32(b, pos);
            let mut types = Vec::new();
            for _ in 0..n {
                types.push(read_valtype(b, pos));
            }
            imm = Imm::SelectT(types);
        }
        0x28..=0x3e => {
            let raw = read_u32(b, pos);
            let (align, mem) = if raw & 0x40 != 0 { (raw & !0x40, Some(read_u32(b, pos))) } else { (raw, None) };
            let offset = read_u32(b, pos);
            imm = Imm::MemArg { align, offset, mem };
        }
        0x41 => imm = Imm::I32(read_i64(b, pos) as i32),
        0x42 => imm = Imm::I64(read_i64(b, pos)),
        0x43 => {
            assert!(*pos + 4 <= b.len(), "f32 constant runs past end");
            imm = Imm::F32(u32::from_le_bytes(b[*pos..*pos + 4].try_into().unwrap()));
            *pos += 4;
        }
        0x44 => {
            assert!(*pos + 8 <= b.len(), "f64 constant runs past end");
            imm = Imm::F64(u64::from_le_bytes(b[*pos..*pos + 8].try_into().unwrap()));
            *pos += 8;
        }
        0x45..=0xc4 => {}
        0xd0 => imm = Imm::Heaptype(read_i64(b, pos)),
        0xfb => panic!("unknown opcode 0xfb (gc prefix)"),
        0xfc => {
            let sub = read_u32(b, pos);
            let mut args = Vec::new();
            match sub {
                0..=7 => {}
                8 | 10 | 12 | 14 => {
                    args.push(read_u32(b, pos));
                    args.push(read_u32(b, pos));
                }
                9 | 11 | 13 | 15 | 16 | 17 => args.push(read_u32(b, pos)),
                _ => panic!("unknown opcode 0xfc {sub}"),
            }
            return Instr {
                op: 0xfc00 + sub,
                imm: Imm::Fc(args),
                tag: 0,
            };
        }
        0xfd => panic!("unknown opcode 0xfd (simd prefix)"),
        0xfe => panic!("unknown opcode 0xfe (atomic prefix)"),
        _ => panic!("unknown opcode 0x{op:02x}"),
    }
    Instr { op: op as u32, imm, tag: 0 }
}

fn encode_instr(out: &mut Vec<u8>, ins: &Instr) {
    if ins.op >= 0xfc00 {
        out.push(0xfc);
        write_u32(out, ins.op - 0xfc00);
        if let Imm::Fc(args) = &ins.imm {
            for a in args {
                write_u32(out, *a);
            }
        }
        return;
    }
    out.push(ins.op as u8);
    match &ins.imm {
        Imm::None => {}
        Imm::U32(v) => write_u32(out, *v),
        Imm::U32Pair(a, b) => {
            write_u32(out, *a);
            write_u32(out, *b);
        }
        Imm::I32(v) => write_i64(out, *v as i64),
        Imm::I64(v) => write_i64(out, *v),
        Imm::F32(v) => out.extend_from_slice(&v.to_le_bytes()),
        Imm::F64(v) => out.extend_from_slice(&v.to_le_bytes()),
        Imm::MemArg { align, offset, mem } => {
            let flags = if mem.is_some() { align | 0x40 } else { *align };
            write_u32(out, flags);
            if let Some(m) = mem {
                write_u32(out, *m);
            }
            write_u32(out, *offset);
        }
        Imm::BrTable { targets, default } => {
            write_u32(out, targets.len() as u32);
            for t in targets {
                write_u32(out, *t);
            }
            write_u32(out, *default);
        }
        Imm::SelectT(types) => {
            write_u32(out, types.len() as u32);
            for t in types {
                out.extend_from_slice(t);
            }
        }
        Imm::Fc(_) => unreachable!("Fc immediate on a non-prefixed opcode"),
        Imm::Heaptype(v) => write_i64(out, *v),
    }
}

fn encode_seq(out: &mut Vec<u8>, nodes: &[Node]) {
    for node in nodes {
        match node {
            Node::Instr(i) => encode_instr(out, i),
            Node::Block(b) => {
                out.push(b.op);
                encode_blocktype(out, &b.ty);
                encode_seq(out, &b.body);
                if let Some(e) = &b.else_body {
                    out.push(0x05);
                    encode_seq(out, e);
                }
                out.push(0x0b);
            }
        }
    }
}

pub fn seq_bytes(nodes: &[Node]) -> usize {
    let mut v = Vec::new();
    encode_seq(&mut v, nodes);
    v.len()
}

pub fn local_decl_bytes(locals: &[(u32, Vec<u8>)]) -> usize {
    let mut v = Vec::new();
    write_u32(&mut v, locals.len() as u32);
    for (count, t) in locals {
        write_u32(&mut v, *count);
        v.extend_from_slice(t);
    }
    v.len()
}

pub fn func_body_bytes(f: &Func) -> usize {
    let mut body = Vec::new();
    write_u32(&mut body, f.locals.len() as u32);
    for (count, t) in &f.locals {
        write_u32(&mut body, *count);
        body.extend_from_slice(t);
    }
    let mut seq = Vec::new();
    encode_seq(&mut seq, &f.body);
    body.extend_from_slice(&seq);
    body.push(0x0b);
    body.len()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn round_trip_qahwa() {
        let root = concat!(env!("CARGO_MANIFEST_DIR"), "/..");
        let wasm = std::fs::read(format!("{root}/target/qahwa.wasm")).expect("compiler/target/qahwa.wasm");
        let module = Module::parse(&wasm);
        let again = module.encode();
        assert_eq!(wasm.len(), again.len(), "round trip changed module size");
        assert!(wasm == again, "round trip changed bytes");
        let tmp = std::env::temp_dir().join("squeeze-roundtrip.wasm");
        std::fs::write(&tmp, &again).unwrap();
        let out = std::process::Command::new(concat!(env!("CARGO_MANIFEST_DIR"), "/../../.tools/bin/wasm-tools"))
            .arg("validate")
            .arg(&tmp)
            .output()
            .unwrap();
        assert!(out.status.success(), "wasm-tools validate failed: {}", String::from_utf8_lossy(&out.stderr));
    }
}
