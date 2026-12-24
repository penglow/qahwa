# G2. Test programs and their licenses

Searched: 2026-12-23. Versions: licenses read through the GitHub API or the project's page on that day.

## Question

Which existing test programs may we use, and under which license?

## Short answer

Write our own tests and let the JDK give the expected results. Several permissive sources can be added. Do not use the OpenJDK tests, and assume no compatibility kit. This is an engineering reading of the licenses, not legal advice.

## Evidence

Every license below is [read] unless marked. "Commit" means copying files into this repository with their notices; "fetch" means downloading into an ignored folder when testing.

| Source | License | Use | Good for |
|---|---|---|---|
| [TheAlgorithms/Java](https://github.com/TheAlgorithms/Java) | MIT | commit | ordinary programs |
| [exercism/java](https://github.com/exercism/java) | MIT | commit | student-sized programs with tests |
| [Benchmarks Game](https://benchmarksgame-team.pages.debian.net/benchmarksgame/license.html) | Revised (3-clause) BSD | commit | speed |
| [J2CL](https://github.com/google/j2cl) tests | Apache-2.0 | commit | language behaviour |
| [TeaVM](https://github.com/konsoletyper/teavm) tests | Apache-2.0 | commit | language and library behaviour |
| [JavaFuzzer](https://github.com/AzulSystems/JavaFuzzer) | Apache-2.0 | run or commit output | random programs (last changed 2018) |
| [JAttack](https://github.com/EngineeringSoftware/jattack) | Apache-2.0 | run | template-based programs |
| [Guava](https://github.com/google/guava), [Commons Lang](https://github.com/apache/commons-lang) | Apache-2.0 | fetch | large front-end inputs |
| [error-prone](https://github.com/google/error-prone), [google-java-format](https://github.com/google/google-java-format) | Apache-2.0 (the formatter's diff script excepted) | fetch | unusual syntax |
| [JavaParser](https://github.com/javaparser/javaparser) | LGPL or Apache-2.0, our choice | commit under Apache-2.0 | parser |
| [tree-sitter-java](https://github.com/tree-sitter/tree-sitter-java) | MIT | commit | parser |
| [WebAssembly testsuite](https://github.com/WebAssembly/testsuite) | Apache-2.0 | fetch | our Wasm tools, not Java |
| [DaCapo](https://github.com/dacapobench/dacapobench) | Apache-2.0 for the harness; bundled programs not checked | no | too large |
| [Eclipse JDT](https://github.com/eclipse-jdt/eclipse.jdt.core) compiler tests | EPL-2.0 (file header read) | fetch only | rejected programs, generics |
| [Are We Fast Yet](https://github.com/smarr/are-we-fast-yet/blob/master/LICENSE.md) | differs per benchmark | check each file first | speed |
| [Hephaestus](https://github.com/hephaestus-compiler-project/hephaestus), [Thalia](https://github.com/hephaestus-compiler-project/thalia) | GPL-3.0 | run as an outside tool; copy no code | typing bugs |
| [Renaissance](https://github.com/renaissance-benchmarks/renaissance) | GPL-3.0 file present | no | needs threads |
| [OpenJDK](https://github.com/openjdk/jdk/blob/master/LICENSE) tests | GPL-2.0 | no | (test file headers not opened) |
| [Rosetta Code](https://rosettacode.org/wiki/Rosetta_Code:Copyrights) | GNU FDL 1.2 | no | incompatible with most software licenses, as the site itself says |
| [Project CodeNet](https://github.com/IBM/Project_CodeNet) | repository Apache-2.0; license of the submitted programs **not verified** | not until checked | many contest programs |
| IntelliJ test data | **not verified** | not until checked | parser and errors |
| Leet70's own programs | the user's; must not be copied here | run from its folder, read-only, if the user agrees | the real target |

- [read] **The compatibility kit (JCK) is not available to us.** It is free only to implementations based on OpenJDK code, or for work on OpenJDK, under the OCTLA. [openjdk.org](https://openjdk.org/groups/conformance/JckAccess/). Oracle's [OCTLA announcement](https://blogs.oracle.com/java/post/the-openjdk-community-tck-license-agreement-octla) says independent implementations need a commercial license (seen only as a search summary).
- [read] The JLS grants a limited license ([appendix](https://docs.oracle.com/javase/specs/jls/se25/html/spec-license.html)); its text and examples are not free to copy. Keep references and hashes, not sentences or examples.

## Where the frontier is

There is no free conformance suite for Java. A JDK-checked suite of our own, tied to specification rows, is the best substitute.

## Who chose differently, and why

[read] Eclipse's compiler carries its own tests under its own license (header dated 2000–2025). [guessed] J2CL and TeaVM do the same partly to avoid GPL test code; their imported tests were not traced to their origins.

## What it means for Qahwa

1. Commit only our own tests and files under MIT, BSD or Apache-2.0. Keep each source in its own folder with its license and the commit it came from.
2. Put EPL and large sources behind a fetch script, pinned by commit, never committed.
3. Start with our own tests. Add exercism and TheAlgorithms at milestone 2 as "real programs"; many will need library methods that do not exist yet, so count clean refusals separately from failures.
4. Never copy specification examples into tests; write new programs for each rule.

## Still unknown

- Licenses inside individual files that differ from the repository license (check headers when importing).
- Project CodeNet's and IntelliJ's test data terms.
- How many of the listed programs stay inside Qahwa's scope (no threads, files, reflection). Measure by compiling them with `javac` against the allowed library list.
