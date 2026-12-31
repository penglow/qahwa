// Compact, fast decoder for the exact recommended_mtf12 dense format (decode-40k.bin).
// Modes (mutually exclusive via Cargo features):
//   dec_v2_lut12 : 12-bit direct LUT (no zeroing, u64 fill)
//   dec_v2_lut9  : 9-bit primary LUT + canonical overflow (10..12 bits)
//   dec_v2_lut8  : 8-bit primary LUT + canonical overflow (9..12 bits)
//   dec_v2_canon : pure canonical Huffman (no LUT, minimal init)
// All modes decode the exact same blob to the exact same (op, digest) output and checksum.

use core::ptr;

#[cfg(feature = "dec_v2_lut12")]
const LUT_BITS: u32 = 12;
#[cfg(feature = "dec_v2_lut9")]
const LUT_BITS: u32 = 9;
#[cfg(feature = "dec_v2_lut8")]
const LUT_BITS: u32 = 8;
#[cfg(feature = "dec_v2_canon")]
const LUT_BITS: u32 = 0;

const MAX_BITS: usize = 12;
const LUT_SIZE: usize = if LUT_BITS == 0 { 0 } else { 1 << LUT_BITS }; // u16 entries per cb
const CB_STRIDE: usize = LUT_SIZE * 2; // bytes per cb LUT
const N_CBS: usize = 14; // grammar(1) + local(3) + global(1) + const(1) + const64(1) + call(1) + offset(1) + br(1) + btc(1) + btd(1) + block(1)

// Scratch layout
const SCR_LUTS: usize = 0; // N_CBS * CB_STRIDE (at most 14 * 8192 = 114688)
const SCR_CANON: usize = 114688; // per cb: max_code[13] u32 + base[13] u16 + pad = 80B; total 14*80 = 1120 -> round to 2048
const SCR_SYMS: usize = 116736; // u16 sorted symbols across all cbs (<= 4096 * 2 = 8192)
const SCR_VALS: usize = 124928; // i64 values (<= 4096 * 8 = 32768)
const SCR_RULES: usize = 157696; // u16 pairs (<= 8192 * 4 = 32768)
const SCR_STK: usize = 190464; // u16 grammar stack (<= 1024 * 2 = 2048)
const SCR_OPLIST: usize = 192512; // u16 opcode map (<= 256 * 2 = 512)
const SCR_SEEN: usize = 193024; // i32 MTF list (<= 128 * 4 = 512)
const SCR_STATE: usize = 193536; // State struct (~256B)

// Stream descriptor flags:
// stream 0: local   (dense, 3 cbs -> cb 1,2,3)
// stream 1: global  (dense, 1 cb  -> cb 4)
// stream 2: const   (sparse, 1 cb -> cb 5)
// stream 3: const64 (sparse, 1 cb -> cb 6)
// stream 4: call    (sparse, 1 cb -> cb 7)
// stream 5: offset  (sparse, 1 cb -> cb 8)
// stream 6: br      (dense, 1 cb  -> cb 9)
// stream 7: btc     (dense, 1 cb  -> cb 10)
// stream 8: btd     (sparse, 1 cb -> cb 11)
// stream 9: block   (sparse, 1 cb -> cb 12)
// Wait: grammar is cb 0, so local=1,2,3, global=4, const=5, const64=6, call=7, offset=8, br=9, btc=10, btd=11, block=12 (13 cbs total!)
// Bit 0: sparse (has vals), bits 1..=2: extra cbs (0 => 1 cb, 2 => 3 cbs)
const STREAM_SPEC: [u8; 10] = [
    4, // local: dense, 3 cbs
    0, // global: dense, 1 cb
    1, // const: sparse, 1 cb
    1, // const64: sparse, 1 cb
    1, // call: sparse, 1 cb
    1, // offset: sparse, 1 cb
    0, // br: dense, 1 cb
    0, // btc: dense, 1 cb
    1, // btd: sparse, 1 cb
    1, // block: sparse, 1 cb
];

// Canonical table per codebook (used when LUT_BITS < 12)
#[repr(C)]
struct Canon {
    // First invalid code (shifted left to bit 31, Wait: simpler - exact canonical value)
    // limit[l] = first code >= all codes of length l (u32), 0xFFFFFFFF if none? Actually standard:
    // After shifting `code = (code << 1) | bit` for l = 1..=12, if `code < limit[l]` then sym = syms[base[l] + code].
    // Note: base[l] = offset_of_len_l - first_code[l] (wrapping i32/u32).
    limit: [u32; 13],
    base: [u32; 13],
    syms_off: u32,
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
    next_syms: u32,
    vals_off: [u32; 10], // byte offset from SCR_VALS (only used for sparse streams)
    cb_id: [u8; 10],     // starting cb index for stream 0..10
}

