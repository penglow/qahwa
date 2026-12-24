# Library notes

These comments moved out of the library sources, which are embedded in the compiler, to keep the module small.

- `Mem.java`: Operations that the compiler writes out itself. Addresses are into the module's small linear memory.
- `Numbers.java`: Numbers to text, exactly as Java writes them, without tables: the one power of ten needed is computed in
- `Numbers.java`: 192-bit arithmetic. See docs/research/f8-printing-numbers.md.
- `Numbers.java`: the smallest int has no positive partner
- `Numbers.java`: so that at least two digits come out
- `Numbers.java`: The digits, then the text around them.
- `PrintStream.java`: System.out: bytes are collected in a buffer at address BUFFER and written when it is full or the
- `PrintStream.java`: program ends. Until there are objects, everything here is static.
- `Uncaught.java`: What Java prints when an exception reaches the end of the program.
