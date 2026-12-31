// Ultra-tiny, fast decoder for QDF2 (Zero-Huffman, LSB-first, single-pass, opcode-table-free).
// No field_spec table, no ranges data section, no bitmap buffer, no LUTs, no byte swaps, no MTF.
//   dec_qdf2      : smallest code (targeting ~1.5 KB wasm)
//   dec_qdf2_fast : register-local bit buffer in hot loop (targeting ~0.23 ms / ~5.7 ns/instr)

use core::ptr;

const SCR_TBL: usize = 0;      // u32[G]: bit31=1 => terminal (op | spec<<16), bit31=0 => rule (a | b<<16)
const SCR_VALS: usize = 16384; // i64 values across 6 sparse streams (supports up to limit 20)
const SCR_STK: usize = 65536;  // u16 grammar stack
const SCR_SK: usize = 69632;   // u32[6]
const SCR_SV: usize = 69664;   // u32[6]
const SCR_BR: usize = 69696;   // BR struct (for dec_qdf2)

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

unsafe fn br_init(br: &mut BR, p: *const u8) {
    br.p = p.add(8);
    br.buf = (rd32(p) as u64) | ((rd32(p.add(4)) as u64) << 32);
    br.nbits = 64;
}

#[inline(always)]
unsafe fn refill_raw(p: &mut *const u8, buf: &mut u64, nbits: &mut u32) {
    if *nbits <= 32 {
        *buf |= (rd32(*p) as u64) << *nbits;
        *p = (*p).add(4);
        *nbits += 32;
    }
}

unsafe fn br_bits(br: &mut BR, k: u32) -> u32 {
    refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let v = (br.buf as u32) & ((1u32 << k) - 1);
    br.buf >>= k;
    br.nbits -= k;
    v
}

// Unified branchless Rice (is_eg=false) and Exp-Golomb (is_eg=true) via i64.ctz.
unsafe fn br_code(br: &mut BR, k: u32, is_eg: bool) -> u32 {
    refill_raw(&mut br.p, &mut br.buf, &mut br.nbits);
    let z = br.buf.trailing_zeros();
    br.buf >>= z + 1;
    let sh = if is_eg { z + k } else { k };
    let tail = (br.buf as u32) & ((1u32 << sh) - 1);
    br.buf >>= sh;
    br.nbits -= z + 1 + sh;
    let hi = if is_eg { (1u32 << z) - 1 } else { z };
    (hi << k) + tail
}

#[cfg(feature = "dec_qdf2_fast")]
#[inline(always)]
unsafe fn reg_rice(p: &mut *const u8, buf: &mut u64, nbits: &mut u32, k: u32) -> u32 {
    refill_raw(p, buf, nbits);
    let q = buf.trailing_zeros();
    *buf >>= q + 1;
    let rem = (*buf as u32) & ((1u32 << k) - 1);
    *buf >>= k;
    *nbits -= q + 1 + k;
    (q << k) + rem
}

