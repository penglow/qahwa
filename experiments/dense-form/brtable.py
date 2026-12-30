"""Generate wasm modules with br_table dispatch over 1..256 cases. Run under Node --liftoff-only."""
import os, subprocess, sys
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "target/dense-form/brtable")
os.makedirs(OUT, exist_ok=True)

def module(n):
    labels = " ".join(f"$c{i}" for i in range(n)) + " $c0"
    def body(i):
        if i == n - 1:
            inner = f"(br_table {labels}\n (local.get $case))"
        else:
            inner = body(i + 1)
        return (f"(block $c{i}\n{inner}\n)\n"
                f"(local.set $acc (i32.add (local.get $acc) (i32.const {i + 1})))\n"
                f"(br $out)")
    disp = f"(block $out\n{body(0)}\n)"
    mask = n - 1
    return f"""(module
 (func (export \"bench\") (param $iters i32) (result i32)
  (local $i i32) (local $acc i32) (local $case i32)
  (block $exit
   (loop $loop
    (br_if $exit (i32.ge_u (local.get $i) (local.get $iters)))
    (local.set $case (i32.and (local.get $i) (i32.const {mask})))
    {disp}
    (local.set $i (i32.add (local.get $i) (i32.const 1)))
    (br $loop)
   )
  )
  (local.get $acc)
 )
)"""

def main():
    for n in [1, 2, 4, 8, 16, 32, 64, 128, 256]:
        wat = os.path.join(OUT, f"n{n}.wat")
        wasm = os.path.join(OUT, f"n{n}.wasm")
        with open(wat, "w") as f: f.write(module(n))
        subprocess.run([os.path.join(ROOT, ".tools/binaryen/bin/wasm-as"), wat, "-o", wasm], check=True)
    print("generated", OUT)

if __name__ == "__main__":
    main()
