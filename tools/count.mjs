#!/usr/bin/env -S mise x node@22 -- node
// Counts how often every block of the compiler runs: tools/count.mjs IN OUT-COUNTS FILE...
// Each program gets a fresh instance. Writes the number of blocks, the number of programs that
// compiled, and for each block the sum over all of them (f64).
import { readFileSync, writeFileSync } from "node:fs";

const [modulePath, outPath, ...given] = process.argv.slice(2);
if (!modulePath || !outPath) {
  console.error("usage: tools/count.mjs IN OUT-COUNTS FILE...");
  process.exit(2);
}
const files = given.filter((p) => !p.endsWith("tools/speed/Main.java")).sort();
const module = new WebAssembly.Module(readFileSync(modulePath));
// The clock feature makes the module import clock.done; other builds ignore the extra import.
const imports = { clock: { done() {} } };
const encoder = new TextEncoder();

function fresh() {
  return new WebAssembly.Instance(module, imports).exports;
}

const probe = fresh();
if (typeof probe.blocks !== "function" || !probe.counts) {
  throw new Error("not a module from squeeze count (needs counts and blocks)");
}
const nblocks = probe.blocks();
const sums = new Float64Array(nblocks);
let programs = 0;

for (const path of files) {
  let e;
  try {
    e = fresh();
    const name = encoder.encode(path.split("/").pop());
    const text = readFileSync(path);
    const mainSizes = new DataView(new ArrayBuffer(4));
    mainSizes.setUint32(0, 0, true);
    const fileSizes = new DataView(new ArrayBuffer(8));
    fileSizes.setUint32(0, name.length, true);
    fileSizes.setUint32(4, text.length, true);
    const chunks = [new Uint8Array(mainSizes.buffer), new Uint8Array(0), new Uint8Array(fileSizes.buffer), name, text];
    const size = chunks.reduce((sum, c) => sum + c.length, 0);
    const input = e.alloc(size);
    const memory = new Uint8Array(e.memory.buffer);
    let at = input;
    for (const chunk of chunks) {
      memory.set(chunk, at);
      at += chunk.length;
    }
    const result = e.compile(input, size);
    const status = new DataView(e.memory.buffer, result, 4).getUint32(0, true);
    if (status !== 0) continue;
    programs++;
    const counts = new Uint32Array(e.counts.buffer);
    for (let i = 0; i < nblocks; i++) sums[i] += counts[i];
  } catch {
    // A module that cannot compile is not one of the valid programs.
    continue;
  }
}

const head = new Uint8Array(8);
const view = new DataView(head.buffer);
view.setUint32(0, nblocks, true);
view.setUint32(4, programs, true);
const bytes = new Uint8Array(8 + nblocks * 8);
bytes.set(head, 0);
bytes.set(new Uint8Array(sums.buffer), 8);
writeFileSync(outPath, bytes);
console.log(`${outPath}: ${nblocks} blocks, ${programs} programs`);
