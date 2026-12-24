// double[][] c = new double[n][n];
// for i, j: double s = 0; for k: s += a[i][k] * b[k][j]; c[i][j] = s;
import { head, nullCheck, boundsCheck } from './prelude.mjs';
const G = (v) => `(local.get $${v})`;
const row = (m, i, chk) => `${chk ? nullCheck(G(m)) + boundsCheck(G(m), G(i)) : ''} (local.set $r (array.get $rows ${G(m)} ${G(i)}))`;
const el = (r, j, chk) => `${chk ? nullCheck(G(r)) + boundsCheck(G(r), G(j)) : ''}`;
const loop = (v, body) => `(local.set $${v} (i32.const 0)) (block $x${v} (loop $l${v} (br_if $x${v} (i32.ge_s ${G(v)} ${G('n')})) ${body} (local.set $${v} (i32.add ${G(v)} (i32.const 1))) (br $l${v})))`;
const inner = {
  naive: `${row('a', 'i', 1)} ${el('r', 'k', 1)} (local.set $p (array.get $doubles ${G('r')} ${G('k')}))
          ${row('b', 'k', 1)} ${el('r', 'j', 1)} (local.set $s (f64.add ${G('s')} (f64.mul ${G('p')} (array.get $doubles ${G('r')} ${G('j')}))))`,
  nonull: `${boundsCheck(G('a'), G('i'))} (local.set $r (array.get $rows ${G('a')} ${G('i')})) ${boundsCheck(G('r'), G('k'))} (local.set $p (array.get $doubles ${G('r')} ${G('k')}))
          ${boundsCheck(G('b'), G('k'))} (local.set $r (array.get $rows ${G('b')} ${G('k')})) ${boundsCheck(G('r'), G('j'))} (local.set $s (f64.add ${G('s')} (f64.mul ${G('p')} (array.get $doubles ${G('r')} ${G('j')}))))`,
  // the row a[i] and its checks are the same in every step of the k loop
  hoist: `${boundsCheck(G('ai'), G('k'))} (local.set $p (array.get $doubles ${G('ai')} ${G('k')}))
          ${row('b', 'k', 1)} ${el('r', 'j', 1)} (local.set $s (f64.add ${G('s')} (f64.mul ${G('p')} (array.get $doubles ${G('r')} ${G('j')}))))`,
  // k < n is known to be inside a[i] and b; b[k] may still be a short or null row
  range: `(local.set $r (array.get $rows ${G('b')} ${G('k')})) ${el('r', 'j', 1)}
          (local.set $s (f64.add ${G('s')} (f64.mul (array.get $doubles ${G('ai')} ${G('k')}) (array.get $doubles ${G('r')} ${G('j')}))))`,
  none: `(local.set $s (f64.add ${G('s')} (f64.mul (array.get $doubles ${G('ai')} ${G('k')}) (array.get $doubles (array.get $rows ${G('b')} ${G('k')}) ${G('j')}))))`,
};
const prog = (k) => () => head('') + `
(func $mk (param $n i32) (param $q f64) (result (ref $rows)) (local $m (ref $rows)) (local $r (ref $doubles)) (local $i i32) (local $j i32)
  (local.set $m (array.new_default $rows ${G('n')}))
  ${loop('i', `(local.set $r (array.new_default $doubles ${G('n')})) (array.set $rows ${G('m')} ${G('i')} ${G('r')})
     ${loop('j', `(array.set $doubles ${G('r')} ${G('j')} (f64.mul ${G('q')} (f64.convert_i32_s (i32.add ${G('i')} ${G('j')}))))`)}`)}
  ${G('m')})
(global $A (mut (ref null $rows)) (ref.null $rows)) (global $B (mut (ref null $rows)) (ref.null $rows)) (global $C (mut (ref null $rows)) (ref.null $rows))
(func $mul (param $n i32) (param $a (ref null $rows)) (param $b (ref null $rows)) (param $c (ref null $rows)) (local $i i32) (local $j i32) (local $k i32) (local $s f64) (local $p f64) (local $r (ref null $doubles)) (local $ai (ref null $doubles))
  ${loop('i', loop('j', `(local.set $s (f64.const 0))
     ${['hoist', 'range', 'none'].includes(k) ? `${boundsCheck(G('a'), G('i'))} (local.set $ai (array.get $rows ${G('a')} ${G('i')})) ${nullCheck(G('ai'))}` : ''}
     ${loop('k', inner[k])}
     ${row('c', 'i', 1)} ${el('r', 'j', 1)} (array.set $doubles ${G('r')} ${G('j')} ${G('s')})`))})
(func (export "run") (param $n i32) (result f64)
  (if (ref.is_null (global.get $A)) (then (global.set $A (call $mk ${G('n')} (f64.const 0.5))) (global.set $B (call $mk ${G('n')} (f64.const 0.25))) (global.set $C (call $mk ${G('n')} (f64.const 0)))))
  (call $mul ${G('n')} (global.get $A) (global.get $B) (global.get $C))
  (array.get $doubles (array.get $rows (global.get $C) (i32.const 3)) (i32.const 5))))`;
export default {
  name: 'matmul', arg: 40, java: '40 x 40 double[][] multiply',
  variants: { naive: prog('naive'), 'null checks removed': prog('nonull'), 'a[i] hoisted': prog('hoist'), '+range checks proven': prog('range'), 'no checks': prog('none') },
};
