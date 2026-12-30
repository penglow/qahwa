//! Decimal text to `double` and `float` and back, exactly as Java does it, without tables: the one power
//! of ten needed is computed in 192-bit arithmetic. See `docs/research/f8-printing-numbers.md`.
use alloc::vec::Vec;

/// Mantissa with the top bit set, lowest limb first.
type M = [u32; 6];

/// Bits of the fraction, exponent bias including them, the exponent of infinity, sign position.
pub struct Format {
    bits: u32,
    bias: i32,
    max: i32,
    sign: u32,
    /// Subnormals below this have fewer than two digits.
    tiny: u64,
}
pub const DOUBLE: Format = Format {
    bits: 52,
    bias: 1075,
    max: 0x7ff,
    sign: 63,
    tiny: 3,
};
pub const FLOAT: Format = Format {
    bits: 23,
    bias: 150,
    max: 0xff,
    sign: 31,
    tiny: 8,
};

pub fn infinity(f: &Format) -> u64 {
    (f.max as u64) << f.bits
}

/// floor(log2(10^e))
fn log2p10(e: i32) -> i32 {
    (e * 1741647) >> 19
}

/// The upper 192 bits of the product, and 1 if it had to be shifted to set the top bit.
fn mul(a: &M, b: &M) -> (M, i32) {
    let mut r = [0u32; 12];
    for i in 0..6 {
        let mut carry = 0u64;
        for j in 0..6 {
            let t = a[i] as u64 * b[j] as u64 + r[i + j] as u64 + carry;
            r[i + j] = t as u32;
            carry = t >> 32;
        }
        r[i + 6] = carry as u32;
    }
    let shift = r[11] >> 31 ^ 1;
    let mut m = [0u32; 6];
    for i in 0..6 {
        m[i] = if shift == 0 { r[i + 6] } else { r[i + 6] << 1 | r[i + 5] >> 31 }
    }
    (m, shift as i32)
}

/// Mantissa of 10^e, by repeated squaring of 10 or 1/10.
fn pow10(e: i32) -> M {
    let mut b = if e < 0 { [0xcccc_cccc; 6] } else { [0, 0, 0, 0, 0, 0xa000_0000] };
    let mut r = [0, 0, 0, 0, 0, 1 << 31];
    let mut e = e.unsigned_abs();
    loop {
        if e & 1 != 0 {
            r = mul(&r, &b).0
        }
        e >>= 1;
        if e == 0 {
            return r;
        }
        b = mul(&b, &b).0;
    }
}
fn pair(m: &M, i: usize) -> u64 {
    (m[i + 1] as u64) << 32 | m[i] as u64
}

/// `g * cp / 2^127`, rounded to odd.
fn rop(g: (u64, u64), cp: u64) -> i64 {
    let t = g.0 as u128 * cp as u128 + ((g.1 as u128 * cp as u128) >> 64);
    (t >> 63) as i64 | (t as u64 & i64::MAX as u64 != 0) as i64
}

