//! Splits cold regions of hot functions into new functions.

use crate::wasm::*;
use std::collections::BTreeMap;

/// The later dense form keeps about 45% of the bytes of a cold function.
const KEPT: f64 = 0.45;
const MAX_WAYS: usize = 4;
const MAX_PARAMS: usize = 10;
const MAX_RESULTS: usize = 6;
/// Fixed bytes a new function adds besides its body and locals (function and body headers).
const FUNC_OVERHEAD: usize = 18;

#[derive(Clone, Debug, Default)]
pub struct Report {
    pub rows: Vec<Row>,
    pub skipped: Vec<(String, usize)>,
}

#[derive(Clone, Debug, Default)]
pub struct Row {
    pub func: u32,
    pub regions: usize,
    pub moved: usize,
    pub added: usize,
}

impl Report {
    pub fn print(&self) {
        println!("{:>5} {:>8} {:>8} {:>8}", "func", "regions", "moved", "added");
        let mut regions = 0;
        let mut moved = 0;
        let mut added = 0;
        for r in &self.rows {
            println!("{:>5} {:>8} {:>8} {:>8}", r.func, r.regions, r.moved, r.added);
            regions += r.regions;
            moved += r.moved;
            added += r.added;
        }
        println!("{:>5} {:>8} {:>8} {:>8}", "total", regions, moved, added);
        if !self.skipped.is_empty() {
            println!("\nnot moved:");
            for (why, bytes) in &self.skipped {
                println!("{:>8}  {}", bytes, why);
            }
        }
    }
}

#[derive(Clone, Debug, Default)]
pub struct Options {
    pub limit: f64,
    pub all: bool,
    pub report: bool,
}

pub struct Counts {
    pub nblocks: usize,
    pub programs: u32,
    pub sums: Vec<f64>,
}

impl Counts {
    pub fn parse(bytes: &[u8]) -> Counts {
        assert!(bytes.len() >= 8, "counts file is too short");
        let nblocks = u32::from_le_bytes(bytes[0..4].try_into().unwrap()) as usize;
        let programs = u32::from_le_bytes(bytes[4..8].try_into().unwrap());
        assert!(bytes.len() == 8 + nblocks * 8, "counts file has the wrong size");
        let mut sums = Vec::with_capacity(nblocks);
        for i in 0..nblocks {
            let at = 8 + i * 8;
            sums.push(f64::from_le_bytes(bytes[at..at + 8].try_into().unwrap()));
        }
        Counts { nblocks, programs, sums }
    }
}

type Bits = Vec<u64>;

fn set_bit(b: &mut [u64], i: usize) {
    b[i >> 6] |= 1u64 << (i & 63);
}

fn get_bit(b: &[u64], i: usize) -> bool {
    (b[i >> 6] >> (i & 63)) & 1 != 0
}

fn empty_bits(n: usize) -> Bits {
    vec![0u64; (n + 63) / 64]
}

#[derive(Clone, Debug)]
enum TokKind {
    Instr(Instr),
    Head { frame: usize },
    Else { frame: usize },
    End { frame: usize },
}

#[derive(Clone, Debug)]
struct Tok {
    kind: TokKind,
    block_id: Option<usize>,
    height_before: Option<u32>,
    height_after: Option<u32>,
    /// Resolved branch target frame(s); a function frame is id 0.
    targets: Vec<usize>,
}

#[derive(Clone, Debug)]
struct FrameInfo {
    kind: u8,
    params: Vec<Vec<u8>>,
    results: Vec<Vec<u8>>,
    header_idx: usize,
    else_idx: Option<usize>,
    end_idx: usize,
    frame_height: u32,
    body_start_height: u32,
}

struct Builder<'a> {
    module: &'a Module,
    tokens: Vec<Tok>,
    frames: Vec<FrameInfo>,
    stack: Vec<usize>,
    want: bool,
    cur_block: Option<usize>,
    next_block: usize,
}

fn block_sig(module: &Module, ty: &BlockType) -> (Vec<Vec<u8>>, Vec<Vec<u8>>) {
    match ty {
        BlockType::Empty => (Vec::new(), Vec::new()),
        BlockType::Val(v) => (Vec::new(), vec![v.clone()]),
        BlockType::Type(t) => {
            let f = module.func_type_by_index(*t);
            (f.params.clone(), f.results.clone())
        }
    }
}

fn resets_want(op: u32) -> bool {
    matches!(op, 0x00 | 0x02 | 0x03 | 0x04 | 0x05 | 0x0b | 0x0c | 0x0d | 0x0e | 0x0f)
}