// 64-bit MSB-first bit reader (keeps up to 64 bits; refills 32 bits at a time)
struct BR {
    p: *const u8,
    buf: u64,
    nbits: u32,
}

#[inline(always)]
unsafe fn br_new(p: *const u8) -> BR {
    let hi = u32::from_le(ptr::read_unaligned(p as *const u32)).swap_bytes() as u64;
    let lo = u32::from_le(ptr::read_unaligned(p.add(4) as *const u32)).swap_bytes() as u64;
    BR { p: p.add(8), buf: (hi << 32) | lo, nbits: 64 }
}

#[inline(always)]
unsafe fn br_refill(br: &mut BR) {
    if br.nbits <= 32 {
        let w = u32::from_le(ptr::read_unaligned(br.p as *const u32)).swap_bytes() as u64;
        br.buf |= w << (32 - br.nbits);
        br.p = br.p.add(4);
        br.nbits += 32;
    }
}

#[inline(always)]
unsafe fn br_read(br: &mut BR, k: u32) -> u32 {
    if k == 0 {
        return 0;
    }
    br_refill(br);
    let v = (br.buf >> (64 - k)) as u32;
    br.buf <<= k;
    br.nbits -= k;
    v
}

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

#[inline(never)]
unsafe fn build_cb(st: &mut State, p: &mut *const u8, n: u32) -> u8 {
    let idx = st.next_cb as usize;
    st.next_cb += 1;
    let lens = *p;
    *p = (*p).add(((n + 1) >> 1) as usize);

    let mut cnt = [0u16; 13];
    let mut i = 0u32;
    while i < n {
        let l = nib(lens, i);
        if l > 0 && l <= MAX_BITS {
            cnt[l] += 1;
        }
        i += 1;
    }

    let mut next = [0u32; 13];
    let mut code = 0u32;
    let mut l = 1usize;

    #[cfg(not(feature = "dec_v2_lut12"))]
    let canon = (st.s.add(SCR_CANON) as *mut Canon).add(idx);
    #[cfg(not(feature = "dec_v2_lut12"))]
    let mut off = st.next_syms;
    #[cfg(not(feature = "dec_v2_lut12"))]
    let mut len_off = [0u32; 13];

    #[cfg(not(feature = "dec_v2_lut12"))]
    {
        (*canon).syms_off = off;
        let mut sym_pos = 0u32;
        while l <= MAX_BITS {
            let c = cnt[l] as u32;
            next[l] = code;
            let lim = code + c;
            (*canon).limit[l] = lim;
            (*canon).base[l] = sym_pos.wrapping_sub(code);
            len_off[l] = sym_pos;
            sym_pos += c;
            code = lim << 1;
            l += 1;
        }
        st.next_syms = off + sym_pos;
    }
    #[cfg(feature = "dec_v2_lut12")]
    {
        while l <= MAX_BITS {
            next[l] = code;
            code = (code + cnt[l] as u32) << 1;
            l += 1;
        }
    }

    #[cfg(not(feature = "dec_v2_canon"))]
    let lut = st.s.add(SCR_LUTS + idx * CB_STRIDE) as *mut u16;
    // Zero only if there's a 1-symbol code or overflow; actually overflow entries have len=0 so we write 0 for >LUT_BITS.
    // Wait: for LUT_BITS=12, canonical codes fill all 4096 entries EXCEPT 1-symbol codes (which have len=1, code=0 -> entries 0..2048).
    // Even for 1-symbol codes, valid streams only ever read code=0, so entries 2048..4096 are never read!
    // For LUT_BITS < 12, codes with len > LUT_BITS share a prefix entry whose low 4 bits = 0 (sentinel for canonical fallback).
    // Since we overwrite every entry of every code <= LUT_BITS, we fill overflow prefix slots with 0 as we encounter len > LUT_BITS!

    #[cfg(not(feature = "dec_v2_lut12"))]
    let syms = (st.s.add(SCR_SYMS) as *mut u16).add(off as usize);

    i = 0;
    while i < n {
        let len = nib(lens, i);
        if len > 0 && len <= MAX_BITS {
            let c = next[len];
            next[len] = c + 1;

            #[cfg(not(feature = "dec_v2_lut12"))]
            {
                let p_idx = len_off[len];
                len_off[len] = p_idx + 1;
                *syms.add(p_idx as usize) = i as u16;
            }

            #[cfg(not(feature = "dec_v2_canon"))]
            {
                if (len as u32) <= LUT_BITS {
                    let sh = LUT_BITS - (len as u32);
                    let base = (c << sh) as usize;
                    let reps = 1usize << sh;
                    let e = ((i as u16) << 4) | (len as u16);
                    let mut lp = lut.add(base);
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
                } else {
                    // Mark prefix slot as 0 (overflow to canonical fallback)
                    let slot = (c >> ((len as u32) - LUT_BITS)) as usize;
                    *lut.add(slot) = 0;
                }
            }
        }
        i += 1;
    }
    idx as u8
}

