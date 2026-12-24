// Map<String,Integer> m = new HashMap<>();
// for (String w : text.split(" ")) m.put(w, m.getOrDefault(w, 0) + 1);
// int s = 0; for (String w : distinct) s = s * 31 + m.get(w);
// `split` is replaced by copying characters into fresh strings, so hashes are not cached between runs.
import { head, integer, castTo, nullCheck, boundsCheck, icall } from './prelude.mjs';
const types = `
 (type $Node (sub final $Object (struct (field $vt (ref $VT)) (field $h i32) (field $k (ref null $Object)) (field $v (mut (ref null $Object))) (field $nx (mut (ref null $Node))))))
 (type $tab (array (mut (ref null $Node))))
 (type $HM (sub final $Object (struct (field $vt (ref $VT)) (field $t (mut (ref null $tab))) (field $n (mut i32)) (field $th (mut i32)) (field $mod (mut i32)))))
 (type $INode (struct (field $h i32) (field $k (ref $String)) (field $v (mut i32)) (field $nx (mut (ref null $INode)))))
 (type $itab (array (mut (ref null $INode))))
 (type $IT_Map (struct (field $get (ref $fOO_O)) (field $getOrDefault (ref $fOOO_O)) (field $put (ref $fOOO_O))))`;

const G = (v) => `(local.get $${v})`;
const strings = (nc) => `
(func $S.hash (param $t (ref $String)) (result i32) (local $h i32) (local $c (ref $chars)) (local $i i32) (local $n i32)
  (local.set $h (struct.get $String $h ${G('t')}))
  (if (i32.eqz ${G('h')}) (then
    (local.set $c (struct.get $String $c ${G('t')})) (local.set $n (array.len ${G('c')}))
    (block $x (loop $l (br_if $x (i32.ge_s ${G('i')} ${G('n')}))
      ${nc ? '' : boundsCheck(G('c'), G('i'))}
      (local.set $h (i32.add (i32.mul ${G('h')} (i32.const 31)) (array.get_u $chars ${G('c')} ${G('i')})))
      (local.set $i (i32.add ${G('i')} (i32.const 1))) (br $l)))
    (struct.set $String $h ${G('t')} ${G('h')})))
  ${G('h')})
(func $S.eq (param $t (ref $String)) (param $p (ref $String)) (result i32) (local $a (ref $chars)) (local $b (ref $chars)) (local $i i32) (local $n i32)
  (if (ref.eq ${G('t')} ${G('p')}) (then (return (i32.const 1))))
  (local.set $a (struct.get $String $c ${G('t')})) (local.set $b (struct.get $String $c ${G('p')}))
  (local.set $n (array.len ${G('a')}))
  (if (i32.ne ${G('n')} (array.len ${G('b')})) (then (return (i32.const 0))))
  (block $x (loop $l (br_if $x (i32.ge_s ${G('i')} ${G('n')}))
    ${nc ? '' : boundsCheck(G('a'), G('i')) + boundsCheck(G('b'), G('i'))}
    (if (i32.ne (array.get_u $chars ${G('a')} ${G('i')}) (array.get_u $chars ${G('b')} ${G('i')})) (then (return (i32.const 0))))
    (local.set $i (i32.add ${G('i')} (i32.const 1))) (br $l)))
  (i32.const 1))
(func $String.hashCode (type $fO_i) (call $S.hash (ref.cast (ref $String) (local.get 0))))
(func $String.equals (type $fOO_i) (if (result i32) (ref.test (ref $String) (local.get 1))
   (then (call $S.eq (ref.cast (ref $String) (local.get 0)) (ref.cast (ref $String) (local.get 1)))) (else (i32.const 0))))
(global $String.vt (ref $VT) (struct.new $VT (ref.func $String.hashCode) (ref.func $String.equals) (ref.null none) (ref.null none)))`;

