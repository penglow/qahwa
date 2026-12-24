// Size and Liftoff speed probe: the printing half of Num.java, for double.
#![no_std]
#[panic_handler] fn p(_: &core::panic::PanicInfo) -> ! { core::arch::wasm32::unreachable() }
static mut BUF: [u8; 32] = [0; 32];
static mut LAST: (i32, u64, u64) = (9999, 0, 0);
type W = [u32; 6];
#[inline(never)]
fn mul(a: &W, b: &W) -> W {
    let mut r = [0u32; 12];
    for i in 0..6 { let mut c = 0u64; for j in 0..6 {
        let t = a[i] as u64 * b[j] as u64 + r[i + j] as u64 + c; r[i + j] = t as u32; c = t >> 32; }
        r[i + 6] = c as u32; }
    let s = r[11] >> 31 == 0; let mut m = [0; 6];
    for i in 0..6 { m[i] = if s { r[i + 6] << 1 | r[i + 5] >> 31 } else { r[i + 6] }; }
    m
}
fn pow10(mut e: i32) -> W {
    let mut r = [0, 0, 0, 0, 0, 1 << 31];
    let mut b = if e < 0 { e = -e; [0xCCCCCCCC; 6] } else { [0, 0, 0, 0, 0, 0xA0000000] };
    loop { if e & 1 != 0 { r = mul(&r, &b) } e >>= 1; if e == 0 { return r } b = mul(&b, &b) }
}
#[inline(never)]
fn mul_hi(a: u64, b: u64) -> u64 {
    let (al, ah, bl, bh) = (a & 0xFFFFFFFF, a >> 32, b & 0xFFFFFFFF, b >> 32);
    let t = al * bh + (al * bl >> 32); let u = ah * bl + (t & 0xFFFFFFFF);
    ah * bh + (t >> 32) + (u >> 32)
}
#[inline(never)]
fn rop(gh: u64, gl: u64, cp: u64) -> i64 {
    let (lo, c) = gh.wrapping_mul(cp).overflowing_add(mul_hi(gl, cp));
    let hi = mul_hi(gh, cp) + c as u64;
    (hi << 1 | lo >> 63 | (lo << 1 != 0) as u64) as i64
}
#[no_mangle] pub extern "C" fn buf() -> *const u8 { &raw const BUF as *const u8 }
#[no_mangle] pub extern "C" fn print(v: f64) -> usize { unsafe {
    let out = &raw mut BUF as *mut u8; let mut n = 0usize;
    let mut put = |c: u8| { *out.add(n & 31) = c; n += 1; };
    let bits = v.to_bits(); let be = (bits >> 52 & 0x7FF) as i32; let mut c = bits & (1 << 52) - 1;
    if bits >> 63 != 0 && !(be == 2047 && c != 0) { put(b'-') }
    if be == 2047 { for &x in if c != 0 { &b"NaN"[..] } else { &b"Infinity"[..] } { put(x) } return n }
    if be == 0 && c == 0 { put(b'0'); put(b'.'); put(b'0'); return n }
    let irr = c == 0 && be > 1; let q = be.max(1) - 1075; let mut dk = 0;
    if be != 0 { c |= 1 << 52 } else if c < 3 { c *= 10; dk = -1 }
    let mut k = (q * 315653 - if irr { 131008 } else { 0 }) >> 20;
    let h = q + (-k * 1741647 >> 19) + 2;
    if LAST.0 != k { let m = pow10(-k);
        let hi = (m[5] as u64) << 32 | m[4] as u64; let lo = (m[3] as u64) << 32 | m[2] as u64;
        let l = (hi << 62 | lo >> 2).wrapping_add(1); LAST = (k, (hi >> 2) + (l == 0) as u64, l); }
    let (_, gh, gl) = LAST; let odd = (c & 1) as i64; let cb = c << 2;
    let vb = rop(gh, gl, cb << h); let lo = rop(gh, gl, cb - (if irr { 1 } else { 2 }) << h) + odd;
    let hi = rop(gh, gl, cb + 2 << h) - odd; let s = vb >> 2; let u = s / 10 * 40; let w = u + 40;
    let mut f = if s >= 100 && (lo <= u) != (w <= hi) { (if lo <= u { u } else { w }) >> 2 } else {
        let a = lo <= s << 2; let b = s + 1 << 2 <= hi; let m = vb - (4 * s + 2);
        if if a != b { a } else { m < 0 || m == 0 && s & 1 == 0 } { s } else { s + 1 } };
    k += dk;
    while f % 10 == 0 { f /= 10; k += 1 }
    let mut d = [0u8; 20]; let mut len = 0i32;
    while f != 0 { d[(len & 15) as usize + (len as usize & 16)] = b'0' + (f % 10) as u8; f /= 10; len += 1; if len == 19 { break } }
    let mut e = k + len - 1; let sci = e < -3 || e > 6;
    let point = if sci { 0 } else { e };
    let mut i = point.min(0); let last = (len - 1).max(point + 1);
    while i <= last { let at = len - 1 - i; put(if i >= 0 && at >= 0 && at < 20 { d[at as usize] } else { b'0' });
        if i == point { put(b'.') } i += 1 }
    if sci { put(b'E'); if e < 0 { put(b'-'); e = -e }
        if e >= 100 { put(b'0' + (e / 100) as u8) } if e >= 10 { put(b'0' + (e / 10 % 10) as u8) } put(b'0' + (e % 10) as u8) }
    n } }
