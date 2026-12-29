// Compiles and runs Java in a worker, so that the page can stop a program that does not end: it ends the worker.
import { load } from "../../host/compiler.mjs";
import { run } from "../../host/program.mjs";

const bytes = await (await fetch(new URL("../../compiler/target/qahwa.wasm", import.meta.url))).arrayBuffer();
const compile = load(bytes);
compile([{ name: "Main.java", text: "class Main { }" }]);

self.onmessage = ({ data: { source, input } }) => {
  const result = compile([{ name: "Main.java", text: source }]);
  if (!result.module) {
    const lines = result.errors?.map((e) => `${e.line}:${e.column}: ${e.message}\n`) ?? [result.cannotStart];
    self.postMessage({ text: lines.join(""), status: 1 });
    return;
  }
  let left = new TextEncoder().encode(input);
  const read = (into) => {
    const n = Math.min(into.length, left.length);
    into.set(left.subarray(0, n));
    left = left.subarray(n);
    return n;
  };
  // A character can be cut in two between two calls, so each stream has a decoder that remembers.
  const decoders = [new TextDecoder(), new TextDecoder()];
  const write = (stream, part) => self.postMessage({ text: decoders[stream - 1].decode(part, { stream: true }), stream });
  self.postMessage({ status: run(result.module, write, [], { read }) });
};
self.postMessage({ ready: true });
