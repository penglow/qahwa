# Library notes

Java's library, written in Java. When the compiler is built, it checks these sources and stores them as trees (`compiler/store.rs`), in the order of the list in `files`; a new file has to be entered there. The build also refuses a static field whose initializer can read a static field whose initializer runs later in that order, or later in the same class, and names both fields and the calls between them. Comments cost nothing. The stored form knows lambdas but no method references. Files here see each other without imports. What users must not see is package-private; methods that are `native` are "not supported yet", except in `Mem.java`, where the compiler writes them out.

A comment `//@428` at the end of a line says: where the JDK's own code does this, it is on line 428 of its file of the same name. A stack trace then shows the call or failure as `at java.base/java.util.ArrayList.get(ArrayList.java:428)`. The numbers were measured by letting the JDK fail, never read in its source. A line without such a comment is not in any trace. On the line of a class, the number is for the methods that `javac` adds to it (bridges).

`qahwa/Tables.java` is written by `tools/unicode`. `qahwa/Sun.java` and `Angle.java` come from fdlibm and must keep its notice. `tools/compare/methods` and `tools/compare/failures` compare the library with the JDK.
