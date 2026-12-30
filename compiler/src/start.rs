//! Finds the `main` that starts the program, or says why there is none, in the words of `java`.
use crate::check::*;
use crate::fold::T_VOID;
use alloc::vec::Vec;

impl Checker<'_, '_> {
    /// The name of a class as `getClass().getName()` gives it.
    pub fn full_name(&self, class: u32) -> Vec<u8> {
        let x = &self.classes[class as usize];
        let mut full = Vec::new();
        if x.outer != NONE {
            full = self.full_name(x.outer);
            full.push(b'$');
            if x.number > 0 {
                full.extend_from_slice(&crate::num::integer(x.number as i64))
            }
        } else if x.package != NONE {
            full.extend_from_slice(self.p.names.get(x.package));
            full.push(b'.');
        }
        if x.implicit {
            let n = self.p.files[x.file].name;
            full.extend_from_slice(n.strip_suffix(b".java").unwrap_or(n));
        } else {
            full.extend_from_slice(self.p.names.get(x.name))
        }
        full
    }
    /// The name of a class as `getClass().getSimpleName()` gives it. Like in the JDK, a class in the value of a field
    /// has its whole name there.
    pub fn simple_name(&self, class: u32) -> Vec<u8> {
        let x = &self.classes[class as usize];
        if x.outer != NONE && x.sort & LONG_NAME == 0 {
            return self.p.names.get(x.name).to_vec();
        }
        let mut full = self.full_name(class);
        let mut from = full.len();
        while from > 0 && full[from - 1] != b'.' {
            from -= 1
        }
        full.split_off(from)
    }
    /// The name of a class as programs write it, or `null` for one in a method.
    pub fn canonical_name(&self, class: u32) -> Vec<u8> {
        let x = &self.classes[class as usize];
        if x.outer == NONE {
            return self.full_name(class);
        }
        let mut full = self.canonical_name(x.outer);
        if x.number > 0 || full == b"null" {
            return b"null".to_vec();
        }
        full.push(b'.');
        full.extend_from_slice(self.p.names.get(x.name));
        full
    }
    /// The method that starts the program in this class: the one with arguments goes first.
    pub fn main_of(&mut self, class: u32) -> u32 {
        self.read(class);
        let mut best = NONE;
        let mut m = self.method_of[self.words.main as usize];
        while m != NONE {
            let x = &self.methods[m as usize];
            let at = |m: u32| {
                let above = &self.above[class as usize];
                let want = self.methods[m as usize].class;
                for i in 0..above.len() {
                    if above[i] == want {
                        return Some(i);
                    }
                }
                None
            };
            let args = self.types_of(m);
            // A static method of an interface is not inherited.
            let own = x.class == class || x.flags & STAT == 0 || !self.has(x.class, FACE);
            let fits = own && x.ret == T_VOID && x.flags & (PRIV | ABS) == 0 && (args.is_empty() || args == [self.strings]);
            if fits && at(m).is_some() && (best == NONE || args.len() > self.types_of(best).len() || args.len() == self.types_of(best).len() && at(m) < at(best)) {
                best = m
            }
            m = x.next
        }
        best
    }
    /// Finds the class to start and its method. Without a name it is the first class that has one. The error is what
    /// `java` prints when it finds none or cannot create the object for it.
    pub fn start(&mut self, name: &[u8]) -> Result<u32, Vec<u8>> {
        let mut dotted = Vec::with_capacity(name.len());
        for &b in name {
            dotted.push(if b == b'/' { b'.' } else { b })
        }
        let name = dotted;
        let class = if name.is_empty() {
            let (mut first, mut found) = (None, None);
            for c in 0..self.classes.len() as u32 {
                if !self.classes[c as usize].library && self.classes[c as usize].outer == NONE {
                    if first.is_none() {
                        first = Some(c)
                    }
                    if self.main_of(c) != NONE {
                        found = Some(c);
                        break;
                    }
                }
            }
            found.or(first)
        } else {
            let mut found = None;
            for c in 0..self.classes.len() as u32 {
                if self.full_name(c) == name {
                    found = Some(c);
                    break;
                }
            }
            found
        };
        let Some(class) = class else {
            return Err(if name.is_empty() {
                b"error: no class declared in source file\n".to_vec()
            } else {
                [
                    b"Error: Could not find or load main class ",
                    &name[..],
                    b"\nCaused by: java.lang.ClassNotFoundException: ",
                    &name,
                    b"\n",
                ]
                .concat()
            });
        };
        let (name, m) = (self.full_name(class), self.main_of(class));
        let parts: [&[u8]; 4] = if m == NONE {
            [
                b"Main method not found in class ",
                b", please define the main method as:\n   public static void main(String[] args)\nor a JavaFX application class must extend javafx.application.Application\n",
                b"",
                b"",
            ]
        } else if self.methods[m as usize].flags & STAT != 0 || self.create_with(class) != NONE {
            self.main = Some(class);
            return Ok(m);
        } else if self.has(class, ABS) {
            [b"abstract class ", b" can not be instantiated\nplease use a concrete class\n", b"", b""]
        } else if self.inner(class) && !self.in_method(class) {
            [
                b"non-static inner class ",
                b" constructor can not be invoked \nmake inner class static or move inner class out to separate source file\n",
                b"",
                b"",
            ]
        } else {
            [
                b"no non-private zero argument constructor found in class ",
                b"\nremove private from existing constructor or define as:\n   public ",
                &name,
                b"()\n",
            ]
        };
        Err([b"Error: ", parts[0], &name, parts[1], parts[2], parts[3]].concat())
    }
    /// The constructor for the object that an instance `main` runs on.
    pub fn create_with(&self, class: u32) -> u32 {
        if self.has(class, ABS) || self.inner(class) || !self.classes[class as usize].hidden.is_empty() {
            return NONE;
        }
        for m in 0..self.methods.len() {
            let x = &self.methods[m];
            if x.class == class && x.name == self.words.init && x.params.0 == x.params.1 && x.flags & PRIV == 0 {
                return m as u32;
            }
        }
        NONE
    }
}
