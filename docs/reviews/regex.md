# Regex checks, 2026-12-31

The compiler grew from 606,789 to 635,064 bytes. The increase of 28,275 bytes
exceeds the 14,000-byte estimate by 14,275. The interim ceiling leaves 30,536
bytes for the remaining work before further savings.

## What the comparison covers

`tools/compare/run tools/compare/Regex.java 5` produced the same 100 cumulative
hashes as JDK 25 across 1,000,000 cases. A separate trial of 200,000 malformed
patterns reported 229 differences, all involving character-name escapes.
The engine rejects closed `\N{...}` escapes as unsupported. It reports a
syntax error for an unclosed name.

Groups, alternatives and character classes share a recursion limit of 512.
The JDK's limit varies with stack space. The deep nesting test compares
the exception type and description, since the exact failure index can vary.

## Matching time

Each row gives nanoseconds per scan of
`WARN 2026-12-31 user=test@example.org total=120 USD 90 café`.
The test compiled each pattern once and reused a matcher. Each scan called
`reset()` and then `find()` until it failed, summing match end positions
plus one. Both runtimes returned the same sums. The table takes the best
of five batches of 2,000 scans after one warmup batch, using JDK 25 and
Node 22 with Liftoff. It excludes pattern compilation and process startup.

| Pattern | JDK 25 | Qahwa |
|---|---:|---:|
| `[a-z]+` | 182 | 2,134 |
| `\d+` | 190 | 2,145 |
| `[a-z]+@[a-z]+\.[a-z]+` | 402 | 2,888 |
| `\s+` | 207 | 2,442 |
| `(\d{4})-(\d{2})-(\d{2})` | 330 | 2,238 |
| `(?i)error\|warn` | 233 | 2,609 |
| `\p{L}+` | 219 | 3,302 |
| `(?<key>\w+)=(?<value>\d+)` | 760 | 8,005 |
| `(?<=USD )\d+` | 277 | 1,812 |
| `\btotal\b` | 206 | 2,909 |
