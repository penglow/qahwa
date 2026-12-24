// int s = list.stream().filter(x -> x % 2 == 0).map(x -> x * x).reduce(0, (a, b) -> a + b);
// `list` is an Integer[]-backed ArrayList of n elements made once. The library is the usual push design:
// each stage wraps the next one in a "sink", the source pushes elements through them.
import { head, integer, castTo, nullCheck, boundsCheck, icall } from './prelude.mjs';
const G = (v) => `(local.get $${v})`, c = (k) => `(i32.const ${k})`;
const types = `
 (type $AL (sub final $Object (struct (field $vt (ref $VT)) (field $e (mut (ref null $objs))) (field $n (mut i32)) (field $mod (mut i32)))))
 (type $Stage (sub final $Object (struct (field $vt (ref $VT)) (field $prev (ref null $Stage)) (field $src (ref null $AL)) (field $f (ref null $Object)) (field $kind i32))))
 (type $Sink (sub final $Object (struct (field $vt (ref $VT)) (field $down (ref null $Object)) (field $f (ref null $Object)) (field $acc (mut (ref null $Object))))))
 (type $Lambda (sub final $Object (struct (field $vt (ref $VT)))))
 (type $IT_Pred (struct (field $test (ref $fOO_i))))
 (type $IT_Fun (struct (field $apply (ref $fOO_O))))
 (type $IT_Bin (struct (field $apply (ref $fOOO_O))))
 (type $IT_Sink (struct (field $accept (ref $fOO_v))))`;
const unbox = (e, nc) => (nc ? `(struct.get $Integer $v (ref.cast (ref null $Integer) ${e}))` : `(call $Integer.intValue ${castTo('Integer', e, '$q')})`);
const vt = (n, t) => `(global $${n}.vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc) ${t} (ref.null none)))`;
const lib = (nc) => `
${vt('AL', '(ref.null none)')} ${vt('Stage', '(ref.null none)')}
(func $even (type $fOO_i) (param $t (ref $Object)) (param $x (ref null $Object)) (result i32) (local $q (ref null $Object)) (i32.eqz (i32.rem_s ${unbox(G('x'), nc)} ${c(2)})))
(func $sq (type $fOO_O) (param $t (ref $Object)) (param $x (ref null $Object)) (result (ref null $Object)) (local $q (ref null $Object)) (local $v i32)
  (local.set $v ${unbox(G('x'), nc)}) (call $Integer.valueOf (i32.mul ${G('v')} ${G('v')})))
(func $plus (type $fOOO_O) (param $t (ref $Object)) (param $x (ref null $Object)) (param $y (ref null $Object)) (result (ref null $Object)) (local $q (ref null $Object))
  (call $Integer.valueOf (i32.add ${unbox(G('x'), nc)} ${unbox(G('y'), nc)})))
${vt('even', '(struct.new $IT_Pred (ref.func $even))')} ${vt('sq', '(struct.new $IT_Fun (ref.func $sq))')} ${vt('plus', '(struct.new $IT_Bin (ref.func $plus))')}
(func $FilterSink.accept (type $fOO_v) (param $o (ref $Object)) (param $x (ref null $Object)) (local $t (ref $Sink)) (local $f (ref null $Object)) (local $d (ref null $Object))
  (local.set $t (ref.cast (ref $Sink) ${G('o')})) (local.set $f (struct.get $Sink $f ${G('t')}))
  ${nc ? '' : nullCheck(G('f'))}
  (if ${icall('s0', 'IT_Pred', 'test', 'fOO_i', '$f', G('x'))} (then
    (local.set $d (struct.get $Sink $down ${G('t')})) ${nc ? '' : nullCheck(G('d'))} ${icall('s0', 'IT_Sink', 'accept', 'fOO_v', '$d', G('x'))})))
(func $MapSink.accept (type $fOO_v) (param $o (ref $Object)) (param $x (ref null $Object)) (local $t (ref $Sink)) (local $f (ref null $Object)) (local $d (ref null $Object))
  (local.set $t (ref.cast (ref $Sink) ${G('o')})) (local.set $f (struct.get $Sink $f ${G('t')})) (local.set $d (struct.get $Sink $down ${G('t')}))
  ${nc ? '' : nullCheck(G('f')) + nullCheck(G('d'))}
  ${icall('s0', 'IT_Sink', 'accept', 'fOO_v', '$d', icall('s0', 'IT_Fun', 'apply', 'fOO_O', '$f', G('x')))})
(func $ReduceSink.accept (type $fOO_v) (param $o (ref $Object)) (param $x (ref null $Object)) (local $t (ref $Sink)) (local $f (ref null $Object))
  (local.set $t (ref.cast (ref $Sink) ${G('o')})) (local.set $f (struct.get $Sink $f ${G('t')}))
  ${nc ? '' : nullCheck(G('f'))}
  (struct.set $Sink $acc ${G('t')} ${icall('s0', 'IT_Bin', 'apply', 'fOOO_O', '$f', `(struct.get $Sink $acc ${G('t')}) ${G('x')}`)}))
${vt('FilterSink', '(struct.new $IT_Sink (ref.func $FilterSink.accept))')} ${vt('MapSink', '(struct.new $IT_Sink (ref.func $MapSink.accept))')} ${vt('ReduceSink', '(struct.new $IT_Sink (ref.func $ReduceSink.accept))')}
(func $forEach (param $l (ref $AL)) (param $k (ref null $Object)) (local $i i32) (local $a (ref null $objs))
  (local.set $a (struct.get $AL $e ${G('l')})) ${nc ? '' : nullCheck(G('a')) + nullCheck(G('k'))}
  (block $e (loop $w (br_if $e (i32.ge_s ${G('i')} (struct.get $AL $n ${G('l')})))
    ${nc ? '' : boundsCheck(G('a'), G('i'))}
    ${icall('s0', 'IT_Sink', 'accept', 'fOO_v', '$k', `(array.get $objs ${G('a')} ${G('i')})`)}
    (local.set $i (i32.add ${G('i')} ${c(1)})) (br $w))))
(func $reduce (param $s (ref null $Stage)) (param $z (ref null $Object)) (param $f (ref null $Object)) (result (ref null $Object)) (local $k (ref $Sink)) (local $r (ref $Sink))
  (local.set $r (struct.new $Sink (global.get $ReduceSink.vt) (ref.null none) ${G('f')} ${G('z')})) (local.set $k ${G('r')})
  (block $e (loop $w (br_if $e (i32.eqz (struct.get $Stage $kind ${G('s')})))
    (local.set $k (struct.new $Sink (select (result (ref $VT)) (global.get $FilterSink.vt) (global.get $MapSink.vt) (i32.eq (struct.get $Stage $kind ${G('s')}) ${c(1)})) ${G('k')} (struct.get $Stage $f ${G('s')}) (ref.null none)))
    (local.set $s (struct.get $Stage $prev ${G('s')})) (br $w)))
  (call $forEach (ref.as_non_null (struct.get $Stage $src ${G('s')})) ${G('k')})
  (struct.get $Sink $acc ${G('r')}))`;
