// Tiny, fast decoder for QDF1 (Zero-Huffman, LSB-first, single-pass interleaved dense format).
// Supports both QDF1-mtf (local_mtf=1) and QDF1-first (local_mtf=0) in one binary!
// Uses i64.ctz (trailing_zeros) for branchless Rice and Exp-Golomb decoding.
// Zero LUTs, zero build_cb, zero byte swaps, zero two-pass expansion buffer.

use core::ptr;

const SCR_TBL: usize = 0;        // u32[G]: bit31=1 => terminal (op | spec<<16), bit31=0 => rule (a | b<<16) (<= 2048*4 = 8192)
const SCR_VALS: usize = 8192;    // i64 values across 6 sparse streams (<= 4096*8 = 32768)
const SCR_STK: usize = 40960;    // u16 grammar stack (<= 1024*2 = 2048)
const SCR_SEEN: usize = 43008;   // i32 MTF list (512B, grows down from +480)
const SCR_BITMAP: usize = 43520; // u8 is_term bitmap (<= 2048 bytes)

#[inline(always)]
const fn sp(kind: u32, extra: u32) -> u32 {
    kind | (extra << 4)
}

// Sparse stream indices match qdf.py SPARSE_NAMES:
//   0=const, 1=const64, 2=call, 3=offset, 4=btd, 5=block
// Kinds:
//   0=none
//   1=local (Rice k_local, optional MTF)
//   2=offset (align0 + EG sparse[3])
//   3=sparse (EG sparse[extra]): const(0), const64(1), call(2), block(5)
//   4=br (Rice k_br)
//   5=global (hardcoded g_val)
//   6..11=rare (dec_rare)
fn field_spec(op: u32) -> u32 {
    match op {
        0x20..=0x22 => sp(1, 0),
        0x28..=0x3e => sp(2, 0),
        0x41 => sp(3, 0),
        0x42 => sp(3, 1),
        0x10 | 0x12 => sp(3, 2),
        2..=4 => sp(3, 5),
        0xc | 0xd | 0xd5 | 0xd6 => sp(4, 0),
        0x23 | 0x24 => sp(5, 0),
        // rare
        0xe => sp(6, 0),         // brtable
        0x43 => sp(7, 4),        // f32
        0x44 => sp(7, 8),        // f64
        0x1c => sp(7, 0),        // selectt
        0xfc0a => sp(7, 2),      // memcopy
        0xfc0b => sp(7, 1),      // memfill
        0x25 | 0x26 | 0x14 | 0x15 | 0xd2 | 0x3f | 0x40 | 0xfc09 => sp(8, 0), // varuint
        0xd0 => sp(9, 0),        // zigzag heap
        0x11 => sp(10, 0),       // call_indirect (varuint, varuint)
        0xfc08 => sp(11, 0),     // memory.init (2 bytes, varuint)
        _ => 0,
    }
}

#[inline(always)]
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
unsafe fn rd32(p: *const u8) -> u32 {
    u32::from_le(ptr::read_unaligned(p as *const u32))
}

#[inline(always)]
unsafe fn refill(p: &mut *const u8, buf: &mut u64, nbits: &mut u32) {
    if *nbits <= 32 {
        *buf |= (rd32(*p) as u64) << *nbits;
        *p = (*p).add(4);
        *nbits += 32;
    }
}

#[inline(always)]
unsafe fn br_bits(p: &mut *const u8, buf: &mut u64, nbits: &mut u32, k: u32) -> u32 {
    refill(p, buf, nbits);
    let v = (*buf as u32) & ((1u32 << k) - 1);
    *buf >>= k;
    *nbits -= k;
    v
}

#[inline(always)]
unsafe fn br_rice(p: &mut *const u8, buf: &mut u64, nbits: &mut u32, k: u32) -> u32 {
    refill(p, buf, nbits);
    let q = buf.trailing_zeros();
    let shift = q + 1 + k;
    let rem = if k == 0 { 0 } else { ((*buf >> (q + 1)) as u32) & ((1u32 << k) - 1) };
    *buf >>= shift;
    *nbits -= shift;
    (q << k) | rem
}

#[inline(always)]
unsafe fn br_eg(p: &mut *const u8, buf: &mut u64, nbits: &mut u32, k: u32) -> u32 {
    refill(p, buf, nbits);
    let z = buf.trailing_zeros();
    *buf >>= z + 1;
    let sh = z + k;
    let tail = if sh == 0 { 0 } else { (*buf as u32) & ((1u32 << sh) - 1) };
    *buf >>= sh;
    *nbits -= z + 1 + sh;
    (((1u32 << z) - 1) << k) + tail
}

