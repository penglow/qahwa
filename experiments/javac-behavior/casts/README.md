# Limits and casts (A3, A4)

Versions: Eclipse Temurin 25.0.5.1 (`mise x java@temurin-25`), Python 3, arm64 macOS. The second compiler was ECJ 3.47.0, at `/tmp/qahwa-javac-behavior/ecj-3.47.0.jar`, which is not in the repository. Run everything from `experiments/javac-behavior/`.

## Limits (A3)

```
mise x java@temurin-25 -- python3 hostile.py > results/hostile.md            # timed, small stack, through tools/bench
mise x java@temurin-25 -- python3 hostile.py --default-stack CASE:SIZE ...   # outcomes only; the cases used are in results/hostile-default-stack.md
python3 subtype_steps.py > results/subtype-steps.md                          # model of subtyping that counts questions
mise x java@temurin-25 -- java LibraryTypes.java > results/library-types.txt # what java.base's signatures need
python3 nesting.py DIRECTORY ...                                             # deepest nesting in existing Java files
```

## Casts (A4)

```
O=$(mktemp -d); mise x java@temurin-25 -- javac -nowarn -proc:none -d $O casts/Casts.java casts/Pollution.java casts/NullWitness.java
mise x java@temurin-25 -- python3 casts/casts.py $O          # every checkcast javac emits
mise x java@temurin-25 -- java -cp $O Pollution              # where the exception appears
mise x java@temurin-25 -- java -cp $O NullWitness            # Amin and Tate's hole
```

- `Casts.java`: one method per situation. Output in `results/casts.txt`.
- `Pollution.java`: the same situations with a wrong object inside. Output in `results/pollution-javac.txt` and `results/pollution-ecj.txt`, with module names and lambda addresses removed.
- `NullWitness.java`: compiles without warnings under `-Xlint:all -Werror`. Output in `results/null-witness.txt`.
