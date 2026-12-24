// List<Integer> a = new ArrayList<>();
// for (int i = 0; i < n; i++) a.add(i * 7 % 1000);
// int s = 0; for (int x : a) s += x;
import { head, integer, castTo, nullCheck, boundsCheck, icall } from './prelude.mjs';

const types = `
 (type $AL (sub final $Object (struct (field $vt (ref $VT)) (field $e (mut (ref null $objs))) (field $n (mut i32)) (field $mod (mut i32)))))
 (type $Itr (sub final $Object (struct (field $vt (ref $VT)) (field $l (ref null $AL)) (field $cur (mut i32)) (field $last (mut i32)) (field $exp (mut i32)))))
 (type $IAL (sub final $Object (struct (field $vt (ref $VT)) (field $e (mut (ref null $ints))) (field $n (mut i32)) (field $mod (mut i32)))))
 (type $IT_List (struct (field $add (ref $fOO_i)) (field $iterator (ref $fO_O))))
 (type $IT_Iter (struct (field $hasNext (ref $fO_i)) (field $next (ref $fO_O))))`;

// o.d: devirtualized (typed receiver, direct call); o.nc: checks proven away
const lib = (o) => {
  const C = (s) => (o.nc ? '' : s);
  const self = (T, sig) => o.d
    ? { p: `(param $t (ref $${T}))`, l: '', c: '' }
    : { p: `(param $o (ref $Object))`, l: `(local $t (ref $${T}))`, c: `(local.set $t (ref.cast (ref $${T}) (local.get $o)))` };
  const al = self('AL'), it = self('Itr');
  return `
(func $AL.grow (param $t (ref $AL)) (local $b (ref $objs)) (local $n i32)
  (local.set $n (struct.get $AL $n (local.get $t)))
  (local.set $b (array.new_default $objs (select (i32.const 10) (i32.add (local.get $n) (i32.shr_s (local.get $n) (i32.const 1))) (i32.eqz (local.get $n)))))
  (array.copy $objs $objs (local.get $b) (i32.const 0) (struct.get $AL $e (local.get $t)) (i32.const 0) (local.get $n))
  (struct.set $AL $e (local.get $t) (local.get $b)))
(func $AL.add ${o.d ? '' : '(type $fOO_i)'} ${al.p} (param $x (ref null $Object)) (result i32) ${al.l} (local $a (ref null $objs)) (local $n i32)
  ${al.c}
  (struct.set $AL $mod (local.get $t) (i32.add (struct.get $AL $mod (local.get $t)) (i32.const 1)))
  (local.set $n (struct.get $AL $n (local.get $t)))
  (local.set $a (struct.get $AL $e (local.get $t)))
  ${C(nullCheck('(local.get $a)'))}
  (if (i32.eq (local.get $n) (array.len (local.get $a))) (then (call $AL.grow (local.get $t)) (local.set $a (struct.get $AL $e (local.get $t)))))
  ${C(boundsCheck('(local.get $a)', '(local.get $n)'))}
  (array.set $objs (local.get $a) (local.get $n) (local.get $x))
  (struct.set $AL $n (local.get $t) (i32.add (local.get $n) (i32.const 1)))
  (i32.const 1))
(func $AL.iterator ${o.d ? '' : '(type $fO_O)'} ${al.p} (result (ref null ${o.d ? '$Itr' : '$Object'})) ${al.l}
  ${al.c}
  (struct.new $Itr (global.get $Itr.vt) (local.get $t) (i32.const 0) (i32.const -1) (struct.get $AL $mod (local.get $t))))
(func $Itr.hasNext ${o.d ? '' : '(type $fO_i)'} ${it.p} (result i32) ${it.l}
  ${it.c}
  (i32.ne (struct.get $Itr $cur (local.get $t)) (struct.get $AL $n (struct.get $Itr $l (local.get $t)))))
(func $Itr.next ${o.d ? '' : '(type $fO_O)'} ${it.p} (result (ref null $Object)) ${it.l} (local $l (ref null $AL)) (local $a (ref null $objs)) (local $i i32)
  ${it.c}
  (local.set $l (struct.get $Itr $l (local.get $t)))
  ${C(nullCheck('(local.get $l)'))}
  (if (i32.ne (struct.get $AL $mod (local.get $l)) (struct.get $Itr $exp (local.get $t))) (then (call $cme)))
  (local.set $i (struct.get $Itr $cur (local.get $t)))
  (if (i32.ge_s (local.get $i) (struct.get $AL $n (local.get $l))) (then (call $cme)))
  (local.set $a (struct.get $AL $e (local.get $l)))
  ${C(nullCheck('(local.get $a)'))}
  ${C(boundsCheck('(local.get $a)', '(local.get $i)'))}
  (struct.set $Itr $cur (local.get $t) (i32.add (local.get $i) (i32.const 1)))
  (struct.set $Itr $last (local.get $t) (local.get $i))
  (array.get $objs (local.get $a) (local.get $i)))
(global $AL.vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc)
   ${o.d ? '(ref.null none)' : '(struct.new $IT_List (ref.func $AL.add) (ref.func $AL.iterator))'} (ref.null none)))
(global $Itr.vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc)
   ${o.d ? '(ref.null none)' : '(struct.new $IT_Iter (ref.func $Itr.hasNext) (ref.func $Itr.next))'} (ref.null none)))
(func $AL.new (result (ref $AL)) (struct.new $AL (global.get $AL.vt) (array.new_default $objs (i32.const 0)) (i32.const 0) (i32.const 0)))
(start $Integer.init)`;
};

