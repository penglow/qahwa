//! Declarations: files, imports, classes, their members, and what a class must do for its supertypes.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::resolve::{Found, Place};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// Names of the real JDK, for "not supported yet"; tools/JdkNames.java describes the format.
static JDK: &[u8] = include_bytes!("jdk.bin");

/// The names that the JDK has under a key, as sorted hashes of two bytes.
fn jdk(key: &[u8]) -> Option<&'static [u8]> {
    let mut rest = JDK;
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
pub fn jdk_has(key: &[u8], name: &[u8]) -> bool {
    let h = name.iter().fold(0x811C_9DC5u32, |h, b| (h ^ *b as u32).wrapping_mul(0x0100_0193));
    let h = ((h ^ h >> 16) as u16).to_le_bytes();
    jdk(key).is_some_and(|l| l.chunks_exact(2).any(|x| x == h))
}

/// What the name of a type means.
#[derive(Clone, Copy, PartialEq)]
pub enum Named {
    Class(u32),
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
    /// Packages, by name.
    stars: Vec<u32>,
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
    pub fn has(&self, class: u32, flag: u16) -> bool {
        self.classes[class as usize].flags & flag != 0
    }
    /// The bytes from token `a` to before token `b`, without blanks and comments, as a name.
    fn dotted(&mut self, mut a: usize, b: usize) -> u32 {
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
    /// Is there a package of this name, or one whose name starts with it?
    pub fn package_exists(&self, package: u32) -> bool {
        let name = self.p.names.get(package);
        let starts = |p: &[u8]| p.strip_prefix(name).is_some_and(|r| r.is_empty() || r[0] == b'.');
        jdk_has(b"package", name)
            || matches!(name, b"java" | b"javax" | b"java.util" | b"java.lang")
            || jdk(name).is_some()
            || self.imports.iter().any(|i| i.package != NONE && starts(self.p.names.get(i.package)))
    }
    /// A class that belongs to a package directly.
    pub fn top_class(&self, package: u32, name: u32, library: bool) -> Named {
        let mut c = self.class_of.get(name as usize).copied().unwrap_or(NONE);
        while c != NONE {
            let x = &self.classes[c as usize];
            let ours = x.library && x.package == self.words.qahwa;
            if x.outer == NONE && !x.implicit && if library { x.library } else { x.package == package && !ours } {
                return Named::Class(c);
            }
            c = x.next
        }
        let package = self.p.names.get(package);
        if package != b"module" && package != b"package" && jdk_has(package, self.p.names.get(name)) {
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
            if x.outer == class {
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
        let mut c = self.env.class;
        let mut denied = Named::None;
        while c != NONE {
            let found = self.member_class(c, name);
            match found {
                Named::None => {}
                Named::Wrong(E::Access | E::NotPublic) => denied = found,
                _ => return found,
            }
            // A class can use its own name, but the members of its supertypes come first.
            if self.classes[c as usize].name == name {
                return Named::Class(c);
            }
            c = self.classes[c as usize].outer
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
        let mut later = denied;
        for p in &i.stars {
            match self.top_class(*p, name, false) {
                Named::Later => later = Named::Later,
                c => found = found.and(c),
            }
        }
        if found != Named::None {
            return found;
        }
        if i.base && later != Named::Later {
            let mut rest = JDK;
            // Every package is a list whose key has a dot and starts with a small letter after the last one.
            while let [n, tail @ ..] = rest {
                let (key, tail) = tail.split_at(*n as usize);
                let count = u16::from_le_bytes([tail[0], tail[1]]) as usize;
                if jdk_has(key, self.p.names.get(name)) && key.starts_with(b"java.") && !key.iter().any(u8::is_ascii_uppercase) {
                    return Named::Later;
                }
                rest = &tail[2 + 2 * count..];
            }
        }
        later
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
                    if !library && (jdk(self.p.names.get(name)).is_some() || jdk_has(b"package", self.p.names.get(name))) {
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
                        self.enter(n, file, outer);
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
        self.above.push(alloc::vec![id]);
        id
    }
    /// The modifiers from token `t` on, as bits by token kind.
    pub fn modifiers(&self, mut t: usize) -> u64 {
        let mut m = 0;
        loop {
            let k = self.p.toks.kind(t);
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
    fn allow(&mut self, m: u64, allowed: &[u8], at: usize) {
        let both = |a: &[u8], b: &[u8]| a.iter().any(|x| m >> x & 1 != 0) && b.iter().any(|x| m >> x & 1 != 0);
        // Only classes can be abstract and also private or static.
        let class = matches!(self.p.toks.kind(at), CLASS | INTERFACE);
        if self.library_file() {
            return;
        }
        if m & !allowed.iter().fold(0u64, |s, k| s | 1 << k) != 0 {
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
            || both(&[DEFAULT], &[PRIVATE, STATIC])
            || both(&[FINAL], &[VOLATILE])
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
                Mods => {
                    mods = self.modifiers(self.tok(c));
                    if self.p.toks.kind(self.tok(c)) == IDENT {
                        self.todo("sealed classes", c);
                    }
                }
                Anno => self.notes.push(c),
                TypeParams => _ = self.todo("generics", c),
                _ => return mods,
            }
            *i += 1
        }
    }
    /// Enters a class and the classes inside it.
    fn enter(&mut self, n: usize, file: usize, outer: u32) {
        let interface = self.kind(n) == Interface;
        if !interface && self.kind(n) != Class {
            self.todo("enums, records and annotation types", n);
            return;
        }
        let tok = self.tok(n);
        let name = self.word(tok);
        let library = file >= self.library;
        let (from, to) = self.open(n);
        let mut i = from;
        let mods = self.head(&mut i);
        let mut flags = Self::flags(mods);
        let member = outer != NONE && !self.classes[outer as usize].implicit;
        if !member && mods >> PUBLIC & 1 != 0 && !library && self.p.files[file].name.strip_suffix(b".java") != Some(self.p.names.get(name)) {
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
            twice |= x.outer == outer && x.package == package && x.library == library;
            c = x.next
        }
        if twice && member {
            self.error(E::AlreadyDefined, tok - 1);
        }
        let within = member && self.has(outer, FACE);
        let mut allowed = alloc::vec![PUBLIC, ABSTRACT, STRICTFP, FINAL];
        if outer != NONE {
            allowed.extend([STATIC, PRIVATE, PROTECTED])
        }
        // What an interface is without saying so counts as said.
        let implied = if interface { 1 << ABSTRACT } else { 0 } | if within { 1 << PUBLIC } else { 0 };
        self.allow(mods | implied, &allowed, tok - 1);
        if twice {
            if !member {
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
        if member && flags & STAT == 0 {
            self.todo("inner classes", n);
        }
        let mut body = Vec::new();
        self.p.tree.children(self.kids[to - 1], &mut body);
        let id = self.new_class(Class {
            name,
            package,
            tok,
            node: n,
            library,
            outer,
            flags,
            file,
            next: self.class_of.get(name as usize).copied().unwrap_or(NONE),
            ..Class::default()
        });
        self.sym[n] = id;
        self.class_of[name as usize] = id;
        for &m in &body {
            if matches!(self.kind(m), Class | Interface | Enum | Record | AnnoType) {
                self.enter(m, file, id)
            }
        }
        self.classes[id as usize].body = body;
        self.done(from);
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
        self.imports[file].stars.push(lang);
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
            } else if jdk_has(b"module", self.p.names.get(whole)) {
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
            (ImportStar, Named::None) => {
                if self.package_exists(whole) {
                    self.imports[file].stars.push(whole)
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
                let e = if at > t && !self.package_exists(before) {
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
        let fits = |flags: u16, of: u32| flags & STAT != 0 && self.accessible(flags, of, class);
        matches!(self.find_field(class, name, class, STAT), Found::One(_) | Found::Many)
            || self
                .methods_in(class, name)
                .iter()
                .any(|m| fits(self.methods[*m as usize].flags, self.methods[*m as usize].class))
            || self.imported_class(class, name, true) != Named::None
    }
    /// Does the JDK have a member of this name in a class of the library, or in one it extends?
    pub fn known_member(&self, class: u32, name: u32) -> bool {
        self.above[class as usize].iter().any(|c| {
            let x = &self.classes[*c as usize];
            let mut key = self.p.names.get(x.package).to_vec();
            key.push(b'.');
            key.extend_from_slice(self.p.names.get(x.name));
            x.library && jdk_has(&key, self.p.names.get(name))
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
            if found != Named::None {
                return found;
            }
            if jdk_has(b"package", self.p.names.get(package)) {
                return Named::Later;
            }
            at += 2
        }
        Named::None
    }

    // ---- types ----

    pub fn array(&mut self, of: Ty, n: usize) -> Ty {
        if of == ERR {
            return ERR;
        }
        if of == T_VOID {
            return self.error(E::StartOfExpr, self.tok(n));
        }
        if self.arrays[of as usize] == 0 {
            let (mut dims, mut t) = (1, of);
            while let Kind::Array(e) = self.types[t as usize] {
                (dims, t) = (dims + 1, e)
            }
            if dims > 255 {
                return self.todo("an array with this many dimensions", n);
            }
            let id = self.new_type(Kind::Array(of));
            self.arrays[of as usize] = id
        }
        self.arrays[of as usize]
    }
    pub fn new_type(&mut self, k: Kind) -> Ty {
        self.types.push(k);
        self.arrays.push(0);
        self.types.len() as Ty - 1
    }
    /// The type of a class, once its name is known.
    pub fn named(&mut self, found: Named, n: usize) -> Ty {
        match found {
            Named::Class(c) => {
                if self.classes[c as usize].state == 0 && !self.env.header {
                    self.header(c)
                }
                let x = &self.classes[c as usize];
                let boxes: [&[u8]; 5] = [b"Integer", b"Long", b"Double", b"Character", b"Boolean"];
                if x.library && !self.library_file() && boxes.contains(&self.p.names.get(x.name)) {
                    return self.todo("boxes such as Integer", n);
                }
                x.ty
            }
            Named::Later => self.todo("this class of the library", n),
            Named::Wrong(e) => self.error(e, self.tok(n)),
            Named::None => ERR,
        }
    }
    /// A type in the source.
    pub fn type_of(&mut self, n: usize) -> Ty {
        match self.kind(n) {
            TyVoid => T_VOID,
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
            TyName => match self.find_class(self.word(self.tok(n))) {
                Named::None => {
                    let e = if self.env.header && self.env.class == NONE {
                        E::ResolveType
                    } else {
                        E::CannotResolve
                    };
                    self.error(e, self.tok(n))
                }
                found => self.named(found, n),
            },
            TyQual => match self.qualifier(n) {
                Place::Class(c) => self.named(Named::Class(c), n),
                Place::Later => self.named(Named::Later, n),
                _ => ERR,
            },
            TyArray => {
                let of = self.type_of(n - 1);
                self.array(of, n)
            }
            TyArgs => self.todo("generics", n),
            _ => self.todo("this type", n),
        }
    }
    /// A name in front of a dot in a type: a class, or else a package. For the whole type, `n` is the last part.
    fn qualifier(&mut self, n: usize) -> Place {
        let tok = self.tok(n);
        let name = self.word(tok);
        if self.kind(n) == TyName {
            return match self.find_class(name) {
                Named::Class(c) => Place::Class(c),
                Named::Later => Place::Later,
                Named::Wrong(e) => {
                    self.error(e, tok);
                    Place::Wrong
                }
                Named::None => Place::Package(name),
            };
        }
        if self.kind(n) == TyQual && matches!(self.kind(n - 1), TyPrim | TyArray) {
            self.type_of(n - 1);
            self.error(if self.kind(n - 1) == TyPrim { E::CannotDeref } else { E::CannotResolve }, tok - 1);
            return Place::Wrong;
        }
        if self.kind(n) != TyQual || !matches!(self.kind(n - 1), TyName | TyQual) || self.p.tree.size(n) != self.p.tree.size(n - 1) + 1 {
            self.todo("this type", n);
            return Place::Wrong;
        }
        let before = self.qualifier(n - 1);
        // The parent of a type name is another name, or it is the whole type.
        let inner = self.kind(n + 1) == TyQual && self.p.tree.size(n + 1) == self.p.tree.size(n) + 1;
        self.inside(before, name, tok - 1, inner)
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
                    self.error(E::CannotResolve, dot);
                    Place::Wrong
                }
            },
            Place::Package(p) => match self.top_class(p, name, false) {
                Named::Class(c) => Place::Class(c),
                Named::Later => Place::Later,
                Named::None if package => Place::Package(self.join(p, name)),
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
        let mut interfaces = Vec::new();
        let errors = self.p.errors.len();
        if !implicit {
            let interface = self.has(class, FACE);
            let (from, to) = self.open(node);
            for i in from..to {
                let c = self.kids[i];
                let k = self.kind(c);
                if !matches!(k, Extends | Implements) {
                    continue;
                }
                let (a, b) = self.open(c);
                for j in a..b {
                    let env = core::mem::replace(
                        &mut self.env,
                        Env {
                            class: outer,
                            file,
                            header: true,
                            ..Env::default()
                        },
                    );
                    let n = self.kids[j];
                    let t = self.type_of(n);
                    let place = if self.kind(n) == TyQual { self.tok(n) - 1 } else { self.tok(n) };
                    if let Kind::Class(s) = self.types[t as usize] {
                        let before = self.p.errors.len();
                        if k == Implements && self.classes[s as usize].flags & FACE == 0 {
                            self.error(E::NotInterface, place);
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
                                self.error(E::NotInterface, place);
                            } else if interfaces.contains(&s) {
                                self.error(E::RepeatedInterface, place);
                            } else {
                                interfaces.push(s)
                            }
                        } else if f & FACE != 0 {
                            self.error(E::NotClass, place);
                        } else if f & FIN != 0 {
                            self.error(E::FinalClass, place);
                        } else {
                            sup = s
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
            (sup, interfaces) = (OBJECT, Vec::new())
        }
        let c = &mut self.classes[class as usize];
        (c.sup, c.interfaces) = (sup, interfaces);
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
        }
        self.above[class as usize] = above;
        self.classes[class as usize].rank = self.rank(class);
        self.classes[class as usize].state = 2;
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
    pub fn rank(&self, class: u32) -> u32 {
        let x = &self.classes[class as usize];
        let above = core::iter::once(&x.sup).chain(&x.interfaces).filter(|s| **s != NONE);
        above.map(|s| self.classes[*s as usize].rank + 1).max().unwrap_or(0)
    }
    /// The class, its superclasses, then every interface once.
    pub fn all_above(&self, class: u32) -> Vec<u32> {
        let x = &self.classes[class as usize];
        let mut above = alloc::vec![class];
        for s in core::iter::once(x.sup).chain(x.interfaces.iter().copied()).filter(|s| *s != NONE) {
            for x in &self.above[s as usize] {
                if !above.contains(x) {
                    above.push(*x)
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

    pub fn members(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        let (nodes, file, library, implicit, node) = (x.body.clone(), x.file, x.library, x.implicit, x.node);
        let interface = self.has(class, FACE);
        self.env = Env { class, file, ..Env::default() };
        let start = self.members.len();
        let mut constructor = interface;
        for n in nodes {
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
                    if interface {
                        self.error(E::InitializerHere, self.tok(n - 1));
                    }
                    self.members.push(Member::Init(n, stat))
                }
                Field => {
                    let mods = self.head(&mut i);
                    self.annotated(false);
                    let ty = self.type_of(self.kids[i]);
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
                k @ (Method | Ctor) => {
                    let mods = self.head(&mut i);
                    let tok = self.tok(n);
                    let mut over = None;
                    for a in 0..self.notes.len() {
                        if self.note(self.notes[a]) {
                            over = Some(self.notes[a])
                        }
                    }
                    let mut flags = Self::flags(mods);
                    let mut ret = T_VOID;
                    let mut name = self.words.init;
                    let result = self.kids[i];
                    if k == Ctor {
                        constructor = true;
                        self.allow(mods, &[PUBLIC, PRIVATE, PROTECTED], tok);
                    } else {
                        name = self.word(tok);
                        i += 1;
                        if interface {
                            // A method is public unless it says private, and abstract without a word against it.
                            let implied = if mods >> PRIVATE & 1 == 0 { 1 << PUBLIC } else { 0 };
                            self.allow(mods | implied, &[PUBLIC, PRIVATE, STATIC, ABSTRACT, DEFAULT, STRICTFP], tok);
                            if flags & PRIV == 0 {
                                flags |= PUB
                            }
                            if flags & (PRIV | STAT | DEFAULTS) == 0 {
                                flags |= ABS
                            }
                        } else {
                            let all = [PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, ABSTRACT, NATIVE, SYNCHRONIZED, STRICTFP];
                            self.allow(mods, &all, tok);
                        }
                    }
                    let first = self.params.len();
                    let mut body = None;
                    let mut variable = false;
                    for j in i..to {
                        let c = self.kids[j];
                        match self.kind(c) {
                            Params => {
                                variable = self.param_types(c);
                                if k == Method {
                                    ret = self.type_of(result)
                                }
                            }
                            Block => body = Some(c),
                            Throws => _ = self.todo("a throws clause", c),
                            Dims => ret = self.with_dims(ret, c),
                            _ => _ = self.todo("this method", c),
                        }
                    }
                    if variable {
                        flags |= VARIABLE
                    }
                    if flags & LATER != 0 && body.is_none() && !library || mods >> SYNCHRONIZED & 1 != 0 {
                        self.todo("native and synchronized methods", n);
                    }
                    self.method_decl(Method {
                        class,
                        name,
                        node: n,
                        body,
                        params: (first, self.params.len()),
                        ret,
                        flags,
                        over,
                        ..Method::default()
                    });
                }
                _ => _ = self.todo("this member", n),
            }
            self.done(from);
        }
        if !constructor {
            let access = self.classes[class as usize].flags & (PUB | PROT | PRIV);
            let at = self.params.len();
            self.method_decl(Method {
                class,
                name: self.words.init,
                node: if implicit { NOWHERE } else { node },
                params: (at, at),
                ret: T_VOID,
                flags: access,
                ..Method::default()
            });
        }
        self.classes[class as usize].members = (start, self.members.len());
    }
    /// The annotations of a class.
    pub fn class_notes(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        if x.implicit {
            return;
        }
        let (node, outer, file) = (x.node, x.outer, x.file);
        self.env = Env {
            class: outer,
            file,
            header: true,
            ..Env::default()
        };
        self.notes.clear();
        let (from, to) = self.open(node);
        for i in from..to {
            if self.kind(self.kids[i]) == Anno {
                self.notes.push(self.kids[i])
            }
        }
        self.done(from);
        self.annotated(true);
    }
    /// The annotations of a declaration that is not a method.
    fn annotated(&mut self, class: bool) {
        for i in 0..self.notes.len() {
            let n = self.notes[i];
            let name = self.p.names.get(self.word(self.tok(n) + 1));
            if name == b"Override" || !class && name == b"FunctionalInterface" {
                self.error(E::AnnotationHere, self.tok(n));
            } else {
                self.note(n);
            }
        }
    }
    /// Is this annotation `@Override`? The others we know mean nothing here.
    fn note(&mut self, n: usize) -> bool {
        let t = self.tok(n) + 1;
        let word = self.word(t);
        let qualified = self.p.toks.kind(t + 1) == DOT;
        match self.p.names.get(word) {
            b"Override" if !qualified => return true,
            b"Deprecated" | b"SuppressWarnings" | b"SafeVarargs" | b"FunctionalInterface" if !qualified => {}
            _ => {
                if qualified || self.find_class(word) != Named::None {
                    self.todo("this annotation", n);
                } else {
                    let e = if self.env.class == NONE { E::ResolveType } else { E::CannotResolve };
                    self.error(e, t);
                }
            }
        }
        false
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
        if self.p.toks.kind(tok) != IDENT {
            self.todo("unnamed variables", v);
            return;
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
    pub fn enter_method(&mut self, mut m: Method) {
        let id = self.methods.len() as u32;
        m.next = core::mem::replace(&mut self.method_of[m.name as usize], id);
        self.methods.push(m);
        self.members.push(Member::Method(id));
    }
    /// Adds the types of the parameters, and returns whether the last one takes any number of arguments.
    fn param_types(&mut self, params: usize) -> bool {
        let (from, to) = self.open(params);
        let mut variable = false;
        for i in from..to {
            let p = self.kids[i];
            if self.kind(p) == Receiver {
                self.todo("a receiver parameter", p);
                continue;
            }
            if variable {
                self.error(E::VariableLast, self.tok(self.kids[i - 1]));
            }
            let (a, b) = self.open(p);
            let mut ty = ERR;
            for j in a..b {
                let c = self.kids[j];
                ty = match self.kind(c) {
                    // The parser allows only `final`.
                    Mods => ty,
                    Dims => self.with_dims(ty, c),
                    Anno => self.todo("annotations on parameters", c),
                    TyVoid => self.error(E::VoidHere, self.tok(c)),
                    _ => self.type_of(c),
                }
            }
            if self.kind(p) == VarParam {
                variable = true;
                ty = self.array(ty, p)
            }
            let twice = (from..i).any(|j| self.word(self.tok(self.kids[j])) == self.word(self.tok(p)));
            if twice && self.p.toks.kind(self.tok(p)) == IDENT {
                self.error(if variable { E::ArrayAndVariable } else { E::AlreadyDefined }, self.tok(p));
            }
            self.done(a);
            self.params.push(ty);
        }
        self.done(from);
        variable
    }
    fn method_decl(&mut self, m: Method) {
        let tok = if m.node == NOWHERE { 0 } else { self.tok(m.node) };
        self.grow(m.name);
        let mut o = self.method_of[m.name as usize];
        while o != NONE {
            let other = &self.methods[o as usize];
            if other.class == m.class && self.params[other.params.0..other.params.1] == self.params[m.params.0..m.params.1] {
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
        if m.node != NOWHERE && self.kind(m.node) != Class {
            self.sym[m.node] = self.methods.len() as u32;
        }
        self.enter_method(m)
    }

    // ---- what a class owes its supertypes ----

    /// Do two methods have the same name and parameters?
    pub fn same_signature(&self, a: u32, b: u32) -> bool {
        let (a, b) = (&self.methods[a as usize], &self.methods[b as usize]);
        a.name == b.name && self.params[a.params.0..a.params.1] == self.params[b.params.0..b.params.1]
    }
    /// Can a method of a subclass replace `m`? Private ones cannot be replaced, nor can static ones of
    /// interfaces, nor package-private ones from another package.
    fn replaceable(&self, m: u32, by: u32) -> bool {
        let x = &self.methods[m as usize];
        x.flags & PRIV == 0
            && x.name != self.words.init
            && !(x.flags & STAT != 0 && self.has(x.class, FACE))
            && (x.flags & (PUB | PROT) != 0 || self.classes[x.class as usize].package == self.classes[by as usize].package)
    }
    /// The methods of all supertypes, not of the class itself, that `m` would replace in `class`.
    pub fn replaced(&self, m: u32, class: u32) -> Vec<u32> {
        // Superclasses first.
        let place = |m: u32| self.above[class as usize].iter().position(|c| *c == self.methods[m as usize].class);
        let mut found: Vec<u32> = Vec::new();
        let own = self.methods[m as usize].class;
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let inherited = if x.class == OBJECT && self.has(class, FACE) {
                x.flags & PUB != 0
            } else {
                self.above[class as usize].contains(&x.class)
            };
            if x.class != class && x.class != own && inherited && self.same_signature(m, o) && self.replaceable(o, own) {
                found.insert(found.partition_point(|f| place(*f) <= place(o)), o)
            }
            o = x.next
        }
        found
    }
    /// Is there a static method like `m` in a superclass of `class`?
    fn static_above(&self, class: u32, m: u32) -> bool {
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            if x.flags & (STAT | PRIV) == STAT
                && x.class != class
                && !self.has(x.class, FACE)
                && self.above[class as usize].contains(&x.class)
                && self.same_signature(o, m)
            {
                return true;
            }
            o = x.next
        }
        false
    }
    /// The method of `class` itself with the name and parameters of `m`, or `NONE`.
    fn own(&self, class: u32, m: u32) -> u32 {
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE && !(self.methods[o as usize].class == class && self.same_signature(o, m)) {
            o = self.methods[o as usize].next
        }
        o
    }
    /// The method that runs when `m` is called on an object of exactly this class, or `NONE`.
    pub fn implementation(&self, class: u32, m: u32) -> u32 {
        if self.methods[m as usize].flags & PRIV != 0 {
            return m;
        }
        let mut best = NONE;
        let mut o = self.method_of[self.methods[m as usize].name as usize];
        while o != NONE {
            let x = &self.methods[o as usize];
            let next = x.next;
            if x.flags & (STAT | PRIV) == 0 && self.above[class as usize].contains(&x.class) && self.same_signature(m, o) && (o == m || self.replaceable(m, x.class)) {
                let better = match best {
                    NONE => true,
                    b => {
                        let b = &self.methods[b as usize];
                        match (self.has(x.class, FACE), self.has(b.class, FACE)) {
                            (false, true) => true,
                            (true, false) => false,
                            _ => self.above[x.class as usize].contains(&b.class),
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
    /// Does `class` or a superclass have a method for the abstract `m`? One with another kind of result does not
    /// count. One that is private in `class`, or static, does: that is another error.
    fn answered(&self, class: u32, m: u32) -> bool {
        let mut c = class;
        while c != NONE {
            let o = self.own(c, m);
            if o != NONE && (c == class || self.methods[o as usize].flags & PRIV == 0) && self.result_fits(o, m) {
                return self.methods[o as usize].flags & ABS == 0;
            }
            c = self.classes[c as usize].sup
        }
        false
    }
    fn result_fits(&self, m: u32, other: u32) -> bool {
        let (a, b) = (self.methods[m as usize].ret, self.methods[other as usize].ret);
        a == b || a == ERR || b == ERR || a > T_NULL && b > T_NULL && self.subtype(a, b)
    }
    /// Do the results of two methods with the same parameters not fit, without one among `all` that fits both?
    fn apart(&self, all: &[u32], a: u32, b: u32) -> bool {
        !self.result_fits(a, b) && !self.result_fits(b, a) && !all.iter().any(|c| self.same_signature(*c, a) && self.result_fits(*c, a) && self.result_fits(*c, b))
    }
    /// Is the class of one method above that of the other?
    fn related(&self, a: u32, b: u32) -> bool {
        let (a, b) = (self.methods[a as usize].class, self.methods[b as usize].class);
        self.above[a as usize].contains(&b) || self.above[b as usize].contains(&a)
    }
    /// Reports at `at` what is wrong with `m` as a replacement of `other`.
    fn check_override(&mut self, m: u32, other: u32, at: usize) -> bool {
        let rank = |f: u16| match f & (PUB | PROT | PRIV) {
            PUB => 3,
            PROT => 2,
            PRIV => 0,
            _ => 1,
        };
        let (a, b) = (self.methods[m as usize].flags, self.methods[other as usize].flags);
        let e = if a & STAT != 0 && b & STAT == 0 {
            E::OverrideStatic
        } else if b & FIN != 0 || a & STAT == 0 && b & STAT != 0 {
            E::OverrideMethod
        } else if rank(a) < rank(b) {
            E::OverrideAccess
        } else if !self.result_fits(m, other) {
            E::OverrideResult
        } else {
            return true;
        };
        self.error(e, at);
        false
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
            if !self.check_override(m, *o, at) {
                return;
            }
        }
        if flags & DEFAULTS != 0 && others.iter().any(|o| self.methods[*o as usize].class == OBJECT) {
            self.error(E::OverrideObject, at);
        }
        if let Some(n) = over {
            if flags & STAT != 0 {
                self.error(E::OverrideOnStatic, self.tok(n));
            } else if others.is_empty() {
                self.error(E::OverridesNothing, self.tok(n));
            }
        }
    }
    /// Checks a whole class against its supertypes: abstract methods that are missing, methods that it
    /// inherits from two sides.
    pub fn owes(&mut self, class: u32) {
        let x = &self.classes[class as usize];
        let at = x.tok.saturating_sub(1);
        // Only what comes from a class of the program can be missing.
        if x.implicit || self.above[class as usize].iter().skip(1).all(|c| *c == OBJECT) && x.flags & ABS != 0 {
            return;
        }
        let whole = x.flags & ABS == 0;
        let mut all = Vec::new();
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
            let (from, to) = self.classes[c as usize].members;
            // `javac` goes through the members of a class from last to first.
            for i in (from..to).rev() {
                if let Member::Method(m) = self.members[i]
                    && self.methods[m as usize].flags & (STAT | PRIV) == 0
                    && self.methods[m as usize].name != self.words.init
                {
                    all.push(m)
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
                let related = !self.has(y.class, FACE) || self.above[y.class as usize].contains(&self.methods[m as usize].class);
                if y.flags & ABS != 0 || !related || !self.result_fits(i, m) {
                    self.error(E::NotAbstract, at);
                    return;
                }
            }
        }
        if !whole {
            // `javac` compares what two of the types after `extends` and `implements` bring.
            let x = &self.classes[class as usize];
            let direct: Vec<u32> = core::iter::once(x.sup).chain(x.interfaces.iter().copied()).filter(|c| *c != NONE).collect();
            let from = |s: u32, m: u32| self.above[s as usize].contains(&self.methods[m as usize].class);
            let above = |a: u32, b: u32| self.above[self.methods[a as usize].class as usize].contains(&self.methods[b as usize].class);
            let meet = |a: u32, b: u32| {
                let mut pairs = direct.iter().enumerate().flat_map(|(i, s)| direct[i + 1..].iter().map(move |t| (*s, *t)));
                // One from a supertype of the other's class only counts if it comes later.
                pairs.any(|(s, t)| from(s, a) && from(t, b) && !above(b, a) || from(s, b) && from(t, a) && !above(a, b))
            };
            let clash = |a: u32, b: u32| self.same_signature(a, b) && self.apart(&all, a, b) && meet(a, b);
            let weak = |m: &&u32| {
                let i = self.implementation(class, **m);
                self.methods[**m as usize].flags & (ABS | DEFAULTS) != 0
                    && matches!(self.own(class, **m), o if o == NONE || self.methods[o as usize].flags & (STAT | PRIV) == 0)
                    && self.methods[**m as usize].class != class
                    && (i == NONE || self.has(self.methods[i as usize].class, FACE) || self.methods[i as usize].flags & ABS != 0)
            };
            if all
                .iter()
                .filter(weak)
                .enumerate()
                .any(|(i, a)| all.iter().filter(weak).take(i).any(|b| clash(*a, *b)))
            {
                self.error(E::Clash, at);
                return;
            }
        }
        // Two interfaces, neither above the other.
        for &m in &all {
            let i = self.implementation(class, m);
            if i == NONE || i == m || self.own(class, m) != NONE || self.related(i, m) || self.static_above(class, m) {
                continue;
            }
            let (a, b) = (self.methods[i as usize].class, self.methods[m as usize].class);
            let defaults = (self.methods[i as usize].flags | self.methods[m as usize].flags) & DEFAULTS != 0;
            let hidden = || {
                all.iter()
                    .any(|x| *x != m && *x != i && self.same_signature(*x, m) && self.above[self.methods[*x as usize].class as usize].contains(&b))
            };
            if self.has(a, FACE) && !hidden() && (defaults || self.apart(&all, i, m)) {
                self.error(E::Clash, at);
                return;
            }
        }
        // A method of a superclass can meet one of an interface only here.
        for &m in &all {
            // What replaces a method of an interface or an abstract one is checked here, before the other members.
            let own = self.own(class, m);
            if own != NONE {
                let node = self.methods[own as usize].node;
                if own != m
                    && self.has(self.methods[m as usize].class, FACE) | (self.methods[m as usize].flags & ABS != 0)
                    && !self.check_override(own, m, self.tok(node))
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
            if self.above[a as usize].contains(&b) {
                continue;
            }
            if !self.has(a, FACE) {
                if self.methods[i as usize].flags & ABS != 0 {
                    if self.apart(&all, i, m) {
                        self.error(E::Clash, at);
                        return;
                    }
                    // `javac` looks for one with a body, also behind the abstract one.
                    let mut c = self.classes[a as usize].sup;
                    while c != NONE && matches!(self.own(c, m), o if o == NONE || self.methods[o as usize].flags & ABS != 0) {
                        c = self.classes[c as usize].sup
                    }
                    if c != NONE && self.has(b, FACE) && !self.check_override(self.own(c, m), m, at) {
                        return;
                    }
                } else if self.has(b, FACE) && !self.check_override(i, m, at) {
                    return;
                }
            }
        }
    }
}
