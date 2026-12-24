// Throwaway linker: stored bodies = fixed bytes + hole records -> one module.
export const u = n => { const o = []; do { let b = n & 127; n >>>= 7; o.push(n ? b | 128 : b); } while (n); return o; };
export const s = n => { const o = []; for (;;) { const b = n & 127; n >>= 7; if ((n === 0 && !(b & 64)) || (n === -1 && (b & 64))) { o.push(b); return o; } o.push(b | 128); } };
const vec = a => [...u(a.length), ...a.flat()];
const str = t => vec([...Buffer.from(t)].map(b => [b]));
const sec = (id, b) => [id, ...u(b.length), ...b];
// Hole kinds. Operand is a local, or a number in a table of names.
const K = ['local', 'type', 'heap', 'call', 'virtual', 'return', 'class'];
export const h = (k, x, extra) => ({ k, x, extra });

// DSL -> serialized { fixed bytes, hole records }. Record: distance, kind<<4|operand, then extras.
export function store(def, names) {
  const fixed = [], rec = []; let last = 0; const count = {}, bytes = {};
  for (const p of def.code.flat(9)) {
    if (typeof p === 'number') { fixed.push(p); continue; }
    const op = typeof p.x === 'string' ? names.indexOf(p.x) >= 0 ? names.indexOf(p.x) : names.push(p.x) - 1 : p.x;
    const r = [...u(fixed.length - last), K.indexOf(p.k) << 4 | Math.min(op, 15), ...(op >= 15 ? u(op - 15) : []),
      ...(p.k === 'call' ? u(p.extra) : p.k === 'virtual' ? [...u(p.extra[0]), ...u(p.extra[1])] : [])];
    last = fixed.length; rec.push(...r); count[p.k] = (count[p.k] ?? 0) + 1; bytes[p.k] = (bytes[p.k] ?? 0) + r.length;
  }
  return { name: def.name, params: def.params, locals: def.locals ?? [], result: def.result, sig: def.sig, fixed, rec, count, bytes };
}
function* parts(b, names) {
  let i = 0, at = 0; const num = () => { let v = 0, sh = 0, c; do { c = b.rec[i++]; v |= (c & 127) << sh; sh += 7; } while (c & 128); return v; };
  while (i < b.rec.length) {
    const d = num(); yield b.fixed.slice(at, at += d);
    const c = b.rec[i++]; let op = c & 15; if (op === 15) op += num(); const k = K[c >> 4];
    const x = ['local', 'return'].includes(k) ? op : names[op];
    yield { k, x, line: k === 'call' || k === 'virtual' ? num() : 0, recv: k === 'virtual' ? num() : 0 };
  }
  yield b.fixed.slice(at);
}

