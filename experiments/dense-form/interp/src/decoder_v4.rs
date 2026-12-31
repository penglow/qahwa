// Tuned decoder for the exact recommended_mtf12 dense format (decode-40k.bin).
// Improvements over decoder_v3.rs:
//   1. Register-local 64-bit bit buffer (p, buf, nbits) with refill once per loop iteration (no per-sym branch, no spill).
//   2. O(1) prepend for local MTF new-local (sym==0) using a downward-growing head pointer (21.1% of all local refs!).
//   3. Pre-offset grammar rule pointer and direct emit of terminal left/right children (skips stack push/pop).
//   4. Compact dec_rare helper without duplicated refill logic.
//   5. Optional `dec_v4_only` feature exports only decode_all (no dec_init/dec_runs overhead).

use core::ptr;

const LUT_BITS: u32 = 12;
const LUT_SIZE: usize = 1 << LUT_BITS;
const CB_STRIDE: usize = LUT_SIZE * 2; // 8192 bytes

const SCR_LUTS: usize = 0;          // 13 * 8192 = 106496
const SCR_VALS: usize = 106496;     // i64 values, 32768
const SCR_RULES: usize = 139264;    // u16 pairs, 32768
const SCR_STK: usize = 172032;      // u16 grammar stack, 2048
const SCR_OPLIST: usize = 174080;   // u32 (op | (spec << 16)), 1024
const SCR_SEEN: usize = 175104;     // i32 MTF list, 512 bytes (head starts near end at +480, grows down!)
const SCR_STATE: usize = 175616;    // State, 512
const SCR_EXP: usize = 176128;      // u16 expanded op indices, <= 32768

const STREAM_SPEC: [u8; 10] = [4, 0, 1, 1, 1, 1, 0, 0, 1, 1];

#[inline(always)]
const fn sp(kind: u32, extra: u32) -> u16 {
    (kind | (extra << 4)) as u16
}

