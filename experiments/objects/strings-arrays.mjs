// B3 and B4: array.copy scaling, array and boxing layouts, and four String layouts.
// Usage: [APPENDS=10000] node experiments/objects/strings-arrays.mjs [--verify-only]
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const self = fileURLToPath(import.meta.url);
const root = join(dirname(self), "../..");
const loop = (name, body, locals = "") => `(func (export "${name}") (param $n i32) (result i32) (local $acc i32) (local $i i32) ${locals}
  (loop $l (local.set $i (i32.and (local.get $n) (i32.const 127))) ${body}
    (br_if $l (local.tee $n (i32.sub (local.get $n) (i32.const 1))))) (local.get $acc))`;
const add = (x) => `(local.set $acc (i32.add (local.get $acc) ${x}))`;
const I = "(local.get $i)";
const modules = {};
const appends = Number(process.env.APPENDS ?? 1000);

// ---- array.copy: the source alternates between two arrays so a copy that did nothing would be seen
const lengths = [0, 8, 64, 256, 1024, 4096, 16384];
const cap = 16400;
modules.copy = {
  wat: `(module (type $U (array (mut i16)))
  (global $p (mut (ref null $U)) (ref.null $U)) (global $q (mut (ref null $U)) (ref.null $U)) (global $d (mut (ref null $U)) (ref.null $U))
  (func (export "reset") (local $i i32)
    (global.set $p (array.new_default $U (i32.const ${cap}))) (global.set $q (array.new_default $U (i32.const ${cap}))) (global.set $d (array.new_default $U (i32.const ${cap})))
    (loop $l (array.set $U (global.get $p) ${I} (i32.add (i32.mul ${I} (i32.const 7)) (i32.const 1))) (array.set $U (global.get $q) ${I} (i32.add (i32.mul ${I} (i32.const 13)) (i32.const 2)))
      (br_if $l (i32.lt_u (local.tee $i (i32.add ${I} (i32.const 1))) (i32.const ${cap})))))
  (func (export "unit") (param i32) (result i32) (array.get_u $U (global.get $d) (local.get 0)))
  ${lengths.flatMap((n) => [[0, 0], [3, 2]].map(([to, from]) => loop(`copy ${n} units, offsets ${to} and ${from}`,
    `(array.copy $U $U (global.get $d) (i32.const ${to}) (select (result (ref null $U)) (global.get $p) (global.get $q) (i32.and (local.get $n) (i32.const 1))) (i32.const ${from}) (i32.const ${n}))`))).join("\n")})`,
  verify(e) {
    for (const n of lengths) for (const [to, from] of [[0, 0], [3, 2]]) for (const times of [1, 2]) {
      e.reset();
      // The last iteration has n = 1, so it copies from p.
      e[`copy ${n} units, offsets ${to} and ${from}`](times);
      for (let i = 0; i < cap; i++) {
        const want = i >= to && i < to + n ? ((i - to + from) * 7 + 1) & 0xffff : 0;
        if (e.unit(i) !== want) throw new Error(`copy ${n} at ${i}: ${e.unit(i)} instead of ${want}`);
      }
    }
  },
};