// opts: inline(caller, callee) -> bool, reuse, zero, targets {selector: [[classNumber, method]]}, form
export function link({ types, imports, bodies, names, exports, classes, opts }) {
  const T = Object.fromEntries(types.map((t, i) => [t.name, i]));
  const val = t => typeof t === 'number' ? [t] : [t.null === false ? 0x64 : 0x63, ...s(T[t.ref])];
  const byName = Object.fromEntries(bodies.map(b => [b.name, b]));
  const F = {}; imports.forEach((m, i) => F[m.name] = i); bodies.forEach((b, i) => F[b.name] = imports.length + i);
  const table = []; const offsets = {};
  for (const [sel, ts] of Object.entries(opts.targets ?? {})) if (ts.length > 4 || opts.form === 'table') {
    offsets[sel] = table.length; for (const [c, m] of ts) table[offsets[sel] + c] = F[m];
  }
  const compiled = bodies.map(b => {
    const slots = [...b.params, ...b.locals], free = []; const out = [], pos = [];
    const key = t => JSON.stringify(t);
    const take = t => { const i = free.findIndex(f => key(slots[f]) === key(t)); if (i >= 0) return free.splice(i, 1)[0]; slots.push(t); return slots.length - 1; };
    const call = (m, line, chain, caller) => {
      const cb = byName[m];
      if (cb && opts.inline?.(caller, m)) {
        const map = [...cb.params, ...cb.locals].map(take);
        for (let i = cb.params.length - 1; i >= 0; i--) out.push(0x21, ...u(map[i]));
        if (opts.zero) cb.locals.forEach((t, i) => out.push(...(typeof t === 'number' ? [0x41, 0] : [0xd0, ...s(T[t.ref])]), 0x21, ...u(map[cb.params.length + i])));
        out.push(0x02, ...(cb.result == null ? [0x40] : val(cb.result)));
        emit(cb, map, true, [...chain, [caller, line]]); out.push(0x0b);
        if (opts.reuse) free.push(...map);
      } else { pos.push({ at: out.length, chain: [...chain, [caller, line]] }); out.push(0x10, ...u(F[m])); }
    };
    const emit = (body, map, inlined, chain) => {
      for (const p of parts(body, names)) {
        if (Array.isArray(p)) { out.push(...p); continue; }
        if (p.k === 'local') out.push(...u(map[p.x]));
        else if (p.k === 'type') out.push(...u(T[p.x]));
        else if (p.k === 'heap') out.push(...s(T[p.x]));
        else if (p.k === 'class') out.push(...s(classes[p.x]));
        else if (p.k === 'return') out.push(...(inlined ? [0x0c, ...u(p.x)] : [0x0f]));
        else if (p.k === 'call') call(p.x, p.line, chain, body.name);
        else {
          const ts = opts.targets[p.x], sig = 'sig:' + p.x;
          const cls = [0x20, ...u(map[p.recv]), 0xfb, 2, ...u(T.Object), 0];
          if (!ts.length) out.push(0x00);
          else if (offsets[p.x] !== undefined) {
            out.push(...cls); if (offsets[p.x]) out.push(0x41, ...s(offsets[p.x]), 0x6a);
            pos.push({ at: out.length, chain: [...chain, [body.name, p.line]] }); out.push(0x11, ...u(T[sig]), 0);
          } else {
            ts.forEach(([c, m], i) => {
              if (i < ts.length - 1) out.push(...cls, 0x41, ...s(c), 0x46, 0x04, ...s(T[sig]));
              call(m, p.line, chain, body.name);
              if (i < ts.length - 1) out.push(0x05);
            });
            for (let i = 1; i < ts.length; i++) out.push(0x0b);
          }
        }
      }
    };
    emit(b, slots.map((_, i) => i), false, []);
    const extra = slots.slice(b.params.length), groups = [];
    for (const t of extra) { const g = groups.at(-1); if (g && key(g[1]) === key(t)) g[0]++; else groups.push([1, t]); }
    const decl = vec(groups.map(([n, t]) => [...u(n), ...val(t)]));
    return { name: b.name, code: [...decl, ...out, 0x0b], pos, shift: decl.length, locals: extra.length };
  });
  const td = types.map(t => t.def(T, val));
  const elems = table.map((f, i) => [i, f]).filter(e => e);
  const head = [0, 0x61, 0x73, 0x6d, 1, 0, 0, 0, ...sec(1, vec(td)),
    ...sec(2, vec(imports.map(m => [...str('h'), ...str(m.name), 0, ...u(T[m.sig])]))),
    ...sec(3, vec(bodies.map(b => u(T[b.sig])))), ...(table.length ? sec(4, [1, 0x70, 0, ...u(table.length)]) : []),
    ...sec(7, vec(exports.map(e => [...str(e), 0, ...u(F[e])]))),
    ...(elems.length ? sec(9, vec(elems.map(([i, f]) => [0, 0x41, ...s(i), 0x0b, 1, ...u(f)]))) : [])];
  const entries = compiled.map(c => [...u(c.code.length), ...c.code]), code = vec(entries);
  let at = head.length + 1 + u(code.length).length + u(entries.length).length; const positions = new Map();
  compiled.forEach((c, i) => { const start = at + u(c.code.length).length + c.shift; for (const p of c.pos) positions.set(start + p.at, p.chain); at += entries[i].length; });
  return { wasm: Uint8Array.from([...head, ...sec(10, code)]), positions, compiled };
}
