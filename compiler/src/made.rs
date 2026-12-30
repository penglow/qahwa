//! The members that a class has although nobody wrote them, as nodes that are checked already.
use crate::check::*;
use crate::fold::*;
use crate::literal::Value;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

impl Checker<'_, '_> {
    /// Adds a checked node over everything since `from`. Its line is that of the class.
    fn add_node(&mut self, class: u32, kind: u8, from: usize, ty: Ty, sym: u32) -> usize {
        self.p.tree.node(kind, self.classes[class as usize].tok, from);
        self.checked_node(ty, sym)
    }
    /// What the checker knows about the node that was added last.
    fn checked_node(&mut self, ty: Ty, sym: u32) -> usize {
        self.ty.push(ty);
        self.sym.push(sym);
        self.marks.push(0);
        self.cst.push(0);
        self.need.resize(self.ty.len(), ERR);
        self.p.tree.len() - 1
    }
    /// The call of `m` with the arguments since `from`.
    fn made_call(&mut self, class: u32, from: usize, args: usize, m: u32, ty: Ty) {
        self.add_node(class, Args, args, ERR, NONE);
        self.add_node(class, Call, from, ty, m);
    }
    /// Adds the method `name`, whose body returns what `value` adds. `value` gets the first parameter.
    fn made_method(&mut self, class: u32, name: u32, flags: u16, params: &[Ty], ret: Ty, value: &mut dyn FnMut(&mut Self, u32)) {
        let (first, from) = (self.params.len(), self.p.tree.len());
        let local = self.locals.len() as u32;
        for i in 0..params.len() {
            let ty = params[i];
            let id = self.locals.len() as u32;
            let at = self.p.tree.len();
            let node = self.add_node(class, Param, at, ERR, id);
            self.locals.push(Var {
                name,
                ty,
                node,
                class,
                flags: PARAM,
                ..Var::default()
            });
            self.params.push(ty)
        }
        let body = self.p.tree.len();
        self.add_node(class, BlockMark, body, ERR, NONE);
        let result = self.p.tree.len();
        value(self, local);
        self.add_node(class, Return, result, ERR, NONE);
        let body = self.add_node(class, Block, body, ERR, NONE);
        let m = self.methods.len() as u32;
        let node = self.add_node(class, Method, from, ERR, m);
        self.grow(name);
        self.enter_method(Method {
            class,
            name,
            node,
            body: Some(body),
            params: (first, self.params.len()),
            ret,
            flags,
            checked: true,
            ..Method::default()
        })
    }
    /// The method of a class of the library that is the first one with this name.
    fn library_method(&mut self, class: u32, name: &[u8]) -> u32 {
        self.read(class);
        let name = self.p.names.id(name);
        let mut m = self.method_of.get(name as usize).copied().unwrap_or(NONE);
        let mut found = NONE;
        while m != NONE {
            if self.methods[m as usize].class == class {
                found = m
            }
            m = self.methods[m as usize].next
        }
        found
    }

    // ---- enums ----

