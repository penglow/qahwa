// Which library classes do the Java programs Leet70 builds refer to? Counts only:
// the sources live in a temporary folder outside the repository and are deleted.
import { execFileSync } from 'node:child_process';
import { mkdtempSync, mkdirSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { save } from './lib/common.mjs';
import { leet70Programs } from './lib/leet70-programs.mjs';

const corpus = await leet70Programs('java');
const classes = new Map();
const methods = new Map();
const add = (map, key, program) => (map.get(key) ?? map.set(key, new Set()).get(key)).add(program);
for (const [index, { sources }] of corpus.entries()) {
  const folder = mkdtempSync(path.join(os.tmpdir(), 'qahwa-libs-'));
  try {
    for (const [name, text] of Object.entries(sources)) writeFileSync(path.join(folder, name), text);
    const out = path.join(folder, 'out');
    mkdirSync(out);
    execFileSync('javac', ['-nowarn', '-d', out, ...Object.keys(sources).map((name) => path.join(folder, name))], { timeout: 20_000, stdio: 'pipe' });
    const files = readdirSync(out, { recursive: true }).filter((file) => file.endsWith('.class'));
    const listing = execFileSync('javap', ['-v', '-p', ...files.map((file) => path.join(out, file))], { encoding: 'utf8', timeout: 20_000, maxBuffer: 2 ** 26 });
    for (const [, name] of listing.matchAll(/= Class\s+#\d+\s+\/\/\s+"?\[*L?(java\/[\w/$]+)/g)) add(classes, name, index);
    for (const [, owner, name] of listing.matchAll(/= (?:Interface)?Methodref\s+\S+\s+\/\/\s+(java\/[\w/$]+)\."?([\w<>$]+)/g)) add(methods, `${owner}.${name}`, index);
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
}
const counts = (map) => Object.fromEntries([...map].map(([key, set]) => [key, set.size]).sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0])));
const result = { programs: corpus.length, classes: counts(classes), methods: counts(methods) };
console.log(Object.keys(result.classes).length, 'classes', Object.keys(result.methods).length, 'methods');
console.log(Object.entries(result.classes).map(([key, value]) => `${key.slice(5)}:${value}`).join(' '));
console.log(Object.entries(result.methods).filter(([, value]) => value >= 3).map(([key, value]) => `${key.slice(5)}:${value}`).join(' '));
save('libraries', result);
