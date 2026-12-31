// Fast and compact decoder for the exact recommended_mtf12 dense format (decode-40k.bin).
// Key improvements over decoder.rs and decoder_v2.rs:
//   1. Precomputes (op | (field_spec << 16)) per grammar terminal during init -> 1 load, 0 switch/call per instr.
//   2. Merges identical field kinds (sparse/dense/raw_bytes/raw_varuint/svaruint) and handles hot kinds inline.
//   3. Removes LLVM's memmove pull-in (~476 B) from local MTF shifting and adds s==1/s==2 fast paths.
//   4. Uses a unified stream descriptor loop instead of 10 unrolled header parsers.
//   5. Uses 12-bit direct LUTs with u64-batched fills (init is ~0.02 ms) and no zeroing.
//   6. Compares 32-bit on-demand word reader (default) vs 64-bit MSB bit buffer (feature dec_v3_u64).

use core::ptr;

const LUT_BITS: u32 = 12;
const LUT_SIZE: usize = 1 << LUT_BITS; // 4096 u16 entries per cb
const CB_STRIDE: usize = LUT_SIZE * 2; // 8192 bytes per cb

// Scratch layout (all within 0..0x40000 relative to scratch)
const SCR_LUTS: usize = 0; // 13 * 8192 = 106496
const SCR_VALS: usize = 106496; // i64 values, 4096 * 8 = 32768
const SCR_RULES: usize = 139264; // u16 pairs, 4096 * 4 = 16384 (<= 8192 * 4 = 32768)
const SCR_STK: usize = 172032; // u16 grammar stack, 1024 * 2 = 2048
const SCR_OPLIST: usize = 174080; // u32 (op | (spec << 16)), 256 * 4 = 1024
const SCR_SEEN: usize = 175104; // i32 MTF list, 128 * 4 = 512
const SCR_STATE: usize = 175616; // State (~128 B)
const SCR_EXP: usize = 176128; // u16 expanded op indices (<= 16384 * 2 = 32768)

// Bit 0: sparse (has vals), bit 2: 3 codebooks (local)
const STREAM_SPEC: [u8; 10] = [4, 0, 1, 1, 1, 1, 0, 0, 1, 1];

// Field kind encoding in 8 bits (per field slot, packed in spec = slot1 | (slot2 << 8)):
//   bits 0..4 : kind (0=none, 1=sparse, 2=local, 3=dense, 4=brtable, 5=align0, 6=raw_bytes, 7=raw_varuint, 8=raw_svaruint)
//   bits 4..8 : stream index (or fixed byte count for kind=6; 0=varuint)
// Note: for loads/stores (0x28..=0x3e), spec = 0x55? No, we encode a special hot kind 9 = (align0, offset)!
// That way almost ALL instructions need at most ONE dispatch!
//   kind 0 = none
//   kind 1 = sparse (stream in extra) -> block(9), const(2), const64(3), call(4), offset(5)
//   kind 2 = local MTF (ctx from op)
//   kind 3 = dense (stream in extra) -> global(1), br(6)
//   kind 9 = align0 + sparse offset(5) (all loads/stores 0x28..=0x3e!)
//   kind 4..8 = rare (handled in dec_rare)
// Wait: for field_spec table in static bytes, 0..=0xd6 is 215 bytes (or compact match only called during init!).
// Because field_spec is called ONLY once per unique opcode during init (~95 times total!), a tiny match
// has ZERO runtime cost per instruction!

const fn sp(kind: u32, extra: u32) -> u16 {
    (kind | (extra << 4)) as u16
}

