import assert from "node:assert/strict";

// Virtual and interface calls. One object layout carries the data of every design at once, so the
// only thing that differs between cases is the code at the call.
//
// Classes: Object <- Base <- L0..L15. Every leaf implements interface I (method m) and five others.
const N = 16;
const range = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join("\n");
const ID_OF_I = 13; // interface ids are arbitrary; I is the 4th of the six each class implements

// Perfect hashing: the smallest mask for which the six ids do not collide.
const ids = [3, 7, 9, ID_OF_I, 21, 30];
let mask = 7;
while (new Set(ids.map((i) => i & mask)).size < ids.length) mask = mask * 2 + 1;

const types = `
(type $I32A (array i32))
(rec
  (type $sig (func (param (ref $O) i32) (result i32)))
  (type $VO (sub (struct (field $toString (ref $sig)) (field $hashCode (ref $sig)))))
  (type $VI (sub $VO (struct (field $toString (ref $sig)) (field $hashCode (ref $sig)) (field $m (ref $sig)))))
  ${range(N, (i) => `(type $VL${i} (sub $VI (struct (field $toString (ref $sig)) (field $hashCode (ref $sig)) (field $m (ref $sig)) ${i % 2 ? "(field (ref $sig))" : ""})))`)}
  (type $IM (sub (struct (field $m (ref $sig)))))
  (type $Slots (struct (field $s0 structref) (field $s1 structref) (field $s2 structref) (field $s3 structref)))
  (type $ITA (array structref))
  (type $Info (struct (field $mask i32) (field $ph (ref $I32A)) (field $vtArray (ref $I32A)) (field $mIndex i32)))
  (type $O (sub (struct (field $cid i32) (field $hash (mut i32)) (field $vt (ref $VO))
    (field $slots (ref $Slots)) (field $ids (ref $I32A)) (field $itabs (ref $ITA)) (field $info (ref $Info)))))
  (type $B (sub $O (struct (field $cid i32) (field $hash (mut i32)) (field $vt (ref $VI))
    (field $slots (ref $Slots)) (field $ids (ref $I32A)) (field $itabs (ref $ITA)) (field $info (ref $Info)))))
  ${range(N, (i) => `(type $L${i} (sub final $B (struct (field $cid i32) (field $hash (mut i32)) (field $vt (ref $VL${i}))
    (field $slots (ref $Slots)) (field $ids (ref $I32A)) (field $itabs (ref $ITA)) (field $info (ref $Info)) (field $x (mut i32)))))`)}
)
(type $Arr (array (mut (ref null $B))))
`;

// Class ids 100.. so that the class id is not itself the method index. Selector m sits at offset 7.
const CID = 100, OFFSET = 7;
const TABLE = CID + OFFSET + N;

function methods(cast) {
  return range(N, (i) => {
    const answer = cast
      ? `(struct.get $L${i} $x (ref.cast (ref $L${i}) (local.get 0)))`
      : `(i32.const ${101 + 3 * i})`;
    return `(func $m${i} (type $sig) (i32.add (i32.mul (local.get 1) (i32.const 31)) ${answer}))`;
  });
}

const data = range(N, (i) => {
  const ph = Array(mask + 1).fill(0);
  ids.forEach((id) => (ph[id & mask] = id === ID_OF_I ? CID + OFFSET + i : 0));
  const c = (v) => `(i32.const ${v})`;
  return `
(global $vt${i} (ref $VL${i}) (struct.new $VL${i} (ref.func $m0) (ref.func $m0) (ref.func $m${i}) ${i % 2 ? "(ref.func $m0)" : ""}))
(global $im${i} (ref $IM) (struct.new $IM (ref.func $m${i})))
(global $slots${i} (ref $Slots) (struct.new $Slots (ref.null none) (ref.null none) (global.get $im${i}) (ref.null none)))
(global $ids${i} (ref $I32A) (array.new_fixed $I32A 6 ${ids.map(c).join(" ")}))
(global $itabs${i} (ref $ITA) (array.new_fixed $ITA 6 ${ids.map(() => `(global.get $im${i})`).join(" ")}))
(global $info${i} (ref $Info) (struct.new $Info (i32.const ${mask}) (array.new_fixed $I32A ${mask + 1} ${ph.map(c).join(" ")})
  (array.new_fixed $I32A 8 ${Array(8).fill(c(CID + OFFSET + i)).join(" ")}) (i32.const ${CID + OFFSET + i})))`;
});

const make = (i) => `(struct.new $L${i} (i32.const ${CID + i}) (i32.const 0) (global.get $vt${i}) (global.get $slots${i})
  (global.get $ids${i}) (global.get $itabs${i}) (global.get $info${i}) (i32.const ${101 + 3 * i}))`;