/// The text of `Double.toString` or `Float.toString` for the given bits.
pub fn text(v: u64, f: &Format) -> Vec<u8> {
    let neg = v >> f.sign & 1 != 0;
    let be = (v >> f.bits) as i32 & f.max;
    let mut c = (v & ((1 << f.bits) - 1)) as i64;
    let mut out = Vec::new();
    if be == f.max && c != 0 {
        out.extend_from_slice(b"NaN");
        return out;
    }
    if neg {
        out.push(b'-')
    }
    if be == f.max {
        out.extend_from_slice(b"Infinity");
        return out;
    }
    if be == 0 && c == 0 {
        out.extend_from_slice(b"0.0");
        return out;
    }
    let irregular = c == 0 && be > 1;
    let q = be.max(1) - f.bias;
    let mut dk = 0;
    if be != 0 {
        c |= 1 << f.bits
    } else if (c as u64) < f.tiny {
        c *= 10;
        dk = -1;
    }
    let mut k = (q * 315653 - if irregular { 131008 } else { 0 }) >> 20;
    let h = q + log2p10(-k) + 2;
    let m = pow10(-k);
    let (hi, lo) = (pair(&m, 4), pair(&m, 2));
    let glo = (hi << 62 | lo >> 2).wrapping_add(1);
    let g = ((hi >> 2) + (glo == 0) as u64, glo);
    let (odd, cb) = (c & 1, c << 2);
    let vb = rop(g, (cb << h) as u64);
    let lo = rop(g, ((cb - if irregular { 1 } else { 2 }) << h) as u64) + odd;
    let hi = rop(g, ((cb + 2) << h) as u64) - odd;
    let s = vb >> 2;
    let (u, w) = (s / 10 * 40, s / 10 * 40 + 40);
    let mut d = if s >= 100 && (lo <= u) != (w <= hi) {
        (if lo <= u { u } else { w }) >> 2
    } else {
        let (uin, win) = (lo <= s << 2, (s + 1) << 2 <= hi);
        let cmp = vb - (4 * s + 2);
        if if uin != win { uin } else { cmp < 0 || cmp == 0 && s & 1 == 0 } {
            s
        } else {
            s + 1
        }
    };
    k += dk;
    while d % 10 == 0 {
        d /= 10;
        k += 1;
    }
    let digits = integer(d);
    let n = digits.len() as i32;
    let e = k + n - 1;
    let zeros = |out: &mut Vec<u8>, n: i32| {
        for _ in 0..n {
            out.push(b'0')
        }
    };
    if !(-3..=6).contains(&e) {
        out.extend_from_slice(&digits[..1]);
        out.push(b'.');
        out.extend_from_slice(if n == 1 { b"0" } else { &digits[1..] });
        out.push(b'E');
        out.extend_from_slice(&integer(e as i64));
    } else if e < 0 {
        out.extend_from_slice(b"0.");
        zeros(&mut out, -e - 1);
        out.extend_from_slice(&digits);
    } else if k >= 0 {
        out.extend_from_slice(&digits);
        zeros(&mut out, k);
        out.extend_from_slice(b".0");
    } else {
        out.extend_from_slice(&digits[..e as usize + 1]);
        out.push(b'.');
        out.extend_from_slice(&digits[e as usize + 1..]);
    }
    out
}

pub fn integer(v: i64) -> Vec<u8> {
    let mut n = v.unsigned_abs();
    let mut digits = Vec::new();
    loop {
        digits.push(b'0' + (n % 10) as u8);
        n /= 10;
        if n == 0 {
            break;
        }
    }
    if v < 0 {
        digits.push(b'-')
    }
    digits.reverse();
    digits
}

