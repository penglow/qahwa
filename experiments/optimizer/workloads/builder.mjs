// StringBuilder sb = new StringBuilder();
// for (int i = 0; i < n; i++) sb.append("item ").append(i * 37).append(',');
// return sb.toString().hashCode();
import { head, nullCheck, boundsCheck } from './prelude.mjs';
const G = (v) => `(local.get $${v})`, c = (k) => `(i32.const ${k})`;
const types = `(type $SB (sub final $Object (struct (field $vt (ref $VT)) (field $c (mut (ref null $chars))) (field $n (mut i32)))))`;
const loop = (v, lim, body) => `(block $x${v} (loop $l${v} (br_if $x${v} (i32.ge_s ${G(v)} ${lim})) ${body} (local.set $${v} (i32.add ${G(v)} ${c(1)})) (br $l${v})))`;
const ensure = `(func $ensure (param $t (ref $SB)) (param $m i32) (local $a (ref null $chars)) (local $b (ref $chars)) (local $k i32)
  (local.set $a (struct.get $SB $c ${G('t')}))
  (if (i32.le_s ${G('m')} (array.len ${G('a')})) (then (return)))
  (local.set $k (i32.add (i32.shl (array.len ${G('a')}) ${c(1)}) ${c(2)}))
  (if (i32.lt_s ${G('k')} ${G('m')}) (then (local.set $k ${G('m')})))
  (local.set $b (array.new_default $chars ${G('k')}))
  (array.copy $chars $chars ${G('b')} ${c(0)} ${G('a')} ${c(0)} (struct.get $SB $n ${G('t')}))
  (struct.set $SB $c ${G('t')} ${G('b')}))`;
const appendChar = (nc) => `(func $appendChar (param $t (ref $SB)) (param $x i32) (result (ref null $SB)) (local $a (ref null $chars)) (local $n i32)
  (local.set $n (struct.get $SB $n ${G('t')})) (call $ensure ${G('t')} (i32.add ${G('n')} ${c(1)}))
  (local.set $a (struct.get $SB $c ${G('t')}))
  ${nc ? '' : nullCheck(G('a')) + boundsCheck(G('a'), G('n'))}
  (array.set $chars ${G('a')} ${G('n')} ${G('x')}) (struct.set $SB $n ${G('t')} (i32.add ${G('n')} ${c(1)})) ${G('t')})`;
// written the obvious way: charAt in a loop, one append per character
const strLoop = `(func $charAt (param $s (ref null $String)) (param $i i32) (result i32) ${nullCheck(G('s'))} ${boundsCheck(`(struct.get $String $c ${G('s')})`, G('i'))} (array.get_u $chars (struct.get $String $c ${G('s')}) ${G('i')}))
(func $appendStr (param $t (ref $SB)) (param $s (ref null $String)) (result (ref null $SB)) (local $i i32) (local $n i32)
  ${nullCheck(G('s'))} (local.set $n (array.len (struct.get $String $c ${G('s')})))
  ${loop('i', G('n'), `(drop (call $appendChar ${G('t')} (call $charAt ${G('s')} ${G('i')})))`)} ${G('t')})`;
const strCopy = `(func $appendStr (param $t (ref $SB)) (param $s (ref null $String)) (result (ref null $SB)) (local $c (ref $chars)) (local $n i32) (local $k i32)
  (local.set $c (struct.get $String $c ${G('s')})) (local.set $n (struct.get $SB $n ${G('t')})) (local.set $k (array.len ${G('c')}))
  (call $ensure ${G('t')} (i32.add ${G('n')} ${G('k')}))
  (array.copy $chars $chars (struct.get $SB $c ${G('t')}) ${G('n')} ${G('c')} ${c(0)} ${G('k')})
  (struct.set $SB $n ${G('t')} (i32.add ${G('n')} ${G('k')})) ${G('t')})`;