impl<'a> Builder<'a> {
    fn new(module: &'a Module, results: Vec<Vec<u8>>) -> Builder<'a> {
        let frames = vec![FrameInfo {
            kind: 0,
            params: Vec::new(),
            results,
            header_idx: 0,
            else_idx: None,
            end_idx: 0,
            frame_height: 0,
            body_start_height: 0,
        }];
        Builder {
            module,
            tokens: Vec::new(),
            frames,
            stack: vec![0],
            want: true,
            cur_block: None,
            next_block: 0,
        }
    }

    fn maybe_block(&mut self) -> Option<usize> {
        if self.want {
            let id = self.next_block;
            self.next_block += 1;
            self.cur_block = Some(id);
            self.want = false;
        }
        self.cur_block
    }

    fn push_tok(&mut self, kind: TokKind, block_id: Option<usize>, targets: Vec<usize>) -> usize {
        let idx = self.tokens.len();
        self.tokens.push(Tok {
            kind,
            block_id,
            height_before: None,
            height_after: None,
            targets,
        });
        idx
    }

    fn resolve(&self, depth: u32) -> usize {
        let d = depth as usize;
        assert!(d < self.stack.len(), "branch depth {d} is outside the function");
        self.stack[self.stack.len() - 1 - d]
    }

    fn walk_seq(&mut self, nodes: &mut Vec<Node>) {
        for node in nodes.iter_mut() {
            match node {
                Node::Instr(ins) => {
                    let bid = self.maybe_block();
                    let idx = self.tokens.len();
                    ins.tag = idx;
                    let op = ins.op;
                    let mut targets = Vec::new();
                    if op == 0x0f {
                        targets.push(0);
                    } else if op == 0x0c || op == 0x0d {
                        if let Imm::U32(d) = ins.imm {
                            targets.push(self.resolve(d));
                        }
                    } else if op == 0x0e {
                        if let Imm::BrTable { targets: ts, default } = &ins.imm {
                            for &d in ts {
                                targets.push(self.resolve(d));
                            }
                            targets.push(self.resolve(*default));
                        }
                    }
                    self.push_tok(TokKind::Instr(ins.clone()), bid, targets);
                    if resets_want(op) {
                        self.want = true;
                    }
                }
                Node::Block(block) => {
                    let header_bid = self.maybe_block();
                    let frame_id = self.frames.len();
                    let (params, results) = block_sig(self.module, &block.ty);
                    let header_idx = self.tokens.len();
                    self.frames.push(FrameInfo {
                        kind: block.op,
                        params,
                        results,
                        header_idx,
                        else_idx: None,
                        end_idx: 0,
                        frame_height: 0,
                        body_start_height: 0,
                    });
                    self.stack.push(frame_id);
                    self.push_tok(TokKind::Head { frame: frame_id }, header_bid, Vec::new());
                    self.want = true;
                    self.walk_seq(&mut block.body);
                    if block.else_body.is_some() {
                        self.want = true;
                        let else_idx = self.tokens.len();
                        self.frames[frame_id].else_idx = Some(else_idx);
                        self.push_tok(TokKind::Else { frame: frame_id }, None, Vec::new());
                        let mut else_body = block.else_body.take().unwrap();
                        self.walk_seq(&mut else_body);
                        block.else_body = Some(else_body);
                    }
                    self.want = true;
                    let end_idx = self.tokens.len();
                    self.frames[frame_id].end_idx = end_idx;
                    self.push_tok(TokKind::End { frame: frame_id }, None, Vec::new());
                    self.stack.pop();
                    block.id = frame_id;
                    block.start = header_idx;
                    block.end = end_idx + 1;
                }
            }
        }
    }
}

fn simple_effect(ins: &Instr, module: &Module) -> (u32, u32) {
    let op = ins.op;
    if op >= 0xfc00 {
        return match op - 0xfc00 {
            0..=7 => (1, 1),
            8 => (3, 0),
            9 => (0, 0),
            10 => (3, 0),
            11 => (3, 0),
            12 => (3, 0),
            13 => (0, 0),
            14 => (3, 0),
            15 => (2, 1),
            16 => (0, 1),
            17 => (3, 0),
            sub => panic!("unhandled 0xfc instruction {sub}"),
        };
    }
    match op {
        0x01 => (0, 0), // nop
        0x10 | 0x12 => {
            if let Imm::U32(fi) = ins.imm {
                let t = module.func_type(fi);
                (t.params.len() as u32, t.results.len() as u32)
            } else {
                panic!("call without function index");
            }
        }
        0x11 | 0x13 => {
            if let Imm::U32Pair(ti, _) = ins.imm {
                let t = module.func_type_by_index(ti);
                (t.params.len() as u32 + 1, t.results.len() as u32)
            } else {
                panic!("call_indirect without type");
            }
        }
        0x14 | 0x15 => {
            if let Imm::U32(ti) = ins.imm {
                let t = module.func_type_by_index(ti);
                (t.params.len() as u32 + 1, t.results.len() as u32)
            } else {
                panic!("call_ref without type");
            }
        }
        0x1a => (1, 0),               // drop
        0x1b | 0x1c => (3, 1),        // select, select_t
        0x20 | 0x23 | 0xd2 => (0, 1), // local.get, global.get, ref.func
        0x21 | 0x22 => (1, if op == 0x22 { 1 } else { 0 }),
        0x24 => (1, 0),        // global.set
        0x25 => (1, 1),        // table.get
        0x26 => (2, 0),        // table.set
        0x28..=0x35 => (1, 1), // loads
        0x36..=0x3e => (2, 0), // stores
        0x3f => (0, 1),        // memory.size
        0x40 => (1, 1),        // memory.grow
        0x41..=0x44 => (0, 1), // constants
        0x45 | 0x50 => (1, 1),
        0x46..=0x4f | 0x51..=0x5a | 0x5b..=0x60 | 0x61..=0x66 => (2, 1),
        0x67..=0x69 | 0x79..=0x7b | 0x8b..=0x91 | 0x99..=0x9f | 0xa7..=0xc4 => (1, 1),
        0x6a..=0x78 | 0x7c..=0x8a | 0x92..=0x98 | 0xa0..=0xa6 => (2, 1),
        0xd0 => (0, 1),        // ref.null
        0xd1 | 0xd4 => (1, 1), // ref.is_null, ref.as_non_null
        0xd3 => (2, 1),        // ref.eq
        _ => panic!("unhandled opcode 0x{op:02x} in stack effect"),
    }
}

struct VState {
    height: u32,
    results_len: usize,
    reachable_at_entry: bool,
    unreachable: bool,
}

fn compute_heights(module: &Module, tokens: &mut [Tok], frames: &mut [FrameInfo]) {
    let mut active: Vec<VState> = vec![VState {
        height: 0,
        results_len: frames[0].results.len(),
        reachable_at_entry: true,
        unreachable: false,
    }];
    let mut h: u32 = 0;
    for tok in tokens.iter_mut() {
        match &tok.kind {
            TokKind::Head { frame } => {
                let f = *frame;
                let cur = active.last().unwrap();
                let reachable = cur.reachable_at_entry && !cur.unreachable;
                let p = frames[f].params.len() as u32;
                let kind = frames[f].kind;
                if reachable {
                    tok.height_before = Some(h);
                    let after = if kind == 4 { h.checked_sub(1).expect("if without condition") } else { h };
                    let fh = after.checked_sub(p).expect("block params missing");
                    frames[f].frame_height = fh;
                    frames[f].body_start_height = after;
                    tok.height_after = Some(after);
                    h = after;
                    active.push(VState {
                        height: fh,
                        results_len: frames[f].results.len(),
                        reachable_at_entry: true,
                        unreachable: false,
                    });
                } else {
                    frames[f].frame_height = 0;
                    frames[f].body_start_height = 0;
                    active.push(VState {
                        height: 0,
                        results_len: frames[f].results.len(),
                        reachable_at_entry: false,
                        unreachable: false,
                    });
                }
            }
            TokKind::Else { frame } => {
                let f = *frame;
                let cur = active.last().unwrap();
                let reachable = cur.reachable_at_entry && !cur.unreachable;
                tok.height_before = if reachable { Some(h) } else { None };
                let entry = cur.reachable_at_entry;
                let start = frames[f].frame_height + frames[f].params.len() as u32;
                if entry {
                    h = start;
                    tok.height_after = Some(start);
                } else {
                    tok.height_after = None;
                }
                let cur = active.last_mut().unwrap();
                cur.unreachable = false;
            }
            TokKind::End { frame } => {
                let f = *frame;
                let v = active.pop().expect("end without frame");
                let reachable = v.reachable_at_entry && !v.unreachable;
                tok.height_before = if reachable { Some(h) } else { None };
                let after = v.reachable_at_entry;
                let h_after = v.height + v.results_len as u32;
                tok.height_after = if after { Some(h_after) } else { None };
                if after {
                    assert!(!reachable || h == h_after, "block {f} ends at height {h}, expected {h_after}");
                    h = h_after;
                }
            }
            TokKind::Instr(ins) => {
                let cur = active.last().unwrap();
                let reachable = cur.reachable_at_entry && !cur.unreachable;
                if !reachable {
                    tok.height_before = None;
                    tok.height_after = None;
                    continue;
                }
                tok.height_before = Some(h);
                match ins.op {
                    0x00 | 0x0c | 0x0e | 0x0f => {
                        tok.height_after = None;
                        active.last_mut().unwrap().unreachable = true;
                    }
                    0x0d => {
                        assert!(h >= 1, "br_if without condition");
                        h -= 1;
                        tok.height_after = Some(h);
                    }
                    _ => {
                        let (pops, pushes) = simple_effect(ins, module);
                        assert!(h >= pops, "stack underflow at opcode 0x{:02x}", ins.op);
                        h = h - pops + pushes;
                        tok.height_after = Some(h);
                    }
                }
            }
        }
    }
    frames[0].end_idx = tokens.len();
    frames[0].body_start_height = 0;
}

fn target_point(frames: &[FrameInfo], frame_id: usize, ntokens: usize) -> Option<usize> {
    let f = &frames[frame_id];
    if f.kind == 0 {
        return None;
    }
    let idx = if f.kind == 3 { f.header_idx + 1 } else { f.end_idx + 1 };
    if idx < ntokens { Some(idx) } else { None }
}

struct FunctionAnalysis {
    tokens: Vec<Tok>,
    frames: Vec<FrameInfo>,
    live_in: Vec<Bits>,
    local_types: Vec<Vec<u8>>,
    hot_prefix: Vec<u32>,
    nblocks: usize,
}

impl FunctionAnalysis {
    fn analyze(module: &Module, body: &mut Vec<Node>, func_type_idx: u32, local_types: Vec<Vec<u8>>, cold: &[bool]) -> FunctionAnalysis {
        let ft = module.func_type_by_index(func_type_idx);
        let results = ft.results.clone();
        let mut b = Builder::new(module, results);
        b.walk_seq(body);
        let mut tokens = b.tokens;
        let mut frames = b.frames;
        let nblocks = b.next_block;
        compute_heights(module, &mut tokens, &mut frames);
        let nt = tokens.len();
        let nlocals = local_types.len();
        let nwords = (nlocals + 63) / 64;
        let mut succ: Vec<Vec<usize>> = vec![Vec::new(); nt];
        for i in 0..nt {
            let mut add = |s: usize| {
                if s < nt {
                    succ[i].push(s);
                }
            };
            match &tokens[i].kind {
                TokKind::Head { frame } => {
                    let f = *frame;
                    let kind = frames[f].kind;
                    if kind == 4 {
                        add(i + 1);
                        let false_target = match frames[f].else_idx {
                            Some(e) => e + 1,
                            None => frames[f].end_idx + 1,
                        };
                        add(false_target);
                    } else {
                        add(i + 1);
                    }
                }
                TokKind::Else { frame } => {
                    add(frames[*frame].end_idx + 1);
                }
                TokKind::End { .. } => {
                    add(i + 1);
                }
                TokKind::Instr(ins) => match ins.op {
                    0x00 => {}
                    0x0c => {
                        let f = tokens[i].targets[0];
                        if let Some(t) = target_point(&frames, f, nt) {
                            succ[i].push(t);
                        }
                    }
                    0x0d => {
                        add(i + 1);
                        let f = tokens[i].targets[0];
                        if let Some(t) = target_point(&frames, f, nt) {
                            succ[i].push(t);
                        }
                    }
                    0x0e => {
                        for &f in &tokens[i].targets {
                            if let Some(t) = target_point(&frames, f, nt) {
                                add(t);
                            }
                        }
                    }
                    0x0f => {}
                    _ => add(i + 1),
                },
            }
        }
        let mut live_in = vec![vec![0u64; nwords]; nt];
        let mut live_out = vec![vec![0u64; nwords]; nt];
        loop {
            let mut changed = false;
            for i in (0..nt).rev() {
                let mut out = vec![0u64; nwords];
                for &s in &succ[i] {
                    for w in 0..nwords {
                        out[w] |= live_in[s][w];
                    }
                }
                let mut inn = out.clone();
                if let TokKind::Instr(ins) = &tokens[i].kind {
                    let li = match ins.op {
                        0x20 | 0x21 | 0x22 => match ins.imm {
                            Imm::U32(x) => Some(x as usize),
                            _ => None,
                        },
                        _ => None,
                    };
                    if let Some(x) = li {
                        let old = get_bit(&inn, x);
                        if ins.op == 0x21 || ins.op == 0x22 {
                            inn[x >> 6] &= !(1u64 << (x & 63));
                        }
                        if ins.op == 0x20 || ins.op == 0x22 {
                            if !old {
                                set_bit(&mut inn, x);
                            }
                        }
                    }
                }
                if inn != live_in[i] || out != live_out[i] {
                    live_in[i] = inn;
                    live_out[i] = out;
                    changed = true;
                }
            }
            if !changed {
                break;
            }
        }
        let mut hot_prefix = vec![0u32; nt + 1];
        let mut acc = 0u32;
        for i in 0..nt {
            let hot = match tokens[i].block_id {
                Some(bid) => !cold[bid],
                None => false,
            };
            if hot {
                acc += 1;
            }
            hot_prefix[i + 1] = acc;
        }
        FunctionAnalysis {
            tokens,
            frames,
            live_in,
            local_types,
            hot_prefix,
            nblocks,
        }
    }

