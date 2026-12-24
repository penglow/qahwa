import { arithmeticModule, constantOps } from './arith.mjs';

// The checked i32 digit step reads the incoming x and sum. The enclosing
// loops carry x and sum across iterations using the inherited Wasm locals.
const x = ['local.get', '$x'];
const sum = ['local.get', '$s'];
const ten = ['i32.const', 10];
const digit = ['i32.rem_s', x, ten];
const quotient = ['i32.div_s', x, ten];
const outputs = [['i32.add', sum, digit], quotient];
const destinations = ['$s', '$x'];
const wat = (op, ...args) => `(${op} ${args.join(' ')})`;

function emitTree(node) {
  const [op, ...args] = node;
  return wat(op, ...args.map((arg) => Array.isArray(arg) ? emitTree(arg) : arg));
}

function lowerTree(share) {
  // The checked tree exposes sibling remainder and quotient with equal operands.
  // A nonzero positive constant makes replacement and reuse safe in this region.
  const [add, base, [rem, left, right]] = outputs[0];
  const [div, dividend, divisor] = outputs[1];
  const values = share && rem === 'i32.rem_s' && div === 'i32.div_s' &&
    left === dividend && right === divisor && right[0] === 'i32.const' && right[1] > 0
    ? [[add, base, ['i32.sub', left, ['i32.mul', ['local.tee', '$a', outputs[1]], right]]], ['local.get', '$a']]
    : outputs;
  return values.map((node, i) => wat('local.set', destinations[i], emitTree(node))).join('\n    ');
}

function lowerSSA(share) {
  // Region-local SSA: value IDs index a flat array of single definitions.
  // Reads of incoming locals are fixed for the region, before output stores.
  const defs = [];
  const numbers = new Map();
  const quotientUses = [];
  function define(op, args, immediate) {
    const id = defs.length;
    defs.push({ op, args, immediate });
    return id;
  }
  function divide(left, right) {
    if (!share) return define('i32.div_s', [left, right]);
    const key = `${left},${right}`;
    if (!numbers.has(key)) numbers.set(key, define('i32.div_s', [left, right]));
    const id = numbers.get(key);
    quotientUses[id] = (quotientUses[id] ?? 0) + 1;
    return id;
  }
  const inputs = new Map();
  function visit([op, ...args]) {
    if (op === 'local.get' || op === 'i32.const') {
      const key = `${op} ${args[0]}`;
      if (!inputs.has(key)) inputs.set(key, define(op, [], args[0]));
      return inputs.get(key);
    }
    const [left, right] = args.map(visit);
    if (op === 'i32.div_s') return divide(left, right);
    if (share && op === 'i32.rem_s' && defs[right].op === 'i32.const' && defs[right].immediate > 0) {
      return define('i32.sub', [left, define('i32.mul', [divide(left, right), right])]);
    }
    return define(op, [left, right]);
  }
  const roots = outputs.map(visit);
  const saved = new Set();
  function emit(id) {
    const { op, args, immediate } = defs[id];
    if (quotientUses[id] > 1 && saved.has(id)) return wat('local.get', '$a');
    const value = wat(op, ...(immediate === undefined ? args.map(emit) : [immediate]));
    if (!(quotientUses[id] > 1)) return value;
    // This probe has exactly one shared quotient and one scratch local.
    saved.add(id);
    return wat('local.tee', '$a', value);
  }
  return roots.map((id, i) => wat('local.set', destinations[i], emit(id))).join('\n    ');
}

export const lowerings = {
  'tree off': () => lowerTree(false),
  'tree on': () => lowerTree(true),
  'ssa off': () => lowerSSA(false),
  'ssa on': () => lowerSSA(true),
};

export default {
  name: 'internal-form', arg: 3000, java: 'digit sum and parity from the inherited arithmetic workload',
  variants: Object.fromEntries(Object.entries(lowerings).map(([label, lower]) =>
    [label, () => arithmeticModule({ ...constantOps, step: lower() })])),
};