// ---- arrays and boxes. Class ids: Object 0, A 1, B 2 (extends A), Integer 9. $lo and $span describe the element type.
const box = (v) => `(struct.new $Int (i32.const 9) (i32.const 0) ${v})`;
const get = (idx) => `(array.get $R (struct.get $JR $data (local.get $a)) ${idx})`;
modules.arrays = {
  wat: `(module
  (type $I32 (array (mut i32)))
  (rec (type $O (sub (struct (field $cid i32) (field $hash (mut i32)))))
    (type $B (sub final $O (struct (field $cid i32) (field $hash (mut i32)) (field $x (mut i32)))))
    (type $Int (sub final $O (struct (field $cid i32) (field $hash (mut i32)) (field $v i32)))))
  (type $R (array (mut (ref null $O))))
  (type $E (array (mut (ref null eq))))
  (type $JI (sub final $O (struct (field $cid i32) (field $hash (mut i32)) (field $data (ref $I32)))))
  (type $JR (sub final $O (struct (field $cid i32) (field $hash (mut i32)) (field $lo i32) (field $span i32) (field $data (ref $R)))))
  (tag $ase)
  (global $bare (mut (ref null $I32)) (ref.null $I32)) (global $ints (mut (ref null $JI)) (ref.null $JI))
  (global $as (mut (ref null $JR)) (ref.null $JR)) (global $objs (mut (ref null $JR)) (ref.null $JR)) (global $boxes (mut (ref null $JR)) (ref.null $JR))
  (global $cache (mut (ref null $R)) (ref.null $R)) (global $eqs (mut (ref null $E)) (ref.null $E))
  (global $b (mut (ref null $O)) (ref.null $O)) (global $keep (mut (ref null $O)) (ref.null $O)) (global $keepE (mut (ref null eq)) (ref.null eq))
  (func $jr (param $lo i32) (param $span i32) (result (ref $JR)) (struct.new $JR (i32.const 5) (i32.const 0) (local.get $lo) (local.get $span) (array.new_default $R (i32.const 128))))
  (func $setup (local $i i32)
    (global.set $bare (array.new_default $I32 (i32.const 128)))
    (global.set $ints (struct.new $JI (i32.const 4) (i32.const 0) (ref.as_non_null (global.get $bare))))
    (global.set $as (call $jr (i32.const 1) (i32.const 2))) (global.set $objs (call $jr (i32.const 0) (i32.const -1))) (global.set $boxes (call $jr (i32.const 9) (i32.const 1)))
    (global.set $cache (array.new_default $R (i32.const 256))) (global.set $eqs (array.new_default $E (i32.const 128)))
    (global.set $b (struct.new $B (i32.const 2) (i32.const 0) (i32.const 77)))
    (loop $l (if (i32.lt_u ${I} (i32.const 128)) (then
        (array.set $I32 (global.get $bare) ${I} (i32.mul ${I} (i32.const 3)))
        (array.set $R (struct.get $JR $data (global.get $as)) ${I} (struct.new $B (i32.const 2) (i32.const 0) (i32.mul ${I} (i32.const 3))))
        (array.set $R (struct.get $JR $data (global.get $boxes)) ${I} ${box(`(i32.mul ${I} (i32.const 3))`)})
        (array.set $E (global.get $eqs) ${I} (ref.i31 (i32.mul ${I} (i32.const 3))))))
      (array.set $R (global.get $cache) ${I} ${box(`(i32.sub ${I} (i32.const 128))`)})
      (br_if $l (i32.lt_u (local.tee $i (i32.add ${I} (i32.const 1))) (i32.const 256)))))
  (start $setup)
  (func $store (param $a (ref null $JR)) (param $i i32) (param $v (ref null $O))
    (if (ref.is_null (local.get $v)) (then) (else (if (i32.ge_u (i32.sub (struct.get $O $cid (local.get $v)) (struct.get $JR $lo (local.get $a))) (struct.get $JR $span (local.get $a))) (then (throw $ase)))))
    (array.set $R (struct.get $JR $data (local.get $a)) (local.get $i) (local.get $v)))
  (func $valueOf (param $v i32) (result (ref null $O))
    (if (i32.lt_u (i32.add (local.get $v) (i32.const 128)) (i32.const 256)) (then (return (array.get $R (global.get $cache) (i32.add (local.get $v) (i32.const 128))))))
    ${box("(local.get $v)")})
  (func (export "tryStore") (param $which i32) (result i32)
    (block $caught (try_table (catch $ase $caught) (call $store (if (result (ref null $JR)) (local.get $which) (then (global.get $boxes)) (else (global.get $as))) (i32.const 127) (global.get $b))) (return (i32.const 1))) (i32.const 0))
  (func (export "tryStoreNull") (result i32) (call $store (global.get $boxes) (i32.const 127) (ref.null $O)) (ref.is_null (array.get $R (struct.get $JR $data (global.get $boxes)) (i32.const 127))))
  (func (export "sameBox") (param i32) (result i32) (ref.eq (call $valueOf (local.get 0)) (call $valueOf (local.get 0))))
  (func (export "unbox") (param i32) (result i32) (struct.get $Int $v (ref.cast (ref $Int) (call $valueOf (local.get 0)))))
  ${loop("empty loop", add(I))}
  ${loop("int[] read, bare array in a local", add(`(array.get $I32 (local.get $d) ${I})`), "(local $d (ref null $I32)) (local.set $d (global.get $bare))")}
  ${loop("int[] read, wrapper in a local", add(`(array.get $I32 (struct.get $JI $data (local.get $a)) ${I})`), "(local $a (ref null $JI)) (local.set $a (global.get $ints))")}
  ${loop("A[] read, stored as Object, ref.cast, field", add(`(struct.get $B $x (ref.cast (ref $B) ${get(I)}))`), "(local $a (ref null $JR)) (local.set $a (global.get $as))")}
  ${loop("A[] read, stored as Object, id only", add(`(struct.get $O $cid ${get(I)})`), "(local $a (ref null $JR)) (local.set $a (global.get $as))")}
  ${loop("reference store, no element check", `(array.set $R (struct.get $JR $data (local.get $a)) ${I} (local.get $v))`, "(local $a (ref null $JR)) (local $v (ref null $O)) (local.set $a (global.get $objs)) (local.set $v (global.get $b))")}
  ${loop("reference store, inline class id range check", `(if (ref.is_null (local.get $v)) (then) (else (if (i32.ge_u (i32.sub (struct.get $O $cid (local.get $v)) (struct.get $JR $lo (local.get $a))) (struct.get $JR $span (local.get $a))) (then (throw $ase)))))
    (array.set $R (struct.get $JR $data (local.get $a)) ${I} (local.get $v))`, "(local $a (ref null $JR)) (local $v (ref null $O)) (local.set $a (global.get $objs)) (local.set $v (global.get $b))")}
  ${loop("reference store, check in a shared function", `(call $store (local.get $a) ${I} (local.get $v))`, "(local $a (ref null $JR)) (local $v (ref null $O)) (local.set $a (global.get $objs)) (local.set $v (global.get $b))")}
  ${loop("box, always allocate", `(global.set $keep ${box(I)})`)}
  ${loop("box, valueOf call, cache hit", `(global.set $keep (call $valueOf ${I}))`)}
  ${loop("box, valueOf call, cache miss", `(global.set $keep (call $valueOf (i32.add ${I} (i32.const 1000))))`)}
  ${loop("box, i31ref", `(global.set $keepE (ref.i31 ${I}))`)}
  ${loop("unbox from T[], ref.cast and get", add(`(struct.get $Int $v (ref.cast (ref $Int) ${get(I)}))`), "(local $a (ref null $JR)) (local.set $a (global.get $boxes))")}
  ${loop("unbox from T[], i31ref with fallback to a struct", add(`(if (result i32) (ref.test (ref i31) (local.tee $v (array.get $E (local.get $a) ${I}))) (then (i31.get_s (ref.cast (ref i31) (local.get $v)))) (else (struct.get $Int $v (ref.cast (ref $Int) (local.get $v)))))`), "(local $a (ref null $E)) (local $v (ref null eq)) (local.set $a (global.get $eqs))")}
  )`,
  verify(e) {
    const sum = (n, f) => { let s = 0; for (let i = n; i > 0; i--) s += f(i & 127); return s; };
    for (const name of ["int[] read, bare array in a local", "int[] read, wrapper in a local", "A[] read, stored as Object, ref.cast, field",
      "unbox from T[], ref.cast and get", "unbox from T[], i31ref with fallback to a struct"]) assert.equal(e[name](300), sum(300, (i) => 3 * i), name);
    assert.deepEqual([e.tryStore(0), e.tryStore(1), e.tryStoreNull()], [1, 0, 1]);
    assert.deepEqual([-129, -128, 0, 127, 128].map(e.sameBox), [0, 1, 1, 1, 0]);
    for (const v of [-(2 ** 31), -129, -128, 0, 127, 128, 2 ** 31 - 1]) assert.equal(e.unbox(v), v);
    // tryStoreNull changed the last box; put the arrays back through a fresh instance (see the child).
  },
};