const val = '(i32.rem_s (i32.mul (local.get $i) (i32.const 7)) (i32.const 1000))';
const fillLoop = (body) => `(local.set $i (i32.const 0))
  (block $x (loop $l (br_if $x (i32.ge_s (local.get $i) (local.get $n))) ${body}
    (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l)))`;

const naive = () => head(types) + integer + lib({}) + `
(func (export "run") (param $n i32) (result i32) (local $a (ref null $Object)) (local $it (ref null $Object)) (local $i i32) (local $s i32) (local $x i32) (local $t (ref null $Object))
  (local.set $a (call $AL.new))
  ${fillLoop(`${nullCheck('(local.get $a)')} (drop ${icall('s0', 'IT_List', 'add', 'fOO_i', '$a', `(call $Integer.valueOf ${val})`)})`)}
  ${nullCheck('(local.get $a)')}
  (local.set $it ${icall('s0', 'IT_List', 'iterator', 'fO_O', '$a')})
  (block $x (loop $l
    ${nullCheck('(local.get $it)')}
    (br_if $x (i32.eqz ${icall('s0', 'IT_Iter', 'hasNext', 'fO_i', '$it')}))
    ${nullCheck('(local.get $it)')}
    (local.set $x (call $Integer.intValue ${castTo('Integer', icall('s0', 'IT_Iter', 'next', 'fO_O', '$it'), '$t')}))
    (local.set $s (i32.add (local.get $s) (local.get $x)))
    (br $l)))
  (local.get $s)))`;

const devirt = (nc) => head(types) + integer + lib({ d: 1, nc }) + `
(func (export "run") (param $n i32) (result i32) (local $a (ref null $AL)) (local $it (ref null $Itr)) (local $i i32) (local $s i32) (local $x i32) (local $t (ref null $Object))
  (local.set $a (call $AL.new))
  ${fillLoop(`${nc ? '' : nullCheck('(local.get $a)')} (drop (call $AL.add (ref.as_non_null (local.get $a)) (call $Integer.valueOf ${val})))`)}
  ${nc ? '' : nullCheck('(local.get $a)')}
  (local.set $it (call $AL.iterator (ref.as_non_null (local.get $a))))
  (block $x (loop $l
    ${nc ? '' : nullCheck('(local.get $it)')}
    (br_if $x (i32.eqz (call $Itr.hasNext (ref.as_non_null (local.get $it)))))
    ${nc ? '' : nullCheck('(local.get $it)')}
    (local.set $x (call $Integer.intValue ${nc ? '(ref.cast (ref null $Integer) (call $Itr.next (ref.as_non_null (local.get $it))))' : castTo('Integer', '(call $Itr.next (ref.as_non_null (local.get $it)))', '$t')}))
    (local.set $s (i32.add (local.get $s) (local.get $x)))
    (br $l)))
  (local.get $s)))`;

