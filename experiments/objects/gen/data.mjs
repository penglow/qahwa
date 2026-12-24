// Arrays, boxing, strings and class initialization checks.
const range = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join("\n");
const cases = [];
const ACC = "(local.get $acc)";

// ---- arrays: 1024 elements, index = n & 1023
const H = "(field $cid i32) (field $hash (mut i32))";
const arrays = `
(type $i8 (array (mut i8))) (type $i16 (array (mut i16))) (type $i32 (array (mut i32))) (type $i64 (array (mut i64))) (type $f64 (array (mut f64)))
(rec (type $O (sub (struct ${H})))
 (type $A (sub $O (struct ${H} (field $x (mut i32)))))
 (type $B (sub final $A (struct ${H} (field $x (mut i32)))))
 (type $Int (sub final $O (struct ${H} (field $v i32)))))
(type $refs (array (mut (ref null $O)))) (type $refsA (array (mut (ref null $A)))) (type $anys (array (mut (ref null eq))))
(type $JInts (sub final $O (struct ${H} (field $data (ref $i32)))))
(type $JRefs (sub final $O (struct ${H} (field $lo i32) (field $span i32) (field $data (ref $refs)))))
(global $gi8 (mut (ref null $i8)) (ref.null $i8)) (global $gi16 (mut (ref null $i16)) (ref.null $i16)) (global $gi32 (mut (ref null $i32)) (ref.null $i32))
(global $gi64 (mut (ref null $i64)) (ref.null $i64)) (global $gf64 (mut (ref null $f64)) (ref.null $f64))
(global $grefs (mut (ref null $refs)) (ref.null $refs)) (global $grefsA (mut (ref null $refsA)) (ref.null $refsA))
(global $gints (mut (ref null $JInts)) (ref.null $JInts)) (global $gjrefs (mut (ref null $JRefs)) (ref.null $JRefs)) (global $gobjs (mut (ref null $JRefs)) (ref.null $JRefs))
(global $cache (mut (ref null $refs)) (ref.null $refs)) (global $boxes (mut (ref null $refs)) (ref.null $refs)) (global $i31s (mut (ref null $anys)) (ref.null $anys))
(global $typedCache (ref $typedInts) (array.new $typedInts (struct.new $Int (i32.const 9) (i32.const 0) (i32.const 1)) (i32.const 256)))
(type $typedInts (array (ref $Int)))
(global $keep (mut (ref null $O)) (ref.null $O)) (global $keepAny (mut (ref null eq)) (ref.null none))
(global $keepArr (mut (ref null $i32)) (ref.null $i32)) (global $keepJ (mut (ref null $JInts)) (ref.null $JInts)) (global $keep16 (mut (ref null $i16)) (ref.null $i16))
(global $i32arr (mut i32) (i32.const 0))
(func $setup (local $i i32)
  (global.set $gi8 (array.new $i8 (i32.const 1) (i32.const 1024))) (global.set $gi16 (array.new $i16 (i32.const 1) (i32.const 1024)))
  (global.set $gi32 (array.new $i32 (i32.const 1) (i32.const 1024))) (global.set $gi64 (array.new $i64 (i64.const 1) (i32.const 1024)))
  (global.set $gf64 (array.new $f64 (f64.const 1) (i32.const 1024)))
  (global.set $gints (struct.new $JInts (i32.const 1) (i32.const 0) (ref.as_non_null (global.get $gi32))))
  (global.set $grefs (array.new_default $refs (i32.const 1024))) (global.set $grefsA (array.new_default $refsA (i32.const 1024)))
  (global.set $gjrefs (struct.new $JRefs (i32.const 1) (i32.const 0) (i32.const 5) (i32.const 3) (ref.as_non_null (global.get $grefs))))
  (global.set $gobjs (struct.new $JRefs (i32.const 1) (i32.const 0) (i32.const 0) (i32.const -1) (ref.as_non_null (global.get $grefs))))
  (global.set $cache (array.new_default $refs (i32.const 256))) (global.set $boxes (array.new_default $refs (i32.const 1024))) (global.set $i31s (array.new_default $anys (i32.const 1024)))
  (loop $l
    (array.set $refs (global.get $grefs) (local.get $i) (struct.new $B (i32.const 6) (i32.const 0) (i32.const 1)))
    (array.set $refsA (global.get $grefsA) (local.get $i) (struct.new $B (i32.const 6) (i32.const 0) (i32.const 1)))
    (array.set $refs (global.get $boxes) (local.get $i) (struct.new $Int (i32.const 9) (i32.const 0) (local.get $i)))
    (array.set $anys (global.get $i31s) (local.get $i) (ref.i31 (local.get $i)))
    (array.set $refs (global.get $cache) (i32.and (local.get $i) (i32.const 255)) (struct.new $Int (i32.const 9) (i32.const 0) (local.get $i)))
    (br_if $l (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const 1024)))))
(start $setup)
(func $fallback (param i32) (result (ref eq)) (struct.new $Int (i32.const 9) (i32.const 0) (local.get 0)))`;
const locals = `(local $acc i32) (local $i i32) (local $j i32) (local $ai32 (ref null $i32)) (local $r (ref null $O)) (local $refs (ref null $refs)) (local $refsA (ref null $refsA)) (local $jr (ref null $JRefs)) (local $ji (ref null $JInts)) (local $e (ref null eq))
  (local.set $ai32 (global.get $gi32)) (local.set $refs (global.get $grefs)) (local.set $refsA (global.get $grefsA)) (local.set $ji (global.get $gints))`;
