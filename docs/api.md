# What Qahwa has of Java's library

Written by `tools/api`, which also checks that every class and member here has exactly the JDK 25's signature. A number in brackets counts methods with the same name. 245 classes, 2809 members.

## java.io

### BufferedReader

```java
BufferedReader(Reader)
BufferedReader(Reader, int)
Stream<String> lines()
String readLine()
boolean markSupported()
boolean ready()
int read()
int read(char[], int, int)
long skip(long)
void close()
void mark(int)
void reset()
```

### ByteArrayInputStream

```java
ByteArrayInputStream(byte[])
ByteArrayInputStream(byte[], int, int)
boolean markSupported()
int available()
int read()
int read(byte[], int, int)
long skip(long)
protected byte[] buf
protected int count
protected int mark
protected int pos
void close()
void mark(int)
void reset()
```

Not there yet: `readAllBytes`, `readNBytes`, `transferTo`

### Closeable

```java
void close()
```

### EOFException

```java
EOFException()
EOFException(String)
```

### FileNotFoundException

```java
FileNotFoundException()
FileNotFoundException(String)
```

### IOException

```java
IOException()
IOException(String)
IOException(String, Throwable)
IOException(Throwable)
```

### InputStream

```java
InputStream()
boolean markSupported()
byte[] readAllBytes()
byte[] readNBytes(int)
int available()
int read()
int read(byte[])
int read(byte[], int, int)
long skip(long)
void close()
void mark(int)
void reset()
```

Not there yet: `nullInputStream`, `readNBytes`, `skipNBytes`, `transferTo`

### InputStreamReader

```java
InputStreamReader(InputStream)
InputStreamReader(InputStream, Charset)
InputStreamReader(InputStream, String)
String getEncoding()
boolean ready()
int read()
int read(char[], int, int)
void close()
```

Not there yet: `constructors`, `read`

### PrintStream

```java
PrintStream format(Locale, String, Object...)
PrintStream format(String, Object...)
PrintStream printf(Locale, String, Object...)
PrintStream printf(String, Object...)
void flush()
void print(Object)
void print(String)
void print(boolean)
void print(char)
void print(char[])
void print(double)
void print(float)
void print(int)
void print(long)
void println()
void println(Object)
void println(String)
void println(boolean)
void println(char)
void println(char[])
void println(double)
void println(float)
void println(int)
void println(long)
```

Not there yet: `append` (3), `charset`, `checkError`, `clearError`, `close`, `constructors` (10), `setError`, `write` (3), `writeBytes`

### Reader

```java
boolean markSupported()
boolean ready()
int read()
int read(CharBuffer)
int read(char[])
int read(char[], int, int)
long skip(long)
protected Object lock
protected Reader()
protected Reader(Object)
void close()
void mark(int)
void reset()
```

Not there yet: `nullReader`, `of`, `readAllAsString`, `readAllLines`, `transferTo`

### Serializable

### StringReader

```java
StringReader(String)
boolean markSupported()
boolean ready()
int read()
int read(char[], int, int)
long skip(long)
void close()
void mark(int)
void reset()
```

### UncheckedIOException

```java
IOException getCause()
UncheckedIOException(IOException)
UncheckedIOException(String, IOException)
```

### UnsupportedEncodingException

```java
UnsupportedEncodingException()
UnsupportedEncodingException(String)
```

## java.lang

### AbstractMethodError

```java
AbstractMethodError()
AbstractMethodError(String)
```

### ArithmeticException

```java
ArithmeticException()
ArithmeticException(String)
```

### ArrayIndexOutOfBoundsException

```java
ArrayIndexOutOfBoundsException()
ArrayIndexOutOfBoundsException(String)
ArrayIndexOutOfBoundsException(int)
```

### ArrayStoreException

```java
ArrayStoreException()
ArrayStoreException(String)
```

### AssertionError

```java
AssertionError()
AssertionError(Object)
AssertionError(String, Throwable)
AssertionError(boolean)
AssertionError(char)
AssertionError(double)
AssertionError(float)
AssertionError(int)
AssertionError(long)
```

### AutoCloseable

```java
void close()
```

### Boolean

```java
Boolean(String)
Boolean(boolean)
String toString()
boolean booleanValue()
boolean equals(Object)
int compareTo(Boolean)
int hashCode()
static Boolean valueOf(String)
static Boolean valueOf(boolean)
static String toString(boolean)
static boolean logicalAnd(boolean, boolean)
static boolean logicalOr(boolean, boolean)
static boolean logicalXor(boolean, boolean)
static boolean parseBoolean(String)
static final Boolean FALSE
static final Boolean TRUE
static int compare(boolean, boolean)
static int hashCode(boolean)
```

Not there yet: `TYPE`, `describeConstable`, `getBoolean`

### Byte

```java
Byte(String)
Byte(byte)
String toString()
boolean equals(Object)
byte byteValue()
double doubleValue()
float floatValue()
int compareTo(Byte)
int hashCode()
int intValue()
long longValue()
short shortValue()
static Byte valueOf(String)
static Byte valueOf(String, int)
static Byte valueOf(byte)
static String toString(byte)
static byte parseByte(String)
static byte parseByte(String, int)
static final byte MAX_VALUE
static final byte MIN_VALUE
static final int BYTES
static final int SIZE
static int compare(byte, byte)
static int compareUnsigned(byte, byte)
static int hashCode(byte)
static int toUnsignedInt(byte)
static long toUnsignedLong(byte)
```

Not there yet: `TYPE`, `decode`, `describeConstable`

### CharSequence

```java
CharSequence subSequence(int, int)
IntStream chars()
String toString()
boolean isEmpty()
char charAt(int)
int length()
```

Not there yet: `codePoints`, `compare`, `getChars`

### Character

```java
Character(char)
String toString()
boolean equals(Object)
char charValue()
int compareTo(Character)
int hashCode()
static Character valueOf(char)
static String toString(char)
static String toString(int)
static boolean isAlphabetic(int)
static boolean isDigit(char)
static boolean isDigit(int)
static boolean isHighSurrogate(char)
static boolean isLetter(char)
static boolean isLetter(int)
static boolean isLetterOrDigit(char)
static boolean isLetterOrDigit(int)
static boolean isLowSurrogate(char)
static boolean isLowerCase(char)
static boolean isLowerCase(int)
static boolean isSpaceChar(char)
static boolean isSpaceChar(int)
static boolean isSurrogate(char)
static boolean isUpperCase(char)
static boolean isUpperCase(int)
static boolean isWhitespace(char)
static boolean isWhitespace(int)
static char forDigit(int, int)
static char highSurrogate(int)
static char lowSurrogate(int)
static char reverseBytes(char)
static char toLowerCase(char)
static char toUpperCase(char)
static final char MAX_VALUE
static final char MIN_VALUE
static final int BYTES
static final int MAX_CODE_POINT
static final int MAX_RADIX
static final int MIN_CODE_POINT
static final int MIN_RADIX
static final int SIZE
static int charCount(int)
static int compare(char, char)
static int digit(char, int)
static int digit(int, int)
static int getNumericValue(char)
static int getNumericValue(int)
static int hashCode(char)
static int toCodePoint(char, char)
static int toLowerCase(int)
static int toUpperCase(int)
```

Not there yet: `COMBINING_SPACING_MARK`, `CONNECTOR_PUNCTUATION`, `CONTROL`, `CURRENCY_SYMBOL`, `DASH_PUNCTUATION`, `DECIMAL_DIGIT_NUMBER`, `DIRECTIONALITY_ARABIC_NUMBER`, `DIRECTIONALITY_BOUNDARY_NEUTRAL`, `DIRECTIONALITY_COMMON_NUMBER_SEPARATOR`, `DIRECTIONALITY_EUROPEAN_NUMBER`, `DIRECTIONALITY_EUROPEAN_NUMBER_SEPARATOR`, `DIRECTIONALITY_EUROPEAN_NUMBER_TERMINATOR`, `DIRECTIONALITY_FIRST_STRONG_ISOLATE`, `DIRECTIONALITY_LEFT_TO_RIGHT`, `DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING`, `DIRECTIONALITY_LEFT_TO_RIGHT_ISOLATE`, `DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE`, `DIRECTIONALITY_NONSPACING_MARK`, `DIRECTIONALITY_OTHER_NEUTRALS`, `DIRECTIONALITY_PARAGRAPH_SEPARATOR`, `DIRECTIONALITY_POP_DIRECTIONAL_FORMAT`, `DIRECTIONALITY_POP_DIRECTIONAL_ISOLATE`, `DIRECTIONALITY_RIGHT_TO_LEFT`, `DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC`, `DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING`, `DIRECTIONALITY_RIGHT_TO_LEFT_ISOLATE`, `DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE`, `DIRECTIONALITY_SEGMENT_SEPARATOR`, `DIRECTIONALITY_UNDEFINED`, `DIRECTIONALITY_WHITESPACE`, `ENCLOSING_MARK`, `END_PUNCTUATION`, `FINAL_QUOTE_PUNCTUATION`, `FORMAT`, `INITIAL_QUOTE_PUNCTUATION`, `LETTER_NUMBER`, `LINE_SEPARATOR`, `LOWERCASE_LETTER`, `MATH_SYMBOL`, `MAX_HIGH_SURROGATE`, `MAX_LOW_SURROGATE`, `MAX_SURROGATE`, `MIN_HIGH_SURROGATE`, `MIN_LOW_SURROGATE`, `MIN_SUPPLEMENTARY_CODE_POINT`, `MIN_SURROGATE`, `MODIFIER_LETTER`, `MODIFIER_SYMBOL`, `NON_SPACING_MARK`, `OTHER_LETTER`, `OTHER_NUMBER`, `OTHER_PUNCTUATION`, `OTHER_SYMBOL`, `PARAGRAPH_SEPARATOR`, `PRIVATE_USE`, `SPACE_SEPARATOR`, `START_PUNCTUATION`, `SURROGATE`, `TITLECASE_LETTER`, `TYPE`, `UNASSIGNED`, `UPPERCASE_LETTER`, `codePointAt` (3), `codePointBefore` (3), `codePointCount` (2), `codePointOf`, `describeConstable`, `getDirectionality` (2), `getName`, `getType` (2), `isBmpCodePoint`, `isDefined` (2), `isEmoji`, `isEmojiComponent`, `isEmojiModifier`, `isEmojiModifierBase`, `isEmojiPresentation`, `isExtendedPictographic`, `isISOControl` (2), `isIdentifierIgnorable` (2), `isIdeographic`, `isJavaIdentifierPart` (2), `isJavaIdentifierStart` (2), `isJavaLetter`, `isJavaLetterOrDigit`, `isMirrored` (2), `isSpace`, `isSupplementaryCodePoint`, `isSurrogatePair`, `isTitleCase` (2), `isUnicodeIdentifierPart` (2), `isUnicodeIdentifierStart` (2), `isValidCodePoint`, `offsetByCodePoints` (2), `toChars` (2), `toTitleCase` (2)

### Class

```java
Class<?> getComponentType()
String getName()
String getPackageName()
String getSimpleName()
String getTypeName()
String toString()
T cast(Object)
T[] getEnumConstants()
boolean isAnonymousClass()
boolean isArray()
boolean isEnum()
boolean isInstance(Object)
boolean isInterface()
boolean isPrimitive()
boolean isRecord()
```

Not there yet: `accessFlags`, `arrayType`, `asSubclass`, `componentType`, `describeConstable`, `descriptorString`, `desiredAssertionStatus`, `forName` (3), `forPrimitiveName`, `getAnnotatedInterfaces`, `getAnnotatedSuperclass`, `getAnnotation`, `getAnnotations`, `getAnnotationsByType`, `getCanonicalName`, `getClassLoader`, `getClasses`, `getConstructor`, `getConstructors`, `getDeclaredAnnotation`, `getDeclaredAnnotations`, `getDeclaredAnnotationsByType`, `getDeclaredClasses`, `getDeclaredConstructor`, `getDeclaredConstructors`, `getDeclaredField`, `getDeclaredFields`, `getDeclaredMethod`, `getDeclaredMethods`, `getDeclaringClass`, `getEnclosingClass`, `getEnclosingConstructor`, `getEnclosingMethod`, `getField`, `getFields`, `getGenericInterfaces`, `getGenericSuperclass`, `getInterfaces`, `getMethod`, `getMethods`, `getModifiers`, `getModule`, `getNestHost`, `getNestMembers`, `getPackage`, `getPermittedSubclasses`, `getProtectionDomain`, `getRecordComponents`, `getResource`, `getResourceAsStream`, `getSigners`, `getSuperclass`, `getTypeParameters`, `isAnnotation`, `isAnnotationPresent`, `isAssignableFrom`, `isHidden`, `isLocalClass`, `isMemberClass`, `isNestmateOf`, `isSealed`, `isSynthetic`, `newInstance`, `toGenericString`

### ClassCastException

```java
ClassCastException()
ClassCastException(String)
```

### ClassNotFoundException

```java
ClassNotFoundException()
ClassNotFoundException(String)
ClassNotFoundException(String, Throwable)
Throwable getException()
```

### CloneNotSupportedException

```java
CloneNotSupportedException()
CloneNotSupportedException(String)
```

### Cloneable

### Comparable

```java
int compareTo(T)
```

### Deprecated

```java
String since()
boolean forRemoval()
```

### Double

```java
Double(String)
Double(double)
String toString()
boolean equals(Object)
boolean isInfinite()
boolean isNaN()
byte byteValue()
double doubleValue()
float floatValue()
int compareTo(Double)
int hashCode()
int intValue()
long longValue()
short shortValue()
static Double valueOf(String)
static Double valueOf(double)
static String toString(double)
static boolean isFinite(double)
static boolean isInfinite(double)
static boolean isNaN(double)
static double longBitsToDouble(long)
static double max(double, double)
static double min(double, double)
static double parseDouble(String)
static double sum(double, double)
static final double MAX_VALUE
static final double MIN_NORMAL
static final double MIN_VALUE
static final double NEGATIVE_INFINITY
static final double NaN
static final double POSITIVE_INFINITY
static final int BYTES
static final int MAX_EXPONENT
static final int MIN_EXPONENT
static final int PRECISION
static final int SIZE
static int compare(double, double)
static int hashCode(double)
static long doubleToLongBits(double)
static long doubleToRawLongBits(double)
```

