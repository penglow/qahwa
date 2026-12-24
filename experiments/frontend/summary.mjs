// Prints the timing rows of a report as median/min milliseconds.
import { readFileSync } from "node:fs";
const r = JSON.parse(readFileSync(process.argv[2], "utf8"));
for (const t of r.timings) {
  const f = x => `${x.median.toFixed(3)}/${x.min.toFixed(3)}`;
  console.log(t.fixture.padEnd(9), t.build.padEnd(14), t.variant.padEnd(14), "lex", f(t.lex), "parse", f(t.parse), "walk", f(t.walk), "tree", t.treeBytes);
}