const stage = (prev, src, f, k) => `(struct.new $Stage (global.get $Stage.vt) ${prev} ${src} ${f} ${c(k)})`;
const lam = (n) => `(struct.new $Lambda (global.get $${n}.vt))`;
const chain = `(call $Integer.intValue (ref.cast (ref null $Integer) (call $reduce ${stage(stage(stage('(ref.null none)', G('l'), '(ref.null none)', 0), '(ref.null none)', lam('even'), 1), '(ref.null none)', lam('sq'), 2)} (call $Integer.valueOf ${c(0)}) ${lam('plus')})))`;
const loop = (body) => `(local.set $a (struct.get $AL $e ${G('l')})) (block $e (loop $w (br_if $e (i32.ge_s ${G('i')} (struct.get $AL $n ${G('l')}))) ${body} (local.set $i (i32.add ${G('i')} ${c(1)})) (br $w)))`;
const el = `(array.get $objs ${G('a')} ${G('i')})`;
const bodies = {
  chain,
  // a loop that calls each lambda directly but still passes boxes
  direct: `(block (result i32) (local.set $acc (call $Integer.valueOf ${c(0)})) ${loop(`${boundsCheck(G('a'), G('i'))} (local.set $x ${el})
     (if (call $even (global.get $dummy) ${G('x')}) (then (local.set $acc (call $plus (global.get $dummy) ${G('acc')} (call $sq (global.get $dummy) ${G('x')})))))`)} (call $Integer.intValue (ref.cast (ref null $Integer) ${G('acc')})))`,
  inline: `(block (result i32) ${loop(`${boundsCheck(G('a'), G('i'))} (local.set $v (call $Integer.intValue ${castTo('Integer', el, '$q')}))
     (if (i32.eqz (i32.rem_s ${G('v')} ${c(2)})) (then (local.set $s (i32.add ${G('s')} (i32.mul ${G('v')} ${G('v')})))))`)} ${G('s')})`,
  best: `(block (result i32) ${loop(`(local.set $v (struct.get $Integer $v (ref.cast (ref null $Integer) ${el})))
     (if (i32.eqz (i32.and ${G('v')} ${c(1)})) (then (local.set $s (i32.add ${G('s')} (i32.mul ${G('v')} ${G('v')})))))`)} ${G('s')})`,
};
const prog = (k, nc) => () => head(types) + integer + lib(nc) + `
(global $L (mut (ref null $AL)) (ref.null $AL)) (global $dummy (ref $Object) (struct.new $Object (global.get $AL.vt)))
(func $mk (param $n i32) (local $i i32) (local $a (ref $objs))
  (local.set $a (array.new_default $objs ${G('n')}))
  (loop $l (array.set $objs ${G('a')} ${G('i')} (call $Integer.valueOf (i32.rem_u (i32.mul ${G('i')} ${c(7919)}) ${c(5000)}))) (br_if $l (i32.lt_s (local.tee $i (i32.add ${G('i')} ${c(1)})) ${G('n')})))
  (global.set $L (struct.new $AL (global.get $AL.vt) ${G('a')} ${G('n')} ${c(0)})))
(func (export "run") (param $n i32) (result i32) (local $l (ref null $AL)) (local $a (ref null $objs)) (local $i i32) (local $v i32) (local $s i32) (local $q (ref null $Object)) (local $x (ref null $Object)) (local $acc (ref null $Object))
  (if (ref.is_null (global.get $L)) (then (call $mk ${G('n')}))) (local.set $l (global.get $L))
  ${bodies[k]})
(start $Integer.init))`;
export default {
  name: 'stream', arg: 2000, java: 'stream().filter().map().reduce() over 2000 Integers',
  variants: { naive: prog('chain', 0), 'library without checks': prog('chain', 1), 'fused loop, lambdas called directly': prog('direct', 0), '+inline lambdas, no boxes': prog('inline', 0), '+checks, x&1': prog('best', 0) },
};
