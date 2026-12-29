// A program that asks a question with print and reads the answer must send the question before the host waits
// for input, take one line per read, and ask once per line. A host without read gives an empty input.
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { run } from "../../host/program.mjs";

const root = fileURLToPath(new URL("../..", import.meta.url));
const folder = mkdtempSync(join(tmpdir(), "input-"));
const encoder = new TextEncoder();
const decoder = new TextDecoder();

function compile(name, source) {
  const file = join(folder, `${name}.java`);
  const wasm = join(folder, `${name}.wasm`);
  writeFileSync(file, source);
  execFileSync(join(root, "compiler/target/release/qahwac"), ["compile", file, wasm]);
  return readFileSync(wasm);
}

const BYTES = `import java.io.*;
public class Bytes {
    public static void main(String[] args) throws Exception {
        for (int i = 0; i < 3; i++) {
            System.out.print("Question " + i + "? ");
            StringBuilder b = new StringBuilder();
            int c;
            while ((c = System.in.read()) != -1 && c != '\\n') if (c != '\\r') b.append((char) c);
            System.out.println("answer " + i + " [" + b + "]");
        }
    }
}`;

const SCANNER = `import java.util.*;
public class ScannerIn {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        for (int i = 0; i < 3; i++) {
            System.out.print("Question " + i + "? ");
            String line = in.nextLine();
            System.out.println("answer " + i + " [" + line + "]");
        }
    }
}`;

const BUFFERED = `import java.io.*;
public class BufferedIn {
    public static void main(String[] args) throws Exception {
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in), 1);
        for (int i = 0; i < 3; i++) {
            System.out.print("Question " + i + "? ");
            String line = in.readLine();
            System.out.println("answer " + i + " [" + line + "]");
        }
    }
}`;

const EMPTY = `import java.io.*;
import java.util.*;
public class Empty {
    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner(System.in);
        System.out.print("Ask? ");
        System.out.println("scanner " + in.hasNext());
        BufferedReader r = new BufferedReader(new InputStreamReader(System.in));
        System.out.print("Ask? ");
        System.out.println("line " + r.readLine());
        System.out.print("Ask? ");
        System.out.println("read " + System.in.read());
    }
}`;

const lines = ["alpha", "beta", "gamma"];

function answered(name, source) {
  const bytes = compile(name, source);
  let out = "";
  let calls = 0;
  const write = (stream, chunk) => {
    if (stream === 1) out += decoder.decode(chunk, { stream: true });
  };
  const read = (buffer) => {
    assert.ok(calls < lines.length, `${name}: the program asked for more input than there are lines`);
    const question = `Question ${calls}? `;
    assert.ok(out.includes(question), `${name}: read called before ${JSON.stringify(question)} was written; output was ${JSON.stringify(out)}`);
    bytesAndLine(buffer, lines[calls]);
    calls++;
    return lines[calls - 1].length + 1;
  };
  const status = run(bytes, write, [], { read });
  out += decoder.decode();
  assert.equal(status, 0);
  assert.equal(calls, lines.length, `${name}: ${calls} host reads for ${lines.length} lines`);
  for (let i = 0; i < lines.length; i++) assert.ok(out.includes(`answer ${i} [${lines[i]}]`), `${name}: missing answer ${i}: ${JSON.stringify(out)}`);
}

function bytesAndLine(buffer, line) {
  const bytes = encoder.encode(`${line}\n`);
  assert.ok(bytes.length <= buffer.length);
  buffer.set(bytes);
}

function emptyInput() {
  const bytes = compile("Empty", EMPTY);
  let out = "";
  const status = run(bytes, (stream, chunk) => {
    if (stream === 1) out += decoder.decode(chunk, { stream: true });
  });
  out += decoder.decode();
  assert.equal(status, 0);
  assert.ok(out.includes("scanner false"), `no read: ${JSON.stringify(out)}`);
  assert.ok(out.includes("line null"), `no read: ${JSON.stringify(out)}`);
  assert.ok(out.includes("read -1"), `no read: ${JSON.stringify(out)}`);
}

try {
  answered("Bytes", BYTES);
  answered("ScannerIn", SCANNER);
  answered("BufferedIn", BUFFERED);
  emptyInput();
  console.log("input asked for one line at a time and an empty host gives no input");
} finally {
  rmSync(folder, { recursive: true, force: true });
}
