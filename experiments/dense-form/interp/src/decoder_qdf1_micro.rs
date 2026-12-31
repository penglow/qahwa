// Micro decoder for QDF1-first (Zero-Huffman, LSB-first, single-pass, no MTF).
// Combines Rice and Exp-Golomb into one shared i64.ctz helper, uses a tiny range
// table for field_spec (no br_table switches), and stores small arrays in scratch
// so there is zero shadow stack frame.

use core::ptr;

const SCR_TBL: usize = 0;        // u32[G]
const SCR_VALS: usize = 8192;    // i64 values
const SCR_STK: usize = 40960;    // u16 grammar stack
const SCR_BITMAP: usize = 43520; // u8 is_term bitmap
const SCR_SK: usize = 46080;     // u32[6]
const SCR_SV: usize = 46112;     // u32[6] (ptrs to i64 tables)

// Packed (lo, hi, spec) ranges for opcodes 0..=0xd6 (0xfc08..=0xfc0b handled in 1 check).
// spec = kind | (extra << 4)
//   1 = local (Rice k_local)
//   2 = offset (align0 + EG sparse[3])
//   3 = sparse (EG sparse[extra]): 0=const, 1=const64, 2=call, 5=block
//   4 = br (Rice k_br)
//   5 = global (g_val)
//   6 = brtable (Rice k_btc + EG sparse[4])
//   7 = raw bytes (extra = 1,2,4,8 or 0=varuint)
//   8 = varuint
//   9 = zigzag varuint
//  10 = call_indirect (varuint, varuint)
//  11 = memory.init (2 bytes, varuint)
const RANGES: [u8; 45] = [
    0x02, 0x04, 3 | (5 << 4), // block
    0x0c, 0x0d, 4,            // br
    0x0e, 0x0e, 6,            // brtable
    0x10, 0x10, 3 | (2 << 4), // call
    0x11, 0x11, 10,           // call_indirect
    0x12, 0x12, 3 | (2 << 4), // return_call
    0x14, 0x15, 8,            // type/func
    0x1c, 0x1c, 7,            // selectt
    0x20, 0x22, 1,            // local
    0x23, 0x24, 5,            // global
    0x25, 0x26, 8,            // table
    0x28, 0x3e, 2,            // load/store
    0x3f, 0x40, 8,            // mem
    0x41, 0x41, 3,            // i32.const
    0x42, 0x42, 3 | (1 << 4), // i64.const
];
const RANGES2: [u8; 15] = [
    0x43, 0x43, 7 | (4 << 4), // f32
    0x44, 0x44, 7 | (8 << 4), // f64
    0xd0, 0xd0, 9,            // ref.null
    0xd2, 0xd2, 8,            // ref.func
    0xd5, 0xd6, 4,            // br_on_null/non_null
];