// How the map asks keys for hash and equality. key: 'virtual' or 'String' (map specialized for String keys)
const map = ({ d, key, nc }) => {
  const C = (s) => (nc ? '' : s);
  const KT = key ? '(ref null $String)' : '(ref null $Object)';
  const hash = key ? `(call $S.hash (ref.as_non_null ${G('k')}))` : `(call_ref $fO_i (ref.as_non_null ${G('k')}) (struct.get $VT $hashCode (struct.get $Object $vt ${G('k')})))`;
  const ek = `(struct.get $Node $k ${G('e')})`;
  const eq = key ? `(call $S.eq (ref.as_non_null ${G('k')}) (ref.cast (ref $String) ${ek}))`
    : `(call_ref $fOO_i (ref.as_non_null ${G('k')}) ${ek} (struct.get $VT $equals (struct.get $Object $vt ${G('k')})))`;
  const self = d ? { p: '(param $t (ref $HM))', l: '', c: '' } : { p: '(param $o (ref $Object))', l: '(local $t (ref $HM))', c: '(local.set $t (ref.cast (ref $HM) (local.get $o)))' };
  const ty = (t) => (d ? '' : `(type $${t})`);
  const kp = d ? `(param $k ${KT})` : '(param $k (ref null $Object))';
  return `
(func $spread (param $k ${d ? KT : '(ref null $Object)'}) (result i32) (local $h i32)
  (if (ref.is_null ${G('k')}) (then (return (i32.const 0))))
  (i32.xor (local.tee $h ${hash}) (i32.shr_u ${G('h')} (i32.const 16))))
(func $find (param $t (ref $HM)) (param $h i32) (param $k ${d ? KT : '(ref null $Object)'}) (result (ref null $Node)) (local $tb (ref null $tab)) (local $e (ref null $Node)) (local $i i32)
  (local.set $tb (struct.get $HM $t ${G('t')}))
  (if (ref.is_null ${G('tb')}) (then (return (ref.null $Node))))
  (local.set $i (i32.and ${G('h')} (i32.sub (array.len ${G('tb')}) (i32.const 1))))
  ${C(boundsCheck(G('tb'), G('i')))}
  (local.set $e (array.get $tab ${G('tb')} ${G('i')}))
  (block $x (loop $l (br_if $x (ref.is_null ${G('e')}))
    (if (i32.eq (struct.get $Node $h ${G('e')}) ${G('h')}) (then
      (if (ref.eq ${ek} ${G('k')}) (then (return ${G('e')})))
      (if (i32.eqz (ref.is_null ${G('k')})) (then (if ${eq} (then (return ${G('e')})))))))
    (local.set $e (struct.get $Node $nx ${G('e')})) (br $l)))
  (ref.null $Node))
(func $resize (param $t (ref $HM)) (local $a (ref null $tab)) (local $b (ref $tab)) (local $i i32) (local $n i32) (local $j i32) (local $e (ref null $Node)) (local $lh (ref null $Node)) (local $lt (ref null $Node)) (local $hh (ref null $Node)) (local $ht (ref null $Node))
  (local.set $a (struct.get $HM $t ${G('t')}))
  (if (ref.is_null ${G('a')}) (then (struct.set $HM $t ${G('t')} (array.new_default $tab (i32.const 16))) (struct.set $HM $th ${G('t')} (i32.const 12)) (return)))
  (local.set $n (array.len ${G('a')}))
  (local.set $b (array.new_default $tab (i32.shl ${G('n')} (i32.const 1))))
  (struct.set $HM $t ${G('t')} ${G('b')}) (struct.set $HM $th ${G('t')} (i32.shl (struct.get $HM $th ${G('t')}) (i32.const 1)))
  (loop $l
    (local.set $e (array.get $tab ${G('a')} ${G('i')}))
    (local.set $lh (ref.null $Node)) (local.set $lt (ref.null $Node)) (local.set $hh (ref.null $Node)) (local.set $ht (ref.null $Node))
    (block $x (loop $w (br_if $x (ref.is_null ${G('e')}))
      (if (i32.and (struct.get $Node $h ${G('e')}) ${G('n')})
        (then (if (ref.is_null ${G('ht')}) (then (local.set $hh ${G('e')})) (else (struct.set $Node $nx ${G('ht')} ${G('e')}))) (local.set $ht ${G('e')}))
        (else (if (ref.is_null ${G('lt')}) (then (local.set $lh ${G('e')})) (else (struct.set $Node $nx ${G('lt')} ${G('e')}))) (local.set $lt ${G('e')})))
      (local.set $e (struct.get $Node $nx ${G('e')})) (br $w)))
    (if (i32.eqz (ref.is_null ${G('lt')})) (then (struct.set $Node $nx ${G('lt')} (ref.null $Node)) (array.set $tab ${G('b')} ${G('i')} ${G('lh')})))
    (if (i32.eqz (ref.is_null ${G('ht')})) (then (struct.set $Node $nx ${G('ht')} (ref.null $Node)) (array.set $tab ${G('b')} (i32.add ${G('i')} ${G('n')}) ${G('hh')})))
    (br_if $l (i32.lt_s (local.tee $i (i32.add ${G('i')} (i32.const 1))) ${G('n')}))))
(func $HM.get ${ty('fOO_O')} ${self.p} ${kp} (result (ref null $Object)) ${self.l} (local $e (ref null $Node)) ${self.c}
  (local.set $e (call $find ${G('t')} (call $spread ${G('k')}) ${G('k')}))
  (if (result (ref null $Object)) (ref.is_null ${G('e')}) (then (ref.null $Object)) (else (struct.get $Node $v ${G('e')}))))
(func $HM.getOrDefault ${ty('fOOO_O')} ${self.p} ${kp} (param $q (ref null $Object)) (result (ref null $Object)) ${self.l} (local $e (ref null $Node)) ${self.c}
  (local.set $e (call $find ${G('t')} (call $spread ${G('k')}) ${G('k')}))
  (if (result (ref null $Object)) (ref.is_null ${G('e')}) (then ${G('q')}) (else (struct.get $Node $v ${G('e')}))))
(func $HM.put ${ty('fOOO_O')} ${self.p} ${kp} (param $v (ref null $Object)) (result (ref null $Object)) ${self.l} (local $h i32) (local $e (ref null $Node)) (local $tb (ref null $tab)) (local $i i32) (local $p (ref null $Node)) (local $old (ref null $Object)) ${self.c}
  (local.set $h (call $spread ${G('k')}))
  (if (ref.is_null (struct.get $HM $t ${G('t')})) (then (call $resize ${G('t')})))
  (local.set $e (call $find ${G('t')} ${G('h')} ${G('k')}))
  (if (i32.eqz (ref.is_null ${G('e')})) (then (local.set $old (struct.get $Node $v ${G('e')})) (struct.set $Node $v ${G('e')} ${G('v')}) (return ${G('old')})))
  (local.set $tb (struct.get $HM $t ${G('t')}))
  (local.set $i (i32.and ${G('h')} (i32.sub (array.len ${G('tb')}) (i32.const 1))))
  ${C(boundsCheck(G('tb'), G('i')))}
  (local.set $e (struct.new $Node (global.get $Integer.vt) ${G('h')} ${G('k')} ${G('v')} (ref.null $Node)))
  (local.set $p (array.get $tab ${G('tb')} ${G('i')}))
  (if (ref.is_null ${G('p')}) (then (array.set $tab ${G('tb')} ${G('i')} ${G('e')}))
    (else (block $x (loop $l (br_if $x (ref.is_null (struct.get $Node $nx ${G('p')}))) (local.set $p (struct.get $Node $nx ${G('p')})) (br $l)))
      (struct.set $Node $nx ${G('p')} ${G('e')})))
  (struct.set $HM $mod ${G('t')} (i32.add (struct.get $HM $mod ${G('t')}) (i32.const 1)))
  (struct.set $HM $n ${G('t')} (i32.add (struct.get $HM $n ${G('t')}) (i32.const 1)))
  (if (i32.gt_s (struct.get $HM $n ${G('t')}) (struct.get $HM $th ${G('t')})) (then (call $resize ${G('t')})))
  (ref.null $Object))
(global $HM.vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc) ${d ? '(ref.null none)' : '(struct.new $IT_Map (ref.func $HM.get) (ref.func $HM.getOrDefault) (ref.func $HM.put))'} (ref.null none)))`;
};