    fn subtree_cold(&self, start: usize, end: usize) -> bool {
        self.hot_prefix[end] == self.hot_prefix[start]
    }

    fn live_in_at(&self, idx: usize, nlocals: usize) -> Bits {
        if idx < self.live_in.len() {
            self.live_in[idx].clone()
        } else {
            empty_bits(nlocals)
        }
    }
}

fn local_index(ins: &Instr) -> Option<usize> {
    match ins.op {
        0x20 | 0x21 | 0x22 => match ins.imm {
            Imm::U32(x) => Some(x as usize),
            _ => None,
        },
        _ => None,
    }
}

fn node_span(node: &Node) -> (usize, usize) {
    match node {
        Node::Instr(i) => (i.tag, i.tag + 1),
        Node::Block(b) => (b.start, b.end),
    }
}

fn frame_branch_types(frames: &[FrameInfo], frame_id: usize) -> Vec<Vec<u8>> {
    let f = &frames[frame_id];
    if f.kind == 3 { f.params.clone() } else { f.results.clone() }
}

#[derive(Clone, Debug)]
struct Range {
    start: usize,
    end: usize,
    whole_arm: bool,
}

fn find_ranges(nodes: &[Node], a: &FunctionAnalysis, frame_id: usize, is_arm: bool) -> Vec<Range> {
    let n = nodes.len();
    if n == 0 {
        return Vec::new();
    }
    let base = a.frames[frame_id].body_start_height;
    let first = node_span(&nodes[0]).0;
    if a.tokens[first].height_before != Some(base) {
        return Vec::new();
    }
    let mut cold = Vec::with_capacity(n);
    for node in nodes {
        let (s, e) = node_span(node);
        cold.push(a.subtree_cold(s, e));
    }
    if is_arm && cold.iter().all(|&c| c) && a.frames[frame_id].params.is_empty() {
        return vec![Range {
            start: 0,
            end: n,
            whole_arm: true,
        }];
    }
    let mut ranges = Vec::new();
    let mut i = 0;
    while i < n {
        if !cold[i] {
            i += 1;
            continue;
        }
        let mut j = i;
        while j < n && cold[j] {
            j += 1;
        }
        let mut start: Option<usize> = None;
        let mut last_end: Option<usize> = None;
        let mut stop = false;
        for t in i..j {
            let (s, e) = node_span(&nodes[t]);
            let hb = a.tokens[s].height_before;
            let ha = a.tokens[e - 1].height_after;
            if start.is_none() && hb == Some(base) {
                start = Some(t);
            }
            if start.is_some() {
                if ha == Some(base) {
                    last_end = Some(t + 1);
                } else if ha.is_none() && hb.is_some() {
                    last_end = Some(t + 1);
                    stop = true;
                    break;
                }
            }
        }
        if let (Some(s), Some(e)) = (start, last_end) {
            ranges.push(Range {
                start: s,
                end: e,
                whole_arm: false,
            });
        }
        let _ = stop;
        i = j;
    }
    ranges
}

#[derive(Clone, Debug)]
enum ExitKind {
    Branch { outer_idx: usize },
    Return,
    Fallthrough,
    NoExit,
}

#[derive(Clone, Debug)]
struct Exit {
    kind: ExitKind,
    stack_types: Vec<Vec<u8>>,
    live_after: Bits,
}

struct CallerState {
    locals: Vec<(u32, Vec<u8>)>,
    total: usize,
}

struct Pending {
    call_nodes: Vec<Node>,
    new_func: Func,
    new_type: u32,
    added_groups: Vec<(u32, Vec<u8>)>,
    moved: usize,
    added: usize,
}

struct Splitter<'a> {
    module: &'a mut Module,
    counts: Counts,
    opts: Options,
    cold: Vec<bool>,
    report: Report,
}

impl<'a> Splitter<'a> {
    fn skip(&mut self, why: &str, bytes: usize) {
        for (w, b) in self.report.skipped.iter_mut() {
            if w == why {
                *b += bytes;
                return;
            }
        }
        self.report.skipped.push((why.to_string(), bytes));
    }
}