Not there yet: `TYPE`, `describeConstable`, `resolveConstantDesc`, `toHexString`

### Enum

```java
String toString()
final Class<E> getDeclaringClass()
final String name()
final boolean equals(Object)
final int compareTo(E)
final int hashCode()
final int ordinal()
protected Enum(String, int)
protected final Object clone()
static <T extends Enum<T>> T valueOf(Class<T>, String)
```

Not there yet: `describeConstable`, `finalize`

### Error

```java
Error()
Error(String)
Error(String, Throwable)
Error(Throwable)
protected Error(String, Throwable, boolean, boolean)
```

### Exception

```java
Exception()
Exception(String)
Exception(String, Throwable)
Exception(Throwable)
protected Exception(String, Throwable, boolean, boolean)
```

### ExceptionInInitializerError

```java
ExceptionInInitializerError()
ExceptionInInitializerError(String)
ExceptionInInitializerError(Throwable)
Throwable getException()
```

### Float

```java
Float(String)
Float(double)
Float(float)
String toString()
boolean equals(Object)
boolean isInfinite()
boolean isNaN()
byte byteValue()
double doubleValue()
float floatValue()
int compareTo(Float)
int hashCode()
int intValue()
long longValue()
short shortValue()
static Float valueOf(String)
static Float valueOf(float)
static String toString(float)
static boolean isFinite(float)
static boolean isInfinite(float)
static boolean isNaN(float)
static final float MAX_VALUE
static final float MIN_NORMAL
static final float MIN_VALUE
static final float NEGATIVE_INFINITY
static final float NaN
static final float POSITIVE_INFINITY
static final int BYTES
static final int MAX_EXPONENT
static final int MIN_EXPONENT
static final int PRECISION
static final int SIZE
static float intBitsToFloat(int)
static float max(float, float)
static float min(float, float)
static float parseFloat(String)
static float sum(float, float)
static int compare(float, float)
static int floatToIntBits(float)
static int floatToRawIntBits(float)
static int hashCode(float)
```

Not there yet: `TYPE`, `describeConstable`, `float16ToFloat`, `floatToFloat16`, `resolveConstantDesc`, `toHexString`

### FunctionalInterface

### IO

```java
static String readln()
static String readln(String)
static void print(Object)
static void println()
static void println(Object)
```

### IllegalArgumentException

```java
IllegalArgumentException()
IllegalArgumentException(String)
IllegalArgumentException(String, Throwable)
IllegalArgumentException(Throwable)
```

### IllegalMonitorStateException

```java
IllegalMonitorStateException()
IllegalMonitorStateException(String)
```

### IllegalStateException

```java
IllegalStateException()
IllegalStateException(String)
IllegalStateException(String, Throwable)
IllegalStateException(Throwable)
```

### IncompatibleClassChangeError

```java
IncompatibleClassChangeError()
IncompatibleClassChangeError(String)
```

### IndexOutOfBoundsException

```java
IndexOutOfBoundsException()
IndexOutOfBoundsException(String)
IndexOutOfBoundsException(int)
IndexOutOfBoundsException(long)
```

### Integer

```java
Integer(String)
Integer(int)
String toString()
boolean equals(Object)
byte byteValue()
double doubleValue()
float floatValue()
int compareTo(Integer)
int hashCode()
int intValue()
long longValue()
short shortValue()
static Integer valueOf(String)
static Integer valueOf(String, int)
static Integer valueOf(int)
static String toBinaryString(int)
static String toHexString(int)
static String toOctalString(int)
static String toString(int)
static String toString(int, int)
static String toUnsignedString(int)
static String toUnsignedString(int, int)
static final int BYTES
static final int MAX_VALUE
static final int MIN_VALUE
static final int SIZE
static int bitCount(int)
static int compare(int, int)
static int compareUnsigned(int, int)
static int divideUnsigned(int, int)
static int hashCode(int)
static int highestOneBit(int)
static int lowestOneBit(int)
static int max(int, int)
static int min(int, int)
static int numberOfLeadingZeros(int)
static int numberOfTrailingZeros(int)
static int parseInt(CharSequence, int, int, int)
static int parseInt(String)
static int parseInt(String, int)
static int remainderUnsigned(int, int)
static int reverse(int)
static int reverseBytes(int)
static int rotateLeft(int, int)
static int rotateRight(int, int)
static int signum(int)
static int sum(int, int)
static long toUnsignedLong(int)
```

Not there yet: `TYPE`, `compress`, `decode`, `describeConstable`, `expand`, `getInteger` (3), `parseUnsignedInt` (3), `resolveConstantDesc`

### InternalError

```java
InternalError()
InternalError(String)
InternalError(String, Throwable)
InternalError(Throwable)
```

### InterruptedException

```java
InterruptedException()
InterruptedException(String)
```

### Iterable

```java
Iterator<T> iterator()
Spliterator<T> spliterator()
void forEach(Consumer<? super T>)
```

### LinkageError

```java
LinkageError()
LinkageError(String)
LinkageError(String, Throwable)
```

### Long

```java
Long(String)
Long(long)
String toString()
boolean equals(Object)
byte byteValue()
double doubleValue()
float floatValue()
int compareTo(Long)
int hashCode()
int intValue()
long longValue()
short shortValue()
static Long valueOf(String)
static Long valueOf(String, int)
static Long valueOf(long)
static String toBinaryString(long)
static String toHexString(long)
static String toOctalString(long)
static String toString(long)
static String toString(long, int)
static String toUnsignedString(long)
static String toUnsignedString(long, int)
static final int BYTES
static final int SIZE
static final long MAX_VALUE
static final long MIN_VALUE
static int bitCount(long)
static int compare(long, long)
static int compareUnsigned(long, long)
static int hashCode(long)
static int numberOfLeadingZeros(long)
static int numberOfTrailingZeros(long)
static int signum(long)
static long divideUnsigned(long, long)
static long highestOneBit(long)
static long lowestOneBit(long)
static long max(long, long)
static long min(long, long)
static long parseLong(CharSequence, int, int, int)
static long parseLong(String)
static long parseLong(String, int)
static long remainderUnsigned(long, long)
static long reverse(long)
static long reverseBytes(long)
static long rotateLeft(long, int)
static long rotateRight(long, int)
static long sum(long, long)
```

Not there yet: `TYPE`, `compress`, `decode`, `describeConstable`, `expand`, `getLong` (3), `parseUnsignedLong` (3), `resolveConstantDesc`

### MatchException

```java
MatchException(String, Throwable)
```

### Math

```java
static double abs(double)
static double acos(double)
static double asin(double)
static double atan(double)
static double atan2(double, double)
static double cbrt(double)
static double ceil(double)
static double clamp(double, double, double)
static double copySign(double, double)
static double cos(double)
static double cosh(double)
static double exp(double)
static double expm1(double)
static double floor(double)
static double fma(double, double, double)
static double hypot(double, double)
static double log(double)
static double log10(double)
static double log1p(double)
static double max(double, double)
static double min(double, double)
static double nextDown(double)
static double nextUp(double)
static double pow(double, double)
static double random()
static double rint(double)
static double scalb(double, int)
static double signum(double)
static double sin(double)
static double sinh(double)
static double sqrt(double)
static double tan(double)
static double tanh(double)
static double toDegrees(double)
static double toRadians(double)
static double ulp(double)
static final double E
static final double PI
static final double TAU
static float abs(float)
static float clamp(float, float, float)
static float copySign(float, float)
static float fma(float, float, float)
static float max(float, float)
static float min(float, float)
static float nextDown(float)
static float nextUp(float)
static float scalb(float, int)
static float signum(float)
static float ulp(float)
static int abs(int)
static int absExact(int)
static int addExact(int, int)
static int ceilDiv(int, int)
static int ceilMod(int, int)
static int ceilMod(long, int)
static int clamp(long, int, int)
static int decrementExact(int)
static int divideExact(int, int)
static int floorDiv(int, int)
static int floorMod(int, int)
static int floorMod(long, int)
static int getExponent(double)
static int getExponent(float)
static int incrementExact(int)
static int max(int, int)
static int min(int, int)
static int multiplyExact(int, int)
static int negateExact(int)
static int round(float)
static int subtractExact(int, int)
static int toIntExact(long)
static long abs(long)
static long absExact(long)
static long addExact(long, long)
static long ceilDiv(long, int)
static long ceilDiv(long, long)
static long ceilMod(long, long)
static long clamp(long, long, long)
static long decrementExact(long)
static long divideExact(long, long)
static long floorDiv(long, int)
static long floorDiv(long, long)
static long floorMod(long, long)
static long incrementExact(long)
static long max(long, long)
static long min(long, long)
static long multiplyExact(long, int)
static long multiplyExact(long, long)
static long multiplyFull(int, int)
static long multiplyHigh(long, long)
static long negateExact(long)
static long round(double)
static long subtractExact(long, long)
```

Not there yet: `IEEEremainder`, `ceilDivExact` (2), `floorDivExact` (2), `nextAfter` (2), `powExact` (2), `unsignedMultiplyExact` (3), `unsignedMultiplyHigh`, `unsignedPowExact` (2)

### NegativeArraySizeException

```java
NegativeArraySizeException()
NegativeArraySizeException(String)
```

### NoClassDefFoundError

```java
NoClassDefFoundError()
NoClassDefFoundError(String)
```

### NullPointerException

```java
NullPointerException()
NullPointerException(String)
```

Not there yet: `fillInStackTrace`, `getMessage`

### Number

```java
Number()
byte byteValue()
double doubleValue()
float floatValue()
int intValue()
long longValue()
short shortValue()
```

### NumberFormatException

```java
NumberFormatException()
NumberFormatException(String)
```

### Object

```java
Object()
String toString()
boolean equals(Object)
final Class<?> getClass()
int hashCode()
protected Object clone()
```

Not there yet: `finalize`, `notify`, `notifyAll`, `wait` (3)

### OutOfMemoryError

```java
OutOfMemoryError()
OutOfMemoryError(String)
```

### Override

### Readable

```java
int read(CharBuffer)
```

### Record

```java
String toString()
boolean equals(Object)
int hashCode()
protected Record()
```

### ReflectiveOperationException

```java
ReflectiveOperationException()
ReflectiveOperationException(String)
ReflectiveOperationException(String, Throwable)
ReflectiveOperationException(Throwable)
```

### Runnable

```java
void run()
```

### RuntimeException

```java
RuntimeException()
RuntimeException(String)
RuntimeException(String, Throwable)
RuntimeException(Throwable)
protected RuntimeException(String, Throwable, boolean, boolean)
```

### SafeVarargs

### SecurityException

```java
SecurityException()
SecurityException(String)
SecurityException(String, Throwable)
SecurityException(Throwable)
```

### Short

```java
Short(String)
Short(short)
String toString()
boolean equals(Object)
byte byteValue()
double doubleValue()
float floatValue()
int compareTo(Short)
int hashCode()
int intValue()
long longValue()
short shortValue()
static Short valueOf(String)
static Short valueOf(String, int)
static Short valueOf(short)
static String toString(short)
static final int BYTES
static final int SIZE
static final short MAX_VALUE
static final short MIN_VALUE
static int compare(short, short)
static int compareUnsigned(short, short)
static int hashCode(short)
static int toUnsignedInt(short)
static long toUnsignedLong(short)
static short parseShort(String)
static short parseShort(String, int)
static short reverseBytes(short)
```

Not there yet: `TYPE`, `decode`, `describeConstable`

### StackOverflowError

```java
StackOverflowError()
StackOverflowError(String)
```

### StackTraceElement

```java
StackTraceElement(String, String, String, String, String, String, int)
StackTraceElement(String, String, String, int)
String getClassLoaderName()
String getClassName()
String getFileName()
String getMethodName()
String getModuleName()
String getModuleVersion()
String toString()
boolean equals(Object)
boolean isNativeMethod()
int getLineNumber()
int hashCode()
```

### String

```java
CharSequence subSequence(int, int)
IntStream chars()
Stream<String> lines()
String concat(String)
String formatted(Object...)
String intern()
String repeat(int)
String replace(CharSequence, CharSequence)
String replace(char, char)
String replaceAll(String, String)
String replaceFirst(String, String)
String strip()
String stripLeading()
String stripTrailing()
String substring(int)
String substring(int, int)
String toLowerCase()
String toLowerCase(Locale)
String toString()
String toUpperCase()
String toUpperCase(Locale)
String trim()
String()
String(String)
String(StringBuilder)
String(byte[])
String(byte[], Charset)
String(byte[], String)
String(byte[], int)
String(byte[], int, int)
String(byte[], int, int, Charset)
String(byte[], int, int, String)
String(byte[], int, int, int)
String(char[])
String(char[], int, int)
String(int[], int, int)
String[] split(String)
String[] split(String, int)
String[] splitWithDelimiters(String, int)
boolean contains(CharSequence)
boolean contentEquals(CharSequence)
boolean endsWith(String)
boolean equals(Object)
boolean equalsIgnoreCase(String)
boolean isBlank()
boolean isEmpty()
boolean matches(String)
boolean regionMatches(boolean, int, String, int, int)
boolean regionMatches(int, String, int, int)
boolean startsWith(String)
boolean startsWith(String, int)
byte[] getBytes()
byte[] getBytes(Charset)
byte[] getBytes(String)
char charAt(int)
char[] toCharArray()
int codePointAt(int)
int codePointCount(int, int)
int compareTo(String)
int compareToIgnoreCase(String)
int hashCode()
int indexOf(String)
int indexOf(String, int)
int indexOf(String, int, int)
int indexOf(int)
int indexOf(int, int)
int indexOf(int, int, int)
int lastIndexOf(String)
int lastIndexOf(String, int)
int lastIndexOf(int)
int lastIndexOf(int, int)
int length()
static String copyValueOf(char[])
static String copyValueOf(char[], int, int)
static String format(Locale, String, Object...)
static String format(String, Object...)
static String join(CharSequence, CharSequence...)
static String join(CharSequence, Iterable<? extends CharSequence>)
static String valueOf(Object)
static String valueOf(boolean)
static String valueOf(char)
static String valueOf(char[])
static String valueOf(char[], int, int)
static String valueOf(double)
static String valueOf(float)
static String valueOf(int)
static String valueOf(long)
static final Comparator<String> CASE_INSENSITIVE_ORDER
void getChars(int, int, char[], int)
```