fn field_spec(op: u32) -> u16 {
    match op {
        2..=4 => sp(1, 9),              // block
        0x20..=0x22 => sp(2, 0),        // local
        0x23 | 0x24 => sp(3, 1),        // global
        0xc | 0xd | 0xd5 | 0xd6 => sp(3, 6), // br
        0x10 | 0x12 => sp(1, 4),        // call
        0x28..=0x3e => sp(9, 5),        // align0 + offset
        0x41 => sp(1, 2),               // i32.const
        0x42 => sp(1, 3),               // i64.const
        // rare kinds (10+ encodes exact rare op so dec_rare stays tiny)
        0xe => sp(4, 0),                // brtable
        0x43 => sp(6, 4),               // f32
        0x44 => sp(6, 8),               // f64
        0x1c => sp(6, 0),               // selectt
        0xfc0a => sp(6, 2),             // memory.copy? / memcopy
        0xfc0b => sp(6, 1),             // memfill
        0x25 | 0x26 | 0x14 | 0x15 | 0xd2 | 0x3f | 0x40 | 0xfc09 => sp(7, 0),
        0xd0 => sp(8, 0),               // ref.null (zigzag)
        0x11 => sp(10, 0),              // call_indirect: (varuint, varuint)
        0xfc08 => sp(11, 0),            // memory.init: (2 bytes, varuint)
        _ => 0,
    }
}

#[repr(C)]
struct State {
    s: *mut u8,
    blob: *const u8,
    idx: *const u8,
    nfuncs: u32,
    nops: u32,
    r: u32,
    grammar_n: u32,
    idx_width: u32,
    payload_base: u32,
    next_cb: u32,
    next_vals: u32,
    vals_ptr: [u32; 10], // absolute address of i64 table in linear memory
    lut_ptr: [u32; 10],  // absolute address of LUT table in linear memory
}

// ---------- Bit reader ----------
#[cfg(not(feature = "dec_v3_u64"))]
struct BR {
    p: *const u8,
    bit: u32,
}

#[cfg(not(feature = "dec_v3_u64"))]
#[inline(always)]
unsafe fn br_new(p: *const u8) -> BR {
    BR { p, bit: 0 }
}

#[cfg(not(feature = "dec_v3_u64"))]
#[inline(always)]
unsafe fn lu32(p: *const u8) -> u32 {
    u32::from_le(ptr::read_unaligned(p as *const u32)).swap_bytes()
}

#[cfg(not(feature = "dec_v3_u64"))]
#[inline(always)]
unsafe fn read_sym_lut(br: &mut BR, lut: *const u16) -> u32 {
    let w = lu32(br.p.add((br.bit >> 3) as usize));
    let idx = ((w << (br.bit & 7)) >> (32 - LUT_BITS)) as usize;
    let e = *lut.add(idx) as u32;
    br.bit += e & 15;
    e >> 4
}

#[cfg(not(feature = "dec_v3_u64"))]
#[inline(always)]
unsafe fn br_read(br: &mut BR, k: u32) -> u32 {
    let w = lu32(br.p.add((br.bit >> 3) as usize)) << (br.bit & 7);
    br.bit += k;
    w >> (32 - k)
}

#[cfg(not(feature = "dec_v3_u64"))]
#[inline(always)]
unsafe fn br_used_bits(br: &BR, _start: *const u8) -> u32 {
    br.bit
}

#[cfg(feature = "dec_v3_u64")]
struct BR {
    p: *const u8,
    buf: u64,
    nbits: u32,
}

#[cfg(feature = "dec_v3_u64")]
#[inline(always)]
unsafe fn br_new(p: *const u8) -> BR {
    let hi = u32::from_le(ptr::read_unaligned(p as *const u32)).swap_bytes() as u64;
    let lo = u32::from_le(ptr::read_unaligned(p.add(4) as *const u32)).swap_bytes() as u64;
    BR { p: p.add(8), buf: (hi << 32) | lo, nbits: 64 }
}

#[cfg(feature = "dec_v3_u64")]
#[inline(always)]
unsafe fn br_refill(br: &mut BR) {
    if br.nbits <= 32 {
        let w = u32::from_le(ptr::read_unaligned(br.p as *const u32)).swap_bytes() as u64;
        br.buf |= w << (32 - br.nbits);
        br.p = br.p.add(4);
        br.nbits += 32;
    }
}

#[cfg(feature = "dec_v3_u64")]
#[inline(always)]
unsafe fn read_sym_lut(br: &mut BR, lut: *const u16) -> u32 {
    br_refill(br);
    let idx = (br.buf >> (64 - LUT_BITS)) as usize;
    let e = *lut.add(idx) as u32;
    let l = e & 15;
    br.buf <<= l;
    br.nbits -= l;
    e >> 4
}

