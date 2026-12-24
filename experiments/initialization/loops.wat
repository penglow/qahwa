(module
  (global $initialized (export "initialized") (mut i32) (i32.const 0))
  (global $value (mut i32) (i32.const 0))

  (func $initialize (export "initialize")
    (global.set $value (i32.const 7))
    (global.set $initialized (i32.const 1)))

  ;; Each loop returns (sum, number of initialization checks). n >= 0.
  (func (export "per-access") (param $n i32) (result i32 i32)
    (local $sum i32) (local $checks i32)
    (if (i32.eqz (local.get $n)) (then (return (i32.const 0) (i32.const 0))))
    (loop $again
      (local.set $checks (i32.add (local.get $checks) (i32.const 1)))
      (if (i32.eqz (global.get $initialized)) (then (call $initialize)))
      (local.set $sum (i32.add (local.get $sum) (global.get $value)))
      (local.set $n (i32.sub (local.get $n) (i32.const 1)))
      (br_if $again (local.get $n)))
    (local.get $sum) (local.get $checks))

  (func (export "guarded-first-use") (param $n i32) (result i32 i32)
    (local $sum i32)
    (if (i32.eqz (local.get $n)) (then (return (i32.const 0) (i32.const 0))))
    (if (i32.eqz (global.get $initialized)) (then (call $initialize)))
    (loop $again
      (local.set $sum (i32.add (local.get $sum) (global.get $value)))
      (local.set $n (i32.sub (local.get $n) (i32.const 1)))
      (br_if $again (local.get $n)))
    (local.get $sum) (i32.const 1))

  (func (export "proven-initialized") (param $n i32) (result i32 i32)
    (local $sum i32)
    (if (i32.eqz (local.get $n)) (then (return (i32.const 0) (i32.const 0))))
    (loop $again
      (local.set $sum (i32.add (local.get $sum) (global.get $value)))
      (local.set $n (i32.sub (local.get $n) (i32.const 1)))
      (br_if $again (local.get $n)))
    (local.get $sum) (i32.const 0)))
