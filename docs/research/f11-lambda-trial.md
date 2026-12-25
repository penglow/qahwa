# F11: does the inference of milestone 3 carry lambdas?

Step 7 of [milestone 3](../milestone-3.md): a trial on a branch that was thrown away, on 2026-12-24. It typed lambdas and method references as arguments on top of the finished inference (`compiler/src/infer.rs`), with 300 new lines.

**Answer: yes.** Nothing of step 6 has to be changed first. The types of all correct statements in [T1 and T2 with lambdas](../../experiments/inference/lambdas/Lambdas.java) came out as in `javac`, `groupingBy` inside `groupingBy` included. The differences left were left on purpose: lambdas with a block, a wrong number of parameters, and which error comes first or where.

## How it worked

- A lambda or reference that is an argument gets no type of its own. When a method is chosen, only its number of parameters counts, unless its parameters have types or the reference can mean only one method.
- After that it waits in a list, with the type it is given to and the local variables around it. The list is cut off by the same `Mark` as the bounds.
- `close`, which finds the types of all open type arguments, first works through the list: it takes the first one whose parameter types are known, or solves the type arguments they need (`solve` can already do that for a few of them), checks the body, and adds the bound for its result. Then it solves the rest as before.
- A call inside a lambda that is itself open adds its variables and its own lambdas to the same lists.

## What milestone 4 has to add

| Point | What the trial showed |
|---|---|
| Choosing a method for a reference | `pick` takes argument nodes, a reference has only types. The trial added nodes that are not in the tree. Better: arguments are a list of "node or type" |
| Lambdas with typed parameters | Their body is checked once for each method that could be meant. Nested 20 deep with two methods each, that never ends. The type of a body that does not depend on the target has to be kept |
| A body that does not fit while its result type is still open | It is an error of the outermost call, not of the body |
| `c ? lambda : lambda` | Counts as untyped if one of the two is |
| Order | `javac` picks the next lambda by which type arguments depend on which. "The first whose parameters are known" was enough for these cases, but not proven |
| Flow | Variables used in a lambda need the same rule as in local classes, which step 8 builds |
| Size | 9 KB for the types alone, without running lambdas and without `java.util.function` |