Not there yet: `codePointBefore`, `codePoints`, `constructors`, `contentEquals`, `describeConstable`, `getBytes`, `indent`, `offsetByCodePoints`, `resolveConstantDesc`, `stripIndent`, `transform`, `translateEscapes`

### StringBuffer

```java
CharSequence subSequence(int, int)
String substring(int)
String substring(int, int)
String toString()
StringBuffer append(CharSequence)
StringBuffer append(CharSequence, int, int)
StringBuffer append(Object)
StringBuffer append(String)
StringBuffer append(StringBuffer)
StringBuffer append(boolean)
StringBuffer append(char)
StringBuffer append(char[])
StringBuffer append(char[], int, int)
StringBuffer append(double)
StringBuffer append(float)
StringBuffer append(int)
StringBuffer append(long)
StringBuffer appendCodePoint(int)
StringBuffer delete(int, int)
StringBuffer deleteCharAt(int)
StringBuffer insert(int, CharSequence)
StringBuffer insert(int, CharSequence, int, int)
StringBuffer insert(int, Object)
StringBuffer insert(int, String)
StringBuffer insert(int, boolean)
StringBuffer insert(int, char)
StringBuffer insert(int, char[])
StringBuffer insert(int, char[], int, int)
StringBuffer insert(int, double)
StringBuffer insert(int, float)
StringBuffer insert(int, int)
StringBuffer insert(int, long)
StringBuffer repeat(CharSequence, int)
StringBuffer repeat(int, int)
StringBuffer replace(int, int, String)
StringBuffer reverse()
StringBuffer()
StringBuffer(CharSequence)
StringBuffer(String)
StringBuffer(int)
char charAt(int)
int capacity()
int codePointAt(int)
int compareTo(StringBuffer)
int indexOf(String)
int indexOf(String, int)
int lastIndexOf(String)
int lastIndexOf(String, int)
int length()
void ensureCapacity(int)
void getChars(int, int, char[], int)
void setCharAt(int, char)
void setLength(int)
```

Not there yet: `chars`, `codePointBefore`, `codePointCount`, `codePoints`, `offsetByCodePoints`, `trimToSize`

### StringBuilder

```java
CharSequence subSequence(int, int)
String substring(int)
String substring(int, int)
String toString()
StringBuilder append(CharSequence)
StringBuilder append(CharSequence, int, int)
StringBuilder append(Object)
StringBuilder append(String)
StringBuilder append(boolean)
StringBuilder append(char)
StringBuilder append(char[])
StringBuilder append(char[], int, int)
StringBuilder append(double)
StringBuilder append(float)
StringBuilder append(int)
StringBuilder append(long)
StringBuilder appendCodePoint(int)
StringBuilder delete(int, int)
StringBuilder deleteCharAt(int)
StringBuilder insert(int, CharSequence)
StringBuilder insert(int, CharSequence, int, int)
StringBuilder insert(int, Object)
StringBuilder insert(int, String)
StringBuilder insert(int, boolean)
StringBuilder insert(int, char)
StringBuilder insert(int, char[])
StringBuilder insert(int, char[], int, int)
StringBuilder insert(int, double)
StringBuilder insert(int, float)
StringBuilder insert(int, int)
StringBuilder insert(int, long)
StringBuilder repeat(CharSequence, int)
StringBuilder repeat(int, int)
StringBuilder replace(int, int, String)
StringBuilder reverse()
StringBuilder()
StringBuilder(CharSequence)
StringBuilder(String)
StringBuilder(int)
char charAt(int)
int capacity()
int codePointAt(int)
int compareTo(StringBuilder)
int indexOf(String)
int indexOf(String, int)
int lastIndexOf(String)
int lastIndexOf(String, int)
int length()
void ensureCapacity(int)
void getChars(int, int, char[], int)
void setCharAt(int, char)
void setLength(int)
```

Not there yet: `append`, `chars`, `codePointBefore`, `codePointCount`, `codePoints`, `offsetByCodePoints`, `trimToSize`

### StringIndexOutOfBoundsException

```java
StringIndexOutOfBoundsException()
StringIndexOutOfBoundsException(String)
StringIndexOutOfBoundsException(int)
```

### SuppressWarnings

```java
String[] value()
```

### System

```java
static String lineSeparator()
static final InputStream in
static final PrintStream err
static final PrintStream out
static int identityHashCode(Object)
static long currentTimeMillis()
static long nanoTime()
static void arraycopy(Object, int, Object, int, int)
static void exit(int)
static void gc()
```

Not there yet: `clearProperty`, `console`, `getLogger` (2), `getProperties`, `getProperty` (2), `getSecurityManager`, `getenv` (2), `inheritedChannel`, `load`, `loadLibrary`, `mapLibraryName`, `runFinalization`, `setErr`, `setIn`, `setOut`, `setProperties`, `setProperty`, `setSecurityManager`

### Throwable

```java
StackTraceElement[] getStackTrace()
String getLocalizedMessage()
String getMessage()
String toString()
Throwable fillInStackTrace()
Throwable getCause()
Throwable initCause(Throwable)
Throwable()
Throwable(String)
Throwable(String, Throwable)
Throwable(Throwable)
final Throwable[] getSuppressed()
final void addSuppressed(Throwable)
protected Throwable(String, Throwable, boolean, boolean)
void printStackTrace()
void printStackTrace(PrintStream)
void setStackTrace(StackTraceElement[])
```

Not there yet: `printStackTrace`

### UnsatisfiedLinkError

```java
UnsatisfiedLinkError()
UnsatisfiedLinkError(String)
```

### UnsupportedOperationException

```java
UnsupportedOperationException()
UnsupportedOperationException(String)
UnsupportedOperationException(String, Throwable)
UnsupportedOperationException(Throwable)
```

### VirtualMachineError

```java
VirtualMachineError()
VirtualMachineError(String)
VirtualMachineError(String, Throwable)
VirtualMachineError(Throwable)
```

### Void

Not there yet: `TYPE`

## java.lang.annotation

### Annotation

```java
Class<? extends Annotation> annotationType()
String toString()
boolean equals(Object)
int hashCode()
```

### Documented

### ElementType

```java
static ElementType valueOf(String)
static ElementType[] values()
static final ElementType ANNOTATION_TYPE
static final ElementType CONSTRUCTOR
static final ElementType FIELD
static final ElementType LOCAL_VARIABLE
static final ElementType METHOD
static final ElementType MODULE
static final ElementType PACKAGE
static final ElementType PARAMETER
static final ElementType RECORD_COMPONENT
static final ElementType TYPE
static final ElementType TYPE_PARAMETER
static final ElementType TYPE_USE
```

### Inherited

### Native

### Repeatable

```java
Class<? extends Annotation> value()
```

### Retention

```java
RetentionPolicy value()
```

### RetentionPolicy

```java
static RetentionPolicy valueOf(String)
static RetentionPolicy[] values()
static final RetentionPolicy CLASS
static final RetentionPolicy RUNTIME
static final RetentionPolicy SOURCE
```

### Target

```java
ElementType[] value()
```

## java.lang.constant

### Constable

Not there yet: `describeConstable`

### ConstantDesc

Not there yet: `resolveConstantDesc`

## java.math

### BigDecimal

```java
BigDecimal abs()
BigDecimal abs(MathContext)
BigDecimal add(BigDecimal)
BigDecimal add(BigDecimal, MathContext)
BigDecimal divide(BigDecimal)
BigDecimal divide(BigDecimal, MathContext)
BigDecimal divide(BigDecimal, RoundingMode)
BigDecimal divide(BigDecimal, int)
BigDecimal divide(BigDecimal, int, RoundingMode)
BigDecimal divide(BigDecimal, int, int)
BigDecimal divideToIntegralValue(BigDecimal)
BigDecimal divideToIntegralValue(BigDecimal, MathContext)
BigDecimal max(BigDecimal)
BigDecimal min(BigDecimal)
BigDecimal movePointLeft(int)
BigDecimal movePointRight(int)
BigDecimal multiply(BigDecimal)
BigDecimal multiply(BigDecimal, MathContext)
BigDecimal negate()
BigDecimal negate(MathContext)
BigDecimal plus()
BigDecimal plus(MathContext)
BigDecimal pow(int)
BigDecimal pow(int, MathContext)
BigDecimal remainder(BigDecimal)
BigDecimal remainder(BigDecimal, MathContext)
BigDecimal round(MathContext)
BigDecimal scaleByPowerOfTen(int)
BigDecimal setScale(int)
BigDecimal setScale(int, RoundingMode)
BigDecimal setScale(int, int)
BigDecimal sqrt(MathContext)
BigDecimal stripTrailingZeros()
BigDecimal subtract(BigDecimal)
BigDecimal subtract(BigDecimal, MathContext)
BigDecimal ulp()
BigDecimal(BigInteger)
BigDecimal(BigInteger, MathContext)
BigDecimal(BigInteger, int)
BigDecimal(BigInteger, int, MathContext)
BigDecimal(String)
BigDecimal(String, MathContext)
BigDecimal(char[])
BigDecimal(char[], MathContext)
BigDecimal(char[], int, int)
BigDecimal(char[], int, int, MathContext)
BigDecimal(double)
BigDecimal(double, MathContext)
BigDecimal(int)
BigDecimal(int, MathContext)
BigDecimal(long)
BigDecimal(long, MathContext)
BigDecimal[] divideAndRemainder(BigDecimal)
BigDecimal[] divideAndRemainder(BigDecimal, MathContext)
BigInteger toBigInteger()
BigInteger toBigIntegerExact()
BigInteger unscaledValue()
String toEngineeringString()
String toPlainString()
String toString()
boolean equals(Object)
byte byteValueExact()
double doubleValue()
float floatValue()
int compareTo(BigDecimal)
int hashCode()
int intValue()
int intValueExact()
int precision()
int scale()
int signum()
long longValue()
long longValueExact()
short shortValueExact()
static BigDecimal valueOf(double)
static BigDecimal valueOf(long)
static BigDecimal valueOf(long, int)
static final BigDecimal ONE
static final BigDecimal TEN
static final BigDecimal TWO
static final BigDecimal ZERO
static final int ROUND_CEILING
static final int ROUND_DOWN
static final int ROUND_FLOOR
static final int ROUND_HALF_DOWN
static final int ROUND_HALF_EVEN
static final int ROUND_HALF_UP
static final int ROUND_UNNECESSARY
static final int ROUND_UP
```

### BigInteger

```java
BigInteger abs()
BigInteger add(BigInteger)
BigInteger and(BigInteger)
BigInteger andNot(BigInteger)
BigInteger clearBit(int)
BigInteger divide(BigInteger)
BigInteger flipBit(int)
BigInteger gcd(BigInteger)
BigInteger max(BigInteger)
BigInteger min(BigInteger)
BigInteger mod(BigInteger)
BigInteger modInverse(BigInteger)
BigInteger modPow(BigInteger, BigInteger)
BigInteger multiply(BigInteger)
BigInteger negate()
BigInteger nextProbablePrime()
BigInteger not()
BigInteger or(BigInteger)
BigInteger parallelMultiply(BigInteger)
BigInteger pow(int)
BigInteger remainder(BigInteger)
BigInteger setBit(int)
BigInteger shiftLeft(int)
BigInteger shiftRight(int)
BigInteger sqrt()
BigInteger subtract(BigInteger)
BigInteger xor(BigInteger)
BigInteger(String)
BigInteger(String, int)
BigInteger(byte[])
BigInteger(byte[], int, int)
BigInteger(int, Random)
BigInteger(int, byte[])
BigInteger(int, byte[], int, int)
BigInteger(int, int, Random)
BigInteger[] divideAndRemainder(BigInteger)
BigInteger[] sqrtAndRemainder()
String toString()
String toString(int)
boolean equals(Object)
boolean isProbablePrime(int)
boolean testBit(int)
byte byteValueExact()
byte[] toByteArray()
double doubleValue()
float floatValue()
int bitCount()
int bitLength()
int compareTo(BigInteger)
int getLowestSetBit()
int hashCode()
int intValue()
int intValueExact()
int signum()
long longValue()
long longValueExact()
short shortValueExact()
static BigInteger probablePrime(int, Random)
static BigInteger valueOf(long)
static final BigInteger ONE
static final BigInteger TEN
static final BigInteger TWO
static final BigInteger ZERO
```

### MathContext

```java
MathContext(String)
MathContext(int)
MathContext(int, RoundingMode)
RoundingMode getRoundingMode()
String toString()
boolean equals(Object)
int getPrecision()
int hashCode()
static final MathContext DECIMAL128
static final MathContext DECIMAL32
static final MathContext DECIMAL64
static final MathContext UNLIMITED
```

### RoundingMode

```java
static RoundingMode valueOf(String)
static RoundingMode valueOf(int)
static RoundingMode[] values()
static final RoundingMode CEILING
static final RoundingMode DOWN
static final RoundingMode FLOOR
static final RoundingMode HALF_DOWN
static final RoundingMode HALF_EVEN
static final RoundingMode HALF_UP
static final RoundingMode UNNECESSARY
static final RoundingMode UP
```

## java.nio

### Buffer

```java
final boolean hasRemaining()
final int position()
final int remaining()
```

Not there yet: `array`, `arrayOffset`, `capacity`, `clear`, `duplicate`, `flip`, `hasArray`, `isDirect`, `isReadOnly`, `limit` (2), `mark`, `position`, `reset`, `rewind`, `slice` (2)

### BufferOverflowException