// ---- Strings. Same operations over four layouts; inputs are ASCII text of 16 and 256 units.
const text = (n, k) => Array.from({ length: n }, (_, i) => String.fromCharCode(97 + (i * k + (i >> 4)) % 26)).join("");
const layouts = {
  i16: {
    fields: "(field $u (ref $U))", imports: "",
    make: (d) => `(struct.new $S (i32.const 3) (i32.const 0) ${d})`,
    len: "(array.len (struct.get $S $u (local.get $s)))",
    unit: "(array.get_u $U (struct.get $S $u (local.get $s)) (local.get $i))",
    hash: `(local $d (ref null $U)) (local $h i32) (local $i i32) (local $n i32) (local.set $d (struct.get $S $u (local.get $s))) (local.set $n (array.len (local.get $d)))
      (block $x (loop $l (br_if $x (i32.ge_s (local.get $i) (local.get $n))) (local.set $h (i32.add (i32.mul (local.get $h) (i32.const 31)) (array.get_u $U (local.get $d) (local.get $i)))) (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l))) (local.get $h)`,
    eq: `(local $a (ref null $U)) (local $b (ref null $U)) (local $i i32) (local.set $a (struct.get $S $u (local.get $s))) (local.set $b (struct.get $S $u (local.get $t)))
      (if (i32.ne (local.tee $i (array.len (local.get $a))) (array.len (local.get $b))) (then (return (i32.const 0))))
      (loop $l (if (i32.eqz (local.get $i)) (then (return (i32.const 1)))) (local.set $i (i32.sub (local.get $i) (i32.const 1)))
        (br_if $l (i32.eq (array.get_u $U (local.get $a) (local.get $i)) (array.get_u $U (local.get $b) (local.get $i))))) (i32.const 0)`,
    cat: `(local $a (ref null $U)) (local $b (ref null $U)) (local $d (ref null $U)) (local $m i32) (local $k i32) (local.set $a (struct.get $S $u (local.get $s))) (local.set $b (struct.get $S $u (local.get $t)))
      (local.set $m (array.len (local.get $a))) (local.set $k (array.len (local.get $b))) (local.set $d (array.new_default $U (i32.add (local.get $m) (local.get $k))))
      (array.copy $U $U (local.get $d) (i32.const 0) (local.get $a) (i32.const 0) (local.get $m)) (array.copy $U $U (local.get $d) (local.get $m) (local.get $b) (i32.const 0) (local.get $k))
      (struct.new $S (i32.const 3) (i32.const 0) (ref.as_non_null (local.get $d)))`,
  },
  "i8 and i16": {
    // Latin-1 text in $b, anything else in $u. The operations below keep both paths; the inputs take the Latin-1 path.
    fields: "(field $b (ref null $B)) (field $u (ref null $U))", imports: "",
    make: (d) => `(struct.new $S (i32.const 3) (i32.const 0) (call $narrow ${d}) (ref.null $U))`,
    len: "(if (result i32) (ref.is_null (struct.get $S $b (local.get $s))) (then (array.len (struct.get $S $u (local.get $s)))) (else (array.len (struct.get $S $b (local.get $s)))))",
    unit: "(if (result i32) (ref.is_null (struct.get $S $b (local.get $s))) (then (array.get_u $U (struct.get $S $u (local.get $s)) (local.get $i))) (else (array.get_u $B (struct.get $S $b (local.get $s)) (local.get $i))))",
    hash: `(local $d (ref null $B)) (local $h i32) (local $i i32) (local $n i32) (if (ref.is_null (local.tee $d (struct.get $S $b (local.get $s)))) (then (unreachable))) (local.set $n (array.len (local.get $d)))
      (block $x (loop $l (br_if $x (i32.ge_s (local.get $i) (local.get $n))) (local.set $h (i32.add (i32.mul (local.get $h) (i32.const 31)) (array.get_u $B (local.get $d) (local.get $i)))) (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l))) (local.get $h)`,
    eq: `(local $a (ref null $B)) (local $b (ref null $B)) (local $i i32) (local.set $a (struct.get $S $b (local.get $s))) (local.set $b (struct.get $S $b (local.get $t)))
      (if (i32.or (ref.is_null (local.get $a)) (ref.is_null (local.get $b))) (then (unreachable)))
      (if (i32.ne (local.tee $i (array.len (local.get $a))) (array.len (local.get $b))) (then (return (i32.const 0))))
      (loop $l (if (i32.eqz (local.get $i)) (then (return (i32.const 1)))) (local.set $i (i32.sub (local.get $i) (i32.const 1)))
        (br_if $l (i32.eq (array.get_u $B (local.get $a) (local.get $i)) (array.get_u $B (local.get $b) (local.get $i))))) (i32.const 0)`,
    cat: `(local $a (ref null $B)) (local $b (ref null $B)) (local $d (ref null $B)) (local $m i32) (local $k i32) (local.set $a (struct.get $S $b (local.get $s))) (local.set $b (struct.get $S $b (local.get $t)))
      (if (i32.or (ref.is_null (local.get $a)) (ref.is_null (local.get $b))) (then (unreachable)))
      (local.set $m (array.len (local.get $a))) (local.set $k (array.len (local.get $b))) (local.set $d (array.new_default $B (i32.add (local.get $m) (local.get $k))))
      (array.copy $B $B (local.get $d) (i32.const 0) (local.get $a) (i32.const 0) (local.get $m)) (array.copy $B $B (local.get $d) (local.get $m) (local.get $b) (i32.const 0) (local.get $k))
      (struct.new $S (i32.const 3) (i32.const 0) (local.get $d) (ref.null $U))`,
  },
  "JS builtins": {
    fields: "(field $e (ref extern))",
    imports: `(import "wasm:js-string" "fromCharCodeArray" (func $from (param (ref null $U) i32 i32) (result (ref extern))))
      (import "wasm:js-string" "charCodeAt" (func $at (param externref i32) (result i32))) (import "wasm:js-string" "length" (func $jlen (param externref) (result i32)))
      (import "wasm:js-string" "equals" (func $jeq (param externref externref) (result i32))) (import "wasm:js-string" "concat" (func $jcat (param externref externref) (result (ref extern))))`,
    make: (d) => `(call $wrap ${d})`,
    len: "(call $jlen (struct.get $S $e (local.get $s)))",
    unit: "(call $at (struct.get $S $e (local.get $s)) (local.get $i))",
    hash: `(local $h i32) (local $i i32) (local $n i32) (local.set $n (call $jlen (struct.get $S $e (local.get $s))))
      (block $x (loop $l (br_if $x (i32.ge_s (local.get $i) (local.get $n))) (local.set $h (i32.add (i32.mul (local.get $h) (i32.const 31)) (call $at (struct.get $S $e (local.get $s)) (local.get $i)))) (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l))) (local.get $h)`,
    eq: "(call $jeq (struct.get $S $e (local.get $s)) (struct.get $S $e (local.get $t)))",
    cat: "(struct.new $S (i32.const 3) (i32.const 0) (call $jcat (struct.get $S $e (local.get $s)) (struct.get $S $e (local.get $t))))",
  },
};
const helpers = {
  "i8 and i16": `(func $narrow (param $u (ref null $U)) (result (ref $B)) (local $d (ref null $B)) (local $i i32) (local.set $d (array.new_default $B (array.len (local.get $u))))
    (block $x (loop $l (br_if $x (i32.ge_u (local.get $i) (array.len (local.get $u)))) (array.set $B (local.get $d) (local.get $i) (array.get_u $U (local.get $u) (local.get $i))) (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l))) (ref.as_non_null (local.get $d)))`,
  "JS builtins": "(func $wrap (param $u (ref $U)) (result (ref $S)) (struct.new $S (i32.const 3) (i32.const 0) (call $from (local.get $u) (i32.const 0) (array.len (local.get $u)))))",
};
// Concatenation keeps the left string and copies nothing; the first use of the text joins the pieces.
const flat = (x) => x.replaceAll("(struct.get $S $u (local.get $s))", "(call $flat (local.get $s))").replaceAll("(struct.get $S $u (local.get $t))", "(call $flat (local.get $t))");
layouts["i16, delayed concat"] = {
  fields: "(field $u (mut (ref $U))) (field $n i32) (field $left (mut (ref null $S)))", imports: "",
  make: (d) => `(call $mk ${d})`,
  len: "(struct.get $S $n (local.get $s))",
  unit: flat(layouts.i16.unit), hash: flat(layouts.i16.hash), eq: flat(layouts.i16.eq),
  cat: `(struct.new $S (i32.const 3) (i32.const 0) (call $flat (local.get $t)) (i32.add (struct.get $S $n (local.get $s)) (struct.get $S $n (local.get $t))) (local.get $s))`,
};
helpers["i16, delayed concat"] = `(func $mk (param $d (ref $U)) (result (ref $S)) (struct.new $S (i32.const 3) (i32.const 0) (local.get $d) (array.len (local.get $d)) (ref.null $S)))
  (func $flat (param $s (ref null $S)) (result (ref $U)) (if (ref.is_null (struct.get $S $left (local.get $s))) (then) (else (call $join (local.get $s)))) (struct.get $S $u (local.get $s)))
  (func $join (param $s (ref null $S)) (local $d (ref $U)) (local $at i32) (local $p (ref null $S)) (local $k i32)
    (local.set $d (array.new_default $U (local.tee $at (struct.get $S $n (local.get $s))))) (local.set $p (local.get $s))
    (loop $l (local.set $k (array.len (struct.get $S $u (local.get $p)))) (local.set $at (i32.sub (local.get $at) (local.get $k)))
      (array.copy $U $U (local.get $d) (local.get $at) (struct.get $S $u (local.get $p)) (i32.const 0) (local.get $k))
      (br_if $l (i32.eqz (ref.is_null (local.tee $p (struct.get $S $left (local.get $p)))))))
    (struct.set $S $u (local.get $s) (local.get $d)) (struct.set $S $left (local.get $s) (ref.null $S)))`;