#[cfg(not(feature = "dec_v2_lut12"))]
#[inline(never)]
unsafe fn read_sym_canon(br: &mut BR, s: *mut u8, cb: u8) -> u32 {
    let canon = (s.add(SCR_CANON) as *const Canon).add(cb as usize);
    let syms = (s.add(SCR_SYMS) as *const u16).add((*canon).syms_off as usize);
    let mut code = 0u32;
    let mut l = 1usize;
    loop {
        code = (code << 1) | br_read(br, 1);
        if code < (*canon).limit[l] {
            return *syms.add((*canon).base[l].wrapping_add(code) as usize) as u32;
        }
        l += 1;
    }
}

#[inline(never)]
unsafe fn read_sym(br: &mut BR, s: *mut u8, cb: u8) -> u32 {
    #[cfg(feature = "dec_v2_canon")]
    {
        return read_sym_canon(br, s, cb);
    }
    #[cfg(not(feature = "dec_v2_canon"))]
    {
        br_refill(br);
        let idx = (br.buf >> (64 - LUT_BITS)) as usize;
        let e = *(s.add(SCR_LUTS + (cb as usize) * CB_STRIDE) as *const u16).add(idx) as u32;
        let l = e & 15;
        #[cfg(not(feature = "dec_v2_lut12"))]
        if l == 0 {
            return read_sym_canon(br, s, cb);
        }
        br.buf <<= l;
        br.nbits -= l;
        e >> 4
    }
}

#[inline(never)]
unsafe fn read_vals(st: &mut State, p: &mut *const u8, n: u32) -> u32 {
    let off = st.next_vals;
    let vp = st.s.add(SCR_VALS + off as usize) as *mut i64;
    st.next_vals = off + n * 8;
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
    off
}

