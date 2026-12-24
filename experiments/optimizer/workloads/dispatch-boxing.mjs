import { boundsCheck, head, icall, integer } from './prelude.mjs';

// The inherited list workload's data and sum, with capacity fixed to the input
// length and indexed reads through a single monomorphic interface method.
function program(direct, boxed) {
  const array = boxed ? '$objs' : '$ints';
  const list = '(local.get $list)';
  const items = '(local.get $items)';
  const i = '(local.get $i)';
  const value = `(i32.rem_s (i32.mul ${i} (i32.const 7)) (i32.const 1000))`;
  const load = `(array.get ${array} ${items} (local.get $index))`;
  const read = direct ? `(call $get ${list} ${i})` : icall('s0', 'IT', 'get', 'get', '$list', i);
  const loop = (label, body) => `(local.set $i (i32.const 0))
    (block $${label}.end (loop $${label}
      (br_if $${label}.end (i32.ge_s ${i} (local.get $n)))
      ${body}
      (local.set $i (i32.add ${i} (i32.const 1))) (br $${label})))`;

  return head(`
    (type $get (func (param (ref $Object) i32) (result i32)))
    (type $IT (struct (field $get (ref $get))))
    (type $List (sub final $Object (struct (field $vt (ref $VT)) (field $items (ref ${array})))))`) + integer + `
    (global $List.vt (ref $VT) (struct.new $VT (ref.null nofunc) (ref.null nofunc)
      (struct.new $IT (ref.func $get)) (ref.null none)))
    (func $get (type $get) (param $receiver (ref $Object)) (param $index i32) (result i32)
      (local $items (ref ${array}))
      (local.set $items (struct.get $List $items (ref.cast (ref $List) (local.get $receiver))))
      ${boundsCheck(items, '(local.get $index)')}
      ${boxed ? `(call $Integer.intValue (ref.cast (ref null $Integer) ${load}))` : load})
    (func (export "run") (param $n i32) (result i32)
      (local $list (ref $List)) (local $items (ref ${array})) (local $i i32) (local $sum i32)
      (local.set $items (array.new_default ${array} (local.get $n)))
      (local.set $list (struct.new $List (global.get $List.vt) ${items}))
      ${loop('fill', `(array.set ${array} ${items} ${i} ${boxed ? `(call $Integer.valueOf ${value})` : value})`)}
      ${loop('sum', `(local.set $sum (i32.add (local.get $sum) ${read}))`)}
      (local.get $sum))
    (start $Integer.init))`;
}

export default {
  name: 'dispatch-boxing', arg: 128, java: 'fixed-capacity list fill and indexed sum from the inherited list workload',
  variants: {
    'virtual boxed': () => program(false, true),
    'direct boxed': () => program(true, true),
    'virtual primitive': () => program(false, false),
    'direct primitive': () => program(true, false),
  },
};
