// Small programs about behaviour that a compiler easily gets almost right.
// Each runs on the JDK and as TeaVM's output in Leet70's host. Reports every
// difference in what was printed, how the program ended, or whether it compiled.
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import path from 'node:path';
import { ask, here, leet70, leet70Flags, machine, save, scratch } from './lib/common.mjs';

const imports = 'import java.util.*; import java.util.function.*; import java.util.stream.*;\n';
const caught = (code) => `try { ${code} } catch (Throwable e) { System.out.println(e); }`;
// name: [body of main, members of the class]
const probes = {
  HashMapStringOrder: ['Map<String,Integer> m = new HashMap<>(); for (int i = 0; i < 40; i++) m.put("w" + i * 37, i); System.out.println(m);'],
  HashMapFewStrings: ['Map<String,Integer> m = new HashMap<>(); for (String s : "the quick brown fox jumps over the lazy dog".split(" ")) m.put(s, s.length()); System.out.println(m);'],
  HashMapIntegerOrder: ['Map<Integer,Integer> m = new HashMap<>(); for (int i = 0; i < 20; i++) m.put(i * 7919, i); System.out.println(m);'],
  HashMapBigHashes: ['Map<Integer,Integer> m = new HashMap<>(); for (int i = 1; i < 12; i++) m.put(i << 16, i); System.out.println(m);'],
  HashSetOrder: ['Set<String> s = new HashSet<>(List.of("pear", "apple", "fig", "kiwi", "plum", "banana", "cherry")); System.out.println(s); Set<Character> c = new HashSet<>(); for (char x : "hello world".toCharArray()) c.add(x); System.out.println(c);'],
  HashMapAfterRemove: ['Map<Integer,String> m = new HashMap<>(); for (int i = 0; i < 100; i++) m.put(i, "x"); for (int i = 0; i < 100; i++) if (i % 9 != 0) m.remove(i); System.out.println(m.keySet());'],
  GroupingBy: ['System.out.println(Stream.of("a", "bb", "cc", "ddd", "e").collect(Collectors.groupingBy(String::length)));'],
  MapOf: ['Map<String,Integer> m = Map.of("a", 1); System.out.println(m); System.out.println(List.of(1, 2, 3));'],
  DivideByZero: [caught('int z = args.length; System.out.println(5 / z);')],
  RemainderByZero: [caught('long z = args.length; System.out.println(5L % z);')],
  MinDividedByMinusOne: ['int m = Integer.MIN_VALUE, n = -1 - args.length; System.out.println(m / n + " " + m % n + " " + Long.MIN_VALUE / n);'],
  ArrayIndex: [caught('int[] a = new int[2]; a[args.length + 2] = 1;')],
  NegativeArraySize: [caught('int[] a = new int[args.length - 1];')],
  NullCall: [caught('String s = args.length == 0 ? null : ""; System.out.println(s.length());')],
  NullField: [caught('P p = args.length == 0 ? null : new P(); System.out.println(p.x);'), 'static class P { int x; }'],
  NullUnboxing: [caught('Integer i = args.length == 0 ? null : 1; int x = i;')],
  BadCast: [caught('Object o = "text"; Integer i = (Integer) o;')],
  HiddenCast: [caught('List raw = new ArrayList(); raw.add("text"); List<Integer> l = raw; int x = l.get(0);')],
  ArrayStore: [caught('Object[] a = new String[1]; a[0] = 1;')],
  ListIndex: [caught('new ArrayList<>(List.of(1, 2)).get(5);')],
  StringIndex: [caught('"abc".charAt(args.length + 5);')],
  Substring: [caught('"abc".substring(2, 9);')],
  ParseInt: [caught('Integer.parseInt("12x");')],
  EmptyIterator: [caught('new ArrayList<Integer>().iterator().next();')],
  ConcurrentModification: [caught('List<Integer> l = new ArrayList<>(List.of(1, 2, 3)); for (int x : l) l.remove(0);')],
  ImmutableList: [caught('List.of(1).add(2);')],
  EmptyDeque: [caught('new ArrayDeque<Integer>().removeFirst();')],
  EmptyOptional: [caught('Optional.empty().get();')],
  CatchStackOverflow: ['try { down(1); } catch (StackOverflowError e) { System.out.println("caught " + e); }', 'static int down(int n) { return down(n + 1) + 1; }'],
  UncaughtException: ['throw new IllegalStateException("broken");'],
  UncaughtCustom: ['throw new Mine();', 'static class Mine extends RuntimeException { Mine() { super("mine", new RuntimeException("cause")); } }'],
  StackTrace: ['try { throw new RuntimeException("x"); } catch (RuntimeException e) { System.out.println(e.getStackTrace().length > 0); }'],
  ExitStatus: ['System.out.println("before"); System.exit(3); System.out.println("after");'],
  IntegerCache: ['Integer a = 127, b = 127, c = 128, d = 128; System.out.println((a == b) + " " + (c == d) + " " + c.equals(d)); Long e = 127L, f = 127L; System.out.println(e == f);'],
  StringIdentity: ['String a = "hi", b = "hi", c = "h" + "i"; String d = new String("hi"); System.out.println((a == b) + " " + (a == c) + " " + (a == d) + " " + (a == d.intern()));'],
  DoubleText: ['double[] v = {2e-3, 1e7, 1.0E-5, 123456789.125, 2.2250738585072014E-308, 4.9e-324, 1.7976931348623157e308, 0.1 + 0.2, 100, -0.0, 1e23, 2e23, 9007199254740993.0, 0.001, 0.0001}; for (double d : v) System.out.println(d);'],
  FloatText: ['float[] v = {0.1f, 1e10f, 3.4028235e38f, 1.4e-45f, 16777216f, 0.3f * 3, 1.0f / 3, 1.17549435E-38f}; for (float f : v) System.out.println(f);'],
  DoubleManyTexts: ['long h = 0; double x = 1; for (int i = 0; i < 20000; i++) { x = x * 1.0137 + 1e-9; if (x > 1e300) x = 1e-300; h = h * 31 + Double.toString(x).hashCode(); } System.out.println(h);'],
  FloatRemainder: ['double a = -7.5; System.out.println(a % 2 + " " + 7.5 % -2 + " " + 5.0 % 0 + " " + 1e300 % 3);'],
  NarrowingCasts: ['double big = 1e20 + args.length; System.out.println((int) big + " " + (long) big + " " + (int) Double.NaN + " " + (byte) 300 + " " + (char) 65.7 + " " + (short) 70000 + " " + (int) -1e10f + " " + (char) (args.length - 1.0) + "|" + (int) (char) (args.length - 1.0));'],
  Shifts: ['int n = 33 + args.length; System.out.println((1 << n) + " " + (-1 >>> n) + " " + (1L << 65) + " " + (-8 >> 1) + " " + ((byte) -1 >>> 4));'],
  CompoundAssignment: ['byte b = 10; b += 300; int[] a = {1, 2, 3}; int i = 0; a[i++] += i * 10; char c = 97; c++; int x = 5; x = x++ + ++x; System.out.println(b + " " + Arrays.toString(a) + " " + i + " " + c + " " + x);'],
  Format: ['System.out.println(String.format("%5d|%-5s|%.2f|%x|%05d|%,d|%c|%b|%e", 42, "ab", 3.14159, 255, 7, 1234567, (char) 120, true, 12345.678)); System.out.printf("%s %s%n", List.of(1), null);'],
  FormatRounding: ['System.out.println(String.format("%.1f %.0f %.2f %.3f", 0.25, 2.5, 1.005, 2.0005));'],
  MathFunctions: ['System.out.println(Math.pow(2, 0.5) + " " + Math.sin(1) + " " + Math.exp(1) + " " + Math.log10(1000) + " " + Math.cbrt(27) + " " + Math.round(-2.5) + " " + Math.rint(2.5) + " " + Math.floorMod(-7, 3) + " " + Math.hypot(3, 4) + " " + Math.tan(2) + " " + Math.atan2(1, 2));'],
  Random: ['Random r = new Random(42); System.out.println(r.nextInt(100) + " " + r.nextInt() + " " + r.nextDouble() + " " + r.nextLong() + " " + r.nextBoolean() + " " + r.nextGaussian() + " " + r.nextInt(5, 10));'],
  Shuffle: ['List<Integer> l = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8)); Collections.shuffle(l, new Random(7)); System.out.println(l);'],
  ObjectText: ['String s = new Object().toString(); System.out.println(s.startsWith("java.lang.Object@")); System.out.println(new int[0].getClass().getName() + " " + new Main().getClass().getSimpleName());', 'static class Main {}'],
  EnumsAndRecords: ['for (Color c : Color.values()) System.out.print(c + c.name() + c.ordinal() + " "); System.out.println(Color.valueOf("RED").compareTo(Color.BLUE)); var p = new Point(1, 2.5); System.out.println(p + " " + p.equals(new Point(1, 2.5)) + " " + p.hashCode()); EnumMap<Color,Integer> m = new EnumMap<>(Color.class); m.put(Color.BLUE, 1); System.out.println(m);', 'enum Color { RED, GREEN, BLUE } record Point(int x, double y) {}'],
  EnumValueOfBad: [caught('Color.valueOf("PINK");'), 'enum Color { RED }'],
  PatternSwitch: ['Object[] all = {1, "two", 3.0, new Point(4, 5), null}; for (Object o : all) System.out.println(switch (o) { case null -> "null!"; case Integer i when i > 0 -> "int " + i; case String s -> "str " + s; case Point(int x, int y) -> "point " + (x + y); default -> "other"; });', 'record Point(int x, int y) {}'],
  SealedTypes: ['Shape s = new Circle(2); System.out.println(switch (s) { case Circle c -> c.r(); case Box b -> b.w(); });', 'sealed interface Shape permits Circle, Box {} record Circle(int r) implements Shape {} record Box(int w) implements Shape {}'],
  TextBlock: ['System.out.println("""\n  a\n    b \\\n  c\\tq\n  """);'],
  InitializationOrder: ['System.out.println("main"); new B(); System.out.println(A.count);', 'static int log(String s) { System.out.println(s); return 1; } static class A { static int count = log("A static"); int x = log("A field"); A() { log("A constructor"); hook(); } void hook() {} } static class B extends A { static { log("B static"); } int y = log("B field"); B() { super(); log("B constructor " + y); } @Override void hook() { log("hook " + y); } }'],
  LazyClassInitialization: ['System.out.println("start"); if (args.length > 5) Loud.go(); int c = Quiet.CONSTANT; System.out.println(c); Loud.go();', 'static class Loud { static { System.out.println("Loud"); } static void go() {} } static class Quiet { static final int CONSTANT = 4; static { System.out.println("Quiet"); } }'],
  FailingInitializer: [caught('System.out.println(Bad.x);') + caught('System.out.println(Bad.x);'), 'static class Bad { static int x = Integer.parseInt("q"); }'],
  TryWithResources: ['try (R a = new R("a"); R b = new R("b")) { System.out.println("body"); throw new RuntimeException("body"); } catch (Exception e) { System.out.println(e + " " + Arrays.toString(e.getSuppressed())); }', 'record R(String n) implements AutoCloseable { public void close() throws Exception { System.out.println("close " + n); throw new Exception(n); } }'],
  StringSwitchAndHash: ['System.out.println("Hello, World".hashCode() + " " + Objects.hash(1, "a", null) + " " + Arrays.hashCode(new int[] {1, 2}) + " " + List.of(1, 2).hashCode() + " " + Boolean.hashCode(true) + " " + Double.hashCode(1.5) + " " + Map.of("k", 2).hashCode() + " " + Character.hashCode((char) 97));'],
  StringMethods: ['System.out.println("  a,b,,c,, ".trim().split(",").length + " " + "abc".repeat(2) + " " + String.join("-", List.of("x", "y")) + " " + "Hello".chars().sum() + " " + " x ".strip() + "|" + "a-b-c".replace("-", "") + " " + "AbC".toLowerCase() + " " + "b".compareTo("abc") + " " + "x".isBlank() + " " + "l\\nm".lines().count() + " " + String.valueOf(new char[] {97, 98}) + " " + "aXbX".lastIndexOf("X"));'],
  Regex: ['System.out.println("a1b22c".replaceAll("[0-9]+", "#") + " " + "x12".matches("x\\\\d+") + " " + Arrays.toString("a1b2".split("\\\\d")));'],
  Unicode: ['System.out.println("h\\u00e9llo \\u4f60 \\ud83d\\ude00".length() + " h\\u00e9llo \\u4f60 \\ud83d\\ude00 " + "\\ud83d\\ude00".codePointAt(0) + " " + "\\u00e9".toUpperCase() + " " + Character.isLetter((char) 0x4f60));'],
  StableSort: ['List<String> l = new ArrayList<>(List.of("bb", "a", "cc", "b", "aa", "c")); l.sort(Comparator.comparing(String::length)); System.out.println(l); Collections.sort(l, Collections.reverseOrder()); System.out.println(l);'],
  PriorityQueueOrder: ['PriorityQueue<Integer> q = new PriorityQueue<>(List.of(5, 1, 4, 2, 3)); System.out.println(q); q.add(0); q.poll(); System.out.println(q);'],
  StreamsMore: ['System.out.println(IntStream.rangeClosed(1, 5).mapToObj(i -> "n" + i).collect(Collectors.joining(",", "[", "]")) + Stream.iterate(1, x -> x * 2).limit(5).toList() + Stream.of(3, 1, 2).sorted().map(String::valueOf).collect(Collectors.toList()) + IntStream.of(1, 2).average().getAsDouble() + IntStream.of(4, 9).summaryStatistics() + Stream.of("a", "b").collect(Collectors.toMap(s -> s, String::length)) + Stream.of(1, 2, 3, 4).collect(Collectors.partitioningBy(x -> x > 2)));'],
  Iterators: ['Iterator<Integer> it = new Iterator<>() { int n = 0; public boolean hasNext() { return n < 2; } public Integer next() { return n++; } }; while (it.hasNext()) System.out.print(it.next()); try { it.remove(); } catch (UnsupportedOperationException e) { System.out.println(e); }'],
  Collections: ['List<Integer> l = new ArrayList<>(List.of(3, 1, 2)); l.remove(Integer.valueOf(3)); l.remove(0); l.add(0, 9); Collections.reverse(l); System.out.println(l + " " + Collections.max(l) + Collections.nCopies(2, "z") + l.subList(0, 1) + l.contains(9) + l.indexOf(2)); List<Integer> k = new LinkedList<>(l); System.out.println(k.equals(l)); BitSet b = new BitSet(); b.set(3); System.out.println(b);'],
  BigNumbers: ['System.out.println(new java.math.BigInteger("123456789012345678901234567890").multiply(java.math.BigInteger.TEN).mod(java.math.BigInteger.valueOf(97)) + " " + new java.math.BigDecimal("1.10").add(new java.math.BigDecimal("2.205")));'],
  Scanner: ['Scanner s = new Scanner("1 2"); System.out.println(s.nextInt() + s.nextInt());'],
  Threads: ['Thread t = new Thread(() -> System.out.println("in thread")); t.start(); t.join();'],
  Synchronized: ['Object o = new Object(); synchronized (o) { System.out.println("in"); }'],
  NanoTime: ['long t = System.nanoTime(); for (int i = 0; i < 3000000; i++) t ^= i; System.out.println(System.currentTimeMillis() > 0);'],
  MathExact: [caught('Math.addExact(Integer.MAX_VALUE, args.length + 1);') + caught('Math.toIntExact(1L << 40);')],
  AssertStatement: ['assert args.length > 5 : "off by default"; System.out.println("ok");'],
  LongText: ['System.out.println(Long.toBinaryString(5) + Integer.toHexString(-1) + Long.MIN_VALUE + Integer.toString(255, 16) + Integer.bitCount(255) + Integer.reverse(1) + Long.numberOfTrailingZeros(8) + Integer.parseInt("-7f", 16) + Double.parseDouble("1e-3") + Integer.MAX_VALUE + 1);'],
  Java25Main: null, // compact source file, see below
  UnnamedVariables: ['int n = 0; for (var _ : List.of(1, 2, 3)) n++; System.out.println(n);'],
  FlexibleConstructor: ['System.out.println(new C(3).v);', 'static class C { int v; C(int x) { if (x < 0) throw new IllegalArgumentException(); this(x + "!"); } C(String s) { v = s.length(); } }'],
};