// a map from String to int, one lookup for the getOrDefault/put pair
const imap = `
(func $I.find (param $tb (ref $itab)) (param $h i32) (param $k (ref $String)) (result (ref null $INode)) (local $e (ref null $INode))
  (local.set $e (array.get $itab ${G('tb')} (i32.and ${G('h')} (i32.sub (array.len ${G('tb')}) (i32.const 1)))))
  (block $x (loop $l (br_if $x (ref.is_null ${G('e')}))
    (if (i32.eq (struct.get $INode $h ${G('e')}) ${G('h')}) (then (if (call $S.eq ${G('k')} (struct.get $INode $k ${G('e')})) (then (return ${G('e')})))))
    (local.set $e (struct.get $INode $nx ${G('e')})) (br $l)))
  (ref.null $INode))
(func $I.grow (param $a (ref $itab)) (result (ref $itab)) (local $b (ref $itab)) (local $i i32) (local $j i32) (local $e (ref null $INode)) (local $nx (ref null $INode))
  (local.set $b (array.new_default $itab (i32.shl (array.len ${G('a')}) (i32.const 1))))
  (loop $l (local.set $e (array.get $itab ${G('a')} ${G('i')}))
    (block $x (loop $w (br_if $x (ref.is_null ${G('e')}))
      (local.set $nx (struct.get $INode $nx ${G('e')}))
      (local.set $j (i32.and (struct.get $INode $h ${G('e')}) (i32.sub (array.len ${G('b')}) (i32.const 1))))
      (struct.set $INode $nx ${G('e')} (array.get $itab ${G('b')} ${G('j')})) (array.set $itab ${G('b')} ${G('j')} ${G('e')})
      (local.set $e ${G('nx')}) (br $w)))
    (br_if $l (i32.lt_s (local.tee $i (i32.add ${G('i')} (i32.const 1))) (array.len ${G('a')}))))
  ${G('b')})`;

