// Minimal decoder for the simple recommended dense format (12-bit LUT, no slow path).
use core::ptr;

const SCR_LUTS: usize = 0;          // 16 codebooks * 4096 u16 = 131072
const SCR_VALS: usize = 131072;     // i64 values, 4096 * 8 = 32768
const SCR_RULES: usize = 163840;    // u16 pairs, 16384 * 2 = 32768
const SCR_OPS: usize = 196608;      // u16, 8192 * 2 = 16384
const SCR_STK: usize = 212992;      // u16, 1024 * 2 = 2048
const SCR_OPLIST: usize = 215040;   // u16, 256 * 2 = 512
const SCR_SEEN: usize = 215552;     // i32, 128 * 4 = 512

#[repr(C)]
struct Dec {
    s: *mut u8,
    blob: *const u8,
    blob_len: u32,
    nfuncs: u32,
    nops: u32,
    r: u32,
    grammar_n: u32,
    next_cb: u32,
    next_vals: u32,
    local_cb: u8, local_n: u32,
    global_cb: u8, global_n: u32,
    const_cb: u8, const_n: u32, const_vals: u32,
    const64_cb: u8, const64_n: u32, const64_vals: u32,
    call_cb: u8, call_n: u32, call_vals: u32,
    offset_cb: u8, offset_n: u32, offset_vals: u32,
    br_cb: u8, br_n: u32,
    btc_cb: u8, btc_n: u32,
    btd_cb: u8, btd_n: u32, btd_vals: u32,
    block_cb: u8, block_n: u32, block_vals: u32,
    idx: *const u8,
    idx_width: u32,
    payload_base: u32,
    out: *mut u8,
}

struct BR { p: *const u8, bit: u32 }

#[inline(always)]
unsafe fn rd_uleb(p: &mut *const u8) -> u64 {
    let mut r = 0u64; let mut sh = 0u32;
    loop {
        let b = **p; *p = (*p).add(1);
        r |= ((b & 127) as u64) << sh;
        if b < 128 { return r; }
        sh += 7;
    }
}
#[inline(always)]
fn unzig(z: u64) -> i64 { ((z >> 1) as i64) ^ -((z & 1) as i64) }
#[inline(always)]
unsafe fn nib(p: *const u8, i: u32) -> u32 {
    let b = *p.add((i >> 1) as usize);
    if (i & 1) == 0 { (b >> 4) as u32 } else { (b & 15) as u32 }
}
#[inline(always)]
unsafe fn lu32(p: *const u8) -> u32 {
    u32::from_le(ptr::read_unaligned(p as *const u32)).swap_bytes()
}
#[inline(always)]
unsafe fn read_sym(br: &mut BR, dec: &Dec, cb: u8) -> u32 {
    let off = (br.bit >> 3) as usize;
    let sh = br.bit & 7;
    let w = lu32(br.p.add(off));
    let idx = ((w << sh) >> 20) as usize;
    let e = *(dec.s.add(SCR_LUTS + (cb as usize) * 8192) as *const u16).add(idx) as u32;
    let l = e & 15;
    br.bit += l;
    e >> 4
}
#[inline(always)]
unsafe fn read_bits(br: &mut BR, k: u32) -> u32 {
    if k == 0 { return 0; }
    let off = (br.bit >> 3) as usize;
    let sh = br.bit & 7;
    let w = lu32(br.p.add(off)) << sh;
    br.bit += k;
    w >> (32 - k)
}
#[inline(always)]
unsafe fn add(h: &mut u32, v: u32) { *h = h.wrapping_mul(31).wrapping_add(v); }

unsafe fn build_cb(dec: &mut Dec, p: &mut *const u8, n: u32) -> u8 {
    let idx = dec.next_cb;
    dec.next_cb += 1;
    let lens = *p;
    *p = (*p).add(((n + 1) >> 1) as usize);
    let lut = dec.s.add(SCR_LUTS + (idx as usize) * 8192) as *mut u16;
    let mut j = 0usize;
    while j < 4096 { *lut.add(j) = 0; j += 1; }
    let mut cnt = [0u16; 13];
    let mut i = 0u32;
    while i < n {
        let l = nib(lens, i) as usize;
        if l > 0 && l <= 12 { cnt[l] += 1; }
        i += 1;
    }
    let mut next = [0u16; 13];
    let mut code = 0u32;
    let mut l = 1usize;
    while l <= 12 {
        next[l] = code as u16;
        code = (code + cnt[l] as u32) << 1;
        l += 1;
    }
    i = 0;
    while i < n {
        let len = nib(lens, i) as usize;
        if len > 0 && len <= 12 {
            let c = next[len] as u32;
            next[len] += 1;
            let base = (c << (12 - len)) as usize;
            let reps = 1usize << (12 - len);
            let e = ((i as u16) << 4) | (len as u16);
            let mut k = 0usize;
            while k < reps { *lut.add(base + k) = e; k += 1; }
        }
        i += 1;
    }
    idx as u8
}

