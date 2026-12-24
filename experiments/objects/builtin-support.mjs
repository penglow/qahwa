// Does this engine provide wasm:js-string, and with which option? node [flags] experiments/objects/builtin-support.mjs
// Module: (import "wasm:js-string" "length" (func (param externref) (result i32))) (export "length" (func 0))
const str = (s) => [s.length, ...Buffer.from(s)];
const imp = [1, ...str("wasm:js-string"), ...str("length"), 0, 0];
const exp = [1, ...str("length"), 0, 0];
const bytes = new Uint8Array([0, 97, 115, 109, 1, 0, 0, 0, 1, 6, 1, 0x60, 1, 0x6f, 1, 0x7f, 2, imp.length, ...imp, 7, exp.length, ...exp]);
for (const [name, options] of [["no option", undefined], ["builtins option", { builtins: ["js-string"] }]]) {
  try {
    const instance = new WebAssembly.Instance(new WebAssembly.Module(bytes, options), {});
    console.log(process.version, process.versions.v8, name, "works:", instance.exports.length("four"));
  } catch (error) {
    console.log(process.version, process.versions.v8, name, "fails:", error.message);
  }
}
