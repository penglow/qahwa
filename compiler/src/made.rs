//! The members that a class has although nobody wrote them, as nodes that are checked already.
use crate::check::*;
use crate::fold::*;
use crate::tree::*;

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
    fn made_method(&mut self, class: u32, name: u32, flags: u16, params: &[Ty], ret: Ty, value: impl FnOnce(&mut Self, u32)) {
        let (first, from) = (self.params.len(), self.p.tree.len());
        let local = self.locals.len() as u32;
        for &ty in params {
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
    /// An enum is static, and final unless a constant has a body.
    pub fn enum_flags(&self, body: &[usize]) -> u16 {
        let with_body = |n: &&usize| self.kind(**n) == EnumConst && self.kind(**n - 3) == Body;
        STAT | if body.iter().any(|n| with_body(&n)) { 0 } else { FIN }
    }
    /// The array with all constants, `values` and `valueOf`.
    pub fn enum_members(&mut self, class: u32) {
        let ty = self.classes[class as usize].ty;
        let all = self.array(ty, 0);
        let from = self.p.tree.len();
        let start = self.fields.iter().position(|f| f.class == class).unwrap_or(self.fields.len());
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
        self.grow(name);
        self.enter_field(Var {
            name,
            ty: all,
            flags: PRIV | STAT | FIN | HAS_INIT,
            node,
            class,
            ..Var::default()
        });
        let (values, value_of) = (self.p.names.id(b"values"), self.p.names.id(b"valueOf"));
        let copy = self.library_method(OBJECT, b"clone");
        let own = |c: &mut Self| {
            let at = c.p.tree.len();
            c.add_node(class, Name, at, all, list | FIELD);
            at
        };
        self.made_method(class, values, PUB | STAT, &[], all, |c, _| {
            let from = own(c);
            let args = c.p.tree.len();
            c.made_call(class, from, args, copy, all)
        });
        let find = self.library_method(self.enumeration, b"find");
        self.made_method(class, value_of, PUB | STAT, &[T_STRING], ty, |c, p| {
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
}
