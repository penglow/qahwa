// Runs a compiled program. This file knows nothing about files or processes, so it works in any host with
// WebAssembly: give it the module's bytes and a function that writes bytes to stream 1 or 2.
//
// The last argument, `more`, can replace what a program gets from its host:
// - `read(bytes)` puts input into `bytes` and returns how many there are, 0 at the end. Without it there is no input.
// - `available()` counts bytes ready to read and `skip(n)` skips bytes. Both can return -1 if unknown.
// - `clock(kind)` gives the time in milliseconds since 1970 (kind 0), or in nanoseconds from any start (kind 1).
// - `random()` gives a number from 0 to below 1, from which random numbers without a seed start.

class Exit {
  constructor(status) {
    this.status = status;
  }
}

/** Runs the program and returns its exit status. */
export function run(bytes, write, args = [], more = {}) {
  const module = new WebAssembly.Module(bytes);
  const { imports, start } = prepare(module, write, args, more);
  return start(new WebAssembly.Instance(module, imports));
}

/** The same in parts, for a host that wants to do something between them: what the module imports, and how to start it. */
export function prepare(module, write, args = [], more = {}) {
  let memory, locations;
  function frames(error, exception = -1) {
    locations ??= readLocations(module);
    return formatFrames(locations, error, exception);
  }
  const text = (s) => write(2, new TextEncoder().encode(s));
  const host = {
    write: (stream, at, count) => write(stream, new Uint8Array(memory.buffer, at, count)),
    trace: () => new Error(),
    frames(error, number, at, room) {
      const all = new TextEncoder().encode(frames(error, number));
      new Uint8Array(memory.buffer, at, Math.min(room, all.length)).set(all.subarray(0, room));
      return all.length;
    },
    exit(status) {
      throw new Exit(status);
    },
    clock: more.clock ?? ((kind) => (kind ? performance.now() * 1e6 : Date.now())),
    random: more.random ?? Math.random,
    read: (at, count) => {
      if (count === 0) return more.available?.() ?? -1;
      if (count === -1) return more.skip?.(at) ?? -1;
      return more.read?.(new Uint8Array(memory.buffer, at, count)) ?? 0;
    },
  };
  // What the host's own functions and those that do not count get of the stack, in bytes.
  const reserve = 1 << 16;
  const start = ({ exports }) => {
    const limit = Error.stackTraceLimit;
    Error.stackTraceLimit = 2048; // room for the host frames; Java keeps the first 1024
    try {
      memory = exports.memory;
      // Each argument ends with a zero byte.
      const text = new TextEncoder().encode(args.map((a) => `${a}\0`).join(""));
      const pages = Math.ceil(text.length / 65536);
      const at = pages && memory.grow(pages) * 65536;
      new Uint8Array(memory.buffer).set(text, at);
      if (exports.probe) {
        // The program could notice a full stack, so it counts what it uses. How much there is it finds out here.
        try {
          exports.probe(0);
        } catch (error) {
          if (!(error instanceof RangeError)) throw error;
        }
        exports.left.value -= reserve;
      }
      return exports.run(at, text.length);
    } catch (error) {
      if (error instanceof Exit) return error.status & 255;
      // The engine reports a full stack with this error, which a program cannot catch.
      if (!(error instanceof RangeError)) throw error;
      exports.flush();
      text(`Exception in thread "main" java.lang.StackOverflowError\n${frames(error)}`);
      return 1;
    } finally {
      Error.stackTraceLimit = limit;
    }
  };
  return { imports: { host }, start };
}

function readLocations(module) {
  const decoder = new TextDecoder();
  const [section] = WebAssembly.Module.customSections(module, "java");
  const bytes = new Uint8Array(section);
  let p = 0;
  const number = () => {
    let value = 0;
    for (let shift = 0; ; shift += 7) {
      const b = bytes[p++];
      value |= (b & 127) << shift;
      if (b < 128) return value;
    }
  };
  const difference = () => {
    const start = p;
    const value = number();
    const bits = 7 * (p - start);
    return bits < 32 ? (value << (32 - bits)) >> (32 - bits) : value;
  };
  const string = () => {
    const n = number();
    p += n;
    return decoder.decode(bytes.subarray(p - n, p));
  };
  const files = Array.from({ length: number() }, string);
  const imports = number();
  const functions = Array.from({ length: number() }, () => {
    const name = string();
    if (!name) return name;
    const place = number();
    const file = files[place >> 1];
    const [first, count] = place & 1 ? [number(), number()] : [0, 0];
    // Of the library, only the calls that the JDK also makes are shown. `java.util.ArrayList$Itr.next` is in ArrayList.java.
    const library = file === undefined;
    return { name, library, first, count, file: file ?? `${name.match(/(\w+)(\$[^.]*)?\.[^.]+$/)[1]}.java` };
  });
  const lines = new Map();
  let offset = 0;
  let line = 0;
  for (let n = number(); n > 0; n--) {
    offset += number();
    line += difference();
    lines.set(offset, line);
  }
  return { imports, functions, lines };
}

/**
 * The Java lines of a stack, from the positions that the compiler left in the section `java`. For an exception, whose
 * class has this number, they start below its constructors.
 */
function formatFrames({ imports, functions, lines }, error, exception) {
  let out = "";
  let shown = 0;
  let inside = true;
  for (const [, index, at] of error.stack.matchAll(/wasm-function\[(\d+)\]:0x([0-9a-f]+)/g)) {
    const f = functions[index - imports];
    const line = lines.get(parseInt(at, 16));
    if (f && line) {
      inside &&= exception >= f.first && exception < f.first + f.count;
      if (inside) continue;
      if (shown === 1024) break;
      shown++;
      out += `\tat ${f.library ? "java.base/" : ""}${f.name}(${f.file}:${line})\n`;
    }
  }
  return out;
}
