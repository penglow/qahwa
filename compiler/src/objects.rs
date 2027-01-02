//! Objects, arrays and strings: creating them, their fields and elements, calls, casts, and the checks that
//! Java does on the way. A check that fails jumps to a place after the function's code.
use crate::check::*;
use crate::emit::*;
use crate::fold::*;
use crate::generic::{T_CLONEABLE, has_pair, has_u32};
use crate::link::{Func, HOST, Need, Target, all_initializers, initializers, instance_fields, may_not_fit, may_throw, text_method};
use crate::literal::Value;
use crate::tok::{BOOLEAN, BYTE, CHAR, DOUBLE, EQ, FLOAT, INT, LONG, MINUS, NE, PERCENT, PLUS, PLUSPLUS, SHORT, SLASH, VOID};
use crate::tree::*;
use crate::types::*;
use crate::wasm::*;
use alloc::vec::Vec;

/// A failure, and the locals that its message needs.
#[derive(Clone, PartialEq)]
pub enum Cold {
    /// What was done with null, and why it is null, as texts in memory.
    Null(u32, u32),
    /// The index and the raw array.
    Index(Held, u32),
    Size(u32),
    /// The object and the name of the class.
    Cast(u32, u32),
    Divide,
}
/// A value that is needed later and cannot change before.
#[derive(Clone, Copy, PartialEq)]
pub enum Held {
    Local(u32),
    /// A local that is given back after its use.
    Temp(W, u32),
    Const(i32),
}
/// The operations on null, in the words of the JVM.
pub enum Act {
    Read(u32),
    Assign(u32),
    Load(Ty),
    Store(Ty),
    Length,
    /// The method, and the type of the value.
    Call(u32, Ty),
    /// Taking the value out of a box of this type.
    Unbox(Ty),
    /// A field whose value is constant. `javac` checks the object with `requireNonNull`.
    Known,
    Throw,
    /// Entering a synchronized block.
    Sync,
}

impl Checker<'_, '_> {
    /// The name of a basic type: the one in the name table.
    fn basic(&self, t: Ty) -> &[u8] {
        let kind = [VOID, BYTE, SHORT, CHAR, INT, LONG, FLOAT, DOUBLE, BOOLEAN, VOID][t.min(T_VOID) as usize];
        self.p.names.get(kind as u32)
    }
    /// The name of a type in a message, short for `Object` and `String`, or the full name.
    fn type_name(&self, out: &mut Vec<u8>, t: Ty, short: bool) {
        if let Some(c) = self.class_type(t) {
            if short && c == OBJECT {
                out.extend_from_slice(b"Object")
            } else if short && c == 1 {
                out.extend_from_slice(b"String")
            } else {
                out.extend_from_slice(&self.full_name(c))
            }
            return;
        }
        let of = self.element(t);
        if of != ERR {
            self.type_name(out, of, short);
            out.extend_from_slice(b"[]");
            return;
        }
        out.extend_from_slice(self.basic(t))
    }
    /// The name of a type as `getName` gives it: `[I`, `[Ljava.lang.String;`, or that of the class.
    pub fn runtime_name(&self, t: Ty) -> Vec<u8> {
        if let Some(c) = self.class_type(t) {
            return self.full_name(c);
        }
        if self.element(t) == ERR {
            return self.basic(t).to_vec();
        }
        let mut name = Vec::new();
        let mut of = t;
        while self.element(of) != ERR {
            name.push(b'[');
            of = self.element(of)
        }
        match self.class_type(of) {
            Some(c) => {
                name.push(b'L');
                name.extend_from_slice(&self.full_name(c));
                name.push(b';');
            }
            None => name.push(b"?BSCIJFDZV"[of.min(T_VOID) as usize]),
        }
        name
    }
    /// The message that a call of the native method `m` gives, as the JVM writes it.
    pub fn unsatisfied_message(&self, m: u32) -> Vec<u8> {
        let x = &self.methods[m as usize];
        let mut s = Vec::from(&b"'"[..]);
        self.type_name(&mut s, x.ret, false);
        s.push(b' ');
        s.extend_from_slice(&self.full_name(x.class));
        self.show_signature(&mut s, m, x.name, false);
        s.push(b'\'');
        s
    }
    fn show_params(&self, s: &mut Vec<u8>, m: u32, full: bool) {
        let types = self.types_of(m);
        for i in 0..types.len() {
            if i > 0 {
                s.extend_from_slice(b", ")
            }
            self.type_name(s, types[i], full)
        }
    }
    fn shown_class(&self, class: u32) -> Vec<u8> {
        let mut s = Vec::new();
        self.type_name(&mut s, self.classes[class as usize].ty, true);
        s
    }
    /// `Main.add(int, String)`, where `on` is the type of the value.
    pub fn shown_method(&self, m: u32, on: Ty) -> Vec<u8> {
        let x = &self.methods[m as usize];
        let mut s = Vec::new();
        if x.name == self.words.clone && self.element(on) != ERR {
            s = self.runtime_name(on);
        } else if x.class == OBJECT && !self.has(self.base(on), FACE) {
            s.extend_from_slice(b"Object");
        } else {
            self.type_name(&mut s, on, true);
        }
        self.show_signature(&mut s, m, x.name, true);
        s
    }
    #[inline(never)]
    fn show_signature(&self, s: &mut Vec<u8>, m: u32, name: u32, short: bool) {
        s.push(b'.');
        s.extend_from_slice(self.p.names.get(name));
        s.push(b'(');
        self.show_params(s, m, short);
        s.push(b')');
    }
    /// `java.lang.Integer.intValue()`: the method that takes the value out of the box `t`.
    pub fn shown_unboxing(&self, t: Ty) -> Vec<u8> {
        let mut s = Vec::new();
        self.type_name(&mut s, t, true);
        s.push(b'.');
        self.type_name(&mut s, unboxed(t), true);
        s.extend_from_slice(b"Value()");
        s
    }
    /// The class that the name or the `super` at `n` stands for.
    fn site_at(&self, n: usize) -> Option<u32> {
        let lo = self.site_index(n);
        if lo < self.sites.len() && self.sites[lo].0 == n {
            Some(self.sites[lo].1)
        } else {
            None
        }
    }
    /// The type whose method a call names.
    fn call_type(&self, n: usize, class: u32) -> Ty {
        let owner = self.methods[self.sym[n] as usize].class;
        let on = match self.qualifier_of(n) {
            None if has_u32(&self.above[self.level(n).unwrap_or(class) as usize], owner) => self.level(n).unwrap_or(class),
            Some(q) if self.is_value(q) => return self.ty[q],
            Some(q) => self.site_at(q).unwrap_or(owner),
            None => owner,
        };
        self.classes[on as usize].ty
    }
    /// The result of a condition for which `javac` writes only one way on, although it need not be a constant,
    /// as in `a && false`.
    fn always(&self, mut n: usize) -> Option<bool> {
        if let Some(Value::Int(v)) = self.value(n) {
            return Some(v != 0);
        }
        let k = self.kind(n);
        match k {
            Cond => {
                let (c, a, b) = self.arms(n);
                match self.always(c) {
                    Some(true) => self.always(a),
                    Some(false) => self.always(b),
                    None => {
                        let x = self.always(a)?;
                        if self.always(b) == Some(x) { Some(x) } else { None }
                    }
                }
            }
            Binary if matches!(self.op(n), EQ | NE) => {
                let (l, r) = (self.left(n), n - 1);
                let (ln, rn) = (self.kind(l) == LitNull, self.kind(r) == LitNull);
                let yes = if ln && rn {
                    true
                } else if ln && self.value(r).is_some() || rn && self.value(l).is_some() {
                    false
                } else {
                    return None;
                };
                Some((self.op(n) == EQ) == yes)
            }
            Unary => match self.always(n - 1) {
                Some(x) => Some(!x),
                None => None,
            },
            And | Or => {
                // One false part decides `&&`, one true part decides `||`.
                let mut all = true;
                while self.kind(n) == k {
                    match self.always(n - 1) {
                        Some(x) if x == (k == Or) => return Some(x),
                        x => all &= x.is_some(),
                    }
                    n = self.left(n)
                }
                match self.always(n) {
                    Some(x) if all || x == (k == Or) => Some(x),
                    _ => None,
                }
            }
            _ => None,
        }
    }
    /// The value that `n` stands for: a cast, an assignment or a choice that is known changes nothing that
    /// the JVM would mention.
    fn source_of(&self, mut n: usize) -> usize {
        loop {
            n = match self.kind(n) {
                Assign => n - 1,
                Cast if self.ty[n] > T_NULL => n - 1,
                Cond => {
                    let (c, a, b) = self.arms(n);
                    match self.always(c) {
                        Some(true) => a,
                        Some(false) => b,
                        None => return n,
                    }
                }
                SwitchExpr => match self.results(n)[..] {
                    [one] => one,
                    _ => return n,
                },
                _ => return n,
            }
        }
    }
    /// The class through which the code of `class` names the static field `n` of the class `of`.
    fn named_class(&self, n: usize, of: u32, mut class: u32) -> u32 {
        let below = |c: u32| has_u32(&self.above[c as usize], of);
        if self.kind(n) == FieldGet {
            let got = match self.class_type(self.ty[n - 1]) {
                Some(c) => Some(c),
                None => self.site_at(n - 1),
            };
            return match got {
                Some(c) => c,
                None => of,
            };
        }
        while class != NONE && !below(class) {
            class = self.classes[class as usize].outer
        }
        if class == NONE { of } else { class }
    }
    /// How the code of `class` reaches the object of the class `to` around it.
    fn shown_outer(&self, class: u32, to: u32, deep: u32) -> Option<Vec<u8>> {
        if deep == 0 {
            return None;
        }
        if class == to {
            return Some(b"this".to_vec());
        }
        let (mut last, mut next) = (class, self.classes[class as usize].outer);
        while next != to {
            (last, next) = (next, self.classes[next as usize].outer);
            if next == NONE {
                return None;
            }
        }
        // A constructor has it as a parameter.
        let given = last == class && (self.making != NONE || self.starting);
        let mut text = if given { None } else { self.shown_outer(class, last, deep - 1) }.unwrap_or_default();
        if !text.is_empty() {
            text.push(b'.')
        }
        text.extend_from_slice(b"this$");
        let mut levels = 0;
        while self.inner(next) {
            levels += 1;
            next = self.classes[next as usize].outer
        }
        text.extend_from_slice(&crate::num::integer(levels));
        Some(text)
    }
    /// The code that makes `n`, as the JVM describes it in the message about a null, with at most `deep`
    /// parts. `None` where it cannot say. The values of the nodes in `hidden` are in variables without names.
    fn describe(&self, n: usize, class: u32, deep: u32, hidden: &[(usize, u32)]) -> Option<Vec<u8>> {
        if deep == 0 {
            return None;
        }
        if let Some(place) = hidden_place(hidden, n) {
            return Some(unnamed(place));
        }
        let n = self.source_of(n);
        if let Some(Value::Int(v)) = self.value(n) {
            // Larger numbers come from a table that the message does not look into.
            return (v == v as i16 as i32).then(|| crate::num::integer(v as i64));
        }
        let name = |sym: u32| self.p.names.get(self.var(sym).name);
        let mut text = match self.kind(n) {
            LitNull => return Some(b"null".to_vec()),
            This => return self.shown_outer(class, self.level(n).unwrap_or(class), deep),
            Name | NameLv | FieldGet => {
                let s = self.sym[n];
                if s >= LENGTH {
                    return None;
                }
                if s & FIELD == 0 {
                    if self.locals[s as usize].class == class || has_u32(&self.inside, s) {
                        return Some(name(s).to_vec());
                    }
                    if self.making != NONE {
                        let held = &self.classes[class as usize].hidden;
                        let mut outer = 0;
                        for i in 0..held.len() {
                            if held[i].0 >= ORDINAL {
                                outer += 1;
                            }
                        }
                        let mut before = 0;
                        for i in 0..held.len() {
                            if held[i].0 == s {
                                break;
                            }
                            if held[i].0 < ORDINAL {
                                before += 1;
                            }
                        }
                        let place = outer + self.types_of(self.making).len() + before + 1;
                        return Some(join3(b"<parameter", &crate::num::integer(place as i64), b">"));
                    }
                    let mut text = if deep > 1 { b"this.val$".to_vec() } else { b"val$".to_vec() };
                    text.extend_from_slice(name(s));
                    return Some(text);
                }
                let f = &self.fields[(s & !FIELD) as usize];
                if self.kind(n - 1) == Super && self.p.tree.size(n - 1) > 1 {
                    if let Some(t) = self.site_at(n - 2) {
                        let mut text = self.shown_class(t);
                        text.extend_from_slice(b".access$001(");
                        if f.flags & STAT == 0 {
                            text.extend_from_slice(&self.shown_class(t));
                        }
                        text.push(b')');
                        return Some(text);
                    }
                }
                let mut text = if f.flags & STAT != 0 {
                    Some(self.shown_class(self.named_class(n, f.class, class)))
                } else if self.kind(n) == FieldGet {
                    if self.kind(n - 1) == Super {
                        self.shown_outer(class, self.level(n - 1).unwrap_or(class), deep - 1)
                    } else {
                        self.describe(n - 1, class, deep - 1, hidden)
                    }
                } else {
                    self.shown_outer(class, self.level(n).unwrap_or(class), deep - 1)
                };
                if let Some(t) = &mut text {
                    t.push(b'.')
                }
                let mut text = text.unwrap_or_default();
                text.extend_from_slice(name(s));
                return Some(text);
            }
            Index => match self.describe(self.p.tree.before(n - 1), class, deep - 1, hidden) {
                Some(t) => t,
                None => b"<array>".to_vec(),
            },
            Call => return Some(self.shown_method(self.sym[n], self.call_type(n, class))),
            Cast if self.ty[n - 1] >= T_NULL && !is_box(self.ty[n - 1]) => return Some(self.shown_unboxing(boxed(self.ty[n]))),
            Cast if self.ty[n] == unboxed(self.ty[n - 1]) || self.ty[n] == T_INT && unboxed(self.ty[n - 1]) < T_INT => {
                return self.describe_number(n - 1, class, deep, hidden);
            }
            Unary if self.p.toks.kind(self.tok(n)) == PLUS => return self.describe_number(n - 1, class, deep, hidden),
            PreInc | PostInc => {
                // A local `int` is counted in place; from elsewhere the old value is still known.
                let local = self.sym[n - 1] & FIELD == 0 && self.kind(n - 1) != Index;
                if if local { self.ty[n] == T_INT } else { self.kind(n) == PostInc } {
                    return self.describe(n - 1, class, deep, hidden);
                }
                return None;
            }
            AssignOp => {
                let l = self.p.tree.before(n - 1);
                let local = matches!(self.kind(l), Name | NameLv) && self.sym[l] & FIELD == 0;
                let small = matches!(self.value(n - 1), Some(Value::Int(v)) if v == v as i16 as i32);
                if local && self.ty[l] == T_INT && small && matches!(self.op(n), PLUS | MINUS) {
                    return self.describe(l, class, deep, hidden);
                }
                return None;
            }
            _ => return None,
        };
        text.push(b'[');
        match self.describe_number(n - 1, class, deep, hidden) {
            Some(d) => text.extend_from_slice(&d),
            None => text.extend_from_slice(b"..."),
        }
        text.push(b']');
        Some(text)
    }
    /// The same for a value that is used as a number.
    fn describe_number(&self, n: usize, class: u32, deep: u32, hidden: &[(usize, u32)]) -> Option<Vec<u8>> {
        if is_box(self.ty[n]) && hidden_place(hidden, n).is_none() {
            return Some(self.shown_unboxing(self.ty[n]));
        }
        self.describe(n, class, deep, hidden)
    }
}
fn hidden_place(hidden: &[(usize, u32)], n: usize) -> Option<u32> {
    for i in 0..hidden.len() {
        if hidden[i].0 == n {
            return Some(hidden[i].1);
        }
    }
    None
}
/// A variable that `javac` adds.
enum Hidden {
    Array,
    /// Also the index in an array.
    Iterator,
    /// The switch, including its cases.
    Text(usize),
}
fn join3(a: &[u8], b: &[u8], c: &[u8]) -> Vec<u8> {
    let mut out = Vec::with_capacity(a.len() + b.len() + c.len());
    out.extend_from_slice(a);
    out.extend_from_slice(b);
    out.extend_from_slice(c);
    out
}
/// How the JVM names a variable that has no name in the source.
fn unnamed(place: u32) -> Vec<u8> {
    join3(b"<local", &crate::num::integer(place as i64), b">")
}
/// The UTF-16 units of a text in UTF-8, in which half a character has its own form.
fn units(text: &[u8]) -> Vec<u16> {
    let mut out = Vec::with_capacity(text.len());
    let mut i = 0;
    let more = |i: usize| (text.get(i).copied().unwrap_or(0) & 63) as u32;
    while i < text.len() {
        let b = text[i] as u32;
        let (c, n) = match b {
            0..0x80 => (b, 1),
            0x80..0xe0 => ((b & 31) << 6 | more(i + 1), 2),
            0xe0..0xf0 => ((b & 15) << 12 | more(i + 1) << 6 | more(i + 2), 3),
            _ => ((b & 7) << 18 | more(i + 1) << 12 | more(i + 2) << 6 | more(i + 3), 4),
        };
        if c > 0xffff {
            out.push((0xd800 + (c - 0x10000 >> 10)) as u16);
            out.push((0xdc00 + (c & 0x3ff)) as u16);
        } else {
            out.push(c as u16)
        }
        i += n
    }
    out
}

