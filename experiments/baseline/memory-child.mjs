// Compiles programs one after another and reports the heap after each one, so
// that the parent still knows how far it came if this process dies.
process.on('message', async ({ leet70, programs, repeat }) => {
  const { createCompiler } = await import('./engines/teavm.mjs');
  const compiler = await createCompiler(leet70);
  for (let round = 0; round < repeat; round += 1)
    for (const { name, sources, mainClass } of programs) {
      try {
        await compiler.compile(sources, mainClass);
      } catch {}
      process.send({ name, heapMb: process.memoryUsage().heapUsed / 2 ** 20, rssMb: process.memoryUsage().rss / 2 ** 20 });
    }
  process.disconnect();
});