#[cfg(feature = "dec_qdf2_fast")]
#[inline(always)]
unsafe fn reg_eg(p: &mut *const u8, buf: &mut u64, nbits: &mut u32, k: u32) -> u32 {
    refill_raw(p, buf, nbits);
    let z = buf.trailing_zeros();
    *buf >>= z + 1;
    let sh = z + k;
    let tail = (*buf as u32) & ((1u32 << sh) - 1);
    *buf >>= sh;
    *nbits -= z + 1 + sh;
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
fn add(h: &mut u32, v: u32) {
    *h = h.wrapping_mul(31).wrapping_add(v);
}

#[inline(never)]
unsafe fn dec_rare(kind: u32, extra: u32, br: &mut BR, sk: *const u32, sv: *const u32, h: &mut u32) {
    if kind == 6 {
        let cnt = br_code(br, *sk.add(6), false); // wait: k_btc passed in *sk.add(6)
        add(h, cnt);
        let mut i = 0u32;
        while i < cnt {
            let rd = br_code(br, *sk.add(4), true);
            add(h, *(*sv.add(4) as *const i64).add(rd as usize) as u32);
            i += 1;
        }
    } else if kind == 7 {
        let n = if extra == 0 { br_varuint(br) } else { extra };
        add(h, n);
        let mut i = 0u32;
        while i < n {
            add(h, br_bits(br, 8));
            i += 1;
        }
    } else if kind == 8 || kind == 9 {
        let v = br_varuint(br);
        add(h, if kind == 9 { (((v >> 1) as i32) ^ -((v & 1) as i32)) as u32 } else { v });
    } else {
        if kind == 11 {
            add(h, 2);
            add(h, br_bits(br, 8));
            add(h, br_bits(br, 8));
        } else {
            add(h, br_varuint(br));
        }
        add(h, br_varuint(br));
    }
}

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, _blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    let mut p = blob;
    let nfuncs = rd_uleb(&mut p) as u32;
    let nops = rd_uleb(&mut p) as u32;
    let r = rd_uleb(&mut p) as u32;
    let end_rk = rd_uleb(&mut p) as u32;
    let k_gram = *p as u32;
    let k_rule = *p.add(1) as u32;
    let k_local = *p.add(2) as u32;
    let k_br = *p.add(3) as u32;
    let k_btc = *p.add(4) as u32;
    p = p.add(5);
    let g_val = rd_uleb(&mut p) as u32;
    let g_cnt = nops + r + 1;

    let tbl = scratch.add(SCR_TBL) as *mut u32;
    let br = &mut *(scratch.add(SCR_BR) as *mut BR);
    br_init(br, p);
    let mut rk = 0u32;
    while rk < g_cnt {
        if br_bits(br, 1) != 0 {
            let op = br_varuint(br);
            let spec = br_bits(br, 8);
            *tbl.add(rk as usize) = 0x8000_0000 | op | (spec << 16);
        } else if rk != end_rk {
            let a = br_code(br, k_rule, true);
            let b = br_code(br, k_rule, true);
            *tbl.add(rk as usize) = a | (b << 16);
        }
        rk += 1;
    }
    let used_bits = ((br.p as usize - p as usize) as u32) * 8 - br.nbits;
    p = p.add(((used_bits + 7) >> 3) as usize);

    let sk = scratch.add(SCR_SK) as *mut u32;
    let sv = scratch.add(SCR_SV) as *mut u32;
    let mut vp = scratch.add(SCR_VALS) as *mut i64;
    let mut si = 0usize;
    while si < 6 {
        let signed = si == 0 || si == 1 || si == 5;
        *sk.add(si) = *p as u32;
        p = p.add(1);
        let cnt = rd_uleb(&mut p) as u32;
        *sv.add(si) = vp as u32;
        let mut i = 0u32;
        while i < cnt {
            let u = rd_uleb(&mut p);
            *vp = if signed { ((u >> 1) as i64) ^ -((u & 1) as i64) } else { u as i64 };
            vp = vp.add(1);
            i += 1;
        }
        si += 1;
    }
    *sk.add(6) = k_btc;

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
        let mut run_h = 0u32;

        #[cfg(feature = "dec_qdf2")]
        {
            br_init(br, payload.add(start));
            loop {
                let mut x = br_code(br, k_gram, true);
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
                            if kind == 1 || kind == 4 {
                                add(&mut h, br_code(br, if kind == 1 { k_local } else { k_br }, false));
                            } else if kind == 2 || kind == 3 {
                                let s_i = if kind == 2 { add(&mut h, 0); 3usize } else { extra as usize };
                                let sr = br_code(br, *sk.add(s_i), true);
                                add(&mut h, *(*sv.add(s_i) as *const i64).add(sr as usize) as u32);
                            } else if kind == 5 {
                                add(&mut h, g_val);
                            } else {
                                dec_rare(kind, extra, br, sk, sv, &mut h);
                            }
                        }
                        run_h = run_h.wrapping_mul(31).wrapping_add(h);
                        ptr::write_unaligned(out_ptr, op);
                        ptr::write_unaligned(out_ptr.add(1), h);
                        out_ptr = out_ptr.add(2);
                        if sp_i == 0 { break; }
                        sp_i -= 1;
                        x = *stk.add(sp_i) as u32;
                    } else {
                        *stk.add(sp_i) = (e >> 16) as u16;
                        sp_i += 1;
                        x = e & 0xffff;
                    }
                }
            }
        }

        #[cfg(feature = "dec_qdf2_fast")]
        {
            let fp = payload.add(start);
            let mut rp = fp.add(8);
            let mut buf = (rd32(fp) as u64) | ((rd32(fp.add(4)) as u64) << 32);
            let mut nbits = 64u32;
            loop {
                let mut x = reg_eg(&mut rp, &mut buf, &mut nbits, k_gram);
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
                                add(&mut h, reg_rice(&mut rp, &mut buf, &mut nbits, k_local));
                            } else if kind == 2 {
                                add(&mut h, 0);
                                let sr = reg_eg(&mut rp, &mut buf, &mut nbits, *sk.add(3));
                                add(&mut h, *(*sv.add(3) as *const i64).add(sr as usize) as u32);
                            } else if kind == 3 {
                                let sr = reg_eg(&mut rp, &mut buf, &mut nbits, *sk.add(extra as usize));
                                add(&mut h, *(*sv.add(extra as usize) as *const i64).add(sr as usize) as u32);
                            } else if kind == 4 {
                                add(&mut h, reg_rice(&mut rp, &mut buf, &mut nbits, k_br));
                            } else if kind == 5 {
                                add(&mut h, g_val);
                            } else {
                                br.p = rp; br.buf = buf; br.nbits = nbits;
                                dec_rare(kind, extra, br, sk, sv, &mut h);
                                rp = br.p; buf = br.buf; nbits = br.nbits;
                            }
                        }
                        run_h = run_h.wrapping_mul(31).wrapping_add(h);
                        ptr::write_unaligned(out_ptr, op);
                        ptr::write_unaligned(out_ptr.add(1), h);
                        out_ptr = out_ptr.add(2);
                        if sp_i == 0 { break; }
                        sp_i -= 1;
                        x = *stk.add(sp_i) as u32;
                    } else {
                        *stk.add(sp_i) = (e >> 16) as u16;
                        sp_i += 1;
                        x = e & 0xffff;
                    }
                }
            }
        }

        total = total.wrapping_mul(31).wrapping_add(run_h);
        fid += 1;
    }
    total
}