const input = `
(global $W (mut (ref null $objs)) (ref.null $objs))
(func $word (param $id i32) (result (ref $chars)) (local $c (ref $chars)) (local $n i32) (local $i i32)
  (local.set $n (i32.add (i32.const 3) (i32.rem_u ${G('id')} (i32.const 6))))
  (local.set $c (array.new_default $chars ${G('n')}))
  (loop $l (array.set $chars ${G('c')} ${G('i')} (i32.add (i32.const 97) (i32.rem_u (i32.shr_u (i32.mul (i32.add ${G('id')} (i32.const 77)) (i32.const 0x9E3779B1)) (i32.mul ${G('i')} (i32.const 3))) (i32.const 26))))
    (br_if $l (i32.lt_s (local.tee $i (i32.add ${G('i')} (i32.const 1))) ${G('n')})))
  ${G('c')})
(func $mkWords (local $i i32)
  (global.set $W (array.new_default $objs (i32.const 200)))
  (loop $l (array.set $objs (global.get $W) ${G('i')} (struct.new $String (global.get $String.vt) (call $word ${G('i')}) (i32.const 0)))
    (br_if $l (i32.lt_s (local.tee $i (i32.add ${G('i')} (i32.const 1))) (i32.const 200)))))
(func $fresh (param $i i32) (result (ref $String)) (local $s (ref $chars)) (local $c (ref $chars))
  (local.set $s (struct.get $String $c (ref.cast (ref $String) (array.get $objs (global.get $W) ${G('i')}))))
  (local.set $c (array.new_default $chars (array.len ${G('s')})))
  (array.copy $chars $chars ${G('c')} (i32.const 0) ${G('s')} (i32.const 0) (array.len ${G('s')}))
  (struct.new $String (global.get $String.vt) ${G('c')} (i32.const 0)))
(func $init (call $Integer.init) (call $mkWords))
(start $init)`;
const loop = (v, lim, body) => `(local.set $${v} (i32.const 0)) (block $x${v} (loop $l${v} (br_if $x${v} (i32.ge_s ${G(v)} ${lim})) ${body} (local.set $${v} (i32.add ${G(v)} (i32.const 1))) (br $l${v})))`;
const nextWord = `(local.set $q (i32.add (i32.mul ${G('q')} (i32.const 1103515245)) (i32.const 12345))) (local.set $w (call $fresh (i32.rem_u (i32.shr_u ${G('q')} (i32.const 8)) (i32.const 200))))`;