struct Reject {
    why: String,
    bytes: usize,
}

struct ExitPlan {
    exits: Vec<Exit>,
    outer_to_code: BTreeMap<usize, usize>,
    fallthrough_code: Option<usize>,
    stack_types: Vec<Vec<u8>>,
}

fn branch_arg_count(frames: &[FrameInfo], frame_id: usize) -> usize {
    let f = &frames[frame_id];
    if f.kind == 3 { f.params.len() } else { f.results.len() }
}

fn resolve_depth_outer(depth: u32, inner_len: usize, outer: &[usize]) -> Option<usize> {
    let d = depth as usize;
    if d < inner_len {
        None
    } else {
        let oi = d - inner_len;
        assert!(oi < outer.len(), "branch leaves the function");
        Some(oi)
    }
}

fn scan_exits(
    nodes: &[Node],
    inner: &mut Vec<usize>,
    outer: &[usize],
    a: &FunctionAnalysis,
    branch_outer: &mut BTreeMap<usize, ()>,
    has_return: &mut bool,
    mixed_br_table: &mut bool,
) {
    for node in nodes {
        match node {
            Node::Instr(ins) => match ins.op {
                0x0f => *has_return = true,
                0x0c | 0x0d => {
                    if let Imm::U32(d) = ins.imm {
                        if let Some(oi) = resolve_depth_outer(d, inner.len(), outer) {
                            if a.frames[outer[oi]].kind == 0 {
                                *has_return = true;
                            } else {
                                branch_outer.insert(oi, ());
                            }
                        }
                    }
                }
                0x0e => {
                    if let Imm::BrTable { targets, default } = &ins.imm {
                        let mut any_in = false;
                        let mut any_out = false;
                        let mut outside = Vec::new();
                        for &d in targets.iter().chain(std::iter::once(default)) {
                            match resolve_depth_outer(d, inner.len(), outer) {
                                None => any_in = true,
                                Some(oi) => {
                                    any_out = true;
                                    outside.push(oi);
                                }
                            }
                        }
                        if any_in && any_out {
                            *mixed_br_table = true;
                        }
                        if any_out {
                            for oi in outside {
                                if a.frames[outer[oi]].kind == 0 {
                                    *has_return = true;
                                } else {
                                    branch_outer.insert(oi, ());
                                }
                            }
                        }
                    }
                }
                _ => {}
            },
            Node::Block(b) => {
                inner.push(b.id);
                scan_exits(&b.body, inner, outer, a, branch_outer, has_return, mixed_br_table);
                if let Some(eb) = &b.else_body {
                    scan_exits(eb, inner, outer, a, branch_outer, has_return, mixed_br_table);
                }
                inner.pop();
            }
        }
    }
}

fn local_get(slot: usize) -> Node {
    Node::Instr(Instr {
        op: 0x20,
        imm: Imm::U32(slot as u32),
        tag: 0,
    })
}

fn local_set(slot: usize) -> Node {
    Node::Instr(Instr {
        op: 0x21,
        imm: Imm::U32(slot as u32),
        tag: 0,
    })
}

fn i32_const(v: i32) -> Node {
    Node::Instr(Instr {
        op: 0x41,
        imm: Imm::I32(v),
        tag: 0,
    })
}

fn br_node(depth: u32) -> Node {
    Node::Instr(Instr {
        op: 0x0c,
        imm: Imm::U32(depth),
        tag: 0,
    })
}

fn return_node() -> Node {
    Node::Instr(Instr {
        op: 0x0f,
        imm: Imm::None,
        tag: 0,
    })
}

fn unreachable_node() -> Node {
    Node::Instr(Instr {
        op: 0x00,
        imm: Imm::None,
        tag: 0,
    })
}

struct Tx<'m, 'a> {
    module: &'m mut Module,
    a: &'a FunctionAnalysis,
    outer: &'a [usize],
    map: Vec<usize>,
    declared: Vec<Vec<u8>>,
    next_slot: usize,
    stack_types: Vec<Vec<u8>>,
    result_slots: Vec<usize>,
    needs_status: bool,
    outer_to_code: BTreeMap<usize, usize>,
    return_code: Option<usize>,
    inner: Vec<usize>,
    scratch: Option<(usize, Vec<usize>)>,
}

impl<'m, 'a> Tx<'m, 'a> {
    fn code_for_outer(&self, oi: usize) -> usize {
        let f = self.outer[oi];
        if self.a.frames[f].kind == 0 {
            self.return_code.expect("return exit missing")
        } else {
            *self.outer_to_code.get(&oi).expect("branch exit missing")
        }
    }

    fn resolve(&self, depth: u32) -> Option<usize> {
        resolve_depth_outer(depth, self.inner.len(), self.outer)
    }

    fn tail_nodes(&self, code: usize, arg_slots: Option<&[usize]>) -> Vec<Node> {
        let mut out = Vec::new();
        if let Some(slots) = arg_slots {
            for &s in slots {
                out.push(local_get(s));
            }
        }
        for &s in &self.result_slots {
            out.push(local_get(s));
        }
        if self.needs_status {
            out.push(i32_const(code as i32));
        }
        out.push(return_node());
        out
    }

    fn transform_nodes(&mut self, nodes: Vec<Node>) -> Result<Vec<Node>, String> {
        let mut out = Vec::with_capacity(nodes.len());
        for node in nodes {
            match node {
                Node::Instr(ins) => self.transform_instr(ins, &mut out)?,
                Node::Block(mut b) => {
                    self.inner.push(b.id);
                    b.body = self.transform_nodes(b.body)?;
                    if let Some(eb) = b.else_body.take() {
                        b.else_body = Some(self.transform_nodes(eb)?);
                    }
                    self.inner.pop();
                    out.push(Node::Block(b));
                }
            }
        }
        Ok(out)
    }

