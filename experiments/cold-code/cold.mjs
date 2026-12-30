// cold.mjs WASM : prints load ms, first compile ms, second compile ms
import { readFileSync } from "node:fs";
import { load } from "../../host/compiler.mjs";
const bytes = readFileSync(process.argv[2]);
const files = [{ name: "Main.java", text: readFileSync("tools/speed/Main.java") }];
const a = performance.now(); const c = load(bytes); const b = performance.now(); c(files); const d = performance.now(); c(files); const e = performance.now();
console.log("T", (b-a).toFixed(3), (d-b).toFixed(3), (e-d).toFixed(3));
