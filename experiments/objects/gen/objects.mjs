import assert from "node:assert/strict";

// Allocation, field access, and type tests on classes and interfaces.
const range = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join("\n");
const cases = [];

// ---- allocation: header shape x number of int fields. Every object is stored in a global so no engine can drop it.
const headers = {
  "no header": ["", ""],
  "class id + hash (two i32 fields)": ["(field $cid i32) (field $hash (mut i32))", "(i32.const 7) (i32.const 0)"],
  "vtable ref": ["(field $vt (ref $V))", "(global.get $v)"],
  "vtable ref + hash": ["(field $vt (ref $V)) (field $hash (mut i32))", "(global.get $v) (i32.const 0)"],
  "three metadata refs + hash": ["(field (ref $V)) (field (ref $V)) (field (ref $V)) (field $hash (mut i32))", "(global.get $v) (global.get $v) (global.get $v) (i32.const 0)"],
};
for (const [name, [fields, values]] of Object.entries(headers)) {
  for (const k of [0, 2, 6]) {
    const types = `(type $V (struct (field i32))) (global $v (ref $V) (struct.new $V (i32.const 1)))
      (type $O (sub (struct ${fields} ${range(k, (i) => `(field $f${i} (mut i32))`)})))
      (global $keep (mut (ref null $O)) (ref.null $O))`;
    const payload = range(k, (i) => `(i32.add (local.get $n) (i32.const ${i}))`);
    cases.push({
      group: "allocate and store in a global", name: `${name}, ${k} int fields`,
      wat: `(module ${types}
        (func (export "fn") (param $n i32)
          (loop $l
            (global.set $keep (struct.new $O ${values} ${payload}))
            (br_if $l (local.tee $n (i32.sub (local.get $n) (i32.const 1))))))
        (export "kept" (global $keep))
        ${range(k, (i) => `(func (export "field${i}") (result i32) (struct.get $O $f${i} (global.get $keep)))`)})`,
      verify(exports) {
        assert.equal(exports.kept.value, null);
        exports.fn(1);
        const first = exports.kept.value;
        assert.ok(first);
        exports.fn(3);
        assert.notEqual(exports.kept.value, first);
        for (let i = 0; i < k; i++) assert.equal(exports[`field${i}`](), 1 + i);
      },
    });
  }
}

// ---- fields and type tests
// Object <- A(open) <- B(open) <- C(open) <- D(final), and E(final) under Object. Preorder class ids.
const H = "(field $cid i32) (field $hash (mut i32))";
const types = `
(rec
 (type $Info (struct (field $bits i64) (field $display (ref $Disp)) (field $bitmap i64) (field $supers (ref $I32A)) (field $slot structref)))
 (type $Disp (array i32)) (type $I32A (array i32))
 (type $IM (struct (field i32)))
 (type $O (sub (struct ${H} (field $info (ref $Info)))))
 (type $A (sub $O (struct ${H} (field $info (ref $Info)) (field $x (mut i32)))))
 (type $B (sub $A (struct ${H} (field $info (ref $Info)) (field $x (mut i32)))))
 (type $C (sub $B (struct ${H} (field $info (ref $Info)) (field $x (mut i32)))))
 (type $D (sub final $C (struct ${H} (field $info (ref $Info)) (field $x (mut i32)))))
 (type $E (sub final $O (struct ${H} (field $info (ref $Info)) (field $x (mut i32)) (field $y (mut i32))))))
(type $Arr (array (mut (ref null $O)))) (type $I8A (array (mut i8)))
(data $bits "${"\\00\\01\\01\\01\\01\\00\\01\\00".repeat(16)}")
(memory 1) (data (i32.const 0) "\\00\\01\\01\\01\\01\\00\\01\\00")
(global $byteMatrix (mut (ref null $I8A)) (ref.null $I8A))
(global $arr (mut (ref null $Arr)) (ref.null $Arr))
(global $sink (mut i32) (i32.const 0))
(global $sinkRef (mut (ref null $O)) (ref.null $O))
`;
// class ids: O=0 A=1 B=2 C=3 D=4 E=5
const cidOf = { A: 1, B: 2, C: 3, D: 4, E: 5 };
const info = (c) => `(struct.new $Info (i64.const ${c === "E" ? 1 : 0x24}) (array.new_fixed $Disp 5 ${[0, 1, 2, 3, 4].map((i) => `(i32.const ${c !== "E" && i <= cidOf[c] ? i : -1})`).join(" ")})
   (i64.const ${c === "E" ? "0x400" : "0x2004010"}) (array.new_fixed $I32A 3 (i32.const 100) (i32.const 200) (i32.const ${c === "E" ? 400 : 300})) ${c === "E" ? "(ref.null none)" : "(struct.new $IM (i32.const 1))"})`;
