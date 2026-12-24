// Compare equivalent checks inside loops and at cold exits. "traps" is the unchecked control.
import assert from 'node:assert/strict';
import { functionSizes, header, instantiate, measure } from './lib.mjs';

header();

const N = 1000;
const M = 24;
const modes = ['traps', 'inline', 'cold is_null', 'cold br_on_null', 'proven'];
const checked = modes.slice(1);
const constI32 = (value) => `(i32.const ${value})`;
const get = (local) => `(local.get ${local})`;
const add = (target, value) => `(local.set ${target} (i32.add ${get(target)} ${value}))`;

function makeChecks(mode) {
  const exits = [];
  const cold = mode.startsWith('cold') || mode === 'proven';
  const usesBranch = mode !== 'cold is_null';
  const exit = (site, fail) => {
    const label = `$fail${site}`;
    exits.push({ label, fail });
    return label;
  };
  const nonNull = (p, site) => {
    if (mode === 'traps') return get(p);
    const fail = `(call $npe ${constI32(site)}) (unreachable)`;
    if (!cold) return `(if (ref.is_null ${get(p)}) (then ${fail})) ${get(p)}`;
    const label = exit(site, fail);
    return usesBranch
      ? `(br_on_null ${label} ${get(p)})`
      : `(br_if ${label} (ref.is_null ${get(p)})) ${get(p)}`;
  };
  const access = (op, type, a, i, site, extra = '') => {
    const use = type === '$flags' && op === 'get' ? 'get_u' : op;
    const instruction = `(array.${use} ${type} ${get(a)} ${get(i)} ${extra})`;
    if (mode === 'traps' || site === null) return instruction;
    const oob = `(call $oob ${constI32(site)} ${get(i)} (array.len ${get(a)})) (unreachable)`;
    let check;
    if (cold) {
      // Both edges leave for this site's stub, which reads the unchanged operands on the cold path.
      const label = exit(site, `(call $arrayFailure ${constI32(site)} ${get(a)} ${get(i)}) (unreachable)`);
      const length = usesBranch
        ? `(array.len (br_on_null ${label} ${get(a)}))`
        : `(br_if ${label} (ref.is_null ${get(a)})) (array.len ${get(a)})`;
      check = `${get(i)} ${length} (i32.ge_u) (br_if ${label})`;
    } else {
      check = `(if (ref.is_null ${get(a)}) (then (call $npe ${constI32(site)}) (unreachable)))
        (if (i32.ge_u ${get(i)} (array.len ${get(a)})) (then ${oob}))`;
    }
    if (op === 'set') return `${check} ${instruction}`;
    const result = type === '$rows' ? '(ref null $ints)' : 'i32';
    return `(block (result ${result}) ${check} ${instruction})`;
  };
  return {
    nonNull,
    read: (type, a, i, site) => access('get', type, a, i, site),
    write: (type, a, i, site, value) => `(local.set $v ${value}) ${access('set', type, a, i, site, get('$v'))}`,
    finish: (body) => exits.reduce((code, { label, fail }) => `(block ${label} ${code}) ${fail}`, body),
  };
}

const each = (i, limit, body) => `(local.set ${i} (i32.const 0)) (block $out${i.slice(1)} (loop $top${i.slice(1)}
  (br_if $out${i.slice(1)} (i32.ge_s ${get(i)} ${limit})) ${body}
  ${add(i, '(i32.const 1)')} (br $top${i.slice(1)})))`;