    /// The field whose value the `new` at `n` is.
    pub fn constant_at(&self, n: usize) -> u32 {
        self.sym[n + 1] & !FIELD
    }
    /// An enum is static, and sealed or final: sealed when a constant has a body.
    pub fn enum_flags(&self, body: &[usize]) -> (u16, u8) {
        let mut has_body = false;
        for i in 0..body.len() {
            let n = body[i];
            if self.kind(n) == EnumConst && self.kind(n - 3) == Body {
                has_body = true;
                break;
            }
        }
        (STAT | if has_body { 0 } else { FIN }, if has_body { IS_SEALED } else { 0 })
    }
    /// The array with all constants, `values` and `valueOf`.
    pub fn enum_members(&mut self, class: u32) {
        let ty = self.classes[class as usize].ty;
        let all = self.array(ty, 0);
        let from = self.p.tree.len();
        let mut start = self.fields.len();
        for i in 0..self.fields.len() {
            if self.fields[i].class == class {
                start = i;
                break;
            }
        }
        for f in start..self.fields.len() {
            let v = &self.fields[f];
            if v.class == class && v.flags & CONSTANT != 0 {
                let tok = v.tok;
                self.p.tree.leaf(Name, tok);
                self.checked_node(ty, f as u32 | FIELD);
            }
        }
        self.add_node(class, ArrayInit, from, all, NONE);
        let (list, name) = (self.fields.len() as u32, self.p.names.id(b"$VALUES"));
        let node = self.add_node(class, VarDecl, from, ERR, list | FIELD);
        // Kept out of `field_of` so user code may declare and not see `$VALUES`.
        self.fields.push(Var {
            name,
            ty: all,
            flags: PRIV | STAT | FIN | HAS_INIT,
            node,
            class,
            ..Var::default()
        });
        self.members.push(Member::Field(list));
        let (values, value_of) = (self.p.names.id(b"values"), self.p.names.id(b"valueOf"));
        let copy = self.library_method(OBJECT, b"clone");
        let own = |c: &mut Self| {
            let at = c.p.tree.len();
            c.add_node(class, Name, at, all, list | FIELD);
            at
        };
        self.made_method(class, values, PUB | STAT, &[], all, &mut |c, _| {
            let from = own(c);
            let args = c.p.tree.len();
            c.made_call(class, from, args, copy, all)
        });
        let find = self.library_method(self.enumeration, b"find");
        self.made_method(class, value_of, PUB | STAT, &[T_STRING], ty, &mut |c, p| {
            let args = own(c);
            let at = c.p.tree.len();
            c.add_node(class, Name, at, T_STRING, p);
            let at = c.p.tree.len();
            let text = c.add_node(class, LitStr, at, T_STRING, NONE);
            let name = c.canonical_name(class);
            let name = c.p.values.string(name);
            c.set(text, name);
            c.made_call(class, args, args, find, ty)
        });
    }

    /// The `values` method of the enum class `class`.
    pub fn enum_values(&mut self, class: u32) -> u32 {
        if !self.is_enum(class) {
            return NONE;
        }
        self.read(class);
        let name = self.p.names.id(b"values");
        let mut m = self.method_of[name as usize];
        while m != NONE {
            let next = self.methods[m as usize].next;
            if self.methods[m as usize].class == class && self.types_of(m).is_empty() {
                return m;
            }
            m = next
        }
        NONE
    }

    // ---- records ----