const sizes = [16, 256];
for (const [name, L] of Object.entries(layouts)) for (const size of sizes) {
  const [a, b] = [text(size, 7), text(size, 11)];
  const seg = (s) => `"${[...s].map((c) => c + "\\00").join("")}"`;
  const lit = (k) => `(array.new_data $U ${k} (i32.const 0) (i32.const ${size}))`;
  modules[`${name}, ${size}`] = {
    builtins: name === "JS builtins",
    wat: `(module (type $U (array (mut i16))) (type $B (array (mut i8)))
    ${L.imports}
    (type $S (struct (field $cid i32) (field $hash (mut i32)) ${L.fields}))
    (memory 1) (data $a ${seg(a)}) (data $b ${seg(b)})
    ${["s", "same", "t", "keep", "empty", "one"].map((g) => `(global $${g} (mut (ref null $S)) (ref.null $S))`).join(" ")}
    (global $buf (mut (ref null $U)) (ref.null $U))
    ${helpers[name] ?? ""}
    (func $len (param $s (ref null $S)) (result i32) ${L.len})
    (func $unit (param $s (ref null $S)) (param $i i32) (result i32) ${L.unit})
    (func $hash (param $s (ref null $S)) (result i32) ${L.hash})
    (func $eq (param $s (ref null $S)) (param $t (ref null $S)) (result i32) ${L.eq})
    (func $cat (param $s (ref null $S)) (param $t (ref null $S)) (result (ref $S)) ${L.cat})
    (func $setup (global.set $s ${L.make(lit("$a"))}) (global.set $same ${L.make(lit("$a"))}) (global.set $t ${L.make(lit("$b"))}) (global.set $empty ${L.make("(array.new_default $U (i32.const 0))")}) (global.set $one ${L.make("(array.new $U (i32.const 120) (i32.const 1))")}) (global.set $buf (array.new_default $U (i32.const ${size}))))
    (start $setup)
    (func $build (result (ref $S)) (local $i i32) (local $d (ref null $U)) (local.set $d (global.get $buf))
      (loop $l (array.set $U (local.get $d) (local.get $i) (i32.add (i32.const 97) (i32.and (local.get $i) (i32.const 15)))) (br_if $l (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (i32.const ${size}))))
      ${name.startsWith("i16") ? `(array.copy $U $U (local.tee $d (array.new_default $U (i32.const ${size}))) (i32.const 0) (global.get $buf) (i32.const 0) (i32.const ${size}))` : ""}
      ${L.make("(ref.as_non_null (local.get $d))")})
    (func $print (param $s (ref null $S)) (result i32) (local $i i32) (local $n i32) (local $c i32) (local.set $n (call $len (local.get $s)))
      (block $x (loop $l (br_if $x (i32.ge_u (local.get $i) (local.get $n))) (if (i32.ge_u (local.tee $c (call $unit (local.get $s) (local.get $i))) (i32.const 128)) (then (unreachable)))
        (i32.store8 (local.get $i) (local.get $c)) (local.set $i (i32.add (local.get $i) (i32.const 1))) (br $l))) (local.get $n))
    (func (export "unitS") (param i32) (result i32) (call $unit (global.get $s) (local.get 0)))
    (func (export "keepUnit") (param i32) (result i32) (call $unit (global.get $keep) (local.get 0)))
    (func (export "keepLen") (result i32) (call $len (global.get $keep)))
    (func (export "unequal") (result i32) (call $eq (global.get $s) (global.get $t)))
    (func (export "byte") (param i32) (result i32) (i32.load8_u (local.get 0)))
    ${loop("charAt call, one unit", add(`(call $unit (global.get $s) (i32.and ${I} (i32.const 15)))`))}
    ${loop("hashCode", add("(call $hash (global.get $s))"))}
    ${loop("equals, equal content", add("(call $eq (global.get $s) (global.get $same))"))}
    ${loop("concat two", "(global.set $keep (call $cat (global.get $s) (global.get $t)))")}
    ${loop("concat two, then hashCode", "(global.set $keep (call $cat (global.get $s) (global.get $t)))" + add("(call $hash (global.get $keep))"))}
    ${loop("build by char, then toString", "(global.set $keep (call $build))")}
    ${loop("copy to UTF-8 bytes in memory", add("(call $print (global.get $s))"))}
    ${size === 16 ? loop(`s = s + one char, ${appends} times, then hashCode`, `(global.set $keep (global.get $empty)) (local.set $j (i32.const ${appends}))
      (loop $m (global.set $keep (call $cat (global.get $keep) (global.get $one))) (br_if $m (local.tee $j (i32.sub (local.get $j) (i32.const 1))))) ${add("(call $hash (global.get $keep))")}`, "(local $j i32)") : ""}
    )`,
    verify(e) {
      const jhash = (s) => { let h = 0; for (const c of s) h = (Math.imul(h, 31) + c.charCodeAt(0)) | 0; return h; };
      const kept = () => String.fromCharCode(...Array.from({ length: e.keepLen() }, (_, i) => e.keepUnit(i)));
      for (let i = 0; i < size; i++) assert.equal(e.unitS(i), a.charCodeAt(i));
      assert.equal(e.hashCode(1), jhash(a));
      assert.equal(e["equals, equal content"](3), 3);
      assert.equal(e.unequal(), 0);
      e["concat two"](2); assert.equal(kept(), a + b);
      assert.equal(e["concat two, then hashCode"](1), jhash(a + b));
      e["build by char, then toString"](1);
      assert.equal(kept(), Array.from({ length: size }, (_, i) => String.fromCharCode(97 + (i & 15))).join(""));
      if (size === 16) assert.equal(e[`s = s + one char, ${appends} times, then hashCode`](1), jhash("x".repeat(appends)));
      assert.equal(e["copy to UTF-8 bytes in memory"](1), size);
      for (let i = 0; i < size; i++) assert.equal(e.byte(i), a.charCodeAt(i));
    },
  };
}