fn field_spec(op: u32) -> u32 {
    if op >= 0x100 {
        return match op {
            0xfc08 => 11,
            0xfc09 => 8,
            0xfc0a => 7 | (2 << 4),
            0xfc0b => 7 | (1 << 4),
            _ => 0,
        };
    }
    let b = op as u8;
    let mut i = 0usize;
    while i < 45 {
        if b >= RANGES[i] && b <= RANGES[i + 1] {
            return RANGES[i + 2] as u32;
        }
        i += 3;
    }
    i = 0;
    while i < 15 {
        if b >= RANGES2[i] && b <= RANGES2[i + 1] {
            return RANGES2[i + 2] as u32;
        }
        i += 3;
    }
    0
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

unsafe fn br_init(br: &mut BR, p: *const u8) {
    br.p = p.add(8);
    br.buf = (rd32(p) as u64) | ((rd32(p.add(4)) as u64) << 32);
    br.nbits = 64;
}

unsafe fn br_refill(br: &mut BR) {
    if br.nbits <= 32 {
        br.buf |= (rd32(br.p) as u64) << br.nbits;
        br.p = br.p.add(4);
        br.nbits += 32;
    }
}

unsafe fn br_bits(br: &mut BR, k: u32) -> u32 {
    br_refill(br);
    let v = (br.buf as u32) & ((1u32 << k) - 1);
    br.buf >>= k;
    br.nbits -= k;
    v
}

// Unified branchless Rice (is_eg=false) and Exp-Golomb (is_eg=true) decoder via i64.ctz.
unsafe fn br_code(br: &mut BR, k: u32, is_eg: bool) -> u32 {
    br_refill(br);
    let z = br.buf.trailing_zeros();
    br.buf >>= z + 1;
    let sh = if is_eg { z + k } else { k };
    let tail = (br.buf as u32) & ((1u32 << sh) - 1);
    br.buf >>= sh;
    br.nbits -= z + 1 + sh;
    let hi = if is_eg { (1u32 << z) - 1 } else { z };
    (hi << k) + tail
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

#[no_mangle]
pub unsafe extern "C" fn decode_all(blob: *const u8, _blob_len: u32, out: *mut u8, scratch: *mut u8) -> u32 {
    let mut p = blob;
    let nfuncs = rd_uleb(&mut p) as u32;
    let nops = rd_uleb(&mut p) as u32;
    let r = rd_uleb(&mut p) as u32;
    let end_rk = rd_uleb(&mut p) as u32;
    let k_gram = *p.add(1) as u32;
    let k_rule = *p.add(2) as u32;
    let k_local = *p.add(3) as u32;
    let k_br = *p.add(4) as u32;
    let k_btc = *p.add(5) as u32;
    p = p.add(6);
    let g_val = rd_uleb(&mut p) as u32;
    let g_cnt = nops + r + 1;

    let tbl = scratch.add(SCR_TBL) as *mut u32;
    let bmp = scratch.add(SCR_BITMAP);
    let br = &mut *(scratch.add(SCR_SV + 32) as *mut BR);
    br_init(br, p);
    let mut rk = 0u32;
    while rk < g_cnt {
        *bmp.add(rk as usize) = br_bits(br, 1) as u8;
        rk += 1;
    }
    rk = 0;
    while rk < g_cnt {
        if *bmp.add(rk as usize) != 0 {
            let op = br_varuint(br);
            *tbl.add(rk as usize) = 0x8000_0000 | op | (field_spec(op) << 16);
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
        br_init(br, payload.add(start));
        let mut run_h = 0u32;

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
                            let s_i = if kind == 2 {
                                add(&mut h, 0);
                                3usize
                            } else {
                                extra as usize
                            };
                            let sr = br_code(br, *sk.add(s_i), true);
                            add(&mut h, *(*sv.add(s_i) as *const i64).add(sr as usize) as u32);
                        } else if kind == 5 {
                            add(&mut h, g_val);
                        } else if kind == 6 {
                            let cnt = br_code(br, k_btc, false);
                            add(&mut h, cnt);
                            let mut i = 0u32;
                            while i < cnt {
                                let rd = br_code(br, *sk.add(4), true);
                                add(&mut h, *(*sv.add(4) as *const i64).add(rd as usize) as u32);
                                i += 1;
                            }
                        } else if kind == 7 {
                            let n = if extra == 0 { br_varuint(br) } else { extra };
                            add(&mut h, n);
                            let mut i = 0u32;
                            while i < n {
                                add(&mut h, br_bits(br, 8));
                                i += 1;
                            }
                        } else if kind == 8 || kind == 9 {
                            let v = br_varuint(br);
                            add(&mut h, if kind == 9 { (((v >> 1) as i32) ^ -((v & 1) as i32)) as u32 } else { v });
                        } else {
                            if kind == 11 {
                                add(&mut h, 2);
                                add(&mut h, br_bits(br, 8));
                                add(&mut h, br_bits(br, 8));
                            } else {
                                add(&mut h, br_varuint(br));
                            }
                            add(&mut h, br_varuint(br));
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