```java
BufferOverflowException()
```

### BufferUnderflowException

```java
BufferUnderflowException()
```

### CharBuffer

```java
CharBuffer get(char[])
CharBuffer get(char[], int, int)
CharBuffer put(String, int, int)
CharBuffer put(char)
CharBuffer put(char[], int, int)
char get()
final CharBuffer put(String)
final CharBuffer put(char[])
static CharBuffer allocate(int)
```

Not there yet: `append` (3), `array`, `arrayOffset`, `asReadOnlyBuffer`, `charAt`, `chars`, `clear`, `compact`, `compareTo`, `duplicate`, `equals`, `flip`, `get` (3), `getChars`, `hasArray`, `hashCode`, `isDirect`, `isEmpty`, `length`, `limit`, `mark`, `mismatch`, `order`, `position`, `put` (5), `read`, `reset`, `rewind`, `slice` (2), `subSequence`, `toString`, `wrap` (4)

## java.nio.charset

### Charset

```java
String displayName()
final String name()
final String toString()
final boolean equals(Object)
final int compareTo(Charset)
final int hashCode()
static Charset defaultCharset()
static Charset forName(String)
```

Not there yet: `aliases`, `availableCharsets`, `canEncode`, `constructors`, `contains`, `decode`, `displayName`, `encode` (2), `forName`, `isRegistered`, `isSupported`, `newDecoder`, `newEncoder`

### IllegalCharsetNameException

```java
IllegalCharsetNameException(String)
String getCharsetName()
```

### StandardCharsets

```java
static final Charset ISO_8859_1
static final Charset US_ASCII
static final Charset UTF_16
static final Charset UTF_16BE
static final Charset UTF_16LE
static final Charset UTF_8
```

Not there yet: `UTF_32`, `UTF_32BE`, `UTF_32LE`

### UnsupportedCharsetException

```java
String getCharsetName()
UnsupportedCharsetException(String)
```

## java.util

### AbstractCollection

```java
<T> T[] toArray(T[])
Iterator<E> iterator()
Object[] toArray()
String toString()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean contains(Object)
boolean containsAll(Collection<?>)
boolean isEmpty()
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean retainAll(Collection<?>)
int size()
protected AbstractCollection()
void clear()
```

### AbstractList

```java
E get(int)
E remove(int)
E set(int, E)
Iterator<E> iterator()
List<E> subList(int, int)
ListIterator<E> listIterator()
ListIterator<E> listIterator(int)
boolean add(E)
boolean addAll(int, Collection<? extends E>)
boolean equals(Object)
int hashCode()
int indexOf(Object)
int lastIndexOf(Object)
protected AbstractList()
protected int modCount
protected void removeRange(int, int)
void add(int, E)
void clear()
```

### AbstractMap

```java
Collection<V> values()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
String toString()
V get(Object)
V put(K, V)
V remove(Object)
boolean containsKey(Object)
boolean containsValue(Object)
boolean equals(Object)
boolean isEmpty()
int hashCode()
int size()
protected AbstractMap()
protected Object clone()
void clear()
void putAll(Map<? extends K, ? extends V>)
```

### AbstractMap.SimpleEntry

```java
AbstractMap$SimpleEntry(K, V)
AbstractMap$SimpleEntry(Map$Entry<? extends K, ? extends V>)
K getKey()
String toString()
V getValue()
V setValue(V)
boolean equals(Object)
int hashCode()
```

### AbstractMap.SimpleImmutableEntry

```java
AbstractMap$SimpleImmutableEntry(K, V)
AbstractMap$SimpleImmutableEntry(Map$Entry<? extends K, ? extends V>)
K getKey()
String toString()
V getValue()
V setValue(V)
boolean equals(Object)
int hashCode()
```

### AbstractQueue

```java
E element()
E remove()
boolean add(E)
boolean addAll(Collection<? extends E>)
protected AbstractQueue()
void clear()
```

### AbstractSequentialList

```java
E get(int)
E remove(int)
E set(int, E)
Iterator<E> iterator()
ListIterator<E> listIterator(int)
boolean addAll(int, Collection<? extends E>)
protected AbstractSequentialList()
void add(int, E)
```

### AbstractSet

```java
boolean equals(Object)
boolean removeAll(Collection<?>)
int hashCode()
protected AbstractSet()
```

### ArrayDeque

```java
<T> T[] toArray(T[])
ArrayDeque()
ArrayDeque(Collection<? extends E>)
ArrayDeque(int)
ArrayDeque<E> clone()
E element()
E getFirst()
E getLast()
E peek()
E peekFirst()
E peekLast()
E poll()
E pollFirst()
E pollLast()
E pop()
E remove()
E removeFirst()
E removeLast()
Iterator<E> descendingIterator()
Iterator<E> iterator()
Object[] toArray()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean contains(Object)
boolean isEmpty()
boolean offer(E)
boolean offerFirst(E)
boolean offerLast(E)
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean removeFirstOccurrence(Object)
boolean removeIf(Predicate<? super E>)
boolean removeLastOccurrence(Object)
boolean retainAll(Collection<?>)
int size()
void addFirst(E)
void addLast(E)
void clear()
void forEach(Consumer<? super E>)
void push(E)
```

Not there yet: `spliterator`

### ArrayList

```java
<T> T[] toArray(T[])
ArrayList()
ArrayList(Collection<? extends E>)
ArrayList(int)
E get(int)
E getFirst()
E getLast()
E remove(int)
E removeFirst()
E removeLast()
E set(int, E)
Iterator<E> iterator()
List<E> subList(int, int)
ListIterator<E> listIterator()
ListIterator<E> listIterator(int)
Object clone()
Object[] toArray()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean addAll(int, Collection<? extends E>)
boolean contains(Object)
boolean equals(Object)
boolean isEmpty()
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean removeIf(Predicate<? super E>)
boolean retainAll(Collection<?>)
int hashCode()
int indexOf(Object)
int lastIndexOf(Object)
int size()
protected void removeRange(int, int)
void add(int, E)
void addFirst(E)
void addLast(E)
void clear()
void ensureCapacity(int)
void forEach(Consumer<? super E>)
void replaceAll(UnaryOperator<E>)
void sort(Comparator<? super E>)
void trimToSize()
```

Not there yet: `spliterator`

### Arrays

```java
static <T, U> T[] copyOf(U[], int, Class<? extends T[]>)
static <T, U> T[] copyOfRange(U[], int, int, Class<? extends T[]>)
static <T> List<T> asList(T...)
static <T> Stream<T> stream(T[])
static <T> Stream<T> stream(T[], int, int)
static <T> T[] copyOf(T[], int)
static <T> T[] copyOfRange(T[], int, int)
static <T> int binarySearch(T[], T, Comparator<? super T>)
static <T> int binarySearch(T[], int, int, T, Comparator<? super T>)
static <T> void parallelPrefix(T[], BinaryOperator<T>)
static <T> void parallelPrefix(T[], int, int, BinaryOperator<T>)
static <T> void setAll(T[], IntFunction<? extends T>)
static <T> void sort(T[], Comparator<? super T>)
static <T> void sort(T[], int, int, Comparator<? super T>)
static DoubleStream stream(double[])
static DoubleStream stream(double[], int, int)
static IntStream stream(int[])
static IntStream stream(int[], int, int)
static LongStream stream(long[])
static LongStream stream(long[], int, int)
static String deepToString(Object[])
static String toString(Object[])
static String toString(boolean[])
static String toString(byte[])
static String toString(char[])
static String toString(double[])
static String toString(float[])
static String toString(int[])
static String toString(long[])
static String toString(short[])
static boolean deepEquals(Object[], Object[])
static boolean equals(Object[], Object[])
static boolean equals(boolean[], boolean[])
static boolean equals(byte[], byte[])
static boolean equals(char[], char[])
static boolean equals(double[], double[])
static boolean equals(float[], float[])
static boolean equals(int[], int[])
static boolean equals(long[], long[])
static boolean equals(short[], short[])
static boolean[] copyOf(boolean[], int)
static boolean[] copyOfRange(boolean[], int, int)
static byte[] copyOf(byte[], int)
static byte[] copyOfRange(byte[], int, int)
static char[] copyOf(char[], int)
static char[] copyOfRange(char[], int, int)
static double[] copyOf(double[], int)
static double[] copyOfRange(double[], int, int)
static float[] copyOf(float[], int)
static float[] copyOfRange(float[], int, int)
static int binarySearch(Object[], Object)
static int binarySearch(Object[], int, int, Object)
static int binarySearch(byte[], byte)
static int binarySearch(byte[], int, int, byte)
static int binarySearch(char[], char)
static int binarySearch(char[], int, int, char)
static int binarySearch(double[], double)
static int binarySearch(double[], int, int, double)
static int binarySearch(float[], float)
static int binarySearch(float[], int, int, float)
static int binarySearch(int[], int)
static int binarySearch(int[], int, int, int)
static int binarySearch(long[], int, int, long)
static int binarySearch(long[], long)
static int binarySearch(short[], int, int, short)
static int binarySearch(short[], short)
static int deepHashCode(Object[])
static int hashCode(Object[])
static int hashCode(boolean[])
static int hashCode(byte[])
static int hashCode(char[])
static int hashCode(double[])
static int hashCode(float[])
static int hashCode(int[])
static int hashCode(long[])
static int hashCode(short[])
static int[] copyOf(int[], int)
static int[] copyOfRange(int[], int, int)
static long[] copyOf(long[], int)
static long[] copyOfRange(long[], int, int)
static short[] copyOf(short[], int)
static short[] copyOfRange(short[], int, int)
static void fill(Object[], Object)
static void fill(Object[], int, int, Object)
static void fill(boolean[], boolean)
static void fill(boolean[], int, int, boolean)
static void fill(byte[], byte)
static void fill(byte[], int, int, byte)
static void fill(char[], char)
static void fill(char[], int, int, char)
static void fill(double[], double)
static void fill(double[], int, int, double)
static void fill(float[], float)
static void fill(float[], int, int, float)
static void fill(int[], int)
static void fill(int[], int, int, int)
static void fill(long[], int, int, long)
static void fill(long[], long)
static void fill(short[], int, int, short)
static void fill(short[], short)
static void parallelPrefix(double[], DoubleBinaryOperator)
static void parallelPrefix(double[], int, int, DoubleBinaryOperator)
static void parallelPrefix(int[], IntBinaryOperator)
static void parallelPrefix(int[], int, int, IntBinaryOperator)
static void parallelPrefix(long[], LongBinaryOperator)
static void parallelPrefix(long[], int, int, LongBinaryOperator)
static void setAll(double[], IntToDoubleFunction)
static void setAll(int[], IntUnaryOperator)
static void setAll(long[], IntToLongFunction)
static void sort(Object[])
static void sort(Object[], int, int)
static void sort(byte[])
static void sort(byte[], int, int)
static void sort(char[])
static void sort(char[], int, int)
static void sort(double[])
static void sort(double[], int, int)
static void sort(float[])
static void sort(float[], int, int)
static void sort(int[])
static void sort(int[], int, int)
static void sort(long[])
static void sort(long[], int, int)
static void sort(short[])
static void sort(short[], int, int)
```

Not there yet: `compare` (20), `compareUnsigned` (8), `equals` (11), `mismatch` (20), `parallelSetAll` (4), `parallelSort` (18), `spliterator` (8)

### Collection

```java
<T> T[] toArray(IntFunction<T[]>)
<T> T[] toArray(T[])
Iterator<E> iterator()
Object[] toArray()
Spliterator<E> spliterator()
Stream<E> parallelStream()
Stream<E> stream()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean contains(Object)
boolean containsAll(Collection<?>)
boolean equals(Object)
boolean isEmpty()
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean removeIf(Predicate<? super E>)
boolean retainAll(Collection<?>)
int hashCode()
int size()
void clear()
```

### Collections

```java
static <E> NavigableSet<E> emptyNavigableSet()
static <E> SequencedSet<E> newSequencedSetFromMap(SequencedMap<E, Boolean>)
static <E> Set<E> newSetFromMap(Map<E, Boolean>)
static <E> SortedSet<E> emptySortedSet()
static <K, V> Map<K, V> singletonMap(K, V)
static <K, V> Map<K, V> synchronizedMap(Map<K, V>)
static <K, V> Map<K, V> unmodifiableMap(Map<? extends K, ? extends V>)
static <K, V> NavigableMap<K, V> unmodifiableNavigableMap(NavigableMap<K, ? extends V>)
static <K, V> SequencedMap<K, V> unmodifiableSequencedMap(SequencedMap<? extends K, ? extends V>)
static <K, V> SortedMap<K, V> unmodifiableSortedMap(SortedMap<K, ? extends V>)
static <T extends Comparable<? super T>> void sort(List<T>)
static <T extends Object & Comparable<? super T>> T max(Collection<? extends T>)
static <T extends Object & Comparable<? super T>> T min(Collection<? extends T>)
static <T> Collection<T> synchronizedCollection(Collection<T>)
static <T> Collection<T> unmodifiableCollection(Collection<? extends T>)
static <T> Comparator<T> reverseOrder()
static <T> Comparator<T> reverseOrder(Comparator<T>)
static <T> Iterator<T> emptyIterator()
static <T> List<T> nCopies(int, T)
static <T> List<T> singletonList(T)
static <T> List<T> synchronizedList(List<T>)
static <T> List<T> unmodifiableList(List<? extends T>)
static <T> ListIterator<T> emptyListIterator()
static <T> NavigableSet<T> unmodifiableNavigableSet(NavigableSet<T>)
static <T> Queue<T> asLifoQueue(Deque<T>)
static <T> SequencedCollection<T> unmodifiableSequencedCollection(SequencedCollection<? extends T>)
static <T> SequencedSet<T> unmodifiableSequencedSet(SequencedSet<? extends T>)
static <T> Set<T> singleton(T)
static <T> Set<T> synchronizedSet(Set<T>)
static <T> Set<T> unmodifiableSet(Set<? extends T>)
static <T> SortedSet<T> unmodifiableSortedSet(SortedSet<T>)
static <T> T max(Collection<? extends T>, Comparator<? super T>)
static <T> T min(Collection<? extends T>, Comparator<? super T>)
static <T> boolean addAll(Collection<? super T>, T...)
static <T> boolean replaceAll(List<T>, T, T)
static <T> int binarySearch(List<? extends Comparable<? super T>>, T)
static <T> int binarySearch(List<? extends T>, T, Comparator<? super T>)
static <T> void copy(List<? super T>, List<? extends T>)
static <T> void fill(List<? super T>, T)
static <T> void sort(List<T>, Comparator<? super T>)
static boolean disjoint(Collection<?>, Collection<?>)
static final <K, V> Map<K, V> emptyMap()
static final <K, V> NavigableMap<K, V> emptyNavigableMap()
static final <K, V> SortedMap<K, V> emptySortedMap()
static final <T> List<T> emptyList()
static final <T> Set<T> emptySet()
static final List EMPTY_LIST
static final Map EMPTY_MAP
static final Set EMPTY_SET
static int frequency(Collection<?>, Object)
static int indexOfSubList(List<?>, List<?>)
static int lastIndexOfSubList(List<?>, List<?>)
static void reverse(List<?>)
static void rotate(List<?>, int)
static void shuffle(List<?>)
static void shuffle(List<?>, Random)
static void shuffle(List<?>, RandomGenerator)
static void swap(List<?>, int, int)
```