#[inline(always)]
unsafe fn add(h: &mut u32, v: u32) {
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

#[inline(always)]
unsafe fn sym_val(st: &State, stream: usize, sym: u32) -> u32 {
    *(st.s.add(SCR_VALS + st.vals_off[stream] as usize) as *const i64).add(sym as usize) as u32
}

// Compact field descriptor table encoded in 16 bits:
//   bits 0..4  : kind1 (0..8)
//   bits 4..8  : stream1 (0..10)
//   bits 8..12 : kind2 (0..8)
//   bits 12..16: stream2 (0..10)
// kinds:
//   0 = none
//   1 = sparse sym (sym -> vals[stream])
//   2 = local MTF (ctx by op)
//   3 = dense sym (sym itself)
//   4 = brtable (btc + loop btd)
//   5 = align0 (always 0)
//   6 = raw bytes (stream encodes fixed length: 1,2,4,8 or 0 => varuint)
//   7 = raw varuint
//   8 = raw svaruint (zigzag)
#[inline(always)]
const fn fk1(k: u32, st: u32) -> u32 {
    k | (st << 4)
}
#[inline(always)]
const fn fk2(k1: u32, s1: u32, k2: u32, s2: u32) -> u32 {
    k1 | (s1 << 4) | (k2 << 8) | (s2 << 12)
}

#[inline(never)]
fn field_spec(op: u32) -> u32 {
    match op {
        2..=4 => fk1(1, 9),              // block
        0x20..=0x22 => fk1(2, 0),        // local
        0x23 | 0x24 => fk1(3, 1),        // global
        0x25 | 0x26 => fk1(7, 0),        // table
        0xc | 0xd | 0xd5 | 0xd6 => fk1(3, 6), // br
        0xe => fk1(4, 0),                // brtable
        0x10 | 0x12 => fk1(1, 4),        // call
        0x11 => fk2(7, 0, 7, 0),         // call_indirect
        0x14 | 0x15 | 0xd2 => fk1(7, 0), // type / func
        0x1c => fk1(6, 0),               // selectt (varuint bytes)
        0x28..=0x3e => fk2(5, 0, 1, 5),  // align0, offset
        0x3f | 0x40 => fk1(7, 0),        // mem
        0x41 => fk1(1, 2),               // i32.const
        0x42 => fk1(1, 3),               // i64.const
        0x43 => fk1(6, 4),               // f32 (4 bytes)
        0x44 => fk1(6, 8),               // f64 (8 bytes)
        0xd0 => fk1(8, 0),               // ref.null (svaruint heap)
        0xfc08 => fk2(6, 2, 7, 0),       // memory.copy (2 bytes, mem)
        0xfc09 => fk1(7, 0),             // data.drop / memory.init
        0xfc0a => fk1(6, 2),             // memcopy (2 bytes)
        0xfc0b => fk1(6, 1),             // memfill (1 byte)
        _ => 0,
    }
}

#[inline(never)]
unsafe fn dec_field(spec: u32, op: u32, br: &mut BR, st: &State, h: &mut u32, lcount: &mut u32) {
    let kind = spec & 15;
    let extra = (spec >> 4) & 15;
    match kind {
        1 => {
            let s = read_sym(br, st.s, st.cb_id[extra as usize]);
            add(h, sym_val(st, extra as usize, s));
        }
        2 => {
            let ctx = if op == 0x20 { 0u8 } else if op == 0x21 { 1u8 } else { 2u8 };
            let s = read_sym(br, st.s, st.cb_id[0] + ctx);
            let seen = st.s.add(SCR_SEEN) as *mut i32;
            let v: i32;
            let move_n: usize;
            if s == 0 {
                v = *lcount as i32;
                move_n = *lcount as usize;
                *lcount += 1;
            } else {
                move_n = (s - 1) as usize;
                v = *seen.add(move_n);
            }
            let mut j = move_n;
            while j > 0 {
                *seen.add(j) = *seen.add(j - 1);
                j -= 1;
            }
            if move_n > 0 || s == 0 {
                *seen = v;
            }
            add(h, v as u32);
        }
        3 => {
            let s = read_sym(br, st.s, st.cb_id[extra as usize]);
            add(h, s);
        }
        4 => {
            let cnt = read_sym(br, st.s, st.cb_id[7]);
            add(h, cnt);
            let mut i = 0u32;
            while i < cnt {
                let s = read_sym(br, st.s, st.cb_id[8]);
                add(h, sym_val(st, 8, s));
                i += 1;
            }
        }
        5 => add(h, 0),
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
        _ => {}
    }
}

#[inline(never)]
unsafe fn read_bits_at(p: *const u8, bitpos: u32, k: u32) -> u32 {
    let off = (bitpos >> 3) as usize;
    let sh = bitpos & 7;
    let w = u32::from_le(ptr::read_unaligned(p.add(off) as *const u32)).swap_bytes();
    (w << sh) >> (32 - k)
}

unsafe fn dec_init_impl(blob: *const u8, scratch: *mut u8) -> *mut State {
    let st = &mut *(scratch.add(SCR_STATE) as *mut State);
    st.s = scratch;
    st.blob = blob;
    st.next_cb = 0;
    st.next_vals = 0;
    st.next_syms = 0;

    let mut p = blob;
    st.nfuncs = rd_uleb(&mut p) as u32;
    st.nops = rd_uleb(&mut p) as u32;
    let oplist = scratch.add(SCR_OPLIST) as *mut u16;
    let mut prev = unzig(rd_uleb(&mut p)) as i32;
    *oplist = prev as u16;
    let mut i = 1u32;
    while i < st.nops {
        prev = prev.wrapping_add(rd_uleb(&mut p) as i32);
        *oplist.add(i as usize) = prev as u16;
        i += 1;
    }

    st.r = rd_uleb(&mut p) as u32;
    let gn = rd_uleb(&mut p) as u32;
    st.grammar_n = gn;
    build_cb(st, &mut p, gn);

    let rules_start = p;
    let mut br = br_new(rules_start);
    let mut ri = 0u32;
    while ri < st.r {
        let rp = scratch.add(SCR_RULES + (ri as usize) * 4) as *mut u16;
        *rp = read_sym(&mut br, scratch, 0) as u16;
        *rp.add(1) = read_sym(&mut br, scratch, 0) as u16;
        ri += 1;
    }
    let used_bits = ((br.p as usize - rules_start as usize) as u32) * 8 - br.nbits;
    p = rules_start.add(((used_bits + 7) >> 3) as usize);

    let mut si = 0usize;
    while si < 10 {
        let spec = STREAM_SPEC[si];
        let n = rd_uleb(&mut p) as u32;
        if (spec & 1) != 0 {
            let _ = rd_uleb(&mut p); // unused max/tag
            st.vals_off[si] = read_vals(st, &mut p, n);
        }
        let ncb = if spec == 4 { 3 } else { 1 };
        st.cb_id[si] = st.next_cb as u8;
        let mut c = 0u32;
        while c < ncb {
            build_cb(st, &mut p, n);
            c += 1;
        }
        si += 1;
    }

    st.idx_width = *p as u32;
    p = p.add(1);
    st.idx = p;
    st.payload_base = (p as usize - blob as usize) as u32 + ((st.nfuncs * st.idx_width + 7) >> 3);
    st
}

#[inline(never)]
unsafe fn decode_one(st: &State, fid: u32, out_off: &mut u32, out: *mut u8) -> u32 {
    let start = read_bits_at(st.idx, fid * st.idx_width, st.idx_width) as usize;
    let prog = st.blob.add(st.payload_base as usize + start);
    let mut br = br_new(prog);
    let ops = st.s.add(SCR_STK) as *mut u16;
    // Actually we need BOTH the expanded opcodes buffer (wait: in this format ALL grammar tokens
    // for a run come FIRST, THEN all fields for the expanded opcodes!).
    // So we expand grammar tokens into SCR_RULES+offset? No, into SCR_OPLIST? Wait, SCR_STK (2048B)
    // is for expansion stack, let's use a 4KB slice after SCR_STATE for expanded opcodes.
    let expanded = st.s.add(SCR_STATE + 256) as *mut u16;
    let mut ops_n = 0usize;
    let mut sp = 0usize;
    let end_sym = st.grammar_n - 1;
    let nops = st.nops;
    let s = st.s;
    loop {
        let sym = read_sym(&mut br, s, 0);
        if sym == end_sym {
            break;
        }
        if sym < nops {
            *expanded.add(ops_n) = sym as u16;
            ops_n += 1;
        } else {
            *ops.add(sp) = sym as u16;
            sp += 1;
            while sp > 0 {
                sp -= 1;
                let x = *ops.add(sp) as u32;
                if x < nops {
                    *expanded.add(ops_n) = x as u16;
                    ops_n += 1;
                } else {
                    let rp = s.add(SCR_RULES + ((x - nops) as usize) * 4) as *const u16;
                    *ops.add(sp) = *rp.add(1);
                    *ops.add(sp + 1) = *rp;
                    sp += 2;
                }
            }
        }
    }

    let oplist = s.add(SCR_OPLIST) as *const u16;
    let mut total = 0u32;
    let mut lcount = 0u32;
    let mut i = 0usize;
    let base_out = out.add((*out_off as usize) * 8) as *mut u32;
    while i < ops_n {
        let op = *oplist.add(*expanded.add(i) as usize) as u32;
        let mut h = op;
        let spc = field_spec(op);
        if spc != 0 {
            dec_field(spc, op, &mut br, st, &mut h, &mut lcount);
            let spc2 = spc >> 8;
            if spc2 != 0 {
                dec_field(spc2, op, &mut br, st, &mut h, &mut lcount);
            }
        }
        total = total.wrapping_mul(31).wrapping_add(h);
        let outp = base_out.add(i * 2);
        ptr::write_unaligned(outp, op);
        ptr::write_unaligned(outp.add(1), h);
        i += 1;
    }
    *out_off += ops_n as u32;
    total
}

#[no_mangle]
pub unsafe extern "C" fn dec_init(blob: *const u8, _blob_len: u32, scratch: *mut u8) -> u32 {
    let st = dec_init_impl(blob, scratch);
    (*st).nfuncs
}

#[no_mangle]
pub unsafe extern "C" fn dec_runs(out: *mut u8, scratch: *mut u8) -> u32 {
    let st = &*(scratch.add(SCR_STATE) as *const State);
    let mut total = 0u32;
    let mut out_off = 0u32;
    let mut fid = 0u32;
    let nf = st.nfuncs;
    while fid < nf {
        let t = decode_one(st, fid, &mut out_off, out);
        total = total.wrapping_mul(31).wrapping_add(t);
        fid += 1;
    }
    total
}

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, _blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    dec_init_impl(blob, scratch);
    dec_runs(out, scratch)
}