const mod = (body, base, pre = "", mask = 1023) => `(module ${arrays}
 ${["fn", "base"].map((f) => `(func (export "${f}") (param $n i32) (result i32) ${locals} ${pre}
   (local.set $r (array.get $refs (local.get $refs) (i32.const 0)))
   (loop $l (local.set $i (i32.and (local.get $n) (i32.const ${mask}))) (local.set $acc ${f === "fn" ? body : base})
     (br_if $l (local.tee $n (i32.sub (local.get $n) (i32.const 1))))) (local.get $acc))`).join("\n")})`;
const I = "(local.get $i)";
const plain = `(i32.add ${ACC} ${I})`;
const one = (group, name, code, { base = plain, pre, mask, per } = {}) => cases.push({ group, name, wat: mod(code, base, pre, mask), benches: [{ fn: "fn", base: "base", per }] });
const add = (x) => `(i32.add ${ACC} ${x})`;
const then = (stmt) => `(block (result i32) ${stmt} ${plain})`;

one("array read", "int[] as bare array", add(`(array.get $i32 (local.get $ai32) ${I})`));
one("array read", "int[] wrapped, data loaded each time", add(`(array.get $i32 (struct.get $JInts $data (local.get $ji)) ${I})`));
one("array read", "byte[]", add(`(array.get_s $i8 (global.get $gi8) ${I})`));
one("array read", "char[]", add(`(array.get_u $i16 (global.get $gi16) ${I})`));
one("array read", "double[]", add(`(i32.trunc_sat_f64_s (array.get $f64 (global.get $gf64) ${I}))`), { base: add("(i32.trunc_sat_f64_s (f64.convert_i32_s (local.get $i)))") });
one("array read", "wrapped length", add("(array.len (struct.get $JInts $data (local.get $ji)))"));
one("array read", "A[] as array of Object, no cast", add(`(struct.get $O $cid (array.get $refs (local.get $refs) ${I}))`));
one("array read", "A[] as array of Object, ref.cast, field", add(`(struct.get $A $x (ref.cast (ref $A) (array.get $refs (local.get $refs) ${I})))`));
one("array read", "A[] as its own array type, field", add(`(struct.get $A $x (array.get $refsA (local.get $refsA) ${I}))`));

one("array write", "int[] as bare array", then(`(array.set $i32 (local.get $ai32) ${I} (local.get $n))`));
one("array write", "Object[], no store check", then(`(array.set $refs (local.get $refs) ${I} (local.get $r))`));
const store = (arr, check) => then(`(local.set $jr (global.get ${arr})) ${check} (array.set $refs (struct.get $JRefs $data (local.get $jr)) ${I} (local.get $r))`);
one("array write", "wrapped, no store check", store("$gjrefs", ""));
one("array write", "wrapped, store check by class id range", store("$gjrefs", `(if (ref.is_null (local.get $r)) (then) (else
  (if (i32.ge_u (i32.sub (struct.get $O $cid (local.get $r)) (struct.get $JRefs $lo (local.get $jr))) (struct.get $JRefs $span (local.get $jr))) (then (unreachable)))))`));

for (const n of [0, 16, 256]) {
  one("array allocate", `int[${n}] bare`, then(`(global.set $keepArr (array.new_default $i32 (i32.const ${n})))`), {});
  one("array allocate", `int[${n}] wrapped`, then(`(global.set $keepJ (struct.new $JInts (i32.const 1) (i32.const 0) (array.new_default $i32 (i32.const ${n}))))`), {});
}
for (const n of [8, 64, 1024]) {
  one("array copy", `char[${n}] array.copy`, then(`(array.copy $i16 $i16 (global.get $keep16) (i32.const 0) (global.get $gi16) (i32.const 0) (i32.const ${n}))`), { pre: "(global.set $keep16 (array.new_default $i16 (i32.const 1024)))" });
  one("array copy", `char[${n}] loop`, then(`(local.set $j (i32.const 0)) (loop $c (array.set $i16 (global.get $keep16) (local.get $j) (array.get_u $i16 (global.get $gi16) (local.get $j)))
    (br_if $c (i32.lt_u (local.tee $j (i32.add (local.get $j) (i32.const 1))) (i32.const ${n}))))`), { pre: "(global.set $keep16 (array.new_default $i16 (i32.const 1024)))" });
}