Not there yet: `checkedCollection`, `checkedList`, `checkedMap`, `checkedNavigableMap`, `checkedNavigableSet`, `checkedQueue`, `checkedSet`, `checkedSortedMap`, `checkedSortedSet`, `emptyEnumeration`, `enumeration`, `list`, `synchronizedNavigableMap`, `synchronizedNavigableSet`, `synchronizedSortedMap`, `synchronizedSortedSet`

### Comparator

```java
<U extends Comparable<? super U>> Comparator<T> thenComparing(Function<? super T, ? extends U>)
<U> Comparator<T> thenComparing(Function<? super T, ? extends U>, Comparator<? super U>)
Comparator<T> reversed()
Comparator<T> thenComparing(Comparator<? super T>)
Comparator<T> thenComparingDouble(ToDoubleFunction<? super T>)
Comparator<T> thenComparingInt(ToIntFunction<? super T>)
Comparator<T> thenComparingLong(ToLongFunction<? super T>)
boolean equals(Object)
int compare(T, T)
static <T extends Comparable<? super T>> Comparator<T> naturalOrder()
static <T extends Comparable<? super T>> Comparator<T> reverseOrder()
static <T, U extends Comparable<? super U>> Comparator<T> comparing(Function<? super T, ? extends U>)
static <T, U> Comparator<T> comparing(Function<? super T, ? extends U>, Comparator<? super U>)
static <T> Comparator<T> comparingDouble(ToDoubleFunction<? super T>)
static <T> Comparator<T> comparingInt(ToIntFunction<? super T>)
static <T> Comparator<T> comparingLong(ToLongFunction<? super T>)
static <T> Comparator<T> nullsFirst(Comparator<? super T>)
static <T> Comparator<T> nullsLast(Comparator<? super T>)
```

### ConcurrentModificationException

```java
ConcurrentModificationException()
ConcurrentModificationException(String)
ConcurrentModificationException(String, Throwable)
ConcurrentModificationException(Throwable)
```

### Deque

```java
Deque<E> reversed()
E element()
E getFirst()
E getLast()
E peek()
E peekFirst()
E peekLast()
E poll()
E pollFirst()
E pollLast()
E pop()
E remove()
E removeFirst()
E removeLast()
Iterator<E> descendingIterator()
Iterator<E> iterator()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean contains(Object)
boolean offer(E)
boolean offerFirst(E)
boolean offerLast(E)
boolean remove(Object)
boolean removeFirstOccurrence(Object)
boolean removeLastOccurrence(Object)
int size()
void addFirst(E)
void addLast(E)
void push(E)
```

### DoubleSummaryStatistics

```java
DoubleSummaryStatistics()
DoubleSummaryStatistics(long, double, double, double)
String toString()
final double getAverage()
final double getMax()
final double getMin()
final double getSum()
final long getCount()
void accept(double)
void combine(DoubleSummaryStatistics)
```

### DuplicateFormatFlagsException

```java
DuplicateFormatFlagsException(String)
String getFlags()
String getMessage()
```

### EmptyStackException

```java
EmptyStackException()
```

### EnumMap

```java
Collection<V> values()
EnumMap(Class<K>)
EnumMap(EnumMap<K, ? extends V>)
EnumMap(Map<K, ? extends V>)
EnumMap<K, V> clone()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
V get(Object)
V put(K, V)
V remove(Object)
boolean containsKey(Object)
boolean containsValue(Object)
boolean equals(Object)
int hashCode()
int size()
void clear()
void putAll(Map<? extends K, ? extends V>)
```

### EnumSet

```java
EnumSet<E> clone()
static <E extends Enum<E>> EnumSet<E> allOf(Class<E>)
static <E extends Enum<E>> EnumSet<E> complementOf(EnumSet<E>)
static <E extends Enum<E>> EnumSet<E> copyOf(Collection<E>)
static <E extends Enum<E>> EnumSet<E> copyOf(EnumSet<E>)
static <E extends Enum<E>> EnumSet<E> noneOf(Class<E>)
static <E extends Enum<E>> EnumSet<E> of(E)
static <E extends Enum<E>> EnumSet<E> of(E, E)
static <E extends Enum<E>> EnumSet<E> of(E, E, E)
static <E extends Enum<E>> EnumSet<E> of(E, E, E, E)
static <E extends Enum<E>> EnumSet<E> of(E, E, E, E, E)
static <E extends Enum<E>> EnumSet<E> of(E, E...)
static <E extends Enum<E>> EnumSet<E> range(E, E)
```

### Enumeration

```java
E nextElement()
Iterator<E> asIterator()
boolean hasMoreElements()
```

### FormatFlagsConversionMismatchException

```java
FormatFlagsConversionMismatchException(String, char)
String getFlags()
String getMessage()
char getConversion()
```

### HashMap

```java
Collection<V> values()
HashMap()
HashMap(Map<? extends K, ? extends V>)
HashMap(int)
HashMap(int, float)
Object clone()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
V compute(K, BiFunction<? super K, ? super V, ? extends V>)
V computeIfAbsent(K, Function<? super K, ? extends V>)
V computeIfPresent(K, BiFunction<? super K, ? super V, ? extends V>)
V get(Object)
V getOrDefault(Object, V)
V merge(K, V, BiFunction<? super V, ? super V, ? extends V>)
V put(K, V)
V putIfAbsent(K, V)
V remove(Object)
V replace(K, V)
boolean containsKey(Object)
boolean containsValue(Object)
boolean isEmpty()
boolean remove(Object, Object)
boolean replace(K, V, V)
int size()
static <K, V> HashMap<K, V> newHashMap(int)
void clear()
void forEach(BiConsumer<? super K, ? super V>)
void putAll(Map<? extends K, ? extends V>)
void replaceAll(BiFunction<? super K, ? super V, ? extends V>)
```

### HashSet

```java
<T> T[] toArray(T[])
HashSet()
HashSet(Collection<? extends E>)
HashSet(int)
HashSet(int, float)
Iterator<E> iterator()
Object clone()
Object[] toArray()
boolean add(E)
boolean contains(Object)
boolean isEmpty()
boolean remove(Object)
int size()
static <T> HashSet<T> newHashSet(int)
void clear()
```

Not there yet: `spliterator`

### IllegalFormatCodePointException

```java
IllegalFormatCodePointException(int)
String getMessage()
int getCodePoint()
```

### IllegalFormatConversionException

```java
Class<?> getArgumentClass()
IllegalFormatConversionException(char, Class<?>)
String getMessage()
char getConversion()
```

### IllegalFormatException

### IllegalFormatFlagsException

```java
IllegalFormatFlagsException(String)
String getFlags()
String getMessage()
```

### IllegalFormatPrecisionException

```java
IllegalFormatPrecisionException(int)
String getMessage()
int getPrecision()
```

### IllegalFormatWidthException

```java
IllegalFormatWidthException(int)
String getMessage()
int getWidth()
```

### InputMismatchException

```java
InputMismatchException()
InputMismatchException(String)
```

### IntSummaryStatistics

```java
IntSummaryStatistics()
IntSummaryStatistics(long, int, int, long)
String toString()
final double getAverage()
final int getMax()
final int getMin()
final long getCount()
final long getSum()
void accept(int)
void combine(IntSummaryStatistics)
```

### Iterator

```java
E next()
boolean hasNext()
void forEachRemaining(Consumer<? super E>)
void remove()
```

### LinkedHashMap

```java
Collection<V> values()
LinkedHashMap()
LinkedHashMap(Map<? extends K, ? extends V>)
LinkedHashMap(int)
LinkedHashMap(int, float)
LinkedHashMap(int, float, boolean)
SequencedCollection<V> sequencedValues()
SequencedMap<K, V> reversed()
SequencedSet<K> sequencedKeySet()
SequencedSet<Map$Entry<K, V>> sequencedEntrySet()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
V get(Object)
V getOrDefault(Object, V)
V putFirst(K, V)
V putLast(K, V)
boolean containsValue(Object)
protected boolean removeEldestEntry(Map$Entry<K, V>)
static <K, V> LinkedHashMap<K, V> newLinkedHashMap(int)
void clear()
void forEach(BiConsumer<? super K, ? super V>)
void replaceAll(BiFunction<? super K, ? super V, ? extends V>)
```

### LinkedHashSet

```java
E getFirst()
E getLast()
E removeFirst()
E removeLast()
LinkedHashSet()
LinkedHashSet(Collection<? extends E>)
LinkedHashSet(int)
LinkedHashSet(int, float)
SequencedSet<E> reversed()
static <T> LinkedHashSet<T> newLinkedHashSet(int)
void addFirst(E)
void addLast(E)
```

Not there yet: `spliterator`

### LinkedList

```java
<T> T[] toArray(T[])
E element()
E get(int)
E getFirst()
E getLast()
E peek()
E peekFirst()
E peekLast()
E poll()
E pollFirst()
E pollLast()
E pop()
E remove()
E remove(int)
E removeFirst()
E removeLast()
E set(int, E)
Iterator<E> descendingIterator()
LinkedList()
LinkedList(Collection<? extends E>)
LinkedList<E> reversed()
ListIterator<E> listIterator(int)
Object clone()
Object[] toArray()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean addAll(int, Collection<? extends E>)
boolean contains(Object)
boolean offer(E)
boolean offerFirst(E)
boolean offerLast(E)
boolean remove(Object)
boolean removeFirstOccurrence(Object)
boolean removeLastOccurrence(Object)
int indexOf(Object)
int lastIndexOf(Object)
int size()
void add(int, E)
void addFirst(E)
void addLast(E)
void clear()
void push(E)
```

Not there yet: `spliterator`

### List

```java
<T> T[] toArray(T[])
E get(int)
E getFirst()
E getLast()
E remove(int)
E removeFirst()
E removeLast()
E set(int, E)
Iterator<E> iterator()
List<E> reversed()
List<E> subList(int, int)
ListIterator<E> listIterator()
ListIterator<E> listIterator(int)
Object[] toArray()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean addAll(int, Collection<? extends E>)
boolean contains(Object)
boolean containsAll(Collection<?>)
boolean equals(Object)
boolean isEmpty()
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean retainAll(Collection<?>)
int hashCode()
int indexOf(Object)
int lastIndexOf(Object)
int size()
static <E> List<E> copyOf(Collection<? extends E>)
static <E> List<E> of()
static <E> List<E> of(E)
static <E> List<E> of(E, E)
static <E> List<E> of(E, E, E)
static <E> List<E> of(E, E, E, E)
static <E> List<E> of(E, E, E, E, E)
static <E> List<E> of(E, E, E, E, E, E)
static <E> List<E> of(E, E, E, E, E, E, E)
static <E> List<E> of(E, E, E, E, E, E, E, E)
static <E> List<E> of(E, E, E, E, E, E, E, E, E)
static <E> List<E> of(E, E, E, E, E, E, E, E, E, E)
static <E> List<E> of(E...)
void add(int, E)
void addFirst(E)
void addLast(E)
void clear()
void replaceAll(UnaryOperator<E>)
void sort(Comparator<? super E>)
```

Not there yet: `spliterator`

### ListIterator

```java
E next()
E previous()
boolean hasNext()
boolean hasPrevious()
int nextIndex()
int previousIndex()
void add(E)
void remove()
void set(E)
```

### Locale

```java
String getCountry()
String getLanguage()
final String toString()
static Locale getDefault()
static final Locale ENGLISH
static final Locale ROOT
static final Locale UK
static final Locale US
```

Not there yet: `CANADA`, `CANADA_FRENCH`, `CHINA`, `CHINESE`, `FRANCE`, `FRENCH`, `GERMAN`, `GERMANY`, `ITALIAN`, `ITALY`, `JAPAN`, `JAPANESE`, `KOREA`, `KOREAN`, `PRC`, `PRIVATE_USE_EXTENSION`, `SIMPLIFIED_CHINESE`, `TAIWAN`, `TRADITIONAL_CHINESE`, `UNICODE_LOCALE_EXTENSION`, `availableLocales`, `caseFoldLanguageTag`, `clone`, `constructors` (3), `equals`, `filter` (2), `filterTags` (2), `forLanguageTag`, `getAvailableLocales`, `getDefault`, `getDisplayCountry` (2), `getDisplayLanguage` (2), `getDisplayName` (2), `getDisplayScript` (2), `getDisplayVariant` (2), `getExtension`, `getExtensionKeys`, `getISO3Country`, `getISO3Language`, `getISOCountries` (2), `getISOLanguages`, `getScript`, `getUnicodeLocaleAttributes`, `getUnicodeLocaleKeys`, `getUnicodeLocaleType`, `getVariant`, `hasExtensions`, `hashCode`, `lookup`, `lookupTag`, `of` (3), `setDefault` (2), `stripExtensions`, `toLanguageTag`

