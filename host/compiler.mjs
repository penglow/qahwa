// Runs the compiler's WebAssembly build. Like program.mjs, this works in any host with WebAssembly. The
// layout of the input and the result is described in compiler/src/web.rs.

/**
 * Takes the bytes of the compiler and returns a function that compiles a program. Its argument is a list of
 * files, each with a `name` such as "Main.java" and a `text` (a string or bytes). The result has either
 * `module`, the bytes of the program, or `errors`, a list with `file`, `line`, `column`, `key` and
 * `message`. With `unsupported: true`, the program may be correct, but Qahwa cannot compile it yet.
 */
export function load(bytes, imports = {}) {
  const module = new WebAssembly.Module(bytes);
  let exports = new WebAssembly.Instance(module, imports).exports;
  const encoder = new TextEncoder();
  return (files) => {
    try {
      const parts = files.flatMap(({ name, text }) => {
        const strings = [encoder.encode(name), typeof text === "string" ? encoder.encode(text) : text];
        const sizes = new DataView(new ArrayBuffer(8));
        strings.forEach((s, i) => sizes.setUint32(4 * i, s.length, true));
        return [new Uint8Array(sizes.buffer), ...strings];
      });
      const size = parts.reduce((sum, part) => sum + part.length, 0);
      const input = exports.alloc(size);
      const memory = new Uint8Array(exports.memory.buffer);
      let at = input;
      for (const part of parts) {
        memory.set(part, at);
        at += part.length;
      }
      const result = exports.compile(input, size);
      const head = new DataView(exports.memory.buffer, result, 8);
      const status = head.getUint32(0, true);
      // A copy, because the next compilation overwrites it.
      const out = new Uint8Array(exports.memory.buffer, result + 8, head.getUint32(4, true)).slice();
      if (status === 0) return { module: out };
      const errors = new TextDecoder().decode(out).split("\n").slice(0, -1).map((text) => {
        const [file, line, column, key, message] = text.split("\t");
        return { file: files[file]?.name, line: +line, column: +column, key, message };
      });
      return { errors, unsupported: status === 2 };
    } catch (error) {
      // A trap leaves the compiler's stack pointer lowered, so the instance cannot be used again.
      exports = new WebAssembly.Instance(module, imports).exports;
      throw error;
    }
  };
}
