import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { readFileSync, statSync } from "node:fs";

assert.equal(process.versions.node.split(".")[0], "22");
assert.ok(process.execArgv.includes("--liftoff-only"));

const native = "./target/emit";
const wasm = "./target/emitter.wasm";
const stencil = readFileSync("./target/stencil.bin");
const { instance: { exports: emitter } } = await WebAssembly.instantiate(readFileSync(wasm));
const methodCounts = [1, 16, 127, 128, 256];
const seeds = [0, 1, -7, 0x7fffffff, -0x80000000];
const warmups = 3;
const samples = 13;

function reference(methods, input) {
    for (let method = 0; method < methods; method++) {
        for (let round = 1; round <= 17; round++) {
            input = (Math.imul(input, 31) + 101 * round) | 0;
            if (round === 6) input = (input + 17) | 0;
            if (round === 12) input ^= 0x13579bdf;
        }
    }
    return input;
}

function verifyBoundary(module) {
    let pos = 8;
    function readUleb() {
        let value = 0;
        let shift = 0;
        while (pos < module.length && shift < 35) {
            const byte = module[pos++];
            value += (byte & 0x7f) * 2 ** shift;
            if (byte < 0x80) return value;
            shift += 7;
        }
        assert.fail("invalid unsigned LEB128");
    }
    while (pos < module.length) {
        const id = module[pos++];
        const length = readUleb();
        if (id === 10) {
            assert.equal(readUleb(), 130);
            assert.equal(readUleb(), 128);
            const body = module.subarray(pos, pos + 128);
            assert.deepEqual([...body.subarray(45, 47)], [0x10, 0x7f]);
            assert.deepEqual([...body.subarray(89, 92)], [0x10, 0x80, 0x01]);
            return;
        }
        pos += length;
    }
    assert.fail("missing code section");
}

function verify(methods) {
    const outputs = ["opcodes", "stencil"].map((mode) =>
        execFileSync(native, ["emit", methods, mode]));
    for (const mode of [0, 1]) {
        const len = emitter.emit(methods, mode, 1);
        outputs.push(Buffer.from(new Uint8Array(emitter.memory.buffer, emitter.output_ptr(), len)));
    }
    for (const bytes of outputs) {
        assert.deepEqual(bytes, outputs[0]);
        assert.ok(WebAssembly.validate(bytes));
        const { run } = new WebAssembly.Instance(new WebAssembly.Module(bytes)).exports;
        for (const input of seeds) assert.equal(run(input), reference(methods, input));
    }
    if (methods === 127) verifyBoundary(outputs[0]);
    return outputs[0].length;
}

function wasmSamples(methods, iterations) {
    const batches = [];
    for (let sample = 0; sample < warmups + samples; sample++) {
        const times = [];
        const first = sample % 2;
        for (const mode of [first, 1 - first]) {
            const start = performance.now();
            emitter.emit(methods, mode, iterations);
            times[mode] = (performance.now() - start) * 1e6;
        }
        if (sample >= warmups) batches.push(times);
    }
    return batches;
}

function report(methods, bytes, host, batches, iterations) {
    assert.equal(batches.length, samples);
    const summary = [0, 1].map((mode) => {
        const ns = batches.map((batch) => batch[mode] / iterations).sort((a, b) => a - b);
        return { min: ns[0], median: ns[Math.floor(ns.length / 2)] };
    });
    const [opcodes, stencil] = summary;
    const pair = ({ median, min }) => `${median.toFixed(1)} / ${min.toFixed(1)}`;
    console.log(`| ${methods} | ${bytes} | ${host} | ${pair(opcodes)} | ${pair(stencil)} | ${(opcodes.median / stencil.median).toFixed(2)}× |`);
}

const byteCounts = methodCounts.map(verify);
console.log(`Verified ${methodCounts.length * 4} modules with Node ${process.versions.node} --liftoff-only.`);
console.log(`Stencil ${stencil.length} B (4 B fixups), native emitter ${statSync(native).size} B, Wasm emitter ${statSync(wasm).size} B.`);
console.log("| Body copies | Module B | Emitter | Opcodes median / min (ns) | Stencil median / min (ns) | Median speedup |");
console.log("|---:|---:|---|---:|---:|---:|");
for (const [index, methods] of methodCounts.entries()) {
    const iterations = Math.ceil(131_072 / methods);
    const nativeRows = execFileSync(native, ["bench", methods, iterations, warmups, samples], {
        encoding: "utf8",
    }).trim().split("\n").map((line) => line.split(" ").map(Number));
    report(methods, byteCounts[index], "native", nativeRows, iterations);
    report(methods, byteCounts[index], "Wasm", wasmSamples(methods, iterations), iterations);
}