const prog = (o) => () => {
  const get = (m, args, IT) => o.d ? `(call $HM.${m} (ref.as_non_null ${G('m')}) ${args})` : icall('s0', 'IT_Map', m, IT, '$m', args);
  const mn = o.nc ? '' : nullCheck(G('m'));
  const unbox = (e) => o.nc ? `(struct.get $Integer $v (ref.cast (ref null $Integer) ${e}))` : `(call $Integer.intValue ${castTo('Integer', e, '$tmp')})`;
  const hm = '(struct.new $HM (global.get $HM.vt) (ref.null $tab) (i32.const 0) (i32.const 0) (i32.const 0))';
  return head(types) + integer + strings(o.nc) + map(o) + input + `
(func (export "run") (param $n i32) (result i32) (local $m (ref null ${o.d ? '$HM' : '$Object'})) (local $w (ref null $String)) (local $i i32) (local $q i32) (local $s i32) (local $tmp (ref null $Object))
  (local.set $m ${hm})
  ${loop('i', G('n'), `${nextWord} ${mn}
    (drop ${get('put', `${G('w')} (call $Integer.valueOf (i32.add ${unbox(get('getOrDefault', `${G('w')} (call $Integer.valueOf (i32.const 0))`, 'fOOO_O'))} (i32.const 1)))`, 'fOOO_O')})`)}
  ${loop('i', '(i32.const 200)', `(local.set $w (call $fresh ${G('i')})) ${mn}
    (local.set $tmp ${get('get', G('w'), 'fOO_O')})
    (if (i32.eqz (ref.is_null ${G('tmp')})) (then (local.set $s (i32.add (i32.mul ${G('s')} (i32.const 31)) ${unbox(G('tmp'))}))))`)}
  ${G('s')}))`;
};
const unboxed = (fuse) => () => head(types) + integer + strings(1) + imap + input + `
(func (export "run") (param $n i32) (result i32) (local $t (ref $itab)) (local $w (ref $String)) (local $i i32) (local $q i32) (local $s i32) (local $cnt i32) (local $h i32) (local $j i32) (local $v i32) (local $e (ref null $INode))
  (local.set $t (array.new_default $itab (i32.const 16)))
  ${loop('i', G('n'), `${nextWord}
    (local.set $h (call $S.hash ${G('w')})) (local.set $h (i32.xor ${G('h')} (i32.shr_u ${G('h')} (i32.const 16))))
    (local.set $e (call $I.find ${G('t')} ${G('h')} ${G('w')}))
    ${fuse ? '' : `(local.set $v (if (result i32) (ref.is_null ${G('e')}) (then (i32.const 0)) (else (struct.get $INode $v ${G('e')})))) (local.set $h (call $S.hash ${G('w')})) (local.set $h (i32.xor ${G('h')} (i32.shr_u ${G('h')} (i32.const 16)))) (local.set $e (call $I.find ${G('t')} ${G('h')} ${G('w')}))`}
    (if (ref.is_null ${G('e')})
      (then (local.set $j (i32.and ${G('h')} (i32.sub (array.len ${G('t')}) (i32.const 1))))
        (array.set $itab ${G('t')} ${G('j')} (struct.new $INode ${G('h')} ${G('w')} (i32.const 1) (array.get $itab ${G('t')} ${G('j')})))
        (if (i32.gt_s (local.tee $cnt (i32.add ${G('cnt')} (i32.const 1))) (i32.shr_u (i32.mul (array.len ${G('t')}) (i32.const 3)) (i32.const 2))) (then (local.set $t (call $I.grow ${G('t')})))))
      (else (struct.set $INode $v ${G('e')} (i32.add ${fuse ? `(struct.get $INode $v ${G('e')})` : G('v')} (i32.const 1)))))`)}
  ${loop('i', '(i32.const 200)', `(local.set $w (call $fresh ${G('i')}))
    (local.set $h (call $S.hash ${G('w')}))
    (local.set $e (call $I.find ${G('t')} (i32.xor ${G('h')} (i32.shr_u ${G('h')} (i32.const 16))) ${G('w')}))
    (if (i32.eqz (ref.is_null ${G('e')})) (then (local.set $s (i32.add (i32.mul ${G('s')} (i32.const 31)) (struct.get $INode $v ${G('e')})))))`)}
  ${G('s')}))`;
export default {
  name: 'wordcount', arg: 2000, java: 'HashMap<String,Integer> word count, 2000 words, 200 distinct',
  variants: {
    naive: prog({}), devirt: prog({ d: 1 }), '+specialized for String keys': prog({ d: 1, key: 1 }), '+checks': prog({ d: 1, key: 1, nc: 1 }),
    '+unbox values': unboxed(0), '+one lookup instead of two': unboxed(1), 'checks only': prog({ nc: 1 }), 'devirt+checks': prog({ d: 1, nc: 1 }),
  },
};
