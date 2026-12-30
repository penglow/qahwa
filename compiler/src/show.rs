//! What the checker found out, as text, for `tools/fuzz/questions.py`. Only in the build for this machine.
use crate::check::*;
use crate::fold::*;
use crate::generic::{ANY, EXTENDS};
use crate::literal::Value;
use crate::stored::Data;
use crate::tree::*;
use crate::{File, Program};
use std::string::{String, ToString};
use std::{format, vec::Vec};

/// The same as `tools/fuzz/Types.java`: a line `line type` for every `var`, a line `line:column key` for every error,
/// and what is not supported yet.
pub fn types(files: &[File], data: Data) -> String {
    let mut out = String::new();
    let mut p = Program::read(files, data);
    if p.errors.is_empty() {
        let c = Checker::new(&mut p, files.len());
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
    let keys = p.data.keys;
    for d in p.diagnostics() {
        out += &format!("{}:{} {}\n", d.line, d.column, d.error.key(keys))
    }
    out
}

/// Every public or protected member of the library's public classes, for `tools/Api.java`, which writes the same for
/// the JDK. Type parameters are `C0`, `C1` of the class and `M0`, `M1` of a method.
pub fn api(data: Data) -> String {
    let mut p = Program::read(&[], data);
    let mut c = Checker::new(&mut p, 0);
    let mut out = String::new();
    for class in 0..c.classes.len() {
        c.read(class as u32);
        let x = &c.classes[class];
        if !x.library || x.flags & PUB == 0 || x.package == NONE {
            continue;
        }
        let (vars, members) = (x.params.clone(), x.members);
        let direct: Vec<String> = x.direct.iter().map(|t| c.full(*t, &vars, &[])).collect();
        let kind = if x.flags & FACE != 0 { "interface" } else { "class" };
        out += &format!(
            "{}{kind} {}{} : {}\n",
            words(if x.outer == NONE { x.flags & !STAT } else { x.flags }),
            String::from_utf8_lossy(&c.full_name(class as u32)),
            c.shown_bounds(&vars, &vars, &[]),
            direct.join(", ")
        );
        for i in members.0..members.1 {
            match c.members[i] {
                Member::Field(f) if c.fields[f as usize].flags & (PUB | PROT) != 0 => {
                    c.initializer(f);
                    let v = &c.fields[f as usize];
                    let value = match c.constant(v.cst) {
                        Some(Value::Int(v)) => format!(" = {v}"),
                        Some(Value::Long(v)) => format!(" = {v}"),
                        Some(Value::Float(v)) => format!(" = {:x}", v.to_bits()),
                        Some(Value::Double(v)) => format!(" = {:x}", v.to_bits()),
                        _ => String::new(),
                    };
                    let name = String::from_utf8_lossy(c.p.names.get(v.name)).to_string();
                    out += &format!("  {}{name} : {}{value}\n", words(v.flags), c.full(v.ty, &vars, &[]))
                }
                Member::Method(m) if c.methods[m as usize].flags & (PUB | PROT) != 0 => {
                    let x = &c.methods[m as usize];
                    let types: Vec<String> = c.types_of(m).iter().map(|t| c.full(*t, &vars, &x.vars)).collect();
                    let later = if x.flags & LATER != 0 { "later " } else { "" };
                    let many = if x.flags & VARIABLE != 0 { "..." } else { "" };
                    let name = String::from_utf8_lossy(c.p.names.get(x.name)).to_string();
                    let (bounds, ret) = (c.shown_bounds(&x.vars, &vars, &x.vars), c.full(x.ret, &vars, &x.vars));
                    out += &format!("  {later}{}{name}{bounds}({}){many} : {ret}\n", words(x.flags), types.join(", "))
                }
                _ => {}
            }
        }
    }
    out
}
fn words(flags: u16) -> String {
    let all = [(PROT, "protected "), (STAT, "static "), (ABS, "abstract "), (FIN, "final ")];
    all.iter().filter(|w| flags & w.0 != 0).map(|w| w.1).collect()
}

impl Checker<'_, '_> {
    fn shown_bounds(&self, own: &[u32], class: &[u32], method: &[u32]) -> String {
        let one = |v: &u32| self.full(self.g.vars[*v as usize].upper, class, method);
        if own.is_empty() {
            String::new()
        } else {
            format!("<{}>", own.iter().map(one).collect::<Vec<_>>().join(", "))
        }
    }
    /// A type with the packages of its classes.
    fn full(&self, t: Ty, class: &[u32], method: &[u32]) -> String {
        let all = |l: &[Ty]| l.iter().map(|t| self.full(*t, class, method)).collect::<Vec<_>>();
        let place = |l: &[u32], v: u32| l.iter().position(|x| *x == v);
        match self.types[t as usize] {
            Kind::Class(c) => String::from_utf8_lossy(&self.full_name(c)).to_string(),
            Kind::Array(of) => self.full(of, class, method) + "[]",
            Kind::Of(c, _) => format!("{}<{}>", String::from_utf8_lossy(&self.full_name(c)), all(self.args(t)).join(", ")),
            Kind::Wild(EXTENDS, of) => format!("? extends {}", self.full(of, class, method)),
            Kind::Wild(mode, of) if mode != ANY => format!("? super {}", self.full(of, class, method)),
            Kind::Mix(c) => all(&self.classes[c as usize].direct).join(" & "),
            Kind::Var(v) => match (place(class, v), place(method, v)) {
                (_, Some(i)) => format!("M{i}"),
                (Some(i), _) => format!("C{i}"),
                _ => "unknown".to_string(),
            },
            _ => self.show(t),
        }
    }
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