// The array of receivers: 64 objects of k classes in a scrambled but fixed order.
const order = [
  0, 7, 3, 13, 5, 1, 14, 9, 8, 4, 15, 11, 10, 6, 12, 2,
  12, 0, 8, 3, 4, 10, 2, 14, 15, 7, 5, 13, 1, 9, 11, 6,
  5, 15, 10, 6, 13, 8, 4, 12, 0, 11, 2, 1, 7, 3, 14, 9,
  11, 2, 9, 1, 14, 3, 6, 0, 12, 5, 10, 8, 4, 7, 13, 15,
];
const setup = (k) => `
(global $arr (mut (ref null $Arr)) (ref.null $Arr))
(func $setup (local $a (ref null $Arr))
  (local.set $a (array.new_default $Arr (i32.const 64)))
  ${range(64, (j) => `(array.set $Arr (local.get $a) (i32.const ${j}) ${make(order[j] % k)})`)}
  (global.set $arr (local.get $a)))
(start $setup)`;

const loop = (name, body, locals = "") => `
(func (export "${name}") (param $n i32) (result i32)
  (local $acc i32) (local $a (ref null $Arr)) (local $r (ref null $B)) (local $c i32) (local $o (ref null $O)) (local $f i32) ${locals}
  (local.set $a (global.get $arr))
  (loop $l
    (local.set $r (array.get $Arr (local.get $a) (i32.and (local.get $n) (i32.const 63))))
    (local.set $acc ${body})
    (br_if $l (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
  (local.get $acc))`;

const probe = (body) => `(func (export "one") (param $i i32) (param $acc i32) (result i32)
  (local $r (ref null $B)) (local $c i32)
  (local.set $r (array.get $Arr (global.get $arr) (local.get $i))) ${body})`;

const recv = `(ref.as_non_null (local.get $r))`;
const cid = `(struct.get $O $cid (local.get $r))`;
const ACC = `(local.get $acc)`;
const slot = `(i32.add ${cid} (i32.const ${OFFSET}))`;

const switchCall = (k) => {
  let s = `(br_table ${Array.from({ length: k }, (_, i) => `$c${i}`).join(" ")} $c0 (i32.sub ${cid} (i32.const ${CID})))`;
  for (let i = 0; i < k; i++) s = `(block $c${i} ${s})\n(br $done (call $m${i} ${recv} ${ACC}))`;
  return `(block $done (result i32) ${s} (unreachable))`;
};
const cidChain = (k) => {
  let s = `(call $m${k - 1} ${recv} ${ACC})`;
  for (let i = k - 2; i >= 0; i--) s = `(if (result i32) (i32.eq (local.get $c) (i32.const ${CID + i})) (then (call $m${i} ${recv} ${ACC})) (else ${s}))`;
  return `(block (result i32) (local.set $c ${cid}) ${s})`;
};
const testChain = (k) => {
  let s = `(call $m${k - 1} ${recv} ${ACC})`;
  for (let i = k - 2; i >= 0; i--) s = `(if (result i32) (ref.test (ref $L${i}) (local.get $r)) (then (call $m${i} ${recv} ${ACC})) (else ${s}))`;
  return s;
};

// name -> [group, code, only for these receiver counts]
const designs = {
  "direct call": ["virtual", () => `(call $m0 ${recv} ${ACC})`, [1]],
  "vtable struct + call_ref": ["virtual", () => `(call_ref $sig ${recv} ${ACC} (struct.get $VI $m (struct.get $B $vt (local.get $r))))`],
  "vtable i32 field + call_indirect": ["virtual", () => `(call_indirect $t (type $sig) ${recv} ${ACC} (struct.get $Info $mIndex (struct.get $O $info (local.get $r))))`],
  "vtable i32 array + call_indirect": ["virtual", () => `(call_indirect $t (type $sig) ${recv} ${ACC} (array.get $I32A (struct.get $Info $vtArray (struct.get $O $info (local.get $r))) (i32.const 5)))`],
  "class id + selector, funcref table": ["virtual", () => `(call_indirect $t (type $sig) ${recv} ${ACC} ${slot})`],
  "class id + selector, typed table": ["virtual", () => `(call_indirect $tt (type $sig) ${recv} ${ACC} ${slot})`],
  "class id + selector, typed non-null table": ["virtual", () => `(call_indirect $tn (type $sig) ${recv} ${ACC} ${slot})`],
  "class id br_table + direct calls": ["virtual", switchCall],
  "class id compare chain + direct calls": ["virtual", cidChain],
  "ref.test chain + direct calls": ["virtual", testChain],
  "class id guess, else table": ["virtual", () => `(if (result i32) (i32.eq (local.tee $c ${cid}) (i32.const ${CID})) (then (call $m0 ${recv} ${ACC}))
      (else (call_indirect $t (type $sig) ${recv} ${ACC} (i32.add (local.get $c) (i32.const ${OFFSET})))))`],
  "linear search over interface ids": ["interface", () => `(call_ref $sig ${recv} ${ACC} (struct.get $IM $m (ref.cast (ref $IM) (call $search ${recv} (i32.const ${ID_OF_I})))))`],
  "packed slots (J2CL, Scala.js)": ["interface", () => `(call_ref $sig ${recv} ${ACC} (struct.get $IM $m (ref.cast (ref $IM) (struct.get $Slots $s2 (struct.get $O $slots (local.get $r))))))`],
  "class vtable prefix cast (single-slot model)": ["interface", () => `(call_ref $sig ${recv} ${ACC} (struct.get $VI $m (ref.cast (ref $VI) (struct.get $O $vt (local.get $r)))))`],
  "row displacement (dart2wasm)": ["interface", () => `(call_indirect $t (type $sig) ${recv} ${ACC} ${slot})`],
  "selector colouring, i32 row": ["interface", () => `(call_indirect $t (type $sig) ${recv} ${ACC} (array.get $I32A (struct.get $Info $vtArray (struct.get $O $info (local.get $r))) (i32.const 3)))`],
  "perfect hashing": ["interface", () => `(call_indirect $t (type $sig) ${recv} ${ACC}
      (array.get $I32A (struct.get $Info $ph (struct.get $O $info (local.get $r))) (i32.and (struct.get $Info $mask (struct.get $O $info (local.get $r))) (i32.const ${ID_OF_I}))))`],
  "inline cache, else linear search": ["interface", () => `(call_indirect $t (type $sig) ${recv} ${ACC}
      (if (result i32) (i32.eq (local.tee $c ${cid}) (global.get $icClass)) (then (global.get $icTarget))
        (else (global.set $icClass (local.get $c)) (global.set $icTarget (call $searchIndex ${recv} (i32.const ${ID_OF_I}))) (global.get $icTarget))))`],
};