### LongSummaryStatistics

```java
LongSummaryStatistics()
LongSummaryStatistics(long, long, long, long)
String toString()
final double getAverage()
final long getCount()
final long getMax()
final long getMin()
final long getSum()
void accept(int)
void accept(long)
void combine(LongSummaryStatistics)
```

### Map

```java
Collection<V> values()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
V compute(K, BiFunction<? super K, ? super V, ? extends V>)
V computeIfAbsent(K, Function<? super K, ? extends V>)
V computeIfPresent(K, BiFunction<? super K, ? super V, ? extends V>)
V get(Object)
V getOrDefault(Object, V)
V merge(K, V, BiFunction<? super V, ? super V, ? extends V>)
V put(K, V)
V putIfAbsent(K, V)
V remove(Object)
V replace(K, V)
boolean containsKey(Object)
boolean containsValue(Object)
boolean equals(Object)
boolean isEmpty()
boolean remove(Object, Object)
boolean replace(K, V, V)
int hashCode()
int size()
static <K, V> Map$Entry<K, V> entry(K, V)
static <K, V> Map<K, V> copyOf(Map<? extends K, ? extends V>)
static <K, V> Map<K, V> of()
static <K, V> Map<K, V> of(K, V)
static <K, V> Map<K, V> of(K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V, K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V, K, V, K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> of(K, V, K, V, K, V, K, V, K, V, K, V, K, V, K, V, K, V, K, V)
static <K, V> Map<K, V> ofEntries(Map$Entry<? extends K, ? extends V>...)
void clear()
void forEach(BiConsumer<? super K, ? super V>)
void putAll(Map<? extends K, ? extends V>)
void replaceAll(BiFunction<? super K, ? super V, ? extends V>)
```

### Map.Entry

```java
K getKey()
V getValue()
V setValue(V)
boolean equals(Object)
int hashCode()
static <K extends Comparable<? super K>, V> Comparator<Map$Entry<K, V>> comparingByKey()
static <K, V extends Comparable<? super V>> Comparator<Map$Entry<K, V>> comparingByValue()
static <K, V> Comparator<Map$Entry<K, V>> comparingByKey(Comparator<? super K>)
static <K, V> Comparator<Map$Entry<K, V>> comparingByValue(Comparator<? super V>)
static <K, V> Map$Entry<K, V> copyOf(Map$Entry<? extends K, ? extends V>)
```

### MissingFormatArgumentException

```java
MissingFormatArgumentException(String)
String getFormatSpecifier()
String getMessage()
```

### MissingFormatWidthException

```java
MissingFormatWidthException(String)
String getFormatSpecifier()
String getMessage()
```

### NavigableMap

```java
K ceilingKey(K)
K floorKey(K)
K higherKey(K)
K lowerKey(K)
Map$Entry<K, V> ceilingEntry(K)
Map$Entry<K, V> firstEntry()
Map$Entry<K, V> floorEntry(K)
Map$Entry<K, V> higherEntry(K)
Map$Entry<K, V> lastEntry()
Map$Entry<K, V> lowerEntry(K)
Map$Entry<K, V> pollFirstEntry()
Map$Entry<K, V> pollLastEntry()
NavigableMap<K, V> descendingMap()
NavigableMap<K, V> headMap(K, boolean)
NavigableMap<K, V> reversed()
NavigableMap<K, V> subMap(K, boolean, K, boolean)
NavigableMap<K, V> tailMap(K, boolean)
NavigableSet<K> descendingKeySet()
NavigableSet<K> navigableKeySet()
SortedMap<K, V> headMap(K)
SortedMap<K, V> subMap(K, K)
SortedMap<K, V> tailMap(K)
```

### NavigableSet

```java
E ceiling(E)
E floor(E)
E higher(E)
E lower(E)
E pollFirst()
E pollLast()
E removeFirst()
E removeLast()
Iterator<E> descendingIterator()
Iterator<E> iterator()
NavigableSet<E> descendingSet()
NavigableSet<E> headSet(E, boolean)
NavigableSet<E> reversed()
NavigableSet<E> subSet(E, boolean, E, boolean)
NavigableSet<E> tailSet(E, boolean)
SortedSet<E> headSet(E)
SortedSet<E> subSet(E, E)
SortedSet<E> tailSet(E)
```

### NoSuchElementException

```java
NoSuchElementException()
NoSuchElementException(String)
NoSuchElementException(String, Throwable)
NoSuchElementException(Throwable)
```

### Objects

```java
static <T> T requireNonNull(T)
static <T> T requireNonNull(T, String)
static <T> T requireNonNull(T, Supplier<String>)
static <T> T requireNonNullElse(T, T)
static <T> T requireNonNullElseGet(T, Supplier<? extends T>)
static <T> int compare(T, T, Comparator<? super T>)
static String toIdentityString(Object)
static String toString(Object)
static String toString(Object, String)
static boolean deepEquals(Object, Object)
static boolean equals(Object, Object)
static boolean isNull(Object)
static boolean nonNull(Object)
static int checkFromIndexSize(int, int, int)
static int checkFromToIndex(int, int, int)
static int checkIndex(int, int)
static int hash(Object...)
static int hashCode(Object)
static long checkFromIndexSize(long, long, long)
static long checkFromToIndex(long, long, long)
static long checkIndex(long, long)
```

### Optional

```java
<U> Optional<U> flatMap(Function<? super T, ? extends Optional<? extends U>>)
<U> Optional<U> map(Function<? super T, ? extends U>)
<X extends Throwable> T orElseThrow(Supplier<? extends X>)
Optional<T> filter(Predicate<? super T>)
Optional<T> or(Supplier<? extends Optional<? extends T>>)
Stream<T> stream()
String toString()
T get()
T orElse(T)
T orElseGet(Supplier<? extends T>)
T orElseThrow()
boolean equals(Object)
boolean isEmpty()
boolean isPresent()
int hashCode()
static <T> Optional<T> empty()
static <T> Optional<T> of(T)
static <T> Optional<T> ofNullable(T)
void ifPresent(Consumer<? super T>)
void ifPresentOrElse(Consumer<? super T>, Runnable)
```

### OptionalDouble

```java
<X extends Throwable> double orElseThrow(Supplier<? extends X>)
DoubleStream stream()
String toString()
boolean equals(Object)
boolean isEmpty()
boolean isPresent()
double getAsDouble()
double orElse(double)
double orElseGet(DoubleSupplier)
double orElseThrow()
int hashCode()
static OptionalDouble empty()
static OptionalDouble of(double)
void ifPresent(DoubleConsumer)
void ifPresentOrElse(DoubleConsumer, Runnable)
```

### OptionalInt

```java
<X extends Throwable> int orElseThrow(Supplier<? extends X>)
IntStream stream()
String toString()
boolean equals(Object)
boolean isEmpty()
boolean isPresent()
int getAsInt()
int hashCode()
int orElse(int)
int orElseGet(IntSupplier)
int orElseThrow()
static OptionalInt empty()
static OptionalInt of(int)
void ifPresent(IntConsumer)
void ifPresentOrElse(IntConsumer, Runnable)
```

### OptionalLong

```java
<X extends Throwable> long orElseThrow(Supplier<? extends X>)
LongStream stream()
String toString()
boolean equals(Object)
boolean isEmpty()
boolean isPresent()
int hashCode()
long getAsLong()
long orElse(long)
long orElseGet(LongSupplier)
long orElseThrow()
static OptionalLong empty()
static OptionalLong of(long)
void ifPresent(LongConsumer)
void ifPresentOrElse(LongConsumer, Runnable)
```

### PrimitiveIterator

```java
void forEachRemaining(T_CONS)
```

### PrimitiveIterator.OfDouble

```java
Double next()
double nextDouble()
void forEachRemaining(Consumer<? super Double>)
void forEachRemaining(DoubleConsumer)
```

### PrimitiveIterator.OfInt

```java
Integer next()
int nextInt()
void forEachRemaining(Consumer<? super Integer>)
void forEachRemaining(IntConsumer)
```

### PrimitiveIterator.OfLong

```java
Long next()
long nextLong()
void forEachRemaining(Consumer<? super Long>)
void forEachRemaining(LongConsumer)
```

### PriorityQueue

```java
Comparator<? super E> comparator()
E peek()
E poll()
Iterator<E> iterator()
PriorityQueue()
PriorityQueue(Collection<? extends E>)
PriorityQueue(Comparator<? super E>)
PriorityQueue(PriorityQueue<? extends E>)
PriorityQueue(SortedSet<? extends E>)
PriorityQueue(int)
PriorityQueue(int, Comparator<? super E>)
boolean add(E)
boolean contains(Object)
boolean offer(E)
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean removeIf(Predicate<? super E>)
boolean retainAll(Collection<?>)
int size()
void clear()
void forEach(Consumer<? super E>)
```

Not there yet: `spliterator`, `toArray` (2)

### Queue

```java
E element()
E peek()
E poll()
E remove()
boolean add(E)
boolean offer(E)
```

### Random

```java
DoubleStream doubles()
DoubleStream doubles(double, double)
DoubleStream doubles(long)
DoubleStream doubles(long, double, double)
IntStream ints()
IntStream ints(int, int)
IntStream ints(long)
IntStream ints(long, int, int)
LongStream longs()
LongStream longs(long)
LongStream longs(long, long)
LongStream longs(long, long, long)
Random()
Random(long)
boolean nextBoolean()
double nextDouble()
double nextGaussian()
float nextFloat()
int nextInt()
int nextInt(int)
long nextLong()
protected int next(int)
void nextBytes(byte[])
void setSeed(long)
```

Not there yet: `from`

### RandomAccess

### Scanner

```java
BigDecimal nextBigDecimal()
BigInteger nextBigInteger()
BigInteger nextBigInteger(int)
MatchResult match()
Pattern delimiter()
Scanner skip(Pattern)
Scanner skip(String)
Scanner useDelimiter(Pattern)
Scanner useDelimiter(String)
Scanner useLocale(Locale)
Scanner(InputStream)
Scanner(InputStream, Charset)
Scanner(InputStream, String)
Scanner(Readable)
Scanner(String)
Stream<MatchResult> findAll(Pattern)
Stream<MatchResult> findAll(String)
Stream<String> tokens()
String findInLine(Pattern)
String findInLine(String)
String findWithinHorizon(Pattern, int)
String findWithinHorizon(String, int)
String next()
String next(Pattern)
String next(String)
String nextLine()
boolean hasNext()
boolean hasNext(Pattern)
boolean hasNext(String)
boolean hasNextBigDecimal()
boolean hasNextBigInteger()
boolean hasNextBigInteger(int)
boolean hasNextBoolean()
boolean hasNextByte()
boolean hasNextDouble()
boolean hasNextFloat()
boolean hasNextInt()
boolean hasNextInt(int)
boolean hasNextLine()
boolean hasNextLong()
boolean hasNextShort()
boolean nextBoolean()
byte nextByte()
double nextDouble()
float nextFloat()
int nextInt()
int nextInt(int)
long nextLong()
short nextShort()
void close()
void remove()
```

Not there yet: `constructors` (9), `hasNextByte`, `hasNextLong`, `hasNextShort`, `ioException`, `locale`, `nextByte`, `nextLong`, `nextShort`, `radix`, `reset`, `toString`, `useRadix`

### SequencedCollection

```java
E getFirst()
E getLast()
E removeFirst()
E removeLast()
SequencedCollection<E> reversed()
void addFirst(E)
void addLast(E)
```

### SequencedMap

```java
Map$Entry<K, V> firstEntry()
Map$Entry<K, V> lastEntry()
Map$Entry<K, V> pollFirstEntry()
Map$Entry<K, V> pollLastEntry()
SequencedCollection<V> sequencedValues()
SequencedMap<K, V> reversed()
SequencedSet<K> sequencedKeySet()
SequencedSet<Map$Entry<K, V>> sequencedEntrySet()
V putFirst(K, V)
V putLast(K, V)
```

### SequencedSet

```java
SequencedSet<E> reversed()
```

### Set

```java
<T> T[] toArray(T[])
Iterator<E> iterator()
Object[] toArray()
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean contains(Object)
boolean containsAll(Collection<?>)
boolean equals(Object)
boolean isEmpty()
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean retainAll(Collection<?>)
int hashCode()
int size()
static <E> Set<E> copyOf(Collection<? extends E>)
static <E> Set<E> of()
static <E> Set<E> of(E)
static <E> Set<E> of(E, E)
static <E> Set<E> of(E, E, E)
static <E> Set<E> of(E, E, E, E)
static <E> Set<E> of(E, E, E, E, E)
static <E> Set<E> of(E, E, E, E, E, E)
static <E> Set<E> of(E, E, E, E, E, E, E)
static <E> Set<E> of(E, E, E, E, E, E, E, E)
static <E> Set<E> of(E, E, E, E, E, E, E, E, E)
static <E> Set<E> of(E, E, E, E, E, E, E, E, E, E)
static <E> Set<E> of(E...)
void clear()
```

Not there yet: `spliterator`

### SortedMap

```java
Collection<V> values()
Comparator<? super K> comparator()
K firstKey()
K lastKey()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
SortedMap<K, V> headMap(K)
SortedMap<K, V> reversed()
SortedMap<K, V> subMap(K, K)
SortedMap<K, V> tailMap(K)
V putFirst(K, V)
V putLast(K, V)
```

### SortedSet

```java
Comparator<? super E> comparator()
E first()
E getFirst()
E getLast()
E last()
E removeFirst()
E removeLast()
SortedSet<E> headSet(E)
SortedSet<E> reversed()
SortedSet<E> subSet(E, E)
SortedSet<E> tailSet(E)
void addFirst(E)
void addLast(E)
```

Not there yet: `spliterator`

### Spliterator

