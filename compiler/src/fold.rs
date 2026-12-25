//! The basic types, the conversions between them, and arithmetic on constants.
use crate::literal::{Value, Values, push_utf8};
use crate::num;
use crate::tok::*;
use alloc::vec::Vec;

/// A type is a number: a place in the checker's table of types. The basic types come first. The numeric ones
/// are ordered so that a wider type is never smaller.
pub type Ty = u32;
/// The type of something wrong that has been reported; it fits everywhere.
pub const ERR: Ty = 0;
pub const T_BYTE: Ty = 1;
pub const T_SHORT: Ty = 2;
pub const T_CHAR: Ty = 3;
pub const T_INT: Ty = 4;
pub const T_LONG: Ty = 5;
pub const T_FLOAT: Ty = 6;
pub const T_DOUBLE: Ty = 7;
pub const T_BOOL: Ty = 8;
pub const T_VOID: Ty = 9;
/// From here on, every type is one of references.
pub const T_NULL: Ty = 10;
/// The first two classes of the library.
pub const T_OBJECT: Ty = 11;
pub const T_STRING: Ty = 12;
/// The boxes come next, in the order of the basic types.
const BEFORE_BOXES: Ty = T_STRING;
/// A type that Java can work out but not name, such as that of `b ? 1 : "x"`. It is not in the table.
pub const T_MIXED: Ty = u32::MAX;

pub fn numeric(t: Ty) -> bool {
    (T_BYTE..=T_DOUBLE).contains(&t)
}
pub fn integral(t: Ty) -> bool {
    (T_BYTE..=T_LONG).contains(&t)
}
pub fn primitive(t: Ty) -> bool {
    (T_BYTE..=T_BOOL).contains(&t)
}
/// The class of the box for a basic type; every other type stays as it is.
pub fn boxed(t: Ty) -> Ty {
    if primitive(t) { t + BEFORE_BOXES } else { t }
}
/// The basic type in a box; every other type stays as it is.
pub fn unboxed(t: Ty) -> Ty {
    if is_box(t) { t - BEFORE_BOXES } else { t }
}
pub fn is_box(t: Ty) -> bool {
    t > BEFORE_BOXES && t <= BEFORE_BOXES + T_BOOL
}
/// Unary numeric promotion.
pub fn promote(t: Ty) -> Ty {
    if t < T_INT { T_INT } else { t }
}
/// Is `a` the same as `b`, or a number that is widened to it without a cast?
pub fn widens(a: Ty, b: Ty) -> bool {
    a == b || numeric(a) && numeric(b) && a < b && b != T_CHAR
}
/// Does an `int` constant fit into a narrower type without a cast?
pub fn fits(v: i32, t: Ty) -> bool {
    match t {
        T_BYTE => v == v as i8 as i32,
        T_SHORT => v == v as i16 as i32,
        T_CHAR => v == v as u16 as i32,
        _ => t == T_INT,
    }
}

/// The type an operator works on and the type it gives, or `None` if it does not accept these operands.
/// Shifts work on the promoted type of the left operand. Two objects are only compared as objects.
pub fn operator(op: u8, a: Ty, b: Ty) -> Option<(Ty, Ty)> {
    if matches!(op, EQ | NE) && !primitive(a) && !primitive(b) {
        return if a != T_VOID && b != T_VOID { Some((T_OBJECT, T_BOOL)) } else { None };
    }
    let (a, b) = (unboxed(a), unboxed(b));
    let both = promote(a).max(promote(b));
    match op {
        PLUS | MINUS | STAR | SLASH | PERCENT if numeric(a) && numeric(b) => Some((both, both)),
        PLUS if (a == T_STRING || b == T_STRING) && a != T_VOID && b != T_VOID => Some((T_STRING, T_STRING)),
        SHL | SHR | USHR if integral(a) && integral(b) => Some((promote(a), promote(a))),
        AMP | BAR | CARET if integral(a) && integral(b) => Some((both, both)),
        AMP | BAR | CARET | ANDAND | OROR if a == T_BOOL && b == T_BOOL => Some((T_BOOL, T_BOOL)),
        LT | GT | LE | GE if numeric(a) && numeric(b) => Some((both, T_BOOL)),
        EQ | NE if numeric(a) && numeric(b) => Some((both, T_BOOL)),
        EQ | NE if a == T_BOOL && b == T_BOOL => Some((T_BOOL, T_BOOL)),
        _ => None,
    }
}

