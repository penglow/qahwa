#!/usr/bin/env python3
"""Code that cannot run adds no byte: compiles a program with and without it and compares the modules."""
import pathlib, subprocess, sys, tempfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
PROGRAM = """interface Shape { double area(); }
class Square implements Shape { double side; Square(double s) { side = s; } public double area() { return side * side; } /*square*/ }
class Program { public static void main(String[] args) { Shape s = new Square(3); System.out.println(s.area() + " " + s); } /*program*/ }
/*end*/
"""
UNUSED = {
    "a static method": ("/*program*/", 'static String twice(String x) { return x.repeat(2) + Math.sin(x.length()); }'),
    "a method on objects": ("/*square*/", "double edge() { return 4 * side; }"),
    "an override of a method that nobody calls": ("/*square*/", "public boolean equals(Object o) { return o instanceof Square && ((Square) o).side == side; }"),
    "a class of which no object is made": ("/*end*/", 'class Circle implements Shape { double r; public double area() { return 3.14 * r * r; } public String toString() { return "circle"; } }'),
    "a constructor": ("/*square*/", "Square(int a, int b) { this(a * b); }"),
}


def compile(text):
    with tempfile.TemporaryDirectory() as tmp:
        source = pathlib.Path(tmp) / "Program.java"
        source.write_text(text)
        subprocess.run([ROOT / "tools/qahwac", "compile", source, f"{tmp}/o.wasm"], check=True)
        return pathlib.Path(tmp, "o.wasm").read_bytes()


plain = compile(PROGRAM)
bad = [name for name, (place, code) in UNUSED.items() if compile(PROGRAM.replace(place, code)) != plain]
print(f"{len(UNUSED)} kinds of unused code, {len(bad)} change the module", *bad)
sys.exit(bool(bad))