// Everything small inlined into run. ea: the iterator lives in locals.
const inlined = ({ ea, nc }) => {
  const C = (s) => (nc ? '' : s);
  const I = ea
    ? { decl: '(local $cur i32) (local $exp i32)', init: '(local.set $cur (i32.const 0)) (local.set $exp (struct.get $AL $mod (local.get $a)))',
        cur: '(local.get $cur)', exp: '(local.get $exp)', l: '(local.get $a)', set: '(local.set $cur (i32.add (local.get $k) (i32.const 1)))' }
    : { decl: '(local $it (ref null $Itr))', init: '(local.set $it (struct.new $Itr (global.get $Itr.vt) (local.get $a) (i32.const 0) (i32.const -1) (struct.get $AL $mod (local.get $a))))',
        cur: '(struct.get $Itr $cur (local.get $it))', exp: '(struct.get $Itr $exp (local.get $it))', l: '(struct.get $Itr $l (local.get $it))',
        set: '(struct.set $Itr $cur (local.get $it) (i32.add (local.get $k) (i32.const 1))) (struct.set $Itr $last (local.get $it) (local.get $k))' };
  return head(types) + integer + lib({ d: 1, nc }) + `
(func (export "run") (param $n i32) (result i32) (local $a (ref null $AL)) (local $e (ref null $objs)) (local $l2 (ref null $AL)) (local $i i32) (local $k i32) (local $s i32) (local $v i32) (local $t (ref null $Object)) (local $b (ref null $Integer)) ${I.decl}
  (local.set $a (call $AL.new))
  ${fillLoop(`
    (local.set $v ${val})
    (local.set $t (if (result (ref null $Object)) (i32.lt_u (i32.add (local.get $v) (i32.const 128)) (i32.const 256))
      (then (array.get $objs (global.get $Integer.cache) (i32.add (local.get $v) (i32.const 128))))
      (else (struct.new $Integer (global.get $Integer.vt) (local.get $v)))))
    ${C(nullCheck('(local.get $a)'))}
    (struct.set $AL $mod (local.get $a) (i32.add (struct.get $AL $mod (local.get $a)) (i32.const 1)))
    (local.set $k (struct.get $AL $n (local.get $a)))
    (local.set $e (struct.get $AL $e (local.get $a)))
    ${C(nullCheck('(local.get $e)'))}
    (if (i32.eq (local.get $k) (array.len (local.get $e))) (then (call $AL.grow (ref.as_non_null (local.get $a))) (local.set $e (struct.get $AL $e (local.get $a)))))
    ${C(boundsCheck('(local.get $e)', '(local.get $k)'))}
    (array.set $objs (local.get $e) (local.get $k) (local.get $t))
    (struct.set $AL $n (local.get $a) (i32.add (local.get $k) (i32.const 1)))`)}
  ${C(nullCheck('(local.get $a)'))}
  ${I.init}
  (block $x (loop $l
    (br_if $x (i32.eq ${I.cur} (struct.get $AL $n ${I.l})))
    (local.set $l2 ${I.l})
    ${C(nullCheck('(local.get $l2)'))}
    (if (i32.ne (struct.get $AL $mod (local.get $l2)) ${I.exp}) (then (call $cme)))
    (local.set $k ${I.cur})
    ${C(`(if (i32.ge_s (local.get $k) (struct.get $AL $n (local.get $l2))) (then (call $cme)))`)}
    (local.set $e (struct.get $AL $e (local.get $l2)))
    ${C(nullCheck('(local.get $e)'))}
    ${C(boundsCheck('(local.get $e)', '(local.get $k)'))}
    ${I.set}
    (local.set $b ${nc ? '(ref.cast (ref null $Integer) (array.get $objs (local.get $e) (local.get $k)))' : castTo('Integer', '(array.get $objs (local.get $e) (local.get $k))', '$t')})
    ${C(nullCheck('(local.get $b)'))}
    (local.set $s (i32.add (local.get $s) (struct.get $Integer $v (local.get $b))))
    (br $l)))
  (local.get $s)))`;
};

// The list of Integer became a list of int (whole-program proof that no
// element is null, compared by identity, or seen as Object).
const unboxed = () => head(types) + integer + lib({ d: 1, nc: 1 }) + `
(func $IAL.grow (param $t (ref $IAL)) (local $b (ref $ints)) (local $n i32)
  (local.set $n (struct.get $IAL $n (local.get $t)))
  (local.set $b (array.new_default $ints (select (i32.const 10) (i32.add (local.get $n) (i32.shr_s (local.get $n) (i32.const 1))) (i32.eqz (local.get $n)))))
  (array.copy $ints $ints (local.get $b) (i32.const 0) (struct.get $IAL $e (local.get $t)) (i32.const 0) (local.get $n))
  (struct.set $IAL $e (local.get $t) (local.get $b)))
(func (export "run") (param $n i32) (result i32) (local $a (ref $IAL)) (local $e (ref null $ints)) (local $i i32) (local $k i32) (local $s i32) (local $v i32) (local $exp i32)
  (local.set $a (struct.new $IAL (global.get $AL.vt) (array.new_default $ints (i32.const 0)) (i32.const 0) (i32.const 0)))
  ${fillLoop(`
    (local.set $v ${val})
    (struct.set $IAL $mod (local.get $a) (i32.add (struct.get $IAL $mod (local.get $a)) (i32.const 1)))
    (local.set $k (struct.get $IAL $n (local.get $a)))
    (local.set $e (struct.get $IAL $e (local.get $a)))
    (if (i32.eq (local.get $k) (array.len (local.get $e))) (then (call $IAL.grow (local.get $a)) (local.set $e (struct.get $IAL $e (local.get $a)))))
    (array.set $ints (local.get $e) (local.get $k) (local.get $v))
    (struct.set $IAL $n (local.get $a) (i32.add (local.get $k) (i32.const 1)))`)}
  (local.set $k (i32.const 0)) (local.set $exp (struct.get $IAL $mod (local.get $a)))
  (block $x (loop $l
    (br_if $x (i32.eq (local.get $k) (struct.get $IAL $n (local.get $a))))
    (if (i32.ne (struct.get $IAL $mod (local.get $a)) (local.get $exp)) (then (call $cme)))
    (local.set $s (i32.add (local.get $s) (array.get $ints (struct.get $IAL $e (local.get $a)) (local.get $k))))
    (local.set $k (i32.add (local.get $k) (i32.const 1)))
    (br $l)))
  (local.get $s)))`;

export default {
  name: 'list', arg: 2000, java: 'ArrayList<Integer> fill and for-each sum',
  variants: {
    naive, 'devirt': () => devirt(0), '+inline': () => inlined({}), '+escape': () => inlined({ ea: 1 }),
    '+checks': () => inlined({ ea: 1, nc: 1 }), '+unbox': unboxed, 'devirt+checks': () => devirt(1),
  },
};