pub fn convert(v: Value, to: Ty) -> Value {
    use Value::*;
    let small = |i: i32| match to {
        T_BYTE => Int(i as i8 as i32),
        T_SHORT => Int(i as i16 as i32),
        T_CHAR => Int(i as u16 as i32),
        _ => Int(i),
    };
    match (v, to) {
        (Str(_), _) | (_, T_BOOL) => v,
        (Int(i), T_LONG) => Long(i as i64),
        (Int(i), T_FLOAT) => Float(i as f32),
        (Int(i), T_DOUBLE) => Double(i as f64),
        (Int(i), _) => small(i),
        (Long(_), T_LONG) => v,
        (Long(i), T_FLOAT) => Float(i as f32),
        (Long(i), T_DOUBLE) => Double(i as f64),
        (Long(i), _) => small(i as i32),
        (Float(f), T_LONG) => Long(f as i64),
        (Float(_), T_FLOAT) => v,
        (Float(f), T_DOUBLE) => Double(f as f64),
        (Float(f), _) => small(f as i32),
        (Double(d), T_LONG) => Long(d as i64),
        (Double(d), T_FLOAT) => Float(d as f32),
        (Double(_), T_DOUBLE) => v,
        (Double(d), _) => small(d as i32),
    }
}

pub fn unary(op: u8, v: Value) -> Value {
    use Value::*;
    match (op, v) {
        (MINUS, Int(i)) => Int(i.wrapping_neg()),
        (MINUS, Long(i)) => Long(i.wrapping_neg()),
        (MINUS, Float(f)) => Float(-f),
        (MINUS, Double(d)) => Double(-d),
        (TILDE, Int(i)) => Int(!i),
        (TILDE, Long(i)) => Long(!i),
        (BANG, Int(i)) => Int(i ^ 1),
        _ => v,
    }
}

/// Both operands have the type the operator works on, except that the right one of a shift has its own.
/// `None` for a division by zero, which happens when the program runs.
pub fn binary(op: u8, a: Value, b: Value) -> Option<Value> {
    use Value::*;
    macro_rules! compare {
        ($a:expr, $b:expr) => {
            match op {
                LT => $a < $b,
                GT => $a > $b,
                LE => $a <= $b,
                GE => $a >= $b,
                EQ => $a == $b,
                NE => $a != $b,
                _ => return None,
            }
        };
    }
    macro_rules! whole {
        ($a:expr, $b:expr, $v:ident) => {
            match op {
                PLUS => $v($a.wrapping_add($b)),
                MINUS => $v($a.wrapping_sub($b)),
                STAR => $v($a.wrapping_mul($b)),
                SLASH if $b != 0 => $v($a.wrapping_div($b)),
                PERCENT if $b != 0 => $v($a.wrapping_rem($b)),
                AMP | ANDAND => $v($a & $b),
                BAR | OROR => $v($a | $b),
                CARET => $v($a ^ $b),
                _ => Int(compare!($a, $b) as i32),
            }
        };
    }
    macro_rules! float {
        ($a:expr, $b:expr, $v:ident) => {
            match op {
                PLUS => $v($a + $b),
                MINUS => $v($a - $b),
                STAR => $v($a * $b),
                SLASH => $v($a / $b),
                PERCENT => $v(remainder($a as f64, $b as f64) as _),
                _ => Int(compare!($a, $b) as i32),
            }
        };
    }
    if matches!(op, SHL | SHR | USHR) {
        // `javac` does not treat `long >>> long` as a constant expression.
        if op == USHR && matches!((a, b), (Long(_), Long(_))) {
            return None;
        }
        let n = match b {
            Int(n) => n as u32,
            Long(n) => n as u32,
            _ => return None,
        };
        return Some(match (op, a) {
            (SHL, Int(i)) => Int(i.wrapping_shl(n)),
            (SHR, Int(i)) => Int(i.wrapping_shr(n)),
            (_, Int(i)) => Int((i as u32).wrapping_shr(n) as i32),
            (SHL, Long(i)) => Long(i.wrapping_shl(n)),
            (SHR, Long(i)) => Long(i.wrapping_shr(n)),
            (_, Long(i)) => Long((i as u64).wrapping_shr(n) as i64),
            _ => return None,
        });
    }
    Some(match (a, b) {
        (Int(a), Int(b)) => whole!(a, b, Int),
        (Long(a), Long(b)) => whole!(a, b, Long),
        (Float(a), Float(b)) => float!(a, b, Float),
        (Double(a), Double(b)) => float!(a, b, Double),
        _ => return None,
    })
}

