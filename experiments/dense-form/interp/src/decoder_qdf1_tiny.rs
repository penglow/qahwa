// Ultra-tiny, fast decoder for QDF1-first (Zero-Huffman, LSB-first, single-pass, no MTF).
// Uses i64.ctz (trailing_zeros) for branchless Rice and Exp-Golomb decoding.
// Target: <= 1.5 KB wasm AND <= 0.35 ms for 40,463 instructions (~6-9 ns/instr).
//
// Two variants compiled from this same file:
//   dec_qdf1_tiny : smallest code (br_eg/br_rice/br_bits non-inlined, shared helpers)
//   dec_qdf1_fast : inline br_eg/br_rice in hot loop, tiny dec_rare

use core::ptr;

const SCR_TBL: usize = 0;        // u32[G]: bit31=1 => terminal (op | spec<<16), bit31=0 => rule (a | b<<16)
const SCR_VALS: usize = 8192;    // i64 values across 6 sparse streams
const SCR_STK: usize = 40960;    // u16 grammar stack
const SCR_BITMAP: usize = 43520; // u8 is_term bitmap

#[inline(always)]
const fn sp(kind: u32, extra: u32) -> u32 {
    kind | (extra << 4)
}

fn field_spec(op: u32) -> u32 {
    match op {
        0x20..=0x22 => sp(1, 0),                                   // local
        0x28..=0x3e => sp(2, 0),                                   // align0 + offset
        0x41 => sp(3, 0),                                          // i32.const
        0x42 => sp(3, 1),                                          // i64.const
        0x10 | 0x12 => sp(3, 2),                                   // call
        2..=4 => sp(3, 5),                                         // block
        0xc | 0xd | 0xd5 | 0xd6 => sp(4, 0),                       // br
        0x23 | 0x24 => sp(5, 0),                                   // global
        0xe => sp(6, 0),                                           // brtable
        0x43 => sp(7, 4),                                          // f32
        0x44 => sp(7, 8),                                          // f64
        0x1c => sp(7, 0),                                          // selectt
        0xfc0a => sp(7, 2),                                        // memcopy
        0xfc0b => sp(7, 1),                                        // memfill
        0x25 | 0x26 | 0x14 | 0x15 | 0xd2 | 0x3f | 0x40 | 0xfc09 => sp(8, 0),
        0xd0 => sp(9, 0),                                          // zigzag heap
        0x11 => sp(10, 0),                                         // call_indirect
        0xfc08 => sp(11, 0),                                       // memory.init
        _ => 0,
    }
}

#[repr(C)]
struct BR {
    p: *const u8,
    buf: u64,
    nbits: u32,
}

#[inline(always)]
unsafe fn rd32(p: *const u8) -> u32 {
    u32::from_le(ptr::read_unaligned(p as *const u32))
}

unsafe fn br_init(p: *const u8) -> BR {
    BR {
        p: p.add(8),
        buf: (rd32(p) as u64) | ((rd32(p.add(4)) as u64) << 32),
        nbits: 64,
    }
}

#[inline(always)]
unsafe fn br_refill_raw(p: &mut *const u8, buf: &mut u64, nbits: &mut u32) {
    if *nbits <= 32 {
        *buf |= (rd32(*p) as u64) << *nbits;
        *p = (*p).add(4);
        *nbits += 32;
    }
}

#[cfg(feature = "dec_qdf1_tiny")]
unsafe fn br_bits(br: &mut BR, k: u32) -> u32 {
    br_refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let v = (br.buf as u32) & ((1u32 << k) - 1);
    br.buf >>= k;
    br.nbits -= k;
    v
}

#[cfg(feature = "dec_qdf1_tiny")]
unsafe fn br_rice(br: &mut BR, k: u32) -> u32 {
    br_refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let q = br.buf.trailing_zeros();
    br.buf >>= q + 1;
    let rem = (br.buf as u32) & ((1u32 << k) - 1);
    br.buf >>= k;
    br.nbits -= q + 1 + k;
    (q << k) | rem
}

#[cfg(feature = "dec_qdf1_tiny")]
unsafe fn br_eg(br: &mut BR, k: u32) -> u32 {
    br_refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let z = br.buf.trailing_zeros();
    br.buf >>= z + 1;
    let sh = z + k;
    let tail = (br.buf as u32) & ((1u32 << sh) - 1);
    br.buf >>= sh;
    br.nbits -= z + 1 + sh;
    (((1u32 << z) - 1) << k) + tail
}

#[cfg(feature = "dec_qdf1_fast")]
#[inline(always)]
unsafe fn br_bits(br: &mut BR, k: u32) -> u32 {
    br_refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let v = (br.buf as u32) & ((1u32 << k) - 1);
    br.buf >>= k;
    br.nbits -= k;
    v
}

#[cfg(feature = "dec_qdf1_fast")]
#[inline(always)]
unsafe fn br_rice(br: &mut BR, k: u32) -> u32 {
    br_refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let q = br.buf.trailing_zeros();
    br.buf >>= q + 1;
    let rem = (br.buf as u32) & ((1u32 << k) - 1);
    br.buf >>= k;
    br.nbits -= q + 1 + k;
    (q << k) | rem
}

#[cfg(feature = "dec_qdf1_fast")]
#[inline(always)]
unsafe fn br_eg(br: &mut BR, k: u32) -> u32 {
    br_refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let z = br.buf.trailing_zeros();
    br.buf >>= z + 1;
    let sh = z + k;
    let tail = (br.buf as u32) & ((1u32 << sh) - 1);
    br.buf >>= sh;
    br.nbits -= z + 1 + sh;
    (((1u32 << z) - 1) << k) + tail
}