#[cfg(feature = "dec_v3_u64")]
#[inline(always)]
unsafe fn br_read(br: &mut BR, k: u32) -> u32 {
    br_refill(br);
    let v = (br.buf >> (64 - k)) as u32;
    br.buf <<= k;
    br.nbits -= k;
    v
}

#[cfg(feature = "dec_v3_u64")]
#[inline(always)]
unsafe fn br_used_bits(br: &BR, start: *const u8) -> u32 {
    ((br.p as usize - start as usize) as u32) * 8 - br.nbits
}

// ---------- Helpers ----------
unsafe fn rd_uleb(p: &mut *const u8) -> u64 {
    let mut r = 0u64;
    let mut sh = 0u32;
    loop {
        let b = **p;
        *p = (*p).add(1);
        r |= ((b & 127) as u64) << sh;
        if b < 128 {
            return r;
        }
        sh += 7;
    }
}

#[inline(always)]
fn unzig(z: u64) -> i64 {
    ((z >> 1) as i64) ^ -((z & 1) as i64)
}

#[inline(always)]
unsafe fn nib(p: *const u8, i: u32) -> usize {
    let b = *p.add((i >> 1) as usize);
    (if (i & 1) == 0 { b >> 4 } else { b & 15 }) as usize
}

#[inline(always)]
fn add(h: &mut u32, v: u32) {
    *h = h.wrapping_mul(31).wrapping_add(v);
}

#[inline(never)]
unsafe fn raw_varuint(br: &mut BR) -> u32 {
    let mut r = 0u32;
    let mut sh = 0u32;
    loop {
        let b = br_read(br, 8);
        r |= (b & 127) << sh;
        if b < 128 {
            return r;
        }
        sh += 7;
    }
}

unsafe fn build_cb(st: &mut State, p: &mut *const u8, n: u32) -> u32 {
    let idx = st.next_cb as usize;
    st.next_cb += 1;
    let lens = *p;
    *p = (*p).add(((n + 1) >> 1) as usize);
    let mut cnt = [0u16; 13];
    let mut i = 0u32;
    while i < n {
        let l = nib(lens, i);
        if l > 0 && l <= 12 {
            cnt[l] += 1;
        }
        i += 1;
    }
    let mut next = [0u32; 13];
    let mut code = 0u32;
    let mut l = 1usize;
    while l <= 12 {
        next[l] = code;
        code = (code + cnt[l] as u32) << 1;
        l += 1;
    }
    let lut = st.s.add(SCR_LUTS + idx * CB_STRIDE) as *mut u16;
    i = 0;
    while i < n {
        let len = nib(lens, i);
        if len > 0 && len <= 12 {
            let c = next[len];
            next[len] = c + 1;
            let sh = LUT_BITS - len as u32;
            let base = (c << sh) as usize;
            let reps = 1usize << sh;
            let e = ((i as u16) << 4) | (len as u16);
            let lp = lut.add(base);
            if reps >= 4 {
                let e4 = (e as u64) * 0x0001_0001_0001_0001u64;
                let mut k = 0usize;
                while k < reps {
                    ptr::write_unaligned(lp.add(k) as *mut u64, e4);
                    k += 4;
                }
            } else {
                let mut k = 0usize;
                while k < reps {
                    *lp.add(k) = e;
                    k += 1;
                }
            }
        }
        i += 1;
    }
    lut as u32
}

unsafe fn read_vals(st: &mut State, p: &mut *const u8, n: u32) -> u32 {
    let vp = st.s.add(SCR_VALS + st.next_vals as usize) as *mut i64;
    st.next_vals += n * 8;
    if n > 0 {
        let mut v = unzig(rd_uleb(p));
        *vp = v;
        let mut i = 1u32;
        while i < n {
            v = v.wrapping_add(rd_uleb(p) as i64);
            *vp.add(i as usize) = v;
            i += 1;
        }
    }
    vp as u32
}

