# Parsing Java 25: lookahead, context and student mistakes

Searched: 2026-12-23. Versions: JLS 25 (`.tools/jls25/`), javac from `mise x java@temurin-25`.

## Question

Where does Java's grammar need lookahead or context, how much, and what does javac print for common mistakes?

## Short answer

- A hand-written recursive-descent parser with no backtracking is enough. [guessed, pending a corpus run]
- Only three decisions can look arbitrarily far: the `)` that matches `(` (lambda, cast), the `>` that matches `<` (generic type in an expression), and a qualified name before the token that settles it. Match brackets in the lexer and remember `<` partners; each decision is then constant or amortized linear. [read] `experiments/frontend/src/parse.rs`
- A generic *call* is never confused with less-than: Java writes explicit type arguments after `.` (`this.<T>m()`). [read] §15.12; [measured] `g(a < b, c > (d))` is two comparisons.
- javac reports a missing `;` or `)` once, just after the previous token. Brace mistakes are reported far from their cause.

## Lookahead and context

"Match+1" means the token after the matching bracket. All rows are [read] from the JLS section; the lookahead column is how the prototype parser decides.

| Construct | JLS | Lookahead or context needed |
|---|---|---|
| Declaration or expression statement: `a.b.C x`, `C<D> x`, `C[] x` against `a[i] = 1`, `a.b()` | §14.4, §14.8 | Skip the qualified name. A name, `<` or `[]…name` follows a type. `a < b` alone is not a statement, so `<` settles it |
| `<` inside an expression: `List<String>::new`, `A<B>.C::m`, `T<U>[].class` against `i < n` | §15.13, §15.8.2 | Scan for the matching `>` over type-argument tokens only, then require `::`, `.` or `[]` |
| Cast or parentheses: `(a) -b`, `(int) -b` | §15.16 | Primitive: `(int` `[]`… `)`. Reference: match+1 must be able to start an operand that is not `+ - ++ --` |
| Intersection cast `(A & B) x` | §15.16 | `&` inside the parentheses; same match+1 test |
| Lambda | §15.27 | `x ->`: one token. `( … ) ->`: match+1. Then `(a,` or `(a)` means inferred parameters, else declared ones |
| `->` after a case label | §14.11.1 | Context flag: inside a label or guard, `->` ends the label and never starts a lambda |
| `>>`, `>>>`, `>>=`, `>>>=` | §3.5 | Lex `>` one at a time; join in expressions only if the positions touch |
| Pattern or constant in `case` | §14.11.1, §14.30.1 | After the qualified name (and type arguments, `[]`): a name, `_` or `(` means pattern; `case A.B ->` is a constant |
| Record pattern, also after `instanceof` | §14.30.1, §15.20.2 | Type then `(`; recursive |
| Switch rule or old `case:` | §14.11.1, §15.28.1 | `->` or `:` after the label. Statement or expression switch is decided by position |
| `var` | §14.4, §15.27.1 | A type name position only; `class var {}` is an error [measured] |
| `yield` | §14.21 | Statement if the next token can start an expression; `yield = 1`, `yield++;` stay expressions (`++`/`--` needs a second token) |
| `record` | §8.10 | `record` Name then `(` or `<`: two tokens |
| `sealed`, `non-sealed` | §8.1.1.2 | Next token is a modifier, `class`, `interface` or `@`; `non-sealed` is three *touching* tokens |
| `permits`, `when` | §8.1.6, §14.11.1 | Position only. [measured] `case P(var when) when when > 0` compiles |
| `import module m;` | §7.5.5 | `module` followed by a name, not `.` |
| Compact source file (top-level methods and fields) | §7.3, §8.1.8 | No lookahead: parse members as they come; if any method or field is at top level, the unit is compact |
| Method, field, constructor, compact constructor | §8.3, §8.4, §8.8, §8.10.4 | `Name (` with no type is a constructor; `Name {` in a record is a compact one; else `(` after type and name means method |
| `_` | §3.8 | A declared name the checker restricts |
| Dangling `else` | §14.5 | Binds to the nearest `if`; recursive descent does this |