const programs = {
  'array sum': {
    locals: '(local $a (ref null $ints)) (local $nn (ref $ints)) (local $i i32) (local $len i32)',
    init: '(local.set $a (global.get $ga))',
    body: (c, proven) => {
      const a = proven ? '$nn' : '$a';
      const length = proven ? `(array.len (local.tee $nn ${c.nonNull('$a', 1)}))` : `(array.len ${c.nonNull('$a', 1)})`;
      return `(local.set $len ${length})
        ${each('$i', get('$len'), add('$s', c.read('$ints', a, '$i', proven ? null : 2)))}`;
    },
    expected: 3 * N,
  },
  'matrix multiply': {
    modes: modes.slice(0, -1),
    locals: `(local $A (ref null $rows)) (local $B (ref null $rows)) (local $C (ref null $rows))
      (local $r (ref null $ints)) (local $i i32) (local $j i32) (local $k i32)
      (local $t i32) (local $v i32) (local $x i32) (local $y i32)`,
    init: '(local.set $A (global.get $gm)) (local.set $B (global.get $gm)) (local.set $C (global.get $gc))',
    body: (c) => each('$i', constI32(M), each('$j', constI32(M), `(local.set $t (i32.const 0))
      ${each('$k', constI32(M), `
        (local.set $r ${c.read('$rows', '$A', '$i', 11)}) (local.set $x ${c.read('$ints', '$r', '$k', 12)})
        (local.set $r ${c.read('$rows', '$B', '$k', 13)}) (local.set $y ${c.read('$ints', '$r', '$j', 14)})
        ${add('$t', '(i32.mul (local.get $x) (local.get $y))')}`)}
      (local.set $r ${c.read('$rows', '$C', '$i', 15)}) ${c.write('$ints', '$r', '$j', 16, get('$t'))}
      ${add('$s', get('$t'))}`)),
    expected: M * (M * (M - 1) / 2) ** 2,
  },
  'linked list': {
    locals: '(local $p (ref null $node)) (local $nn (ref $node))',
    init: '',
    body: (c, proven) => {
      const p = proven ? get('$nn') : get('$p');
      return `(local.set $p (global.get $gl)) (block $end (loop $walk
        ${proven ? '(local.set $nn (br_on_null $end (local.get $p)))' : '(br_if $end (ref.is_null (local.get $p)))'}
        ${add('$s', `(struct.get $node 0 ${proven ? p : c.nonNull('$p', 21)})`)}
        (local.set $p (struct.get $node 1 ${proven ? p : c.nonNull('$p', 22)})) (br $walk)))`;
    },
    expected: N * (N - 1) / 2,
  },
  sieve: {
    locals: '(local $c (ref null $flags)) (local $fresh (ref $flags)) (local $i i32) (local $j i32) (local $v i32)',
    init: '',
    body: (c, proven) => {
      const a = proven ? '$fresh' : '$c';
      return `(local.set ${a} (array.new_default $flags (i32.const ${N + 1}))) (local.set $i (i32.const 2))
        (block $end (loop $next (br_if $end (i32.gt_s (i32.mul (local.get $i) (local.get $i)) (i32.const ${N})))
          (if (i32.eqz ${c.read('$flags', a, '$i', proven ? null : 31)}) (then
            (local.set $j (i32.mul (local.get $i) (local.get $i)))
            (block $done (loop $mark (br_if $done (i32.gt_s (local.get $j) (i32.const ${N})))
              ${c.write('$flags', a, '$j', proven ? null : 32, '(i32.const 1)')}
              ${add('$j', get('$i'))} (br $mark)))))
          ${add('$i', '(i32.const 1)')} (br $next)))
        ${add('$s', `(call $countPrimes (ref.as_non_null ${get(a)}))`)}`;
    },
    expected: Array.from({ length: N - 1 }, (_, i) => i + 2).filter((n) => {
      for (let d = 2; d * d <= n; d++) if (n % d === 0) return false;
      return true;
    }).length,
  },
};

const names = [];
const functions = Object.entries(programs).flatMap(([name, program]) =>
  (program.modes ?? modes).map((mode) => {
    names.push(`${name}: ${mode}`);
    const c = makeChecks(mode);
    const body = program.body(c, mode === 'proven');
    return `(func (export "${name}: ${mode}") (param $n i32) (result i32)
      (local $s i32) ${program.locals}
      ${program.init}
      ${c.finish(`(loop $again ${body} (br_if $again (local.tee $n (i32.sub (local.get $n) (i32.const 1)))))
        (return (local.get $s))`)})`;
  }),
);