#[inline(never)]
unsafe fn br_varuint(br: &mut BR) -> u32 {
    let mut r = 0u32;
    let mut sh = 0u32;
    loop {
        let b = br_bits(&mut br.p, &mut br.buf, &mut br.nbits, 8);
        r |= (b & 127) << sh;
        if b < 128 {
            return r;
        }
        sh += 7;
    }
}

#[inline(always)]
fn add(h: &mut u32, v: u32) {
    *h = h.wrapping_mul(31).wrapping_add(v);
}

#[repr(C)]
struct BR {
    p: *const u8,
    buf: u64,
    nbits: u32,
}

#[inline(never)]
unsafe fn dec_rare(
    kind: u32,
    extra: u32,
    br: &mut BR,
    k_btc: u32,
    btd_k: u32,
    btd_vals: *const i64,
    h: &mut u32,
) {
    match kind {
        6 => {
            let cnt = br_rice(&mut br.p, &mut br.buf, &mut br.nbits, k_btc);
            add(h, cnt);
            let mut i = 0u32;
            while i < cnt {
                let rk = br_eg(&mut br.p, &mut br.buf, &mut br.nbits, btd_k);
                add(h, *btd_vals.add(rk as usize) as u32);
                i += 1;
            }
        }
        7 => {
            let n = if extra == 0 { br_varuint(br) } else { extra };
            add(h, n);
            let mut i = 0u32;
            while i < n {
                add(h, br_bits(&mut br.p, &mut br.buf, &mut br.nbits, 8));
                i += 1;
            }
        }
        8 => add(h, br_varuint(br)),
        9 => {
            let z = br_varuint(br);
            add(h, (((z >> 1) as i32) ^ -((z & 1) as i32)) as u32);
        }
        10 => {
            add(h, br_varuint(br));
            add(h, br_varuint(br));
        }
        _ => {
            add(h, 2);
            add(h, br_bits(&mut br.p, &mut br.buf, &mut br.nbits, 8));
            add(h, br_bits(&mut br.p, &mut br.buf, &mut br.nbits, 8));
            add(h, br_varuint(br));
        }
    }
}

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, _blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    let mut p = blob;
    let nfuncs = rd_uleb(&mut p) as u32;
    let nops = rd_uleb(&mut p) as u32;
    let r = rd_uleb(&mut p) as u32;
    let end_rk = rd_uleb(&mut p) as u32;
    let local_mtf = *p;
    let k_gram = *p.add(1) as u32;
    let k_rule = *p.add(2) as u32;
    let k_local = *p.add(3) as u32;
    let k_br = *p.add(4) as u32;
    let k_btc = *p.add(5) as u32;
    p = p.add(6);
    let g_val = rd_uleb(&mut p) as u32;
    let g_cnt = nops + r + 1;

    // Decode grammar header: 1-bit is_term bitmap, then inline opcodes/rules
    let tbl = scratch.add(SCR_TBL) as *mut u32;
    let bmp = scratch.add(SCR_BITMAP);
    let mut gbr = BR {
        p: p.add(8),
        buf: (rd32(p) as u64) | ((rd32(p.add(4)) as u64) << 32),
        nbits: 64,
    };
    let mut rk = 0u32;
    while rk < g_cnt {
        let bit = br_bits(&mut gbr.p, &mut gbr.buf, &mut gbr.nbits, 1);
        *bmp.add(rk as usize) = bit as u8;
        rk += 1;
    }
    rk = 0;
    while rk < g_cnt {
        if *bmp.add(rk as usize) != 0 {
            let op = br_varuint(&mut gbr);
            *tbl.add(rk as usize) = 0x8000_0000 | op | (field_spec(op) << 16);
        } else if rk != end_rk {
            let a = br_eg(&mut gbr.p, &mut gbr.buf, &mut gbr.nbits, k_rule);
            let b = br_eg(&mut gbr.p, &mut gbr.buf, &mut gbr.nbits, k_rule);
            *tbl.add(rk as usize) = a | (b << 16);
        }
        rk += 1;
    }
    let used_bits = ((gbr.p as usize - p as usize) as u32) * 8 - gbr.nbits;
    p = p.add(((used_bits + 7) >> 3) as usize);

    // 6 sparse frequency-ranked tables
    let mut sk = [0u32; 6];
    let mut sv = [ptr::null::<i64>(); 6];
    let mut vp = scratch.add(SCR_VALS) as *mut i64;
    let mut si = 0usize;
    while si < 6 {
        let signed = si == 0 || si == 1 || si == 5;
        sk[si] = *p as u32;
        p = p.add(1);
        let cnt = rd_uleb(&mut p) as u32;
        sv[si] = vp;
        let mut i = 0u32;
        while i < cnt {
            let u = rd_uleb(&mut p);
            *vp = if signed { unzig(u) } else { u as i64 };
            vp = vp.add(1);
            i += 1;
        }
        si += 1;
    }

    let idx_w = *p as u32;
    p = p.add(1);
    let idx_p = p;
    let payload = p.add(((nfuncs * idx_w + 7) >> 3) as usize);

    let stk = scratch.add(SCR_STK) as *mut u16;
    let seen_end = scratch.add(SCR_SEEN + 480) as *mut i32;
    let idx_mask = (1u32 << idx_w) - 1;
    let mut total = 0u32;
    let mut out_ptr = out as *mut u32;
    let mut fid = 0u32;

    while fid < nfuncs {
        let bp = fid * idx_w;
        let start = ((rd32(idx_p.add((bp >> 3) as usize)) >> (bp & 7)) & idx_mask) as usize;
        let fp = payload.add(start);
        let mut rp = fp.add(8);
        let mut buf = (rd32(fp) as u64) | ((rd32(fp.add(4)) as u64) << 32);
        let mut nbits = 64u32;
        let mut head = seen_end;
        let mut lcount = 0u32;
        let mut run_h = 0u32;

        loop {
            let mut x = br_eg(&mut rp, &mut buf, &mut nbits, k_gram);
            if x == end_rk {
                break;
            }
            let mut sp_i = 0usize;
            loop {
                let e = *tbl.add(x as usize);
                if (e as i32) < 0 {
                    let op = e & 0xffff;
                    let spc = (e >> 16) & 0x7fff;
                    let mut h = op;
                    if spc != 0 {
                        let kind = spc & 15;
                        let extra = spc >> 4;
                        if kind == 1 {
                            let s = br_rice(&mut rp, &mut buf, &mut nbits, k_local);
                            let v: u32 = if local_mtf != 0 {
                                if s == 1 {
                                    *head as u32
                                } else if s == 2 {
                                    let t = *head.add(1);
                                    *head.add(1) = *head;
                                    *head = t;
                                    t as u32
                                } else if s == 0 {
                                    let t = lcount as i32;
                                    lcount += 1;
                                    head = head.sub(1);
                                    *head = t;
                                    t as u32
                                } else {
                                    let rm = (s - 1) as usize;
                                    let t = *head.add(rm);
                                    let mut prev = t;
                                    let mut j = 0usize;
                                    while j < rm {
                                        let cur = *head.add(j);
                                        *head.add(j) = prev;
                                        prev = cur;
                                        j += 1;
                                    }
                                    *head.add(rm) = prev;
                                    t as u32
                                }
                            } else {
                                s
                            };
                            add(&mut h, v);
                        } else if kind == 2 {
                            add(&mut h, 0);
                            let sr = br_eg(&mut rp, &mut buf, &mut nbits, sk[3]);
                            add(&mut h, *sv[3].add(sr as usize) as u32);
                        } else if kind == 3 {
                            let sr = br_eg(&mut rp, &mut buf, &mut nbits, sk[extra as usize]);
                            add(&mut h, *sv[extra as usize].add(sr as usize) as u32);
                        } else if kind == 4 {
                            add(&mut h, br_rice(&mut rp, &mut buf, &mut nbits, k_br));
                        } else if kind == 5 {
                            add(&mut h, g_val);
                        } else {
                            let mut br = BR { p: rp, buf, nbits };
                            dec_rare(kind, extra, &mut br, k_btc, sk[4], sv[4], &mut h);
                            rp = br.p;
                            buf = br.buf;
                            nbits = br.nbits;
                        }
                    }
                    run_h = run_h.wrapping_mul(31).wrapping_add(h);
                    ptr::write_unaligned(out_ptr, op);
                    ptr::write_unaligned(out_ptr.add(1), h);
                    out_ptr = out_ptr.add(2);
                    if sp_i == 0 {
                        break;
                    }
                    sp_i -= 1;
                    x = *stk.add(sp_i) as u32;
                } else {
                    *stk.add(sp_i) = (e >> 16) as u16;
                    sp_i += 1;
                    x = e & 0xffff;
                }
            }
        }
        total = total.wrapping_mul(31).wrapping_add(run_h);
        fid += 1;
    }
    total
}