    fn transform_instr(&mut self, mut ins: Instr, out: &mut Vec<Node>) -> Result<(), String> {
        if let Some(old) = local_index(&ins) {
            let new = self.map[old];
            assert!(new != usize::MAX, "referenced local was not mapped");
            ins.imm = Imm::U32(new as u32);
        }
        match ins.op {
            0x0f => {
                let code = self.return_code.ok_or_else(|| "return without return exit".to_string())?;
                out.extend(self.tail_nodes(code, None));
            }
            0x0c => {
                let d = match ins.imm {
                    Imm::U32(x) => x,
                    _ => return Err("br without label".into()),
                };
                match self.resolve(d) {
                    None => out.push(Node::Instr(ins)),
                    Some(oi) => {
                        let code = self.code_for_outer(oi);
                        out.extend(self.tail_nodes(code, None));
                    }
                }
            }
            0x0d => {
                let d = match ins.imm {
                    Imm::U32(x) => x,
                    _ => return Err("br_if without label".into()),
                };
                match self.resolve(d) {
                    None => out.push(Node::Instr(ins)),
                    Some(oi) => {
                        let code = self.code_for_outer(oi);
                        let ty = if self.stack_types.is_empty() {
                            BlockType::Empty
                        } else {
                            let st = self.stack_types.clone();
                            BlockType::Type(self.module.intern_type(st.clone(), st))
                        };
                        let body = self.tail_nodes(code, None);
                        out.push(Node::Block(Block {
                            op: 0x04,
                            ty,
                            body,
                            else_body: Some(Vec::new()),
                            id: 0,
                            start: 0,
                            end: 0,
                        }));
                    }
                }
            }
            0x0e => {
                let (targets, default) = match &ins.imm {
                    Imm::BrTable { targets, default } => (targets.clone(), *default),
                    _ => return Err("br_table without table".into()),
                };
                let mut resolved = Vec::new();
                let mut any_in = false;
                let mut any_out = false;
                for &d in targets.iter().chain(std::iter::once(&default)) {
                    let r = self.resolve(d);
                    if r.is_none() {
                        any_in = true;
                    } else {
                        any_out = true;
                    }
                    resolved.push(r);
                }
                if any_in && any_out {
                    return Err("br_table mixes inside and outside labels".into());
                }
                if any_in {
                    out.push(Node::Instr(ins));
                    return Ok(());
                }
                if self.scratch.is_none() {
                    let mut args = Vec::new();
                    for t in &self.stack_types {
                        let slot = self.next_slot;
                        self.next_slot += 1;
                        self.declared.push(t.clone());
                        args.push(slot);
                    }
                    let idx_slot = self.next_slot;
                    self.next_slot += 1;
                    self.declared.push(vec![0x7f]);
                    self.scratch = Some((idx_slot, args));
                }
                let (idx_slot, arg_slots) = self.scratch.clone().unwrap();
                out.push(local_set(idx_slot));
                for i in (0..arg_slots.len()).rev() {
                    out.push(local_set(arg_slots[i]));
                }
                let target_count = targets.len();
                let mut codes = Vec::with_capacity(target_count + 1);
                for r in &resolved[0..target_count] {
                    codes.push(self.code_for_outer(r.unwrap()));
                }
                let default_code = self.code_for_outer(resolved[target_count].unwrap());
                let mut unique = Vec::new();
                for &c in codes.iter().chain(std::iter::once(&default_code)) {
                    if !unique.contains(&c) {
                        unique.push(c);
                    }
                }
                let depth_of = |c: usize| unique.iter().position(|&u| u == c).unwrap() as u32;
                let bt_targets: Vec<u32> = codes.iter().map(|&c| depth_of(c)).collect();
                let bt_default = depth_of(default_code);
                let mut cur = vec![
                    local_get(idx_slot),
                    Node::Instr(Instr {
                        op: 0x0e,
                        imm: Imm::BrTable {
                            targets: bt_targets,
                            default: bt_default,
                        },
                        tag: 0,
                    }),
                ];
                for &code in &unique {
                    let block = Node::Block(Block {
                        op: 0x02,
                        ty: BlockType::Empty,
                        body: cur,
                        else_body: None,
                        id: 0,
                        start: 0,
                        end: 0,
                    });
                    let action = self.tail_nodes(code, Some(&arg_slots));
                    let mut next = vec![block];
                    next.extend(action);
                    cur = next;
                }
                out.extend(cur);
            }
            _ => out.push(Node::Instr(ins)),
        }
        Ok(())
    }
}

fn make_call_site(new_index: u32, plan: &ExitPlan, params: &[usize], result_locals: &[usize], caller_total: usize) -> (Vec<Node>, Vec<(u32, Vec<u8>)>) {
    let mut nodes = Vec::new();
    let mut added_groups = Vec::new();
    for &p in params {
        nodes.push(local_get(p));
    }
    nodes.push(Node::Instr(Instr {
        op: 0x10,
        imm: Imm::U32(new_index),
        tag: 0,
    }));
    if plan.exits.len() == 1 {
        for &old in result_locals.iter().rev() {
            nodes.push(local_set(old));
        }
        match &plan.exits[0].kind {
            ExitKind::Branch { outer_idx } => nodes.push(br_node(*outer_idx as u32)),
            ExitKind::Return => nodes.push(return_node()),
            ExitKind::Fallthrough => {}
            ExitKind::NoExit => nodes.push(unreachable_node()),
        }
        return (nodes, added_groups);
    }
    let mut next = caller_total;
    let status_slot = next;
    next += 1;
    added_groups.push((1u32, vec![0x7f]));
    let mut temp_slots = Vec::new();
    for t in &plan.stack_types {
        temp_slots.push(next);
        next += 1;
        added_groups.push((1, t.clone()));
    }
    // Pop the status (it is the last result), the changed locals, then the stack results.
    nodes.push(local_set(status_slot));
    for &old in result_locals.iter().rev() {
        nodes.push(local_set(old));
    }
    for k in (0..plan.stack_types.len()).rev() {
        nodes.push(local_set(temp_slots[k]));
    }
    let default_code = plan.fallthrough_code.unwrap_or(plan.exits.len() - 1);
    for (code, exit) in plan.exits.iter().enumerate() {
        if code == default_code {
            continue;
        }
        nodes.push(local_get(status_slot));
        if plan.exits.len() == 2 && code == 0 {
            nodes.push(Node::Instr(Instr {
                op: 0x45,
                imm: Imm::None,
                tag: 0,
            }));
        } else {
            nodes.push(i32_const(code as i32));
            nodes.push(Node::Instr(Instr {
                op: 0x46,
                imm: Imm::None,
                tag: 0,
            }));
        }
        let mut action = Vec::new();
        for &s in &temp_slots {
            action.push(local_get(s));
        }
        match &exit.kind {
            ExitKind::Branch { outer_idx } => action.push(br_node(*outer_idx as u32 + 1)),
            ExitKind::Return => action.push(return_node()),
            ExitKind::Fallthrough => action.push(br_node(0)),
            ExitKind::NoExit => action.push(unreachable_node()),
        }
        nodes.push(Node::Block(Block {
            op: 0x04,
            ty: BlockType::Empty,
            body: action,
            else_body: None,
            id: 0,
            start: 0,
            end: 0,
        }));
    }
    for &s in &temp_slots {
        nodes.push(local_get(s));
    }
    match &plan.exits[default_code].kind {
        ExitKind::Branch { outer_idx } => nodes.push(br_node(*outer_idx as u32)),
        ExitKind::Return => nodes.push(return_node()),
        ExitKind::Fallthrough => {}
        ExitKind::NoExit => nodes.push(unreachable_node()),
    }
    (nodes, added_groups)
}

impl<'a> Splitter<'a> {
    fn try_build(
        &mut self,
        region: &[Node],
        range: &Range,
        a: &FunctionAnalysis,
        frame_id: usize,
        outer_frames: &[usize],
        caller: &CallerState,
    ) -> Result<Pending, Reject> {
        let saved_types = self.module.types().len();
        let res = self.build_pending(region, range, a, frame_id, outer_frames, caller);
        if res.is_err() {
            self.module.types_mut().truncate(saved_types);
        }
        res
    }

