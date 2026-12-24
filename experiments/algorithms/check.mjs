// Tests two hypotheses against NumberProbe output read from stdin.
import { readFileSync } from 'node:fs';
const view = new DataView(new ArrayBuffer(8));
// Java layout applied to JS's shortest round-trip digits.
function fromJs(x) {
  if (Object.is(x, -0)) return '-0.0';
  if (x === 0) return '0.0';
  const [m, e] = Math.abs(x).toExponential().split('e');
  return (x < 0 ? '-' : '') + layout(m.replace('.', ''), Number(e));
}
function layout(d, e) {
  if (e >= -3 && e < 7) {
    if (e < 0) return '0.' + '0'.repeat(-e - 1) + d;
    return d.length > e + 1 ? d.slice(0, e + 1) + '.' + d.slice(e + 1) : d + '0'.repeat(e + 1 - d.length) + '.0';
  }
  return d[0] + '.' + (d.slice(1) || '0') + 'E' + e;
}
// Round the decimal digits of a Double.toString result half-up to p places.
function halfUp(s, p) {
  const [, sign, int, frac, exp = '0'] = /^(-?)(\d+)\.(\d+)(?:E(-?\d+))?$/.exec(s);
  const point = int.length + Number(exp);
  let digits = int + frac;
  const pad = Math.max(0, 1 - point);
  digits = '0'.repeat(pad) + digits;
  const keep = point + pad + p;
  digits = digits.padEnd(keep + 1, '0');
  const n = (BigInt(digits.slice(0, keep)) + (digits[keep] >= '5' ? 1n : 0n)).toString().padStart(p + 1, '0');
  return sign + (p ? n.slice(0, -p) + '.' + n.slice(-p) : n);
}
let total = 0; const bad = { js: [], oneDigit: 0, fmt: [] }; let fixedDiff = 0;
for (const line of readFileSync(0, 'utf8').trim().split('\n')) {
  const [hex, java, p, fmt] = line.split(' ');
  view.setBigUint64(0, BigInt('0x' + hex));
  const x = view.getFloat64(0);
  total++;
  if (fromJs(x) !== java) {
    if (Math.abs(x).toExponential().split('e')[0].length === 1) bad.oneDigit++;
    else bad.js.push([java, fromJs(x)]);
  }
  if (halfUp(java, Number(p)) !== fmt) bad.fmt.push([java, p, fmt, halfUp(java, Number(p))]);
  if (Math.abs(x) < 1e21 && x.toFixed(Number(p)) !== fmt) fixedDiff++;
}
console.log(`${total} doubles`);
console.log(`Double.toString != JS digits in Java layout: ${bad.oneDigit} where JS uses one digit, ${bad.js.length} others`, bad.js.slice(0, 3));
console.log(`%.pf != half-up of Double.toString digits: ${bad.fmt.length}`, bad.fmt.slice(0, 3));
console.log(`%.pf != JS toFixed: ${fixedDiff}`);
