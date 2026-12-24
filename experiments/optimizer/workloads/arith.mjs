// Integer arithmetic students write: digit sums, parity, multiples.
// for (int i = 1; i <= n; i++) { int x = i; while (x > 0) { s += x % 10; x /= 10; } if (i % 2 == 0) s += i * 8; if (i % 16 == 0) s++; }
const c = (k) => `(i32.const ${k})`, x = '(local.get $x)', i = '(local.get $i)', s = '(local.get $s)';
// Java's int division: zero throws, MIN / -1 wraps, everything else is div_s
const div = (a, b) => `(block (result i32) (local.set $a ${a}) (local.set $b ${b}) (if (i32.eqz (local.get $b)) (then (throw $exc)))
   (if (result i32) (i32.eq (local.get $b) ${c(-1)}) (then (i32.sub ${c(0)} (local.get $a))) (else (i32.div_s (local.get $a) (local.get $b)))))`;
const rem = (a, b) => `(block (result i32) (local.set $a ${a}) (local.set $b ${b}) (if (i32.eqz (local.get $b)) (then (throw $exc))) (i32.rem_s (local.get $a) (local.get $b)))`;
const magic10 = (a) => `(i32.sub (i32.wrap_i64 (i64.shr_s (i64.mul (i64.extend_i32_s ${a}) (i64.const 1717986919)) (i64.const 34))) (i32.shr_s ${a} ${c(31)}))`;
const ops = {
  naive: { step: `(local.set $s (i32.add ${s} ${rem(x, c(10))})) (local.set $x ${div(x, c(10))})`, even: `(i32.eqz ${rem(i, c(2))})`, m8: `(i32.mul ${i} ${c(8)})`, m16: `(i32.eqz ${rem(i, c(16))})` },
  constant: { step: `(local.set $s (i32.add ${s} (i32.rem_s ${x} ${c(10)}))) (local.set $x (i32.div_s ${x} ${c(10)}))`, even: `(i32.eqz (i32.rem_s ${i} ${c(2)}))`, m8: `(i32.mul ${i} ${c(8)})`, m16: `(i32.eqz (i32.rem_s ${i} ${c(16)}))` },
  pow2: { step: `(local.set $s (i32.add ${s} (i32.rem_s ${x} ${c(10)}))) (local.set $x (i32.div_s ${x} ${c(10)}))`, even: `(i32.eqz (i32.and ${i} ${c(1)}))`, m8: `(i32.shl ${i} ${c(3)})`, m16: `(i32.eqz (i32.and ${i} ${c(15)}))` },
  magic: { step: `(local.set $s (i32.add ${s} (i32.sub ${x} (i32.mul ${magic10(x)} ${c(10)})))) (local.set $x ${magic10(x)})`, even: `(i32.eqz (i32.and ${i} ${c(1)}))`, m8: `(i32.shl ${i} ${c(3)})`, m16: `(i32.eqz (i32.and ${i} ${c(15)}))` },
  share: { step: `(local.set $s (i32.add ${s} (i32.sub ${x} (i32.mul (local.tee $a ${magic10(x)}) ${c(10)})))) (local.set $x (local.get $a))`, even: `(i32.eqz (i32.and ${i} ${c(1)}))`, m8: `(i32.shl ${i} ${c(3)})`, m16: `(i32.eqz (i32.and ${i} ${c(15)}))` },
  shareDiv: { step: `(local.set $s (i32.add ${s} (i32.sub ${x} (i32.mul (local.tee $a (i32.div_s ${x} ${c(10)})) ${c(10)})))) (local.set $x (local.get $a))`, even: `(i32.eqz (i32.and ${i} ${c(1)}))`, m8: `(i32.shl ${i} ${c(3)})`, m16: `(i32.eqz (i32.and ${i} ${c(15)}))` },
};
export const constantOps = ops.constant;
export const arithmeticModule = (o) => `(module (tag $exc)
(func (export "run") (param $n i32) (result i32) (local $i i32) (local $x i32) (local $s i32) (local $a i32) (local $b i32)
  (local.set $i ${c(1)})
  (block $e (loop $l (br_if $e (i32.gt_s ${i} (local.get $n)))
    (local.set $x ${i})
    (block $e2 (loop $l2 (br_if $e2 (i32.le_s ${x} ${c(0)})) ${o.step} (br $l2)))
    (if ${o.even} (then (local.set $s (i32.add ${s} ${o.m8}))))
    (if ${o.m16} (then (local.set $s (i32.add ${s} ${c(1)}))))
    (local.set $i (i32.add ${i} ${c(1)})) (br $l)))
  ${s}))`;
const prog = (k) => () => arithmeticModule(ops[k]);
export default {
  name: 'arith', arg: 3000, java: 'digit sums, i % 2, i * 8 for i up to 3000',
  variants: { naive: prog('naive'), 'constant divisor: no checks': prog('constant'), '+powers of two': prog('pow2'), '+divide by multiply': prog('magic'), '+x/10 and x%10 share (multiply)': prog('share'), 'x/10 and x%10 share (div_s)': prog('shareDiv') },
};