    fn build_pending(
        &mut self,
        region: &[Node],
        range: &Range,
        a: &FunctionAnalysis,
        frame_id: usize,
        outer_frames: &[usize],
        caller: &CallerState,
    ) -> Result<Pending, Reject> {
        let moved = seq_bytes(region);
        let reject = |why: &str| Reject {
            why: why.to_string(),
            bytes: moved,
        };
        let (start_flat, _) = node_span(&region[0]);
        let (_, end_flat) = node_span(&region[region.len() - 1]);
        let nlocals = a.local_types.len();

        let mut branch_outer = BTreeMap::new();
        let mut has_return = false;
        let mut mixed_br_table = false;
        let mut inner = Vec::new();
        scan_exits(region, &mut inner, outer_frames, a, &mut branch_outer, &mut has_return, &mut mixed_br_table);
        if mixed_br_table {
            return Err(reject("br_table mixes inside and outside labels"));
        }

        let mut exits: Vec<Exit> = Vec::new();
        let mut outer_to_code = BTreeMap::new();
        for (&oi, _) in branch_outer.iter() {
            let code = exits.len();
            let f = outer_frames[oi];
            outer_to_code.insert(oi, code);
            exits.push(Exit {
                kind: ExitKind::Branch { outer_idx: oi },
                stack_types: frame_branch_types(&a.frames, f),
                live_after: Vec::new(),
            });
        }
        let mut return_code = None;
        if has_return {
            return_code = Some(exits.len());
            exits.push(Exit {
                kind: ExitKind::Return,
                stack_types: a.frames[0].results.clone(),
                live_after: Vec::new(),
            });
        }
        let fallthrough_exists = a.tokens[end_flat - 1].height_after.is_some();
        let mut fallthrough_code = None;
        if fallthrough_exists {
            fallthrough_code = Some(exits.len());
            let st = if range.whole_arm { a.frames[frame_id].results.clone() } else { Vec::new() };
            exits.push(Exit {
                kind: ExitKind::Fallthrough,
                stack_types: st,
                live_after: Vec::new(),
            });
        }
        if exits.is_empty() {
            exits.push(Exit {
                kind: ExitKind::NoExit,
                stack_types: Vec::new(),
                live_after: Vec::new(),
            });
        }
        let stack_types = exits[0].stack_types.clone();
        if exits.iter().any(|e| e.stack_types != stack_types) {
            return Err(reject("ways out leave different stack types"));
        }
        if exits.len() > MAX_WAYS {
            return Err(reject("more than 4 ways out"));
        }

        // The region must not pop values that were on the stack before it.
        let base = a.frames[frame_id].body_start_height;
        for idx in start_flat..end_flat {
            let tok = &a.tokens[idx];
            let hb = match tok.height_before {
                Some(h) => h,
                None => continue,
            };
            let avail = hb as i64 - base as i64;
            let required: i64 = match &tok.kind {
                TokKind::Head { frame } => {
                    let f = &a.frames[*frame];
                    f.params.len() as i64 + if f.kind == 4 { 1 } else { 0 }
                }
                TokKind::Instr(ins) => match ins.op {
                    0x00 => 0,
                    0x0c | 0x0d => {
                        let f = tok.targets[0];
                        let args = branch_arg_count(&a.frames, f) as i64;
                        if ins.op == 0x0c { args } else { args + 1 }
                    }
                    0x0e => {
                        let mut args = 0i64;
                        for &f in &tok.targets {
                            let n = branch_arg_count(&a.frames, f) as i64;
                            if n > args {
                                args = n;
                            }
                        }
                        args + 1
                    }
                    0x0f => a.frames[0].results.len() as i64,
                    _ => simple_effect(ins, self.module).0 as i64,
                },
                _ => 0,
            };
            if avail < required {
                return Err(reject("region pops values from before its entry"));
            }
        }
        if let Some(ha) = a.tokens[end_flat - 1].height_after {
            if ha as i64 - base as i64 != stack_types.len() as i64 {
                return Err(reject("stack at end differs from the result"));
            }
        }

        // Liveness after the exits.
        let mut live_after = empty_bits(nlocals);
        for e in exits.iter_mut() {
            let bits = match e.kind {
                ExitKind::Branch { outer_idx } => {
                    let f = outer_frames[outer_idx];
                    match target_point(&a.frames, f, a.tokens.len()) {
                        Some(p) => a.live_in_at(p, nlocals),
                        None => empty_bits(nlocals),
                    }
                }
                ExitKind::Return => empty_bits(nlocals),
                ExitKind::Fallthrough => a.live_in_at(end_flat, nlocals),
                ExitKind::NoExit => empty_bits(nlocals),
            };
            for w in 0..live_after.len() {
                live_after[w] |= bits[w];
            }
            e.live_after = bits;
        }

        let mut referenced = vec![false; nlocals];
        let mut reads = vec![false; nlocals];
        let mut changed = vec![false; nlocals];
        for idx in start_flat..end_flat {
            if let TokKind::Instr(ins) = &a.tokens[idx].kind {
                if let Some(li) = local_index(ins) {
                    assert!(li < nlocals, "local index {li} is out of range");
                    referenced[li] = true;
                    if a.tokens[idx].height_before.is_some() {
                        match ins.op {
                            0x20 => reads[li] = true,
                            0x21 => changed[li] = true,
                            0x22 => {
                                reads[li] = true;
                                changed[li] = true;
                            }
                            _ => {}
                        }
                    }
                }
            }
        }
        let entry_live = a.live_in_at(start_flat, nlocals);
        let mut params = Vec::new();
        for li in 0..nlocals {
            if get_bit(&entry_live, li) && (reads[li] || changed[li]) {
                params.push(li);
            }
        }
        let mut result_locals = Vec::new();
        for li in 0..nlocals {
            if changed[li] && get_bit(&live_after, li) {
                result_locals.push(li);
            }
        }
        if params.len() > MAX_PARAMS {
            return Err(reject("more than 10 parameters"));
        }
        let needs_status = exits.len() > 1;
        let nresults = stack_types.len() + result_locals.len() + if needs_status { 1 } else { 0 };
        if nresults > MAX_RESULTS {
            return Err(reject("more than 6 results"));
        }

        let types_at_start = self.module.types().len();
        let param_types: Vec<Vec<u8>> = params.iter().map(|&i| a.local_types[i].clone()).collect();
        let result_types: Vec<Vec<u8>> = result_locals.iter().map(|&i| a.local_types[i].clone()).collect();
        let mut func_results = stack_types.clone();
        func_results.extend(result_types);
        if needs_status {
            func_results.push(vec![0x7f]);
        }
        let new_type = self.module.intern_type(param_types.clone(), func_results.clone());

        let mut map = vec![usize::MAX; nlocals];
        let mut next_slot = 0usize;
        for &p in &params {
            map[p] = next_slot;
            next_slot += 1;
        }
        let mut declared_types = Vec::new();
        for li in 0..nlocals {
            if referenced[li] && map[li] == usize::MAX {
                map[li] = next_slot;
                next_slot += 1;
                declared_types.push(a.local_types[li].clone());
            }
        }
        let result_slots: Vec<usize> = result_locals.iter().map(|&i| map[i]).collect();

        let plan = ExitPlan {
            exits: exits.clone(),
            outer_to_code,
            fallthrough_code,
            stack_types: stack_types.clone(),
        };
        let mut tx = Tx {
            module: self.module,
            a,
            outer: outer_frames,
            map,
            declared: declared_types,
            next_slot,
            stack_types: stack_types.clone(),
            result_slots: result_slots.clone(),
            needs_status,
            outer_to_code: plan.outer_to_code.clone(),
            return_code,
            inner: Vec::new(),
            scratch: None,
        };
        let mut body = tx.transform_nodes(region.to_vec()).map_err(|why| reject(&why))?;
        if let Some(code) = fallthrough_code {
            for &s in &result_slots {
                body.push(local_get(s));
            }
            if needs_status {
                body.push(i32_const(code as i32));
            }
        }
        let declared = tx.declared;
        let mut groups: Vec<(u32, Vec<u8>)> = Vec::new();
        for t in declared {
            if let Some(last) = groups.last_mut() {
                if last.1 == t {
                    last.0 += 1;
                    continue;
                }
            }
            groups.push((1, t));
        }
        let new_func = Func { locals: groups, body };
        let new_index = (self.module.imported_func_types.len() + self.module.functions().len()) as u32;
        let (call_nodes, added_groups) = make_call_site(new_index, &plan, &params, &result_locals, caller.total);
        let call_bytes = seq_bytes(&call_nodes);
        let mut after_groups = caller.locals.clone();
        after_groups.extend(added_groups.iter().cloned());
        let caller_frame = local_decl_bytes(&after_groups) - local_decl_bytes(&caller.locals);
        // What the new function adds to the module beyond the moved code: its frame, the exit
        // tails, and the encodings of local indices that may have changed length.
        let new_body = func_body_bytes(&new_func);
        let extra_body = new_body.saturating_sub(moved);
        let added_types: usize = self.module.types()[types_at_start..].iter().map(|t| t.raw.len()).sum();
        let added = call_bytes + caller_frame + extra_body + added_types + FUNC_OVERHEAD;
        if !self.opts.all && (moved as f64) * (1.0 - KEPT) <= added as f64 {
            return Err(reject("does not pay"));
        }
        Ok(Pending {
            call_nodes,
            new_func,
            new_type,
            added_groups,
            moved,
            added,
        })
    }

