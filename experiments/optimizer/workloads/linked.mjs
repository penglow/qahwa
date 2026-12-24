// class Node { private int v; private Node next; int getValue() {..} Node getNext() {..} }
// for (Node p = head; p != null; p = p.getNext()) s += p.getValue();
import { head, nullCheck } from './prelude.mjs';
const types = `
 (type $NVT (sub $VT (struct (field $hashCode (ref null $fO_i)) (field $equals (ref null $fOO_i)) (field $s0 (ref null struct)) (field $s1 (ref null struct))
    (field $getValue (ref $fO_i)) (field $getNext (ref $fO_O)))))
 (type $Node (sub $Object (struct (field $vt (ref $NVT)) (field $v (mut i32)) (field $next (mut (ref null $Node))))))`;
const lib = `
(func $getValue (type $fO_i) (struct.get $Node $v (ref.cast (ref $Node) (local.get 0))))
(func $getNext (type $fO_O) (struct.get $Node $next (ref.cast (ref $Node) (local.get 0))))
(func $dValue (param $t (ref $Node)) (result i32) (struct.get $Node $v (local.get $t)))
(func $dNext (param $t (ref $Node)) (result (ref null $Node)) (struct.get $Node $next (local.get $t)))
(global $vt (ref $NVT) (struct.new $NVT (ref.null nofunc) (ref.null nofunc) (ref.null none) (ref.null none) (ref.func $getValue) (ref.func $getNext)))`;
const prog = (loop) => () => head(types) + lib + `
(func (export "run") (param $n i32) (result i32) (local $h (ref null $Node)) (local $p (ref null $Node)) (local $s i32) (local $i i32) (local $r i32)
  (block $x (loop $l (br_if $x (i32.ge_s (local.get $i) (local.get $n)))
    (local.set $h (struct.new $Node (global.get $vt) (local.get $i) (local.get $h)))
    (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l)))
  (loop $again
    (local.set $p (local.get $h))
    ${loop}
    (br_if $again (i32.lt_s (local.tee $r (i32.add (local.get $r) (i32.const 1))) (i32.const 10))))
  (local.get $s)))`;
const P = '(local.get $p)', NN = '(ref.as_non_null (local.get $p))';
const walk = (v, nx, chk) => `(block $e (loop $w (br_if $e (ref.is_null ${P}))
      ${chk} (local.set $s (i32.add (local.get $s) ${v}))
      ${chk} (local.set $p ${nx}) (br $w)))`;
export default {
  name: 'linked', arg: 1000, java: 'build a linked list of 1000 nodes, walk it 10 times through getters',
  variants: {
    naive: prog(walk(`(call_ref $fO_i ${NN} (struct.get $NVT $getValue (struct.get $Node $vt ${P})))`,
      `(ref.cast (ref null $Node) (call_ref $fO_O ${NN} (struct.get $NVT $getNext (struct.get $Node $vt ${P}))))`, nullCheck(P))),
    devirt: prog(walk(`(call $dValue ${NN})`, `(call $dNext ${NN})`, nullCheck(P))),
    '+inline': prog(walk(`(struct.get $Node $v ${P})`, `(struct.get $Node $next ${P})`, nullCheck(P))),
    '+checks': prog(walk(`(struct.get $Node $v ${P})`, `(struct.get $Node $next ${P})`, '')),
  },
};