// The same read/write emitters run here. A decimal digit records each index or RHS evaluation.
const note = (digit) => `(global.set $order (i32.add (i32.mul (global.get $order) (i32.const 10)) ${constI32(digit)}))`;
const accessModes = checked.slice(0, -1);
const failureFixtures = accessModes.map((mode, index) => {
  const c = makeChecks(mode);
  const reads = c.finish(`(loop $loop
    ${note(1)} ${add('$s', c.read('$ints', '$a', '$i', 41))}
    ${note(2)} ${add('$s', c.read('$ints', '$b', '$i', 42))}
    ${add('$i', '(i32.const 1)')}
    (br_if $loop (i32.lt_s (local.get $i) (i32.const 2))))
    (return (local.get $s))`);
  const storeChecks = makeChecks(mode);
  const store = storeChecks.write('$ints', '$a', '$i', 43, `(block (result i32) ${note(3)} (i32.const 9))`);
  const handler = (call) => `(global.set $order (i32.const 0))
    (block $caught (result i32 i32 i32 i32)
      (try_table (catch $java $caught) ${call})
      (return (i32.const 0) (i32.const 0) (i32.const 0) (i32.const 0) (global.get $order)))
    (global.get $order)`;
  return `(func $reads${index} (param $a (ref null $ints)) (param $b (ref null $ints)) (param $i i32) (result i32) (local $s i32) ${reads})
    (func (export "reads: ${mode}") (param $a i32) (param $b i32) (param $i i32) (result i32 i32 i32 i32 i32)
      ${handler(`(drop (call $reads${index} (call $input (local.get $a)) (call $input (local.get $b)) (local.get $i)))`)})
    (func $store${index} (param $a (ref null $ints)) (param $i i32) (local $v i32) ${storeChecks.finish(`${store} (return)`)})
    (func (export "store: ${mode}") (param i32 i32) (result i32 i32 i32 i32 i32)
      ${handler(`(call $store${index} (call $input (local.get 0)) (local.get 1))`)})`;
});

const wat = `(module
  (type $node (struct (field (mut i32)) (field (mut (ref null $node)))))
  (type $ints (array (mut i32))) (type $flags (array (mut i8))) (type $rows (array (mut (ref null $ints))))
  (tag $java (export "java") (param i32 i32 i32 i32))
  (global $ga (mut (ref null $ints)) (ref.null $ints)) (global $gm (mut (ref null $rows)) (ref.null $rows))
  (global $gc (mut (ref null $rows)) (ref.null $rows)) (global $gl (mut (ref null $node)) (ref.null $node))
  (global $order (mut i32) (i32.const 0))
  (func $npe (param $site i32) (throw $java (i32.const 1) (local.get $site) (i32.const 0) (i32.const 0)))
  (func $oob (param $site i32) (param $i i32) (param $len i32) (throw $java (i32.const 2) (local.get $site) (local.get $i) (local.get $len)))
  (func $arrayFailure (param $site i32) (param $a arrayref) (param $i i32)
    (block $null
      (call $oob (local.get $site) (local.get $i) (array.len (br_on_null $null (local.get $a))))
      (unreachable))
    (call $npe (local.get $site)))
  (func $countPrimes (param $c (ref $flags)) (result i32) (local $i i32) (local $count i32)
    (local.set $i (i32.const 2))
    (block $end (loop $next (br_if $end (i32.gt_s (local.get $i) (i32.const ${N})))
      ${add('$count', '(i32.eqz (array.get_u $flags (local.get $c) (local.get $i)))')}
      ${add('$i', '(i32.const 1)')} (br $next))) (local.get $count))
  (func $input (param $len i32) (result (ref null $ints))
    (if (i32.lt_s (local.get $len) (i32.const 0)) (then (return (ref.null $ints))))
    (array.new $ints (i32.const 3) (local.get $len)))
  (func $matrix (param $input i32) (result (ref $rows)) (local $m (ref $rows)) (local $i i32)
    (local.set $m (array.new_default $rows (i32.const ${M})))
    ${each('$i', constI32(M), `(array.set $rows (local.get $m) (local.get $i)
      (array.new $ints (select (local.get $i) (i32.const -1) (local.get $input)) ${constI32(M)}))`)} (local.get $m))
  (func (export "cell") (param $i i32) (param $j i32) (result i32)
    (array.get $ints (array.get $rows (global.get $gc) (local.get $i)) (local.get $j)))
  (func (export "setup") (local $i i32) (global.set $ga (array.new $ints (i32.const 3) (i32.const ${N})))
    (global.set $gm (call $matrix (i32.const 1))) (global.set $gc (call $matrix (i32.const 0)))
    (global.set $gl (ref.null $node))
    ${each('$i', constI32(N), '(global.set $gl (struct.new $node (local.get $i) (global.get $gl)))')})
  ${functions.join('\n')}
  ${failureFixtures.join('\n')})`;