    /// Adds a checked operator over everything since `from`.
    fn made_operator(&mut self, kind: u8, op: u8, from: usize, ty: Ty) {
        #[cfg_attr(target_arch = "wasm32", allow(unused_mut))]
        let mut signs = self.stored.signs;
        #[cfg(not(target_arch = "wasm32"))]
        if signs == 0 {
            if self.stored.made == 0 {
                self.stored.made = self.p.toks.signs()
            }
            signs = self.stored.made
        }
        self.p.tree.node(kind, signs + op as usize, from);
        self.checked_node(ty, NONE);
    }
    fn made_text(&mut self, class: u32, text: Vec<u8>) {
        let from = self.p.tree.len();
        let n = self.add_node(class, LitStr, from, T_STRING, NONE);
        let text = self.p.values.string(text);
        self.set(n, text)
    }
    /// The method of `Record` with this name and these parameters.
    fn record_method(&mut self, name: &[u8], params: &[Ty]) -> u32 {
        let (name, first) = (self.p.names.id(name), self.params.len());
        for i in 0..params.len() {
            self.params.push(params[i])
        }
        let m = self.own_method(self.record, name, (first, first + params.len()));
        self.params.truncate(first);
        m
    }
    /// `equals`, `hashCode` and `toString` of a record, if the program does not have its own.
    pub fn record_methods(&mut self, class: u32) {
        let mut from = self.fields.len();
        for i in 0..self.fields.len() {
            if self.fields[i].class == class {
                from = i;
                break;
            }
        }
        let to = self.fields.len();
        let mut all: Vec<(u32, u32, Ty)> = Vec::new();
        for f in from..to {
            if self.fields[f].class == class && self.fields[f].flags & (STAT | HAS_INIT) == 0 {
                all.push((f as u32, self.fields[f].name, self.fields[f].ty))
            }
        }
        let ty = self.classes[class as usize].ty;
        // The types that the methods of `Record` are written for.
        let wide = |t: Ty| match t {
            T_BYTE | T_SHORT | T_CHAR => T_INT,
            t if primitive(t) => t,
            _ => T_OBJECT,
        };
        let none = self.params.len();
        let equals = self.p.names.id(b"equals");
        self.params.push(T_OBJECT);
        let own = self.own_method(class, equals, (none, none + 1));
        self.params.truncate(none);
        if own == NONE {
            self.made_method(class, equals, PUB | FIN, &[T_OBJECT], T_BOOL, &mut |c, o| {
                let from = c.p.tree.len();
                c.add_node(class, Name, from, T_OBJECT, o);
                let at = c.p.tree.len();
                c.add_node(class, TyName, at, ty, NONE);
                c.add_node(class, InstanceOf, from, T_BOOL, NONE);
                let mut i = all.len();
                while i > 0 {
                    i -= 1;
                    let (f, t) = (all[i].0, all[i].2);
                    let mark = c.p.tree.len();
                    c.add_node(class, AndMark, mark, ERR, NONE);
                    let start = c.p.tree.len();
                    c.add_node(class, Name, start, t, f | FIELD);
                    let other = c.p.tree.len();
                    c.add_node(class, TyName, other, ty, NONE);
                    let value = c.p.tree.len();
                    c.add_node(class, Name, value, T_OBJECT, o);
                    c.add_node(class, Cast, other, ty, NONE);
                    c.add_node(class, FieldGet, other, t, f | FIELD);
                    if matches!(wide(t), T_INT | T_LONG | T_BOOL) {
                        c.made_operator(Binary, EQ, start, T_BOOL)
                    } else {
                        let same = c.record_method(b"same", &[wide(t), wide(t)]);
                        c.made_call(class, start, start, same, T_BOOL)
                    }
                    c.made_operator(And, ANDAND, from, T_BOOL)
                }
            })
        }
        let hash = self.p.names.id(b"hashCode");
        if self.own_method(class, hash, (none, none)) == NONE {
            self.made_method(class, hash, PUB | FIN, &[], T_INT, &mut |c, _| {
                let from = c.p.tree.len();
                let n = c.add_node(class, LitInt, from, T_INT, NONE);
                c.set(n, Value::Int(0));
                for i in 0..all.len() {
                    let (f, t) = (all[i].0, all[i].2);
                    let at = c.p.tree.len();
                    c.add_node(class, Name, at, t, f | FIELD);
                    let add = c.record_method(b"hash", &[T_INT, wide(t)]);
                    c.made_call(class, from, from, add, T_INT)
                }
            })
        }
        let text = self.p.names.id(b"toString");
        if self.own_method(class, text, (none, none)) == NONE {
            self.made_method(class, text, PUB | FIN, &[], T_STRING, &mut |c, _| {
                let from = c.p.tree.len();
                let mut before = c.p.names.get(c.classes[class as usize].name).to_vec();
                before.push(b'[');
                for i in 0..all.len() {
                    let (f, name, t) = all[i];
                    before.extend_from_slice(if i > 0 { b", " } else { b"" });
                    before.extend_from_slice(c.p.names.get(name));
                    before.push(b'=');
                    c.made_text(class, core::mem::take(&mut before));
                    if i > 0 {
                        c.made_operator(Binary, PLUS, from, T_STRING)
                    }
                    let at = c.p.tree.len();
                    c.add_node(class, Name, at, t, f | FIELD);
                    c.made_operator(Binary, PLUS, from, T_STRING)
                }
                before.push(b']');
                c.made_text(class, before);
                if !all.is_empty() {
                    c.made_operator(Binary, PLUS, from, T_STRING)
                }
            })
        }
    }
}