/// `a % b`. Rust's own needs 3 KB. For two `float` values the result is a `float` too.
fn remainder(a: f64, b: f64) -> f64 {
    let (mut x, mut y) = (a.abs(), b.abs());
    if !(x < f64::INFINITY && y > 0.0) {
        return f64::NAN;
    }
    if y == f64::INFINITY {
        return a;
    }
    // Subtracts `y` times powers of two, the largest first. Each step is exact.
    while y <= x / 2.0 {
        y *= 2.0
    }
    while y >= b.abs() {
        if x >= y {
            x -= y
        }
        y /= 2.0
    }
    x.copysign(a)
}
/// Appends the text of a constant, as `+` with a string does.
pub fn text(v: Value, t: Ty, values: &Values, out: &mut Vec<u8>) {
    match v {
        Value::Int(i) if t == T_BOOL => out.extend_from_slice(if i != 0 { b"true" } else { b"false" }),
        Value::Int(i) if t == T_CHAR => push_utf8(i as u32, out),
        Value::Int(i) => out.extend(num::integer(i as i64)),
        Value::Long(i) => out.extend(num::integer(i)),
        Value::Float(f) => out.extend(num::text(f.to_bits() as u64, &num::FLOAT)),
        Value::Double(d) => out.extend(num::text(d.to_bits(), &num::DOUBLE)),
        Value::Str(s) => out.extend_from_slice(&values.strings[s as usize]),
    }
}

/// Two halves of one character that met in the middle of a joined string become that character.
pub fn join(mut a: Vec<u8>, b: &[u8]) -> Vec<u8> {
    let n = a.len();
    if let ([.., 0xed, h @ 0xa0..0xb0, i], [0xed, l @ 0xb0..0xc0, j, rest @ ..]) = (&a[..], b) {
        let high = (*h as u32 & 15) << 6 | *i as u32 & 63;
        let low = (*l as u32 & 15) << 6 | *j as u32 & 63;
        a.truncate(n - 3);
        push_utf8(0x10000 + (high << 10 | low), &mut a);
        a.extend_from_slice(rest);
    } else {
        a.extend_from_slice(b)
    }
    a
}

#[cfg(test)]
mod tests {
    #[test]
    fn rests() {
        let same = |a: f64, b: f64| {
            let (x, y) = (super::remainder(a, b), a % b);
            assert!(x.to_bits() == y.to_bits() || x.is_nan() && y.is_nan(), "{a} % {b}")
        };
        let some = [0.0, -0.0, 1.0, -7.5, 0.1, 3.0, f64::MAX, f64::MIN_POSITIVE, 5e-324, 1.5e-323, f64::INFINITY, f64::NAN];
        for a in some {
            some.iter().for_each(|b| same(a, *b))
        }
        let mut r = 88172645463325252u64;
        for _ in 0..200_000 {
            let mut next = || {
                r ^= r << 13;
                r ^= r >> 7;
                r ^= r << 17;
                r
            };
            let (a, b) = (f64::from_bits(next()), f64::from_bits(next()));
            same(a, b);
            // Close together, where the rest is not always `a`.
            same(a, a / (next() % 1000) as f64);
            let (x, y) = (f32::from_bits(next() as u32), f32::from_bits(next() as u32));
            let (rest, right) = (super::remainder(x as f64, y as f64) as f32, x % y);
            assert!(rest.to_bits() == right.to_bits() || rest.is_nan() && right.is_nan(), "{x} % {y}");
        }
    }
}