unsafe fn read_vals(dec: &mut Dec, p: &mut *const u8, n: u32) -> u32 {
    let off = dec.next_vals;
    let vp = dec.s.add(SCR_VALS + off as usize) as *mut i64;
    dec.next_vals += n * 8;
    if n > 0 {
        let z = rd_uleb(p);
        let mut v = unzig(z);
        *vp = v;
        let mut i = 1u32;
        while i < n {
            v = v.wrapping_add(rd_uleb(p) as i64);
            *vp.add(i as usize) = v;
            i += 1;
        }
    }
    off
}

#[inline(always)]
unsafe fn sym_val(dec: &Dec, st_vals: u32, sym: u32) -> i64 {
    *(dec.s.add(SCR_VALS + st_vals as usize) as *const i64).add(sym as usize)
}

unsafe fn dec_field(kind: u32, op: u32, br: &mut BR, dec: &Dec, h: &mut u32, lcount: &mut u32) {
    match kind {
        0 => { let s = read_sym(br, dec, dec.block_cb); add(h, sym_val(dec, dec.block_vals, s) as u32); }
        1 => {
            let ctx = if op == 0x20 { 0u8 } else if op == 0x21 { 1u8 } else { 2u8 };
            let s = read_sym(br, dec, dec.local_cb + ctx);
            let seen = dec.s.add(SCR_SEEN) as *mut i32;
            let v: i32;
            if s == 0 {
                v = *lcount as i32;
                let n = *lcount as usize;
                let mut j = n;
                while j > 0 { *seen.add(j) = *seen.add(j - 1); j -= 1; }
                *seen = v; *lcount += 1;
            } else {
                let r = (s - 1) as usize;
                v = *seen.add(r);
                let mut j = r;
                while j > 0 { *seen.add(j) = *seen.add(j - 1); j -= 1; }
                *seen = v;
            }
            add(h, v as u32);
        }
        2 => { let s = read_sym(br, dec, dec.global_cb); add(h, s); }
        3 => { let s = read_sym(br, dec, dec.const_cb); add(h, sym_val(dec, dec.const_vals, s) as u32); }
        4 => { let s = read_sym(br, dec, dec.const64_cb); add(h, sym_val(dec, dec.const64_vals, s) as u32); }
        5 => { let s = read_sym(br, dec, dec.call_cb); add(h, sym_val(dec, dec.call_vals, s) as u32); }
        6 => { let s = read_sym(br, dec, dec.offset_cb); add(h, sym_val(dec, dec.offset_vals, s) as u32); }
        7 => { let s = read_sym(br, dec, dec.br_cb); add(h, s); }
        8 => {
            let cnt = read_sym(br, dec, dec.btc_cb);
            add(h, cnt);
            let mut i = 0u32;
            while i < cnt {
                let s = read_sym(br, dec, dec.btd_cb);
                add(h, sym_val(dec, dec.btd_vals, s) as u32);
                i += 1;
            }
        }
        9 => { add(h, 0); }
        10 | 11 | 12 | 13 | 14 => {
            let n = match kind {
                10 => 4u32, 11 => 8, 13 => 2, 14 => 1,
                _ => raw_varuint(br),
            };
            add(h, n);
            let mut i = 0u32;
            while i < n { let b = read_bits(br, 8); add(h, b); i += 1; }
        }
        15 | 16 | 17 | 18 | 19 => { let v = raw_varuint(br); add(h, v); }
        20 => {
            let z = raw_varuint(br);
            let v = ((z >> 1) as i32) ^ -((z & 1) as i32);
            add(h, v as u32);
        }
        _ => {}
    }
}
#[inline(always)]
unsafe fn raw_varuint(br: &mut BR) -> u32 {
    let mut r = 0u32; let mut sh = 0u32;
    loop {
        let b = read_bits(br, 8);
        r |= (b & 127) << sh;
        if b < 128 { return r; }
        sh += 7;
    }
}