/// The bits of a literal: digits, a point and an exponent, in decimal or after `0x`. Underscores and a
/// final `f` or `d` are skipped. The second result says whether a digit other than 0 was seen.
pub fn parse(s: &[u8], f: &Format) -> (u64, bool) {
    let inf = infinity(f);
    let hex = s.len() > 1 && s[1] | 32 == b'x';
    let (base, keep) = if hex { (16, 15) } else { (10, 18) };
    let (mut w, mut e, mut used, mut dot, mut more) = (0u64, 0i32, 0, false, false);
    let mut i = if hex { 2 } else { 0 };
    let from = i;
    while i < s.len() {
        let c = s[i];
        if c == b'.' {
            dot = true
        } else if c != b'_' {
            let Some(d) = (c as char).to_digit(base) else { break };
            e -= dot as i32;
            if used < keep {
                w = w * base as u64 + d as u64;
                used += (w != 0) as i32;
            } else {
                e += 1;
                more |= d != 0;
            }
        }
        i += 1;
    }
    let digits = &s[from..i];
    let mut x = 0i32;
    if i < s.len() && s[i] | 32 == if hex { b'p' } else { b'e' } {
        let neg = s.get(i + 1) == Some(&b'-');
        for c in &s[i + 1..] {
            if c.is_ascii_digit() {
                x = (x * 10 + (c - b'0') as i32).min(99_999_999)
            }
        }
        if neg {
            x = -x
        }
    }
    if w == 0 {
        return (0, false);
    }
    if hex {
        let z = w.leading_zeros() as i32;
        return (pack(w << z, more as u64, 63 - z + 4 * e + x, f, inf), true);
    }
    let r = round(w, e + x, f, inf);
    if !more || r == round(w + 1, e + x, f, inf) {
        return (r, true);
    }
    // More than 18 digits next to a rounding boundary: compare exactly with the middle between r and the next.
    let (be, mut c) = ((r >> f.bits) as i32, r & ((1 << f.bits) - 1));
    if be != 0 {
        c |= 1 << f.bits
    }
    let two = be.max(1) - f.bias - 1; // the middle is (2c + 1) * 2^two
    let mut left = Big::new(0);
    // No middle has more than 770 digits, so of the rest only counts whether something follows.
    let (mut fraction, mut rest) = (0, false);
    (used, dot) = (0, false);
    for c in digits {
        match c {
            b'.' => dot = true,
            b'_' => {}
            _ if used == 800 => {
                rest |= *c != b'0';
                fraction -= !dot as i32;
            }
            _ => {
                used += (used > 0 || *c != b'0') as i32;
                left.scale(10, (c - b'0') as u32);
                fraction += dot as i32;
            }
        }
    }
    let mut right = Big::new(2 * c + 1);
    let ten = x - fraction;
    for _ in 0..ten {
        left.scale(10, 0)
    }
    for _ in ten..0 {
        right.scale(10, 0)
    }
    if two >= 0 {
        right.shift(two as u32)
    } else {
        left.shift(-two as u32)
    }
    let up = match left.compare(&right) {
        core::cmp::Ordering::Greater => 1,
        core::cmp::Ordering::Equal => r & 1 | rest as u64,
        core::cmp::Ordering::Less => 0,
    };
    (r + up, true)
}

/// The nearest value to `w * 10^e`, ties to even; `w` has at most 18 digits, or is 10^18.
fn round(w: u64, e: i32, f: &Format, inf: u64) -> u64 {
    if e > 310 {
        return inf;
    }
    if e < -345 {
        return 0;
    }
    let z = w.leading_zeros() as i32;
    let a = w << z;
    let (m, shifted) = mul(&[0, 0, 0, 0, a as u32, (a >> 32) as u32], &pow10(e));
    pack(pair(&m, 4), pair(&m, 2), 64 - z + log2p10(e) - shifted, f, inf)
}

/// Rounds the mantissa `hi:mid`, top bit set, of a value in [2^top, 2^(top+1)).
fn pack(hi: u64, mid: u64, top: i32, f: &Format, inf: u64) -> u64 {
    let be = top.saturating_add(f.bias - f.bits as i32);
    if be >= f.max {
        return inf;
    }
    let drop = 63 - f.bits as i32 + if be < 1 { 1 - be } else { 0 };
    if drop > 64 {
        return 0;
    }
    let half = 1u64 << (drop - 1);
    let mut c = if drop == 64 { 0 } else { hi >> drop };
    let rest = hi & (half | (half - 1));
    let tie = rest == half && mid == 0 || rest == half - 1 && mid == u64::MAX;
    if if tie { c & 1 != 0 } else { rest >= half } {
        c += 1
    }
    c += if be < 1 { 0 } else { ((be - 1) as u64) << f.bits };
    c.min(inf)
}

