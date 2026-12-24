import assert from "node:assert/strict";

const capacity = 1032;
const source = Array.from({ length: capacity }, (_, i) => (0x8000 + i * 29) & 0xffff);
const sentinel = 0x1234;
const range = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join(" ");
const src = "(local.get $src)";
const dst = "(local.get $dst)";

function module(n, bulk) {
  // Both variants implement copy semantics for overlapping ranges in either direction.
  const step = (offset) => `(array.set $U ${dst} (i32.add (local.get $to) ${offset})
    (array.get_u $U ${src} (i32.add (local.get $from) ${offset})))`;
  const copy = bulk
    ? `(array.copy $U $U ${dst} (local.get $to) ${src} (local.get $from) (local.get $count))`
    : `(local $i i32)
      (if (i32.eqz (local.get $count)) (then (return)))
      (if (i32.and (ref.eq ${dst} ${src}) (i32.gt_u (local.get $to) (local.get $from)))
        (then (loop $back
          (local.set $count (i32.sub (local.get $count) (i32.const 1)))
          ${step("(local.get $count)")}
          (br_if $back (local.get $count))))
        (else (loop $forward
          ${step("(local.get $i)")}
          (br_if $forward (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (local.get $count))))))`;
  return `(module
    (type $U (array (mut i16)))
    (global $src (ref $U) (array.new_fixed $U ${capacity} ${range(capacity, (i) => `(i32.const ${source[i]})`)}))
    (global $dst (ref $U) (array.new $U (i32.const ${sentinel}) (i32.const ${capacity})))
    (func $copy (param $dst (ref $U)) (param $to i32) (param $src (ref $U)) (param $from i32) (param $count i32)
      ${copy})
    (func (export "fn") (param $n i32)
      (loop $next
        (call $copy (global.get $dst) (i32.const 3) (global.get $src) (i32.const 2) (i32.const ${n}))
        (br_if $next (local.tee $n (i32.sub (local.get $n) (i32.const 1))))))
    (func (export "overlap") (param $to i32) (param $from i32) (param $count i32)
      (call $copy (global.get $dst) (local.get $to) (global.get $dst) (local.get $from) (local.get $count)))
    (func (export "unit") (param $i i32) (result i32)
      (array.get_u $U (global.get $dst) (local.get $i))))`;
}

export const cases = [];
for (const n of [8, 64, 1024]) {
  for (const bulk of [true, false]) {
    cases.push({
      group: "packed i16 copy", name: `${bulk ? "array.copy" : "element loop"}, ${n} units`,
      wat: module(n, bulk),
      verify({ fn, overlap, unit }) {
        const expected = Array(capacity).fill(sentinel);
        expected.splice(3, n, ...source.slice(2, 2 + n));
        const check = () => assert.deepEqual(Array.from({ length: capacity }, (_, i) => unit(i)), expected);
        fn(2);
        check();
        for (const [to, from, count] of [[5, 3, 6], [3, 5, 6], [0, 3, 0]]) {
          overlap(to, from, count);
          expected.copyWithin(to, from, from + count);
          check();
        }
      },
    });
  }
}