#[inline(always)]
unsafe fn field_kinds(op: u32) -> u32 {
    let k = |a: u32, b: u32, c: u32| a | (b << 5) | (c << 10);
    match op {
        0 | 1 | 5 | 0xb | 0xf | 0x1a | 0x1b | 0xd1 | 0xd3 | 0xd4 | 0x45..=0xc4 | 0xfc00..=0xfc07 => 0,
        2 | 3 | 4 => k(0, 0, 1),
        0x20..=0x22 => k(1, 0, 1),
        0x23 | 0x24 => k(2, 0, 1),
        0x25 | 0x26 => k(17, 0, 1),
        0xc | 0xd | 0xd5 | 0xd6 => k(7, 0, 1),
        0x10 | 0x12 => k(5, 0, 1),
        0x14 | 0x15 => k(15, 0, 1),
        0xd2 => k(16, 0, 1),
        0x11 => k(15, 17, 2),
        0xe => k(8, 0, 1),
        0x28..=0x3e => k(9, 6, 2),
        0x3f | 0x40 => k(18, 0, 1),
        0x41 => k(3, 0, 1),
        0x42 => k(4, 0, 1),
        0x43 => k(10, 0, 1),
        0x44 => k(11, 0, 1),
        0x1c => k(12, 0, 1),
        0xd0 => k(20, 0, 1),
        0xfc0a => k(13, 0, 1),
        0xfc0b => k(14, 0, 1),
        0xfc08 => k(19, 18, 2),
        0xfc09 => k(19, 0, 1),
        _ => 0,
    }
}

#[inline(always)]
unsafe fn read_bits_at(p: *const u8, bitpos: u32, k: u32) -> u32 {
    let mut v = 0u32; let mut i = 0u32;
    while i < k {
        let bp = bitpos + i;
        let b = *p.add((bp >> 3) as usize);
        v = (v << 1) | (((b >> (7 - (bp & 7))) & 1) as u32);
        i += 1;
    }
    v
}