// ---- Creating one literal of 16 units, three encodings.
const lit16 = text(16, 7);
modules.literals = {
  wat: `(module (type $U (array (mut i16))) (type $S (struct (field i32) (field (mut i32)) (field (ref $U))))
  (data $wide "${[...lit16].map((c) => c + "\\00").join("")}") (data $all "${lit16}") (memory 1) (data (i32.const 0) "${lit16}")
  (global $keep (mut (ref null $S)) (ref.null $S))
  (func $widen (param $at i32) (param $n i32) (result (ref $U)) (local $d (ref null $U)) (local $i i32) (local.set $d (array.new_default $U (local.get $n)))
    (loop $l (array.set $U (local.get $d) (local.get $i) (i32.load8_u (i32.add (local.get $at) (local.get $i)))) (br_if $l (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (local.get $n)))) (ref.as_non_null (local.get $d)))
  (func (export "unit") (param i32) (result i32) (array.get_u $U (struct.get $S 2 (global.get $keep)) (local.get 0)))
  ${loop("literal, array.new_fixed", `(global.set $keep (struct.new $S (i32.const 3) (i32.const 0) (array.new_fixed $U 16 ${[...lit16].map((c) => `(i32.const ${c.charCodeAt(0)})`).join(" ")})))`)}
  ${loop("literal, array.new_data", "(global.set $keep (struct.new $S (i32.const 3) (i32.const 0) (array.new_data $U $wide (i32.const 0) (i32.const 16))))")}
  ${loop("literal, widened from bytes in memory", "(global.set $keep (struct.new $S (i32.const 3) (i32.const 0) (call $widen (i32.const 0) (i32.const 16))))")})`,
  verify(e) {
    for (const f of Object.keys(e).filter((k) => k.startsWith("literal"))) {
      e[f](1);
      for (let i = 0; i < 16; i++) assert.equal(e.unit(i), lit16.charCodeAt(i), f);
    }
  },
};

