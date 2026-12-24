import assert from "node:assert/strict";

const from = '(import "wasm:js-string" "fromCharCodeArray" (func $from (param (ref null $U) i32 i32) (result (ref extern))))';
const jsImports = `${from}
(import "wasm:js-string" "charCodeAt" (func $jsUnit (param externref i32) (result i32)))
(import "wasm:js-string" "length" (func $jsLen (param externref) (result i32)))
(import "wasm:js-string" "equals" (func $jsEq (param externref externref) (result i32)))
(import "wasm:js-string" "concat" (func $jsCat (param externref externref) (result (ref extern))))`;
const units = "(array (mut i16))";
const ownBody = `
(func $unit (param $s (ref null $S)) (param $i i32) (result i32)
  (array.get_u $U (struct.get $S $data (local.get $s)) (local.get $i)))
(func $len (param $s (ref null $S)) (result i32) (array.len (struct.get $S $data (local.get $s))))
(func $eq (param $a (ref null $S)) (param $b (ref null $S)) (result i32)
  (local $u (ref null $U)) (local $v (ref null $U)) (local $i i32)
  (local.set $u (struct.get $S $data (local.get $a)))
  (local.set $v (struct.get $S $data (local.get $b)))
  (if (i32.ne (local.tee $i (array.len (local.get $u))) (array.len (local.get $v))) (then (return (i32.const 0))))
  (block $equal (loop $next
    (br_if $equal (i32.eqz (local.get $i)))
    (local.set $i (i32.sub (local.get $i) (i32.const 1)))
    (br_if $next (i32.eq (array.get_u $U (local.get $u) (local.get $i)) (array.get_u $U (local.get $v) (local.get $i))))
    (return (i32.const 0))))
  (i32.const 1))
(func $cat (param $a (ref null $S)) (param $b (ref null $S)) (result (ref $S))
  (local $u (ref null $U)) (local $v (ref null $U)) (local $dst (ref null $U)) (local $split i32) (local $tail i32)
  (local.set $u (struct.get $S $data (local.get $a)))
  (local.set $v (struct.get $S $data (local.get $b)))
  (local.set $split (array.len (local.get $u)))
  (local.set $tail (array.len (local.get $v)))
  (local.set $dst (array.new_default $U (i32.add (local.get $split) (local.get $tail))))
  (array.copy $U $U (local.get $dst) (i32.const 0) (local.get $u) (i32.const 0) (local.get $split))
  (array.copy $U $U (local.get $dst) (local.get $split) (local.get $v) (i32.const 0) (local.get $tail))
  (struct.new $S (ref.as_non_null (local.get $dst))))`;

const jsData = (s) => `(struct.get $S $data (local.get $${s}))`;
const jsBody = `
(func $unit (param $s (ref null $S)) (param $i i32) (result i32) (call $jsUnit ${jsData("s")} (local.get $i)))
(func $len (param $s (ref null $S)) (result i32) (call $jsLen ${jsData("s")}))
(func $eq (param $a (ref null $S)) (param $b (ref null $S)) (result i32) (call $jsEq ${jsData("a")} ${jsData("b")}))
(func $cat (param $a (ref null $S)) (param $b (ref null $S)) (result (ref $S))
  (struct.new $S (call $jsCat ${jsData("a")} ${jsData("b")})))`;

const add = (value) => `(local.set $acc (i32.add (local.get $acc) ${value}))`;
const bodies = {
  charAt: add("(call $unit (global.get $a) (i32.and (local.get $n) (i32.const 7)))"),
  equals: add("(call $eq (global.get $a) (global.get $equal))"),
  concat: "(global.set $keep (call $cat (global.get $a) (global.get $b)))",
  "copy to host string": "(global.set $host (call $from (struct.get $S $data (global.get $a)) (i32.const 0) (call $len (global.get $a))))",
};
const literal = (s) => `(array.new_fixed $U ${s.length} ${s.split("").map((c) => `(i32.const ${c.charCodeAt(0)})`).join(" ")})`;
function module(a, b, js, operation) {
  const toHost = operation === "copy to host string";
  const input = (str) => `(struct.new $S ${js
    ? `(call $from ${literal(str)} (i32.const 0) (i32.const ${str.length}))`
    : literal(str)})`;
  return `(module
    (type $U ${units})
    ${js ? jsImports : toHost ? from : ""}
    (type $S (struct (field $data (ref ${js ? "extern" : "$U"}))))
    ${["a", "equal", "b", "keep"].map((name) => `(global $${name} (mut (ref null $S)) (ref.null $S))`).join("\n")}
    (global $host (export "host") (mut externref) (ref.null extern))
    (func $setup (global.set $a ${input(a)}) (global.set $equal ${input(a)}) (global.set $b ${input(b)}))
    (start $setup)
    ${js ? jsBody : ownBody}
    (func (export "first_unit") (param $i i32) (result i32) (call $unit (global.get $a) (local.get $i)))
    (func (export "equal") (result i32) (call $eq (global.get $a) (global.get $equal)))
    (func (export "unequal") (result i32) (call $eq (global.get $a) (global.get $b)))
    (func (export "result_len") (result i32) (call $len (global.get $keep)))
    (func (export "result_unit") (param $i i32) (result i32) (call $unit (global.get $keep) (local.get $i)))
    (func (export "fn") (param $n i32) (result i32) (local $acc i32)
      (loop $next
        ${bodies[operation]}
        (br_if $next (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
      (local.get $acc)))`;
}

export const cases = [];
for (const n of [8, 64]) {
  const a = "Aé世😀\uD800xz".repeat(n / 8);
  const b = a.slice(0, -1) + "!";
  for (const operation of Object.keys(bodies)) {
    if (operation === "charAt" && n !== 8) continue;
    for (const js of operation === "copy to host string" ? [false] : [false, true]) {
      cases.push({
        group: `${operation}, ${n} units per input`,
        name: js ? "wrapped JS string builtin" : operation === "copy to host string" ? "fromCharCodeArray" : "wrapped packed i16",
        wat: module(a, b, js, operation),
        builtins: js || operation === "copy to host string",
        verify(e) {
          for (let i = 0; i < a.length; i++) assert.equal(e.first_unit(i), a.charCodeAt(i));
          assert.notEqual(a, b);
          assert.equal(e.equal(), 1);
          assert.equal(e.unequal(), 0);
          const n = 21;
          const result = e.fn(n);
          if (operation === "charAt") {
            let sum = 0;
            for (let i = n; i > 0; i--) sum += a.charCodeAt(i % 8);
            assert.equal(result, sum);
          }
          if (operation === "equals") assert.equal(result, n);
          if (operation === "concat") {
            const expected = a + b;
            assert.equal(e.result_len(), expected.length);
            for (let i = 0; i < expected.length; i++) assert.equal(e.result_unit(i), expected.charCodeAt(i));
          }
          if (operation === "copy to host string") assert.equal(e.host.value, a);
        },
      });
    }
  }
}