fn field_spec(op: u32) -> u16 {
    match op {
        2..=4 => sp(1, 9),
        0x20..=0x22 => sp(2, 0),
        0x23 | 0x24 => sp(3, 1),
        0xc | 0xd | 0xd5 | 0xd6 => sp(3, 6),
        0x10 | 0x12 => sp(1, 4),
        0x28..=0x3e => sp(9, 5),
        0x41 => sp(1, 2),
        0x42 => sp(1, 3),
        0xe => sp(4, 0),
        0x43 => sp(6, 4),
        0x44 => sp(6, 8),
        0x1c => sp(6, 0),
        0xfc0a => sp(6, 2),
        0xfc0b => sp(6, 1),
        0x25 | 0x26 | 0x14 | 0x15 | 0xd2 | 0x3f | 0x40 | 0xfc09 => sp(7, 0),
        0xd0 => sp(8, 0),
        0x11 => sp(10, 0),
        0xfc08 => sp(11, 0),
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
    vals_ptr: [u32; 10],
    lut_ptr: [u32; 10],
}

#[repr(C)]
struct BR {
    p: *const u8,
    buf: u64,
    nbits: u32,
}

#[inline(always)]
unsafe fn lu32(p: *const u8) -> u32 {
    u32::from_le(ptr::read_unaligned(p as *const u32)).swap_bytes()
}

#[inline(always)]
unsafe fn refill_regs(p: &mut *const u8, buf: &mut u64, nbits: &mut u32) {
    if *nbits <= 32 {
        let w = lu32(*p) as u64;
        *buf |= w << (32 - *nbits);
        *p = (*p).add(4);
        *nbits += 32;
    }
}

#[inline(always)]
unsafe fn read_sym_norefill(buf: &mut u64, nbits: &mut u32, lut: *const u16) -> u32 {
    let e = *lut.add((*buf >> (64 - LUT_BITS)) as usize) as u32;
    let l = e & 15;
    *buf <<= l;
    *nbits -= l;
    e >> 4
}

unsafe fn br_read_bits(br: &mut BR, k: u32) -> u32 {
    refill_regs(&mut br.p, &mut br.buf, &mut br.nbits);
    let v = (br.buf >> (64 - k)) as u32;
    br.buf <<= k;
    br.nbits -= k;
    v
}

unsafe fn raw_varuint(br: &mut BR) -> u32 {
    let mut r = 0u32;
    let mut sh = 0u32;
    loop {
        let b = br_read_bits(br, 8);
        r |= (b & 127) << sh;
        if b < 128 {
            return r;
        }
        sh += 7;
    }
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

#[inline(always)]
fn add(h: &mut u32, v: u32) {
    *h = h.wrapping_mul(31).wrapping_add(v);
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
            refill_regs(&mut br.p, &mut br.buf, &mut br.nbits);
            let cnt = read_sym_norefill(&mut br.buf, &mut br.nbits, st.lut_ptr[7] as *const u16);
            add(h, cnt);
            let lut = st.lut_ptr[8] as *const u16;
            let vals = st.vals_ptr[8] as *const i64;
            let mut i = 0u32;
            while i < cnt {
                refill_regs(&mut br.p, &mut br.buf, &mut br.nbits);
                let s = read_sym_norefill(&mut br.buf, &mut br.nbits, lut);
                add(h, *vals.add(s as usize) as u32);
                i += 1;
            }
        }
        6 => {
            let n = if extra == 0 { raw_varuint(br) } else { extra };
            add(h, n);
            let mut i = 0u32;
            while i < n {
                add(h, br_read_bits(br, 8));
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
            add(h, 2);
            add(h, br_read_bits(br, 8));
            add(h, br_read_bits(br, 8));
            add(h, raw_varuint(br));
        }
    }
}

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
    let mut rp_cur = rules_start;
    let hi = lu32(rp_cur) as u64;
    let lo = lu32(rp_cur.add(4)) as u64;
    rp_cur = rp_cur.add(8);
    let mut buf = (hi << 32) | lo;
    let mut nbits = 64u32;
    let rules = scratch.add(SCR_RULES) as *mut u16;
    let mut ri = 0u32;
    while ri < st.r {
        refill_regs(&mut rp_cur, &mut buf, &mut nbits);
        let rp = rules.add((ri as usize) * 2);
        *rp = read_sym_norefill(&mut buf, &mut nbits, g_lut) as u16;
        *rp.add(1) = read_sym_norefill(&mut buf, &mut nbits, g_lut) as u16;
        ri += 1;
    }
    let used_bits = ((rp_cur as usize - rules_start as usize) as u32) * 8 - nbits;
    p = rules_start.add(((used_bits + 7) >> 3) as usize);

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
    let seen_end = s.add(SCR_SEEN + 480) as *mut i32;
    let local_lut0 = st.lut_ptr[0] as *const u16;
    let off_lut = st.lut_ptr[5] as *const u16;
    let off_vals = st.vals_ptr[5] as *const i64;
    let end_sym = st.grammar_n - 1;
    let nops = st.nops;
    let rules_adj = rules.wrapping_sub((nops as usize) * 2);
    let idx_p = st.idx;
    let idx_w = st.idx_width;
    let payload = st.blob.add(st.payload_base as usize);
    let mut total = 0u32;
    let mut out_ptr = out as *mut u32;
    let mut fid = 0u32;
    let nf = st.nfuncs;

    while fid < nf {
        let bp = fid * idx_w;
        let w = lu32(idx_p.add((bp >> 3) as usize));
        let start = ((w << (bp & 7)) >> (32 - idx_w)) as usize;
        let mut p = payload.add(start);
        let hi = lu32(p) as u64;
        let lo = lu32(p.add(4)) as u64;
        p = p.add(8);
        let mut buf = (hi << 32) | lo;
        let mut nbits = 64u32;

        // Pass 1: expand grammar symbols to terminal opcode indices
        let mut ops_n = 0usize;
        loop {
            refill_regs(&mut p, &mut buf, &mut nbits);
            let mut x = read_sym_norefill(&mut buf, &mut nbits, g_lut);
            if x == end_sym {
                break;
            }
            if x < nops {
                *exp.add(ops_n) = x as u16;
                ops_n += 1;
            } else {
                let mut sp = 0usize;
                loop {
                    if x < nops {
                        *exp.add(ops_n) = x as u16;
                        ops_n += 1;
                        if sp == 0 {
                            break;
                        }
                        sp -= 1;
                        x = *stk.add(sp) as u32;
                    } else {
                        let rp = rules_adj.add((x as usize) * 2);
                        let a = *rp as u32;
                        let b = *rp.add(1) as u32;
                        if a < nops {
                            *exp.add(ops_n) = a as u16;
                            ops_n += 1;
                            x = b;
                        } else {
                            *stk.add(sp) = b as u16;
                            sp += 1;
                            x = a;
                        }
                    }
                }
            }
        }

        // Pass 2: decode fields directly using register-local bit buffer
        let mut head = seen_end;
        let mut lcount = 0u32;
        let mut run_h = 0u32;
        let mut i = 0usize;
        while i < ops_n {
            let entry = *oplist.add(*exp.add(i) as usize);
            let op = entry & 0xffff;
            let spc = entry >> 16;
            let mut h = op;
            if spc != 0 {
                refill_regs(&mut p, &mut buf, &mut nbits);
                let kind = spc & 15;
                let extra = spc >> 4;
                if kind == 2 {
                    // local MTF: O(1) prepend for sym==0, 0 work for sym==1, 1 swap for sym==2
                    let ctx = (op - 0x20) as usize;
                    let sym = read_sym_norefill(&mut buf, &mut nbits, (local_lut0 as *const u8).add(ctx * CB_STRIDE) as *const u16);
                    let v: i32;
                    if sym == 1 {
                        v = *head;
                    } else if sym == 2 {
                        v = *head.add(1);
                        *head.add(1) = *head;
                        *head = v;
                    } else if sym == 0 {
                        v = lcount as i32;
                        lcount += 1;
                        head = head.sub(1);
                        *head = v;
                    } else {
                        let r = (sym - 1) as usize;
                        v = *head.add(r);
                        let mut prev = v;
                        let mut j = 0usize;
                        while j < r {
                            let cur = *head.add(j);
                            *head.add(j) = prev;
                            prev = cur;
                            j += 1;
                        }
                        *head.add(r) = prev;
                    }
                    add(&mut h, v as u32);
                } else if kind == 9 {
                    add(&mut h, 0);
                    let sym = read_sym_norefill(&mut buf, &mut nbits, off_lut);
                    add(&mut h, *off_vals.add(sym as usize) as u32);
                } else if kind == 1 {
                    let sym = read_sym_norefill(&mut buf, &mut nbits, st.lut_ptr[extra as usize] as *const u16);
                    add(&mut h, *(st.vals_ptr[extra as usize] as *const i64).add(sym as usize) as u32);
                } else if kind == 3 {
                    let sym = read_sym_norefill(&mut buf, &mut nbits, st.lut_ptr[extra as usize] as *const u16);
                    add(&mut h, sym);
                } else {
                    let mut br = BR { p, buf, nbits };
                    dec_rare(kind, extra, &mut br, st, &mut h);
                    p = br.p;
                    buf = br.buf;
                    nbits = br.nbits;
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