impl Emitter<'_, '_, '_> {
    // ---- types ----

    /// The type of the objects that a method is called on.
    pub fn own_type(&mut self, m: u32) -> W {
        let class = self.c.methods[m as usize].class;
        SOLID | REF | self.s.types.heap(self.c, self.c.classes[class as usize].ty)
    }
    /// The type of the object a method gets.
    pub fn this_type(&mut self, m: u32) -> W {
        if self.l.indirect[m as usize] {
            SOLID | REF | self.s.types.class(self.c, OBJECT)
        } else {
            self.own_type(m)
        }
    }
    #[inline(never)]
    fn wasm_params(&mut self, m: u32) -> Vec<W> {
        let mut params: Vec<W> = self.c.types_of(m).to_vec();
        for i in 0..params.len() {
            params[i] = self.wasm(params[i])
        }
        params
    }
    fn result_type(&mut self, m: u32) -> W {
        if self.l.wide[m as usize] {
            REF | self.s.types.class(self.c, OBJECT)
        } else {
            self.wasm(self.c.methods[m as usize].ret)
        }
    }
    /// The parameters of a method, then its object, and its result.
    pub fn signature(&mut self, m: u32) -> (Vec<W>, Vec<W>) {
        let mut params = self.wasm_params(m);
        let x = &self.c.methods[m as usize];
        let (stat, ret) = (x.flags & STAT != 0, x.ret);
        if !stat {
            params.push(self.this_type(m))
        }
        let result = if ret == T_VOID { Vec::new() } else { alloc::vec![self.result_type(m)] };
        (params, result)
    }
    /// The arrays with the functions of the calls that reach many methods, one for each type of function. Engines can guess
    /// what `call_ref` calls, and put it in place of the call.
    pub fn tables(&mut self) {
        let mut all: Vec<(u32, Vec<u32>)> = Vec::new();
        let rows = core::mem::take(&mut self.l.rows);
        for i in 0..rows.len() {
            let (call, row) = &rows[i];
            let (params, result) = self.signature(row[0].1);
            let t = self.s.types.function(&params, &result);
            let span = row[row.len() - 1].0 - row[0].0;
            let mut k = 0;
            // Engines fill at most 10,000 places.
            while k < all.len() && (all[k].0 != t || all[k].1.len() as u32 + span >= 10_000) {
                k += 1
            }
            if k == all.len() {
                all.push((t, Vec::new()))
            }
            let table = &mut all[k].1;
            let mut offset = -(row[0].0 as i32);
            loop {
                let mut conflict = false;
                for j in 0..row.len() {
                    let (number, m) = row[j];
                    if !matches!(table.get((offset + number as i32) as usize), None | Some(&NONE)) && table[(offset + number as i32) as usize] != m {
                        conflict = true;
                        break;
                    }
                }
                if !conflict {
                    break;
                }
                offset += 1
            }
            for j in 0..row.len() {
                let (number, m) = row[j];
                let at = (offset + number as i32) as usize;
                if table.len() <= at {
                    table.resize(at + 1, NONE)
                }
                table[at] = m
            }
            (self.l.reach[*call].array, self.l.reach[*call].offset) = (k as u32, offset);
        }
        for i in 0..all.len() {
            let (t, table) = &all[i];
            let array = self.s.types.functions(*t);
            let mut code = Vec::new();
            value_type(&mut code, SOLID | REF | array);
            code.push(0);
            for j in 0..table.len() {
                // No call looks at the holes.
                let m = if table[j] == NONE { table[0] } else { table[j] };
                code.push(REF_FUNC);
                let f = self.index(self.l.method[m as usize]);
                unsigned(&mut code, f);
            }
            code.extend_from_slice(&[GC, ARRAY_NEW_FIXED]);
            unsigned(&mut code, array);
            unsigned(&mut code, table.len() as u32);
            code.push(END);
            self.s.globals.bytes.extend_from_slice(&code);
            let global = self.s.globals.next();
            self.arrays.push((*t, array, global));
        }
    }

    // ---- texts ----

    /// Where a text lies in memory: twice the number of its units, plus 1 if they take two bytes each,
    /// and the units.
    pub fn text_address(&mut self, text: &[u8]) -> (u32, u32, usize) {
        let id = self.s.constants.id(text) as usize;
        let all = units(text);
        if id == self.s.addresses.len() {
            let mut wide = false;
            for i in 0..all.len() {
                if all[i] > 255 {
                    wide = true;
                    break;
                }
            }
            let at = CONSTANTS + self.s.data.len() as u32;
            self.s.data.extend_from_slice(&((all.len() as u32) << 1 | wide as u32).to_le_bytes());
            for i in 0..all.len() {
                let b = all[i].to_le_bytes();
                self.s.data.extend_from_slice(if wide { &b } else { &b[..1] })
            }
            self.s.data.resize(self.s.data.len().next_multiple_of(4), 0);
            self.s.addresses.push(at);
            self.s.strings.push(NONE);
        }
        (self.s.addresses[id], all.len() as u32, id)
    }
    /// The global with a constant string. Its characters come out of memory when they are first read.
    pub fn string(&mut self, text: &[u8]) -> u32 {
        let (at, length, id) = self.text_address(text);
        if self.s.strings[id] == NONE {
            let string = self.s.types.class(self.c, 1);
            let mut code = Vec::new();
            value_type(&mut code, REF | SOLID | string);
            code.push(0);
            for v in [self.l.number[T_STRING as usize], 0] {
                code.push(I32_CONST);
                signed(&mut code, v as i32 as i64);
            }
            code.extend_from_slice(&[REF_NULL, NULLREF as u8]);
            for v in [length, at] {
                code.push(I32_CONST);
                signed(&mut code, v as i64);
            }
            code.extend_from_slice(&[GC, STRUCT_NEW]);
            unsigned(&mut code, string);
            code.push(END);
            self.s.globals.bytes.extend_from_slice(&code);
            self.s.strings[id] = self.s.globals.next();
        }
        self.s.strings[id]
    }
    /// Puts a constant string on the stack. In a program that calls `intern`, the first use of a constant asks
    /// there, too: a string with the same text may already be the one that everybody gets.
    pub fn literal(&mut self, text: &[u8]) {
        let g = self.string(text);
        if self.l.intern == NONE || self.class != NONE && self.c.classes[self.class as usize].library {
            return self.arg(GLOBAL_GET, g);
        }
        let w = self.wasm(T_STRING);
        let id = self.s.constants.id(text) as usize;
        if self.s.interned.len() <= id {
            self.s.interned.resize(id + 1, NONE)
        }
        if self.s.interned[id] == NONE {
            self.s.interned[id] = self.global(w, None)
        }
        let first = self.s.interned[id];
        self.arg(GLOBAL_GET, first);
        self.op(REF_IS_NULL);
        self.open(IF, EMPTY);
        self.arg(GLOBAL_GET, g);
        self.call_method(self.l.intern);
        self.arg(GLOBAL_SET, first);
        self.end();
        self.arg(GLOBAL_GET, first);
        self.op(REF_AS_NON_NULL);
    }
    /// Puts `n` on the stack as the string that `+` makes of it.
    pub fn text(&mut self, n: usize) {
        let t = self.c.ty[n];
        if let Some(v) = self.c.value(n) {
            let mut text = Vec::new();
            crate::fold::text(v, t, &self.c.p.values, &mut text);
            // The JDK takes it from its own table, without `intern`.
            let g = self.string(&text);
            return self.arg(GLOBAL_GET, g);
        }
        self.value(n);
        if t != T_STRING || self.c.kind(n) != Binary {
            self.to_text(t)
        }
    }
    pub fn to_text(&mut self, t: Ty) {
        let m = text_method(self.c, t);
        self.call_method(m)
    }
    /// A `switch` on a string, whose value is on the stack: by the hash, then by the text.
    pub fn choose_text(&mut self, switch: usize, empty: bool, cases: Vec<(usize, u32)>, label: u32, other: u32) {
        let n = self.c.p.tree.before_all(switch);
        let mut all: Vec<(i32, Vec<u8>, u32)> = Vec::new();
        for ci in 0..cases.len() {
            let (l, group) = cases[ci];
            if let Some(Value::Str(s)) = self.c.value(l) {
                let text = self.c.p.values.strings[s as usize].clone();
                let list = units(&text);
                let mut hash = 0i32;
                for i in 0..list.len() {
                    hash = hash.wrapping_mul(31).wrapping_add(list[i] as i32);
                }
                let (mut lo, mut hi) = (0, all.len());
                while lo < hi {
                    let mid = lo + (hi - lo) / 2;
                    if all[mid].0 <= hash { lo = mid + 1 } else { hi = mid }
                }
                let mut j = all.len();
                all.push((hash, text, group));
                while j > lo {
                    all.swap(j, j - 1);
                    j -= 1;
                }
            }
        }
        let w = self.wasm(T_STRING);
        let s = self.take(w);
        self.arg(LOCAL_TEE, s);
        if !self.c.never_null(n) {
            // The JVM sees a hidden variable here.
            if empty {
                self.null_exit(b"", b"")
            } else {
                let action = b"Cannot invoke \"String.hashCode()\"";
                let place = self.hidden(self.places, Hidden::Text(switch));
                self.null_place(action, &place);
            }
        }
        self.needed(Need::Hash);
        let hash = self.take(I32);
        self.arg(LOCAL_SET, hash);
        self.by_hash(s, hash, &all, label, other);
        self.give(I32, hash);
        self.give(w, s);
    }
    fn by_hash(&mut self, s: u32, hash: u32, cases: &[(i32, Vec<u8>, u32)], label: u32, other: u32) {
        let mut half = cases.len() / 2;
        while half > 0 && cases[half - 1].0 == cases[half].0 {
            half -= 1
        }
        if cases.len() > 3 && half > 0 {
            self.arg(LOCAL_GET, hash);
            self.int(cases[half].0);
            self.op(I32_LT_S);
            self.open(IF, EMPTY);
            self.by_hash(s, hash, &cases[..half], label, other);
            self.op(ELSE);
            self.by_hash(s, hash, &cases[half..], label, other);
            self.end();
            return;
        }
        for i in 0..cases.len() {
            let (h, text, group) = &cases[i];
            self.arg(LOCAL_GET, hash);
            self.int(*h);
            self.op(I32_EQ);
            self.open(IF, EMPTY);
            self.arg(LOCAL_GET, s);
            self.literal(text);
            self.needed(Need::Same);
            self.br(BR_IF, label - group);
            self.end();
        }
        self.br(BR, other);
    }

    // ---- failures ----

    /// The number of blocks to leave for this failure. Its place comes after the function's code.
    fn way_out(&mut self, c: Cold) -> u32 {
        // Most lines of the library are not in a trace.
        let line = if self.in_library() { self.c.library_line(self.mark) } else { NONE };
        let entry = (c, if line == 0 { self.c.nowhere() } else { self.mark });
        let mut i = self.cold.len();
        for j in 0..self.cold.len() {
            let x = &self.cold[j];
            if x.0 == entry.0 && (x.1 == entry.1 || line != NONE && self.c.library_line(x.1) == line) {
                i = j;
                break;
            }
        }
        if i == self.cold.len() {
            self.cold.push(entry)
        }
        self.depth - self.regions.base + i as u32
    }
    /// Takes a condition from the stack and fails if it is true.
    pub fn leave_if(&mut self, c: Cold) {
        let label = self.way_out(c);
        self.arg(BR_IF, label);
    }
    /// The code of a failure.
    pub fn fail(&mut self, c: &Cold) {
        let need = match *c {
            Cold::Null(action, reason) => {
                self.int(action as i32);
                self.int(reason as i32);
                Need::None
            }
            Cold::Index(index, raw) => {
                self.held(index);
                self.arg(LOCAL_GET, raw);
                self.gc(ARRAY_LEN, &[]);
                Need::Index
            }
            Cold::Size(n) => {
                self.arg(LOCAL_GET, n);
                Need::Size
            }
            Cold::Cast(object, name) => {
                self.arg(LOCAL_GET, object);
                self.int(name as i32);
                Need::Cast
            }
            Cold::Divide => Need::Divide,
        };
        self.needed(need);
        self.op(UNREACHABLE);
    }
    pub fn null_exit(&mut self, action: &[u8], reason: &[u8]) {
        let action = if action.is_empty() { 0 } else { self.text_address(action).0 };
        let reason = if reason.is_empty() { 0 } else { self.text_address(reason).0 };
        self.leave_if_null(Cold::Null(action, reason))
    }
    /// Fails if the value on the stack is null, and keeps it there.
    pub fn leave_if_null(&mut self, c: Cold) {
        let label = self.way_out(c);
        self.null_to(label)
    }
    /// The same for a variable that has no name in the source.
    fn null_place(&mut self, action: &[u8], place: &[u8]) {
        let reason = join3(b" because \"", place, b"\" is null");
        self.null_exit(action, &reason);
    }
    /// The name of a hidden variable. In a lambda the JVM knows the one that `javac` gives it.
    fn hidden(&self, place: u32, what: Hidden) -> Vec<u8> {
        let Some(from) = self.lambda else { return unnamed(place) };
        match what {
            Hidden::Array => b"arr$".to_vec(),
            Hidden::Iterator => b"i$".to_vec(),
            Hidden::Text(mut n) => {
                // Each `switch` on a text has two numbers. Those of a block that has ended are used again.
                let mut count = 0;
                while n > from {
                    n -= 1;
                    match self.c.kind(n) {
                        Block | LocalVar | LocalClass | Lambda | Body => n = n + 1 - self.c.p.tree.size(n),
                        Switch | SwitchExpr => {
                            let value = self.c.p.tree.before_all(n);
                            if self.c.ty[value] == T_STRING && value + 2 < n {
                                count += 2
                            }
                        }
                        _ => {}
                    }
                }
                join3(b"s", &crate::num::integer(count), b"$")
            }
        }
    }
    /// The value of `n` is on the stack. Fails if it is null, because of what is done with it.
    pub fn not_null(&mut self, n: usize, act: Act) {
        if self.c.never_null(n) {
            if !matches!(self.c.kind(n), This | New) && self.c.cst[n] == 0 {
                self.op(REF_AS_NON_NULL)
            }
            return;
        }
        let s = self.c.sym[n] as usize;
        if self.c.kind(n) == Name && self.fixed.get(s) == Some(&true) && !self.is_captured(s as u32) {
            let mut solid = false;
            for i in 0..self.solid.len() {
                if self.solid[i].0 == s {
                    solid = true;
                    break;
                }
            }
            if solid {
                if matches!(act, Act::Call(..)) {
                    self.op(REF_AS_NON_NULL)
                }
                return;
            }
            self.solid.push((s, self.depth));
        }
        let on_array = |start: &[u8], t: Ty| {
            let kind = match t {
                T_BYTE | T_BOOL => b"byte/boolean".as_slice(),
                T_NULL.. => b"object".as_slice(),
                _ => self.c.basic(t),
            };
            join3(start, kind, b" array")
        };
        let action = match act {
            Act::Read(f) => join3(b"Cannot read field \"", self.c.p.names.get(self.c.fields[f as usize].name), b"\""),
            Act::Assign(f) => join3(b"Cannot assign field \"", self.c.p.names.get(self.c.fields[f as usize].name), b"\""),
            Act::Load(t) => on_array(b"Cannot load from ", t),
            Act::Store(t) => on_array(b"Cannot store to ", t),
            Act::Throw => b"Cannot throw exception".to_vec(),
            Act::Length => b"Cannot read the array length".to_vec(),
            Act::Call(m, on) => join3(b"Cannot invoke \"", &self.c.shown_method(m, on), b"\""),
            Act::Unbox(t) => join3(b"Cannot invoke \"", &self.c.shown_unboxing(t), b"\""),
            Act::Known => return self.null_exit(b"", b""),
            Act::Sync => b"Cannot enter synchronized block".to_vec(),
        };
        let mut reason = Vec::new();
        if let Some(d) = self.c.describe(n, self.class, 5, &self.hidden) {
            let src = self.c.source_of(n);
            let call = self.c.kind(src) == Call || self.c.kind(src) == FieldGet && self.c.kind(src - 1) == Super && self.c.p.tree.size(src - 1) > 1;
            reason.extend_from_slice(if hidden_place(&self.hidden, n).is_none() && call {
                b" because the return value of \""
            } else {
                b" because \""
            });
            reason.extend_from_slice(&d);
            reason.extend_from_slice(b"\" is null");
        }
        self.null_exit(&action, &reason);
    }

    pub fn throw(&mut self, n: usize) {
        self.value(n);
        self.not_null(n, Act::Throw);
        self.arg(THROW, FAILED)
    }
    /// The box `n` of the type `t` is on the stack; leaves the value in it.
    pub fn unbox(&mut self, n: usize, t: Ty) {
        self.not_null(n, Act::Unbox(t));
        self.contents(t)
    }
    pub fn contents(&mut self, t: Ty) {
        let (class, name) = (self.c.class_type(t), self.c.p.names.id("value"));
        if let Some(c) = class {
            self.c.read(c)
        }
        for f in 0..self.c.fields.len() {
            if Some(self.c.fields[f].class) == class && self.c.fields[f].name == name {
                return self.get_field(f as u32);
            }
        }
    }

    // ---- values that are used later ----

    /// Is this a local variable or `this`, which no code in `until` changes?
    fn stays(&self, n: usize, until: &[usize]) -> Option<Held> {
        if self.c.kind(n) == This && self.c.level(n).is_none() {
            return Some(Held::Local(self.this));
        }
        if let Some(Value::Int(v)) = self.c.value(n) {
            return Some(Held::Const(v));
        }
        let s = self.c.sym[n];
        if !matches!(self.c.kind(n), Name | NameLv) || s & FIELD != 0 || self.is_captured(s) || self.c.cst[n] != 0 || self.c.casts(n) {
            return None;
        }
        for i in 0..until.len() {
            let u = until[i];
            let start = u + 1 - self.c.p.tree.size(u);
            let mut changed = false;
            for x in start..=u {
                match self.c.kind(x) {
                    Assign | AssignOp if self.c.sym[self.c.p.tree.before(x - 1)] == s => {
                        changed = true;
                        break;
                    }
                    PreInc | PostInc if self.c.sym[x - 1] == s => {
                        changed = true;
                        break;
                    }
                    _ => {}
                }
            }
            if changed {
                return None;
            }
        }
        Some(Held::Local(self.c.locals[s as usize].slot))
    }
    /// Works out `n` and keeps it while the code of `until` runs.
    fn hold(&mut self, n: usize, until: &[usize]) -> Held {
        if let Some(h) = self.stays(n, until) {
            return h;
        }
        self.value(n);
        let w = self.wasm(self.c.ty[n]);
        let t = self.take(w);
        self.arg(LOCAL_SET, t);
        Held::Temp(w, t)
    }
    fn hold_index(&mut self, n: usize, until: &[usize]) -> Held {
        if !is_box(self.c.ty[n]) {
            return self.hold(n, until);
        }
        self.value_as(n, T_INT);
        let t = self.take(I32);
        self.arg(LOCAL_SET, t);
        Held::Temp(I32, t)
    }
    /// `javac` turns `x.f++` and the like, for a box, into code that keeps `n`, a part of `x.f`, in a variable of
    /// its own, unless it is a literal or cannot change. Returns the place of that. It counts as a statement for the lines of a trace.
    fn hide(&mut self, n: usize) -> Option<u32> {
        let s = self.c.sym[n];
        let local = self.c.kind(n) == Name && s & FIELD == 0;
        if matches!(self.c.kind(n), This | LitInt | LitChar) || local && self.c.locals[s as usize].flags & FIN != 0 {
            return None;
        }
        self.mark = self.box_mark(n);
        self.places += 1;
        Some(self.places - 1)
    }
    fn held(&mut self, h: Held) {
        match h {
            Held::Local(l) | Held::Temp(_, l) => self.arg(LOCAL_GET, l),
            Held::Const(v) => self.int(v),
        }
    }
    fn release(&mut self, h: Held) {
        if let Held::Temp(w, l) = h {
            self.give(w, l)
        }
    }
    /// Is this a short expression that changes nothing and cannot fail? Then it does not matter whether a
    /// check comes before or after it.
    fn pure(&self, n: usize) -> bool {
        let c = &self.c;
        let (mut x, mut room) = (n + 1, 20);
        while x > n + 1 - c.p.tree.size(n) {
            x -= 1;
            room -= 1;
            if c.marks[x] & (BOX | UNBOX) != 0 || c.casts(x) {
                return false;
            }
            if let Some(v) = c.value(x) {
                // The first use of a constant can matter.
                if matches!(v, Value::Str(_)) && self.l.intern != NONE {
                    return false;
                }
                x = x + 1 - c.p.tree.size(x);
                continue;
            }
            let s = c.sym[x];
            let fine = match c.kind(x) {
                // The stored library has no nodes for these two.
                TyPrim => {
                    room += 1;
                    true
                }
                Name if !c.is_value(x) => {
                    room += 1;
                    true
                }
                Name | FieldGet => {
                    let own = c.kind(x) == Name || c.kind(x - 1) == This;
                    own && (s & FIELD == 0 || c.fields.get((s & !FIELD) as usize).is_some_and(|f| f.flags & STAT == 0))
                }
                Cast => primitive(c.ty[x]) && primitive(c.ty[x - 1]),
                Call => c.methods.get(s as usize).is_some_and(|m| {
                    let name = c.p.names.get(m.name);
                    m.flags & LATER != 0
                        && matches!(
                            name,
                            b"abs" | b"sqrt" | b"floor" | b"ceil" | b"nearest" | b"bits" | b"real" | b"min" | b"max" | b"zeros" | b"low" | b"ones"
                        )
                }),
                Args | LitNull | This | AndMark | OrMark | CondMark | CondElse | Cond | And | Or | Unary | BinShr | BinUshr | BinGe => true,
                Binary => c.ty[x] != T_STRING && !(matches!(c.op(x), SLASH | PERCENT) && may_throw(c, x)),
                _ => false,
            };
            if !fine || room == 0 {
                return false;
            }
        }
        true
    }

    // ---- objects ----

    /// What a constructor stores first, if nothing runs before it.
    pub fn known_first(&self, m: u32) -> Vec<(u32, usize)> {
        let x = &self.c.methods[m as usize];
        let quiet = x.call.is_none() && x.sup.is_none_or(|s| self.l.plain[self.c.methods[s as usize].class as usize]);
        if !quiet || !self.own_initializers(x.class).is_empty() {
            return Vec::new();
        }
        let first = self.c.stored_first(m);
        let mut out = Vec::new();
        for i in 0..first.len() {
            let k = first[i];
            if !self.pure(k.1) {
                break;
            }
            out.push(k)
        }
        out
    }
    /// The number of its class and the hidden hash, if it has one, of a new object.
    pub fn head(&mut self, class: u32) {
        self.int(self.l.number[self.c.classes[class as usize].ty as usize] as i32);
        if !self.s.types.is_packed(self.c, class) {
            self.int(0)
        }
    }
    /// A new object of the class, with its first values. Its constructor knows some more.
    pub fn allocate(&mut self, class: u32, known: &[(u32, usize)]) {
        self.head(class);
        self.first_values(class, known, 0)
    }
    /// The first values after the first `done`, and then the object.
    pub fn first_values(&mut self, class: u32, known: &[(u32, usize)], done: usize) {
        let own = self.c.classes[class as usize].hidden.clone();
        let mut fields = 0;
        let mut chain = Vec::new();
        let mut k = class;
        while k != NONE {
            chain.push(k);
            k = self.c.classes[k as usize].sup
        }
        while let Some(k) = chain.pop() {
            let early = self.set_early(k);
            let list: Vec<u32> = instance_fields(self.c, k);
            for fi in 0..list.len() {
                let f = list[fi];
                let ty = self.c.fields[f as usize].ty;
                fields += 1;
                if fields <= done {
                    continue;
                }
                let mut known_value = None;
                for j in 0..known.len() {
                    if known[j].0 == f {
                        known_value = Some(known[j].1);
                        break;
                    }
                }
                if let Some(v) = known_value {
                    self.value_as(v, ty)
                } else if has_u32(&early, f)
                    && let Some(v) = self.c.value(self.c.fields[f as usize].node - 1)
                {
                    self.constant(convert(v, ty))
                } else {
                    let mut at_local = None;
                    for j in 0..own.len() {
                        if own[j].1 == f {
                            at_local = Some(j);
                            break;
                        }
                    }
                    if let Some(i) = at_local {
                        self.arg(LOCAL_GET, i as u32)
                    } else {
                        let w = self.wasm(ty);
                        self.zero(w)
                    }
                }
            }
        }
        let t = self.s.types.class(self.c, class);
        self.gc(STRUCT_NEW, &[t]);
        // The engines' limit, less the two hidden fields.
        if fields > 9_998 {
            self.c.todo("an object with this many fields", self.c.classes[class as usize].node);
        }
    }
    /// The fields that `allocate` gives their constants, because no code can see them before that.
    fn set_early(&self, class: u32) -> Vec<u32> {
        let sup = self.c.classes[class as usize].sup;
        if sup == NONE || !self.l.plain[sup as usize] {
            return Vec::new();
        }
        let rest = initializers(self.c, class, false).len();
        let all = all_initializers(self.c, class, false);
        let mut out = Vec::new();
        for i in 0..all.len() - rest {
            if let Member::Field(f) = all[i] {
                out.push(f)
            }
        }
        out
    }
    /// The initializers that a constructor runs.
    pub fn own_initializers(&self, class: u32) -> Vec<Member> {
        let early = self.set_early(class).len();
        let all = all_initializers(self.c, class, false);
        let mut out = Vec::new();
        for i in early..all.len() {
            out.push(all[i])
        }
        out
    }
    /// The struct of an instance field and its place there.
    fn place(&mut self, f: u32) -> [u32; 2] {
        let class = self.c.fields[f as usize].class;
        if self.s.field[f as usize] == NONE {
            let mut at = 2 - self.s.types.is_packed(self.c, class) as u32;
            let mut k = self.c.classes[class as usize].sup;
            while k != NONE {
                at += instance_fields(self.c, k).len() as u32;
                k = self.c.classes[k as usize].sup
            }
            let fs = instance_fields(self.c, class);
            for i in 0..fs.len() {
                self.s.field[fs[i] as usize] = at + i as u32;
            }
        }
        [self.s.types.class(self.c, class), self.s.field[f as usize]]
    }
    pub fn set_field(&mut self, f: u32) {
        self.s.types.changed[f as usize] = true;
        let at = self.place(f);
        self.gc(STRUCT_SET, &at)
    }
    pub fn get_field(&mut self, f: u32) {
        let at = self.place(f);
        self.gc(reads(STRUCT_GET, self.c.fields[f as usize].ty), &at)
    }
    /// The object in front of a field: `None` for `this`.
    fn owner(&self, n: usize) -> Option<usize> {
        (self.c.kind(n) == FieldGet && !matches!(self.c.kind(n - 1), This | Super)).then(|| n - 1)
    }
    /// The node that says whose object the field `n` without an owner belongs to.
    fn this_of(&self, n: usize) -> usize {
        if self.c.kind(n) == FieldGet { n - 1 } else { n }
    }
    pub fn read_field(&mut self, n: usize, f: u32) {
        let v = &self.c.fields[f as usize];
        let (class, stat) = (v.class, v.flags & STAT != 0);
        let constant = self.c.constant(v.cst);
        if stat {
            if self.c.kind(n) == FieldGet && self.c.is_value(n - 1) {
                self.effect(n - 1)
            }
            if let Some(v) = constant {
                return self.constant(v);
            }
            self.first_use(class);
            let g = self.field(f);
            return self.arg(GLOBAL_GET, g);
        }
        let owner = self.owner(n);
        if let Some(v) = constant {
            if let Some(q) = owner
                && !self.c.never_null(q)
            {
                self.value(q);
                self.not_null(q, Act::Known);
                self.op(DROP);
            } else if let Some(q) = owner {
                self.effect(q)
            }
            return self.constant(v);
        }
        match owner {
            None => self.own_or_outer(self.this_of(n), false),
            Some(q) => {
                self.value(q);
                self.not_null(q, Act::Read(f));
            }
        }
        self.get_field(f);
    }
    pub fn length(&mut self, n: usize) {
        if let Some(raw) = self.kept_raw(n - 1, &[]) {
            self.arg(LOCAL_GET, raw);
            self.not_null(n - 1, Act::Length);
        } else {
            self.value(n - 1);
            self.not_null(n - 1, Act::Length);
            self.raw(self.c.ty[n - 1]);
        }
        self.gc(ARRAY_LEN, &[]);
    }
    pub fn create(&mut self, n: usize) {
        self.construct(n, self.c.sym[n], |e| e.arguments(n))
    }
    /// The same for the constructor `m`, with what puts its arguments on the stack. `n` can be a reference to it.
    #[inline(never)]
    pub fn construct(&mut self, n: usize, m: u32, arguments: impl FnOnce(&mut Self)) {
        let (class, direct, done) = self.constructor_start(n, m);
        arguments(self);
        if direct {
            return self.first_values(class, &[], done);
        }
        let f = self.l.create[m as usize];
        if f == NONE {
            self.c.todo("this combination", n);
            return;
        }
        self.call(f);
    }
    #[inline(never)]
    fn constructor_start(&mut self, n: usize, m: u32) -> (u32, bool, usize) {
        let class = self.c.methods[m as usize].class;
        self.first_use(class);
        let direct = self.l.direct[m as usize];
        if direct {
            self.head(class)
        }
        let count = self.c.classes[class as usize].hidden.len();
        let done = count + self.c.types_of(m).len();
        let object = if self.c.kind(n) == New { self.c.outer_object(n) } else { None };
        for i in 0..count {
            let what = self.c.classes[class as usize].hidden[i].0;
            match object {
                _ if what == NAME => {
                    let name = self.c.fields[self.c.constant_at(n) as usize].name;
                    let name = self.c.p.names.get(name).to_vec();
                    self.literal(&name)
                }
                _ if what == ORDINAL => {
                    let f = self.c.constant_at(n);
                    self.int((f - self.c.firsts(self.c.fields[f as usize].class).0) as i32)
                }
                _ if what == DECLARING => {
                    let e = if self.c.is_enum(class) { class } else { self.c.classes[class as usize].sup };
                    self.int(self.l.number[self.c.classes[e as usize].ty as usize] as i32)
                }
                Some(q) if what == ABOVE || what == OUTER && self.c.kind(n - 1) != Body => self.known_object(q),
                _ if what == OUTER => self.outer(self.c.holder(class, self.class)),
                _ => self.variable(what),
            }
        }
        (class, direct, done)
    }
    /// The value of `q`, which may not be null.
    pub fn known_object(&mut self, q: usize) {
        self.value(q);
        self.not_null(q, Act::Known)
    }
    /// Is this a variable of a method around the class?
    pub fn is_captured(&self, v: u32) -> bool {
        self.c.locals[v as usize].class != self.class && !has_u32(&self.c.inside, v)
    }
    /// The value of a local variable, which can be in a hidden field.
    pub fn variable(&mut self, v: u32) {
        if !self.is_captured(v) {
            return match self.start_of(v) {
                Some(x) => self.constant(x),
                None => self.arg(LOCAL_GET, self.c.locals[v as usize].slot),
            };
        }
        let mut class = self.class;
        self.arg(LOCAL_GET, self.this);
        while class != NONE {
            if let Some(f) = self.c.hidden_field(class, v) {
                return self.get_field(f);
            }
            class = self.step_out(class)
        }
    }
    /// The object of `class` is on the stack; puts the one of the class around in its place.
    fn step_out(&mut self, class: u32) -> u32 {
        let Some(f) = self.c.hidden_field(class, OUTER) else {
            self.c.todo("this combination", self.mark.min(self.c.p.tree.len() - 1));
            return NONE;
        };
        self.get_field(f);
        self.c.classes[class as usize].outer
    }
    /// The object of the class `to`, which is the one of this code or one around it.
    fn outer(&mut self, to: u32) {
        let mut class = self.class;
        self.arg(LOCAL_GET, self.this);
        while class != NONE && class != to {
            class = self.step_out(class)
        }
    }
    /// The object that the name, call or `this` at `n` means; `solid` if its type must say that it is not null.
    pub fn own_or_outer(&mut self, n: usize, solid: bool) {
        match self.c.level(n) {
            None => self.arg(LOCAL_GET, self.this),
            Some(class) => {
                self.outer(class);
                if solid {
                    self.op(REF_AS_NON_NULL)
                }
            }
        }
    }
    /// Gives the hidden fields of the superclass `above` their values, before its constructor runs. `q` is the outer
    /// object that `q.super(...)` names.
    pub fn supers(&mut self, above: u32, q: Option<usize>) {
        let hidden = self.c.classes[above as usize].hidden.clone();
        for i in 0..hidden.len() {
            let (what, f) = hidden[i];
            if matches!(what, NAME | ORDINAL | DECLARING) {
                continue;
            }
            self.arg(LOCAL_GET, self.this);
            if let (OUTER, Some(q)) = (what, q) {
                self.known_object(q)
            } else if what != OUTER {
                self.variable(what)
            } else if let Some(own) = self.c.hidden_field(self.class, ABOVE) {
                self.arg(LOCAL_GET, self.this);
                self.get_field(own)
            } else {
                self.outer(self.c.holder(above, self.c.classes[self.class as usize].outer))
            }
            self.set_field(f)
        }
    }
    /// Puts the arguments of a call or `new` on the stack.
    fn arguments(&mut self, n: usize) {
        let args = self.children(self.c.args_of(n));
        let types = self.c.types_of(self.c.sym[n]).to_vec();
        let spread = self.c.spread(n);
        let count = spread.map_or(args.len(), |s| s.0);
        let count = count.min(args.len()).min(types.len());
        for i in 0..count {
            self.value_as(args[i], types[i])
        }
        if let Some((_, t)) = spread {
            self.filled(t, &args[count..])
        }
    }

    // ---- calls ----

    pub fn invoke(&mut self, n: usize) {
        let m = self.c.sym[n];
        let args = self.children(n - 1);
        let target = self.c.target(n, self.class);
        let mut q = match self.c.qualifier_of(n) {
            Some(q) if self.c.is_value(q) && self.c.kind(q) != Super => Some(q),
            _ => None,
        };
        if self.c.is_constructor_call(n) && self.c.methods[m as usize].class != self.class {
            self.supers(self.c.methods[m as usize].class, q.take())
        }
        if let Target::Static(m) = target {
            if let Some(q) = q {
                self.effect(q)
            }
            self.arguments(n);
            let native = self.c.methods[m as usize].flags & LATER != 0 && self.c.classes[self.c.methods[m as usize].class as usize].library;
            if native {
                return self.built_in(m);
            }
            self.mark = self.c.tok(n - 1);
            self.first_use(self.c.methods[m as usize].class);
            return match self.small(m) {
                Some(value) => self.inline(m, value),
                None => self.call_method(m),
            };
        }
        // The object goes last, because Java looks at it after the arguments. A constant can wait, unless its first use
        // matters.
        let none = args.is_empty() && self.c.spread(n).is_none();
        let object = match q {
            Some(q) if !none && (self.c.value(q).is_none() || self.l.intern != NONE) => Some((q, self.hold(q, &args))),
            Some(_) if !none => None,
            Some(q) => {
                self.value(q);
                None
            }
            None => None,
        };
        self.arguments(n);
        self.mark = self.c.tok(n - 1);
        let mut on = self.class;
        if let Some(q) = q {
            if let Some((_, h)) = object {
                self.held(h);
                self.release(h);
            } else if !none {
                self.value(q)
            }
            on = self.c.class_type(self.c.ty[q]).unwrap_or(OBJECT);
            // What was in a local may be null for the validator, although it never is.
            if object.is_some_and(|o| matches!(o.1, Held::Temp(..))) && self.c.never_null(q) {
                self.op(REF_AS_NON_NULL)
            }
            self.not_null(q, Act::Call(m, self.c.ty[q]));
        } else {
            // `Outer.super.m()`
            let at = match self.c.qualifier_of(n) {
                Some(q) if self.c.kind(q) == Super => q,
                _ => n,
            };
            self.own_or_outer(at, true);
            on = self.c.level(at).unwrap_or(on)
        }
        self.on_object(target, m, on)
    }
    /// Calls what `m` means for the object on the stack, which is of the class `on`. The arguments lie below it.
    pub fn on_object(&mut self, target: Target, m: u32, on: u32) {
        match target {
            Target::Copy(t) => {
                let f = self.l.find(Func::Clone(t));
                self.call(f)
            }
            Target::Exact(m) if self.c.methods[m as usize].name == self.c.words.init && self.l.plain[self.c.methods[m as usize].class as usize] => {
                for _ in 0..=self.c.types_of(m).len() {
                    self.op(DROP)
                }
            }
            Target::Exact(to) => self.exact(m, to, on),
            Target::Virtual(_, class) => self.dispatch(m, class),
            Target::Static(_) => {}
        }
    }
    /// Calls `to`, found through `m`, on the object of the class `on` on the stack.
    pub fn exact(&mut self, m: u32, to: u32, on: u32) {
        let small = self.small(to);
        let w = if small.is_some() { self.own_type(to) } else { self.this_type(to) };
        let lowest = |class: u32| self.l.lowest[self.c.classes[class as usize].ty as usize];
        let (on, class) = (lowest(on), lowest(self.c.methods[to as usize].class));
        if (small.is_some() || !self.l.indirect[to as usize]) && on != NONE && (class == NONE || !has_u32(&self.c.above[on as usize], class)) {
            self.gc(REF_CAST, &[w & !(REF | SOLID)]);
        }
        if let Some(value) = small {
            return self.inline(to, value);
        }
        self.call_method(to);
        self.narrow(to, m);
    }
    /// The value that a method returns, if that is all it does and it cannot fail. Such a method needs no
    /// call, because no stack trace can show it.
    fn small(&self, m: u32) -> Option<usize> {
        let body = self.c.methods[m as usize].body?;
        let only = self.c.kind(body - 1) == Return && self.c.p.tree.size(body) == self.c.p.tree.size(body - 1) + 2;
        (only && (self.pure(body - 2) || self.fresh(body - 2))).then_some(body - 2)
    }
    /// Is this a new object that is made without a call, from values that cannot fail?
    fn fresh(&self, n: usize) -> bool {
        let m = self.c.sym[n];
        self.c.kind(n) == New && self.l.direct[m as usize] && {
            let class = self.c.methods[m as usize].class as usize;
            let args = self.children(self.c.args_of(n));
            let mut ok = self.c.classes[class].hidden.is_empty() && self.l.first[class] == NONE;
            for i in 0..args.len() {
                if ok && !self.pure(args[i]) {
                    ok = false;
                }
            }
            ok
        }
    }
    /// Works out the `value` that a method returns. Its arguments, and then its object, are on the stack.
    fn inline(&mut self, m: u32, value: usize) {
        let mut types: Vec<W> = self.c.types_of(m).to_vec();
        for i in 0..types.len() {
            types[i] = self.wasm(types[i])
        }
        let x = &self.c.methods[m as usize];
        let (class, ret) = (x.class, x.ret);
        if x.flags & STAT == 0 {
            let own = self.own_type(m);
            // Not solid, so that `empty` can empty it. A text has nothing else in it that would stay with it.
            types.push(if self.c.classes[class as usize].ty == T_STRING { own } else { own & !SOLID })
        }
        let mut locals = Vec::with_capacity(types.len());
        for i in 0..types.len() {
            locals.push(self.take(types[i]))
        }
        let mut i = locals.len();
        while i > 0 {
            i -= 1;
            self.arg(LOCAL_SET, locals[i])
        }
        let params = self.c.parameters(m);
        let count = params.len().min(locals.len());
        for i in 0..count {
            self.c.locals[params[i]].slot = locals[i]
        }
        let outer = (self.class, self.this, self.mark);
        self.class = class;
        self.this = if locals.is_empty() { 0 } else { locals[locals.len() - 1] };
        self.value_as(value, ret);
        (self.class, self.this, self.mark) = outer;
        let count = types.len().min(locals.len());
        for i in 0..count {
            self.give(types[i], locals[i])
        }
    }
    /// The result of `from` is on the stack; the caller expects that of `m`.
    fn narrow(&mut self, from: u32, m: u32) {
        let ret = self.c.methods[m as usize].ret;
        if ret > T_NULL && self.l.wide[from as usize] {
            let object = REF | self.s.types.class(self.c, OBJECT);
            let w = self.wasm(ret);
            if w != object {
                self.gc(REF_CAST_NULL, &[w & !REF])
            }
        }
    }
    /// Calls the method that `m` means for the object on the stack.
    pub fn dispatch(&mut self, m: u32, class: u32) {
        let (groups, array, offset) = match self.l.reached(m, class) {
            Some(r) => (r.groups.clone(), r.array, r.offset),
            None => {
                self.c.todo("this combination", self.mark.min(self.c.p.tree.len() - 1));
                return;
            }
        };
        if groups.is_empty() {
            // There is no object that this could be called on.
            return self.op(UNREACHABLE);
        }
        if let [(_, to)] = groups[..] {
            return self.exact(m, to, class);
        }
        let on = REF | self.s.types.heap(self.c, self.c.classes[class as usize].ty);
        let object = self.s.types.class(self.c, OBJECT);
        let this = self.take(on);
        self.arg(LOCAL_TEE, this);
        if array != NONE {
            let to = groups[0].1;
            let (t, array, global) = self.arrays[array as usize];
            self.op(REF_AS_NON_NULL);
            self.arg(GLOBAL_GET, global);
            self.arg(LOCAL_GET, this);
            self.gc(STRUCT_GET, &[object, 0]);
            if offset != 0 {
                self.int(offset);
                self.op(I32_ADD);
            }
            self.gc(ARRAY_GET, &[array]);
            self.site();
            self.arg(CALL_REF, t);
            self.give(on, this);
            return self.narrow(to, m);
        }
        self.op(REF_AS_NON_NULL);
        let number = self.take(I32);
        self.arg(LOCAL_GET, this);
        self.gc(STRUCT_GET, &[object, 0]);
        self.arg(LOCAL_SET, number);
        self.give(on, this);
        let mut params = self.wasm_params(m);
        params.push(on | SOLID);
        let ret = self.c.methods[m as usize].ret;
        let result = if ret == T_VOID { Vec::new() } else { alloc::vec![self.wasm(ret)] };
        let t = BY_TYPE | self.s.types.function(&params, &result);
        for i in 0..groups.len() {
            let to = groups[i].1;
            if i + 1 < groups.len() {
                let next = groups[i + 1].0;
                self.arg(LOCAL_GET, number);
                self.int(next as i32);
                self.op(I32_LT_U);
                self.open(IF, t);
                self.exact(m, to, class);
                self.op(ELSE);
            } else {
                self.exact(m, to, class)
            }
        }
        for _ in 1..groups.len() {
            self.end()
        }
        self.give(I32, number);
    }

    // ---- casts and type tests ----

    /// The groups of class numbers whose objects are of type `t`: the first and the one after the last.
    fn numbers_of(&self, t: Ty) -> Vec<(u32, u32)> {
        let mut all: Vec<(u32, u32)> = Vec::new();
        for i in 0..self.l.order.len() {
            if self.c.is_a(self.l.order[i], t) {
                match all.last_mut() {
                    Some(l) if l.1 == i as u32 => l.1 += 1,
                    _ => all.push((i as u32, i as u32 + 1)),
                }
            }
        }
        all
    }
    /// Puts on the stack whether the class number in a local is one of type `t`.
    fn is_one_of(&mut self, t: Ty, number: u32) {
        let groups = self.numbers_of(t);
        if groups.len() > 3 {
            let at = CONSTANTS + self.s.data.len() as u32;
            for i in 0..self.l.order.len() as u32 {
                let mut inside = false;
                for j in 0..groups.len() {
                    let g = groups[j];
                    if g.0 <= i && i < g.1 {
                        inside = true;
                        break;
                    }
                }
                self.s.data.push(inside as u8)
            }
            self.s.data.resize(self.s.data.len().next_multiple_of(4), 0);
            self.arg(LOCAL_GET, number);
            self.code.extend_from_slice(&[I32_LOAD8_U, 0]);
            return unsigned(&mut self.code, at);
        }
        if groups.is_empty() {
            self.int(0)
        }
        for i in 0..groups.len() {
            let (from, to) = groups[i];
            self.arg(LOCAL_GET, number);
            self.int(from as i32);
            if to - from == 1 {
                self.op(I32_EQ);
            } else {
                self.op(I32_SUB);
                self.int((to - from) as i32);
                self.op(I32_LT_U);
            }
            if i > 0 {
                self.op(I32_OR)
            }
        }
    }
    /// Reads the class number of the object in a local.
    fn class_number(&mut self, object: u32) -> u32 {
        let number = self.take(I32);
        let t = self.s.types.class(self.c, OBJECT);
        self.arg(LOCAL_GET, object);
        self.gc(STRUCT_GET, &[t, 0]);
        self.arg(LOCAL_SET, number);
        number
    }
    pub fn test_function(&mut self, t: Ty) {
        self.arg(LOCAL_GET, 0);
        self.op(REF_IS_NULL);
        self.open(IF, EMPTY);
        self.int(0);
        self.op(RETURN);
        self.end();
        let number = self.class_number(0);
        self.is_one_of(t, number);
    }
    /// The struct type to test for, unless the class number has to tell.
    fn struct_for(&mut self, t: Ty) -> Option<u32> {
        self.l.whole[t as usize].then(|| self.s.types.heap(self.c, t))
    }
    pub fn instance_of(&mut self, n: usize) {
        let (q, t) = (self.c.p.tree.before(n - 1), self.c.ty[n - 1]);
        if self.c.kind(n - 1) == RecPat {
            return self.is_record_like(q, n - 1);
        }
        let v = if self.c.kind(n - 1) == TypePat { self.c.sym[n - 1] } else { NONE };
        // `javac` puts all but a local variable into a hidden one first.
        let hidden = v != NONE && !(self.c.kind(q) == Name && self.c.sym[q] & FIELD == 0);
        if hidden {
            self.mark = self.c.tok(n);
            self.places += 1
        }
        self.value(q);
        if hidden {
            self.places -= 1
        }
        let from = self.wasm(self.c.ty[q]);
        let object = if v == NONE { NONE } else { self.take(from) };
        if v != NONE {
            self.arg(LOCAL_TEE, object)
        }
        if self.c.is_a(self.c.ty[q], t) {
            self.op(REF_IS_NULL);
            self.op(I32_EQZ);
        } else {
            self.is_of(t)
        }
        if v == NONE {
            return;
        }
        // The variable keeps its old value if the object does not fit; nothing reads it then.
        self.open(IF, I32);
        self.arg(LOCAL_GET, object);
        let to = self.wasm(t);
        if to != from && !self.c.is_a(self.c.ty[q], t) {
            self.gc(REF_CAST_NULL, &[to & !REF])
        }
        self.arg(LOCAL_SET, self.c.locals[v as usize].slot);
        self.set_raw(v as usize);
        self.int(1);
        self.op(ELSE);
        self.int(0);
        self.end();
        self.give(from, object)
    }
    /// Is the object on the stack of the type `t`?
    pub fn is_of(&mut self, t: Ty) {
        if let Some(w) = self.struct_for(t) {
            self.gc(REF_TEST, &[w])
        } else {
            self.call(self.l.test[t as usize])
        }
    }
    pub fn cast(&mut self, n: usize) {
        let (from, ty) = (self.c.ty[n - 1], self.c.kept(n));
        let to = boxed(ty);
        let mut types = self.c.cast_types(n);
        // A lambda is of all the types.
        if types.is_empty() && self.c.is_a(from, to) || self.c.is_function(n - 1) {
            return self.value_as(n - 1, to);
        }
        // `(A & B & C) x`: `javac` looks at the later types first.
        types.push(to);
        self.cast_from(from, types[0], |e| e.value(n - 1));
        for i in 0..types.len().saturating_sub(1) {
            self.recast(types[i], types[i + 1])
        }
        if to != ty {
            self.mark = self.box_mark(n - 1);
            self.unbox(n - 1, to)
        }
    }
    /// The value of the variable or element `l` is on the stack, as it is kept.
    fn loaded(&mut self, l: usize) {
        if self.c.casts(l) {
            self.recast(self.c.kept(l), self.c.ty[l])
        }
    }
    /// The same as `cast_from` for a value that is on the stack.
    pub fn recast(&mut self, from: Ty, to: Ty) {
        let w = self.wasm(from);
        let object = self.take(w);
        self.arg(LOCAL_SET, object);
        self.cast_from(from, to, |e| e.arg(LOCAL_GET, object));
        self.give(w, object)
    }
    /// Checks that the object which `value` puts on the stack, a `from`, is a `to`.
    #[inline(never)]
    pub fn cast_from(&mut self, from: Ty, to: Ty, value: impl FnOnce(&mut Self)) {
        if self.c.is_a(from, to) {
            return value(self);
        }
        let name = self.c.runtime_name(to);
        let name = self.text_address(&name).0;
        let w = self.wasm(from);
        let object = self.take(w);
        if let Some(s) = self.struct_for(to) {
            let ok = self.open(BLOCK, REF | s);
            value(self);
            let label = self.depth - ok;
            let source = self.s.types.class(self.c, OBJECT);
            self.gc(BR_ON_CAST, &[3, label, source, s]);
            self.int(name as i32);
            self.needed(Need::Cast);
            self.op(UNREACHABLE);
            self.end();
        } else {
            value(self);
            self.arg(LOCAL_TEE, object);
            self.op(REF_IS_NULL);
            self.arg(LOCAL_GET, object);
            self.call(self.l.test[to as usize]);
            self.op(I32_OR);
            self.op(I32_EQZ);
            self.leave_if(Cold::Cast(object, name));
            self.arg(LOCAL_GET, object);
            let t = self.wasm(to);
            if t != REF | self.s.types.class(self.c, OBJECT) {
                self.gc(REF_CAST_NULL, &[t & !REF])
            }
        }
        self.give(w, object)
    }

    // ---- arrays ----

    /// The type of a variable with the raw array of a Java array of type `t`.
    pub fn raw_type(&mut self, t: Ty) -> W {
        REF | self.s.types.raw(storage(self.c.element(t)))
    }
    /// The array variable `v` has a new value; keeps its raw array, too, if that is worth it.
    pub fn set_raw(&mut self, v: usize) {
        let raw = self.raws[v];
        if raw != NONE {
            self.zero(NULLREF);
            self.arg(LOCAL_SET, raw);
            let end = self.open(BLOCK, EMPTY);
            self.arg(LOCAL_GET, self.c.locals[v].slot);
            self.br(BR_ON_NULL, end);
            self.raw(self.c.locals[v].ty);
            self.arg(LOCAL_SET, raw);
            self.end();
        }
    }
    /// The local with the raw array of `n`, if `n` is a variable that has one and that no code in `until`
    /// changes.
    fn kept_raw(&self, n: usize, until: &[usize]) -> Option<u32> {
        let raw = *self.raws.get(self.c.sym[n] as usize)?;
        (self.c.kind(n) == Name && raw != NONE && self.stays(n, until).is_some()).then_some(raw)
    }
    /// The array of arrays and the index of the row `n`, if these are variables.
    fn row_of(&self, n: usize) -> Option<(u32, (u32, i32))> {
        if self.c.kind(n) != Index {
            return None;
        }
        let a = self.c.p.tree.before(n - 1);
        let whole = self.c.kind(a) == Name && self.c.sym[a] & FIELD == 0 && !self.c.casts(a) && !self.c.casts(n);
        if whole { Some((self.c.sym[a], self.sum(n - 1)?)) } else { None }
    }
    /// The local with the raw array of the row `n`, if a loop around keeps it. Without a row there, `again` has the code
    /// that fails as Java does. That code does not come back: an engine would not find out much about a loop where
    /// the two ways meet again.
    fn kept_row(&mut self, n: usize, again: impl FnOnce(&mut Self)) -> Option<u32> {
        let (a, i) = self.row_of(n)?;
        let raw = self.rows.iter().find(|r| (r.0, r.1) == (a, i))?.2;
        self.arg(LOCAL_GET, raw);
        self.op(REF_IS_NULL);
        self.open(IF, EMPTY);
        let (rows, mark) = (core::mem::take(&mut self.rows), self.mark);
        again(self);
        (self.rows, self.mark) = (rows, mark);
        self.op(UNREACHABLE);
        self.end();
        Some(raw)
    }
    /// Finds the rows that the loop `n` uses and does not change, and gives each a local.
    pub fn keep_rows(&mut self, n: usize) {
        let (mut found, mut changed) = (Vec::new(), Vec::new());
        for x in self.c.code_of(n) {
            match self.c.kind(x) {
                Index => found.push(self.c.p.tree.before(x - 1)),
                VarDecl | Param | TypePat => changed.push(self.c.sym[x]),
                PreInc | PostInc => changed.push(self.c.sym[x - 1]),
                Assign | AssignOp => {
                    let l = self.c.p.tree.before(x - 1);
                    if self.c.kind(l) == Index && self.c.ty[l] > T_NULL || self.c.ty[l] == T_STRING {
                        return;
                    }
                    changed.push(self.c.sym[l])
                }
                // Code that could change a row: of the program, or called with its objects.
                Call => {
                    let m = &self.c.methods[self.c.sym[x] as usize];
                    let class = &self.c.classes[m.class as usize];
                    let simple = |t: &Ty| primitive(*t) || *t == T_STRING;
                    if !(class.library && (m.flags & STAT != 0 || class.ty == T_STRING) && self.c.types_of(self.c.sym[x]).iter().all(simple)) {
                        return;
                    }
                }
                ForEach if self.c.element(self.c.ty[self.children(x)[1]]) == ERR => return,
                Binary if self.c.ty[x] == T_STRING => return,
                New | RecPat | Try | SwitchExpr | Lambda => return,
                Name | NameLv | FieldGet if self.c.sym[x] & FIELD != 0 && self.c.sym[x] < LENGTH => {
                    let class = self.c.fields[(self.c.sym[x] & !FIELD) as usize].class;
                    if class != self.class && self.l.first[class as usize] != NONE {
                        return;
                    }
                }
                _ => {}
            }
        }
        for x in found {
            let Some((a, i)) = self.row_of(x) else { continue };
            if changed.contains(&a) || changed.contains(&i.0) || self.rows.iter().any(|r| (r.0, r.1) == (a, i)) {
                continue;
            }
            let w = self.raw_type(self.c.ty[x]);
            let local = self.take(w);
            self.zero(NULLREF);
            self.arg(LOCAL_SET, local);
            self.scope.push((w, local));
            self.rows.push((a, i, local));
            self.find_row(self.c.ty[x], (a, i), local)
        }
    }
    /// Puts the raw array of a row of type `t` in `local`, if there is one.
    fn find_row(&mut self, t: Ty, (a, (i, d)): (u32, (u32, i32)), local: u32) {
        let whole = self.c.locals[a as usize].ty;
        let w = self.raw_type(whole);
        let (all, at) = (self.take(w), self.take(I32));
        let end = self.open(BLOCK, EMPTY);
        self.variable(a);
        self.br(BR_ON_NULL, end);
        self.raw(whole);
        self.arg(LOCAL_TEE, all);
        self.gc(ARRAY_LEN, &[]);
        self.int(d);
        if i != NONE {
            self.variable(i);
            self.op(I32_ADD)
        }
        self.arg(LOCAL_TEE, at);
        self.op(I32_LE_U);
        self.br(BR_IF, end);
        self.arg(LOCAL_GET, all);
        self.arg(LOCAL_GET, at);
        self.load(t);
        self.br(BR_ON_NULL, end);
        self.raw(t);
        self.arg(LOCAL_SET, local);
        self.end();
        self.give(w, all);
        self.give(I32, at)
    }
    /// Goes from the Java array on the stack, of type `t`, to its raw array.
    fn raw(&mut self, t: Ty) {
        let a = self.s.types.array(self.c, storage(self.c.element(t)));
        self.gc(STRUCT_GET, &[a, 2]);
    }
    /// Makes a Java array of type `t` around what `raw` puts on the stack.
    pub fn around(&mut self, t: Ty, raw: impl FnOnce(&mut Self, u32)) {
        let (s, r) = self.start_array(t);
        raw(self, r);
        self.end_array(s)
    }
    #[inline(never)]
    fn start_array(&mut self, t: Ty) -> (Store, u32) {
        let s = storage(self.c.element(t));
        self.int(self.l.number[t as usize] as i32);
        self.int(0);
        (s, self.s.types.raw(s))
    }
    #[inline(never)]
    fn end_array(&mut self, s: Store) {
        let a = self.s.types.array(self.c, s);
        self.gc(STRUCT_NEW, &[a]);
    }
    /// An array of type `t` with the size on the stack, which is not negative.
    pub fn new_array(&mut self, t: Ty) {
        let size = self.take(I32);
        self.arg(LOCAL_SET, size);
        self.around(t, |e, raw| {
            e.arg(LOCAL_GET, size);
            e.gc(ARRAY_NEW_DEFAULT, &[raw]);
        });
        self.give(I32, size);
    }
    /// The longest array of type `t` that engines can make: about a gigabyte.
    fn longest(&self, t: Ty) -> i32 {
        let bytes = match self.c.element(t) {
            T_BOOL | T_BYTE => 1,
            T_SHORT | T_CHAR => 2,
            T_INT | T_FLOAT => 4,
            _ => 8,
        };
        (1 << 30) / bytes - 100
    }
    pub fn check_size(&mut self, size: u32, t: Ty) {
        self.int(self.longest(t));
        self.arg(LOCAL_GET, size);
        self.op(I32_LT_U);
        self.leave_if(Cold::Size(size));
    }
    pub fn array_value(&mut self, n: usize) {
        let t = self.c.ty[n];
        let kids = self.children(n);
        if self.c.kind(n) == ArrayInit {
            return self.filled(t, &kids);
        }
        let mut sizes: Vec<usize> = Vec::new();
        for i in 0..kids.len() {
            let k = kids[i];
            if self.c.kind(k) == DimExpr {
                sizes.push(k)
            }
        }
        if sizes.is_empty() {
            return self.array_value(n - 1);
        }
        for i in 0..sizes.len() {
            self.value_as(sizes[i] - 1, T_INT)
        }
        if sizes.len() > 1 {
            let f = self.l.find(Func::Array(t, sizes.len() as u32));
            return self.call(f);
        }
        if matches!(self.c.value(sizes[0] - 1), Some(Value::Int(n)) if n >= 0 && n <= self.longest(t)) {
            return self.new_array(t);
        }
        let size = self.take(I32);
        self.arg(LOCAL_SET, size);
        self.check_size(size, t);
        self.around(t, |e, raw| {
            e.arg(LOCAL_GET, size);
            e.gc(ARRAY_NEW_DEFAULT, &[raw]);
        });
        self.give(I32, size);
    }
    /// An array of type `t` with these elements.
    fn filled(&mut self, t: Ty, values: &[usize]) {
        let of = self.c.element(t);
        let put = |e: &mut Self, v: usize| {
            if e.c.kind(v) == ArrayInit { e.array_value(v) } else { e.value_as(v, of) }
        };
        let mut all_values = values.len() > 32 && primitive(of);
        if all_values {
            for i in 0..values.len() {
                if self.c.value(values[i]).is_none() {
                    all_values = false;
                    break;
                }
            }
        }
        if all_values {
            let from = self.s.values.len() as u32;
            for i in 0..values.len() {
                let Some(v) = self.c.value(values[i]) else { continue };
                let size = [1, 2, 4, 8, 4, 8][storage(of)];
                let bytes = match convert(v, of) {
                    Value::Int(i) => i as i64 as u64,
                    Value::Long(i) => i as u64,
                    Value::Float(f) => f.to_bits() as u64,
                    Value::Double(d) => d.to_bits(),
                    Value::Str(_) => 0,
                };
                self.s.values.extend_from_slice(&bytes.to_le_bytes()[..size]);
            }
            return self.around(t, |e, raw| {
                e.int(from as i32);
                e.int(values.len() as i32);
                e.gc(ARRAY_NEW_DATA, &[raw, 1]);
            });
        }
        if values.len() <= 1000 {
            return self.around(t, |e, raw| {
                for i in 0..values.len() {
                    put(e, values[i])
                }
                e.gc(ARRAY_NEW_FIXED, &[raw, values.len() as u32]);
            });
        }
        let r = self.s.types.raw(storage(of));
        let data = self.take(REF | r);
        self.int(values.len() as i32);
        self.gc(ARRAY_NEW_DEFAULT, &[r]);
        self.arg(LOCAL_SET, data);
        for i in 0..values.len() {
            self.arg(LOCAL_GET, data);
            self.int(i as i32);
            put(self, values[i]);
            self.gc(ARRAY_SET, &[r]);
        }
        self.around(t, |e, _| {
            e.arg(LOCAL_GET, data);
            e.op(REF_AS_NON_NULL);
        });
        self.give(REF | r, data);
    }
    pub fn array_function(&mut self, t: Ty, dims: u32) {
        // The JDK refuses a size at once if it is negative or above its own limit, which an array without elements
        // hides for the arrays in it.
        let most = self.take(I32);
        self.int(2147483645);
        self.arg(LOCAL_SET, most);
        for i in 0..dims {
            self.arg(LOCAL_GET, most);
            self.arg(LOCAL_GET, i);
            self.op(I32_LT_U);
            self.leave_if(Cold::Size(i));
            self.int(i32::MAX);
            self.arg(LOCAL_GET, most);
            self.arg(LOCAL_GET, i);
            self.op(I32_EQZ);
            self.op(SELECT);
            self.arg(LOCAL_SET, most);
        }
        // `most` is not given back: the loop below needs a variable that is still 0.
        // Then come the sizes for which there is no room.
        let checked = self.open(BLOCK, EMPTY);
        let mut part = t;
        for i in 0..dims {
            self.check_size(i, part);
            self.arg(LOCAL_GET, i);
            self.op(I32_EQZ);
            self.br(BR_IF, checked);
            part = self.c.element(part)
        }
        self.end();
        let of = self.c.element(t);
        let r = self.s.types.raw(REFS);
        let (data, i) = (self.take(REF | r), self.take(I32));
        self.arg(LOCAL_GET, 0);
        self.gc(ARRAY_NEW_DEFAULT, &[r]);
        self.arg(LOCAL_SET, data);
        let end = self.open(BLOCK, EMPTY);
        let top = self.open(LOOP, EMPTY);
        self.arg(LOCAL_GET, i);
        self.arg(LOCAL_GET, 0);
        self.op(I32_EQ);
        self.br(BR_IF, end);
        self.arg(LOCAL_GET, data);
        self.arg(LOCAL_GET, i);
        for d in 1..dims {
            self.arg(LOCAL_GET, d)
        }
        if dims == 2 {
            self.new_array(of);
        } else {
            let f = self.l.find(Func::Array(of, dims - 1));
            self.call(f);
        }
        self.gc(ARRAY_SET, &[r]);
        self.arg(LOCAL_GET, i);
        self.int(1);
        self.op(I32_ADD);
        self.arg(LOCAL_SET, i);
        self.br(BR, top);
        self.end();
        self.end();
        self.around(t, |e, _| {
            e.arg(LOCAL_GET, data);
            e.op(REF_AS_NON_NULL);
        });
    }
    pub fn clone_function(&mut self, t: Ty) {
        let s = storage(self.c.element(t));
        let (a, r) = (self.s.types.array(self.c, s), self.s.types.raw(s));
        let (from, to) = (self.take(REF | r), self.take(REF | r));
        self.arg(LOCAL_GET, 0);
        self.gc(STRUCT_GET, &[a, 2]);
        self.arg(LOCAL_TEE, from);
        self.gc(ARRAY_LEN, &[]);
        self.gc(ARRAY_NEW_DEFAULT, &[r]);
        self.arg(LOCAL_SET, to);
        self.arg(LOCAL_GET, to);
        self.int(0);
        self.arg(LOCAL_GET, from);
        self.int(0);
        self.arg(LOCAL_GET, from);
        self.gc(ARRAY_LEN, &[]);
        self.gc(ARRAY_COPY, &[r, r]);
        // It may be an array of a type below the one that the code names.
        self.arg(LOCAL_GET, 0);
        self.gc(STRUCT_GET, &[a, 0]);
        self.int(0);
        self.arg(LOCAL_GET, to);
        self.op(REF_AS_NON_NULL);
        self.gc(STRUCT_NEW, &[a]);
    }
    /// Fails if the array in the second parameter does not take the value in the first.
    pub fn store_function(&mut self) {
        self.arg(LOCAL_GET, 0);
        self.op(REF_IS_NULL);
        self.open(IF, EMPTY);
        self.op(RETURN);
        self.end();
        let value = self.class_number(0);
        let array = self.class_number(1);
        for i in 0..self.l.order.len() {
            let t = self.l.order[i];
            let of = self.c.element(t);
            if of > T_NULL && of != T_OBJECT {
                self.arg(LOCAL_GET, array);
                self.int(i as i32);
                self.op(I32_EQ);
                self.open(IF, EMPTY);
                self.is_one_of(of, value);
                self.op(I32_EQZ);
                self.open(IF, EMPTY);
                self.arg(LOCAL_GET, 0);
                self.needed(Need::Store);
                self.end();
                self.op(RETURN);
                self.end();
            }
        }
    }
    /// Checks the array and the index. The array is on the stack, unless its raw array is in the local `raw`.
    /// Returns the local with the raw array.
    fn checked(&mut self, n: usize, index: Held, store: bool, raw: Option<u32>) -> u32 {
        let a = self.c.p.tree.before(n - 1);
        let t = self.c.ty[a];
        let of = self.c.element(t);
        if let Some(r) = raw {
            self.arg(LOCAL_GET, r)
        }
        if raw.is_some() && self.c.kind(a) == Index {
            self.op(REF_AS_NON_NULL)
        } else {
            self.not_null(a, if store { Act::Store(of) } else { Act::Load(of) })
        }
        let data = match raw {
            Some(r) => r,
            None => {
                self.raw(t);
                let r = self.raw_type(t);
                let data = self.take(r);
                self.arg(LOCAL_TEE, data);
                data
            }
        };
        let names = (self.c.sym[a], self.c.sym[n - 1]);
        if self.c.kind(a) == Name && self.c.kind(n - 1) == Name && has_pair(&self.fits, names.0, names.1) {
            self.op(DROP);
            return data;
        }
        match if self.c.kind(a) == Name { self.known_length(names.0) } else { None } {
            Some((v, d)) => {
                self.op(DROP);
                if v == NONE { self.int(d) } else { self.variable(v) }
            }
            None => self.gc(ARRAY_LEN, &[]),
        }
        self.held(index);
        self.op(I32_LE_U);
        self.leave_if(Cold::Index(index, data));
        data
    }
    /// The raw array and the index are on the stack.
    fn load(&mut self, of: Ty) {
        let r = self.s.types.raw(storage(of));
        self.gc(reads(ARRAY_GET, of), &[r]);
        if of > T_NULL {
            let w = self.wasm(of);
            if w != REF | self.s.types.class(self.c, OBJECT) {
                self.gc(REF_CAST_NULL, &[w & !REF])
            }
        }
    }
    pub fn element(&mut self, n: usize) {
        let a = self.c.p.tree.before(n - 1);
        let raw = self.kept_raw(a, &[n - 1]).or_else(|| self.kept_row(a, |e| e.element(n)));
        if raw.is_none() {
            self.value(a)
        }
        let index = self.hold_index(n - 1, &[]);
        let data = self.checked(n, index, false, raw);
        self.arg(LOCAL_GET, data);
        self.held(index);
        self.load(self.c.kept(n));
        self.release(index);
        if raw.is_none() {
            let r = self.raw_type(self.c.ty[a]);
            self.give(r, data)
        }
    }
    /// `for (T x : array)`.
    pub fn for_each(&mut self, n: usize) {
        let depth = (self.scope.len(), self.places);
        let kids = self.children(n);
        let (p, values, body) = (kids[0], kids[1], kids[3]);
        let t = self.c.ty[values];
        let of = self.c.element(t);
        let (r, i, end, top);
        let mut parts;
        let mark = self.box_mark(values);
        self.mark = mark;
        // `javac` gives the hidden variable its place first.
        self.places += 1;
        self.value(values);
        self.places = depth.1;
        self.mark = mark;
        let v = self.c.sym[p] as usize;
        let ty = self.c.locals[v].ty;
        // An array: `r` has its elements, `i` the index. Otherwise `r` has the iterator.
        let of = if of == ERR {
            let [first, more, next] = self.c.loop_calls(t);
            self.not_null(values, Act::Call(first.0, t));
            self.dispatch(first.0, first.1);
            let on = self.c.classes[ITERATOR as usize].ty;
            let w = self.wasm(on);
            r = (w, self.take(w));
            i = NONE;
            self.arg(LOCAL_SET, r.1);
            self.places += 1;
            self.new_local(v, ty);
            parts = self.split(n, n, 0);
            end = self.open(BLOCK, EMPTY);
            top = self.top(&mut parts, end).0;
            self.arg(LOCAL_GET, r.1);
            let action = join3(b"Cannot invoke \"", &self.c.shown_method(more.0, on), b"\"");
            let place = self.hidden(depth.1, Hidden::Iterator);
            self.null_place(&action, &place);
            self.dispatch(more.0, ITERATOR);
            self.op(I32_EQZ);
            self.br(BR_IF, end);
            self.arg(LOCAL_GET, r.1);
            self.op(REF_AS_NON_NULL);
            self.dispatch(next.0, ITERATOR);
            T_OBJECT
        } else {
            if !self.c.never_null(values) {
                let place = self.hidden(self.places, Hidden::Array);
                self.null_place(b"Cannot read the array length", &place);
            }
            self.places += 3;
            self.raw(t);
            let w = REF | self.s.types.raw(storage(of));
            r = (w, self.take(w));
            i = self.take(I32);
            self.arg(LOCAL_SET, r.1);
            self.int(0);
            self.arg(LOCAL_SET, i);
            self.new_local(v, ty);
            parts = self.split(n, n, 0);
            end = self.open(BLOCK, EMPTY);
            top = self.top(&mut parts, end).0;
            self.arg(LOCAL_GET, i);
            self.arg(LOCAL_GET, r.1);
            self.gc(ARRAY_LEN, &[]);
            self.op(I32_GE_U);
            self.br(BR_IF, end);
            self.arg(LOCAL_GET, r.1);
            self.arg(LOCAL_GET, i);
            self.load(of);
            of
        };
        let element = if i == NONE { self.c.ty[n] } else { of };
        if is_box(element) && primitive(ty) {
            let reason = if i == NONE {
                self.recast(of, element);
                b" because the return value of \"java.util.Iterator.next()\" is null".to_vec()
            } else {
                let (array, index) = (self.hidden(depth.1, Hidden::Array), self.hidden(depth.1 + 2, Hidden::Iterator));
                let mut place = array;
                place.push(b'[');
                place.extend_from_slice(&index);
                place.push(b']');
                join3(b" because \"", &place, b"\" is null")
            };
            let action = join3(b"Cannot invoke \"", &self.c.shown_unboxing(element), b"\"");
            self.null_exit(&action, &reason);
            self.contents(element);
            self.convert(unboxed(element), ty)
        } else if of > T_NULL && !self.c.is_a(of, ty) {
            self.recast(of, ty)
        } else {
            self.convert(of, ty)
        }
        self.arg(LOCAL_SET, self.c.locals[v].slot);
        self.set_raw(v);
        let again = self.open(BLOCK, EMPTY);
        self.target(n, end, again);
        self.stat(body);
        self.end();
        if i != NONE {
            self.arg(LOCAL_GET, i);
            self.int(1);
            self.op(I32_ADD);
            self.arg(LOCAL_SET, i);
        }
        self.join(parts, top, end);
        self.give(r.0, r.1);
        if i != NONE {
            self.give(I32, i);
        }
        self.leave(depth.0);
        self.places = depth.1;
    }

    // ---- assignments ----

    /// Assignments, `++` and `--`, with or without their value on the stack afterwards.
    pub fn assign(&mut self, n: usize, keep: bool) {
        let k = self.c.kind(n);
        let l = if matches!(k, PreInc | PostInc) { n - 1 } else { self.c.p.tree.before(n - 1) };
        if self.c.kind(l) == Index {
            return self.assign_element(n, l, keep);
        }
        let s = self.c.sym[l];
        if s & FIELD != 0 {
            let f = s & !FIELD;
            if self.c.fields[f as usize].flags & STAT == 0 {
                return self.assign_field(n, l, f, keep);
            }
            if self.c.kind(l) == FieldGet && self.c.is_value(l - 1) {
                self.effect(l - 1)
            }
            let g = self.field(f);
            let class = self.c.fields[f as usize].class;
            if k == Assign {
                self.value_as(n - 1, self.c.ty[l]);
                self.first_use(class);
            } else {
                if k == PostInc && keep {
                    self.changes_box(l)
                }
                self.first_use(class);
                self.arg(GLOBAL_GET, g);
                self.loaded(l);
                if k == PostInc && keep {
                    self.arg(GLOBAL_GET, g)
                }
                self.change(n, l);
            }
            let start = self.code.len();
            self.arg(GLOBAL_SET, g);
            if primitive(self.c.ty[l]) {
                let w = self.wasm(self.c.ty[l]);
                self.last_store = (start, self.code.len(), g, w)
            }
            if keep && k != PostInc {
                self.arg(GLOBAL_GET, g)
            }
            return;
        }
        let place = self.c.locals[s as usize].slot;
        if k == Assign {
            self.value_as(n - 1, self.c.ty[l])
        } else {
            self.arg(LOCAL_GET, place);
            self.loaded(l);
            if k == PostInc && keep {
                self.arg(LOCAL_GET, place)
            }
            self.change(n, l);
        }
        self.arg(if keep && k != PostInc { LOCAL_TEE } else { LOCAL_SET }, place);
        self.set_raw(s as usize);
    }
    /// The old value is on the stack; makes the new one of it.
    fn change(&mut self, n: usize, l: usize) {
        let ty = self.c.ty[l];
        if matches!(self.c.kind(n), PreInc | PostInc) {
            let on = promote(unboxed(ty));
            self.old_value(l, on);
            self.constant(convert(Value::Int(1), on));
            self.arithmetic(if self.c.p.toks.kind(self.c.tok(n)) == PLUSPLUS { PLUS } else { MINUS }, on);
            return self.convert_back(on, ty);
        }
        let op = self.c.op(n);
        let on = self.c.operator(n, l).map_or(ty, |o| o.0);
        if on == T_STRING {
            self.to_text(ty);
            self.text(n - 1);
            return self.needed(Need::Join);
        }
        self.old_value(l, on);
        self.operate(n, op, on, n - 1);
        self.convert_back(on, ty);
    }
    fn old_value(&mut self, l: usize, on: Ty) {
        let ty = self.c.ty[l];
        self.changes_box(l);
        if is_box(ty) {
            self.unbox(l, ty)
        }
        self.convert(unboxed(ty), on);
    }
    /// The code of `x++` and the like, for a box.
    fn changes_box(&mut self, l: usize) {
        if is_box(self.c.ty[l]) {
            self.mark = self.box_mark(l)
        }
    }
    fn convert_back(&mut self, on: Ty, ty: Ty) {
        self.convert(on, unboxed(ty));
        self.convert(unboxed(ty), ty);
    }
    fn assign_field(&mut self, n: usize, l: usize, f: u32, keep: bool) {
        let outer = (self.hidden.len(), self.places);
        let k = self.c.kind(n);
        let ty = self.c.ty[l];
        let w = self.wasm(ty);
        let right: &[usize] = if matches!(k, PreInc | PostInc) { &[] } else { &[n - 1] };
        let owner = self.owner(l);
        let mut kept = None;
        if k == Assign {
            match owner {
                None => {
                    self.own_or_outer(self.this_of(l), false);
                    self.value_as(n - 1, ty);
                }
                Some(q) if self.pure(n - 1) => {
                    self.value(q);
                    self.not_null(q, Act::Assign(f));
                    self.value_as(n - 1, ty);
                }
                Some(q) => {
                    let object = self.hold(q, right);
                    let v = self.take(w);
                    self.value_as(n - 1, ty);
                    self.arg(LOCAL_SET, v);
                    self.held(object);
                    self.not_null(q, Act::Assign(f));
                    self.release(object);
                    self.arg(LOCAL_GET, v);
                    if keep { kept = Some(v) } else { self.give(w, v) }
                }
            }
        } else {
            // Unlike `=`, this reads first.
            let hidden = if is_box(ty) {
                match owner {
                    Some(q) => match self.hide(q) {
                        Some(p) => Some((q, p)),
                        None => None,
                    },
                    None => None,
                }
            } else {
                None
            };
            let object = match owner {
                None if self.c.level(self.this_of(l)).is_none() => Held::Local(self.this),
                None => {
                    self.own_or_outer(self.this_of(l), false);
                    let w = REF | self.s.types.class(self.c, self.c.fields[f as usize].class);
                    let t = self.take(w);
                    self.arg(LOCAL_SET, t);
                    Held::Temp(w, t)
                }
                Some(q) => self.hold(q, right),
            };
            if let Some(h) = hidden {
                self.hidden.push(h)
            }
            self.changes_box(l);
            self.held(object);
            if let Some(q) = owner {
                self.not_null(q, Act::Read(f))
            }
            self.held(object);
            self.get_field(f);
            self.loaded(l);
            if k == PostInc && keep {
                let v = self.take(w);
                self.arg(LOCAL_TEE, v);
                kept = Some(v);
            }
            self.change(n, l);
            self.release(object);
        }
        if keep && kept.is_none() {
            let v = self.take(w);
            self.arg(LOCAL_TEE, v);
            kept = Some(v);
        }
        self.set_field(f);
        if let Some(v) = kept {
            self.arg(LOCAL_GET, v);
            self.give(w, v);
        }
        self.hidden.truncate(outer.0);
        self.places = outer.1;
    }
    fn assign_element(&mut self, n: usize, l: usize, keep: bool) {
        let k = self.c.kind(n);
        let (a, i) = (self.c.p.tree.before(l - 1), l - 1);
        let (t, ty) = (self.c.ty[a], self.c.ty[l]);
        let w = self.wasm(ty);
        let r = self.s.types.raw(storage(ty));
        let right: &[usize] = if matches!(k, PreInc | PostInc) { &[] } else { &[n - 1] };
        let outer = (self.hidden.len(), self.places);
        let value = match k {
            Assign => boxed(self.c.ty[n - 1]),
            AssignOp if ty >= T_NULL && !is_box(ty) => T_STRING,
            _ => ty,
        };
        let check = ty > T_NULL && may_not_fit(self.c, &self.l.order, t, value);
        // Checking the value needs the Java array.
        let raw = if check {
            None
        } else {
            self.kept_raw(a, &[i, n - 1]).or_else(|| self.kept_row(a, |e| e.assign_element(n, l, keep)))
        };
        let mut kept = None;
        let mut keep_new = |e: &mut Self| {
            let v = e.take(w);
            e.arg(LOCAL_TEE, v);
            kept = Some(v);
        };
        let (data, index);
        if k != Assign {
            let hides = is_box(ty);
            let hidden = if hides { self.hide(a) } else { None };
            let array = if check { Some(self.hold(a, &[i, n - 1])) } else { None };
            match array {
                Some(h) => self.held(h),
                None if raw.is_none() => self.value(a),
                None => {}
            }
            if let Some(p) = hidden {
                self.hidden.push((a, p))
            }
            if hides {
                self.mark = self.box_mark(a)
            }
            let mark = self.mark;
            let hidden = if hides { self.hide(i) } else { None };
            // For an index out of a box, parentheses around all of it do not count.
            if !is_box(self.c.ty[i]) {
                self.mark = mark
            } else if self.c.p.tree.open_paren(i) == Some(self.mark) {
                self.mark += 1
            }
            let index_mark = self.mark;
            index = self.hold_index(i, right);
            if let Some(p) = hidden {
                self.hidden.push((i, p))
            }
            if !is_box(self.c.ty[i]) {
                self.changes_box(l);
            } else if hides {
                self.mark = index_mark;
            }
            data = self.checked(l, index, false, raw);
            for _ in 0..2 {
                self.arg(LOCAL_GET, data);
                self.held(index);
            }
            self.load(self.c.kept(l));
            self.loaded(l);
            if k == PostInc && keep {
                keep_new(self)
            }
            self.change(n, l);
            if let Some(h) = array {
                let v = self.take(w);
                self.arg(LOCAL_TEE, v);
                self.arg(LOCAL_GET, v);
                self.fits(h);
                self.give(w, v);
                self.release(h);
            }
            if k != PostInc && keep {
                keep_new(self)
            }
        } else if self.pure(n - 1) && !check {
            if raw.is_none() {
                self.value(a)
            }
            index = self.hold_index(i, &[]);
            data = self.checked(l, index, true, raw);
            self.arg(LOCAL_GET, data);
            self.held(index);
            self.value_as(n - 1, ty);
            if keep {
                keep_new(self)
            }
        } else {
            let array = if raw.is_none() { Some(self.hold(a, &[i, n - 1])) } else { None };
            index = self.hold_index(i, right);
            self.value_as(n - 1, ty);
            keep_new(self);
            self.op(DROP);
            if let Some(h) = array {
                self.held(h)
            }
            data = self.checked(l, index, true, raw);
            let v = kept.unwrap_or(0);
            if let Some(h) = array {
                if check {
                    self.arg(LOCAL_GET, v);
                    self.fits(h)
                }
                self.release(h)
            }
            self.arg(LOCAL_GET, data);
            self.held(index);
            self.arg(LOCAL_GET, v);
        }
        self.gc(ARRAY_SET, &[r]);
        self.release(index);
        if raw.is_none() {
            self.give(REF | r, data)
        }
        if let Some(v) = kept {
            if keep {
                self.arg(LOCAL_GET, v)
            }
            self.give(w, v);
        }
        self.hidden.truncate(outer.0);
        self.places = outer.1;
    }
    /// Checks that the array takes the value on the stack.
    fn fits(&mut self, array: Held) {
        self.held(array);
        let f = self.l.find(Func::Store);
        self.call(f);
    }

    // ---- the methods of `Mem` ----

    /// Where the names of the classes are listed, by class number.
    fn class_names(&mut self) -> u32 {
        if let Some(at) = self.s.names {
            return at;
        }
        let mut all = Vec::new();
        for i in 0..self.l.order.len() + self.l.literals.len() {
            let t = self.l.ty_at(i);
            let name = self.c.runtime_name(t);
            all.push(self.text_address(&name).0)
        }
        let at = self.word_table(&all);
        self.s.names = Some(at);
        at
    }
    /// A word table in the module's data, aligned to four bytes.
    fn word_table(&mut self, words: &[u32]) -> u32 {
        let at = (CONSTANTS + self.s.data.len() as u32 + 3) & !3;
        self.s.data.resize((at - CONSTANTS) as usize, 0);
        for i in 0..words.len() {
            let w = words[i];
            self.s.data.extend_from_slice(&w.to_le_bytes())
        }
        at
    }
    /// Words with each class number's bits: 1 interface, 2 array, 4 primitive, 8 enum, 16 record. Above them is the
    /// component number + 1 of an array, and for others the length of the simple name, which ends the whole one.
    fn class_facts(&mut self) -> u32 {
        if let Some(at) = self.s.facts {
            return at;
        }
        let mut words = Vec::new();
        for i in 0..self.l.order.len() + self.l.literals.len() {
            let t = self.l.ty_at(i);
            let mut b = 0u32;
            match self.c.types[t as usize] {
                Kind::Class(c) | Kind::Of(c, _) => {
                    if self.c.has(c, FACE) {
                        b |= 1
                    }
                    if self.c.is_enum(c) {
                        b |= 8
                    }
                    if self.c.is_record(c) {
                        b |= 16
                    }
                    b |= (crate::literal::utf16_len(&self.c.simple_name(c)) as u32) << 5
                }
                Kind::Array(of) => {
                    b |= 2;
                    let n = if (of as usize) < self.l.number.len() { self.l.number[of as usize] } else { NONE };
                    if n != NONE {
                        b |= (n + 1) << 5
                    }
                }
                Kind::Basic => b |= 4 | (self.c.basic(t).len() as u32) << 5,
                _ => {}
            }
            words.push(b)
        }
        let at = self.word_table(&words);
        self.s.facts = Some(at);
        at
    }
    /// A shallow copy of the object on the stack if its class is Cloneable; null otherwise.
    fn copy_object(&mut self) {
        let wobj = self.wasm(T_OBJECT);
        let obj = self.take(wobj);
        self.arg(LOCAL_SET, obj);
        let object = self.s.types.class(self.c, OBJECT);
        let out = self.open(BLOCK, wobj);
        for i in 0..self.l.order.len() {
            let t = self.l.order[i];
            let Some(class) = self.c.class_type(t) else { continue };
            if !self.c.is_a(t, T_CLONEABLE) {
                continue;
            }
            let number = self.l.number[t as usize];
            self.arg(LOCAL_GET, obj);
            self.gc(STRUCT_GET, &[object, 0]);
            self.int(number as i32);
            self.op(I32_EQ);
            self.open(IF, EMPTY);
            let target = self.s.types.class(self.c, class);
            self.arg(LOCAL_GET, obj);
            self.gc(REF_CAST, &[target]);
            let cast = self.take(REF | target);
            self.arg(LOCAL_SET, cast);
            self.head(class);
            let mut j = self.c.above[class as usize].len();
            while j > 0 {
                j -= 1;
                let k = self.c.above[class as usize][j];
                let fs: Vec<u32> = instance_fields(self.c, k);
                for fi in 0..fs.len() {
                    let f = fs[fi];
                    let at = self.place(f);
                    let ty = self.c.fields[f as usize].ty;
                    self.arg(LOCAL_GET, cast);
                    self.gc(reads(STRUCT_GET, ty), &[at[0], at[1]]);
                }
            }
            self.gc(STRUCT_NEW, &[target]);
            self.br(BR, out);
            self.end();
        }
        self.zero(wobj);
        self.end();
    }
    /// For the class number on the stack, the `values` of that enum class, or null.
    fn constants(&mut self, m: u32) {
        let w = self.wasm(self.c.methods[m as usize].ret);
        let num = self.take(I32);
        self.arg(LOCAL_SET, num);
        let out = self.open(BLOCK, w);
        let count = self.l.order.len() + self.l.literals.len();
        for i in 0..count {
            let t = self.l.ty_at(i);
            let Some(class) = self.c.class_type(t) else { continue };
            let values = self.c.enum_values(class);
            if values == NONE {
                continue;
            }
            self.arg(LOCAL_GET, num);
            self.int(i as i32);
            self.op(I32_EQ);
            self.open(IF, EMPTY);
            self.first_use(class);
            self.call_method(values);
            self.br(BR, out);
            self.end();
        }
        self.zero(w);
        self.end();
    }
    /// The table of isInstance answers, one byte per object class number and row for each target number.
    fn instance_table(&mut self) -> u32 {
        if let Some(at) = self.s.instance {
            return at;
        }
        let mut table = Vec::new();
        for k in 0..self.l.order.len() + self.l.literals.len() {
            let t = self.l.ty_at(k);
            for i in 0..self.l.order.len() {
                let o = self.l.order[i];
                table.push(self.c.is_a(o, t) as u8)
            }
        }
        let at = CONSTANTS + self.s.data.len() as u32;
        self.s.data.extend_from_slice(&table);
        self.s.instance = Some(at);
        at
    }
    /// The array with the shared boxes of the type `t`: its type and the global with it.
    fn shared(&mut self, t: Ty) -> (u32, u32) {
        let class = self.c.class_type(t).unwrap_or(OBJECT);
        let globals = &mut self.s.globals;
        self.s.types.shared(class, |array| {
            value_type(&mut globals.bytes, SOLID | REF | array);
            globals.bytes.push(0);
            // 256 places.
            globals.bytes.extend_from_slice(&[I32_CONST, 0x80, 2, GC, ARRAY_NEW_DEFAULT]);
            unsigned(&mut globals.bytes, array);
            globals.bytes.push(END);
            globals.next()
        })
    }
    /// Makes the shared boxes, which is work for the start of the program.
    pub fn fill_shared(&mut self) {
        for i in 0..self.s.types.shared.len() {
            let (class, array, global) = self.s.types.shared[i];
            let ty = self.c.fields[instance_fields(self.c, class)[0] as usize].ty;
            let at = self.take(I32);
            self.int(0);
            self.arg(LOCAL_SET, at);
            let top = self.open(LOOP, EMPTY);
            self.arg(GLOBAL_GET, global);
            self.arg(LOCAL_GET, at);
            self.head(class);
            self.arg(LOCAL_GET, at);
            if ty != T_CHAR {
                self.int(-128);
                self.op(I32_ADD);
            }
            if ty == T_LONG {
                self.op(I64_EXTEND_S)
            }
            let object = self.s.types.class(self.c, class);
            self.gc(STRUCT_NEW, &[object]);
            self.gc(ARRAY_SET, &[array]);
            self.arg(LOCAL_GET, at);
            self.int(1);
            self.op(I32_ADD);
            self.arg(LOCAL_TEE, at);
            self.int(256);
            self.op(I32_LT_U);
            self.br(BR_IF, top);
            self.end();
            self.give(I32, at)
        }
    }
    fn built_in(&mut self, m: u32) {
        let x = &self.c.methods[m as usize];
        let first = self.c.params.get(x.params.0).copied();
        let count = x.params.1 - x.params.0;
        let object = self.s.types.class(self.c, OBJECT);
        match self.c.p.names.get(x.name) {
            b"load8" => self.code.extend_from_slice(&[I32_LOAD8_U, 0, 0]),
            b"load32" => self.code.extend_from_slice(&[I32_LOAD, 2, 0]),
            b"store8" => self.code.extend_from_slice(&[I32_STORE8, 0, 0]),
            b"store32" => self.code.extend_from_slice(&[I32_STORE, 2, 0]),
            b"copy" if count == 3 => self.code.extend_from_slice(&[0xfc, 10, 0, 0]),
            b"copy"
                if match first {
                    Some(t) => self.c.class_type(t),
                    None => None,
                } == Some(self.c.chars) =>
            {
                let r = self.s.types.raw(1);
                self.gc(ARRAY_COPY, &[r, r])
            }
            b"copy" => {
                // Between Java arrays of one type: the raw arrays lie in them.
                let t = first.unwrap_or(ERR);
                let w = self.wasm(t);
                let (count, start, from, at) = (self.take(I32), self.take(I32), self.take(w), self.take(I32));
                let locals = [count, start, from, at];
                for i in 0..locals.len() {
                    self.arg(LOCAL_SET, locals[i])
                }
                self.raw(t);
                self.arg(LOCAL_GET, at);
                self.arg(LOCAL_GET, from);
                self.raw(t);
                self.arg(LOCAL_GET, start);
                self.arg(LOCAL_GET, count);
                let r = self.s.types.raw(storage(self.c.element(t)));
                self.gc(ARRAY_COPY, &[r, r]);
                let locals = [(I32, count), (I32, start), (w, from), (I32, at)];
                for i in 0..locals.len() {
                    let (ty, local) = locals[i];
                    self.give(ty, local)
                }
            }
            b"put" => {
                let t = first.unwrap_or(ERR);
                let w = self.wasm(T_OBJECT);
                let (value, at) = (self.take(w), self.take(I32));
                self.arg(LOCAL_SET, value);
                self.arg(LOCAL_SET, at);
                self.raw(t);
                self.arg(LOCAL_GET, at);
                self.arg(LOCAL_GET, value);
                let r = self.s.types.raw(REFS);
                self.gc(ARRAY_SET, &[r]);
                self.give(w, value);
                self.give(I32, at)
            }
            b"chars" => {
                let r = self.s.types.raw(1);
                self.gc(ARRAY_NEW_DEFAULT, &[r])
            }
            b"array" => {
                // The number of the class lies below the size.
                let all = self.c.array(T_OBJECT, 1);
                let size = self.take(I32);
                self.arg(LOCAL_SET, size);
                self.check_size(size, all);
                let (a, r) = (self.s.types.array(self.c, REFS), self.s.types.raw(REFS));
                self.int(0);
                self.arg(LOCAL_GET, size);
                self.gc(ARRAY_NEW_DEFAULT, &[r]);
                self.gc(STRUCT_NEW, &[a]);
                self.give(I32, size);
            }
            b"get" => {
                let r = self.s.types.raw(1);
                self.gc(ARRAY_GET_U, &[r])
            }
            b"set" => {
                let r = self.s.types.raw(1);
                self.gc(ARRAY_SET, &[r])
            }
            b"sharedByte" | b"sharedShort" | b"sharedInt" | b"sharedLong" | b"sharedChar" => {
                let (array, global) = self.shared(x.ret);
                let at = self.take(I32);
                self.arg(LOCAL_SET, at);
                self.arg(GLOBAL_GET, global);
                self.arg(LOCAL_GET, at);
                self.gc(ARRAY_GET, &[array]);
                self.give(I32, at)
            }
            b"size" => self.gc(ARRAY_LEN, &[]),
            b"data" => self.raw(first.unwrap_or(ERR)),
            b"outside" => self.op(I32_GE_U),
            b"number" => self.gc(STRUCT_GET, &[object, 0]),
            b"facts" | b"name" => {
                let at = if self.c.p.names.get(x.name) == b"name" {
                    self.class_names()
                } else {
                    self.class_facts()
                };
                self.int(2);
                self.op(I32_SHL);
                self.code.extend_from_slice(&[I32_LOAD, 2]);
                unsigned(&mut self.code, at);
            }
            b"instance" => {
                let at = self.instance_table();
                let of = self.take(I32);
                self.arg(LOCAL_SET, of);
                self.int(self.l.order.len() as i32);
                self.op(0x6c);
                self.arg(LOCAL_GET, of);
                self.op(I32_ADD);
                self.int(at as i32);
                self.op(I32_ADD);
                self.code.extend_from_slice(&[I32_LOAD8_U, 0, 0]);
                self.give(I32, of);
            }
            b"copyObject" => self.copy_object(),
            b"constants" => self.constants(m),
            b"hash" => {
                if count == 1 {
                    self.gc(STRUCT_GET, &[object, 1])
                } else {
                    self.gc(STRUCT_SET, &[object, 1])
                }
            }
            b"classes" => self.int((self.l.order.len() + self.l.literals.len()) as i32),
            b"bits" => self.op(if first == Some(T_FLOAT) { I32_REINTERPRET } else { I64_REINTERPRET }),
            b"real" => self.op(if first == Some(T_INT) { F32_REINTERPRET } else { F64_REINTERPRET }),
            b"zeros" | b"low" | b"ones" => {
                let op = match self.c.p.names.get(x.name)[0] {
                    b'z' => I32_CLZ,
                    b'l' => I32_CTZ,
                    _ => I32_POPCNT,
                };
                if first == Some(T_INT) {
                    self.op(op)
                } else {
                    self.op(op + (I64_CLZ - I32_CLZ));
                    self.op(I32_WRAP)
                }
            }
            b"divide" => self.op(if first == Some(T_INT) { I32_DIV_U } else { I64_DIV_U }),
            b"rest" => self.op(if first == Some(T_INT) { I32_REM_U } else { I64_REM_U }),
            b"abs" => self.op(if first == Some(T_FLOAT) { F32_ABS } else { F64_ABS }),
            b"min" => self.op(if first == Some(T_FLOAT) { F32_MIN } else { F64_MIN }),
            b"max" => self.op(if first == Some(T_FLOAT) { F32_MAX } else { F64_MAX }),
            b"floor" => self.op(F64_FLOOR),
            b"ceil" => self.op(F64_CEIL),
            b"nearest" => self.op(F64_NEAREST),
            b"sqrt" => self.op(F64_SQRT),
            b"more" => {
                // Whole pages; the old end of memory is the address.
                self.int(0xffff);
                self.op(I32_ADD);
                self.int(16);
                self.op(I32_SHR_U);
                self.code.extend_from_slice(&[MEMORY_GROW, 0]);
                self.int(16);
                self.op(I32_SHL);
            }
            name => {
                let mut at = None;
                for i in 0..HOST.len() {
                    if HOST[i] == name {
                        at = Some(i);
                        break;
                    }
                }
                match at {
                    Some(i) => self.arg(CALL, (self.l.host & (1 << i) - 1).count_ones()),
                    None => self.op(UNREACHABLE),
                }
            }
        }
    }
}
