// Shared pieces for the hand-written WasmGC modules.
// The layout is a plain one: every object starts with a method table; the table
// has two interface slots; an interface call loads table, slot, casts it to the
// interface's own table type, loads the function and uses call_ref.
// Which layout is best is question B1/B2; this one is only a fair starting point.

export const head = (types) => `(module
(rec
 (type $VT (sub (struct
   (field $hashCode (ref null $fO_i)) (field $equals (ref null $fOO_i))
   (field $s0 (ref null struct)) (field $s1 (ref null struct)))))
 (type $Object (sub (struct (field $vt (ref $VT)))))
 (type $fO_v (func (param (ref $Object))))
 (type $fO_i (func (param (ref $Object)) (result i32)))
 (type $fO_O (func (param (ref $Object)) (result (ref null $Object))))
 (type $fOO_v (func (param (ref $Object) (ref null $Object))))
 (type $fOO_i (func (param (ref $Object) (ref null $Object)) (result i32)))
 (type $fOO_O (func (param (ref $Object) (ref null $Object)) (result (ref null $Object))))
 (type $fOOO_i (func (param (ref $Object) (ref null $Object) (ref null $Object)) (result i32)))
 (type $fOOO_O (func (param (ref $Object) (ref null $Object) (ref null $Object)) (result (ref null $Object))))
 (type $fOi_O (func (param (ref $Object) i32) (result (ref null $Object))))
 (type $chars (array (mut i16)))
 (type $ints (array (mut i32)))
 (type $doubles (array (mut f64)))
 (type $objs (array (mut (ref null $Object))))
 (type $rows (array (mut (ref null $doubles))))
 (type $String (sub final $Object (struct (field $vt (ref $VT)) (field $c (ref $chars)) (field $h (mut i32)))))
 (type $Integer (sub final $Object (struct (field $vt (ref $VT)) (field $v i32))))
 ${types}
)
(tag $exc)
(func $npe (throw $exc))
(func $aioobe (throw $exc))
(func $cce (throw $exc))
(func $cme (throw $exc))
(func $arith (throw $exc))
`;

export const integer = `
(func $Integer.hashCode (type $fO_i) (param $o (ref $Object)) (result i32)
  (struct.get $Integer $v (ref.cast (ref $Integer) (local.get $o))))
(func $Integer.equals (type $fOO_i) (param $o (ref $Object)) (param $p (ref null $Object)) (result i32)
  (if (result i32) (ref.test (ref $Integer) (local.get $p))
    (then (i32.eq (struct.get $Integer $v (ref.cast (ref $Integer) (local.get $o)))
                  (struct.get $Integer $v (ref.cast (ref $Integer) (local.get $p)))))
    (else (i32.const 0))))
(global $Integer.vt (ref $VT) (struct.new $VT (ref.func $Integer.hashCode) (ref.func $Integer.equals) (ref.null none) (ref.null none)))
(global $Integer.cache (mut (ref null $objs)) (ref.null $objs))
(func $Integer.init (local $i i32)
  (global.set $Integer.cache (array.new_default $objs (i32.const 256)))
  (loop $l
    (array.set $objs (global.get $Integer.cache) (local.get $i)
      (struct.new $Integer (global.get $Integer.vt) (i32.sub (local.get $i) (i32.const 128))))
    (br_if $l (i32.lt_s (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const 256)))))
(func $Integer.valueOf (param $v i32) (result (ref null $Object))
  (if (i32.lt_u (i32.add (local.get $v) (i32.const 128)) (i32.const 256))
    (then (return (array.get $objs (global.get $Integer.cache) (i32.add (local.get $v) (i32.const 128))))))
  (struct.new $Integer (global.get $Integer.vt) (local.get $v)))
(func $Integer.intValue (param $o (ref null $Integer)) (result i32)
  (if (ref.is_null (local.get $o)) (then (call $npe)))
  (struct.get $Integer $v (local.get $o)))
`;

// (T) o  as Java means it: null passes, a wrong class throws.
export const castTo = (T, e, tmp) => `(if (result (ref null $${T})) (ref.test (ref null $${T}) (local.tee ${tmp} ${e}))
    (then (ref.cast (ref null $${T}) (local.get ${tmp}))) (else (call $cce) (unreachable)))`;

export const nullCheck = (e) => `(if (ref.is_null ${e}) (then (call $npe)))`;
export const boundsCheck = (arr, i) => `(if (i32.ge_u ${i} (array.len ${arr})) (then (call $aioobe)))`;

// Interface call on a receiver held in local `r` (nullable $Object).
export const icall = (slot, IT, m, fty, r, args = '') =>
  `(call_ref $${fty} (ref.as_non_null (local.get ${r})) ${args}
     (struct.get $${IT} $${m} (ref.cast (ref $${IT}) (struct.get $VT $${slot} (struct.get $Object $vt (local.get ${r}))))))`;