const support = `
(global $icClass (mut i32) (i32.const -1)) (global $icTarget (mut i32) (i32.const 0))
(func $search (param $o (ref $O)) (param $id i32) (result structref) (local $i i32) (local $ids (ref null $I32A))
  (local.set $ids (struct.get $O $ids (local.get $o)))
  (loop $l
    (if (i32.eq (array.get $I32A (local.get $ids) (local.get $i)) (local.get $id))
      (then (return (array.get $ITA (struct.get $O $itabs (local.get $o)) (local.get $i)))))
    (br_if $l (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (array.len (local.get $ids)))))
  (unreachable))
(func $searchIndex (param $o (ref $O)) (param $id i32) (result i32)
  (drop (call $search (local.get $o) (local.get $id)))
  (struct.get $Info $mIndex (struct.get $O $info (local.get $o))))
(table $t ${TABLE} ${TABLE} funcref)
(table $tt ${TABLE} ${TABLE} (ref null $sig))
(table $tn ${TABLE} ${TABLE} (ref $sig) (ref.func $m0))
(elem (table $t) (i32.const ${CID + OFFSET}) func ${Array.from({ length: N }, (_, i) => `$m${i}`).join(" ")})
(elem (table $tt) (i32.const ${CID + OFFSET}) (ref null $sig) ${range(N, (i) => `(ref.func $m${i})`)})
(elem (table $tn) (i32.const ${CID + OFFSET}) (ref $sig) ${range(N, (i) => `(ref.func $m${i})`)})`;

const measured = [
  "direct call",
  "vtable struct + call_ref",
  "class id br_table + direct calls",
  "class id compare chain + direct calls",
  "vtable i32 array + call_indirect",
  "class id + selector, funcref table",
  "packed slots (J2CL, Scala.js)",
  "linear search over interface ids",
  "class vtable prefix cast (single-slot model)",
  "row displacement (dart2wasm)",
  "perfect hashing",
];
export const cases = [];
for (const cast of [false, true]) {
  for (const [name, [group, code, only]] of Object.entries(designs)) {
    if (!measured.includes(name)) continue;
    if (cast && !["vtable struct + call_ref", "row displacement (dart2wasm)"].includes(name)) continue;
    for (const k of only ?? (cast ? [4] : [1, 2, 4, 16])) {
      const body = code(k);
      cases.push({
        group: cast ? "callee reads receiver field" : group, name: `${name} k=${k}`,
        wat: `(module ${types} ${methods(cast)} ${data} ${support} ${setup(k)}
          ${loop("fn", body)}
          ${probe(body)})`,
        verify({ one, fn }) {
          // The oracle uses the fixture's class order, with no table, cast, or branch lookup.
          for (let i = 0; i < order.length; i++) {
            assert.equal(one(i, 0), 101 + 3 * (order[i] % k), `receiver slot ${i}`);
            assert.equal(one(i, -2), 39 + 3 * (order[i] % k), `receiver slot ${i}, argument -2`);
          }
          for (const n of [1, 7, 64, 193]) {
            let expected = 0;
            for (let i = n; i > 0; i--) expected = (Math.imul(expected, 31) + 101 + 3 * (order[i % 64] % k)) | 0;
            assert.equal(fn(n), expected, `checksum for ${n} iterations`);
          }
        },
      });
    }
  }
}
