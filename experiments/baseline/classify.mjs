// Sorts the saved probe mismatches (results/probes.json) by cause. No timing.
import { readFileSync } from 'node:fs';
const { report } = JSON.parse(readFileSync(new URL('./results/probes.json', import.meta.url)));
const groups = {
  'iteration order (HashMap, HashSet)': 'HashMapStringOrder HashMapFewStrings HashMapIntegerOrder HashMapBigHashes HashSetOrder',
  'exception: right class, message missing or different': 'DivideByZero RemainderByZero ArrayIndex NullCall NullField NullUnboxing HiddenCast ListIndex StringIndex ParseInt EmptyOptional EnumValueOfBad MathExact',
  'exception: wrong class': 'Substring EmptyIterator',
  'exception: not thrown, not catchable, or other wrong behaviour': 'NegativeArraySize BadCast ArrayStore CatchStackOverflow Iterators FailingInitializer AssertStatement StackTrace',
  'unsupported API': 'Scanner Threads Format',
  'compiler rejects valid source': 'DoubleText FloatText',
  'non-ASCII output': 'Unicode NarrowingCasts',
  'numbers and their text': 'DoubleManyTexts MathFunctions FormatRounding FloatRemainder StreamsMore',
  'other library behaviour': 'Random Shuffle EnumsAndRecords',
  'language semantics': 'IntegerCache InitializationOrder',
  'host fixes it (clock, exit status)': 'NanoTime ExitStatus',
};
const differ = new Set(report.filter((probe) => !probe.same).map((probe) => probe.name));
for (const [group, names] of Object.entries(groups)) console.log(String(names.split(' ').length).padStart(3), group);
const listed = Object.values(groups).join(' ').split(' ');
const wrong = listed.filter((name) => !differ.delete(name));
console.log(`${report.length} probes, ${report.filter((probe) => probe.same).length} same, ${listed.length} classified`);
if (wrong.length || differ.size) throw new Error(`Unclassified: ${[...differ]}; not a mismatch: ${wrong}`);