const sizes = functionSizes(wat).slice(8);
const { exports } = instantiate(wat);
for (const mode of checked) {
  assert.throws(() => exports[`array sum: ${mode}`](1), (error) => {
    if (!(error instanceof WebAssembly.Exception) || !error.is(exports.java)) return false;
    assert.deepEqual([0, 1, 2, 3].map((index) => error.getArg(exports.java, index)), [1, 1, 0, 0]);
    return true;
  });
}
for (const mode of accessModes) {
  const reads = exports[`reads: ${mode}`];
  const store = exports[`store: ${mode}`];
  for (const [args, expected] of [
    [[-1, -1, 0], [1, 41, 0, 0, 1]], // Two null sites; the second index is never evaluated.
    [[0, -1, 0], [2, 41, 0, 0, 1]], // Left bounds precedes a right null.
    [[-1, 0, -1], [1, 41, 0, 0, 1]], // Null beats a negative index at the same site.
    [[0, 0, 0], [2, 41, 0, 0, 1]], // Two out-of-bounds sites.
    [[2, -1, 0], [1, 42, 0, 0, 12]],
    [[2, 0, 0], [2, 42, 0, 0, 12]],
    [[1, 0, 0], [2, 42, 0, 0, 12]], // Right fails now; left would fail in the next iteration.
    [[2, 1, 0], [2, 42, 1, 1, 1212]],
    [[1, 1, 0], [2, 41, 1, 1, 121]],
    [[2, 2, -1], [2, 41, -1, 2, 1]],
    [[2, 2, 0], [0, 0, 0, 0, 1212]],
  ]) assert.deepEqual(reads(...args), expected, `${mode} reads ${args}`);
  assert.deepEqual(store(-1, -1), [1, 43, 0, 0, 3], mode);
  assert.deepEqual(store(2, -1), [2, 43, -1, 2, 3], mode);
  assert.deepEqual(store(2, 1), [0, 0, 0, 0, 3], mode);
}

for (const mode of modes) {
  exports.setup();
  for (const [name, program] of Object.entries(programs)) {
    if (!(program.modes ?? modes).includes(mode)) continue;
    const { expected } = program;
    for (const n of [1, 3]) assert.equal(exports[`${name}: ${mode}`](n), n * expected, `${name}: ${mode}`);
  }
  if (mode === 'proven') continue;
  for (let i = 0; i < M; i++) {
    for (let j = 0; j < M; j++) assert.equal(exports.cell(i, j), i * M * (M - 1) / 2, `matrix cell ${i},${j}: ${mode}`);
  }
}
console.log(`Verified checksums: ${Object.entries(programs).map(([name, { expected }]) => `${name}=${expected}`).join(', ')}; all matrix cells checked.`);
console.log('Verified 46 failure/ordering cases across the checked modes, including positive controls.');

if (!process.argv.includes('--verify-only')) {
  const times = measure(Object.fromEntries(names.map((name) => [name, exports[name]])), { rounds: 31, target: 10 });
  console.log(`\n${'one whole run'.padEnd(32)}${'us median/min'.padStart(18)}${'wasm B'.padStart(9)}${'code B'.padStart(9)}`);
  names.forEach((name, index) => {
    const { median, min } = times[name];
    console.log(`${name.padEnd(32)}${`${(median / 1000).toFixed(2)}/${(min / 1000).toFixed(2)}`.padStart(18)}${String(sizes[index].wasm).padStart(9)}${String(sizes[index].machine).padStart(9)}`);
  });
}