const internal = new Set(["reset", "unit", "tryStore", "tryStoreNull", "sameBox", "unbox", "unitS", "keepUnit", "keepLen", "unequal", "byte"]);
const [mode, dir] = process.argv.slice(2);
if (mode === "--child" || mode === "--check") {
  const isLiftoff = new Function("f", "return %IsLiftoffFunction(f)");
  const rows = [];
  for (const [index, [key, m]] of Object.entries(modules).entries()) {
    const module = new WebAssembly.Module(readFileSync(join(dir, `${index}.wasm`)), m.builtins ? { builtins: ["js-string"] } : undefined);
    const make = () => new WebAssembly.Instance(module, {}).exports;
    m.verify(make());
    if (mode === "--check") continue;
    const e = make();
    e.reset?.();
    for (const [name, fn] of Object.entries(e)) {
      if (internal.has(name)) continue;
      const time = (n) => { const t = performance.now(); fn(n); return performance.now() - t; };
      let n = 64;
      while (n > 1 && time(n) > 5) n >>= 1;
      while (time(n) < 0.7 && n < 1 << 23) n *= 2;
      time(n);
      const samples = Array.from({ length: 7 }, () => time(n) * 1e6 / n);
      if (!isLiftoff(fn)) throw new Error(`${name} left Liftoff`);
      rows.push({ key, name, samples });
    }
  }
  console.log(JSON.stringify({ rows, node: process.version, v8: process.versions.v8 }));
} else {
  const scratch = join(root, ".tools/objects");
  mkdirSync(scratch, { recursive: true });
  const out = mkdtempSync(join(scratch, "strings-arrays-"));
  const bytes = {};
  for (const [index, [key, m]] of Object.entries(modules).entries()) {
    writeFileSync(join(out, `${index}.wat`), m.wat);
    execFileSync(join(root, ".tools/bin/wasm-tools"), ["parse", join(out, `${index}.wat`), "-o", join(out, `${index}.wasm`)], { stdio: "inherit" });
    execFileSync(join(root, ".tools/bin/wasm-tools"), ["validate", join(out, `${index}.wasm`)], { stdio: "inherit" });
    bytes[key] = readFileSync(join(out, `${index}.wasm`)).length;
  }
  const child = (flag) => ["mise", "x", "node@22", "--", "node", "--liftoff-only", "--allow-natives-syntax", self, flag, out];
  const run = (cmd) => JSON.parse(execFileSync(cmd[0], cmd.slice(1), { encoding: "utf8", timeout: 240000 }));
  run(child("--check"));
  console.log(`${Object.keys(modules).length} modules validated and verified.`);
  // Size of a module that holds 100 different ASCII literals of 16 units, each behind its own lazy getter.
  const units = (k) => [...text(16, 7)].map((c, i) => i < 2 ? 97 + (i ? k % 26 : Math.floor(k / 26)) : c.charCodeAt(0));
  const ascii = (k) => String.fromCharCode(...units(k));
  const encodings = {
    "array.new_fixed": ["", (k) => `(array.new_fixed $U 16 ${units(k).map((c) => `(i32.const ${c})`).join(" ")})`],
    "array.new_data, 16-bit": [`(data $d "${Array.from({ length: 100 }, (_, k) => units(k).map((c) => String.fromCharCode(c) + "\\00").join("")).join("")}")`, (k) => `(array.new_data $U $d (i32.const ${32 * k}) (i32.const 16))`],
    "bytes, widened by a call": [`(memory 1) (data (i32.const 0) "${Array.from({ length: 100 }, (_, k) => ascii(k)).join("")}")
      (func $w (param i32 i32) (result (ref $U)) (unreachable))`, (k) => `(call $w (i32.const ${16 * k}) (i32.const 16))`],
  };
  const sizeLines = Object.entries(encodings).map(([name, [pre, make]], i) => {
    const wat = `(module (type $U (array (mut i16))) ${pre} ${Array.from({ length: 100 }, (_, k) => `(global $g${k} (mut (ref null $U)) (ref.null $U)) (func (result (ref null $U)) (if (ref.is_null (global.get $g${k})) (then (global.set $g${k} ${make(k)}))) (global.get $g${k}))`).join("\n")})`;
    writeFileSync(join(out, `size${i}.wat`), wat);
    execFileSync(join(root, ".tools/bin/wasm-tools"), ["parse", join(out, `size${i}.wat`), "-o", join(out, `size${i}.wasm`)], { stdio: "inherit" });
    execFileSync(join(root, ".tools/bin/wasm-tools"), ["strip", "--all", join(out, `size${i}.wasm`), "-o", join(out, `size${i}.min.wasm`)], { stdio: "inherit" });
    return `100 lazy literals of 16 ASCII units, ${name}: ${readFileSync(join(out, `size${i}.min.wasm`)).length} bytes`;
  });
  console.log(sizeLines.join("\n"));
  if (mode !== "--verify-only") {
    const runs = [0, 1, 2].map(() => run([join(root, "tools/bench"), ...child("--child")]));
    const lines = [`# strings-arrays: Node ${runs[0].node}, V8 ${runs[0].v8}, ${process.platform} ${process.arch}, --liftoff-only`,
      "Raw ns per iteration, median (minimum) of 21 samples from 3 fresh processes. Includes the loop.", ""];
    runs[0].rows.forEach((r, i) => {
      const s = runs.flatMap((x) => x.rows[i].samples).sort((x, y) => x - y);
      lines.push(`${`${r.key} / ${r.name}`.padEnd(76)} ${s[10].toFixed(2)} (${s[0].toFixed(2)})`);
    });
    lines.push("", ...sizeLines);
    writeFileSync(join(dirname(self), `results/strings-arrays-liftoff${appends === 1000 ? "" : `-${appends}`}.txt`), lines.join("\n") + "\n");
    console.log(lines.join("\n"));
  }
}