```java
Comparator<? super T> getComparator()
Spliterator<T> trySplit()
boolean hasCharacteristics(int)
boolean tryAdvance(Consumer<? super T>)
int characteristics()
long estimateSize()
long getExactSizeIfKnown()
static final int CONCURRENT
static final int DISTINCT
static final int IMMUTABLE
static final int NONNULL
static final int ORDERED
static final int SIZED
static final int SORTED
static final int SUBSIZED
void forEachRemaining(Consumer<? super T>)
```

### Spliterators

```java
static <T> Spliterator<T> spliterator(Collection<? extends T>, int)
static <T> Spliterator<T> spliterator(Iterator<? extends T>, long, int)
static <T> Spliterator<T> spliteratorUnknownSize(Iterator<? extends T>, int)
```

Not there yet: `emptyDoubleSpliterator`, `emptyIntSpliterator`, `emptyLongSpliterator`, `emptySpliterator`, `iterator` (4), `spliterator` (11), `spliteratorUnknownSize` (3)

### Spliterators.AbstractSpliterator

```java
Spliterator<T> trySplit()
int characteristics()
long estimateSize()
protected Spliterators$AbstractSpliterator(long, int)
```

### Stack

```java
E peek()
E pop()
E push(E)
Stack()
boolean empty()
int search(Object)
```

### StringJoiner

```java
String toString()
StringJoiner add(CharSequence)
StringJoiner merge(StringJoiner)
StringJoiner setEmptyValue(CharSequence)
StringJoiner(CharSequence)
StringJoiner(CharSequence, CharSequence, CharSequence)
int length()
```

### TreeMap

```java
Collection<V> values()
Comparator<? super K> comparator()
K ceilingKey(K)
K firstKey()
K floorKey(K)
K higherKey(K)
K lastKey()
K lowerKey(K)
Map$Entry<K, V> ceilingEntry(K)
Map$Entry<K, V> firstEntry()
Map$Entry<K, V> floorEntry(K)
Map$Entry<K, V> higherEntry(K)
Map$Entry<K, V> lastEntry()
Map$Entry<K, V> lowerEntry(K)
Map$Entry<K, V> pollFirstEntry()
Map$Entry<K, V> pollLastEntry()
NavigableMap<K, V> descendingMap()
NavigableMap<K, V> headMap(K, boolean)
NavigableMap<K, V> subMap(K, boolean, K, boolean)
NavigableMap<K, V> tailMap(K, boolean)
NavigableSet<K> descendingKeySet()
NavigableSet<K> navigableKeySet()
Object clone()
Set<K> keySet()
Set<Map$Entry<K, V>> entrySet()
SortedMap<K, V> headMap(K)
SortedMap<K, V> subMap(K, K)
SortedMap<K, V> tailMap(K)
TreeMap()
TreeMap(Comparator<? super K>)
TreeMap(Map<? extends K, ? extends V>)
TreeMap(SortedMap<K, ? extends V>)
V compute(K, BiFunction<? super K, ? super V, ? extends V>)
V computeIfAbsent(K, Function<? super K, ? extends V>)
V computeIfPresent(K, BiFunction<? super K, ? super V, ? extends V>)
V get(Object)
V merge(K, V, BiFunction<? super V, ? super V, ? extends V>)
V put(K, V)
V putIfAbsent(K, V)
V remove(Object)
V replace(K, V)
boolean containsKey(Object)
boolean containsValue(Object)
boolean replace(K, V, V)
int size()
void clear()
void forEach(BiConsumer<? super K, ? super V>)
void putAll(Map<? extends K, ? extends V>)
void replaceAll(BiFunction<? super K, ? super V, ? extends V>)
```

Not there yet: `putFirst`, `putLast`

### TreeSet

```java
Comparator<? super E> comparator()
E ceiling(E)
E first()
E floor(E)
E higher(E)
E last()
E lower(E)
E pollFirst()
E pollLast()
Iterator<E> descendingIterator()
Iterator<E> iterator()
NavigableSet<E> descendingSet()
NavigableSet<E> headSet(E, boolean)
NavigableSet<E> subSet(E, boolean, E, boolean)
NavigableSet<E> tailSet(E, boolean)
Object clone()
SortedSet<E> headSet(E)
SortedSet<E> subSet(E, E)
SortedSet<E> tailSet(E)
TreeSet()
TreeSet(Collection<? extends E>)
TreeSet(Comparator<? super E>)
TreeSet(SortedSet<E>)
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean contains(Object)
boolean isEmpty()
boolean remove(Object)
int size()
void clear()
```

Not there yet: `addFirst`, `addLast`, `spliterator`

### UnknownFormatConversionException

```java
String getConversion()
String getMessage()
UnknownFormatConversionException(String)
```

### Vector

```java
<T> T[] toArray(T[])
E elementAt(int)
E firstElement()
E get(int)
E lastElement()
E remove(int)
E set(int, E)
Enumeration<E> elements()
Iterator<E> iterator()
ListIterator<E> listIterator()
ListIterator<E> listIterator(int)
Object clone()
Object[] toArray()
Vector()
Vector(Collection<? extends E>)
Vector(int)
Vector(int, int)
boolean add(E)
boolean addAll(Collection<? extends E>)
boolean addAll(int, Collection<? extends E>)
boolean contains(Object)
boolean isEmpty()
boolean remove(Object)
boolean removeAll(Collection<?>)
boolean removeElement(Object)
boolean removeIf(Predicate<? super E>)
boolean retainAll(Collection<?>)
int capacity()
int indexOf(Object)
int indexOf(Object, int)
int lastIndexOf(Object)
int lastIndexOf(Object, int)
int size()
protected Object[] elementData
protected int capacityIncrement
protected int elementCount
protected void removeRange(int, int)
void add(int, E)
void addElement(E)
void clear()
void copyInto(Object[])
void ensureCapacity(int)
void forEach(Consumer<? super E>)
void insertElementAt(E, int)
void removeAllElements()
void removeElementAt(int)
void setElementAt(E, int)
void setSize(int)
void sort(Comparator<? super E>)
void trimToSize()
```

Not there yet: `containsAll`, `equals`, `hashCode`, `replaceAll`, `spliterator`, `subList`, `toString`

## java.util.function

### BiConsumer

```java
BiConsumer<T, U> andThen(BiConsumer<? super T, ? super U>)
void accept(T, U)
```

### BiFunction

```java
<V> BiFunction<T, U, V> andThen(Function<? super R, ? extends V>)
R apply(T, U)
```

### BiPredicate

```java
BiPredicate<T, U> and(BiPredicate<? super T, ? super U>)
BiPredicate<T, U> negate()
BiPredicate<T, U> or(BiPredicate<? super T, ? super U>)
boolean test(T, U)
```

### BinaryOperator

```java
static <T> BinaryOperator<T> maxBy(Comparator<? super T>)
static <T> BinaryOperator<T> minBy(Comparator<? super T>)
```

### BooleanSupplier

```java
boolean getAsBoolean()
```

### Consumer

```java
Consumer<T> andThen(Consumer<? super T>)
void accept(T)
```

### DoubleBinaryOperator

```java
double applyAsDouble(double, double)
```

### DoubleConsumer

```java
DoubleConsumer andThen(DoubleConsumer)
void accept(double)
```

### DoubleFunction

```java
R apply(double)
```

### DoublePredicate

```java
DoublePredicate and(DoublePredicate)
DoublePredicate negate()
DoublePredicate or(DoublePredicate)
boolean test(double)
```

### DoubleSupplier

```java
double getAsDouble()
```

### DoubleToIntFunction

```java
int applyAsInt(double)
```

### DoubleToLongFunction

```java
long applyAsLong(double)
```

### DoubleUnaryOperator

```java
DoubleUnaryOperator andThen(DoubleUnaryOperator)
DoubleUnaryOperator compose(DoubleUnaryOperator)
double applyAsDouble(double)
static DoubleUnaryOperator identity()
```

### Function

```java
<V> Function<T, V> andThen(Function<? super R, ? extends V>)
<V> Function<V, R> compose(Function<? super V, ? extends T>)
R apply(T)
static <T> Function<T, T> identity()
```

### IntBinaryOperator

```java
int applyAsInt(int, int)
```

### IntConsumer

```java
IntConsumer andThen(IntConsumer)
void accept(int)
```

### IntFunction

```java
R apply(int)
```

### IntPredicate

```java
IntPredicate and(IntPredicate)
IntPredicate negate()
IntPredicate or(IntPredicate)
boolean test(int)
```

### IntSupplier

```java
int getAsInt()
```

### IntToDoubleFunction

```java
double applyAsDouble(int)
```

### IntToLongFunction

```java
long applyAsLong(int)
```

### IntUnaryOperator

```java
IntUnaryOperator andThen(IntUnaryOperator)
IntUnaryOperator compose(IntUnaryOperator)
int applyAsInt(int)
static IntUnaryOperator identity()
```

### LongBinaryOperator

```java
long applyAsLong(long, long)
```

### LongConsumer

```java
LongConsumer andThen(LongConsumer)
void accept(long)
```

### LongFunction

```java
R apply(long)
```

### LongPredicate

```java
LongPredicate and(LongPredicate)
LongPredicate negate()
LongPredicate or(LongPredicate)
boolean test(long)
```

### LongSupplier

```java
long getAsLong()
```

### LongToDoubleFunction

```java
double applyAsDouble(long)
```

### LongToIntFunction

```java
int applyAsInt(long)
```

### LongUnaryOperator

```java
LongUnaryOperator andThen(LongUnaryOperator)
LongUnaryOperator compose(LongUnaryOperator)
long applyAsLong(long)
static LongUnaryOperator identity()
```

### ObjDoubleConsumer

```java
void accept(T, double)
```

### ObjIntConsumer

```java
void accept(T, int)
```

### ObjLongConsumer

```java
void accept(T, long)
```

### Predicate

```java
Predicate<T> and(Predicate<? super T>)
Predicate<T> negate()
Predicate<T> or(Predicate<? super T>)
boolean test(T)
static <T> Predicate<T> isEqual(Object)
static <T> Predicate<T> not(Predicate<? super T>)
```

### Supplier

```java
T get()
```

### ToDoubleBiFunction

```java
double applyAsDouble(T, U)
```

### ToDoubleFunction

```java
double applyAsDouble(T)
```

### ToIntBiFunction

```java
int applyAsInt(T, U)
```

### ToIntFunction

```java
int applyAsInt(T)
```

### ToLongBiFunction

```java
long applyAsLong(T, U)
```

### ToLongFunction

```java
long applyAsLong(T)
```

### UnaryOperator

```java
static <T> UnaryOperator<T> identity()
```

## java.util.random

### RandomGenerator

```java
DoubleStream doubles()
DoubleStream doubles(double, double)
DoubleStream doubles(long)
DoubleStream doubles(long, double, double)
IntStream ints()
IntStream ints(int, int)
IntStream ints(long)
IntStream ints(long, int, int)
LongStream longs()
LongStream longs(long)
LongStream longs(long, long)
LongStream longs(long, long, long)
boolean nextBoolean()
double nextDouble()
double nextDouble(double)
double nextDouble(double, double)
double nextGaussian()
float nextFloat()
float nextFloat(float)
float nextFloat(float, float)
int nextInt()
int nextInt(int)
int nextInt(int, int)
long nextLong()
long nextLong(long)
long nextLong(long, long)
void nextBytes(byte[])
```

Not there yet: `equiDoubles`, `getDefault`, `isDeprecated`, `nextExponential`, `nextGaussian`, `of`

## java.util.regex

### MatchResult

```java
Map<String, Integer> namedGroups()
String group()
String group(String)
String group(int)
boolean hasMatch()
int end()
int end(String)
int end(int)
int groupCount()
int start()
int start(String)
int start(int)
```

### Matcher

```java
Map<String, Integer> namedGroups()
MatchResult toMatchResult()
Matcher appendReplacement(StringBuffer, String)
Matcher appendReplacement(StringBuilder, String)
Matcher region(int, int)
Matcher reset()
Matcher reset(CharSequence)
Matcher useAnchoringBounds(boolean)
Matcher usePattern(Pattern)
Matcher useTransparentBounds(boolean)
Pattern pattern()
Stream<MatchResult> results()
String group()
String group(String)
String group(int)
String replaceAll(Function<MatchResult, String>)
String replaceAll(String)
String replaceFirst(Function<MatchResult, String>)
String replaceFirst(String)
String toString()
StringBuffer appendTail(StringBuffer)
StringBuilder appendTail(StringBuilder)
boolean find()
boolean find(int)
boolean hasAnchoringBounds()
boolean hasMatch()
boolean hasTransparentBounds()
boolean hitEnd()
boolean lookingAt()
boolean matches()
boolean requireEnd()
int end()
int end(String)
int end(int)
int groupCount()
int regionEnd()
int regionStart()
int start()
int start(String)
int start(int)
static String quoteReplacement(String)
```

### Pattern

```java
Map<String, Integer> namedGroups()
Matcher matcher(CharSequence)
Predicate<String> asMatchPredicate()
Predicate<String> asPredicate()
Stream<String> splitAsStream(CharSequence)
String pattern()
String toString()
String[] split(CharSequence)
String[] split(CharSequence, int)
String[] splitWithDelimiters(CharSequence, int)
int flags()
static Pattern compile(String)
static Pattern compile(String, int)
static String quote(String)
static boolean matches(String, CharSequence)
static final int CANON_EQ
static final int CASE_INSENSITIVE
static final int COMMENTS
static final int DOTALL
static final int LITERAL
static final int MULTILINE
static final int UNICODE_CASE
static final int UNICODE_CHARACTER_CLASS
static final int UNIX_LINES
```

### PatternSyntaxException

```java
PatternSyntaxException(String, String, int)
String getDescription()
String getMessage()
String getPattern()
int getIndex()
```

## java.util.stream

### BaseStream

```java
Iterator<T> iterator()
S onClose(Runnable)
S parallel()
S sequential()
S unordered()
boolean isParallel()
void close()
```

Not there yet: `spliterator`

### Collector