// ---- boxing. The value boxed is i & mask: mask 127 always hits the Integer cache.
const small = { mask: 127 };
const cacheGet = (v) => `(array.get $refs (global.get $cache) (i32.add ${v} (i32.const 128)))`;
const boxed = (v) => `(if (result (ref null $O)) (i32.lt_u (i32.add ${v} (i32.const 128)) (i32.const 256)) (then ${cacheGet(v)}) (else (struct.new $Int (i32.const 9) (i32.const 0) ${v})))`;
const keepBase = then("(global.set $keep (local.get $r))");
one("box", "Integer always allocated", then(`(global.set $keep (struct.new $Int (i32.const 9) (i32.const 0) ${I}))`), { ...small, base: keepBase });
one("box", "Integer cache, hit", then(`(global.set $keep ${boxed(I)})`), { ...small, base: keepBase });
one("box", "Integer cache, miss", then(`(global.set $keep ${boxed("(i32.or (local.get $i) (i32.const 1024))")})`), { ...small, base: keepBase });
one("box", "i31ref, allocate above 31 bits (breaks ==)", then(`(global.set $keepAny (if (result (ref eq)) (i32.eq (i32.shr_s (i32.shl ${I} (i32.const 1)) (i32.const 1)) ${I}) (then (ref.i31 ${I})) (else (call $fallback ${I}))))`), { ...small, base: then("(global.set $keepAny (local.get $r))") });
one("unbox from Object[]", "ref.cast to final Integer + get", add(`(struct.get $Int $v (ref.cast (ref $Int) (array.get $refs (local.get $refs) ${I})))`), { pre: "(local.set $refs (global.get $boxes))", base: add(`(struct.get $O $hash (array.get $refs (local.get $refs) ${I}))`) });
one("unbox from Object[]", "class id check, ref.cast + get", add(`(if (result i32) (i32.eq (struct.get $O $cid (local.tee $r (array.get $refs (local.get $refs) ${I}))) (i32.const 9)) (then (struct.get $Int $v (ref.cast (ref $Int) (local.get $r)))) (else (unreachable)))`), { pre: "(local.set $refs (global.get $boxes))", base: add(`(struct.get $O $hash (array.get $refs (local.get $refs) ${I}))`) });
one("unbox from Object[]", "i31ref with struct fallback", add(`(if (result i32) (ref.test (ref i31) (local.tee $e (array.get $anys (global.get $i31s) ${I}))) (then (i31.get_s (ref.cast (ref i31) (local.get $e)))) (else (struct.get $Int $v (ref.cast (ref $Int) (local.get $e)))))`), { base: add(`(ref.is_null (array.get $anys (global.get $i31s) ${I}))`) });

// ---- class initialization: 16 copies per iteration, because one check is far below a nanosecond
const U = 16;
const cl = (name, code, base) => cases.push({ group: "class initialization", name, wat: `(module
  (type $V (func)) (global $static (mut i32) (i32.const 1)) (global $pending (mut i32) (i32.const 1))
  (global $fn (mut (ref $V)) (ref.func $nop)) (elem declare func $nop)
  (func $nop (type $V)) (func $clinit (global.set $pending (i32.const 0)))
  (func $clinitGuarded (if (i32.eqz (global.get $pending)) (then (return))) (global.set $pending (i32.const 0)))
  (func $method (param i32) (result i32) (i32.add (local.get 0) (i32.const 1)))
  (func $methodChecked (param i32) (result i32) (if (global.get $pending) (then (call $clinit))) (i32.add (local.get 0) (i32.const 1)))
  (type $gc (struct)) ;; makes this a GC module, as every module Qahwa emits will be
  (start $clinitGuarded)
  ${["fn", "base"].map((f) => `(func (export "${f}") (param $n i32) (result i32) (local $acc i32)
    (loop $l ${range(U, () => (f === "fn" ? code : base))} (br_if $l (local.tee $n (i32.sub (local.get $n) (i32.const 1))))) (local.get $acc))`).join("\n")})`, benches: [{ fn: "fn", base: "base", per: U }] });
const read = `(local.set $acc (i32.add ${ACC} (global.get $static)))`;
cl("static field read, no check", read, `(local.set $acc (i32.add ${ACC} (local.get $n)))`);
cl("cost of an inline flag check", `(if (global.get $pending) (then (call $clinit))) ${read}`, read);
cl("cost of calling a guarded clinit (J2CL)", `(call $clinitGuarded) ${read}`, read);
cl("cost of a call_ref redirected to a no-op", `(call_ref $V (global.get $fn)) ${read}`, read);
cl("static method call, no check", `(local.set $acc (call $method ${ACC}))`, `(local.set $acc (i32.add ${ACC} (i32.const 1)))`);
cl("cost of a flag check inside a static method", `(local.set $acc (call $methodChecked ${ACC}))`, `(local.set $acc (call $method ${ACC}))`);
export { cases };
