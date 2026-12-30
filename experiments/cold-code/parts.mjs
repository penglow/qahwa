import { readFileSync } from "node:fs";
const bytes = readFileSync("compiler/target/qahwa.wasm"), text = readFileSync("tools/speed/Main.java"), name = new TextEncoder().encode("Main.java");
const mod = new WebAssembly.Module(bytes), t = () => performance.now(), r = [];
const once = (e) => { const size = 12 + name.length + text.length; let a = t(); const at = e.alloc(size); const b = t(); const v = new DataView(e.memory.buffer, at); v.setUint32(0, 0, true); v.setUint32(4, name.length, true); v.setUint32(8, text.length, true);
  new Uint8Array(e.memory.buffer).set(name, at + 12); new Uint8Array(e.memory.buffer).set(text, at + 12 + name.length); const c = t(); const m0 = e.memory.buffer.byteLength; const p = e.compile(at, size); return [b - a, t() - c, new DataView(e.memory.buffer, p).getUint32(0, true), e.memory.buffer.byteLength >> 10]; };
const e1 = new WebAssembly.Instance(mod).exports; r.push(["first instance, first", ...once(e1)], ["first instance, second", ...once(e1)]);
const e2 = new WebAssembly.Instance(mod).exports; r.push(["new instance (engine code ready), first", ...once(e2)], ["same, second", ...once(e2)]);
console.log(JSON.stringify(r));
