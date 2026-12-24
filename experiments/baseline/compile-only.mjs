// Compiles programs with an engine and sends back the modules. Not timed.
process.on('message', async ({ engine, leet70, programs }) => {
  const { createCompiler } = await import(`./engines/${engine}.mjs`);
  const results = [];
  let compiler = await createCompiler(leet70);
  for (const { sources, mainClass } of programs) {
    try {
      results.push(await compiler.compile(sources, mainClass));
    } catch (error) {
      results.push({ errors: [{ type: 'crash', message: String(error?.message ?? error) }] });
      compiler = await createCompiler(leet70);
    }
  }
  process.send({ results });
});
process.on('disconnect', () => process.exit());
