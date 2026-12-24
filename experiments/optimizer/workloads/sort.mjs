// Integer[] a = ...; Arrays.sort(a, (x, y) -> x - y);     1000 elements, stable merge sort with insertion sort below 16
import { head, integer, castTo, nullCheck, boundsCheck, icall } from './prelude.mjs';
const G = (v) => `(local.get $${v})`, c = (k) => `(i32.const ${k})`;
const types = `
 (type $IT_Cmp (struct (field $compare (ref $fOOO_i))))
 (type $Lambda (sub final $Object (struct (field $vt (ref $VT)))))`;
const lambda = (nc) => `
(func $body (param $x (ref null $Integer)) (param $y (ref null $Integer)) (result i32)
  ${nc ? `(i32.sub (struct.get $Integer $v ${G('x')}) (struct.get $Integer $v ${G('y')}))` : `(i32.sub (call $Integer.intValue ${G('x')}) (call $Integer.intValue ${G('y')}))`})
(func $compare (type $fOOO_i) (param $t (ref $Object)) (param $x (ref null $Object)) (param $y (ref null $Object)) (result i32) (local $q (ref null $Object))
  (call $body ${castTo('Integer', G('x'), '$q')} ${castTo('Integer', G('y'), '$q')}))
(global $L.vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc) (struct.new $IT_Cmp (ref.func $compare)) (ref.null none)))`;
const get = (a, i, nc) => `${nc ? '' : `${boundsCheck(G(a), i)}`}`;
const sorter = (cmp, nc) => `
(func $sort (param $a (ref null $objs)) (param $b (ref null $objs)) (param $lo i32) (param $hi i32) (param $c (ref null $Object)) (local $i i32) (local $j i32) (local $m i32) (local $k i32) (local $x (ref null $Object)) (local $y (ref null $Object))
  (if (i32.le_s (i32.sub ${G('hi')} ${G('lo')}) ${c(16)}) (then
    (local.set $i (i32.add ${G('lo')} ${c(1)}))
    (block $e (loop $l (br_if $e (i32.ge_s ${G('i')} ${G('hi')}))
      ${get('a', G('i'), nc)} (local.set $x (array.get $objs ${G('a')} ${G('i')}))
      (local.set $j ${G('i')})
      (block $f (loop $w (br_if $f (i32.le_s ${G('j')} ${G('lo')}))
        (local.set $m (i32.sub ${G('j')} ${c(1)})) ${get('a', G('m'), nc)} (local.set $y (array.get $objs ${G('a')} ${G('m')}))
        (br_if $f (i32.le_s ${cmp('y', 'x')} ${c(0)}))
        ${get('a', G('j'), nc)} (array.set $objs ${G('a')} ${G('j')} ${G('y')}) (local.set $j ${G('m')}) (br $w)))
      ${get('a', G('j'), nc)} (array.set $objs ${G('a')} ${G('j')} ${G('x')})
      (local.set $i (i32.add ${G('i')} ${c(1)})) (br $l)))
    (return)))
  (local.set $m (i32.shr_u (i32.add ${G('lo')} ${G('hi')}) ${c(1)}))
  (call $sort ${G('a')} ${G('b')} ${G('lo')} ${G('m')} ${G('c')})
  (call $sort ${G('a')} ${G('b')} ${G('m')} ${G('hi')} ${G('c')})
  (array.copy $objs $objs ${G('b')} ${c(0)} ${G('a')} ${G('lo')} (i32.sub ${G('m')} ${G('lo')}))
  (local.set $i ${c(0)}) (local.set $j ${G('m')}) (local.set $k ${G('lo')}) (local.set $m (i32.sub ${G('m')} ${G('lo')}))
  (block $e (loop $l (br_if $e (i32.ge_s ${G('i')} ${G('m')})) (br_if $e (i32.ge_s ${G('j')} ${G('hi')}))
    ${get('b', G('i'), nc)} (local.set $x (array.get $objs ${G('b')} ${G('i')}))
    ${get('a', G('j'), nc)} (local.set $y (array.get $objs ${G('a')} ${G('j')}))
    ${get('a', G('k'), nc)}
    (if (i32.le_s ${cmp('x', 'y')} ${c(0)})
      (then (array.set $objs ${G('a')} ${G('k')} ${G('x')}) (local.set $i (i32.add ${G('i')} ${c(1)})))
      (else (array.set $objs ${G('a')} ${G('k')} ${G('y')}) (local.set $j (i32.add ${G('j')} ${c(1)}))))
    (local.set $k (i32.add ${G('k')} ${c(1)})) (br $l)))
  (array.copy $objs $objs ${G('a')} ${G('k')} ${G('b')} ${G('i')} (i32.sub ${G('m')} ${G('i')})))`;
const cmps = {
  naive: (x, y) => `(block (result i32) ${nullCheck(G('c'))} ${icall('s0', 'IT_Cmp', 'compare', 'fOOO_i', '$c', `${G(x)} ${G(y)}`)})`,
  // read the function once per compare from a receiver known to be non-null and of one class
  devirt: (x, y) => `(call $body (ref.cast (ref null $Integer) ${G(x)}) (ref.cast (ref null $Integer) ${G(y)}))`,
  inline: (x, y) => `(i32.sub (struct.get $Integer $v (ref.cast (ref null $Integer) ${G(x)})) (struct.get $Integer $v (ref.cast (ref null $Integer) ${G(y)})))`,
};
const prog = (k, nc) => () => head(types) + integer + lambda(nc) + sorter(cmps[k], nc) + `
(func (export "run") (param $n i32) (result i32) (local $a (ref $objs)) (local $i i32) (local $q i32) (local $s i32)
  (local.set $a (array.new_default $objs ${G('n')})) (local.set $q ${c(7)})
  (block $e (loop $l (br_if $e (i32.ge_s ${G('i')} ${G('n')}))
    (local.set $q (i32.add (i32.mul ${G('q')} ${c(1103515245)}) ${c(12345)}))
    (array.set $objs ${G('a')} ${G('i')} (call $Integer.valueOf (i32.rem_u (i32.shr_u ${G('q')} ${c(8)}) ${c(100000)})))
    (local.set $i (i32.add ${G('i')} ${c(1)})) (br $l)))
  (call $sort ${G('a')} (array.new_default $objs (i32.add (i32.shr_u ${G('n')} ${c(1)}) ${c(1)})) ${c(0)} ${G('n')} (struct.new $Lambda (global.get $L.vt)))
  (local.set $i ${c(0)})
  (block $e (loop $l (br_if $e (i32.ge_s ${G('i')} ${G('n')}))
    (local.set $s (i32.add (i32.mul ${G('s')} ${c(31)}) (struct.get $Integer $v (ref.cast (ref null $Integer) (array.get $objs ${G('a')} ${G('i')})))))
    (local.set $i (i32.add ${G('i')} ${c(1)})) (br $l)))
  ${G('s')})
(start $Integer.init))`;
export default {
  name: 'sort', arg: 1000, java: 'Arrays.sort(Integer[1000], (x, y) -> x - y)',
  variants: { naive: prog('naive', 0), 'checks only': prog('naive', 1), 'sort specialized for the lambda': prog('devirt', 0), '+inline lambda': prog('inline', 0), '+checks': prog('inline', 1) },
};
