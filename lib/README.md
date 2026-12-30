# Library notes

Java's library, written in Java. When the compiler is built, it checks these sources and stores them as trees (`compiler/store.rs`), in the order of the list in `files`; a new file has to be entered there. The build also refuses a static field whose initializer can read a static field whose initializer runs later in that order, or later in the same class, and names both fields and the calls between them. Comments cost nothing. The stored form knows lambdas but no method references. Files here see each other without imports. What users must not see is package-private; methods that are `native` are "not supported yet", except in `Mem.java`, where the compiler writes them out.

A comment `//@428` at the end of a line says: where the JDK's own code does this, it is on line 428 of its file of the same name. A stack trace then shows the call or failure as `at java.base/java.util.ArrayList.get(ArrayList.java:428)`. The numbers were measured by letting the JDK fail, never read in its source. A line without such a comment is not in any trace. On the line of a class, the number is for the methods that `javac` adds to it (bridges).

`qahwa/Tables.java` is written by `tools/unicode`. `qahwa/Sun.java` and `Angle.java` come from fdlibm and must keep its notice. `tools/compare/methods` and `tools/compare/failures` compare the library with the JDK.

The comments below are from the time when sources could not have any.

- `Mem.java`: Operations that the compiler writes out itself. Addresses are into the module's small linear memory.
- `Numbers.java`: Numbers to text, exactly as Java writes them, without tables: the one power of ten needed is computed in
- `Numbers.java`: 192-bit arithmetic. See docs/research/f8-printing-numbers.md.
- `Numbers.java`: the smallest int has no positive partner
- `Numbers.java`: so that at least two digits come out
- `Numbers.java`: The digits, then the text around them.
- `Out.java`: System.out: bytes are collected in a buffer at address BUFFER and written when it is full or the
- `Out.java`: program ends. Until there are objects, everything here is static.
- `Uncaught.java`: What Java prints when an exception reaches the end of the program.

## Doc comments

- `Mem.java`: Where a string constant lies, or 0 for null.
- `Mem.java`: Makes room for this many bytes at the end and returns their address.
- `Mem.java`: Writes the stack of an uncaught exception, at most `room` bytes, and returns its whole length.
- `Numbers.java`: The text, then room for three numbers of 192 bits, their product of 384 bits, and the digits.
- `Numbers.java`: `bits` of fraction, the exponent bias including them, the largest exponent, the place of the sign.
- `Numbers.java`: The upper half of the product of two unsigned numbers.
- `Numbers.java`: `g * c / 2^127`, where the last bit also says whether anything was lost.
- `Numbers.java`: Puts the upper 192 bits of 10^e at POWER, by repeated squaring of 10 or 1/10.
- `Numbers.java`: Multiplies the number at `a` by the one at BASE, keeping the upper 192 bits with the top bit set.
- `Numbers.java`: `a % b` for floating-point numbers, exactly.
- `Out.java`: The first half of a character that needs two; the second half may come with the next call.
- `Out.java`: A lone half cannot be written; Java prints a question mark.
- `Out.java`: A constant is its length in bytes, then its text. The length is negative if a lone half is inside.
- `Uncaught.java`: The same inside a static initializer. Lines that both stacks end with are only counted.