```java
BiConsumer<A, T> accumulator()
BinaryOperator<A> combiner()
Function<A, R> finisher()
Set<Collector$Characteristics> characteristics()
Supplier<A> supplier()
static <T, A, R> Collector<T, A, R> of(Supplier<A>, BiConsumer<A, T>, BinaryOperator<A>, Function<A, R>, Collector$Characteristics...)
static <T, R> Collector<T, R, R> of(Supplier<R>, BiConsumer<R, T>, BinaryOperator<R>, Collector$Characteristics...)
```

### Collector.Characteristics

```java
static Collector$Characteristics valueOf(String)
static Collector$Characteristics[] values()
static final Collector$Characteristics CONCURRENT
static final Collector$Characteristics IDENTITY_FINISH
static final Collector$Characteristics UNORDERED
```

### Collectors

```java
static <T, A, R, RR> Collector<T, A, RR> collectingAndThen(Collector<T, A, R>, Function<R, RR>)
static <T, A, R> Collector<T, ?, R> filtering(Predicate<? super T>, Collector<? super T, A, R>)
static <T, C extends Collection<T>> Collector<T, ?, C> toCollection(Supplier<C>)
static <T, D, A> Collector<T, ?, Map<Boolean, D>> partitioningBy(Predicate<? super T>, Collector<? super T, A, D>)
static <T, K, A, D> Collector<T, ?, Map<K, D>> groupingBy(Function<? super T, ? extends K>, Collector<? super T, A, D>)
static <T, K, D, A, M extends Map<K, D>> Collector<T, ?, M> groupingBy(Function<? super T, ? extends K>, Supplier<M>, Collector<? super T, A, D>)
static <T, K, U, M extends Map<K, U>> Collector<T, ?, M> toMap(Function<? super T, ? extends K>, Function<? super T, ? extends U>, BinaryOperator<U>, Supplier<M>)
static <T, K, U> Collector<T, ?, Map<K, U>> toMap(Function<? super T, ? extends K>, Function<? super T, ? extends U>)
static <T, K, U> Collector<T, ?, Map<K, U>> toMap(Function<? super T, ? extends K>, Function<? super T, ? extends U>, BinaryOperator<U>)
static <T, K, U> Collector<T, ?, Map<K, U>> toUnmodifiableMap(Function<? super T, ? extends K>, Function<? super T, ? extends U>)
static <T, K, U> Collector<T, ?, Map<K, U>> toUnmodifiableMap(Function<? super T, ? extends K>, Function<? super T, ? extends U>, BinaryOperator<U>)
static <T, K> Collector<T, ?, Map<K, List<T>>> groupingBy(Function<? super T, ? extends K>)
static <T, R1, R2, R> Collector<T, ?, R> teeing(Collector<? super T, ?, R1>, Collector<? super T, ?, R2>, BiFunction<? super R1, ? super R2, R>)
static <T, U, A, R> Collector<T, ?, R> flatMapping(Function<? super T, ? extends Stream<? extends U>>, Collector<? super U, A, R>)
static <T, U, A, R> Collector<T, ?, R> mapping(Function<? super T, ? extends U>, Collector<? super U, A, R>)
static <T, U> Collector<T, ?, U> reducing(U, Function<? super T, ? extends U>, BinaryOperator<U>)
static <T> Collector<T, ?, Double> averagingDouble(ToDoubleFunction<? super T>)
static <T> Collector<T, ?, Double> averagingInt(ToIntFunction<? super T>)
static <T> Collector<T, ?, Double> averagingLong(ToLongFunction<? super T>)
static <T> Collector<T, ?, Double> summingDouble(ToDoubleFunction<? super T>)
static <T> Collector<T, ?, DoubleSummaryStatistics> summarizingDouble(ToDoubleFunction<? super T>)
static <T> Collector<T, ?, IntSummaryStatistics> summarizingInt(ToIntFunction<? super T>)
static <T> Collector<T, ?, Integer> summingInt(ToIntFunction<? super T>)
static <T> Collector<T, ?, List<T>> toList()
static <T> Collector<T, ?, List<T>> toUnmodifiableList()
static <T> Collector<T, ?, Long> counting()
static <T> Collector<T, ?, Long> summingLong(ToLongFunction<? super T>)
static <T> Collector<T, ?, LongSummaryStatistics> summarizingLong(ToLongFunction<? super T>)
static <T> Collector<T, ?, Map<Boolean, List<T>>> partitioningBy(Predicate<? super T>)
static <T> Collector<T, ?, Optional<T>> maxBy(Comparator<? super T>)
static <T> Collector<T, ?, Optional<T>> minBy(Comparator<? super T>)
static <T> Collector<T, ?, Optional<T>> reducing(BinaryOperator<T>)
static <T> Collector<T, ?, Set<T>> toSet()
static <T> Collector<T, ?, Set<T>> toUnmodifiableSet()
static <T> Collector<T, ?, T> reducing(T, BinaryOperator<T>)
static Collector<CharSequence, ?, String> joining()
static Collector<CharSequence, ?, String> joining(CharSequence)
static Collector<CharSequence, ?, String> joining(CharSequence, CharSequence, CharSequence)
```

Not there yet: `groupingByConcurrent` (3), `toConcurrentMap` (3)

### DoubleStream

```java
<R> R collect(Supplier<R>, ObjDoubleConsumer<R>, BiConsumer<R, R>)
<U> Stream<U> mapToObj(DoubleFunction<? extends U>)
DoubleStream distinct()
DoubleStream dropWhile(DoublePredicate)
DoubleStream filter(DoublePredicate)
DoubleStream flatMap(DoubleFunction<? extends DoubleStream>)
DoubleStream limit(long)
DoubleStream map(DoubleUnaryOperator)
DoubleStream mapMulti(DoubleStream$DoubleMapMultiConsumer)
DoubleStream peek(DoubleConsumer)
DoubleStream skip(long)
DoubleStream sorted()
DoubleStream takeWhile(DoublePredicate)
DoubleSummaryStatistics summaryStatistics()
IntStream mapToInt(DoubleToIntFunction)
LongStream mapToLong(DoubleToLongFunction)
OptionalDouble average()
OptionalDouble findAny()
OptionalDouble findFirst()
OptionalDouble max()
OptionalDouble min()
OptionalDouble reduce(DoubleBinaryOperator)
PrimitiveIterator$OfDouble iterator()
Stream<Double> boxed()
boolean allMatch(DoublePredicate)
boolean anyMatch(DoublePredicate)
boolean noneMatch(DoublePredicate)
double reduce(double, DoubleBinaryOperator)
double sum()
double[] toArray()
long count()
static DoubleStream concat(DoubleStream, DoubleStream)
static DoubleStream empty()
static DoubleStream generate(DoubleSupplier)
static DoubleStream iterate(double, DoublePredicate, DoubleUnaryOperator)
static DoubleStream iterate(double, DoubleUnaryOperator)
static DoubleStream of(double)
static DoubleStream of(double...)
static DoubleStream$Builder builder()
void forEach(DoubleConsumer)
void forEachOrdered(DoubleConsumer)
```

Not there yet: `parallel`, `sequential`, `spliterator`

### DoubleStream.Builder

```java
DoubleStream build()
DoubleStream$Builder add(double)
void accept(double)
```

### DoubleStream.DoubleMapMultiConsumer

```java
void accept(double, DoubleConsumer)
```

### IntStream

```java
<R> R collect(Supplier<R>, ObjIntConsumer<R>, BiConsumer<R, R>)
<U> Stream<U> mapToObj(IntFunction<? extends U>)
DoubleStream asDoubleStream()
DoubleStream mapToDouble(IntToDoubleFunction)
IntStream distinct()
IntStream dropWhile(IntPredicate)
IntStream filter(IntPredicate)
IntStream flatMap(IntFunction<? extends IntStream>)
IntStream limit(long)
IntStream map(IntUnaryOperator)
IntStream mapMulti(IntStream$IntMapMultiConsumer)
IntStream peek(IntConsumer)
IntStream skip(long)
IntStream sorted()
IntStream takeWhile(IntPredicate)
IntSummaryStatistics summaryStatistics()
LongStream asLongStream()
LongStream mapToLong(IntToLongFunction)
OptionalDouble average()
OptionalInt findAny()
OptionalInt findFirst()
OptionalInt max()
OptionalInt min()
OptionalInt reduce(IntBinaryOperator)
PrimitiveIterator$OfInt iterator()
Stream<Integer> boxed()
boolean allMatch(IntPredicate)
boolean anyMatch(IntPredicate)
boolean noneMatch(IntPredicate)
int reduce(int, IntBinaryOperator)
int sum()
int[] toArray()
long count()
static IntStream concat(IntStream, IntStream)
static IntStream empty()
static IntStream generate(IntSupplier)
static IntStream iterate(int, IntPredicate, IntUnaryOperator)
static IntStream iterate(int, IntUnaryOperator)
static IntStream of(int)
static IntStream of(int...)
static IntStream range(int, int)
static IntStream rangeClosed(int, int)
static IntStream$Builder builder()
void forEach(IntConsumer)
void forEachOrdered(IntConsumer)
```

Not there yet: `parallel`, `sequential`, `spliterator`

### IntStream.Builder

```java
IntStream build()
IntStream$Builder add(int)
void accept(int)
```

### IntStream.IntMapMultiConsumer

```java
void accept(int, IntConsumer)
```

### LongStream

```java
<R> R collect(Supplier<R>, ObjLongConsumer<R>, BiConsumer<R, R>)
<U> Stream<U> mapToObj(LongFunction<? extends U>)
DoubleStream asDoubleStream()
DoubleStream mapToDouble(LongToDoubleFunction)
IntStream mapToInt(LongToIntFunction)
LongStream distinct()
LongStream dropWhile(LongPredicate)
LongStream filter(LongPredicate)
LongStream flatMap(LongFunction<? extends LongStream>)
LongStream limit(long)
LongStream map(LongUnaryOperator)
LongStream mapMulti(LongStream$LongMapMultiConsumer)
LongStream peek(LongConsumer)
LongStream skip(long)
LongStream sorted()
LongStream takeWhile(LongPredicate)
LongSummaryStatistics summaryStatistics()
OptionalDouble average()
OptionalLong findAny()
OptionalLong findFirst()
OptionalLong max()
OptionalLong min()
OptionalLong reduce(LongBinaryOperator)
PrimitiveIterator$OfLong iterator()
Stream<Long> boxed()
boolean allMatch(LongPredicate)
boolean anyMatch(LongPredicate)
boolean noneMatch(LongPredicate)
long count()
long reduce(long, LongBinaryOperator)
long sum()
long[] toArray()
static LongStream concat(LongStream, LongStream)
static LongStream empty()
static LongStream generate(LongSupplier)
static LongStream iterate(long, LongPredicate, LongUnaryOperator)
static LongStream iterate(long, LongUnaryOperator)
static LongStream of(long)
static LongStream of(long...)
static LongStream range(long, long)
static LongStream rangeClosed(long, long)
static LongStream$Builder builder()
void forEach(LongConsumer)
void forEachOrdered(LongConsumer)
```

Not there yet: `parallel`, `sequential`, `spliterator`

### LongStream.Builder

```java
LongStream build()
LongStream$Builder add(long)
void accept(long)
```

### LongStream.LongMapMultiConsumer

```java
void accept(long, LongConsumer)
```

### Stream

```java
<A> A[] toArray(IntFunction<A[]>)
<R, A> R collect(Collector<? super T, A, R>)
<R> R collect(Supplier<R>, BiConsumer<R, ? super T>, BiConsumer<R, R>)
<R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>>)
<R> Stream<R> map(Function<? super T, ? extends R>)
<R> Stream<R> mapMulti(BiConsumer<? super T, ? super Consumer<R>>)
<U> U reduce(U, BiFunction<U, ? super T, U>, BinaryOperator<U>)
DoubleStream flatMapToDouble(Function<? super T, ? extends DoubleStream>)
DoubleStream mapMultiToDouble(BiConsumer<? super T, ? super DoubleConsumer>)
DoubleStream mapToDouble(ToDoubleFunction<? super T>)
IntStream flatMapToInt(Function<? super T, ? extends IntStream>)
IntStream mapMultiToInt(BiConsumer<? super T, ? super IntConsumer>)
IntStream mapToInt(ToIntFunction<? super T>)
List<T> toList()
LongStream flatMapToLong(Function<? super T, ? extends LongStream>)
LongStream mapMultiToLong(BiConsumer<? super T, ? super LongConsumer>)
LongStream mapToLong(ToLongFunction<? super T>)
Object[] toArray()
Optional<T> findAny()
Optional<T> findFirst()
Optional<T> max(Comparator<? super T>)
Optional<T> min(Comparator<? super T>)
Optional<T> reduce(BinaryOperator<T>)
Stream<T> distinct()
Stream<T> dropWhile(Predicate<? super T>)
Stream<T> filter(Predicate<? super T>)
Stream<T> limit(long)
Stream<T> peek(Consumer<? super T>)
Stream<T> skip(long)
Stream<T> sorted()
Stream<T> sorted(Comparator<? super T>)
Stream<T> takeWhile(Predicate<? super T>)
T reduce(T, BinaryOperator<T>)
boolean allMatch(Predicate<? super T>)
boolean anyMatch(Predicate<? super T>)
boolean noneMatch(Predicate<? super T>)
long count()
static <T> Stream$Builder<T> builder()
static <T> Stream<T> concat(Stream<? extends T>, Stream<? extends T>)
static <T> Stream<T> empty()
static <T> Stream<T> generate(Supplier<? extends T>)
static <T> Stream<T> iterate(T, Predicate<? super T>, UnaryOperator<T>)
static <T> Stream<T> iterate(T, UnaryOperator<T>)
static <T> Stream<T> of(T)
static <T> Stream<T> of(T...)
static <T> Stream<T> ofNullable(T)
void forEach(Consumer<? super T>)
void forEachOrdered(Consumer<? super T>)
```

Not there yet: `gather`

### Stream.Builder

```java
Stream$Builder<T> add(T)
Stream<T> build()
void accept(T)
```

### StreamSupport

```java
static <T> Stream<T> stream(Spliterator<T>, boolean)
```

Not there yet: `doubleStream` (2), `intStream` (2), `longStream` (2), `stream`
