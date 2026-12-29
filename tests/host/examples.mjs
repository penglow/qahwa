// Runs the examples: the two of the command line as they are, and the browser's worker with the three things that it
// needs of a browser.
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { readFileSync } from "node:fs";
import { fileURLToPath, pathToFileURL } from "node:url";
import { join } from "node:path";

const root = join(import.meta.dirname, "../..");
for (const command of [["sh", "examples/command-line.sh"], [process.execPath, "examples/node.mjs"]]) {
  const done = spawnSync(command[0], command.slice(1), { cwd: root, encoding: "utf8" });
  assert.deepEqual([done.stdout, done.stderr, done.status], ["Welcome, Ada!\nWelcome, Lin!\n", "", 0], command.join(" "));
}

let sent = [];
globalThis.self = { postMessage: (message) => sent.push(message) };
globalThis.fetch = async (url) => new Response(readFileSync(fileURLToPath(url)));
await import(pathToFileURL(join(root, "examples/browser/worker.js")));
assert.deepEqual(sent, [{ ready: true }]);
const send = (source, input) => {
  sent = [];
  self.onmessage({ data: { source, input } });
  return [sent.map((m) => m.text ?? "").join(""), sent.at(-1).status];
};
const page = readFileSync(join(root, "examples/browser/index.html"), "utf8");
const source = page.match(/<textarea id="source"[^>]*>([^]*?)<\/textarea>/)[1];
assert.deepEqual(send(source, "Ada\nLin"), ["Hello, Ada!\nHello, Lin!\n", 0]);
assert.deepEqual(send("class Main { void f() { int x = true; } }", ""), ["1:33: this type does not fit here\n", 1]);
const [text, status] = send("class Main { public static void main(String[] a) { int[] b = {}; b[0] = 1; } }", "");
assert.match(text, /^Exception in thread "main" java.lang.ArrayIndexOutOfBoundsException: Index 0 out of bounds for length 0\n\tat Main.main/);
assert.equal(status, 1);
console.log("the examples work");