#[inline(never)]
unsafe fn dec_rare(kind: u32, extra: u32, br: &mut BR, st: &State, h: &mut u32) {
    match kind {
        4 => {
            let cnt = read_sym_lut(br, st.lut_ptr[7] as *const u16);
            add(h, cnt);
            let lut = st.lut_ptr[8] as *const u16;
            let vals = st.vals_ptr[8] as *const i64;
            let mut i = 0u32;
            while i < cnt {
                let s = read_sym_lut(br, lut);
                add(h, *vals.add(s as usize) as u32);
                i += 1;
            }
        }
        6 => {
            let n = if extra == 0 { raw_varuint(br) } else { extra };
            add(h, n);
            let mut i = 0u32;
            while i < n {
                add(h, br_read(br, 8));
                i += 1;
            }
        }
        7 => add(h, raw_varuint(br)),
        8 => {
            let z = raw_varuint(br);
            add(h, (((z >> 1) as i32) ^ -((z & 1) as i32)) as u32);
        }
        10 => {
            add(h, raw_varuint(br));
            add(h, raw_varuint(br));
        }
        _ => {
            // 11: memory.init (2 bytes, varuint)
            add(h, 2);
            add(h, br_read(br, 8));
            add(h, br_read(br, 8));
            add(h, raw_varuint(br));
        }
    }
}

#[inline(always)]
unsafe fn dec_init_impl(blob: *const u8, scratch: *mut u8) -> *mut State {
    let st = &mut *(scratch.add(SCR_STATE) as *mut State);
    st.s = scratch;
    st.blob = blob;
    st.next_cb = 0;
    st.next_vals = 0;

    let mut p = blob;
    st.nfuncs = rd_uleb(&mut p) as u32;
    st.nops = rd_uleb(&mut p) as u32;
    let oplist = scratch.add(SCR_OPLIST) as *mut u32;
    let mut prev = unzig(rd_uleb(&mut p)) as i32;
    *oplist = (prev as u16 as u32) | ((field_spec(prev as u32) as u32) << 16);
    let mut i = 1u32;
    while i < st.nops {
        prev = prev.wrapping_add(rd_uleb(&mut p) as i32);
        *oplist.add(i as usize) = (prev as u16 as u32) | ((field_spec(prev as u32) as u32) << 16);
        i += 1;
    }

    st.r = rd_uleb(&mut p) as u32;
    let gn = rd_uleb(&mut p) as u32;
    st.grammar_n = gn;
    let g_lut = build_cb(st, &mut p, gn) as *const u16;

    let rules_start = p;
    let mut br = br_new(rules_start);
    let rules = scratch.add(SCR_RULES) as *mut u16;
    let mut ri = 0u32;
    while ri < st.r {
        let rp = rules.add((ri as usize) * 2);
        *rp = read_sym_lut(&mut br, g_lut) as u16;
        *rp.add(1) = read_sym_lut(&mut br, g_lut) as u16;
        ri += 1;
    }
    p = rules_start.add(((br_used_bits(&br, rules_start) + 7) >> 3) as usize);

    let mut si = 0usize;
    while si < 10 {
        let spec = STREAM_SPEC[si];
        let n = rd_uleb(&mut p) as u32;
        if (spec & 1) != 0 {
            let _ = rd_uleb(&mut p);
            st.vals_ptr[si] = read_vals(st, &mut p, n);
        }
        st.lut_ptr[si] = build_cb(st, &mut p, n);
        if spec == 4 {
            build_cb(st, &mut p, n);
            build_cb(st, &mut p, n);
        }
        si += 1;
    }

    st.idx_width = *p as u32;
    p = p.add(1);
    st.idx = p;
    st.payload_base = (p as usize - blob as usize) as u32 + ((st.nfuncs * st.idx_width + 7) >> 3);
    st
}

