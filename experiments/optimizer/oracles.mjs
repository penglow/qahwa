// Independent reference computations for the bounded success-path probes.
function foldHash(values) {
  return values.reduce((h, value) => (Math.imul(h, 31) + value) | 0, 0);
}

function list(n) {
  let sum = 0;
  for (let i = 0; i < n; i++) sum = (sum + (i * 7) % 1000) | 0;
  return sum;
}

function arith(n) {
  let sum = 0;
  for (let i = 1; i <= n; i++) {
    for (const digit of String(i)) sum += Number(digit);
    if (i % 2 === 0) sum += i * 8;
    if (i % 16 === 0) sum++;
  }
  return sum | 0;
}

function word(id) {
  const hash = Math.imul(id + 77, 0x9e3779b1);
  return Array.from({ length: 3 + id % 6 }, (_, i) => String.fromCharCode(97 + (hash >>> (3 * i)) % 26)).join('');
}

function randomStep(q) {
  return (Math.imul(q, 1103515245) + 12345) | 0;
}

function wordcount(n) {
  const keys = Array.from({ length: 200 }, (_, i) => word(i));
  const counts = new Map();
  let q = 0;
  for (let i = 0; i < n; i++) {
    q = randomStep(q);
    const key = keys[(q >>> 8) % 200];
    counts.set(key, (counts.get(key) ?? 0) + 1);
  }
  return foldHash(keys.filter((key) => counts.has(key)).map((key) => counts.get(key)));
}

function sort(n) {
  let q = 7;
  const values = Array.from({ length: n }, () => {
    q = randomStep(q);
    return (q >>> 8) % 100000;
  });
  return foldHash(values.sort((a, b) => a - b));
}

function tree(depth, seed = 1) {
  if (depth === 0) return seed & 7;
  const right = tree(depth - 1, seed + 1);
  if (seed & 1) return (tree(depth - 1, Math.imul(seed, 3)) + right) | 0;
  return Math.imul(tree(depth - 1, seed + 5), right);
}

export const oracles = {
  arith,
  builder: (n) => {
    const text = Array.from({ length: n }, (_, i) => `item ${i * 37},`).join('');
    return foldHash(Array.from(text, (char) => char.charCodeAt(0)));
  },
  'dispatch-boxing': list,
  'internal-form': arith,
  linked: (n) => (5 * n * (n - 1)) | 0,
  list,
  matmul: (n) => {
    let sum = 0;
    for (let k = 0; k < n; k++) sum += (3 + k) * (k + 5) / 8;
    return sum;
  },
  sort,
  stream: (n) => {
    let sum = 0;
    for (let i = 0; i < n; i++) {
      const x = (i * 7919) % 5000;
      if (x % 2 === 0) sum = (sum + x * x) | 0;
    }
    return sum;
  },
  tree: (depth) => Math.imul(5, tree(depth)),
  wordcount,
};
