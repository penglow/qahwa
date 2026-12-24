// What the WebAssembly binary format lets a one-pass emitter do.
// Run: mise x node@22 -- node experiments/parsing/sections.mjs
const mod = (...s) => new Uint8Array([0,97,115,109,1,0,0,0, ...s.flat()]);
const sec = (id, b) => [id, b.length, ...b];
const type = sec(1, [1, 0x60, 0, 0]);
const func = sec(3, [1, 0]);
const code = body => sec(10, [1, body.length, ...body]);
const show = (name, m) => console.log(name, WebAssembly.validate(m));
show('plain', mod(type, func, code([0, 0x0b])));
show('code before function section', mod(type, code([0, 0x0b]), func));
show('5-byte padded call index', mod(type, func, code([0, 0x10, 0x80,0x80,0x80,0x80,0x00, 0x0b])));
// struct types: (sub (struct)) and (sub $other (struct))
const base = [0x50, 0, 0x5f, 0];
const sub = i => [0x50, 1, i, 0x5f, 0];
show('supertype declared first', mod(sec(1, [2, ...base, ...sub(0)])));
show('supertype declared later', mod(sec(1, [2, ...sub(1), ...base])));
show('supertype later, same rec group', mod(sec(1, [1, 0x4e, 2, ...sub(1), ...base])));