/// A natural number, lowest limb first, without zero limbs at the top.
struct Big(Vec<u32>);
impl Big {
    fn new(v: u64) -> Big {
        let mut b = Big(alloc::vec![v as u32, (v >> 32) as u32]);
        b.trim();
        b
    }
    fn trim(&mut self) {
        while self.0.last() == Some(&0) {
            self.0.pop();
        }
    }
    fn scale(&mut self, by: u32, add: u32) {
        let mut carry = add as u64;
        for x in &mut self.0 {
            let t = *x as u64 * by as u64 + carry;
            *x = t as u32;
            carry = t >> 32;
        }
        if carry != 0 {
            self.0.push(carry as u32)
        }
    }
    fn shift(&mut self, n: u32) {
        if n % 32 != 0 {
            self.scale(1 << (n % 32), 0)
        }
        let zeros = (n / 32) as usize;
        if !self.0.is_empty() && zeros > 0 {
            let mut shifted = Vec::with_capacity(self.0.len() + zeros);
            for _ in 0..zeros {
                shifted.push(0)
            }
            shifted.extend_from_slice(&self.0);
            self.0 = shifted;
        }
    }
    fn compare(&self, o: &Big) -> core::cmp::Ordering {
        use core::cmp::Ordering::*;
        if self.0.len() != o.0.len() {
            return self.0.len().cmp(&o.0.len());
        }
        let mut i = self.0.len();
        while i > 0 {
            i -= 1;
            match self.0[i].cmp(&o.0[i]) {
                Equal => {}
                order => return order,
            }
        }
        Equal
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::format;

    struct Random(u64);
    impl Random {
        fn next(&mut self) -> u64 {
            self.0 ^= self.0 << 13;
            self.0 ^= self.0 >> 7;
            self.0 ^= self.0 << 17;
            self.0
        }
    }
    /// Rust reads numbers correctly rounded, as Java does.
    fn same(s: &str) {
        assert_eq!(parse(s.as_bytes(), &DOUBLE).0, s.parse::<f64>().unwrap().to_bits(), "{s}");
        assert_eq!(parse(s.as_bytes(), &FLOAT).0, s.parse::<f32>().unwrap().to_bits() as u64, "{s} as float");
    }
    #[test]
    fn reading() {
        let mut r = Random(88172645463325252);
        for i in 0..200_000 {
            same(&format!("{}e{}", r.next() >> (r.next() & 63), (r.next() % 700) as i32 - 360));
            same(&format!("{}.{}", r.next() % 1000, r.next() % 100_000));
            let v = f64::from_bits(r.next() >> 1);
            if i % 20 == 0 && v < 1e300 {
                // All digits of the middle between two doubles, and just beside it.
                let (a, b) = (v.to_bits(), v.to_bits() + 1);
                let mut s = format!("{:.1100}", f64::from_bits(a) / 2.0 + f64::from_bits(b) / 2.0);
                same(&s);
                s.push('1');
                same(&s);
            }
        }
    }
    #[test]
    fn printing() {
        let mut r = Random(88172645463325252);
        for _ in 0..300_000 {
            let v = f64::from_bits(r.next() >> 1);
            let g = f32::from_bits(r.next() as u32 >> 1);
            if v.is_finite() {
                let s = String::from_utf8(text(v.to_bits(), &DOUBLE)).unwrap();
                assert_eq!(s.parse::<f64>().unwrap(), v);
                // At an exact tie Java takes the even digit and Rust the higher one, so only lengths are compared.
                assert!(digits(&s).len() <= digits(&format!("{v:e}")).len().max(2), "{s}");
            }
            if g.is_finite() {
                let s = String::from_utf8(text(g.to_bits() as u64, &FLOAT)).unwrap();
                assert_eq!(s.parse::<f32>().unwrap(), g);
                assert!(digits(&s).len() <= digits(&format!("{g:e}")).len().max(2), "{s}");
            }
        }
        for (v, s) in [
            (1.0, "1.0"),
            (1e7, "1.0E7"),
            (0.001, "0.001"),
            (1e-4, "1.0E-4"),
            (123456.75, "123456.75"),
            (-0.0, "-0.0"),
            (f64::NAN, "NaN"),
            (f64::NEG_INFINITY, "-Infinity"),
            (4.9e-324, "4.9E-324"),
            (2e-323, "2.0E-323"),
        ] {
            assert_eq!(text(v.to_bits(), &DOUBLE), s.as_bytes());
        }
    }
    fn digits(s: &str) -> String {
        let d: String = s.split(['e', 'E']).next().unwrap().chars().filter(|c| c.is_ascii_digit()).collect();
        let d = d.trim_matches('0');
        String::from(d)
    }
}