    fn process_single(&mut self, node: Node, a: &FunctionAnalysis, outer_frames: &[usize], caller: &mut CallerState, row: &mut Row) -> Node {
        match node {
            Node::Instr(_) => node,
            Node::Block(mut b) => {
                let mut child_outer = Vec::with_capacity(outer_frames.len() + 1);
                child_outer.push(b.id);
                child_outer.extend_from_slice(outer_frames);
                let is_if = b.op == 0x04;
                b.body = self.process_nodes(b.body, a, b.id, is_if, &child_outer, caller, row);
                if let Some(eb) = b.else_body.take() {
                    b.else_body = Some(self.process_nodes(eb, a, b.id, is_if, &child_outer, caller, row));
                }
                Node::Block(b)
            }
        }
    }

    fn process_nodes(
        &mut self,
        nodes: Vec<Node>,
        a: &FunctionAnalysis,
        frame_id: usize,
        is_arm: bool,
        outer_frames: &[usize],
        caller: &mut CallerState,
        row: &mut Row,
    ) -> Vec<Node> {
        let ranges = find_ranges(&nodes, a, frame_id, is_arm);
        let mut slots: Vec<Option<Node>> = nodes.into_iter().map(Some).collect();
        let mut out = Vec::new();
        let mut ri = 0usize;
        let mut i = 0usize;
        while i < slots.len() {
            if ri < ranges.len() && i == ranges[ri].start {
                let r = ranges[ri].clone();
                ri += 1;
                let region: Vec<Node> = slots[i..r.end].iter().map(|n| n.clone().unwrap()).collect();
                match self.try_build(&region, &r, a, frame_id, outer_frames, caller) {
                    Ok(p) => {
                        self.module.functions_mut().push(p.new_type);
                        self.module.code_mut().push(p.new_func);
                        for (count, ty) in p.added_groups.iter() {
                            if let Some(last) = caller.locals.last_mut() {
                                if last.1 == *ty {
                                    last.0 += count;
                                } else {
                                    caller.locals.push((*count, ty.clone()));
                                }
                            } else {
                                caller.locals.push((*count, ty.clone()));
                            }
                        }
                        caller.total += p.added_groups.len();
                        row.regions += 1;
                        row.moved += p.moved;
                        row.added += p.added;
                        out.extend(p.call_nodes);
                        for k in i..r.end {
                            slots[k] = None;
                        }
                    }
                    Err(rej) => {
                        self.skip(&rej.why, rej.bytes);
                        for k in i..r.end {
                            let node = slots[k].take().unwrap();
                            out.push(self.process_single(node, a, outer_frames, caller, row));
                        }
                    }
                }
                i = r.end;
                continue;
            }
            let node = slots[i].take().unwrap();
            out.push(self.process_single(node, a, outer_frames, caller, row));
            i += 1;
        }
        out
    }

    fn process_function(&mut self, fi: usize, block_offset: usize) -> (usize, Option<Row>) {
        let ftype_idx = self.module.functions()[fi];
        let ft = self.module.func_type_by_index(ftype_idx).clone();
        let empty = Func {
            locals: Vec::new(),
            body: Vec::new(),
        };
        let mut func = std::mem::replace(&mut self.module.code_mut()[fi], empty);
        let mut local_types = ft.params.clone();
        for (count, t) in &func.locals {
            for _ in 0..*count {
                local_types.push(t.clone());
            }
        }
        let nfuncs_blocks;
        let row = {
            let cold_slice = &self.cold[block_offset..];
            let a = FunctionAnalysis::analyze(self.module, &mut func.body, ftype_idx, local_types.clone(), cold_slice);
            nfuncs_blocks = a.nblocks;
            let mut caller = CallerState {
                locals: func.locals,
                total: local_types.len(),
            };
            let body = std::mem::take(&mut func.body);
            let mut row = Row {
                func: (self.module.imported_func_types.len() + fi) as u32,
                ..Default::default()
            };
            let outer = vec![0usize];
            let newbody = self.process_nodes(body, &a, 0, false, &outer, &mut caller, &mut row);
            func.locals = caller.locals;
            func.body = newbody;
            row
        };
        self.module.code_mut()[fi] = func;
        if row.regions > 0 { (nfuncs_blocks, Some(row)) } else { (nfuncs_blocks, None) }
    }
}