unsafe fn decode_all_impl(dec: &Dec, fid: u32, out_off: u32) -> (u32, u32) {
    let start = read_bits_at(dec.idx, fid * dec.idx_width, dec.idx_width) as usize;
    let prog = dec.blob.add(dec.payload_base as usize + start);
    let mut br = BR { p: prog, bit: 0 };
    let ops = dec.s.add(SCR_OPS) as *mut u16;
    let stk = dec.s.add(SCR_STK) as *mut u16;
    let mut ops_n = 0usize;
    let mut sp = 0usize;
    let end_sym = dec.grammar_n - 1;
    loop {
        let sym = read_sym(&mut br, dec, 0);
        if sym == end_sym { break; }
        *stk.add(sp) = sym as u16; sp += 1;
        while sp > 0 {
            sp -= 1;
            let x = *stk.add(sp) as u32;
            if x < dec.nops {
                *ops.add(ops_n) = x as u16; ops_n += 1;
            } else {
                let rp = dec.s.add(SCR_RULES + ((x - dec.nops) as usize) * 4) as *const u16;
                *stk.add(sp) = *rp.add(1); sp += 1;
                *stk.add(sp) = *rp; sp += 1;
            }
        }
    }
    let oplist = dec.s.add(SCR_OPLIST) as *const u16;
    let mut total = 0u32;
    let mut i = 0usize;
    let mut lcount = 0u32;
    while i < ops_n {
        let op = *oplist.add(*ops.add(i) as usize) as u32;
        let mut h = 0u32;
        add(&mut h, op);
        let kb = field_kinds(op);
        let cnt = (kb >> 10) & 3;
        if cnt >= 1 { dec_field(kb & 31, op, &mut br, dec, &mut h, &mut lcount); }
        if cnt >= 2 { dec_field((kb >> 5) & 31, op, &mut br, dec, &mut h, &mut lcount); }
        total = total.wrapping_mul(31).wrapping_add(h);
        let outp = dec.out.add((out_off as usize + i) * 8) as *mut u32;
        ptr::write_unaligned(outp, op);
        ptr::write_unaligned(outp.add(1), h);
        i += 1;
    }
    (total, ops_n as u32)
}

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    let mut dec = Dec {
        s: scratch, blob, blob_len, nfuncs: 0, nops: 0, r: 0, grammar_n: 0, next_cb: 0,
        local_cb: 0, local_n: 0, global_cb: 0, global_n: 0,
        const_cb: 0, const_n: 0, const_vals: 0,
        const64_cb: 0, const64_n: 0, const64_vals: 0,
        call_cb: 0, call_n: 0, call_vals: 0,
        offset_cb: 0, offset_n: 0, offset_vals: 0,
        br_cb: 0, br_n: 0, btc_cb: 0, btc_n: 0,
        btd_cb: 0, btd_n: 0, btd_vals: 0,
        block_cb: 0, block_n: 0, block_vals: 0,
        idx: blob, idx_width: 0, payload_base: 0, out,
        next_vals: 0,
    };
    let mut p = blob;
    dec.nfuncs = rd_uleb(&mut p) as u32;
    dec.nops = rd_uleb(&mut p) as u32;
    let oplist = scratch.add(SCR_OPLIST) as *mut u16;
    let first = unzig(rd_uleb(&mut p)) as i32;
    *oplist = first as u16;
    let mut prev = first;
    let mut i = 1u32;
    while i < dec.nops {
        prev = prev.wrapping_add(rd_uleb(&mut p) as i32);
        *oplist.add(i as usize) = prev as u16;
        i += 1;
    }
    dec.r = rd_uleb(&mut p) as u32;
    let gn = rd_uleb(&mut p) as u32;
    dec.grammar_n = gn;
    build_cb(&mut dec, &mut p, gn);
    {
        let rules_start = p;
        let mut br = BR { p: rules_start, bit: 0 };
        let mut ri = 0u32;
        while ri < dec.r {
            let rp = scratch.add(SCR_RULES + (ri as usize) * 4) as *mut u16;
            *rp = read_sym(&mut br, &dec, 0) as u16;
            *rp.add(1) = read_sym(&mut br, &dec, 0) as u16;
            ri += 1;
        }
        p = rules_start.add(((br.bit + 7) >> 3) as usize);
    }
    // local dense, 3 opcode contexts (get, set, tee)
    let n = rd_uleb(&mut p) as u32; dec.local_n = n;
    let base = dec.next_cb as u8;
    build_cb(&mut dec, &mut p, n); build_cb(&mut dec, &mut p, n); build_cb(&mut dec, &mut p, n);
    dec.local_cb = base;
    // global dense
    let n = rd_uleb(&mut p) as u32; dec.global_n = n; dec.global_cb = build_cb(&mut dec, &mut p, n);
    // const sparse
    let n = rd_uleb(&mut p) as u32; let _ = rd_uleb(&mut p); dec.const_n = n;
    dec.const_vals = read_vals(&mut dec, &mut p, n); dec.const_cb = build_cb(&mut dec, &mut p, n);
    // const64 sparse
    let n = rd_uleb(&mut p) as u32; let _ = rd_uleb(&mut p); dec.const64_n = n;
    dec.const64_vals = read_vals(&mut dec, &mut p, n); dec.const64_cb = build_cb(&mut dec, &mut p, n);
    // call sparse
    let n = rd_uleb(&mut p) as u32; let _ = rd_uleb(&mut p); dec.call_n = n;
    dec.call_vals = read_vals(&mut dec, &mut p, n); dec.call_cb = build_cb(&mut dec, &mut p, n);
    // offset sparse
    let n = rd_uleb(&mut p) as u32; let _ = rd_uleb(&mut p); dec.offset_n = n;
    dec.offset_vals = read_vals(&mut dec, &mut p, n); dec.offset_cb = build_cb(&mut dec, &mut p, n);
    // br dense
    let n = rd_uleb(&mut p) as u32; dec.br_n = n; dec.br_cb = build_cb(&mut dec, &mut p, n);
    // brtable count dense, depth sparse
    let n = rd_uleb(&mut p) as u32; dec.btc_n = n; dec.btc_cb = build_cb(&mut dec, &mut p, n);
    let n = rd_uleb(&mut p) as u32; let _ = rd_uleb(&mut p); dec.btd_n = n;
    dec.btd_vals = read_vals(&mut dec, &mut p, n); dec.btd_cb = build_cb(&mut dec, &mut p, n);
    // block sparse
    let n = rd_uleb(&mut p) as u32; let _ = rd_uleb(&mut p); dec.block_n = n;
    dec.block_vals = read_vals(&mut dec, &mut p, n); dec.block_cb = build_cb(&mut dec, &mut p, n);
    // index
    dec.idx_width = *p as u32; p = p.add(1);
    dec.idx = p;
    dec.payload_base = (p as usize - blob as usize) as u32 + ((dec.nfuncs * dec.idx_width + 7) >> 3);
    let mut total = 0u32;
    let mut fid = 0u32;
    let mut out_off = 0u32;
    while fid < dec.nfuncs {
        let (t, cnt) = decode_all_impl(&dec, fid, out_off);
        total = total.wrapping_mul(31).wrapping_add(t);
        out_off += cnt;
        fid += 1;
    }
    total
}
