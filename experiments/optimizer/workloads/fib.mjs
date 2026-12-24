// static int fib(int n) { return n < 2 ? n : fib(n - 1) + fib(n - 2); }
const mod = (body) => `(module (tag $exc) (global $depth (mut i32) (i32.const 0)) ${body}
 (func (export "run") (param $n i32) (result i32) (call $fib (local.get $n))))`;
const g = '(local.get $n)', c = (k) => `(i32.const ${k})`;
const call = (k) => `(call $fib (i32.sub ${g} ${c(k)}))`;
const plain = `(func $fib (param $n i32) (result i32)
  (if (result i32) (i32.lt_s ${g} ${c(2)}) (then ${g}) (else (i32.add ${call(1)} ${call(2)}))))`;
// what a catchable StackOverflowError could cost (question C3): a counter around every call
const counted = `(func $fib (param $n i32) (result i32) (local $r i32)
  (if (i32.gt_s (global.get $depth) ${c(9000)}) (then (throw $exc)))
  (global.set $depth (i32.add (global.get $depth) ${c(1)}))
  (local.set $r (if (result i32) (i32.lt_s ${g} ${c(2)}) (then ${g}) (else (i32.add ${call(1)} ${call(2)}))))
  (global.set $depth (i32.sub (global.get $depth) ${c(1)}))
  (local.get $r))`;
// recursion inlined `d` levels, arguments bound to fresh locals
// share: calls at the same depth never overlap, so they can use the same local
const inl = (d, share) => {
  let locals = '', id = 0;
  const body = (v, lvl) => {
    const x = `(local.get ${v})`;
    const sub = (k) => {
      if (lvl === 0) return `(call $fib (i32.sub ${x} ${c(k)}))`;
      const w = share ? `$n${lvl}` : `$n${++id}`; if (!locals.includes(w + ' ')) locals += `(local ${w} i32)`;
      return `(block (result i32) (local.set ${w} (i32.sub ${x} ${c(k)})) ${body(w, lvl - 1)})`;
    };
    return `(if (result i32) (i32.lt_s ${x} ${c(2)}) (then ${x}) (else (i32.add ${sub(1)} ${sub(2)})))`;
  };
  const b = body('$n', d);
  return `(func $fib (param $n i32) (result i32) ${locals} ${b})`;
};
// only the test of the callee moves to the caller ("partial inlining")
const guard = `(func $fib (param $n i32) (result i32) (local $m i32)
  (if (result i32) (i32.lt_s ${g} ${c(2)}) (then ${g}) (else (i32.add
    (if (result i32) (i32.lt_s (local.tee $m (i32.sub ${g} ${c(1)})) ${c(2)}) (then (local.get $m)) (else (call $fib (local.get $m))))
    (if (result i32) (i32.lt_s (local.tee $m (i32.sub ${g} ${c(2)})) ${c(2)}) (then (local.get $m)) (else (call $fib (local.get $m))))))))`;
export default {
  name: 'fib', arg: 22, java: 'naive recursion, fib(22)',
  variants: { naive: () => mod(plain), 'inline 1': () => mod(inl(1)), 'inline 2': () => mod(inl(2)), 'inline 3': () => mod(inl(3)), 'inline 2, locals shared': () => mod(inl(2, 1)), 'inline 3, locals shared': () => mod(inl(3, 1)), 'inline 4, locals shared': () => mod(inl(4, 1)), 'partial inline': () => mod(guard), 'naive+depth counter': () => mod(counted) },
};