pub fn split_bytes(input: &[u8], counts_bytes: &[u8], opts: &Options) -> (Vec<u8>, Report) {
    let counts = Counts::parse(counts_bytes);
    let cold = if opts.all {
        vec![true; counts.nblocks]
    } else {
        assert!(counts.programs > 0, "counts file has no programs");
        let mut cold = Vec::with_capacity(counts.nblocks);
        for i in 0..counts.nblocks {
            let avg = counts.sums[i] / counts.programs as f64;
            cold.push(avg <= opts.limit);
        }
        cold
    };
    let mut module = Module::parse(input);
    let orig_funcs = module.code().len();
    let report;
    let mut offset = 0usize;
    {
        let mut splitter = Splitter {
            module: &mut module,
            counts,
            opts: opts.clone(),
            cold,
            report: Report::default(),
        };
        for fi in 0..orig_funcs {
            let (nblocks, row) = splitter.process_function(fi, offset);
            offset += nblocks;
            if let Some(r) = row {
                splitter.report.rows.push(r);
            }
        }
        assert_eq!(offset, splitter.counts.nblocks, "counts file has a different number of blocks");
        report = splitter.report;
    }
    (module.encode(), report)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::count;
    use std::fs;
    use std::path::PathBuf;
    use std::process::Command;

    fn wasm_tools() -> String {
        format!("{}/../../.tools/bin/wasm-tools", env!("CARGO_MANIFEST_DIR"))
    }

    fn node(args: &[&str]) -> String {
        let out = Command::new("node").args(args).output().expect("run node");
        assert!(out.status.success(), "node failed: {}", String::from_utf8_lossy(&out.stderr));
        String::from_utf8(out.stdout).unwrap()
    }

    fn check_split(name: &str, wat: &str, hot_calls: &str, calls: &str) -> Report {
        let dir: PathBuf = std::env::temp_dir().join(format!("squeeze-test-{}-{name}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        let wat_path = dir.join("in.wat");
        let wasm_path = dir.join("in.wasm");
        fs::write(&wat_path, wat).unwrap();
        let out = Command::new(wasm_tools()).arg("parse").arg(&wat_path).arg("-o").arg(&wasm_path).output().unwrap();
        assert!(out.status.success(), "wasm-tools parse failed: {}", String::from_utf8_lossy(&out.stderr));
        let wasm = fs::read(&wasm_path).unwrap();

        // Instrument the module, run the hot calls once, and write a counts file.
        let mut counted = Module::parse(&wasm);
        let nblocks = count::instrument(&mut counted) as usize;
        let count_wasm = dir.join("count.wasm");
        fs::write(&count_wasm, counted.encode()).unwrap();
        let counts_path = dir.join("counts.bin");
        let count_script = r#"
const fs = require("fs");
const mod = new WebAssembly.Module(fs.readFileSync(process.argv[1]));
const e = new WebAssembly.Instance(mod, {}).exports;
const calls = JSON.parse(process.argv[2]);
for (const [name, ...args] of calls) e[name](...args);
const n = e.blocks();
const c = new Uint32Array(e.counts.buffer);
const b = Buffer.alloc(8 + n * 8);
b.writeUInt32LE(n, 0); b.writeUInt32LE(1, 4);
for (let i = 0; i < n; i++) b.writeDoubleLE(c[i], 8 + i * 8);
fs.writeFileSync(process.argv[3], b);
"#;
        node(&["-e", count_script, count_wasm.to_str().unwrap(), hot_calls, counts_path.to_str().unwrap()]);
        let counts = fs::read(&counts_path).unwrap();
        assert_eq!(Counts::parse(&counts).nblocks, nblocks);

        // Hot blocks ran once; limit 0 makes only never-run blocks cold.
        let opts = Options {
            limit: 0.0,
            all: false,
            report: false,
        };
        let (split_bytes, report) = split_bytes(&wasm, &counts, &opts);
        assert!(report.rows.iter().any(|r| r.regions > 0), "{name}: no cold region was split");
        let split_path = dir.join("split.wasm");
        fs::write(&split_path, &split_bytes).unwrap();
        let out = Command::new(wasm_tools()).arg("validate").arg(&split_path).output().unwrap();
        assert!(out.status.success(), "{name}: split module is invalid: {}", String::from_utf8_lossy(&out.stderr));

        let run_script = r#"
const fs = require("fs");
const mod = new WebAssembly.Module(fs.readFileSync(process.argv[1]));
const calls = JSON.parse(process.argv[2]);
const out = [];
for (const [name, ...args] of calls) {
  try {
    const e = new WebAssembly.Instance(mod, {}).exports;
    const v = e[name](...args);
    out.push(v === undefined ? "void" : String(v));
  } catch (err) { out.push("trap"); }
}
console.log(JSON.stringify(out));
"#;
        let before = node(&["-e", run_script, wasm_path.to_str().unwrap(), calls]);
        let after = node(&["-e", run_script, split_path.to_str().unwrap(), calls]);
        assert_eq!(before, after, "{name}: behaviour changed after splitting");
        let _ = fs::remove_dir_all(&dir);
        report
    }

    fn nops() -> String {
        "nop ".repeat(120)
    }

    #[test]
    fn fallthrough_and_changed_locals() {
        let wat = format!(
            r#"(module
  (func (export "fall") (param i32) (result i32)
    (local $x i32)
    i32.const 7
    local.set $x
    local.get 0
    if
      i32.const 1
      local.set $x
    else
      {nops}
      local.get $x
      i32.const 5
      i32.add
      local.set $x
    end
    local.get $x))"#,
            nops = nops()
        );
        let r = check_split("fall", &wat, r#"[["fall",1]]"#, r#"[["fall",1],["fall",0]]"#);
        assert_eq!(r.rows.len(), 1);
        assert!(r.rows.iter().map(|x| x.moved).sum::<usize>() > 100);
    }

    #[test]
    fn branches_beyond_the_region() {
        let wat = format!(
            r#"(module
  (func (export "br") (param i32) (result i32)
    (local $x i32)
    i32.const 3
    local.set $x
    block
      local.get 0
      if
        nop
      else
        {nops}
        i32.const 9
        local.set $x
        br 1
      end
      i32.const 2
      local.set $x
    end
    local.get $x)
  (func (export "brif") (param i32 i32) (result i32)
    (local $x i32)
    i32.const 1
    local.set $x
    block
      local.get 0
      if
        nop
      else
        {nops}
        i32.const 4
        local.set $x
        local.get 1
        br_if 1
        i32.const 8
        local.set $x
      end
    end
    local.get $x)
  (func (export "brtable") (param i32 i32) (result i32)
    (local $x i32)
    i32.const 1
    local.set $x
    block $outer
      block $inner
        local.get 0
        if
          nop
        else
          {nops}
          i32.const 5
          local.set $x
          local.get 1
          br_table $inner $outer $outer
          nop
          i32.const 6
          local.set $x
        end
      end
      i32.const 7
      local.set $x
    end
    local.get $x))"#,
            nops = nops()
        );
        let hot = r#"[["br",1],["brif",1,0],["brtable",1,0]]"#;
        let calls = r#"[["br",1],["br",0],["brif",1,0],["brif",0,1],["brif",0,0],["brtable",1,0],["brtable",0,0],["brtable",0,1],["brtable",0,2]]"#;
        let r = check_split("br", &wat, hot, calls);
        assert_eq!(r.rows.len(), 3);
    }

    #[test]
    fn return_way_out() {
        let wat = format!(
            r#"(module
  (func (export "ret") (param i32) (result i32)
    local.get 0
    if
      nop
    else
      {nops}
      i32.const 33
      return
    end
    i32.const 2))"#,
            nops = nops()
        );
        let r = check_split("ret", &wat, r#"[["ret",1]]"#, r#"[["ret",1],["ret",0]]"#);
        assert_eq!(r.rows.len(), 1);
    }

    #[test]
    fn arms_with_results_and_conditional_branches() {
        let wat = format!(
            r#"(module
  (func (export "retarm") (param i32 i32) (result i32)
    local.get 0
    if (result i32)
      i32.const 1
    else
      {nops}
      local.get 1
      if
        i32.const 11
        return
      end
      i32.const 22
    end
    i32.const 100
    i32.add)
  (func (export "brv") (param i32 i32) (result i32)
    (local $x i32)
    i32.const 1
    local.set $x
    block (result i32)
      local.get 0
      if (result i32)
        i32.const 5
      else
        {nops}
        i32.const 77
        local.get 1
        br_if 1
        drop
        i32.const 88
      end
    end
    local.set $x
    local.get $x))"#,
            nops = nops()
        );
        let hot = r#"[["retarm",1,0],["brv",1,0]]"#;
        let calls = r#"[["retarm",1,0],["retarm",0,0],["retarm",0,1],["brv",1,0],["brv",0,0],["brv",0,1]]"#;
        let r = check_split("arms", &wat, hot, calls);
        assert_eq!(r.rows.len(), 2);
    }

    #[test]
    fn liveness_through_loops_and_zero_locals() {
        let wat = format!(
            r#"(module
  (func (export "loopy") (param i32) (result i32)
    (local $acc i32)
    (local $i i32)
    (local $seed i32)
    i32.const 5
    local.set $acc
    i32.const 7
    local.set $seed
    local.get 0
    if (result i32)
      i32.const -1
    else
      {nops}
      i32.const 0
      local.set $acc
      i32.const 5
      local.set $i
      block
        loop
          local.get $i
          i32.eqz
          br_if 1
          local.get $acc
          local.get $i
          i32.add
          local.set $acc
          local.get $i
          i32.const 1
          i32.sub
          local.set $i
          br 0
        end
      end
      local.get $acc
      local.get $seed
      i32.add
    end))"#,
            nops = nops()
        );
        let r = check_split("loopy", &wat, r#"[["loopy",1]]"#, r#"[["loopy",1],["loopy",0]]"#);
        assert_eq!(r.rows.len(), 1);
    }

    #[test]
    fn unreachable_way_out() {
        let wat = format!(
            r#"(module
  (func (export "trap") (param i32) (result i32)
    local.get 0
    if (result i32)
      i32.const 4
    else
      {nops}
      unreachable
    end))"#,
            nops = nops()
        );
        let r = check_split("trap", &wat, r#"[["trap",1]]"#, r#"[["trap",1],["trap",0]]"#);
        assert_eq!(r.rows.len(), 1);
    }
}
