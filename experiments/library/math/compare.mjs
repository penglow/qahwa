import { createInterface } from 'node:readline';

const view = new DataView(new ArrayBuffer(8));
const number = hex => (view.setBigUint64(0, BigInt('0x' + hex)), view.getFloat64(0));
const bits = x => Number.isNaN(x) ? '7ff8000000000000' : (view.setFloat64(0, x), view.getBigUint64(0).toString(16));
const totals = new Map();
for await (const line of createInterface({ input: process.stdin })) {
  const [name, a, b, math, strict] = line.split(' ');
  const host = bits(Math[name](number(a), number(b)));
  const row = totals.get(name) ?? { cases: 0, 'host!=Math': 0, 'host!=StrictMath': 0, 'Math!=StrictMath': 0 };
  row.cases++;
  row['host!=Math'] += host !== math;
  row['host!=StrictMath'] += host !== strict;
  row['Math!=StrictMath'] += math !== strict;
  totals.set(name, row);
}
console.log(`Node ${process.version} ${process.platform}/${process.arch}`);
console.table(Object.fromEntries(totals));
