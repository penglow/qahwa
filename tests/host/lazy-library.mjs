// Compiles programs that trigger different lazy library blocks (hot, cold, JDK names,
// non-ASCII identifiers, and error keys) in one compiler instance in both orders, and
// checks that every result matches a fresh instance byte for byte.
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { load } from "../../host/compiler.mjs";

const root = join(import.meta.dirname, "../..");
const compiler = readFileSync(join(root, "compiler/target/qahwa.wasm"));

const programs = [
  {
    name: "Hot.java",
    text: `public class Hot {
      public static void main(String[] args) {
        System.out.println("ok".length());
      }
    }`,
  },
  {
    name: "ColdMap.java",
    text: `import java.util.HashMap;
    import java.math.BigInteger;
    public class ColdMap {
      public static void main(String[] args) {
        HashMap<String, BigInteger> map = new HashMap<>();
        map.put("n", BigInteger.valueOf(42));
        System.out.println(map.get("n"));
      }
    }`,
  },
  {
    name: "UnicodeId.java",
    text: `public class UnicodeId {
      public static void main(String[] args) {
        int caf\u00e9 = 7;
        System.out.println(caf\u00e9 + 1);
      }
    }`,
  },
  {
    name: "Wrong.java",
    text: `public class Wrong {
      public static void main(String[] args) {
        int x = "nope";
      }
    }`,
  },
  {
    name: "Decimals.java",
    text: `import java.math.*;
    public class Decimals {
      public static void main(String[] args) {
        BigDecimal a = new BigDecimal("12.345");
        BigDecimal b = new BigDecimal("6.78");
        System.out.println(a.add(b, MathContext.DECIMAL64));
      }
    }`,
  },
  {
    name: "HotAgain.java",
    text: `public class HotAgain {
      public static void main(String[] args) {
        int sum = 0;
        for (int i = 0; i < 5; i++) sum += i;
        System.out.println(sum);
      }
    }`,
  },
];

const fresh = programs.map((p) => load(compiler)([p]));
assert.ok(fresh[0].module?.length > 0, "Hot.java compiles");
assert.ok(fresh[1].module?.length > 0, "ColdMap.java compiles");
assert.ok(fresh[2].module?.length > 0, "UnicodeId.java compiles");
assert.ok(fresh[3].errors?.length > 0, "Wrong.java reports errors");
assert.ok(fresh[4].module?.length > 0, "Decimals.java compiles");
assert.ok(fresh[5].module?.length > 0, "HotAgain.java compiles");

const forward = load(compiler);
for (let i = 0; i < programs.length; i++) {
  assert.deepEqual(forward([programs[i]]), fresh[i], `forward mismatch at ${programs[i].name}`);
}

const backward = load(compiler);
for (let i = programs.length - 1; i >= 0; i--) {
  assert.deepEqual(backward([programs[i]]), fresh[i], `backward mismatch at ${programs[i].name}`);
}

console.log(`lazy-library: ${programs.length} programs matched fresh instances in both orders`);
