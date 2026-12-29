#!/usr/bin/env node
// Usage: node run.mjs PROGRAM.wasm [arguments]. The program runs in a worker, whose stack is four times as
// deep as that of the main thread.
import { readFileSync, readSync, writeSync } from "node:fs";
import { Worker, isMainThread, workerData } from "node:worker_threads";
import { fileURLToPath } from "node:url";
import { run } from "./program.mjs";

if (isMainThread) {
  const [path, ...args] = process.argv.slice(2);
  if (!path) {
    console.error("usage: node run.mjs PROGRAM.wasm [arguments]");
    process.exit(2);
  }
  const worker = new Worker(fileURLToPath(import.meta.url), { workerData: { path, args } });
  worker.on("error", (error) => {
    console.error(error);
    process.exitCode = 70;
  });
  worker.on("message", (status) => (process.exitCode = status));
} else {
  const { parentPort } = await import("node:worker_threads");
  const write = (stream, bytes) => {
    for (let done = 0; done < bytes.length; ) {
      try {
        done += writeSync(stream, bytes, done);
      } catch (error) {
        if (error.code !== "EAGAIN") throw error; // a full pipe
      }
    }
  };
  const pause = new Int32Array(new SharedArrayBuffer(4));
  const read = (bytes) => {
    while (true) {
      try {
        return readSync(0, bytes);
      } catch (error) {
        if (error.code === "EOF") return 0;
        if (error.code !== "EAGAIN") throw error;
        Atomics.wait(pause, 0, 0, 10);
      }
    }
  };
  parentPort.postMessage(run(readFileSync(workerData.path), write, workerData.args, { read }));
}