unsafe fn br_varuint(br: &mut BR) -> u32 {
    let mut r = 0u32;
    let mut sh = 0u32;
    loop {
        let b = br_bits(br, 8);
        r |= (b & 127) << sh;
        if b < 128 {
            return r;
        }
        sh += 7;
    }
}

unsafe fn rd_uleb(p: &mut *const u8) -> u32 {
    let mut r = 0u32;
    let mut sh = 0u32;
    loop {
        let b = **p;
        *p = (*p).add(1);
        r |= ((b & 127) as u32) << sh;
        if b < 128 {
            return r;
        }
        sh += 7;
    }
}

unsafe fn rd_uleb64(p: &mut *const u8) -> u64 {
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
fn unzig64(z: u64) -> i64 {
    ((z >> 1) as i64) ^ -((z & 1) as i64)
}

#[inline(always)]
fn add(h: &mut u32, v: u32) {
    *h = h.wrapping_mul(31).wrapping_add(v);
}

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, _blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    let mut p = blob;
    let nfuncs = rd_uleb(&mut p);
    let nops = rd_uleb(&mut p);
    let r = rd_uleb(&mut p);
    let end_rk = rd_uleb(&mut p);
    // p[0]=local_mtf (must be 0), p[1..6]=k_gram, k_rule, k_local, k_br, k_btc
    let k_gram = *p.add(1) as u32;
    let k_rule = *p.add(2) as u32;
    let k_local = *p.add(3) as u32;
    let k_br = *p.add(4) as u32;
    let k_btc = *p.add(5) as u32;
    p = p.add(6);
    let g_val = rd_uleb(&mut p);
    let g_cnt = nops + r + 1;

    let tbl = scratch.add(SCR_TBL) as *mut u32;
    let bmp = scratch.add(SCR_BITMAP);
    let mut gbr = br_init(p);
    let mut rk = 0u32;
    while rk < g_cnt {
        *bmp.add(rk as usize) = br_bits(&mut gbr, 1) as u8;
        rk += 1;
    }
    rk = 0;
    while rk < g_cnt {
        if *bmp.add(rk as usize) != 0 {
            let op = br_varuint(&mut gbr);
            *tbl.add(rk as usize) = 0x8000_0000 | op | (field_spec(op) << 16);
        } else if rk != end_rk {
            let a = br_eg(&mut gbr, k_rule);
            let b = br_eg(&mut gbr, k_rule);
            *tbl.add(rk as usize) = a | (b << 16);
        }
        rk += 1;
    }
    let used_bits = ((gbr.p as usize - p as usize) as u32) * 8 - gbr.nbits;
    p = p.add(((used_bits + 7) >> 3) as usize);

    let mut sk = [0u32; 6];
    let mut sv = [ptr::null::<i64>(); 6];
    let mut vp = scratch.add(SCR_VALS) as *mut i64;
    let mut si = 0usize;
    while si < 6 {
        let signed = si == 0 || si == 1 || si == 5;
        sk[si] = *p as u32;
        p = p.add(1);
        let cnt = rd_uleb(&mut p);
        sv[si] = vp;
        let mut i = 0u32;
        while i < cnt {
            let u = rd_uleb64(&mut p);
            *vp = if signed { unzig64(u) } else { u as i64 };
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
    let idx_mask = (1u32 << idx_w) - 1;
    let mut total = 0u32;
    let mut out_ptr = out as *mut u32;
    let mut fid = 0u32;

    while fid < nfuncs {
        let bp = fid * idx_w;
        let start = ((rd32(idx_p.add((bp >> 3) as usize)) >> (bp & 7)) & idx_mask) as usize;
        let mut br = br_init(payload.add(start));
        let mut run_h = 0u32;

        loop {
            let mut x = br_eg(&mut br, k_gram);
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
                        match kind {
                            1 => add(&mut h, br_rice(&mut br, k_local)),
                            2 => {
                                add(&mut h, 0);
                                let sr = br_eg(&mut br, sk[3]);
                                add(&mut h, *sv[3].add(sr as usize) as u32);
                            }
                            3 => {
                                let sr = br_eg(&mut br, sk[extra as usize]);
                                add(&mut h, *sv[extra as usize].add(sr as usize) as u32);
                            }
                            4 => add(&mut h, br_rice(&mut br, k_br)),
                            5 => add(&mut h, g_val),
                            6 => {
                                let cnt = br_rice(&mut br, k_btc);
                                add(&mut h, cnt);
                                let mut i = 0u32;
                                while i < cnt {
                                    let r_d = br_eg(&mut br, sk[4]);
                                    add(&mut h, *sv[4].add(r_d as usize) as u32);
                                    i += 1;
                                }
                            }
                            7 => {
                                let n = if extra == 0 { br_varuint(&mut br) } else { extra };
                                add(&mut h, n);
                                let mut i = 0u32;
                                while i < n {
                                    add(&mut h, br_bits(&mut br, 8));
                                    i += 1;
                                }
                            }
                            8 => add(&mut h, br_varuint(&mut br)),
                            9 => {
                                let z = br_varuint(&mut br);
                                add(&mut h, (((z >> 1) as i32) ^ -((z & 1) as i32)) as u32);
                            }
                            10 => {
                                add(&mut h, br_varuint(&mut br));
                                add(&mut h, br_varuint(&mut br));
                            }
                            _ => {
                                add(&mut h, 2);
                                add(&mut h, br_bits(&mut br, 8));
                                add(&mut h, br_bits(&mut br, 8));
                                add(&mut h, br_varuint(&mut br));
                            }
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