// Variants that make the operation's result observable or isolate one layer.
const followUps = {
  NegativeArrayUsed: [caught('System.out.println(new int[args.length - 1].length);')],
  BadCastUsed: [caught('Object o = "text"; System.out.println(((Integer) o).intValue());')],
  ArrayStoreReadBack: [caught('Object[] a = new String[1]; a[0] = 1; System.out.println(a[0]);')],
  FloatRemainderDynamic: ['double z = args.length; System.out.println((5.0 + z) % z + " " + (1e300 + z) % (3.0 + z));'],
  UnicodeBytes: ['System.out.write(new byte[] {(byte) 0xc3, (byte) 0xa9, 10}, 0, 3); System.out.println((int) "\\u00e9".charAt(0)); System.out.println("\\u00e9");'],
  FormatCaught: [caught('System.out.println(String.format("%,d", 1234567));') + caught('System.out.printf("%s %s%n", List.of(1), null);')],
};
const [mode] = process.argv.slice(2);
const cases = mode === '--follow-ups' ? followUps : probes;
const selected = process.argv.slice(mode === '--follow-ups' ? 3 : 2);
if (selected.length === 1 && selected[0] === '--list') {
  console.log(Object.keys(probes).join('\n'));
  process.exit(0);
}
if (selected.some((name) => !Object.hasOwn(cases, name))) throw new Error('Unknown probe name');
const files = Object.entries(cases).filter(([name]) => !selected.length || selected.includes(name)).map(([name, probe]) => {
  const mainClass = `Probe${name}`;
  const source = probe
    ? `${imports}public class ${mainClass} { ${probe[1] ?? ''}\npublic static void main(String[] args) throws Throwable { ${probe[0]} } }`
    : 'void main() { IO.println("compact"); }';
  return { name, mainClass, source, sources: { [`${mainClass}.java`]: source } };
});

