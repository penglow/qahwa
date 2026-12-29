#!/usr/bin/env node
// Usage: node run.mjs PROGRAM.wasm [arguments]. The program runs in a worker, whose stack is four times as
// deep as that of the main thread.
import { fstatSync, readFileSync, readSync, writeSync } from "node:fs";
import { Worker, isMainThread, workerData } from "node:worker_threads";
import { fileURLToPath } from "node:url";
import { run } from "./program.mjs";

if (isMainThread) {
  const [path, ...args] = process.argv.slice(2);
  if (!path) {
    console.error("usage: node run.mjs PROGRAM.wasm [arguments]");
    process.exit(2);
  }
  // Opening a pipe as a Node stream makes synchronous reads return EAGAIN when empty.
  if (fstatSync(0).isFIFO()) process.stdin.pause();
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
  const file = fstatSync(0).isFile();
  let position = 0;
  let pending = Buffer.alloc(0);
  const available = () => {
    if (file) return Math.min(2147483647, Math.max(0, fstatSync(0).size - position));
    if (!fstatSync(0).isFIFO()) return -1;
    if (!pending.length) {
      const buffer = Buffer.allocUnsafe(65536);
      try {
        pending = buffer.subarray(0, readSync(0, buffer));
      } catch (error) {
        if (error.code !== "EAGAIN") throw error;
      }
    }
    return pending.length;
  };
  const skip = (n) => {
    if (!file) return -1;
    position += n;
    return n;
  };
  const read = (bytes) => {
    if (pending.length) {
      const n = pending.copy(bytes);
      pending = pending.subarray(n);
      return n;
    }
    while (true) {
      try {
        if (!file) return readSync(0, bytes);
        const n = readSync(0, bytes, 0, bytes.length, position);
        position += n;
        return n;
      } catch (error) {
        if (error.code === "EOF") return 0;
        if (error.code !== "EAGAIN") throw error;
        Atomics.wait(pause, 0, 0, 10);
      }
    }
  };
  parentPort.postMessage(run(readFileSync(workerData.path), write, workerData.args, { read, available, skip }));
}