const obj = (c) => `(struct.new $${c} (i32.const ${cidOf[c]}) (i32.const 0) (global.get $info${c}) (i32.const 1) ${c === "E" ? "(i32.const 1)" : ""})`;
const infos = Object.keys(cidOf).map((c) => `(global $info${c} (ref $Info) ${info(c)})`).join("\n");
const module = (classes, body, base, extra = "", matrix = true) => `(module ${types} ${infos} ${extra}
  (func $setup (local $a (ref null $Arr)) (local.set $a (array.new_default $Arr (i32.const 64)))
    ${range(64, (j) => `(array.set $Arr (local.get $a) (i32.const ${j}) ${obj(classAt(classes, j))})`)}
    (global.set $byteMatrix (array.new_data $I8A $bits (i32.const 0) (i32.const 128)))
    (global.set $arr (local.get $a)))
  (start $setup)
  ${["fn", "base"].map((n) => `(func (export "${n}") (param $n i32) (result i32)
    (local $acc i32) (local $a (ref null $Arr)) (local $r (ref null $O)) (local $c i32) (local $d (ref null $A)) (local $b i64)
    (local.set $a (global.get $arr))
    (local.set $d ${obj("A")})
    (loop $l
      (local.set $r (array.get $Arr (local.get $a) (i32.and (local.get $n) (i32.const 63))))
      (local.set $acc ${n === "fn" ? body : base})
      (br_if $l (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
    (local.get $acc))`).join("\n")})`;

const ACC = "(local.get $acc)";
const nothing = `(i32.add ${ACC} (local.get $n))`;
const classAt = (classes, j) => classes[((j * 7 + (j >> 3) * 5) ^ (j >> 2)) % classes.length];
// answer(class, n) is what one iteration must add to the result. Cases without it are drafts and are not run.
const simple = (group, name, classes, value, base = nothing, extra, answer) => cases.push({
  group, name, wat: module(classes, value, base, extra),
  verify: answer && (({ fn }) => {
    for (const n of [1, 2, 3, 63, 64, 193]) {
      let expected = 0;
      for (let i = n; i > 0; i--) expected += answer(classAt(classes, i & 63), i);
      assert.equal(fn(n), expected | 0, `${name}, ${n} iterations`);
    }
  }),
});
simple("reference", "loop and receiver load only", ["B"], nothing, nothing, "", (c, i) => i);

simple("fields", "get int field", ["A"], `(i32.add ${ACC} (struct.get $A $x (local.get $d)))`, nothing, "", () => 1);
simple("fields", "get + set int field", ["A"], `(block (result i32) (struct.set $A $x (local.get $d) (i32.add (struct.get $A $x (local.get $d)) (local.get $n))) (i32.add ${ACC} (local.get $n)))`);
simple("fields", "set int field", ["A"], `(block (result i32) (struct.set $A $x (local.get $d) (local.get $n)) ${nothing})`);
simple("fields", "set reference in a global (write barrier)", ["A"], `(block (result i32) (global.set $sinkRef (local.get $r)) ${nothing})`);
simple("fields", "get static (global.get, mutable i32)", ["A"], `(i32.add ${ACC} (global.get $sink))`);

const add = (test) => `(i32.add ${ACC} ${test})`;
const cid = "(struct.get $O $cid (local.get $r))";
const infoOf = "(struct.get $O $info (local.get $r))";
const inputs = [["hit", ["B"]], ["hit deep", ["D"]], ["miss", ["E"]], ["mixed", ["B", "E", "D", "C"]]];
const classTests = {
  "ref.test open class": "(ref.test (ref $B) (local.get $r))",
  "ref.test final class": "(ref.test (ref $D) (local.get $r))",
  "class id equality (final class)": `(i32.eq ${cid} (i32.const 4))`,
  "class id range (open class)": `(i32.lt_u (i32.sub ${cid} (i32.const 2)) (i32.const 3))`,
  "null check, then class id range (open class)": `(if (result i32) (ref.is_null (local.get $r)) (then (i32.const 0)) (else (i32.lt_u (i32.sub ${cid} (i32.const 2)) (i32.const 3))))`,
  "display (array of ancestor ids)": `(i32.eq (array.get $Disp (struct.get $Info $display ${infoOf}) (i32.const 2)) (i32.const 2))`,
};
for (const [name, code] of Object.entries(classTests)) for (const [i, cl] of inputs) {
  const yes = name.includes("final class") ? "D" : "BCD";
  simple("instanceof class", `${name}, ${i}`, cl, add(code), nothing, "", i === "mixed" && ((c) => Number(yes.includes(c))));
}
simple("instanceof class", "ref.test open class from anyref, hit", ["B"], add("(ref.test (ref $B) (local.get $any))"), nothing);
cases.at(-1).wat = cases.at(-1).wat.replaceAll("(local $b i64)", "(local $b i64) (local $any anyref)").replace(`(local.set $acc (i32.add ${ACC} (ref.test`, `(local.set $any (local.get $r)) (local.set $acc (i32.add ${ACC} (ref.test`);

const casts = {
  "ref.cast open class (traps)": "(struct.get $B $x (ref.cast (ref $B) (local.get $r)))",
  "br_on_cast, throw path outside": `(struct.get $B $x (block $ok (result (ref $B)) (drop (br_on_cast $ok (ref null $O) (ref $B) (local.get $r))) (unreachable)))`,
  "ref.test then ref.cast": "(if (result i32) (ref.test (ref $B) (local.get $r)) (then (struct.get $B $x (ref.cast (ref $B) (local.get $r)))) (else (unreachable)))",
  "class id range then ref.cast": `(if (result i32) (i32.lt_u (i32.sub ${cid} (i32.const 2)) (i32.const 3)) (then (struct.get $B $x (ref.cast (ref $B) (local.get $r)))) (else (unreachable)))`,
};
const fieldBase = `(i32.add ${ACC} (struct.get $O $hash (local.get $r)))`;
for (const [name, code] of Object.entries(casts)) for (const [i, cl] of [["exact", ["B"]], ["subclass", ["D"]], ["mixed", ["B", "C", "D", "D"]]]) simple("checked cast, then read a field", `${name}, ${i}`, cl, add(code), fieldBase);

const ranges = (n) => { // true for ids 2..4 through the last range
  let s = `(i32.lt_u (i32.sub (local.get $c) (i32.const 2)) (i32.const 3))`;
  for (let i = 1; i < n; i++) s = `(if (result i32) (i32.lt_u (i32.sub (local.get $c) (i32.const ${50 + i * 10})) (i32.const 3)) (then (i32.const 1)) (else ${s}))`;
  return `(block (result i32) (local.set $c ${cid}) ${s})`;
};
const interfaceTests = {
  "one class id range": ranges(1),
  "3 class id ranges": ranges(3),
  "8 class id ranges": ranges(8),
  "bit matrix: byte array [offset + class id]": `(array.get_u $I8A (global.get $byteMatrix) (i32.add ${cid} (i32.const 0)))`,
  "byte matrix in linear memory": `(i32.load8_u offset=0 ${cid})`,
  "bitset in a constant (up to 64 classes)": `(i32.wrap_i64 (i64.and (i64.shr_u (i64.const 0x1c) (i64.extend_i32_u ${cid})) (i64.const 1)))`,
  "i64 bitset in class info": `(i32.wrap_i64 (i64.and (i64.shr_u (struct.get $Info $bits ${infoOf}) (i64.const 2)) (i64.const 1)))`,
  "packed slot + ref.test (J2CL)": `(ref.test (ref $IM) (struct.get $Info $slot ${infoOf}))`,
  "hashed secondary supers (JDK 24)": `(if (result i32) (i64.lt_s (local.tee $b (i64.shl (struct.get $Info $bitmap ${infoOf}) (i64.const 38))) (i64.const 0))
      (then (i32.eq (array.get $I32A (struct.get $Info $supers ${infoOf}) (i32.wrap_i64 (i64.sub (i64.popcnt (local.get $b)) (i64.const 1)))) (i32.const 300))) (else (i32.const 0)))`,
  "linear search over ids (Kotlin)": `(call $has (ref.as_non_null (local.get $r)) (i32.const 300))`,
};
const has = `(func $has (param $o (ref $O)) (param $id i32) (result i32) (local $i i32) (local $s (ref null $I32A))
  (local.set $s (struct.get $Info $supers (struct.get $O $info (local.get $o))))
  (loop $l (if (i32.eq (array.get $I32A (local.get $s) (local.get $i)) (local.get $id)) (then (return (i32.const 1))))
    (br_if $l (i32.lt_u (local.tee $i (i32.add (local.get $i) (i32.const 1))) (array.len (local.get $s))))) (i32.const 0))`;
for (const [name, code] of Object.entries(interfaceTests)) for (const [i, cl] of [["hit", ["B"]], ["miss", ["E"]], ["mixed", ["B", "E", "D", "C"]]]) {
    simple("instanceof interface", `${name}, ${i}`, cl, add(code), nothing, has, i === "mixed" && ((c) => Number(c !== "E")));
}
export { cases };