// Integer.toString makes a String, which is then appended
const intViaString = `(func $toStr (param $v i32) (result (ref $String)) (local $x i32) (local $k i32) (local $c (ref $chars)) (local $neg i32)
  (local.set $neg (i32.lt_s ${G('v')} ${c(0)})) (local.set $x (select (i32.sub ${c(0)} ${G('v')}) ${G('v')} ${G('neg')}))
  (local.set $c (array.new_default $chars ${c(11)})) (local.set $k ${c(11)})
  (loop $l (array.set $chars ${G('c')} (local.tee $k (i32.sub ${G('k')} ${c(1)})) (i32.add ${c(48)} (i32.rem_u ${G('x')} ${c(10)})))
    (br_if $l (local.tee $x (i32.div_u ${G('x')} ${c(10)}))))
  (if ${G('neg')} (then (array.set $chars ${G('c')} (local.tee $k (i32.sub ${G('k')} ${c(1)})) ${c(45)})))
  (struct.new $String (global.get $vt) (call $sub ${G('c')} ${G('k')}) ${c(0)}))
(func $sub (param $a (ref $chars)) (param $k i32) (result (ref $chars)) (local $b (ref $chars)) (local $n i32)
  (local.set $n (i32.sub ${c(11)} ${G('k')})) (local.set $b (array.new_default $chars ${G('n')}))
  (array.copy $chars $chars ${G('b')} ${c(0)} ${G('a')} ${G('k')} ${G('n')}) ${G('b')})
(func $appendInt (param $t (ref $SB)) (param $v i32) (result (ref null $SB)) (call $appendStr ${G('t')} (call $toStr ${G('v')})))`;
// digits go straight into the buffer; the length is found first by comparing with powers of ten
const digits = (div) => `(func $appendInt (param $t (ref $SB)) (param $v i32) (result (ref null $SB)) (local $x i32) (local $n i32) (local $k i32) (local $p i32) (local $a (ref null $chars)) (local $q i32)
  (local.set $n (struct.get $SB $n ${G('t')})) (local.set $x ${G('v')})
  (if (i32.lt_s ${G('v')} ${c(0)}) (then (local.set $k ${c(1)}) (local.set $x (i32.sub ${c(0)} ${G('v')}))))
  (local.set $k (i32.add ${G('k')} ${c(1)})) (local.set $p ${c(10)})
  (block $d (loop $l (br_if $d (i32.lt_u ${G('x')} ${G('p')})) (local.set $k (i32.add ${G('k')} ${c(1)})) (br_if $d (i32.eq ${G('p')} ${c(1000000000)})) (local.set $p (i32.mul ${G('p')} ${c(10)})) (br $l)))
  (call $ensure ${G('t')} (i32.add ${G('n')} ${G('k')}))
  (struct.set $SB $n ${G('t')} (local.tee $k (i32.add ${G('n')} ${G('k')})))
  (local.set $a (struct.get $SB $c ${G('t')}))
  (loop $l (local.set $q ${div})
    (array.set $chars ${G('a')} (local.tee $k (i32.sub ${G('k')} ${c(1)})) (i32.add ${c(48)} (i32.sub ${G('x')} (i32.mul ${G('q')} ${c(10)}))))
    (br_if $l (local.tee $x ${G('q')})))
  (if (i32.lt_s ${G('v')} ${c(0)}) (then (array.set $chars ${G('a')} ${G('n')} ${c(45)})))
  ${G('t')})`;
const divU = `(i32.div_u ${G('x')} ${c(10)})`;
const mulU = `(i32.wrap_i64 (i64.shr_u (i64.mul (i64.extend_i32_u ${G('x')}) (i64.const 3435973837)) (i64.const 35)))`;
const lit = [...'item '].map((x) => c(x.charCodeAt(0))).join(' ');
const NN = (e) => `(ref.as_non_null ${e})`;
const chain = {
  naive: `${nullCheck(G('sb'))} (local.set $t (call $appendStr ${NN(G('sb'))} (global.get $lit))) ${nullCheck(G('t'))} (local.set $t (call $appendInt ${NN(G('t'))} (i32.mul ${G('i')} ${c(37)}))) ${nullCheck(G('t'))} (drop (call $appendChar ${NN(G('t'))} ${c(44)}))`,
  // append returns `this`: the chain works on one non-null reference; append(char) inlined
  inline: `(drop (call $appendStr ${NN(G('sb'))} (global.get $lit))) (drop (call $appendInt ${NN(G('sb'))} (i32.mul ${G('i')} ${c(37)})))
     (local.set $n (struct.get $SB $n ${G('sb')}))
     (if (i32.eq ${G('n')} (array.len (struct.get $SB $c ${G('sb')}))) (then (call $ensure ${NN(G('sb'))} (i32.add ${G('n')} ${c(1)}))))
     (array.set $chars (struct.get $SB $c ${G('sb')}) ${G('n')} ${c(44)}) (struct.set $SB $n ${G('sb')} (i32.add ${G('n')} ${c(1)}))`,
};
const prog = (lib, ch) => () => head(types) + `
(global $vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc) (ref.null none) (ref.null none)))
(global $lit (ref $String) (struct.new $String (global.get $vt) (array.new_fixed $chars 5 ${lit}) ${c(0)}))
${ensure} ${lib}
(func (export "run") (param $n0 i32) (result i32) (local $sb (ref null $SB)) (local $t (ref null $SB)) (local $i i32) (local $n i32) (local $h i32) (local $a (ref null $chars))
  (local.set $sb (struct.new $SB (global.get $vt) (array.new_default $chars ${c(16)}) ${c(0)}))
  ${loop('i', G('n0'), chain[ch])}
  (local.set $a (struct.get $SB $c ${G('sb')})) (local.set $n (struct.get $SB $n ${G('sb')}))
  (local.set $i ${c(0)})
  ${loop('i', G('n'), `(local.set $h (i32.add (i32.mul ${G('h')} ${c(31)}) (array.get_u $chars ${G('a')} ${G('i')})))`)}
  ${G('h')}))`;
export default {
  name: 'builder', arg: 500, java: 'StringBuilder: append("item ").append(int).append(char), 500 times',
  variants: {
    'naive library': prog(appendChar(0) + strLoop + intViaString, 'naive'),
    'array.copy for strings': prog(appendChar(0) + strCopy + intViaString, 'naive'),
    '+digits into the buffer': prog(appendChar(0) + strCopy + digits(divU), 'naive'),
    '+multiply instead of div_u': prog(appendChar(0) + strCopy + digits(mulU), 'naive'),
    '+checks': prog(appendChar(1) + strCopy + digits(mulU), 'naive'),
    '+inline append(char)': prog(appendChar(1) + strCopy + digits(mulU), 'inline'),
  },
};
