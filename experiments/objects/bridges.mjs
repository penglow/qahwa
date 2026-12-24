// A narrower return type needs no bridge in WasmGC; a narrower parameter does. node experiments/objects/bridges.mjs
import { execFileSync } from "node:child_process";
import { join } from "node:path";
const tool = join(import.meta.dirname, "../../.tools/bin/wasm-tools");
const wat = (paramOfOverride) => `(module
  (rec (type $O (sub (struct (field i32)))) (type $S (sub $O (struct (field i32) (field i32)))))
  (type $slot (sub (func (param (ref null $O)) (result (ref null $O)))))
  (type $override (sub $slot (func (param (ref null ${paramOfOverride})) (result (ref null $S)))))
  (elem declare func $f)
  (func $f (type $override) (struct.new $S (i32.const 1) (i32.const 42)))
  (func (export "run") (result i32) (struct.get $S 1 (ref.cast (ref $S) (call_ref $slot (ref.null $O) (ref.func $f))))))`;
for (const [what, param] of [["narrower return", "$O"], ["narrower parameter", "$S"]]) {
  try {
    const wasm = execFileSync(tool, ["parse", "-"], { input: wat(param), stdio: "pipe" });
    execFileSync(tool, ["validate", "-"], { input: wasm, stdio: "pipe" });
    const { run } = new WebAssembly.Instance(new WebAssembly.Module(wasm)).exports;
    console.log(`${what}: validates, a call through the parent's slot returns ${run()}`);
  } catch (error) {
    console.log(`${what}: rejected. ${(error.stderr?.toString() || error.message).trim().split("\n")[0]}`);
  }
}
