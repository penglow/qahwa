//! The code of lambdas and method references: making their objects, and what runs when one is called.
use crate::check::*;
use crate::closures::Adapter;
use crate::emit::*;
use crate::fold::*;
use crate::link::Target;
use crate::objects::Cold;
use crate::parse::place;
use crate::tree::*;
use crate::wasm::*;
use alloc::vec::Vec;

impl Emitter<'_, '_, '_> {
    /// The object for the lambda or reference `n`. One that keeps nothing is made once.
    pub fn closure(&mut self, n: usize) {
        let own = self.c.function_of(n).class;
        let hidden = self.c.classes[own as usize].hidden.clone();
        if hidden.is_empty() {
            self.first_use(own);
            let g = self.only(own);
            return self.arg(GLOBAL_GET, g);
        }
        self.head(own);
        for (what, _) in &hidden {
            match *what {
                OUTER => self.arg(LOCAL_GET, self.this),
                ABOVE => {
                    let q = self.c.p.tree.before_all(n);
                    self.value(q);
                    let sure = self.c.never_null(q);
                    // A new object is not checked, but the call that makes a lambda of it is on its line, too.
                    if !sure || self.c.kind(q) == New && self.l.of_closure(own).is_some_and(|k| self.l.names[k] != NONE) {
                        self.mark = self.place_mark(q)
                    }
                    if !sure {
                        self.null_exit(b"", b"")
                    }
                }
                v => self.variable(v),
            }
        }
        self.first_use(own);
        self.first_values(own, &[], hidden.len())
    }
    /// The global with the only object of a class without fields.
    fn only(&mut self, own: u32) -> u32 {
        let k = self.l.of_closure(own).unwrap_or(0);
        if self.s.only.len() <= k {
            self.s.only.resize(self.l.closures.len(), NONE)
        }
        if self.s.only[k] == NONE {
            let code = core::mem::take(&mut self.code);
            self.head(own);
            let t = self.s.types.class(self.c, own);
            self.gc(STRUCT_NEW, &[t]);
            let first = core::mem::replace(&mut self.code, code);
            let g = &mut self.s.globals;
            value_type(&mut g.bytes, SOLID | REF | t);
            g.bytes.push(0);
            g.bytes.extend_from_slice(&first);
            g.bytes.push(END);
            self.s.only[k] = g.next()
        }
        self.s.only[k]
    }
    /// The function behind the lambda or reference number `k`. It has the types of the interface's method.
    pub fn closure_code(&mut self, k: usize) {
        let x = &self.l.closures[k];
        let (n, m, own, types, name) = (x.node, x.m, x.own, x.types.clone(), self.l.names[k]);
        (self.class, self.ret, self.gives) = (x.class, x.ret, self.c.methods[m as usize].ret);
        let mut object = self.params - 1;
        let w = self.own_type(m);
        if self.l.indirect[m as usize] {
            self.arg(LOCAL_GET, object);
            object = self.take(w);
            self.gc(REF_CAST, &[w & !(REF | SOLID)]);
            self.arg(LOCAL_SET, object)
        }
        let declared = self.c.types_of(m).to_vec();
        let mut vars = Vec::new();
        for (what, f) in self.c.classes[own as usize].hidden.clone() {
            if what == ABOVE {
                continue;
            }
            self.arg(LOCAL_GET, object);
            self.get_field(f);
            let mut w = self.wasm(self.c.fields[f as usize].ty);
            if what == OUTER {
                self.op(REF_AS_NON_NULL);
                w |= SOLID
            }
            let local = self.take(w);
            self.arg(LOCAL_SET, local);
            if what == OUTER {
                self.this = local;
                self.places += 1;
            } else {
                self.c.locals[what as usize].slot = local;
                self.c.inside.push(what);
                vars.push(what as usize)
            }
        }
        if self.c.kind(n) != Lambda {
            let a = self.c.adapter(n, &types);
            return self.reference(n, a, &declared, &types, (own, object), name != NONE);
        }
        let params = self.c.lambda_params(n);
        for i in 0..params.len() {
            let p = params[i];
            let v = self.c.sym[p] as usize;
            let mut slot = i as u32;
            if !self.c.is_a(declared[i], types[i]) {
                self.cast_from(declared[i], types[i], |e| e.arg(LOCAL_GET, i as u32));
                let w = self.wasm(types[i]);
                slot = self.take(w);
                self.arg(LOCAL_SET, slot)
            }
            self.c.locals[v].slot = slot;
            vars.push(v)
        }
        for v in &vars {
            self.raws[*v] = NONE;
            self.fixed[*v] = true;
            self.places += places(self.c.locals[*v].ty)
        }
        let body = n - 1;
        self.lambda = Some(n + 1 - self.c.p.tree.size(n));
        self.c.starting = self.c.function_of(n).starts;
        self.loops(body);
        for v in vars {
            self.new_raw(v);
            self.set_raw(v)
        }
        if self.c.kind(body) == Block {
            self.stat(body);
            return if self.ret != T_VOID { self.op(UNREACHABLE) } else { self.freed() };
        }
        self.mark = if self.in_library() { self.c.tok(body) } else { self.box_mark(body) };
        if self.ret == T_VOID {
            self.effect(body)
        } else {
            self.result(body)
        }
        self.freed()
    }
    /// The value of `n` as the result of the function.
    pub fn result(&mut self, n: usize) {
        self.value_as(n, self.ret);
        if !self.c.is_a(self.ret, self.gives) {
            self.recast(self.ret, self.gives)
        }
    }
    /// What the reference `n` does, whose class and local with the object are in `object`. `javac` makes a method for it if `shown`.
    #[inline(never)]
    fn reference(&mut self, n: usize, a: Adapter, declared: &[Ty], types: &[Ty], object: (u32, u32), shown: bool) {
        let nowhere = self.c.nowhere();
        let own = match () {
            _ if !shown => nowhere,
            _ if self.in_library() => self.c.tok(n),
            _ => place(&self.c.p.tree, n),
        };
        let first = usize::from(a.unbound);
        let all = a.list.map_or(a.args.len(), |l| l.0);
        let given = |e: &mut Self, i: usize, to: Ty| {
            // The values for a list have the type of its elements before `javac`'s method runs.
            let own = if i < first + all { own } else { nowhere };
            e.mark = nowhere;
            e.cast_from(declared[i], types[i], |e| e.arg(LOCAL_GET, i as u32));
            e.mark = own;
            if primitive(to) && !primitive(types[i]) {
                e.open_box(
                    types[i],
                    if own == nowhere {
                        Vec::new()
                    } else {
                        [b"x$", &crate::num::integer((i - first) as i64)[..]].concat()
                    },
                );
                e.convert(unboxed(types[i]), to)
            } else if !primitive(to) && !primitive(types[i]) {
                e.recast(types[i], to)
            } else {
                e.convert(types[i], to)
            }
        };
        let arguments = |e: &mut Self| {
            let args = &a.args[..all];
            for i in 0..args.len() {
                given(e, first + i, args[i])
            }
            if let Some((_, list)) = a.list {
                e.around(list, |e, raw| {
                    for i in all..a.args.len() {
                        given(e, first + i, a.args[i])
                    }
                    e.gc(ARRAY_NEW_FIXED, &[raw, (a.args.len() - all) as u32])
                })
            }
        };
        if a.m == NONE {
            given(self, 0, T_INT);
            let size = self.take(I32);
            self.arg(LOCAL_SET, size);
            self.check_size(size, a.ret);
            self.arg(LOCAL_GET, size);
            self.new_array(a.ret);
        } else if self.c.kind(n) == NewRef {
            self.construct(n, a.m, |e| {
                arguments(e);
                e.mark = own
            })
        } else {
            arguments(self);
            self.mark = own;
            let target = self.c.target_of(n, &a);
            let q = self.c.p.tree.before_all(n);
            let mut on = self.c.class_type(a.on).unwrap_or(OBJECT);
            if let Target::Static(m) = target {
                self.first_use(self.c.methods[m as usize].class);
                self.call_method(m)
            } else {
                if a.unbound {
                    given(self, 0, a.on);
                    let action = [b"Cannot invoke \"", &self.c.shown_method(a.m, a.on)[..], b"\""].concat();
                    self.missing(&action, if shown { b"rec$" } else { b"" });
                } else if self.c.kind(q) == Super {
                    self.own_or_outer(q, true);
                    on = self.c.level(q).unwrap_or(self.class)
                } else {
                    let f = self.c.hidden_field(object.0, ABOVE);
                    self.arg(LOCAL_GET, object.1);
                    self.get_field(f.unwrap_or(0));
                    self.op(REF_AS_NON_NULL)
                }
                self.on_object(target, a.m, on)
            }
        }
        let ret = self.gives;
        if a.ret != T_VOID && ret == T_VOID {
            self.op(DROP)
        } else if let Some(m) = self.c.number_method(n, a.ret, ret) {
            let class = self.c.methods[m as usize].class;
            let number = self.c.classes[class as usize].ty;
            self.recast(a.ret, number);
            let action = [b"Cannot invoke \"", &self.c.shown_method(m, number)[..], b"\""].concat();
            self.missing(&action, b"");
            self.dispatch(m, class)
        } else if primitive(ret) && !primitive(a.ret) {
            self.recast(a.ret, a.gives);
            let from = if shown {
                [b"the return value of ", &self.c.shown_method(a.m, a.on)[..]].concat()
            } else {
                Vec::new()
            };
            self.open_box(a.gives, from);
            self.convert(unboxed(a.gives), ret)
        } else if ret != T_VOID && !primitive(a.ret) {
            self.recast(a.ret, ret)
        } else if ret != T_VOID {
            self.convert(a.ret, ret)
        }
        self.freed()
    }
    /// Takes the value out of the box `t` on the stack, which comes from `from`.
    fn open_box(&mut self, t: Ty, from: Vec<u8>) {
        let action = [b"Cannot invoke \"", &self.c.shown_unboxing(t)[..], b"\""].concat();
        self.missing(&action, &from);
        self.contents(t)
    }
    /// Fails if the value on the stack is null, which comes from `from`. Code that `javac` does not write has no message.
    fn missing(&mut self, action: &[u8], from: &[u8]) {
        if from.is_empty() {
            return self.leave_if_null(Cold::Null(1, 0));
        }
        let call: &[u8] = b"the return value of ";
        let (start, name) = from.split_at(if from.starts_with(call) { call.len() } else { 0 });
        self.null_exit(action, &[b" because ", start, b"\"", name, b"\" is null"].concat())
    }
}
