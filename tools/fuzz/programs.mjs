// The other half of programs.py: compiles and runs many programs in one process. Reads a JSON object of
// names and Java texts, and prints one line of JSON for each.
import { readFileSync, writeSync } from "node:fs";
import { load } from "../../host/compiler.mjs";
import { run } from "../../host/program.mjs";

const compiler = readFileSync(new URL("../../compiler/target/qahwa.wasm", import.meta.url));
let compile = load(compiler);
for (const [name, text] of Object.entries(JSON.parse(readFileSync(0, "utf8")))) {
  const result = { name };
  let made = {};
  try {
    made = compile([{ name: "Main.java", text }]);
  } catch (error) {
    result.crash = `the compiler: ${error}`;
    compile = load(compiler);
  }
  const { module, errors, unsupported } = made;
  if (unsupported) result.unsupported = `${errors[0].line}:${errors[0].column}: ${errors[0].message}`;
  else if (errors) result.error = `${errors[0].line}:${errors[0].column}: ${errors[0].key}`;
  else if (module) {
    const streams = ["", "", ""].map(() => []);
    try {
      result.status = run(module, (stream, bytes) => streams[stream].push(bytes.slice()));
      result.out = Buffer.concat(streams[1]).toString();
      result.err = Buffer.concat(streams[2]).toString();
    } catch (error) {
      result.crash = String(error);
    }
  }
  // At once, and not when the next program is done, which may take forever.
  const bytes = Buffer.from(`${JSON.stringify(result)}\n`);
  for (let done = 0; done < bytes.length; ) {
    try {
      done += writeSync(1, bytes, done);
    } catch (error) {
      if (error.code !== "EAGAIN") throw error; // a full pipe
    }
  }
}
