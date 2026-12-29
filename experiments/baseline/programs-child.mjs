// Compiles and runs programs one after the other in one process, `again` times, and times both parts.
process.once('message', async ({ engine, leet70, programs, again }) => {
  const { createCompiler, createHost } = await import(`./engines/${engine}.mjs`);
  const start = performance.now();
  const compiler = await createCompiler(leet70);
  const load = performance.now() - start;
  const rounds = [];
  for (let round = 0; round < again; round += 1) {
    const row = [];
    for (const { sources, mainClass } of programs) {
      const begin = performance.now();
      const { bytes, errors } = await compiler.compile(sources, mainClass);
      const compiled = performance.now();
      if (!bytes) {
        row.push({ errors });
        continue;
      }
      const output = [];
      const module = new WebAssembly.Module(bytes);
      const host = await createHost(leet70, { args: [], module, write: (fd, byte) => fd === 1 && output.push(byte) });
      host.start(new WebAssembly.Instance(module, host.imports));
      row.push({ compile: compiled - begin, run: performance.now() - compiled, size: bytes.length, stdout: new TextDecoder().decode(new Uint8Array(output)) });
    }
    rounds.push(row);
  }
  process.send({ load, rounds });
});
process.on('disconnect', () => process.exit());
