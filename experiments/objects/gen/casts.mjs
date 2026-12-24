import assert from "node:assert/strict";

// B and its subclass C implement I. E has a different interface in the same packed slot.
const fixture = `
(type $I (struct (field i32)))
(type $J (struct (field i64)))
(type $O (sub (struct (field $id i32) (field $slot structref))))
(type $B (sub $O (struct (field $id i32) (field $slot structref) (field $value i32))))
(type $C (sub final $B (struct (field $id i32) (field $slot structref) (field $value i32) (field i32))))
(type $E (sub final $O (struct (field $id i32) (field $slot structref) (field i32))))
(type $Inputs (array (ref null $O)))
(global $it (ref $I) (struct.new $I (i32.const 1)))
(global $inputs (ref $Inputs) (array.new_fixed $Inputs 4
  (struct.new $B (i32.const 0) (global.get $it) (i32.const 11))
  (struct.new $C (i32.const 1) (global.get $it) (i32.const 29) (i32.const 0))
  (struct.new $E (i32.const 2) (struct.new $J (i64.const 1)) (i32.const 0))
  (ref.null $O)))
(tag $classCast)
`;
const recv = "(local.get $r)";
const nullCheck = `(if (ref.is_null ${recv}) (then (return (i32.const -1))))`;
const classId = `(struct.get $O $id ${recv})`;
const range = `(i32.lt_u ${classId} (i32.const 2))`;
const packed = `(ref.test (ref $I) (struct.get $O $slot ${recv}))`;
const guard = (test) => `(if (i32.eqz ${test}) (then (throw $classCast)))`;
const read = (ref) => `(struct.get $B $value ${ref})`;

const cases = [];
function add(group, name, body, mix, expected) {
  cases.push({
    group, name,
    wat: `(module ${fixture}
      (func $op (param $r (ref null $O)) (result i32) ${body})
      (func (export "one") (param $i i32) (result i32)
        (block $failed
          (try_table (catch $classCast $failed)
            (return (call $op (array.get $Inputs (global.get $inputs) (local.get $i))))))
        (i32.const -2))
      (func (export "fn") (param $n i32) (result i32) (local $acc i32)
        (loop $next
          (local.set $acc (i32.add (local.get $acc)
            (call $op (array.get $Inputs (global.get $inputs) (i32.and (local.get $n) (i32.const ${mix}))))))
          (br_if $next (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
        (local.get $acc)))`,
    verify({ one, fn }) {
      for (const [i, answer] of expected.entries()) assert.equal(one(i), answer);
      const n = 15;
      let sum = 0;
      for (let i = n; i > 0; i--) sum += expected[i % (mix + 1)];
      assert.equal(fn(n), sum);
    },
  });
}
const checked = [11, 29, -2, -1];
add("checked class cast", "br_on_cast to nullable B, then read",
  `(local $b (ref null $B))
   (local.set $b (block $ok (result (ref null $B))
     (drop (br_on_cast $ok (ref null $O) (ref null $B) ${recv})) (throw $classCast)))
   (if (result i32) (ref.is_null (local.get $b)) (then (i32.const -1)) (else ${read("(local.get $b)")}))`, 1, checked);
add("checked class cast", "ref.test then ref.cast, then read",
  `${nullCheck} ${guard(`(ref.test (ref $B) ${recv})`)} ${read(`(ref.cast (ref $B) ${recv})`)}`, 1, checked);

for (const [name, membership] of [
  ["class-id range", range],
  ["packed slot and ref.test", packed],
  ["per-interface bitset", `(i32.and (i32.shr_u (i32.const 3) ${classId}) (i32.const 1))`],
]) {
  add("instanceof interface", name,
    `(if (result i32) (ref.is_null ${recv}) (then (i32.const 0)) (else ${membership}))`, 3, [1, 1, 0, 0]);
  add("checked interface cast", name,
    `${nullCheck} ${guard(membership)} ${classId}`, 1, [0, 1, -2, -1]);
}
export { cases };