#[inline(always)]
unsafe fn dec_runs_impl(st: &State, out: *mut u8) -> u32 {
    let s = st.s;
    let g_lut = s.add(SCR_LUTS) as *const u16;
    let rules = s.add(SCR_RULES) as *const u16;
    let stk = s.add(SCR_STK) as *mut u16;
    let exp = s.add(SCR_EXP) as *mut u16;
    let oplist = s.add(SCR_OPLIST) as *const u32;
    let seen = s.add(SCR_SEEN) as *mut i32;
    let local_lut0 = st.lut_ptr[0] as *const u16;
    let off_lut = st.lut_ptr[5] as *const u16;
    let off_vals = st.vals_ptr[5] as *const i64;
    let end_sym = st.grammar_n - 1;
    let nops = st.nops;
    let idx_p = st.idx;
    let idx_w = st.idx_width;
    let payload = st.blob.add(st.payload_base as usize);
    let mut total = 0u32;
    let mut out_ptr = out as *mut u32;
    let mut fid = 0u32;
    let nf = st.nfuncs;

    while fid < nf {
        let bp = fid * idx_w;
        let w = u32::from_le(ptr::read_unaligned(idx_p.add((bp >> 3) as usize) as *const u32)).swap_bytes();
        let start = ((w << (bp & 7)) >> (32 - idx_w)) as usize;
        let mut br = br_new(payload.add(start));

        let mut ops_n = 0usize;
        loop {
            let sym = read_sym_lut(&mut br, g_lut);
            if sym == end_sym {
                break;
            }
            if sym < nops {
                *exp.add(ops_n) = sym as u16;
                ops_n += 1;
            } else {
                let mut sp = 1usize;
                *stk = sym as u16;
                while sp > 0 {
                    sp -= 1;
                    let x = *stk.add(sp) as u32;
                    if x < nops {
                        *exp.add(ops_n) = x as u16;
                        ops_n += 1;
                    } else {
                        let rp = rules.add(((x - nops) as usize) * 2);
                        *stk.add(sp) = *rp.add(1);
                        *stk.add(sp + 1) = *rp;
                        sp += 2;
                    }
                }
            }
        }

        let mut run_h = 0u32;
        let mut lcount = 0u32;
        let mut i = 0usize;
        while i < ops_n {
            let entry = *oplist.add(*exp.add(i) as usize);
            let op = entry & 0xffff;
            let spc = entry >> 16;
            let mut h = op;
            if spc != 0 {
                let kind = spc & 15;
                let extra = spc >> 4;
                if kind == 9 {
                    // load/store: align0 + sparse offset
                    add(&mut h, 0);
                    let sym = read_sym_lut(&mut br, off_lut);
                    add(&mut h, *off_vals.add(sym as usize) as u32);
                } else if kind == 2 {
                    // local MTF with 3 opcode contexts (0x20=0, 0x21=1, 0x22=2)
                    let ctx = (op - 0x20) as usize;
                    let sym = read_sym_lut(&mut br, (local_lut0 as *const u8).add(ctx * CB_STRIDE) as *const u16);
                    let v: i32;
                    if sym == 1 {
                        v = *seen;
                    } else if sym == 2 {
                        v = *seen.add(1);
                        *seen.add(1) = *seen;
                        *seen = v;
                    } else if sym == 0 {
                        v = lcount as i32;
                        let mut prev = v;
                        let n = lcount as usize;
                        let mut j = 0usize;
                        while j < n {
                            let cur = *seen.add(j);
                            *seen.add(j) = prev;
                            prev = cur;
                            j += 1;
                        }
                        *seen.add(n) = prev;
                        lcount = lcount + 1;
                    } else {
                        let r = (sym - 1) as usize;
                        v = *seen.add(r);
                        let mut prev = v;
                        let mut j = 0usize;
                        while j < r {
                            let cur = *seen.add(j);
                            *seen.add(j) = prev;
                            prev = cur;
                            j += 1;
                        }
                        *seen.add(r) = prev;
                    }
                    add(&mut h, v as u32);
                } else if kind == 1 {
                    let sym = read_sym_lut(&mut br, st.lut_ptr[extra as usize] as *const u16);
                    add(&mut h, *(st.vals_ptr[extra as usize] as *const i64).add(sym as usize) as u32);
                } else if kind == 3 {
                    let sym = read_sym_lut(&mut br, st.lut_ptr[extra as usize] as *const u16);
                    add(&mut h, sym);
                } else {
                    dec_rare(kind, extra, &mut br, st, &mut h);
                }
            }
            run_h = run_h.wrapping_mul(31).wrapping_add(h);
            ptr::write_unaligned(out_ptr, op);
            ptr::write_unaligned(out_ptr.add(1), h);
            out_ptr = out_ptr.add(2);
            i += 1;
        }
        total = total.wrapping_mul(31).wrapping_add(run_h);
        fid += 1;
    }
    total
}

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, _blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    let st = dec_init_impl(blob, scratch);
    dec_runs_impl(&*st, out)
}