The contextual keywords are `exports, module, non-sealed, open, opens, permits, provides, record, requires, sealed, to, transitive, uses, var, when, with, yield`. [read] §3.9. Lex them as identifiers and compare interned ids at the positions above.

## javac on student mistakes

All [measured]; `line:column` from `-XDrawDiagnostics`.

| Mistake | First diagnostic | Where |
|---|---|---|
| Missing `;` (local, call, return, field) | `expected: ';'` | just after the last token of the line; one error |
| `println(1;` | `expected2: ')', ','` | at the `;` |
| `if (x > 0 {` / `if x > 0) {` | `expected: ')'` / `expected: '('` | one error |
| Extra `)` | `expected: ';'` | one error |
| `a[0 = 1;` | `expected: ']'`, then `not.stmt` | two errors |
| Method or class missing its last `}` | `premature.eof` | last line |
| `if` block not closed, `static` method follows | `illegal.start.of.expr` | at the next method |
| Same, non-static `void g() {}` follows | `illegal.start.of.expr`, `expected: ';'`, `premature.eof` | three errors |
| One `}` too many, or `{` forgotten | `class.method.or.field.expected` | at the **last** `}`, not at the cause; later methods are legal compact-file members |
| `for (int i = 0, i < 3, i++)` | `expected: ';'`, `illegal.start.of.type` | two errors |
| `if (c); {…} else` | `else.without.if` | at `else` |
| Unclosed string / comment | `unclosed.str.lit` / `unclosed.comment` + `premature.eof` | at the opening |
| `int goto = 1;` | `not.stmt`, `expected: ';'` | |
| `static f() {}` | `invalid.meth.decl.ret.type.req` | |
| `static void f(); {` | `missing.meth.body.or.decl.abstract` | |
| `yield(1);` outside a switch | `no.switch.expression.qualify` | |
| `var a[] = …` | `restricted.type.not.allowed.array: var` | |
| `int x = a b;` | `expected: ';'`, `not.stmt` | |
| `int x = a > > 1;` | `illegal.start.of.expr` | spaces really split the operator |
| `(Integer) -a` | `cant.resolve.location … Integer` | parsed as subtraction, fails in the checker |
| `if (a = b)` (ints) | `prob.found.req … int, boolean` | not a parse error |

## Where the frontier is

Fast front ends (Zig, Carbon) use flat token and node arrays with index links; that is what `experiments/frontend` follows. No published Java parser result was verified here. Match the shape, do not copy code.

## Who chose differently

Parser-generator grammars for Java resolve several of the rows above with predicates or backtracking. [guessed: none was inspected] javac's source was not read.

## What it means for Qahwa

1. Recursive descent, one token array, no backtracking. The lexer records matching `()[]{}`; the parser caches `<` partners.
2. Keep each lookahead above as one named function with a test pair (both readings).
3. For errors, aim at javac's **first** diagnostic: same key, line and column. Put "expected X" at the end of the previous token. Do not try to reproduce javac's follow-on errors.
4. For brace errors, print javac's line, then add a hint found from indentation (the first `}` or method header whose indentation disagrees). The hint is a design idea, not measured.
5. Add the 39 programs in `experiments/parsing/` as golden tests.

## Still unknown

- Whether the prototype parser accepts a large corpus and rejects what javac rejects. Not checked here; see the E1 note, or run `experiments/frontend/repeat.sh --verify`.
- Recovery after the first error (see A6).
- Mistakes not tried: unbalanced quotes in `char`, stray Unicode, `else if` chains with a lost brace in a `switch`.
- How deep nesting may go before the recursive parser needs its own depth limit; test generated inputs against javac.

Repeat: `mise x java@temurin-25 -- sh experiments/parsing/mistakes.sh` and `.../grammar.sh`.
