# Java SE 25 coverage index

From the repository root, verify both indexes and report the rows referenced by the oracle probes.

```sh
mkdir -p .tools/testing-tmp && TMPDIR="$PWD/.tools/testing-tmp" python3 -B -m unittest discover -s experiments/testing/jls -v && python3 -B experiments/testing/jls/jls.py report experiments/testing/oracle/traps
```

The first run with an empty cache fetches the JLS chapter HTML into ignored `.tools/jls25/`. `jls.py extract` regenerates the two TSVs. `rows.tsv` stores the row ID, containing section, heuristic classification, HTML class and a 12-digit hash of normalized sentence text. `sections.tsv` stores section IDs and row counts. Use `jls.py check --edition 21` to see edition drift. The comparison exits nonzero when the indexes differ.

Reference one sentence as `// jls: 15.17.2-210#3`. Use `#*` for all sentences in that paragraph only when the same test exercises all of them. `jls.py show '15.17.2-210#3'` prints the sentence and its Oracle paragraph link. The final `#3` is Qahwa's identifier. The public URL uses `#jls-15.17.2-210`.

`report --section 15.17.2 --empty` lists gaps for that section. `--complete` fails on gaps in the selected scope. The default report omits `static` and `text` rows. Add those kinds to audit the rest. A reference records a link from a fixture to a rule. The compared outputs or diagnostics establish whether the fixture exercised it.
