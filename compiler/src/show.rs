//! What the checker found out, as text, for `tools/fuzz/questions.py`. Only in the build for this machine.
use crate::check::*;
use crate::fold::*;
use crate::generic::{ANY, EXTENDS};
use crate::tree::*;
use crate::{File, Program};
use std::string::{String, ToString};
use std::{format, vec::Vec};

/// The same as `tools/fuzz/Types.java`: a line `line type` for every `var`, a line `line:column key` for every error,
/// and what is not supported yet.
pub fn types(files: &[File], stored: &'static [u8]) -> String {
    let mut out = String::new();
    let mut p = Program::read(files, stored);
    if p.errors.is_empty() {
        let c = Checker::new(&mut p, files.len(), stored);
        for n in 0..c.p.tree.len() {
            if c.kind(n) != LocalVar {
                continue;
            }
            let mut all = Vec::new();
            c.p.tree.children(n, &mut all);
            let inferred = |t: &usize| c.kind(*t) == TyName && c.p.names.get(c.word(c.tok(*t))) == b"var";
            if let [t, v] = all[..]
                && inferred(&t)
            {
                let (_, line, _) = c.p.locate(c.pos(c.tok(t)));
                out += &format!("{line} {}\n", c.show(c.locals[c.sym[v] as usize].ty));
            }
        }
        if let Some((what, at)) = c.unsupported {
            out += &format!("not supported yet: {what} in line {}\n", c.p.locate(at).1)
        }
    }
    for d in p.diagnostics() {
        out += &format!("{}:{} {}\n", d.line, d.column, d.error.key())
    }
    out
}

impl Checker<'_, '_> {
    fn show(&self, t: Ty) -> String {
        let name = |c: u32| String::from_utf8_lossy(self.p.names.get(self.classes[c as usize].name)).to_string();
        let all = |l: &[Ty]| l.iter().map(|t| self.show(*t)).collect::<Vec<_>>();
        if t == T_MIXED {
            return "mixed".to_string();
        }
        match self.types[t as usize] {
            Kind::Basic => ["error", "byte", "short", "char", "int", "long", "float", "double", "boolean", "void", "null"][t as usize].to_string(),
            Kind::Class(c) => name(c),
            Kind::Array(of) => self.show(of) + "[]",
            Kind::Of(c, _) => {
                let args = all(self.args(t));
                let (own, outer) = args.split_at(self.classes[c as usize].own);
                let own = if own.is_empty() { String::new() } else { format!("<{}>", own.join(",")) };
                let outer = if outer.is_empty() {
                    String::new()
                } else {
                    format!("{}<{}>.", name(self.classes[c as usize].outer), outer.join(","))
                };
                outer + &name(c) + &own
            }
            Kind::Wild(ANY, _) => "?".to_string(),
            Kind::Wild(EXTENDS, of) => format!("? extends {}", self.show(of)),
            Kind::Wild(_, of) => format!("? super {}", self.show(of)),
            Kind::Var(v) if self.g.vars[v as usize].name == NONE => "capture".to_string(),
            Kind::Var(v) => String::from_utf8_lossy(self.p.names.get(self.g.vars[v as usize].name)).to_string(),
            Kind::Mix(c) => all(&self.classes[c as usize].direct).join("&"),
        }
    }
}
