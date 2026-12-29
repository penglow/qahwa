# Tests

One test is one complete program, `<area>/<Name>.java`, with its result next to it in `<Name>.expected`. A program that `javac` must reject has a name starting with `Bad` and holds one mistake.

A program of several files is one file `<area>/<Name>.launch`. `record` runs it with the commands `javac -g` and `java -cp`, so it also tests which class starts and what happens if none can:

```
main: p.C
== A.java
class A {}
== p/C.java
package p;
...
== input
what the program reads
```

```sh
tools/tests record [path...]                      # write .expected files from JDK 25 (needs mise)
tools/tests check --compiler COMMAND [path...]    # compare a compiler with them (needs no Java)
python3 tests/selftest/selftest.py                # prove that check reports every verdict
```

The folders: `numbers`, `flow` and `lines` (which line a stack trace names) belong to milestone 1, `objects`, `arrays` and `strings` to milestone 2, `boxes`, `generics`, `inner` and `lists` to milestone 3, `exceptions`, `lambdas` and `maps` to milestone 4, `launch`, `collections`, `streams`, `format` and `patterns` to milestone 5 (`tools/check` runs these as soon as their steps are done), `student` to several. `snippets.txt` holds small programs and `javac`'s first error for each; see `tools/snippets`. `packages.txt` does the same for access between two packages; see `tools/compare/packages`.

A path is a file or a folder. Without one, both commands take everything here except `selftest/`. Both end with status 1 if anything is wrong.

## What the compiler command must do

`COMMAND` may contain arguments. The checker adds the rest and gives no standard input.

`COMMAND compile FILE.java OUT.wasm`, or `COMMAND compile --main CLASS FILE.java... OUT.wasm`, ends with one of these:

| Status | Meaning |
|---|---|
| 0 | accepted, and `OUT.wasm` holds the binary module |
| 1 | rejected; each line of stderr is `line:column: key`, for example `5:30: compiler.err.not.stmt`, in `javac`'s order |
| 2 | not supported yet; stderr names the feature |
| 4 | accepted, but `java` could not start it; stderr is what it prints then |
| other | the compiler crashed |

`COMMAND run OUT.wasm` runs the module as `java` would: the program's own stdout, stderr and exit status. Status 70 means that the module trapped or could not start. Milestone 1 programs end with 0 or 1.

## Verdicts

`wrong output` (stdout or stderr), `wrong exit status`, `wrongly accepted`, `wrongly rejected`, `wrong error position or key`, `crash` (compiler or running module), `invalid module` (`wasm-tools validate` refuses it), `timeout` (10 s per step, `--timeout` changes it), `not supported yet`. One test can have both wrong output and a wrong exit status.

- Only the first error is compared, as milestone 1 step 5 asks. The files hold every error that `javac` reports by default.
- For an uncaught `StackOverflowError`, the trace lines are neither recorded nor compared: the depth depends on the JVM.

## The .expected file

Only `record` writes it. It holds either the errors, one `line:column: key` per line, or:

```
javac: ok
exit: 0
stdout: 2 bytes
3
stderr: 0 bytes
```

The byte counts make the text exact, including a missing last newline. `record` reports, and ends with status 1 for, a name that does not fit the result and a program that does not end within 10 s (it gets no file). It also notes each rejected test with more than one error, because that is usually more than one mistake. `numbers/BadCharTwo` is the exception: `javac` reports three errors for `'ab'`.