mkdirSync(scratch, { recursive: true });
const folder = mkdtempSync(path.join(scratch, 'probes-'));
let jdk;
try {
  jdk = files.map(({ mainClass, source }) => {
    const file = path.join(folder, `${mainClass}.java`);
    writeFileSync(file, source);
    const options = { encoding: 'utf8', timeout: 8_000, cwd: folder };
    const compiled = spawnSync('javac', ['-encoding', 'UTF-8', '-nowarn', '-d', '.', `${mainClass}.java`], options);
    if (compiled.error || compiled.signal) throw compiled.error ?? new Error(compiled.signal);
    if (compiled.status !== 0) return { compile: compiled.stderr };
    const { stdout, stderr, status, error, signal } = spawnSync('java', [
      '-Dfile.encoding=UTF-8', '-Duser.language=en', '-Duser.country=US', '-cp', '.', mainClass,
    ], options);
    if (error || signal) throw error ?? new Error(signal);
    return { stdout, stderr, status };
  });
} finally {
  rmSync(folder, { recursive: true, force: true });
}

// One process each: a program that kills the compiler must not hide the others.
const results = [];
for (const file of files) {
  try {
    results.push((await ask(`${here}/compile-only.mjs`, { engine: 'teavm', leet70, programs: [file] }, leet70Flags)).results[0]);
  } catch (error) {
    results.push({ errors: [{ type: 'the compiler process died', message: /FATAL ERROR: [^\n]*/.exec(error.message)?.[0] ?? error.message.slice(0, 200) }] });
  }
}
const report = [];
for (const [index, { name }] of files.entries()) {
  const real = jdk[index];
  const { bytes, errors } = results[index];
  let teavm;
  if (!bytes) teavm = { compile: errors.map(({ type, message }) => `${type}: ${message}`).join('\n').slice(0, 600) };
  else {
    try {
      const { stdout, stderr, ended } = await ask(`${here}/run-child.mjs`, { engine: 'teavm', leet70, bytes, args: [] }, leet70Flags);
      teavm = { stdout, stderr, ended, size: bytes.length };
    } catch (error) {
      teavm = { harnessError: error.message };
    }
  }
  // The host exposes normal completion and uncaught Wasm exceptions, but no
  // numeric process status. A trap is a separate outcome.
  const same = !real.compile && real.stdout === teavm.stdout && real.stderr === teavm.stderr &&
    ((real.status === 0 && teavm.ended === 'normally') || (real.status === 1 && teavm.ended === 'exception'));
  report.push({ name, same, jdk: real, teavm });
  if (!same) console.log(`${name}\n  JDK:   ${JSON.stringify(real).slice(0, 700)}\n  TeaVM: ${JSON.stringify(teavm).slice(0, 700)}`);
}
console.log(`\n${report.filter(({ same }) => same).length} of ${report.length} the same`);
save(process.env.RESULT ?? (mode === '--follow-ups' ? 'probe-follow-ups' : 'probes-verified'), { machine: machine(), report });
