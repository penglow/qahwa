// Runs one compiled program once in a fresh process and times it. Then once
// more, when V8 has already compiled the functions it uses.
process.once('message', async ({ engine, leet70, bytes, args, repeat = false }) => {
  const { createHost } = await import(`./engines/${engine}.mjs`);
  const once = async (module) => {
    const output = { 1: [], 2: [] };
    const host = await createHost(leet70, { args, module, write: (fd, byte) => output[fd].push(byte) });
    const before = performance.now();
    const cpu = process.cpuUsage();
    let instantiated = before;
    let ended = 'normally';
    try {
      const instance = new WebAssembly.Instance(module, host.imports);
      instantiated = performance.now();
      host.start(instance);
    } catch (error) {
      ended = error instanceof WebAssembly.Exception ? 'exception' : `${error?.constructor?.name}: ${error?.message}`;
    }
    const run = performance.now() - instantiated;
    const used = process.cpuUsage(cpu);
    const text = (fd) => new TextDecoder().decode(new Uint8Array(output[fd]));
    return {
      instantiate: instantiated - before, run, cpu: (used.user + used.system) / 1000,
      ended, stdout: text(1), stderr: text(2),
    };
  };
  const start = performance.now();
  const module = new WebAssembly.Module(bytes);
  const makeModule = performance.now() - start;
  const first = await once(module);
  const reply = { makeModule, ...first, rss: process.memoryUsage().rss };
  if (repeat && first.ended === 'normally') reply.again = await once(module);
  process.send(reply);
});
process.on('disconnect', () => process.exit());
