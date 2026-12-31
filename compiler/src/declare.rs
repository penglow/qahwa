//! Declarations: files, imports, classes, their members, and what a class must do for its supertypes.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::generic::{ANY, EXTENDS, SUPER};
use crate::resolve::{Found, Place, Seen};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// The bits for `sealed` and `non-sealed` among those for other modifiers.
pub const SEALED: u64 = 1 << 62;
pub const OPEN: u64 = 1 << 63;

/// Names of the real JDK, for "not supported yet"; tools/JdkNames.java describes the format.
/// They are in `self.p.data.jdk`.

/// What the name of a type means.
#[derive(Clone, Copy, PartialEq)]
pub enum Named {
    Class(u32),
    /// A type parameter.
    Var(u32),
    /// The JDK has it, but we do not yet.
    Later,
    /// Several, or one that is private.
    Wrong(E),
    None,
}
/// The imports of a file, and its package.
#[derive(Default)]
pub struct Imports {
    pub package: u32,
    single: Vec<Single>,
    /// Packages, by name, and the classes that the JDK has there and we do not.
    stars: Vec<(u32, Option<&'static [u8]>)>,
    /// Classes whose member classes are imported.
    inside: Vec<u32>,
    /// Static members: the class, and the name or `NONE` for all.
    pub members: Vec<(u32, u32)>,
    /// What is only checked later: the token of an error, and a class with the member it should have, or `NONE`
    /// for a package that does not exist.
    late: Vec<(usize, u32, u32)>,
    /// `import module java.base`
    base: bool,
}

/// A type imported by its name.
struct Single {
    name: u32,
    found: Named,
    /// The full name.
    whole: u32,
    /// The class of `import static`, or `NONE`.
    of: u32,
    /// The token `import`.
    tok: usize,
}

/// The error about a member that may not be used here.
pub fn denied(flags: u16) -> E {
    if flags & (PRIV | PROT) != 0 { E::Access } else { E::NotPublic }
}

impl Named {
    /// Puts together what two places have for one name.
    fn and(self, other: Named) -> Named {
        match (self, other) {
            (a, Named::None) => a,
            (Named::None | Named::Wrong(E::Access | E::NotPublic), b) => b,
            (a, b) if a == b || matches!(b, Named::Wrong(E::Access | E::NotPublic)) => a,
            _ => Named::Wrong(E::Ambiguous),
        }
    }
}

impl Checker<'_, '_> {
    /// The lists of names, and before them a byte that goes into every hash.
    fn jdk_lists(&self) -> (u32, &'static [u8]) {
        #[cfg(target_arch = "wasm32")]
        let jdk = crate::web::need_part(crate::packed::JDK);
        #[cfg(not(target_arch = "wasm32"))]
        let jdk = self.p.data.jdk;
        jdk.split_first().map_or((0, jdk), |(salt, lists)| (*salt as u32, lists))
    }
    /// The names that the JDK has under a key, as hashes of two bytes, most frequent first.
    fn jdk(&self, key: &[u8]) -> Option<&'static [u8]> {
        let mut rest = self.jdk_lists().1;
        while let [n, tail @ ..] = rest {
            let (name, tail) = tail.split_at_checked(*n as usize)?;
            let ([a, b], tail) = tail.split_first_chunk::<2>()?;
            let (hashes, tail) = tail.split_at_checked(2 * u16::from_le_bytes([*a, *b]) as usize)?;
            if name == key {
                return Some(hashes);
            }
            rest = tail;
        }
        None
    }
    pub fn jdk_has(&self, key: &[u8], name: &[u8]) -> bool {
        self.jdk(key).is_some_and(|l| self.listed(l, name))
    }
    fn listed(&self, hashes: &[u8], name: &[u8]) -> bool {
        let h = name.iter().fold(0x811C_9DC5 ^ self.jdk_lists().0, |h, b| (h ^ *b as u32).wrapping_mul(0x0100_0193));
        let h = ((h ^ h >> 16) as u16).to_le_bytes();
        hashes.chunks_exact(2).any(|x| x == h)
    }
    pub fn has(&self, class: u32, flag: u16) -> bool {
        self.classes[class as usize].flags & flag != 0
    }
    /// The bytes from token `a` to before token `b`, without blanks and comments, as a name.
    pub fn dotted(&mut self, mut a: usize, b: usize) -> u32 {
        let mut text = Vec::new();
        while a < b {
            match self.p.toks.kind(a) {
                IDENT => text.extend_from_slice(self.p.names.get(self.word(a))),
                DOT => text.push(b'.'),
                _ => {}
            }
            a += 1
        }
        self.p.names.id(&text)
    }
    pub fn join(&mut self, package: u32, name: u32) -> u32 {
        let mut text = self.p.names.get(package).to_vec();
        text.push(b'.');
        text.extend_from_slice(self.p.names.get(name));
        self.p.names.id(&text)
    }
    /// The error if a type that the program cannot name is not accessible here.
    #[cold]
    #[inline(never)]
    pub fn denied_type(&self, t: Ty) -> Option<E> {
        let k = *self.types.get(t as usize)?;
        let c = match k {
            Kind::Class(c) | Kind::Of(c, _) | Kind::Mix(c) => c,
            Kind::Wild(_, t) => return self.denied_type(t),
            _ => return None,
        };
        let x = &self.classes[c as usize];
        let scope = if x.outer == NONE { c } else { x.outer };
        if !x.library && !self.accessible(x.flags, scope, NONE) {
            return Some(denied(x.flags));
        }
        if let Kind::Of(..) = k {
            for &a in self.args(t) {
                if let Some(e) = self.denied_type(a) {
                    return Some(e);
                }
            }
        }
        None
    }
    fn others(&self, package: u32) -> Option<&'static [u8]> {
        self.jdk(&[b"+", self.p.names.get(package)].concat())
    }
    /// Is there a package of this name, or one whose name starts with it?
    pub fn package_exists(&self, package: u32) -> bool {
        let name = self.p.names.get(package);
        let starts = |p: &[u8]| p.strip_prefix(name).is_some_and(|r| r.is_empty() || r[0] == b'.');
        self.jdk_has(b"package", name)
            || matches!(name, b"java" | b"javax" | b"java.util" | b"java.lang")
            || self.jdk(name).is_some()
            || self.imports.iter().any(|i| i.package != NONE && starts(self.p.names.get(i.package)))
    }
    /// A class that belongs to a package directly.
    pub fn top_class(&self, package: u32, name: u32, library: bool) -> Named {
        let mut c = self.class_of.get(name as usize).copied().unwrap_or(NONE);
        while c != NONE {
            let x = &self.classes[c as usize];
            let ours = x.library && x.package == self.words.qahwa;
            if x.outer == NONE && !x.implicit && if library { x.library } else { x.package == package && !ours } {
                if x.flags & PUB == 0 && !x.library && x.package != self.imports[self.env.file].package {
                    return Named::Wrong(E::NotPublic);
                }
                return Named::Class(c);
            }
            c = x.next
        }
        let package = self.p.names.get(package);
        if !matches!(package, b"" | b"module" | b"package") && self.jdk_has(package, self.p.names.get(name)) {
            return Named::Later;
        }
        Named::None
    }
    /// A class declared in `class` or inherited by it.
    fn member_class(&mut self, class: u32, name: u32) -> Named {
        if self.class_of.get(name as usize).is_none_or(|c| *c == NONE) {
            return Named::None;
        }
        if self.classes[class as usize].state == 0 {
            self.header(class)
        }
        self.class_in(class, name, class, &mut Vec::new())
    }
    fn class_in(&self, class: u32, name: u32, site: u32, seen: &mut Vec<u32>) -> Named {
        let mut c = self.class_of[name as usize];
        while c != NONE {
            let x = &self.classes[c as usize];
            if x.outer == class && x.place.code == 0 {
                return if self.accessible(x.flags, class, site) {
                    Named::Class(c)
                } else {
                    Named::Wrong(denied(x.flags))
                };
            }
            c = x.next
        }
        let x = &self.classes[class as usize];
        let mut found = Named::None;
        for s in core::iter::once(x.sup).chain(x.interfaces.iter().copied()) {
            if s != NONE && !seen.contains(&s) {
                seen.push(s);
                found = found.and(self.class_in(s, name, site, seen))
            }
        }
        found
    }
    /// The class that an import of the members of `class` brings: of static ones also the inherited.
    fn imported_class(&mut self, class: u32, name: u32, stat: bool) -> Named {
        let here = core::mem::replace(&mut self.env.class, NONE);
        let found = self.member_class(class, name);
        self.env.class = here;
        match found {
            Named::Class(c) if if stat { self.has(c, STAT) } else { self.classes[c as usize].outer == class } => found,
            Named::Wrong(E::Ambiguous) if stat => found,
            _ => Named::None,
        }
    }
    /// What a simple name of a type means in the current class.
    pub fn find_class(&mut self, name: u32) -> Named {
        if let Some(v) = self.var_named(&self.env.vars, name) {
            return Named::Var(v);
        }
        let (mut l, mut last) = (self.here(), NONE);
        let mut denied = Named::None;
        if self.env.local != 0 {
            // The header of a class in a method sees the other classes of its block, then the members of the class
            // around, and only then the rest of the method.
            let block = self.classes[self.env.local as usize].place.block;
            if let Some(x) = self.class_in_code(name, l.code)
                && self.classes[x as usize].place.block == block
            {
                return Named::Class(x);
            }
            match self.member_class(l.class, name) {
                Named::None | Named::Wrong(E::Access | E::NotPublic) => {}
                found => return found,
            }
            last = self.env.local
        }
        while l.class != NONE {
            let c = l.class;
            // What the method around the class before this one has.
            if let Some(x) = self.class_in_code(name, l.code) {
                return Named::Class(x);
            }
            if last != NONE
                && let Some(v) = self.var_named(&self.classes[last as usize].vars, name)
            {
                return if l.cut { Named::Wrong(E::NonStatic) } else { Named::Var(v) };
            }
            let found = self.member_class(c, name);
            let x = &self.classes[c as usize];
            // The class's own member classes come before its parameters, and those before inherited ones.
            if let Some(v) = self.var_named(&x.params[..x.own], name)
                && !matches!(found, Named::Class(m) if self.classes[m as usize].outer == c)
            {
                return if l.stat { Named::Wrong(E::NonStatic) } else { Named::Var(v) };
            }
            match found {
                Named::None => {}
                Named::Wrong(E::Access | E::NotPublic) => denied = found,
                _ => return found,
            }
            // A class can use its own name, but the members of its supertypes come first.
            if self.classes[c as usize].name == name {
                return Named::Class(c);
            }
            last = c;
            l = self.outward(l)
        }
        let file = self.env.file;
        let i = &self.imports[file];
        let found = i.single.iter().filter(|s| s.name == name).fold(Named::None, |a, s| a.and(s.found));
        if found != Named::None {
            return found;
        }
        let library = self.library_file();
        match self.top_class(i.package, name, library) {
            Named::Class(c) => return Named::Class(c),
            _ if library => return denied,
            _ => {}
        }
        let mut found = Named::None;
        for c in 0..self.imports[file].inside.len() {
            found = found.and(self.imported_class(self.imports[file].inside[c], name, false))
        }
        for m in 0..self.imports[file].members.len() {
            if let (c, NONE) = self.imports[file].members[m] {
                found = found.and(self.imported_class(c, name, true))
            }
        }
        let i = &self.imports[file];
        for (p, others) in &i.stars {
            // One that is hidden from this package is as good as not there.
            let class = self.top_class(*p, name, false);
            found = found.and(if matches!(class, Named::Wrong(_)) { Named::None } else { class });
            if others.is_some_and(|l| self.listed(l, self.p.names.get(name))) {
                found = found.and(Named::Later)
            }
        }
        if found != Named::None {
            return found;
        }
        if i.base {
            let mut rest = self.jdk_lists().1;
            // Every package is a list whose key has a dot and starts with a small letter after the last one.
            while let [n, tail @ ..] = rest {
                let (key, tail) = tail.split_at(*n as usize);
                let count = u16::from_le_bytes([tail[0], tail[1]]) as usize;
                if self.jdk_has(key, self.p.names.get(name)) && key.starts_with(b"java.") && !key.iter().any(u8::is_ascii_uppercase) {
                    let mut c = self.class_of[name as usize];
                    while c != NONE && !(self.classes[c as usize].outer == NONE && self.p.names.get(self.classes[c as usize].package) == key) {
                        c = self.classes[c as usize].next
                    }
                    found = found.and(if c == NONE { Named::Later } else { Named::Class(c) })
                }
                rest = &tail[2 + 2 * count..];
            }
        }
        if found == Named::None { denied } else { found }
    }
    /// The class of this name in a method.
    fn class_in_code(&self, name: u32, code: u32) -> Option<u32> {
        let mut c = if code == 0 {
            NONE
        } else {
            self.class_of.get(name as usize).copied().unwrap_or(NONE)
        };
        while c != NONE && self.classes[c as usize].place.code != code {
            c = self.classes[c as usize].next
        }
        (c != NONE).then_some(c)
    }
    fn var_named(&self, vars: &[u32], name: u32) -> Option<u32> {
        vars.iter().copied().find(|v| self.g.vars[*v as usize].name == name)
    }
    fn library_file(&self) -> bool {
        self.env.file >= self.library
    }

    // ---- files ----

    /// Notes the package of a file and enters its classes.
    pub fn unit(&mut self, file: usize) {
        let unit = self.p.units[file];
        let library = file >= self.library;
        self.env.file = file;
        let (from, to) = self.open(unit);
        let mut own = Vec::new();
        let mut first = NONE;
        let mut package = None;
        let implicit = self.classes.len();
        let mut outer = NONE;
        self.imports[file].package = NONE;
        if (from..to).any(|i| matches!(self.kind(self.kids[i]), Method | Field)) {
            outer = self.new_class(Class {
                implicit: true,
                library,
                file,
                ..Class::default()
            });
        }
        for i in from..to {
            let n = self.kids[i];
            match self.kind(n) {
                Package => {
                    let t = self.tok(n);
                    let mut end = t;
                    while !matches!(self.p.toks.kind(end), SEMI | EOF) {
                        end += 1
                    }
                    let name = self.dotted(t, end);
                    self.imports[file].package = name;
                    package = Some(n);
                    if !library && (self.jdk(self.p.names.get(name)).is_some() || self.jdk_has(b"package", self.p.names.get(name))) {
                        self.error(E::OtherModule, t - 1);
                    }
                }
                Import | ImportStar | ImportStatic | ImportStaticStar | ImportModule => {}
                Mods | Anno => _ = self.todo("annotations on a package", n),
                k => {
                    if first == NONE {
                        // The first token of the declaration, for the error about a missing `main`.
                        let leaf = n + 1 - self.p.tree.size(n);
                        first = self.tok(leaf).min(self.tok(n) - 1) as u32;
                    }
                    if matches!(k, Method | Field) {
                        own.push(n)
                    } else {
                        self.enter(
                            n,
                            file,
                            Level {
                                class: outer,
                                ..Level::default()
                            },
                        );
                        own.push(n);
                    }
                }
            }
        }
        if outer == NONE {
            own.clear()
        }
        if let (Some(n), false) = (package, own.is_empty()) {
            self.error(E::ImplicitPackage, self.tok(n) - 1);
        }
        if !own.is_empty() {
            let c = &mut self.classes[implicit];
            c.tok = first as usize;
            c.body = own;
            self.imports[file].base = true;
        }
        self.done(from);
    }
    pub fn new_class(&mut self, mut c: Class) -> u32 {
        let id = self.classes.len() as u32;
        c.ty = self.new_type(Kind::Class(id));
        self.classes.push(c);
        self.above.push(Vec::new());
        id
    }
    /// The modifiers from token `t` on, as bits by token kind.
    pub fn modifiers(&self, mut t: usize) -> u64 {
        let mut m = 0;
        loop {
            let k = self.p.toks.kind(t);
            // `sealed` and `non-sealed`: the parser has made sure that they are not names.
            if k == IDENT && matches!(self.word(t), W_SEALED | W_NON) {
                let sealed = self.word(t) == W_SEALED;
                m |= if sealed { SEALED } else { OPEN };
                t += if sealed { 1 } else { 3 };
                continue;
            }
            if !matches!(
                k,
                ABSTRACT | FINAL | NATIVE | PRIVATE | PROTECTED | PUBLIC | STATIC | STRICTFP | SYNCHRONIZED | TRANSIENT | VOLATILE | DEFAULT
            ) {
                return m;
            }
            m |= 1u64 << k;
            t += 1;
        }
    }
    /// Reports modifiers outside `allowed`, or two that exclude each other, at token `at`.
    fn allow(&mut self, all: u64, allowed: &[u8], at: usize) {
        let both = |a: &[u8], b: &[u8]| a.iter().any(|x| all >> x & 1 != 0) && b.iter().any(|x| all >> x & 1 != 0);
        // Only classes can be abstract and also private or static.
        let class = matches!(self.p.toks.kind(at), CLASS | INTERFACE);
        if self.library_file() {
            return;
        }
        let special = all & (SEALED | OPEN);
        let m = all & !(SEALED | OPEN);
        if m & !allowed.iter().fold(0u64, |s, k| s | 1 << k) != 0 || special != 0 && !class {
            self.error(E::ModifierHere, at);
        } else if both(&[PUBLIC], &[PRIVATE, PROTECTED])
            || both(&[PRIVATE], &[PROTECTED])
            || both(
                &[ABSTRACT],
                if class {
                    &[FINAL]
                } else {
                    &[PRIVATE, STATIC, FINAL, NATIVE, SYNCHRONIZED, DEFAULT]
                },
            )
            || both(&[STRICTFP], &[NATIVE])
            || both(&[DEFAULT], &[PRIVATE, STATIC])
            || both(&[FINAL], &[VOLATILE])
            || all >> FINAL & 1 != 0 && all & (SEALED | OPEN) != 0
            || all & SEALED != 0 && all & OPEN != 0
        {
            self.error(E::ModifierPair, at);
        }
    }
    fn flags(mods: u64) -> u16 {
        let all = [
            (STATIC, STAT),
            (FINAL, FIN),
            (PRIVATE, PRIV),
            (PUBLIC, PUB),
            (PROTECTED, PROT),
            (ABSTRACT, ABS),
            (NATIVE, LATER),
            (DEFAULT, DEFAULTS),
        ];
        all.iter().filter(|(k, _)| mods >> k & 1 != 0).fold(0, |f, x| f | x.1)
    }
    /// The modifiers of the declaration whose children start at `i`; moves `i` to the first other child.
    /// Annotations are kept in `notes`.
    fn head(&mut self, i: &mut usize) -> u64 {
        let mut mods = 0;
        self.notes.clear();
        loop {
            let c = self.kids[*i];
            match self.kind(c) {
                Mods => mods = self.modifiers(self.tok(c)),
                Anno => self.notes.push(c),
                TypeParams => self.typed = c,
                _ => return mods,
            }
            *i += 1
        }
    }
    /// Makes the variables for the type parameters of a declaration whose head was just read.
    fn type_params(&mut self) -> Vec<u32> {
        let n = core::mem::replace(&mut self.typed, NOWHERE);
        let mut vars = Vec::new();
        if n == NOWHERE {
            return vars;
        }
        if !self.library_file() {
            self.gate(n)
        }
        let (from, to) = self.open(n);
        for i in from..to {
            let p = self.kids[i];
            let tok = self.tok(p);
            if self.var_named(&vars, self.word(tok)).is_some() {
                self.error(E::AlreadyDefined, tok);
            }
            let v = self.new_var(self.word(tok));
            self.sym[p] = v;
            vars.push(v)
        }
        self.done(from);
        vars
    }
    /// Reads the bounds of the type parameters of the declaration `n`.
    fn bounds(&mut self, n: usize) {
        let (from, to) = self.open(n);
        let list = (from..to).map(|i| self.kids[i]).find(|c| self.kind(*c) == TypeParams);
        self.done(from);
        let Some(list) = list else { return };
        let (from, to) = self.open(list);
        for i in from..to {
            let p = self.kids[i];
            let _ = self.notes_of(p, crate::notes::T_TPARAM | crate::notes::T_TYPE_POS, true);
            if self.p.tree.size(p) == 1 {
                continue;
            }
            let mut extends = NOWHERE;
            let (pa, pb) = self.open(p);
            let mut j = pa;
            while j < pb {
                let c = self.kids[j];
                if self.kind(c) == Extends {
                    extends = c;
                }
                j += 1;
            }
            self.done(pa);
            if extends == NOWHERE {
                continue;
            }
            let (a, b) = self.open(extends);
            let bound = self.several(a, b);
            self.done(a);
            let v = self.sym[p];
            // Without a bound that can be used nothing is known about its values.
            self.g.vars[v as usize].upper = bound;
        }
        for i in from..to {
            // A variable above itself.
            let first = self.sym[self.kids[i]];
            let mut v = first;
            for _ in from..to {
                let Kind::Var(u) = self.types[self.g.vars[v as usize].upper as usize] else { break };
                v = u;
                if v == first {
                    self.error(E::CyclicClass, self.tok(self.kids[i]));
                    for j in from..to {
                        let v = self.sym[self.kids[j]];
                        self.g.vars[v as usize].upper = ERR
                    }
                }
            }
        }
        self.done(from);
    }
    /// The type made of the types from `a` to `b`: the bounds of a parameter, or those of a cast.
    fn several(&mut self, a: usize, b: usize) -> Ty {
        let mut all: Vec<Ty> = Vec::new();
        let types: Vec<Ty> = (a..b).map(|j| self.type_of(self.kids[j])).collect();
        for (j, t) in (a..b).zip(types) {
            let n = self.kids[j];
            let tok = self.type_place(n);
            let class = self.base(t);
            let e = match self.types[t as usize] {
                _ if t == ERR => continue,
                Kind::Var(_) if j > a => E::TypeNeeded,
                Kind::Var(_) if b > a + 1 => E::VariableBounds,
                Kind::Var(_) => {
                    all.push(t);
                    continue;
                }
                Kind::Class(_) | Kind::Of(..) if j > a && !self.has(class, FACE) => E::NotInterface,
                Kind::Class(_) | Kind::Of(..) if all.iter().any(|x| self.base(*x) == class) => E::RepeatedInterface,
                Kind::Class(_) | Kind::Of(..) => {
                    all.push(t);
                    continue;
                }
                _ => E::TypeNeeded,
            };
            // At the second bound if the first is a variable.
            let tok = if e == E::VariableBounds { self.type_place(self.kids[a + 1]) } else { tok };
            self.error(e, tok);
            break;
        }
        match all[..] {
            [] => ERR,
            [one] => one,
            // `Object` stays, because it is what is left at run time.
            _ => self.made(Kind::Mix(0), &all),
        }
    }
    /// The token where `javac` puts an error about a type.
    pub fn type_place(&self, n: usize) -> usize {
        if matches!(self.kind(n), TyQual | FieldGet) { self.tok(n) - 1 } else { self.tok(n) }
    }
    /// Reports a class in the place of an interface, or the other way round, or a final class, as the type `n` above
    /// another one.
    fn kind_above(&mut self, class: u32, interface: bool, n: usize) {
        let e = match (self.has(class, FACE), interface) {
            (false, true) => E::NotInterface,
            (true, false) => E::NotClass,
            (false, false) if self.has(class, FIN) => E::FinalClass,
            _ => return,
        };
        self.error(e, self.named_place(n));
    }
    /// The place of a supertype of the wrong kind: its name, not its type arguments.
    fn named_place(&self, n: usize) -> usize {
        let mut parts = Vec::new();
        self.p.tree.children(n, &mut parts);
        self.type_place(if self.kind(n) == TyArgs { parts[0] } else { n })
    }
    /// Enters a class and the classes inside it.
    pub fn enter(&mut self, n: usize, file: usize, place: Level) {
        let (outer, local) = (place.class, place.code != 0);
        let annot = self.kind(n) == AnnoType;
        let (interface, constants, record) = (self.kind(n) == Interface || annot, self.kind(n) == Enum, self.kind(n) == Record);
        let tok = self.tok(n);
        let name = self.word(tok);
        let library = file >= self.library;
        if annot && !library && (local || self.below_code(outer, false)) {
            self.error(E::AnnotationDeclHere, tok.saturating_sub(1));
        }
        let (from, to) = self.open(n);
        let mut i = from;
        let mut mods = self.head(&mut i);
        if annot && !library && mods & (OPEN | SEALED) != 0 {
            self.error(E::NonSealedNoParent, tok - 1);
        }
        let mut flags = Self::flags(mods);
        let member = !local && outer != NONE;
        if !member && !local && mods >> PUBLIC & 1 != 0 && !library && self.p.files[file].name.strip_suffix(b".java") != Some(self.p.names.get(name)) {
            self.error(E::PublicFile, tok - 1);
        }
        // A member hides nothing that is around it.
        let (mut c, mut twice) = (outer, false);
        while c != NONE {
            twice |= self.classes[c as usize].name == name;
            c = self.classes[c as usize].outer
        }
        let package = self.imports[file].package;
        let mut c = self.class_of.get(name as usize).copied().unwrap_or(NONE);
        while c != NONE {
            let x = &self.classes[c as usize];
            twice |= x.outer == outer && x.place.code == place.code && x.package == package && x.library == library;
            c = x.next
        }
        if twice && (member || local) {
            self.twice(tok - 1);
        }
        if local && mods & (SEALED | OPEN) != 0 {
            self.error(E::ModifierHere, tok - 1);
            mods &= !(SEALED | OPEN);
        }
        let within = member && self.has(outer, FACE);
        let mut allowed = alloc::vec![PUBLIC, STRICTFP];
        if record {
            allowed.push(FINAL)
        } else if !constants {
            allowed.extend([ABSTRACT, FINAL])
        }
        if outer != NONE && !local {
            allowed.extend([STATIC, PRIVATE, PROTECTED])
        }
        if local && interface {
            allowed.push(STATIC)
        }
        // What an interface is without saying so counts as said.
        let implied = if interface { 1 << ABSTRACT } else { 0 } | if within { 1 << PUBLIC } else { 0 };
        self.allow(mods | implied, &allowed, tok - 1);
        if constants && !local && mods & (SEALED | OPEN) != 0 {
            self.error(E::ModifierHere, tok - 1);
        }
        if twice {
            if !member && !local {
                self.error(E::DuplicateClass, tok - 1);
            }
            return self.done(from);
        }
        if interface {
            flags |= FACE | ABS | STAT
        }
        if within {
            flags |= STAT | PUB
        }
        if record {
            flags |= STAT | FIN;
            if self.record != NONE {
                self.read(self.record)
            }
        }
        let mut sort = 0;
        let mut body = Vec::new();
        self.p.tree.children(self.kids[to - 1], &mut body);
        if constants {
            let (f, s) = self.enum_flags(&body);
            flags |= f;
            sort = s;
            // Not later: the members of a class have to stay together, and others are read then.
            if self.enumeration != NONE {
                self.read(self.enumeration)
            }
        }
        if annot && self.typed != NOWHERE {
            let (a, b) = self.open(self.typed);
            if a < b {
                self.error(E::AnnotationTypeParams, self.tok(self.kids[a]));
            }
            self.done(a);
        }
        let inner = outer != NONE && flags & STAT == 0 && !place.stat;
        if inner && library {
            self.todo("inner classes in the library", n);
        }
        let mut params = self.type_params();
        let own = params.len();
        if inner {
            params.extend_from_slice(&self.classes[outer as usize].params)
        }
        let id = self.new_class(Class {
            params,
            own,
            name,
            package,
            tok,
            node: n,
            library,
            outer,
            flags,
            sort: [
                (constants, IS_ENUM),
                (record, IS_RECORD),
                (mods & SEALED != 0 || sort != 0, IS_SEALED),
                (mods & OPEN != 0, IS_OPEN),
                (annot, IS_ANNOT),
            ]
            .iter()
            .fold(0, |s, x| s | if x.0 { x.1 } else { 0 }),
            file,
            place,
            vars: if local { self.env.vars.clone() } else { Vec::new() },
            number: if local { self.next_number(outer, name) } else { 0 },
            next: self.class_of.get(name as usize).copied().unwrap_or(NONE),
            ..Class::default()
        });
        self.sym[n] = id;
        self.class_of[name as usize] = id;
        if inner {
            self.hide_in(id, OUTER, self.classes[outer as usize].ty)
        }
        for &m in &body {
            if matches!(self.kind(m), Class | Interface | Enum | Record | AnnoType) {
                self.enter(m, file, Level { class: id, ..Level::default() })
            }
        }
        self.classes[id as usize].body = body;
        self.done(from);
    }
    /// The number for the next class with this name in a method of `outer`.
    pub fn next_number(&self, outer: u32, name: u32) -> u32 {
        1 + self.classes.iter().filter(|c| c.number > 0 && c.outer == outer && c.name == name).count() as u32
    }
    /// Reads the imports of a file, once.
    pub fn read_imports(&mut self, file: usize) {
        if !self.imports[file].stars.is_empty() {
            return;
        }
        let env = core::mem::replace(
            &mut self.env,
            Env {
                class: NONE,
                file,
                ..Env::default()
            },
        );
        let lang = self.words.lang;
        let others = self.others(lang);
        self.imports[file].stars.push((lang, others));
        let (from, to) = self.open(self.p.units[file]);
        for i in from..to {
            let n = self.kids[i];
            if matches!(self.kind(n), Import | ImportStar | ImportStatic | ImportStaticStar | ImportModule) {
                self.import(n, file)
            }
        }
        self.done(from);
        for i in 0..self.imports[file].single.len() {
            let s = &self.imports[file].single[i];
            let (name, whole, of, tok) = (s.name, s.whole, s.of, s.tok);
            if of != NONE {
                self.imports[file].single[i].found = self.imported_class(of, name, true)
            }
            let found = self.imports[file].single[i].found;
            if !matches!(found, Named::Class(_) | Named::Later) {
                continue;
            }
            let clash = |stat: bool| {
                self.imports[file].single[..i].iter().any(|s| {
                    s.name == name
                        && (s.of != NONE) == stat
                        && matches!(s.found, Named::Class(_) | Named::Later)
                        && (s.found != found || found == Named::Later && s.whole != whole)
                })
            };
            let own = self.top_class(self.imports[file].package, name, false);
            if clash(false) {
                self.error(E::ImportTwice, tok);
            } else if of == NONE && clash(true) {
                self.error(E::ImportTwiceStatic, tok);
            } else if matches!(own, Named::Class(c) if self.classes[c as usize].file == file) && own != found {
                self.error(E::ImportOwn, tok);
            }
        }
        self.env = env;
    }
    /// Checks what `javac` checks after the first class of a file.
    pub fn late_imports(&mut self, file: usize) {
        let late = core::mem::take(&mut self.imports[file].late);
        for &(tok, class, name) in late.iter().filter(|x| x.1 != NONE) {
            self.header(class);
            self.read_members();
            self.env = Env {
                class: NONE,
                file,
                ..Env::default()
            };
            if self.static_member(class, name) {
            } else if self.known_member(class, name) {
                self.unsupported.get_or_insert(("this member of the library", self.p.toks.pos(tok)));
            } else {
                self.error(E::CannotResolve, tok);
            }
        }
        for (tok, ..) in late.iter().filter(|x| x.1 == NONE) {
            self.error(E::DoesNotExist, *tok);
        }
    }
    /// Reads the members of the classes whose headers were read.
    pub fn read_members(&mut self) {
        while let Some(class) = self.unread.pop() {
            self.members(class)
        }
    }
    fn import(&mut self, n: usize, file: usize) {
        let k = self.kind(n);
        let t = self.tok(n);
        let mut end = t + 1;
        while self.p.toks.kind(end) == DOT && self.p.toks.kind(end + 1) == IDENT {
            end += 2
        }
        let whole = self.dotted(t, end);
        // The last dot in front of a name, or the name itself.
        let dot = if end > t + 1 { end - 2 } else { t };
        if k == ImportModule {
            if self.p.names.get(whole) == b"java.base" {
                self.imports[file].base = true
            } else if self.jdk_has(b"module", self.p.names.get(whole)) {
                self.todo("this module", n);
            } else {
                self.error(E::NoModule, t - 2);
            }
            return;
        }
        // The class or package that is named, without the last part for one static member.
        let (stop, member) = if k == ImportStatic { (dot, self.word(end - 1)) } else { (end, NONE) };
        let found = self.qualified(t, stop);
        match (k, found) {
            (ImportStar, Named::Wrong(E::NotPublic)) => {
                let _ = self.p.errors.pop();
                self.imports[file].late.push((dot, NONE, NONE));
            }
            (ImportStar, Named::None) => {
                if self.package_exists(whole) {
                    let others = self.others(whole);
                    self.imports[file].stars.push((whole, others))
                } else {
                    self.imports[file].late.push((dot, NONE, NONE));
                }
            }
            (ImportStar, Named::Class(c)) => self.imports[file].inside.push(c),
            (Import, found) if found != Named::None => {
                let name = self.word(end - 1);
                self.imports[file].single.push(Single {
                    name,
                    found,
                    whole,
                    of: NONE,
                    tok: t - 1,
                });
            }
            (_, Named::Later) => _ = self.todo("this class of the library", n),
            (_, Named::Class(c)) => {
                if member != NONE {
                    self.imports[file].late.push((t - 2, c, member));
                    self.imports[file].single.push(Single {
                        name: member,
                        found: Named::None,
                        whole,
                        of: c,
                        tok: t - 2,
                    });
                }
                self.imports[file].members.push((c, member));
            }
            (_, Named::Wrong(_)) => {}
            _ => {
                let at = if stop > t + 1 { stop - 2 } else { t };
                let before = self.dotted(t, at);
                let e = if matches!(k, ImportStatic | ImportStaticStar) && at == t {
                    E::ResolveType
                } else if at > t && !self.package_exists(before) {
                    E::DoesNotExist
                } else {
                    E::CannotResolve
                };
                self.error(e, at);
            }
        }
    }
    /// Can `import static` name this member?
    fn static_member(&mut self, class: u32, name: u32) -> bool {
        matches!(self.find_field(class, name, class, STAT), Found::One(_) | Found::Many)
            || self.methods_in(class, name, ERR).iter().any(|m| {
                let x = &self.methods[*m as usize];
                x.flags & STAT != 0 && self.accessible(x.flags, x.class, class)
            })
            || self.imported_class(class, name, true) != Named::None
    }
    /// Does the JDK have a member of this name in a class of the library, or in one it extends?
    pub fn known_member(&self, class: u32, name: u32) -> bool {
        self.above[class as usize].iter().any(|c| {
            let x = &self.classes[*c as usize];
            let mut key = self.p.names.get(x.package).to_vec();
            key.push(b'.');
            key.extend_from_slice(self.p.names.get(x.name));
            x.library && self.jdk_has(&key, self.p.names.get(name))
        })
    }
    /// A class by its full name, from token `t` to before `end`. A wrong one is reported.
    fn qualified(&mut self, t: usize, end: usize) -> Named {
        let mut at = t + 1;
        while at < end {
            // The package is everything before this dot.
            let package = self.dotted(t, at);
            let mut found = self.top_class(package, self.word(at + 1), false);
            if let Named::Class(mut c) = found {
                at += 2;
                while at < end {
                    let name = self.word(at + 1);
                    let own = |x: &Class| x.outer == c && x.name == name;
                    // Inherited classes are only seen if the file with this one comes before.
                    let known = self.classes[c as usize].file < self.env.file || self.classes.iter().any(own);
                    let e = match self.member_class(c, name) {
                        Named::Class(m) if own(&self.classes[m as usize]) || known && at + 2 < end => {
                            c = m;
                            at += 2;
                            continue;
                        }
                        // Only the class that declares a type can be in its full name.
                        Named::Class(_) if known => E::NotCanonical,
                        Named::Wrong(e @ (E::Access | E::NotPublic)) if known => e,
                        _ if self.known_member(c, name) => return Named::Later,
                        _ => E::CannotResolve,
                    };
                    self.error(e, at);
                    return Named::Wrong(e);
                }
                found = Named::Class(c)
            }
            if let Named::Wrong(e) = found {
                let inside = at + 2 < end;
                self.error(if inside { E::ClassAccess } else { e }, if inside { at + 2 } else { at });
            }
            if found != Named::None {
                return found;
            }
            if self.jdk_has(b"package", self.p.names.get(package)) {
                return Named::Later;
            }
            at += 2
        }
        Named::None
    }

    // ---- types ----

    pub fn array(&mut self, of: Ty, n: usize) -> Ty {
        if of == T_VOID {
            return self.error(E::StartOfExpr, self.tok(n));
        }
        let (mut dims, mut t) = (1, of);
        while let Kind::Array(e) = self.types[t as usize] {
            (dims, t) = (dims + 1, e)
        }
        if dims > 255 {
            return self.todo("an array with this many dimensions", n);
        }
        self.array_of(of)
    }
    /// A type in the source.
    pub fn type_of(&mut self, n: usize) -> Ty {
        self.here = n;
        let t = match self.kind(n) {
            TyVoid => T_VOID,
            TyOwn => self.classes[self.env.class as usize].ty,
            TyPrim => match self.p.toks.kind(self.tok(n)) {
                BYTE => T_BYTE,
                SHORT => T_SHORT,
                CHAR => T_CHAR,
                INT => T_INT,
                LONG => T_LONG,
                FLOAT => T_FLOAT,
                DOUBLE => T_DOUBLE,
                _ => T_BOOL,
            },
            TyName if (W_VAR..=W_PERMITS).contains(&self.word(self.tok(n))) => self.error(E::RestrictedUse, self.tok(n)),
            TyQual if matches!(self.word(self.tok(n)), W_VAR | W_YIELD) => self.error(E::RestrictedUse, self.type_place(n)),
            TyName | TyQual | TyArgs => self.named_type(n),
            TyArray => {
                let mut chain = Vec::new();
                let mut cur = n;
                loop {
                    chain.push(cur);
                    let child = self.type_child(cur);
                    if child == NOWHERE {
                        break ERR;
                    }
                    if self.kind(child) == TyArray {
                        cur = child;
                        continue;
                    }
                    let mut t = self.type_of(child);
                    while let Some(a) = chain.pop() {
                        t = self.array(t, a);
                        self.ty[a] = t;
                        self.type_notes(a);
                    }
                    break t;
                }
            }
            Wild => {
                self.type_notes(n);
                self.wild(ANY, T_OBJECT)
            }
            k @ (WildExt | WildSup) => {
                self.type_notes(n);
                let of = self.type_of(n - 1);
                if primitive(of) {
                    self.error(E::TypeNeeded, self.tok(n - 1))
                } else {
                    self.wild(if k == WildExt { EXTENDS } else { SUPER }, of)
                }
            }
            TyInter => {
                let (from, to) = self.open(n);
                let t = self.several(from, to);
                self.done(from);
                t
            }
            _ => self.todo("this type", n),
        };
        self.ty[n] = t;
        t
    }
    /// A type that is named, with or without arguments.
    fn named_type(&mut self, n: usize) -> Ty {
        let (place, args) = self.qualifier(n);
        let c = match place {
            Place::Class(c) => c,
            Place::Value(t) => return t,
            Place::Later => return self.todo("this class of the library", n),
            Place::Package(_) => {
                return self.error(self.unknown(self.env.class), self.tok(n));
            }
            _ => return ERR,
        };
        if self.classes[c as usize].state == 0 && !self.env.header {
            self.header(c)
        }
        self.waited(c);
        let x = &self.classes[c as usize];
        if args.len() == x.params.len() {
            return self.generic(c, &args);
        }
        // `A<String>.B` without the arguments of `B`.
        if x.own > 0 && self.kind(n) == TyQual && (n + 1 - self.p.tree.size(n)..n).any(|m| self.kind(m) == TyArgs) {
            return self.error(E::MissingArguments, self.tok(n) - 1);
        }
        x.ty
    }
    /// The class whose static members a type variable has.
    pub fn class_of(&self, t: Ty) -> Place {
        match self.base(t) {
            NONE => Place::Wrong,
            c => Place::Class(c),
        }
    }
    /// Has the type `n` a wildcard as an argument, so that it cannot stand for a class?
    pub fn has_wildcard(&mut self, n: usize) -> bool {
        if self.kind(n) != TyArgs {
            return false;
        }
        let (from, to) = self.open(n);
        let mut wild = false;
        let mut i = from;
        while i < to {
            let k = self.kind(self.kids[i]);
            if matches!(k, Wild | WildExt | WildSup) {
                wild = true;
                break;
            }
            i += 1;
        }
        self.done(from);
        wild
    }
    /// Compares the type arguments in the parts of `n` of these kinds with the bounds of their parameters.
    pub fn validate_parts(&mut self, n: usize, kinds: &[u8]) {
        if self.generic_at.is_none() {
            return;
        }
        let (from, to) = self.open(n);
        for &k in kinds {
            for i in from..to {
                if self.kind(self.kids[i]) == k {
                    self.validate(self.kids[i])
                }
            }
        }
        self.done(from)
    }
    /// Reports the type parameters of the declaration `n` whose values would have a generic class above them twice,
    /// with different arguments.
    pub fn torn_params(&mut self, n: usize) {
        if self.generic_at.is_none() {
            return;
        }
        let (from, to) = self.open(n);
        let list = (from..to).map(|i| self.kids[i]).find(|c| self.kind(*c) == TypeParams);
        self.done(from);
        let Some(list) = list else { return };
        let (from, to) = self.open(list);
        for i in from..to {
            let p = self.kids[i];
            let bound = self.g.vars[self.sym[p] as usize].upper;
            if self.p.tree.size(p) > 1 && self.p.tree.size(p - 1) > 1 + self.p.tree.size(p - 2) {
                self.check_mixed(bound, self.tok(p))
            }
            if self.torn(bound) {
                self.error(E::TwoArguments, self.tok(p));
            }
        }
        self.done(from)
    }
    /// Compares the type arguments in the type `n` with the bounds of their parameters.
    pub fn validate(&mut self, mut n: usize) {
        while self.kind(n) == TyArray {
            let c = self.type_child(n);
            if c == NOWHERE {
                return;
            }
            if self.kind(c) != TyArray {
                n = c;
                break;
            }
            n = c;
        }
        if !matches!(
            self.kind(n),
            TyArgs | TyQual | WildExt | WildSup | Params | Param | VarParam | TypeParams | TypeParam | Extends | Implements | TyUnion
        ) {
            return;
        }
        let (from, to) = self.open(n);
        if self.kind(n) == TyArgs
            && let Some(i) = self.out_of_bounds(self.ty[n])
        {
            // The arguments, without their annotations, and the first that is written like the bad one.
            let mut args = Vec::new();
            let mut seen = false;
            let mut j = from;
            while j < to {
                let c = self.kids[j];
                if self.kind(c) == Anno {
                    j += 1;
                    continue;
                }
                if seen {
                    args.push(c);
                } else {
                    seen = true;
                }
                j += 1;
            }
            if let Some(&bad) = args.get(i) {
                let named = |c: &Self, k: usize| !matches!(c.kind(k), Wild | WildExt | WildSup) && !matches!(c.types[c.ty[k] as usize], Kind::Of(..) | Kind::Array(_));
                let mut first = NOWHERE;
                for &k in &args {
                    if named(self, k) && named(self, bad) && self.ty[k] == self.ty[bad] {
                        first = k;
                        break;
                    }
                }
                let at = if first == NOWHERE { bad } else { first };
                self.error(E::TypeBounds, self.type_place(at));
            }
        }
        let mut i = from;
        while i < to {
            let c = self.kids[i];
            if self.kind(c) != Anno {
                self.validate(c);
            }
            i += 1;
        }
        self.done(from)
    }
    /// The arguments that the parameters of `class` and of those around it have in the code here.
    /// `None` if there is no object of them.
    fn args_here(&mut self, class: u32) -> Option<Vec<Ty>> {
        let mut l = self.here();
        while l.class != NONE {
            let t = self.this_type(l.class);
            let s = self.super_type(t, class);
            if s != ERR {
                return (!l.stat).then(|| self.args(s).to_vec());
            }
            l = self.outward(l)
        }
        Some(Vec::new())
    }
    /// What the parameters of the classes around `class` have in the code here, as far as there are any.
    pub fn args_around(&mut self, class: u32) -> Vec<Ty> {
        let x = &self.classes[class as usize];
        let some = x.params.len() > x.own;
        let outer = x.outer;
        if some { self.args_here(outer).unwrap_or_default() } else { Vec::new() }
    }
    /// A name in front of a dot in a type: a class, or else a package. For the whole type, `n` is the last part.
    /// A class comes with the arguments known for it: all, only those of the classes around it, or none. A type
    /// parameter is a value.
    pub fn qualifier(&mut self, n: usize) -> (Place, Vec<Ty>) {
        self.qualifier_in(n, false)
    }
    fn qualifier_in(&mut self, n: usize, in_qual: bool) -> (Place, Vec<Ty>) {
        let tok = self.tok(n);
        if self.kind(n) == TyArgs {
            return self.with_args(n);
        }
        let name = self.word(tok);
        let none = Vec::new();
        if self.kind(n) == TyName {
            let place = match self.find_class(name) {
                Named::Class(c) => {
                    let x = &self.classes[c as usize];
                    if x.params.len() == x.own {
                        return (Place::Class(c), none);
                    }
                    if let Some(args) = self.args_here(x.outer) {
                        return (Place::Class(c), args);
                    }
                    self.error(E::NonStatic, tok);
                    Place::Wrong
                }
                Named::Var(v) => Place::Value(self.g.vars[v as usize].ty),
                Named::Later => Place::Later,
                Named::Wrong(e) => {
                    self.error(e, tok);
                    Place::Wrong
                }
                Named::None => Place::Package(name),
            };
            return (place, none);
        }
        let child = if self.kind(n) == TyQual { self.type_child(n) } else { NOWHERE };
        if self.kind(n) == TyQual && child != NOWHERE && matches!(self.kind(child), TyPrim | TyArray) {
            self.type_of(child);
            self.error(if self.kind(child) == TyPrim { E::CannotDeref } else { E::CannotResolve }, tok - 1);
            return (Place::Wrong, none);
        }
        if self.kind(n) != TyQual || child == NOWHERE || !matches!(self.kind(child), TyName | TyQual | TyArgs) {
            self.todo("this type", n);
            return (Place::Wrong, none);
        }
        if self.deep > 500 {
            self.error(E::TooDeep, tok);
            return (Place::Wrong, none);
        }
        self.deep += 1;
        let (before, args) = self.qualifier_in(child, true);
        self.deep -= 1;
        self.type_notes(n);
        let before = match before {
            Place::Value(t) => self.class_of(t),
            p => p,
        };
        let place = self.inside(before, name, tok - 1, in_qual);
        if let (Place::Class(q), Place::Class(c)) = (before, place) {
            let whole = args.len() == self.classes[q as usize].params.len();
            if self.has(c, STAT) {
                let (from, to) = self.open(n);
                let mut has = false;
                let mut i = from;
                while i < to {
                    if self.kind(self.kids[i]) == TyArgs {
                        has = true;
                        break;
                    }
                    i += 1;
                }
                self.done(from);
                if has {
                    self.error(E::StaticOfGeneric, tok - 1);
                    return (Place::Wrong, none);
                }
            } else if whole && !args.is_empty() {
                let t = self.generic(q, &args);
                let t = self.super_type(t, self.classes[c as usize].outer);
                return (place, self.args(t).to_vec());
            }
        }
        (place, none)
    }
    /// A class with its type arguments.
    fn with_args(&mut self, n: usize) -> (Place, Vec<Ty>) {
        if !self.library_file() {
            self.gate(n)
        }
        let tok = self.tok(n);
        let (from, to) = self.open(n);
        let base = self.type_child(n);
        if base == NOWHERE {
            return (Place::Wrong, Vec::new());
        }
        let (mut place, around) = self.qualifier(base);
        self.type_notes(n);
        if let Place::Package(_) = place {
            self.named_type(base);
            place = Place::Wrong
        }
        let mut args = Vec::new();
        let mut i = from;
        while i < to && self.kids[i] != base {
            i += 1;
        }
        i += 1;
        while i < to {
            let a = self.kids[i];
            match self.kind(a) {
                Anno => {}
                Diamond => {
                    self.done(from);
                    self.todo("<>", a);
                    return (Place::Wrong, around);
                }
                _ => {
                    let t = self.type_of(a);
                    args.push(if primitive(t) || t == T_VOID { self.error(E::TypeNeeded, self.tok(a)) } else { t })
                }
            }
            i += 1;
        }
        self.done(from);
        let class = match place {
            Place::Class(c) => c,
            Place::Value(_) => {
                self.error(E::TypeNeeded, self.tok(base));
                return (Place::Wrong, args);
            }
            p => return (p, args),
        };
        let x = &self.classes[class as usize];
        let e = if x.own == 0 {
            E::NoTypeParameters
        } else if x.own != args.len() {
            E::TypeCount
        } else if x.own + around.len() != x.params.len() {
            E::RawOuter
        } else if args.contains(&ERR) {
            return (Place::Wrong, args);
        } else {
            args.extend(around);
            self.ty[n] = self.generic(class, &args);
            return (place, args);
        };
        self.error(e, tok);
        (Place::Wrong, args)
    }
    /// The class `name` in a class or package. If a package may follow, an unknown name is one.
    pub fn inside(&mut self, before: Place, name: u32, dot: usize, package: bool) -> Place {
        match before {
            Place::Class(c) => match self.member_class(c, name) {
                Named::Class(m) => Place::Class(m),
                Named::Wrong(e) => {
                    self.error(e, dot);
                    Place::Wrong
                }
                _ => {
                    if self.known_member(c, name) {
                        return Place::Later;
                    }
                    self.error(self.unknown(c), dot);
                    Place::Wrong
                }
            },
            Place::Package(p) => match self.top_class(p, name, false) {
                Named::Class(c) => Place::Class(c),
                Named::Later => Place::Later,
                Named::None if package => Place::Package(self.join(p, name)),
                Named::Wrong(e) => {
                    self.error(e, dot);
                    Place::Wrong
                }
                _ => {
                    self.error(if self.package_exists(p) { E::CannotResolve } else { E::DoesNotExist }, dot);
                    Place::Wrong
                }
            },
            other => other,
        }
    }

    // ---- headers ----

    /// Reads the supertypes of a class, and first those of the classes it depends on.
    pub fn header(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        let (state, outer, node, implicit, tok, file) = (x.state, x.outer, x.node, x.implicit, x.tok, x.file);
        if state == 2 {
            return;
        }
        if state == 1 {
            self.error(E::CyclicClass, tok - 1);
            return;
        }
        if self.deep > 200 {
            self.todo("a chain of this many classes", node);
            // The chain ends here, so that it cannot become a circle later.
            let x = &mut self.classes[class as usize];
            (x.state, x.sup) = (2, OBJECT);
            return;
        }
        self.deep += 1;
        self.read_imports(file);
        if outer != NONE && self.classes[outer as usize].state == 0 {
            self.header(outer);
        }
        self.classes[class as usize].state = 1;
        let after = self.fresh.len();
        let mut sup = if class == OBJECT { NONE } else { OBJECT };
        let (mut interfaces, mut direct) = (Vec::new(), Vec::new());
        let x = &self.classes[class as usize];
        let own = x.params[..x.own].to_vec();
        let errors = self.p.errors.len();
        let annot = self.is_annotation(class);
        if !implicit {
            let interface = self.has(class, FACE);
            let (from, to) = self.open(node);
            for i in from..to {
                let c = self.kids[i];
                let k = self.kind(c);
                if !matches!(k, Extends | Implements) {
                    continue;
                }
                let env = self.header_env(class, true);
                let env = core::mem::replace(&mut self.env, env);
                self.type_notes(c);
                self.env = env;
                let (a, b) = self.open(c);
                for j in a..b {
                    let n = self.kids[j];
                    if self.kind(n) == Anno {
                        continue;
                    }
                    let env = self.header_env(class, true);
                    let env = core::mem::replace(&mut self.env, env);
                    let before = self.p.errors.len();
                    if self.kind(n) == TyArgs {
                        // What it is counts before its arguments.
                        let (a, _) = self.open(n);
                        let name = self.kids[a];
                        self.done(a);
                        let place = self.qualifier(name).0;
                        self.p.errors.truncate(before);
                        if let Place::Class(s) = place {
                            self.kind_above(s, k == Implements || interface, n)
                        }
                    }
                    let t = if self.p.errors.len() > before { ERR } else { self.type_of(n) };
                    let place = self.type_place(n);
                    if self.has_wildcard(n) {
                        self.error(E::TypeNeeded, self.named_place(n));
                    } else if let Kind::Class(s) | Kind::Of(s, _) = self.types[t as usize] {
                        let before = self.p.errors.len();
                        if k == Implements && self.classes[s as usize].flags & FACE == 0 {
                            self.error(E::NotInterface, self.named_place(n));
                        }
                        // `class A extends A.B` also needs A itself.
                        let mut o = s;
                        while o != NONE && self.p.errors.len() == before {
                            if self.classes[o as usize].state != 2 && (o != outer || o == s) && !self.around(o, class) {
                                self.header(o)
                            }
                            o = self.classes[o as usize].outer
                        }
                        let f = self.classes[s as usize].flags;
                        if self.p.errors.len() > before {
                        } else if k == Implements || interface {
                            if f & FACE == 0 {
                                self.kind_above(s, true, n)
                            } else if annot && k == Extends {
                                self.error(E::AnnotationExtends, self.type_place(n));
                            } else if interfaces.contains(&s) {
                                self.error(E::RepeatedInterface, place);
                            } else {
                                interfaces.push(s);
                                direct.push(t)
                            }
                        } else if s == self.enumeration && !self.is_enum(class) {
                            self.error(E::EnumNoSubclassing, self.classes[class as usize].tok - 1);
                        } else if self.is_enum(s) && !self.is_enum(class) {
                            let at = self.classes[class as usize].tok - 1;
                            if f & FIN != 0 {
                                self.kind_above(s, false, n);
                                self.error(E::EnumNotExtensible, at);
                            } else {
                                let mut c = class;
                                while c != NONE && self.classes[c as usize].place.code == 0 {
                                    c = self.classes[c as usize].outer
                                }
                                let e = if c != NONE {
                                    E::LocalExtendSealed
                                } else if self.has(class, FIN) || self.classes[class as usize].sort & (IS_SEALED | IS_OPEN) != 0 {
                                    E::EnumNotExtensible
                                } else {
                                    E::NonSealedExpected
                                };
                                self.error(e, at);
                            }
                        } else if f & (FACE | FIN) != 0 {
                            self.kind_above(s, false, n)
                        } else if s == self.record {
                            self.error(E::InvalidSuperRecord, self.tok(node).saturating_sub(1));
                        } else {
                            sup = s;
                            direct.insert(0, t)
                        }
                    } else if t != ERR {
                        self.error(E::TypeNeeded, place);
                    }
                    self.env = env;
                }
                self.done(a);
            }
            self.done(from);
        }
        if self.p.errors.len() > errors {
            (sup, interfaces) = (OBJECT, Vec::new());
            direct.clear()
        }
        if annot {
            let a = self.annotation_class();
            if a != NONE && !interfaces.contains(&a) {
                interfaces.push(a);
                direct.push(self.classes[a as usize].ty);
            }
        }
        if self.is_enum(class) {
            sup = self.enumeration;
            self.hide_enum(class);
            direct.insert(0, self.generic(sup, &[self.classes[class as usize].ty]))
        }
        if self.is_record(class) {
            sup = self.record;
            direct.insert(0, self.classes[sup as usize].ty)
        }
        let c = &mut self.classes[class as usize];
        (c.sup, c.interfaces, c.direct) = (sup, interfaces, direct);
        let mut above = self.all_above(class);
        let mut links = 0;
        let mut s = sup;
        while s != NONE {
            links += 1;
            s = self.classes[s as usize].sup
        }
        if above.len() > 256 || links > 60 {
            self.todo("this many supertypes", node);
            above.truncate(1);
            self.classes[class as usize].sup = OBJECT;
        }
        self.above[class as usize] = above;
        self.permit(class);
        self.classes[class as usize].rank = self.rank(class);
        self.classes[class as usize].state = 2;
        if self.above[class as usize].iter().any(|c| !self.classes[*c as usize].params.is_empty()) {
            self.set_supers(class)
        }
        if !own.is_empty() {
            let env = self.header_env(class, false);
            let env = core::mem::replace(&mut self.env, env);
            self.bounds(node);
            self.env = env
        }
        self.deep -= 1;
        // `javac` reads the members of a class, then those of its supertypes, then goes on with what waited.
        if !self.classes[class as usize].library {
            self.fresh.insert(after, class)
        }
        if self.deep == 0 {
            while let Some(c) = self.fresh.pop() {
                self.unread.push(c)
            }
        }
    }
    /// Enters a class with its superclass and interfaces that are sealed and do not say whom they permit, and the
    /// classes that it permits itself.
    fn permit(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        if x.library || x.implicit || x.name == self.words.empty {
            return;
        }
        let (node, file, local, sort) = (x.node, x.file, x.place.code != 0, x.sort);
        for t in x.direct.clone() {
            let s = self.base(t);
            let y = &self.classes[s as usize];
            if y.sort & IS_SEALED != 0 && y.file == file && !local && self.part_of(y.node, Permits).is_none() {
                self.classes[s as usize].permits.push(class)
            }
        }
        if sort & IS_SEALED != 0
            && let Some(list) = self.part_of(node, Permits)
        {
            let env = self.header_env(class, true);
            let env = core::mem::replace(&mut self.env, env);
            let (from, to) = self.open(list);
            for i in from..to {
                let t = self.type_of(self.kids[i]);
                if let Kind::Class(c) | Kind::Of(c, _) = self.types[t as usize] {
                    self.classes[class as usize].permits.push(c)
                } else if let Kind::Var(_) = self.types[t as usize] {
                    self.error(E::ForwardReference, self.type_place(self.kids[i]));
                }
            }
            self.done(from);
            self.env = env
        }
    }
    /// A named local class can be diagnosed before an unchecked superclass with no permitted subclasses.
    pub fn local_sealed(&mut self, class: u32, sup: u32) {
        if sup != NONE {
            let p = &self.classes[sup as usize];
            let x = &self.classes[class as usize];
            let tok = x.tok;
            if p.sort & IS_SEALED != 0
                && !p.checked
                && p.permits.is_empty()
                && self.below_code(class, false)
                && self.kind(x.node) == Class
                && self.part_of(p.node, Permits).is_none()
            {
                self.error(E::LocalExtendSealed, tok - 1);
            }
        }
    }
    /// Checks a sealed class and its `permits`, and a class against its sealed supertypes.
    pub fn sealed(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        if x.implicit || x.name == self.words.empty {
            return;
        }
        if x.sort & IS_SEALED != 0 && x.sort & IS_ENUM == 0 {
            let (node, tok, none) = (x.node, x.tok, x.permits.is_empty());
            match self.part_of(node, Permits) {
                Some(list) => self.check_permits(class, list),
                None if none => _ = self.error(E::SealedNoSubclass, tok - 1),
                None => {}
            }
        }
        let x = &self.classes[class as usize];
        let (tok, sort, flags, sup, n) = (x.tok, x.sort, x.flags, x.sup, x.interfaces.len());
        let local = self.below_code(class, false);
        let mut sealed_parent = false;
        for i in 0..n + 1 {
            let p = if i == 0 { sup } else { self.classes[class as usize].interfaces[i - 1] };
            if p == NONE || self.classes[p as usize].sort & IS_SEALED == 0 {
                continue;
            }
            sealed_parent = true;
            if local {
                self.error(E::LocalExtendSealed, tok - 1);
                break;
            }
            if !self.classes[p as usize].permits.contains(&class) {
                self.error(E::InheritSealed, tok - 1);
                continue;
            }
            if flags & FACE != 0 {
                if sort & (IS_SEALED | IS_OPEN) == 0 {
                    self.error(E::InterfaceExpected, tok - 1);
                    break;
                }
            } else if !self.is_enum(class) && flags & FIN == 0 && sort & (IS_SEALED | IS_OPEN) == 0 {
                self.error(E::NonSealedExpected, tok - 1);
                break;
            }
        }
        if sort & IS_OPEN != 0 && !sealed_parent && self.classes[class as usize].place.code == 0 {
            self.error(E::NonSealedNoParent, tok - 1);
        }
    }
    fn check_permits(&mut self, class: u32, list: usize) {
        let env = self.header_env(class, true);
        let env = core::mem::replace(&mut self.env, env);
        let package = self.classes[class as usize].package;
        let (from, to) = self.open(list);
        let mut seen = Vec::new();
        for i in from..to {
            let n = self.kids[i];
            let t = self.type_of(n);
            let at = self.type_place(n);
            match self.types[t as usize] {
                Kind::Class(c) | Kind::Of(c, _) => {
                    let direct = self.classes[c as usize].direct.iter().any(|x| self.base(*x) == class);
                    if c == class || seen.contains(&c) {
                        self.error(E::InvalidPermits, at);
                    } else if self.classes[c as usize].package != package {
                        self.error(E::SealedDiffPackage, at);
                    } else if !direct {
                        self.error(E::InvalidPermits, at);
                    } else {
                        seen.push(c);
                    }
                }
                _ => {}
            }
        }
        self.done(from);
        self.env = env;
    }
    /// The child of this kind.
    fn part_of(&mut self, n: usize, kind: u8) -> Option<usize> {
        let (from, to) = self.open(n);
        let found = (from..to).map(|i| self.kids[i]).find(|k| self.kind(*k) == kind);
        self.done(from);
        found
    }
    /// Where the header of a class stands.
    pub fn header_env(&self, class: u32, header: bool) -> Env {
        let x = &self.classes[class as usize];
        Env {
            class: x.outer,
            code: x.place.code,
            file: x.file,
            header,
            stat: x.flags & STAT != 0 || x.place.stat,
            vars: x.params[..x.own].to_vec(),
            local: if x.place.code != 0 { class } else { 0 },
            ..Env::default()
        }
    }
    pub fn rank(&self, class: u32) -> u32 {
        let x = &self.classes[class as usize];
        let above = core::iter::once(&x.sup).chain(&x.interfaces).filter(|s| **s != NONE);
        above.map(|s| self.classes[*s as usize].rank + 1).max().unwrap_or(0)
    }
    /// The class, its superclasses, then every interface once.
    pub fn all_above(&self, class: u32) -> Vec<u32> {
        let x = &self.classes[class as usize];
        let mut cap = 1;
        if x.sup != NONE {
            cap += self.above[x.sup as usize].len()
        }
        for k in 0..x.interfaces.len() {
            cap += self.above[x.interfaces[k] as usize].len()
        }
        let mut above = Vec::with_capacity(cap);
        above.push(class);
        if x.interfaces.is_empty() {
            if x.sup != NONE {
                above.extend_from_slice(&self.above[x.sup as usize])
            }
            return above;
        }
        for k in 0..x.interfaces.len() + 1 {
            let s = if k == 0 { x.sup } else { x.interfaces[k - 1] };
            if s == NONE {
                continue;
            }
            let list = &self.above[s as usize];
            for i in 0..list.len() {
                let c = list[i];
                let mut seen = false;
                for j in 0..above.len() {
                    if above[j] == c {
                        seen = true;
                        break;
                    }
                }
                if !seen {
                    above.push(c)
                }
            }
        }
        above
    }
    /// Is `class` the same as `outer` or inside it, with the header of `outer` done?
    fn around(&self, outer: u32, class: u32) -> bool {
        let mut c = self.classes[class as usize].outer;
        while c != NONE && c != outer {
            c = self.classes[c as usize].outer
        }
        c != NONE && self.classes[outer as usize].state == 2
    }

    // ---- members ----

    /// Errors in the header of a record, reported when the class is checked.
    fn record_header(&mut self, class: u32) {
        let node = self.classes[class as usize].node;
        let Some(params) = self.child_of(node, Params) else { return };
        let (a, b) = self.open(params);
        for i in a..b {
            let c = self.kids[i];
            let tok = self.tok(c);
            if matches!(
                self.p.names.get(self.word(tok)),
                b"clone" | b"finalize" | b"getClass" | b"hashCode" | b"notify" | b"notifyAll" | b"toString" | b"wait"
            ) {
                let at = self.pos(tok);
                self.classes[class as usize].errors.push((E::RecordComponentName, at));
            }
            if self.kind(c - 1) == TyVoid {
                let at = self.pos(self.tok(c - 1));
                self.classes[class as usize].errors.push((E::VoidHere, at));
            }
        }
        self.done(a);
    }
    pub fn members(&mut self, class: u32) {
        self.entering += 1;
        let x = &self.classes[class as usize];
        let (nodes, file, implicit, node) = (x.body.clone(), x.file, x.implicit, x.node);
        let interface = self.has(class, FACE);
        let annot = self.is_annotation(class);
        self.env = Env { class, file, ..Env::default() };
        if self.is_record(class) {
            self.record_header(class);
        }
        let start = self.members.len();
        let oldest = self.methods.len();
        let mut constructor = interface;
        let mut made = !self.is_enum(class);
        for n in nodes {
            if !made && self.kind(n) != EnumConst {
                made = true;
                self.enum_members(class)
            }
            if matches!(self.kind(n), Class | Interface | Enum | Record | AnnoType) {
                if self.sym[n] != NONE {
                    self.members.push(Member::Class(self.sym[n]))
                }
                continue;
            }
            let (from, to) = self.open(n);
            let mut i = from;
            match self.kind(n) {
                Init | StaticInit => {
                    let stat = self.kind(n) == StaticInit;
                    self.members.push(Member::Init(n, stat))
                }
                EnumConst => {
                    let _ = self.notes_of(n, crate::notes::T_FIELD, true);
                    self.field(class, n - 1, self.classes[class as usize].ty, PUB | STAT | FIN | CONSTANT)
                }
                Field => {
                    let mods = self.head(&mut i);
                    let _ = self.notes_of(n, crate::notes::T_FIELD, true);
                    self.env.stat = interface || mods >> STATIC & 1 != 0;
                    let ty = self.type_of(self.kids[i]);
                    self.inadmissible(n, self.kids[i], crate::notes::T_FIELD);
                    let mut flags = Self::flags(mods);
                    for j in i + 1..to {
                        let v = self.kids[j];
                        if interface {
                            self.allow(mods, &[PUBLIC, STATIC, FINAL], self.tok(v));
                            flags |= PUB | STAT | FIN;
                        } else {
                            self.allow(mods, &[PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, TRANSIENT, VOLATILE], self.tok(v));
                        }
                        self.field(class, v, ty, flags);
                    }
                }
                RecField => {
                    self.env.stat = false;
                    let mut ty = self.type_of(self.kids[from]);
                    if ty == T_VOID {
                        ty = ERR
                    }
                    self.field(class, n - 1, ty, PRIV | FIN)
                }
                k @ (RecGet | RecCtor) => {
                    if k == RecCtor {
                        self.record_methods(class)
                    }
                    self.env.stat = false;
                    let first = self.params.len();
                    let (name, ret, flags) = if k == RecGet {
                        (self.word(self.tok(n)), self.type_of(self.kids[from]), PUB)
                    } else {
                        (self.words.init, T_VOID, self.classes[class as usize].flags & (PUB | PROT | PRIV))
                    };
                    let variable = self.param_types(self.kids[to - 2], k == RecCtor, k == RecCtor);
                    if variable {
                        self.classes[class as usize].flags |= VARIABLE;
                    }
                    constructor = true;
                    let params = (first, self.params.len());
                    if self.own_method(class, name, params) == NONE {
                        let m = Method {
                            class,
                            name,
                            node: n,
                            body: Some(n - 1),
                            params,
                            ret,
                            flags: flags | if variable { VARIABLE } else { 0 },
                            ..Method::default()
                        };
                        self.method_decl(oldest, m)
                    }
                }
                k @ (Method | AnnoMethod | Ctor | CompactCtor) => {
                    let mods = self.head(&mut i);
                    let tok = self.tok(n);
                    let is_method = matches!(k, Method | AnnoMethod);
                    let mut flags = Self::flags(mods);
                    self.env.stat = flags & STAT != 0;
                    let over = self.notes_of(
                        n,
                        if is_method { crate::notes::T_METHOD } else { crate::notes::T_CTOR },
                        !is_method || self.kind(self.kids[i]) != TyVoid,
                    );
                    if annot && !self.classes[class as usize].library && self.typed != NOWHERE {
                        let (a, b) = self.open(self.typed);
                        if a < b {
                            self.error(E::AnnotationMembersTypeParams, self.tok(self.kids[a]));
                        }
                        self.done(a);
                    }
                    let vars = self.type_params();
                    if !vars.is_empty() {
                        self.env.vars = vars.clone();
                        self.bounds(n)
                    }
                    let mut ret = T_VOID;
                    let mut name = self.words.init;
                    let result = self.kids[i];
                    if !is_method && self.is_enum(class) {
                        constructor = true;
                        flags |= PRIV;
                        self.allow(mods, &[PRIVATE], tok);
                    } else if !is_method {
                        constructor = true;
                        self.allow(mods, &[PUBLIC, PRIVATE, PROTECTED], tok);
                    } else {
                        name = self.word(tok);
                        i += 1;
                        if annot {
                            let implied = (1 << PUBLIC) | (1 << ABSTRACT);
                            self.allow(mods | implied, &[PUBLIC, ABSTRACT], tok);
                            flags |= PUB | ABS;
                        } else if interface {
                            // A method is public unless it says private, and abstract without a word against it.
                            let implied = if mods >> PRIVATE & 1 == 0 { 1 << PUBLIC } else { 0 };
                            self.allow(mods | implied, &[PUBLIC, PRIVATE, STATIC, ABSTRACT, DEFAULT, STRICTFP], tok);
                            if mods >> STRICTFP & 1 != 0 && flags & (PRIV | STAT | DEFAULTS) == 0 {
                                self.error(E::ModifierHere, tok);
                            }
                            if flags & PRIV == 0 {
                                flags |= PUB
                            }
                            if flags & (PRIV | STAT | DEFAULTS) == 0 {
                                flags |= ABS
                            }
                        } else {
                            let all = [PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, ABSTRACT, SYNCHRONIZED, STRICTFP, NATIVE];
                            self.allow(mods, &all[..all.len() - self.is_record(class) as usize], tok);
                            if mods >> ABSTRACT & 1 != 0 && mods >> STRICTFP & 1 != 0 {
                                self.error(E::ModifierPair, tok);
                            }
                        }
                    }
                    let first = self.params.len();
                    let mut body = None;
                    let mut variable = false;
                    let mut throws = Vec::new();
                    for j in i..to {
                        let c = self.kids[j];
                        match self.kind(c) {
                            Params => {
                                if annot && !self.classes[class as usize].library && self.p.tree.size(c) > 1 {
                                    let p = self.p.tree.before_all(c);
                                    self.error(E::AnnotationMembersParams, self.tok(p));
                                } else if !(annot && self.p.tree.size(c) > 1) {
                                    variable = self.param_types(c, false, !is_method);
                                }
                                if is_method {
                                    ret = self.type_of(result);
                                    self.inadmissible(n, result, crate::notes::T_METHOD);
                                }
                            }
                            Block => body = Some(c),
                            Throws => {
                                let (a, b) = self.open(c);
                                if annot && !self.classes[class as usize].library {
                                    let mut j = a;
                                    while j < b && !crate::notes::is_type(self.kind(self.kids[j])) {
                                        j += 1;
                                    }
                                    if j < b {
                                        let first = self.kids[j];
                                        let at = if self.kind(first) == TyQual { self.tok(first) - 1 } else { self.tok(first) };
                                        self.error(E::AnnotationThrows, at);
                                    }
                                }
                                self.type_notes(c);
                                for t in a..b {
                                    let t = self.kids[t];
                                    if self.kind(t) == Anno {
                                        continue;
                                    }
                                    // Only here, `record`, `sealed` and `permits` are names like any other.
                                    let plain = self.kind(t) == TyName && !matches!(self.word(self.tok(t)), W_VAR | W_YIELD);
                                    if plain {
                                        self.here = t;
                                        self.ty[t] = self.named_type(t)
                                    } else {
                                        self.type_of(t);
                                    }
                                    throws.push(self.ty[t])
                                }
                                self.done(a);
                            }
                            Dims => ret = self.with_dims(ret, c),
                            _ if k == AnnoMethod => {}
                            _ => _ = self.todo("this method", c),
                        }
                    }
                    if variable {
                        flags |= VARIABLE
                    }
                    if k == AnnoMethod {
                        flags |= HAS_DEFAULT;
                    }
                    let m = Method {
                        class,
                        name,
                        node: n,
                        body,
                        params: (first, self.params.len()),
                        ret,
                        throws,
                        vars,
                        flags,
                        over,
                        ..Method::default()
                    };
                    self.method_decl(oldest, m);
                    self.env.vars.clear()
                }
                _ => _ = self.todo("this member", n),
            }
            self.done(from);
        }
        if !made {
            self.enum_members(class)
        }
        if !constructor {
            let access = match self.is_enum(class) {
                true => PRIV,
                false => self.classes[class as usize].flags & (PUB | PROT | PRIV),
            };
            let at = self.params.len();
            let m = Method {
                class,
                name: self.words.init,
                node: if implicit { NOWHERE } else { node },
                params: (at, at),
                ret: T_VOID,
                flags: access,
                ..Method::default()
            };
            self.method_decl(oldest, m);
        }
        self.classes[class as usize].members = (start, self.members.len());
        self.entering -= 1;
        if self.entering == 0 && !self.noted.is_empty() {
            self.check_late_notes()
        }
    }
    /// The annotations of a class.
    pub fn class_notes(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        if x.implicit {
            return;
        }
        let node = x.node;
        let annot = self.is_annotation(class);
        self.env = self.header_env(class, true);
        let place = if annot {
            crate::notes::T_TYPE | crate::notes::T_ANNOT
        } else {
            crate::notes::T_TYPE
        };
        let before = self.p.errors.len();
        let _ = self.notes_of(node, place, true);
        if annot && self.p.errors.len() == before {
            self.check_repeatable(class);
        }
    }
    /// The type of `name[]`, which adds dimensions to the declared type.
    pub fn with_dims(&mut self, mut ty: Ty, dims: usize) -> Ty {
        let mut t = self.tok(dims);
        while self.p.toks.kind(t) == LBRACK {
            ty = self.array(ty, dims);
            t += 2
        }
        ty
    }
    fn field(&mut self, class: u32, v: usize, mut ty: Ty, mut flags: u16) {
        let tok = self.tok(v);
        let name = self.word(tok);
        if self.p.tree.size(v) > 1 {
            let (from, to) = self.open(v);
            if self.kind(self.kids[from]) == Dims {
                ty = self.with_dims(ty, self.kids[from]);
            }
            if self.kind(self.kids[to - 1]) != Dims {
                flags |= HAS_INIT
            }
            self.done(from);
        }
        if flags & HAS_INIT == 0 && self.has(class, FACE) {
            // The parser of `javac` misses the `=`.
            let at = self.p.toks.pos(tok) + self.p.names.get(name).len() as u32;
            self.p.errors.insert(0, (E::Expected, at));
        }
        self.grow(name);
        let mut f = self.field_of[name as usize];
        while f != NONE && self.fields[f as usize].class != class {
            f = self.fields[f as usize].next
        }
        if f != NONE {
            self.error(E::AlreadyDefined, tok);
            return;
        }
        self.sym[v] = self.fields.len() as u32 | FIELD;
        self.enter_field(Var {
            name,
            tok,
            ty,
            flags,
            node: v,
            class,
            ..Var::default()
        });
    }
    pub fn enter_field(&mut self, mut v: Var) {
        let id = self.fields.len() as u32;
        v.next = core::mem::replace(&mut self.field_of[v.name as usize], id);
        self.fields.push(v);
        self.members.push(Member::Field(id));
    }
    /// The method of the class itself that takes these parameters, by what is left of them at run time.
    pub fn own_method(&mut self, class: u32, name: u32, params: (usize, usize)) -> u32 {
        let mut m = self.method_of.get(name as usize).copied().unwrap_or(NONE);
        while m != NONE {
            let x = &self.methods[m as usize];
            let (own, next) = (x.params, x.next);
            if x.class == class
                && own.1 - own.0 == params.1 - params.0
                && (0..own.1 - own.0).all(|i| self.erased(self.params[own.0 + i]) == self.erased(self.params[params.0 + i]))
            {
                break;
            }
            m = next
        }
        m
    }
    pub fn enter_method(&mut self, mut m: Method) {
        let id = self.methods.len() as u32;
        m.next = core::mem::replace(&mut self.method_of[m.name as usize], id);
        self.methods.push(m);
        self.members.push(Member::Method(id));
    }
    /// Adds the types of the parameters, and returns whether the last one takes any number of arguments.
    pub fn param_types(&mut self, params: usize, components: bool, ctor: bool) -> bool {
        let class = self.env.class;
        let stat = self.env.stat;
        let (from, to) = self.open(params);
        let mut variable = false;
        let mut i = from;
        while i < to {
            let p = self.kids[i];
            if self.kind(p) == Receiver {
                if !self.library_file() {
                    let _ = self.notes_of(p, crate::notes::T_TYPE_POS | crate::notes::T_RECV, true);
                    self.receiver_param(p, class, ctor, stat);
                }
                i += 1;
                continue;
            }
            if variable {
                self.error(E::VariableLast, self.tok(self.kids[i - 1]));
            }
            let place = if components {
                crate::notes::T_FIELD | crate::notes::T_METHOD | crate::notes::T_PARAM | crate::notes::T_RECORD
            } else {
                crate::notes::T_PARAM
            };
            let _ = self.notes_of(p, place, true);
            if components && !self.classes[class as usize].library {
                let safe = self.library_class(self.words.lang, "SafeVarargs");
                if let Some(note) = self.has_note(p, safe) {
                    self.error(E::SafeVarargsHere, self.tok(note));
                }
            }
            let (a, b) = self.open(p);
            let mut ty = ERR;
            let mut tr = NOWHERE;
            let mut j = a;
            while j < b {
                let c = self.kids[j];
                ty = match self.kind(c) {
                    // The parser allows only `final`.
                    Mods | Anno => ty,
                    Dims => self.with_dims(ty, c),
                    // See `void_params`.
                    TyVoid => ERR,
                    _ => {
                        tr = c;
                        self.type_of(c)
                    }
                };
                j += 1;
            }
            self.inadmissible(p, tr, place);
            if self.kind(p) == VarParam {
                variable = true;
                ty = self.array(ty, p)
            }
            let mut twice = false;
            j = from;
            while j < i {
                let q = self.kids[j];
                if self.kind(q) != Receiver && self.word(self.tok(q)) == self.word(self.tok(p)) {
                    twice = true;
                    break;
                }
                j += 1;
            }
            if twice && self.p.toks.kind(self.tok(p)) == IDENT {
                self.error(if variable { E::ArrayAndVariable } else { E::AlreadyDefined }, self.tok(p));
            }
            self.done(a);
            self.params.push(ty);
            i += 1;
        }
        self.done(from);
        variable
    }
    /// Reports the parameters of type `void` in this list. `javac` finds them after everything else in the header.
    pub fn void_params(&mut self, list: usize) {
        for k in list + 1 - self.p.tree.size(list)..list {
            if self.kind(k) == TyVoid {
                self.error(E::VoidHere, self.tok(k));
            }
        }
    }
    /// Adds a method to a class whose first one has the number `oldest`.
    fn method_decl(&mut self, oldest: usize, m: Method) {
        let tok = if m.node == NOWHERE { 0 } else { self.tok(m.node) };
        self.grow(m.name);
        let mut o = self.method_of[m.name as usize];
        while o != NONE && o as usize >= oldest {
            let other = &self.methods[o as usize];
            if other.class == m.class && other.vars.is_empty() && m.vars.is_empty() && self.params[other.params.0..other.params.1] == self.params[m.params.0..m.params.1]
            {
                let e = if (other.flags ^ m.flags) & VARIABLE != 0 {
                    E::ArrayAndVariable
                } else {
                    E::AlreadyDefined
                };
                self.error(e, tok);
                return;
            }
            o = other.next;
        }
        let slots: usize = self.params[m.params.0..m.params.1]
            .iter()
            .map(|&t| match t {
                T_LONG | T_DOUBLE => 2,
                _ => 1,
            })
            .sum::<usize>()
            + usize::from(m.flags & STAT == 0);
        if slots > 255 {
            self.error(E::LimitParameters, tok);
        }
        if m.node != NOWHERE && !matches!(self.kind(m.node), Class | Enum | Body) {
            self.sym[m.node] = self.methods.len() as u32;
        }
        let name = m.name;
        self.enter_method(m);
        if self.same_as_before(oldest, self.methods.len() as u32 - 1, tok) {
            let next = self.methods.pop().map_or(NONE, |m| m.next);
            self.method_of[name as usize] = next;
            self.members.pop();
        }
    }
    /// Reports a method that has the parameters of another one in its class, or the same ones at run time.
    /// Returns whether it does not count.
    fn same_as_before(&mut self, oldest: usize, m: u32, tok: usize) -> bool {
        let class = self.methods[m as usize].class;
        let mut o = self.methods[m as usize].next;
        while o != NONE && o as usize >= oldest {
            let next = self.methods[o as usize].next;
            let generic = self.methods[o as usize].class == class && (self.takes_generic(m) || self.takes_generic(o));
            let same = generic && self.same_params(m, o, class);
            if same || generic && self.same_erasure(m, o) {
                let e = if (self.methods[m as usize].flags ^ self.methods[o as usize].flags) & VARIABLE != 0 {
                    E::ArrayAndVariable
                } else if same || self.methods[o as usize].vars.is_empty() && self.same_written(m, o) {
                    E::AlreadyDefined
                } else {
                    E::SameErasure
                };
                self.error(e, tok);
                return e == E::AlreadyDefined;
            }
            o = next
        }
        false
    }
    /// The types of the parameters as they are written.
    fn written_params(&self, m: u32) -> (usize, usize) {
        let m = &self.methods[m as usize];
        m.full.map_or(m.params, |f| f.0)
    }
    fn same_written(&self, a: u32, b: u32) -> bool {
        let (p, q) = (self.written_params(a), self.written_params(b));
        self.params[p.0..p.1] == self.params[q.0..q.1]
    }
    fn takes_generic(&self, m: u32) -> bool {
        let p = self.written_params(m);
        !self.methods[m as usize].vars.is_empty() || self.params[p.0..p.1].iter().any(|t| self.is_generic(*t))
    }
    /// Do two methods have the same parameters at run time?
    pub fn same_erasure(&mut self, a: u32, b: u32) -> bool {
        let (p, q) = (self.written_params(a), self.written_params(b));
        p.1 - p.0 == q.1 - q.0 && (0..p.1 - p.0).all(|i| self.erased(self.params[p.0 + i]) == self.erased(self.params[q.0 + i]))
    }
    /// Do two methods have the same parameters as members of `site`?
    fn same_params(&mut self, a: u32, b: u32, site: u32) -> bool {
        let start = self.params.len();
        let (s, t) = self.pair(a, b, site);
        let count = s.params.1 - s.params.0;
        let same = t.is_some_and(|t| t.params.1 - t.params.0 == count && (0..count).all(|i| self.same(self.params[s.params.0 + i], self.params[t.params.0 + i])));
        self.params.truncate(start);
        same
    }

    // ---- what a class owes its supertypes ----

    /// The type parameters of a method as a member of `on`. In a raw type it has none.
    pub fn vars_in(&mut self, m: u32, on: Ty) -> Vec<u32> {
        let x = &self.methods[m as usize];
        let (class, vars, stat) = (x.class, x.vars.clone(), x.flags & STAT != 0);
        if vars.is_empty() || stat || self.classes[class as usize].params.is_empty() {
            return vars;
        }
        let t = self.super_type(on, class);
        if self.is_raw(t) { Vec::new() } else { vars }
    }
    /// Two methods as members of `site`, the second one with the type parameters of the first. `None` if they
    /// differ in these.
    fn pair(&mut self, a: u32, b: u32, site: u32) -> (Seen, Option<Seen>) {
        let on = self.this_type(site);
        let (x, mut y) = (self.seen_method(a, on), self.seen_method(b, on));
        let (vars, from) = (self.vars_in(a, on), self.vars_in(b, on));
        if from.is_empty() && vars.is_empty() {
            return (x, Some(y));
        }
        if from.len() != vars.len() {
            return (x, None);
        }
        let to: Vec<Ty> = vars.iter().map(|v| self.g.vars[*v as usize].ty).collect();
        for (v, w) in vars.iter().zip(&from) {
            let upper = self.g.vars[*w as usize].upper;
            let upper = self.seen(upper, self.methods[b as usize].class, on);
            let upper = self.subst(upper, &from, &to);
            if !self.same(self.g.vars[*v as usize].upper, upper) {
                return (x, None);
            }
        }
        let first = self.params.len();
        for i in y.params.0..y.params.1 {
            let t = self.subst(self.params[i], &from, &to);
            self.params.push(t)
        }
        y.params = (first, self.params.len());
        y.ret = self.subst(y.ret, &from, &to);
        (x, Some(y))
    }
    /// Does `a` have the name and parameters of `b`, or what is left of these at run time? Both as members of
    /// `site`.
    pub fn same_signature(&mut self, a: u32, b: u32, site: u32) -> bool {
        let (x, y) = (&self.methods[a as usize], &self.methods[b as usize]);
        if x.name != y.name || x.params.1 - x.params.0 != y.params.1 - y.params.0 {
            return false;
        }
        // A basic type is only the same as itself.
        let basic = |i: usize| (self.params[x.params.0 + i], self.params[y.params.0 + i]);
        if (0..x.params.1 - x.params.0).map(basic).any(|(p, q)| p != q && (primitive(p) || primitive(q))) {
            return false;
        }
        let plain = |m: &Method| m.vars.is_empty() && self.classes[m.class as usize].params.is_empty();
        if plain(x) && plain(y) {
            let types = |m: &Method| {
                let p = m.full.map_or(m.params, |f| f.0);
                &self.params[p.0..p.1]
            };
            let (p, q) = (types(x), types(y));
            if p == q || !q.iter().any(|t| self.is_generic(*t)) {
                return p == q;
            }
        }
        let same = self.same_params(a, b, site);
        let on = self.this_type(site);
        if same || !self.vars_in(a, on).is_empty() {
            return same;
        }
        let start = self.params.len();
        let (s, t) = (self.seen_method(a, on), self.seen_method(b, on));
        let same = (0..s.params.1 - s.params.0).all(|i| {
            let left = self.erased(self.params[t.params.0 + i]);
            self.params[s.params.0 + i] == left
        });
        self.params.truncate(start);
        same
    }
    /// Can a method of a subclass replace `m`? Private ones cannot be replaced, nor can static ones of
    /// interfaces, nor package-private ones from another package.
    fn replaceable(&self, m: u32, by: u32) -> bool {
        let x = &self.methods[m as usize];
        x.flags & PRIV == 0
            && x.name != self.words.init
            && !(x.flags & STAT != 0 && self.has(x.class, FACE))
            && (x.flags & (PUB | PROT) != 0 || self.classes[by as usize].library || self.classes[x.class as usize].package == self.classes[by as usize].package)
    }
    /// The methods of all supertypes, not of the class itself, that `m` would replace in `class`.
    pub fn replaced(&mut self, m: u32, class: u32) -> Vec<u32> {
        // Superclasses first.
        let place = |c: &Self, m: u32| c.above[class as usize].iter().position(|x| *x == c.methods[m as usize].class);
        let mut found: Vec<u32> = Vec::new();
        let own = self.methods[m as usize].class;
        self.read(class);
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let next = x.next;
            let inherited = if x.class == OBJECT && self.has(class, FACE) {
                x.flags & PUB != 0
            } else {
                self.above[class as usize].contains(&x.class)
            };
            if x.class != class && x.class != own && inherited && self.replaceable(o, own) && self.same_signature(m, o, class) {
                found.insert(found.partition_point(|f| place(self, *f) <= place(self, o)), o)
            }
            o = next
        }
        found
    }
    /// Is there a static method like `m` in a superclass of `class`?
    fn static_above(&mut self, class: u32, m: u32) -> bool {
        self.read(class);
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let next = x.next;
            if x.flags & (STAT | PRIV) == STAT
                && x.class != class
                && !self.has(x.class, FACE)
                && self.above[class as usize].contains(&x.class)
                && self.inherits(class, o)
                && self.same_signature(o, m, class)
            {
                return true;
            }
            o = next
        }
        false
    }
    /// Does `a` replace `b` in the class `site`? If it does so in its own class, a raw type between the two
    /// does not matter. That class need not know the one of `b`.
    fn replaces(&mut self, a: u32, b: u32, site: u32) -> bool {
        let c = self.methods[a as usize].class;
        self.same_signature(a, b, site) || c != site && !self.has(c, FACE) && self.same_signature(a, b, c)
    }
    /// The method of `class` itself with the name and parameters that `m` has in `site`, or `NONE`.
    fn own(&mut self, class: u32, m: u32, site: u32) -> u32 {
        self.read(class);
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE && !(self.methods[o as usize].class == class && (o == m || self.replaceable(m, class)) && self.replaces(o, m, site)) {
            o = self.methods[o as usize].next
        }
        o
    }
    /// The method that runs when `m` is called on an object of exactly this class, or `NONE`.
    pub fn implementation(&mut self, class: u32, m: u32) -> u32 {
        self.chosen(class, m, false)
    }
    /// The same for a program that runs: there, what replaces `m` in an interface also does so below a raw type.
    pub fn chosen(&mut self, class: u32, m: u32, runs: bool) -> u32 {
        if self.methods[m as usize].flags & PRIV != 0 {
            return m;
        }
        self.read(class);
        let mut best = NONE;
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let (next, c) = (x.next, x.class);
            if x.flags & (STAT | PRIV) == 0
                && self.above[class as usize].contains(&c)
                && (runs || o == m || self.inherits(class, o))
                && (o == m
                    || self.replaceable(m, c)
                        && (self.replaces(o, m, class) || runs && self.above[c as usize].contains(&self.methods[m as usize].class) && self.same_signature(o, m, c)))
            {
                let better = match best {
                    NONE => true,
                    b => {
                        let b = self.methods[b as usize].class;
                        match (self.has(c, FACE), self.has(b, FACE)) {
                            (false, true) => true,
                            (true, false) => false,
                            _ => self.above[c as usize].contains(&b),
                        }
                    }
                };
                if better {
                    best = o
                }
            }
            o = next
        }
        best
    }
    /// Does `class` have the method `m` of a class above it? Not one that only the package of that class sees.
    fn inherits(&self, class: u32, m: u32) -> bool {
        let x = &self.methods[m as usize];
        x.flags & (PUB | PROT) != 0 || self.classes[x.class as usize].package == self.classes[class as usize].package
    }
    /// Does `class` or a superclass have a method for the abstract `m`? One with another kind of result does not
    /// count. One that is private in `class`, or static, does: that is another error.
    fn answered(&mut self, class: u32, m: u32) -> bool {
        let mut c = class;
        while c != NONE {
            let o = self.own(c, m, class);
            if o != NONE && (c == class || self.methods[o as usize].flags & PRIV == 0 && self.inherits(class, o)) {
                // In a superclass, the result only had to fit there. Whether it still does is checked later.
                let there = c != class && self.same_signature(o, m, c);
                let knows = self.above[c as usize].contains(&self.methods[m as usize].class);
                if there && (knows || self.result_fits(o, m, c)) || (!there || self.same_params(o, m, class)) && self.result_fits(o, m, class) {
                    return o != m;
                }
            }
            c = self.classes[c as usize].sup
        }
        false
    }
    pub fn result_fits(&mut self, m: u32, other: u32, site: u32) -> bool {
        let start = self.params.len();
        let (a, b) = self.pair(m, other, site);
        self.params.truncate(start);
        let a = a.ret;
        if let Some(b) = b
            && (a == b.ret || a == ERR || b.ret == ERR || a > T_NULL && b.ret > T_NULL && (self.subtype(a, b.ret) || self.unchecked(a, b.ret)))
        {
            return true;
        }
        if self.same_params(m, other, site) {
            return false;
        }
        let on = self.this_type(site);
        let b = self.seen_method(other, on).ret;
        let b = self.erased(b);
        a == b || a > T_NULL && b > T_NULL && self.subtype(a, b)
    }
    /// Do the results of two methods with the same parameters not fit, without one among `all` that fits both?
    fn apart(&mut self, all: &[u32], a: u32, b: u32, site: u32) -> bool {
        !self.result_fits(a, b, site)
            && !self.result_fits(b, a, site)
            && !all
                .iter()
                .any(|c| self.same_signature(*c, a, site) && self.result_fits(*c, a, site) && self.result_fits(*c, b, site))
    }
    /// Is the class of one method above that of the other?
    fn related(&self, a: u32, b: u32) -> bool {
        let (a, b) = (self.methods[a as usize].class, self.methods[b as usize].class);
        self.above[a as usize].contains(&b) || self.above[b as usize].contains(&a)
    }
    /// Reports at `at` what is wrong with `m` as a replacement of `other`.
    fn check_override(&mut self, m: u32, other: u32, at: usize, site: u32) -> bool {
        let (a, b) = (self.methods[m as usize].flags, self.methods[other as usize].flags);
        let e = if a & STAT != 0 && b & STAT == 0 {
            E::OverrideStatic
        } else if b & FIN != 0 || a & STAT == 0 && b & STAT != 0 {
            E::OverrideMethod
        } else if access_rank(a) < access_rank(b) {
            E::OverrideAccess
        } else if !self.result_fits(m, other, site) {
            E::OverrideResult
        } else if self.throws_more(m, other, site) {
            E::OverrideThrows
        } else {
            return true;
        };
        self.error(e, at);
        false
    }
    /// Can `m` throw a checked exception that the method `other`, which it replaces, cannot?
    fn throws_more(&mut self, m: u32, other: u32, site: u32) -> bool {
        let on = self.this_type(site);
        let mut allowed = self.throws_on(other, on);
        for t in &mut allowed {
            *t = self.erased(*t)
        }
        self.throws_on(m, on)
            .into_iter()
            .any(|t| self.checked(t) && !allowed.iter().any(|a| self.assignable(t, *a)))
    }
    /// What the method `m` of a value of type `on` can throw.
    pub fn throws_on(&mut self, m: u32, on: Ty) -> Vec<Ty> {
        let x = &self.methods[m as usize];
        let (class, mut all) = (x.class, x.throws.clone());
        if x.flags & STAT == 0 {
            for t in &mut all {
                if matches!(self.types[*t as usize], Kind::Var(_)) {
                    *t = self.seen(*t, class, on)
                }
            }
        }
        all
    }
    /// Reports a method that is the same at run time as an inherited one, which it does not replace.
    pub fn clashes(&mut self, m: u32) {
        self.read(self.methods[m as usize].class);
        let x = &self.methods[m as usize];
        let (class, stat, tok) = (x.class, x.flags & STAT != 0, self.tok(x.node));
        let y = &self.classes[class as usize];
        if y.library || y.supers.is_empty() && self.generic_at.is_none() {
            return;
        }
        let mut all = alloc::vec![m];
        let mut o = self.method_of[x.name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            if x.class != class && self.above[class as usize].contains(&x.class) && self.replaceable(o, class) && !(stat && self.has(x.class, FACE)) {
                all.push(o)
            }
            o = x.next
        }
        if !all.iter().any(|o| self.takes_generic(*o)) {
            return;
        }
        for &one in &all {
            if one != m && (stat || !self.same_signature(m, one, class)) {
                continue;
            }
            for &two in &all[1..] {
                if two != one && self.same_erasure(one, two) && !self.same_signature(m, two, class) {
                    let e = match one {
                        _ if stat => E::SameErasureHidden,
                        _ if one == m => E::SameErasureAbove,
                        _ => E::SameErasureTwo,
                    };
                    self.error(e, tok);
                    return;
                }
            }
        }
    }
    /// Reports two inherited methods that are the same at run time but not for the compiler, or the other way
    /// round. Returns whether there are some.
    fn inherits_clash(&mut self, class: u32, all: &[u32], at: usize) -> bool {
        let direct = self.met(class);
        for (i, &a) in all.iter().enumerate() {
            for &b in &all[..i] {
                let c = self.methods[a as usize].class;
                if c == self.methods[b as usize].class
                    && self.methods[a as usize].name == self.methods[b as usize].name
                    && c != class
                    && direct.iter().any(|(s, t)| s == t && self.above[*s as usize].contains(&c))
                    && (self.methods[a as usize].flags | self.methods[b as usize].flags) & STAT == 0
                    && self.same_signature(a, b, class)
                    && self.own(class, a, class) == NONE
                    && self.apart(all, a, b, class)
                {
                    self.error(E::ResultsOfOne, at);
                    return true;
                }
            }
        }
        // With a raw type above, `javac` is content with a body whose parameters are written without generics.
        let raw = self.classes[class as usize].supers.iter().any(|t| self.is_raw(*t));
        for bodies in [false, true] {
            for (&a, &b) in all.iter().flat_map(|a| all.iter().map(move |b| (a, b))) {
                let (x, y) = (&self.methods[a as usize], &self.methods[b as usize]);
                let (c, d, f, g) = (x.class, y.class, x.flags, y.flags);
                if a == b || x.name != y.name || !(self.takes_generic(a) || self.takes_generic(b)) || c == class || d == class {
                    continue;
                }
                // `a` comes from a type that stands before the one that `b` comes from.
                let from = |x: &mut Self, s: u32, m: u32, o: u32, c: u32, f: u16| {
                    x.above[s as usize].contains(&c) && {
                        let i = x.implementation(s, m);
                        // What replaces it there because of the erased parameters may no longer do so here.
                        f & STAT != 0 || i == m || i == o && (x.has(x.methods[o as usize].class, FACE) || x.methods[o as usize].flags & ABS != 0)
                    }
                };
                let plain = |x: &Self, m: u32, c: u32, f: u16| !x.has(c, FACE) && f & ABS == 0 && !x.takes_generic(m);
                if !bodies
                    && !(raw && (plain(self, a, c, f) || plain(self, b, d, g)))
                    && self.same_erasure(a, b)
                    && !self.same_signature(a, b, class)
                    && !self.same_signature(b, a, class)
                    && direct
                        .iter()
                        .any(|(s, t)| (s != t || c == d || !self.above[d as usize].contains(&c)) && from(self, *s, a, b, c, f) && from(self, *t, b, a, d, g))
                {
                    if self.own(class, b, class) == NONE || c != d && f & STAT == 0 && self.above[c as usize].contains(&d) && self.same_signature(a, b, c) {
                        self.error(E::SameErasureAbove, at);
                        return true;
                    }
                    continue;
                }
                // Of two classes, a body below an abstract method is an answer to it.
                let (weak, weaker) = (f & ABS != 0, g & ABS != 0);
                if bodies
                    && !self.has(c, FACE)
                    && !self.has(d, FACE)
                    && (f | g) & STAT == 0
                    && if c == d { weak == weaker } else { weak || !weaker }
                    && self.above[c as usize].contains(&d)
                    && (self.same_signature(a, b, class) || self.same_signature(b, a, class))
                    && (c == d || !self.same_signature(a, b, c) && !self.classes[c as usize].params.is_empty())
                    && !self.settled(class, a)
                    && !self.settled(class, b)
                {
                    self.error(E::TwoBodies, at);
                    return true;
                }
            }
        }
        let torn = self.classes[class as usize].torn;
        if torn {
            self.error(E::TwoArguments, at);
        }
        torn
    }
    /// Does `class` itself replace the inherited method `m`, with a result that fits?
    fn settled(&mut self, class: u32, m: u32) -> bool {
        let own = self.own(class, m, class);
        own != NONE && self.result_fits(own, m, class)
    }
    /// The pairs of direct supertypes of `class` whose methods `javac` compares: the superclass only if it is
    /// abstract, and a type with itself if it has type arguments.
    fn met(&self, class: u32) -> Vec<(u32, u32)> {
        let mut direct: Vec<Ty> = self.classes[class as usize].direct.clone();
        direct.retain(|t| self.classes[self.base(*t) as usize].flags & (ABS | FACE) != 0);
        let mut pairs = Vec::new();
        for (i, s) in direct.iter().enumerate() {
            if matches!(self.types[*s as usize], Kind::Of(..)) {
                pairs.push((self.base(*s), self.base(*s)))
            }
            pairs.extend(direct[i + 1..].iter().map(|t| (self.base(*s), self.base(*t))))
        }
        pairs
    }
    /// What a method owes the ones it replaces.
    pub fn overrides(&mut self, m: u32) {
        let x = &self.methods[m as usize];
        let (class, flags, over, node) = (x.class, x.flags, x.over, x.node);
        if x.name == self.words.init || self.classes[class as usize].library {
            return;
        }
        let at = self.tok(node);
        let others = self.replaced(m, class);
        for o in &others {
            if !self.check_override(m, *o, at, class) {
                return;
            }
        }
        if flags & DEFAULTS != 0 && others.iter().any(|o| self.methods[*o as usize].class == OBJECT) {
            self.error(E::OverrideObject, at);
        }
        if self.classes[class as usize].diamond && flags & PRIV == 0 && others.is_empty() {
            self.error(E::DiamondMethod, at);
        }
        if let Some(n) = over {
            if flags & STAT != 0 {
                self.error(E::OverrideOnStatic, self.tok(n));
            } else if others.is_empty() && !self.is_accessor(m) {
                self.error(E::OverridesNothing, self.tok(n));
            }
        }
    }
    /// Checks a whole class against its supertypes: abstract methods that are missing, methods that it
    /// inherits from two sides.
    pub fn owes(&mut self, class: u32) {
        self.owes_at(class, self.classes[class as usize].tok.saturating_sub(1))
    }
    /// Checks several types at once, `(A & B)` or `T extends A & B`, like a class that extends all of them.
    pub fn check_mixed(&mut self, t: Ty, at: usize) {
        let class = match self.types[t as usize] {
            Kind::Mix(c) => c,
            // `Object & A` is only `A` otherwise.
            Kind::Of(..) => {
                let t = self.made(Kind::Mix(0), &[t]);
                self.base(t)
            }
            _ => return,
        };
        self.owes_at(class, at)
    }
    fn owes_at(&mut self, class: u32, at: usize) {
        if self.is_annotation(class) {
            return;
        }
        self.read(class);
        let x = &self.classes[class as usize];
        // Only what comes from a class of the program can be missing.
        if x.implicit || self.above[class as usize].iter().skip(1).all(|c| *c == OBJECT) && x.flags & ABS != 0 {
            return;
        }
        let whole = x.flags & ABS == 0;
        let (mut all, mut statics) = (Vec::new(), Vec::new());
        // `javac` takes those with the longest way up first, then goes by name.
        let place = |c: u32| {
            let x = &self.classes[c as usize];
            (u32::MAX - x.rank, self.p.names.get(x.name))
        };
        let mut above: Vec<u32> = Vec::new();
        for &c in self.above[class as usize].iter().filter(|c| **c != OBJECT) {
            above.insert(above.partition_point(|a| place(*a) <= place(c)), c)
        }
        for c in above {
            let (from, to) = self.range(c);
            // `javac` goes through the members of a class from last to first.
            for i in (from..to).rev() {
                if let Member::Method(m) = self.members[i]
                    && self.methods[m as usize].flags & PRIV == 0
                    && self.methods[m as usize].name != self.words.init
                {
                    if self.methods[m as usize].flags & STAT == 0 {
                        all.push(m)
                    } else if !self.has(c, FACE) {
                        statics.push(m)
                    }
                }
            }
        }
        if all.len() > 5000 {
            self.todo("this many inherited methods", self.classes[class as usize].node);
            return;
        }
        if whole {
            for &m in &all {
                if self.methods[m as usize].flags & ABS == 0 {
                    continue;
                }
                if self.answered(class, m) {
                    continue;
                }
                let i = self.implementation(class, m);
                if i == NONE {
                    continue;
                }
                let y = &self.methods[i as usize];
                // One from an unrelated interface does not count.
                let (from, flags) = (y.class, y.flags);
                let related = !self.has(from, FACE) || self.above[from as usize].contains(&self.methods[m as usize].class) && self.same_signature(i, m, from);
                // If the erased parameters made it an answer, its result was checked there.
                let below = !self.same_params(i, m, class) && (self.above[from as usize].contains(&self.methods[m as usize].class) || self.same_signature(i, m, from));
                if flags & ABS != 0 || !related || !self.result_fits(i, m, if below { from } else { class }) {
                    // An enum whose constants have bodies is abstract then.
                    if self.is_enum(class) && !self.has(class, FIN) {
                        self.classes[class as usize].flags |= ABS;
                        return;
                    }
                    self.error(E::NotAbstract, at);
                    return;
                }
            }
        }
        if !whole {
            // `javac` compares what two of the types after `extends` and `implements` bring.
            let x = &self.classes[class as usize];
            let direct: Vec<u32> = core::iter::once(x.sup).chain(x.interfaces.iter().copied()).filter(|c| *c != NONE).collect();
            let meet = |c: &Self, a: u32, b: u32| {
                let from = |s: u32, m: u32| c.above[s as usize].contains(&c.methods[m as usize].class);
                let above = |a: u32, b: u32| c.above[c.methods[a as usize].class as usize].contains(&c.methods[b as usize].class);
                let mut pairs = direct.iter().enumerate().flat_map(|(i, s)| direct[i + 1..].iter().map(move |t| (*s, *t)));
                // One from a supertype of the other's class only counts if it comes later.
                pairs.any(|(s, t)| from(s, a) && from(t, b) && !above(b, a) || from(s, b) && from(t, a) && !above(a, b))
            };
            let mut weak = Vec::new();
            for &m in &all {
                let x = &self.methods[m as usize];
                if x.flags & (ABS | DEFAULTS) == 0 || x.class == class {
                    continue;
                }
                let (i, o) = (self.implementation(class, m), self.own(class, m, class));
                if (o == NONE || self.methods[o as usize].flags & (STAT | PRIV) == 0)
                    && (i == NONE || self.has(self.methods[i as usize].class, FACE) || self.methods[i as usize].flags & ABS != 0)
                {
                    weak.push(m)
                }
            }
            for (i, &a) in weak.iter().enumerate() {
                for &b in &weak[..i] {
                    if self.methods[a as usize].name == self.methods[b as usize].name
                        && meet(self, a, b)
                        && self.same_signature(a, b, class)
                        && self.apart(&all, a, b, class)
                    {
                        self.error(E::Clash, at);
                        return;
                    }
                }
            }
        }
        if self.generic_at.is_some() {
            statics.splice(0..0, all.iter().copied());
            if self.inherits_clash(class, &statics, at) {
                return;
            }
        }
        // Two interfaces, neither above the other.
        for &m in &all {
            let mut i = self.implementation(class, m);
            if i == m && self.has(self.methods[m as usize].class, FACE) && self.generic_at.is_some() {
                // The other one can count as the same as this one, but not the other way round.
                i = all
                    .iter()
                    .copied()
                    .find(|o| *o != m && self.has(self.methods[*o as usize].class, FACE) && self.same_signature(*o, m, class) && self.implementation(class, *o) == *o)
                    .unwrap_or(m)
            }
            if i == NONE || i == m || self.own(class, m, class) != NONE || self.static_above(class, m) {
                continue;
            }
            let (a, b) = (self.methods[i as usize].class, self.methods[m as usize].class);
            // One can be above the other and only become the same here.
            let related = a != b && self.related(i, m);
            if related && self.same_signature(i, m, a) {
                continue;
            }
            let defaults = !related && (self.methods[i as usize].flags | self.methods[m as usize].flags) & DEFAULTS != 0;
            if self.has(a, FACE)
                && !all
                    .iter()
                    .any(|x| *x != m && *x != i && self.above[self.methods[*x as usize].class as usize].contains(&b) && self.same_signature(*x, m, class))
                && (defaults || self.apart(&all, i, m, class))
            {
                self.error(E::Clash, at);
                return;
            }
        }
        // A method of a superclass can meet one of an interface only here.
        for &m in &all {
            // What replaces a method of an interface or an abstract one is checked here, before the other members.
            let own = self.own(class, m, class);
            if own != NONE {
                let node = self.methods[own as usize].node;
                if own != m
                    && self.has(self.methods[m as usize].class, FACE) | (self.methods[m as usize].flags & ABS != 0)
                    && !self.check_override(own, m, self.tok(node), class)
                {
                    return;
                }
                continue;
            }
            // A static method of a superclass where an interface wants one of an object.
            if self.has(self.methods[m as usize].class, FACE) && self.static_above(class, m) {
                self.error(E::OverrideStatic, at);
                return;
            }
            let i = self.implementation(class, m);
            if i == NONE || i == m {
                continue;
            }
            let (a, b) = (self.methods[i as usize].class, self.methods[m as usize].class);
            // The class of `i` has checked this already, but there the result can be a type variable.
            let known = self.above[a as usize].contains(&b) && self.same_signature(i, m, a);
            if known {
                if !self.has(a, FACE)
                    && !self.classes[b as usize].params.is_empty()
                    && (self.has(b, FACE) || self.methods[m as usize].flags & ABS != 0 || self.same_params(i, m, a))
                {
                    // What is wrong there already is no error here.
                    let errors = self.p.errors.len();
                    let fine = self.has(b, FACE) || self.check_override(i, m, at, a);
                    self.p.errors.truncate(errors);
                    if fine && !self.check_override(i, m, at, class) {
                        return;
                    }
                }
                continue;
            }
            if !self.has(a, FACE) {
                if self.methods[i as usize].flags & ABS != 0 {
                    if self.apart(&all, i, m, class) {
                        self.error(E::Clash, at);
                        return;
                    }
                    // `javac` looks for one with a body, also behind the abstract one.
                    let mut c = self.classes[a as usize].sup;
                    let mut found = NONE;
                    while c != NONE && (found == NONE || self.methods[found as usize].flags & ABS != 0) {
                        found = self.own(c, m, class);
                        c = self.classes[c as usize].sup
                    }
                    if found != NONE && self.methods[found as usize].flags & ABS == 0 && self.has(b, FACE) && !self.check_override(found, m, at, class) {
                        return;
                    }
                } else if self.has(b, FACE) && !self.check_override(i, m, at, class) {
                    return;
                }
            }
        }
    }
}
