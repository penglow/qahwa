// abstract class Expr { abstract int eval(); }  Const, Add, Mul.  A full tree of depth 10 is built, then evaluated 5 times.
// The call has three targets, so it cannot be made direct. What is left: test the class, inline leaves, drop checks.
import { head, nullCheck } from './prelude.mjs';
const vtf = `(field $hashCode (ref null $fO_i)) (field $equals (ref null $fOO_i)) (field $s0 (ref null struct)) (field $s1 (ref null struct))`;
const types = `
 (type $EVT (sub $VT (struct ${vtf} (field $eval (ref $fO_i)) (field $id i32))))
 (type $Expr (sub $Object (struct (field $vt (ref $EVT)))))
 (type $Const (sub $Expr (struct (field $vt (ref $EVT)) (field $v i32))))
 (type $Bin (sub $Expr (struct (field $vt (ref $EVT)) (field $l (ref null $Expr)) (field $r (ref null $Expr)))))
 (type $Add (sub $Bin (struct (field $vt (ref $EVT)) (field $l (ref null $Expr)) (field $r (ref null $Expr)))))
 (type $Mul (sub $Bin (struct (field $vt (ref $EVT)) (field $l (ref null $Expr)) (field $r (ref null $Expr)))))`;
const vcall = (e) => `(call_ref $fO_i (ref.as_non_null ${e}) (struct.get $EVT $eval (struct.get $Expr $vt ${e})))`;
const X = '(local.get $x)';
// how one child is evaluated
const child = {
  naive: (T, f) => `(local.set $x (struct.get $${T} $${f} (local.get $t))) ${nullCheck(X)} ${vcall(X)}`,
  checks: (T, f) => `(local.set $x (struct.get $${T} $${f} (local.get $t))) ${vcall(X)}`,
  leaf: (T, f) => `(local.set $x (struct.get $${T} $${f} (local.get $t)))
     (if (result i32) (ref.test (ref $Const) ${X}) (then (struct.get $Const $v (ref.cast (ref $Const) ${X}))) (else ${vcall(X)}))`,
};
const methods = (k) => `
(func $Const.eval (type $fO_i) (struct.get $Const $v (ref.cast (ref $Const) (local.get 0))))
${['Add', 'Mul'].map((T) => `(func $${T}.eval (type $fO_i) (param $o (ref $Object)) (result i32) (local $t (ref $${T})) (local $x (ref null $Expr))
  (local.set $t (ref.cast (ref $${T}) (local.get $o)))
  (i32.${T.toLowerCase()} (block (result i32) ${child[k](T, 'l')}) (block (result i32) ${child[k](T, 'r')})))`).join('\n')}`;
// one function for all classes, choosing by a class number in the method table; calls itself directly
const sw = `(func $eval (param $t (ref null $Expr)) (result i32) (local $b (ref $Bin)) (local $id i32)
  (if (i32.eqz (local.tee $id (struct.get $EVT $id (struct.get $Expr $vt (local.get $t)))))
    (then (return (struct.get $Const $v (ref.cast (ref $Const) (local.get $t))))))
  (local.set $b (ref.cast (ref $Bin) (local.get $t)))
  (if (i32.eq (local.get $id) (i32.const 1)) (then (return (i32.add (call $eval (struct.get $Bin $l (local.get $b))) (call $eval (struct.get $Bin $r (local.get $b)))))))
  (i32.mul (call $eval (struct.get $Bin $l (local.get $b))) (call $eval (struct.get $Bin $r (local.get $b)))))`;
const prog = (k) => () => head(types) + methods(k === 'switch' ? 'naive' : k) + (k === 'switch' ? sw : '') + `
${[['Const', 0], ['Add', 1], ['Mul', 2]].map(([T, i]) => `(global $${T}.vt (ref $EVT) (struct.new $EVT (ref.null nofunc) (ref.null nofunc) (ref.null none) (ref.null none) (ref.func $${T}.eval) (i32.const ${i})))`).join('\n')}
(func $build (param $d i32) (param $s i32) (result (ref $Expr))
  (if (i32.eqz (local.get $d)) (then (return (struct.new $Const (global.get $Const.vt) (i32.and (local.get $s) (i32.const 7))))))
  (if (i32.and (local.get $s) (i32.const 1)) (then (return (struct.new $Add (global.get $Add.vt)
     (call $build (i32.sub (local.get $d) (i32.const 1)) (i32.mul (local.get $s) (i32.const 3))) (call $build (i32.sub (local.get $d) (i32.const 1)) (i32.add (local.get $s) (i32.const 1)))))))
  (struct.new $Mul (global.get $Mul.vt)
     (call $build (i32.sub (local.get $d) (i32.const 1)) (i32.add (local.get $s) (i32.const 5))) (call $build (i32.sub (local.get $d) (i32.const 1)) (i32.add (local.get $s) (i32.const 1)))))
(func (export "run") (param $n i32) (result i32) (local $e (ref null $Expr)) (local $s i32) (local $i i32)
  (local.set $e (call $build (local.get $n) (i32.const 1)))
  (loop $l (local.set $s (i32.add (local.get $s) ${k === 'switch' ? '(call $eval (local.get $e))' : vcall('(local.get $e)')}))
    (br_if $l (i32.lt_s (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const 5))))
  (local.get $s)))`;
export default {
  name: 'tree', arg: 10, java: 'build an expression tree of 2047 nodes, eval() it 5 times through a three-way virtual call',
  variants: { naive: prog('naive'), checks: prog('checks'), '+test for leaf, inline': prog('leaf'), 'one switch function': prog('switch') },
};
