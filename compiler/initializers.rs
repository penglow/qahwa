//! Checks the order of the library's static initializers when the compiler is built: in a finished program they all
//! run at the start, in the order of `lib/files`, so none may read a field that gets its value later.
use crate::check::*;
use crate::fold::*;
use crate::link::Target;
use crate::literal::Value;
use crate::tok::*;
use crate::tree::*;

/// Does this static field get its value from code? Constants have their value from the start.
fn needs_code(c: &Checker, f: u32) -> bool {
    let v = &c.fields[f as usize];
    v.flags & HAS_INIT != 0 && v.node != NOWHERE && v.node > 0 && (c.value(v.node - 1).is_none() || c.marks[v.node - 1] & BOX != 0)
}
fn simple_class(c: &Checker, class: u32) -> String {
    let x = &c.classes[class as usize];
    if x.name != NONE {
        String::from_utf8_lossy(c.p.names.get(x.name)).into_owned()
    } else {
        String::from(format!("class {class}"))
    }
}
fn field_name(c: &Checker, f: u32) -> String {
    let v = &c.fields[f as usize];
    format!("{}.{}", simple_class(c, v.class), String::from_utf8_lossy(c.p.names.get(v.name)))
}
fn method_label(c: &Checker, m: u32) -> String {
    let x = &c.methods[m as usize];
    format!("{}.{}", simple_class(c, x.class), String::from_utf8_lossy(c.p.names.get(x.name)))
}
#[derive(Default)]
struct InitUnit {
    reads: Vec<u32>,
    makes: Vec<u32>,
    exact: Vec<u32>,
    virt: Vec<(u32, u32)>,
    closures: Vec<u32>,
    /// The method whose body this is, or `NONE`.
    method: u32,
    /// The lambda whose body this is, or `NONE`.
    lambda: u32,
}
#[derive(Default)]
struct InitAnalysis {
    late: Vec<bool>,
    order: Vec<u64>,
    units: Vec<InitUnit>,
    method_unit: Vec<u32>,
    field_unit: Vec<u32>,
    member_unit: Vec<u32>,
    lambda_unit: Vec<u32>,
    mark: Vec<u32>,
    parent: Vec<u32>,
    stamp: u32,
}
struct Violation {
    f: u32,
    g: u32,
    chain: Vec<String>,
}
impl InitAnalysis {
    fn unit_label(&self, c: &Checker, u: u32) -> Option<String> {
        let x = &self.units[u as usize];
        if x.method != NONE {
            return Some(method_label(c, x.method));
        }
        if x.lambda != NONE {
            let made = &c.lambdas[x.lambda as usize].made;
            return Some(if made.name != NONE {
                String::from_utf8_lossy(c.p.names.get(made.name)).into_owned()
            } else {
                "<lambda>".to_string()
            });
        }
        None
    }
    fn chain(&self, c: &Checker, root: u32, at: u32) -> Vec<String> {
        let mut ret = Vec::new();
        let mut u = at;
        while u != root && u != NONE {
            if let Some(s) = self.unit_label(c, u) {
                ret.push(s)
            }
            u = self.parent[u as usize]
        }
        ret.reverse();
        ret
    }
    fn add(&mut self, ctx: u32, root: usize, method: u32, lambda: u32, work: &mut Vec<(u32, u32, usize)>) -> u32 {
        let id = self.units.len() as u32;
        let mut u = InitUnit::default();
        u.method = method;
        u.lambda = lambda;
        self.units.push(u);
        work.push((id, ctx, root));
        id
    }
    fn push_node(&mut self, c: &Checker, ctx: u32, n: usize, u: &mut InitUnit, work: &mut Vec<(u32, u32, usize)>) {
        let s = c.sym[n];
        match c.kind(n) {
            Call if s != NONE && (s as usize) < c.methods.len() => match c.target(n, ctx) {
                Target::Static(m) | Target::Exact(m) => u.exact.push(m),
                Target::Virtual(m, on) => u.virt.push((m, on)),
                Target::Copy(_) => {}
            },
            New if s != NONE && (s as usize) < c.methods.len() => {
                let m = s;
                u.makes.push(c.methods[m as usize].class);
                u.exact.push(m)
            }
            Lambda if s != NONE && (s as usize) < c.lambdas.len() => {
                let id = s as usize;
                let unit = if self.lambda_unit[id] == NONE {
                    let body = c.lambda_parts(n).1;
                    let v = self.add(ctx, body, NONE, s, work);
                    self.lambda_unit[id] = v;
                    v
                } else {
                    self.lambda_unit[id]
                };
                u.closures.push(unit)
            }
            MethodRef | NewRef if s != NONE && (s as usize) < c.refs.len() => {
                let r = &c.refs[s as usize];
                if let Some((seen, _, _)) = r.found {
                    let m = seen.m;
                    let x = &c.methods[m as usize];
                    if x.flags & STAT != 0 || (x.flags | c.classes[x.class as usize].flags) & (FIN | PRIV) != 0 {
                        u.exact.push(m)
                    } else {
                        let on = c.class_type(r.on).unwrap_or(OBJECT);
                        u.virt.push((m, on))
                    }
                    if r.new {
                        u.makes.push(x.class)
                    }
                }
            }
            _ => {}
        }
    }
    fn build(c: &mut Checker) -> InitAnalysis {
        let mut a = InitAnalysis {
            late: alloc::vec![false; c.fields.len()],
            order: alloc::vec![u64::MAX; c.fields.len()],
            units: Vec::new(),
            method_unit: alloc::vec![NONE; c.methods.len()],
            field_unit: alloc::vec![NONE; c.fields.len()],
            member_unit: alloc::vec![NONE; c.members.len()],
            lambda_unit: alloc::vec![NONE; c.lambdas.len()],
            mark: Vec::new(),
            parent: Vec::new(),
            stamp: 0,
        };
        for class in 0..c.classes.len() as u32 {
            let (from, to) = c.range(class);
            for i in from..to {
                if let Member::Field(f) = c.members[i] {
                    a.order[f as usize] = (class as u64) << 32 | i as u64;
                    if c.fields[f as usize].flags & STAT != 0 && needs_code(c, f) {
                        a.late[f as usize] = true
                    }
                }
            }
        }
        let mut work: Vec<(u32, u32, usize)> = Vec::new();
        for f in 0..c.fields.len() as u32 {
            let v = &c.fields[f as usize];
            if v.flags & HAS_INIT != 0 && v.node != NOWHERE && v.node > 0 {
                a.field_unit[f as usize] = a.add(v.class, v.node - 1, NONE, NONE, &mut work)
            }
        }
        for m in 0..c.methods.len() as u32 {
            let x = &c.methods[m as usize];
            if let Some(body) = x.body {
                a.method_unit[m as usize] = a.add(x.class, body, m, NONE, &mut work)
            } else if x.name == c.words.init {
                let id = a.units.len() as u32;
                let mut u = InitUnit::default();
                u.method = m;
                a.units.push(u);
                a.method_unit[m as usize] = id
            }
        }
        for class in 0..c.classes.len() as u32 {
            let (from, to) = c.range(class);
            for i in from..to {
                if let Member::Init(n, _) = c.members[i] {
                    a.member_unit[i] = a.add(class, n - 1, NONE, NONE, &mut work)
                }
            }
        }
        while let Some((id, ctx, root)) = work.pop() {
            let mut u = InitUnit::default();
            u.method = a.units[id as usize].method;
            u.lambda = a.units[id as usize].lambda;
            let code = c.code_of(root);
            let mut writes: Vec<usize> = Vec::new();
            for i in 0..code.len() {
                let n = code[i];
                if c.kind(n) == Assign {
                    writes.push(c.p.tree.before(n - 1))
                }
            }
            for i in 0..code.len() {
                let n = code[i];
                if let Some(Value::Str(_)) = c.value(n) {
                    if let Some(class) = c.class_type(T_STRING) {
                        if !u.makes.contains(&class) {
                            u.makes.push(class)
                        }
                    }
                }
                let s = c.sym[n];
                if matches!(c.kind(n), Name | NameLv | FieldGet) && s != NONE && s != LENGTH && s & FIELD != 0 {
                    let f = s & !FIELD;
                    if (f as usize) < c.fields.len() && a.late[f as usize] && !writes.contains(&n) {
                        if !u.reads.contains(&f) {
                            u.reads.push(f)
                        }
                    }
                }
                a.push_node(c, ctx, n, &mut u, &mut work);
            }
            a.units[id as usize] = u;
        }
        a.mark = alloc::vec![0; a.units.len()];
        a.parent = alloc::vec![NONE; a.units.len()];
        a
    }
}
impl InitAnalysis {
    fn visit(
        &mut self,
        c: &mut Checker,
        root_f: u32,
        root_unit: u32,
        idx: usize,
        created: &mut Vec<Vec<u32>>,
        root_of: &[u32],
        record: bool,
        violations: &mut Vec<Violation>,
    ) -> bool {
        self.stamp = self.stamp.wrapping_add(1);
        if self.stamp == 0 {
            self.mark.fill(0);
            self.stamp = 1
        }
        let stamp = self.stamp;
        let mut changed = false;
        let mut stack = alloc::vec![root_unit];
        self.mark[root_unit as usize] = stamp;
        self.parent[root_unit as usize] = NONE;
        while let Some(u) = stack.pop() {
            let reads_len = self.units[u as usize].reads.len();
            for i in 0..reads_len {
                let g = self.units[u as usize].reads[i];
                let gi = root_of[g as usize];
                if gi != NONE && gi != idx as u32 {
                    let n = created[gi as usize].len();
                    for j in 0..n {
                        let k = created[gi as usize][j];
                        if !created[idx].contains(&k) {
                            created[idx].push(k);
                            changed = true
                        }
                    }
                }
                if record && g != root_f && self.late[g as usize] && self.order[g as usize] > self.order[root_f as usize] {
                    if !violations.iter().any(|v| v.f == root_f && v.g == g) {
                        let chain = self.chain(c, root_unit, u);
                        violations.push(Violation { f: root_f, g, chain })
                    }
                }
            }
            let makes_len = self.units[u as usize].makes.len();
            for i in 0..makes_len {
                let k = self.units[u as usize].makes[i];
                if !created[idx].contains(&k) {
                    created[idx].push(k);
                    changed = true
                }
            }
            let closures_len = self.units[u as usize].closures.len();
            for i in 0..closures_len {
                let l = self.units[u as usize].closures[i];
                if self.mark[l as usize] != stamp {
                    self.mark[l as usize] = stamp;
                    self.parent[l as usize] = u;
                    stack.push(l)
                }
            }
            let exact_len = self.units[u as usize].exact.len();
            for i in 0..exact_len {
                let m = self.units[u as usize].exact[i] as usize;
                let v = self.method_unit[m];
                if v != NONE && self.mark[v as usize] != stamp {
                    self.mark[v as usize] = stamp;
                    self.parent[v as usize] = u;
                    stack.push(v)
                }
            }
            let method = self.units[u as usize].method;
            if method != NONE {
                let x = &c.methods[method as usize];
                if x.name == c.words.init {
                    let (class, call, sup) = (x.class, x.call, x.sup);
                    let mut own = call.is_none();
                    if let Some(n) = call {
                        own |= c.p.toks.kind(c.tok(n)) == SUPER
                    }
                    if own {
                        let (from, to) = c.range(class);
                        let mut inits: Vec<u32> = Vec::new();
                        for i in from..to {
                            match c.members[i] {
                                Member::Field(f) if c.fields[f as usize].flags & STAT == 0 && c.fields[f as usize].flags & HAS_INIT != 0 => {
                                    let v = self.field_unit[f as usize];
                                    if v != NONE {
                                        inits.push(v)
                                    }
                                }
                                Member::Init(_, false) => {
                                    let v = self.member_unit[i];
                                    if v != NONE {
                                        inits.push(v)
                                    }
                                }
                                _ => {}
                            }
                        }
                        for v in inits {
                            if self.mark[v as usize] != stamp {
                                self.mark[v as usize] = stamp;
                                self.parent[v as usize] = u;
                                stack.push(v)
                            }
                        }
                    }
                    if call.is_none() {
                        if let Some(sup) = sup {
                            let m = sup as usize;
                            if m < self.method_unit.len() {
                                let v = self.method_unit[m];
                                if v != NONE && self.mark[v as usize] != stamp {
                                    self.mark[v as usize] = stamp;
                                    self.parent[v as usize] = u;
                                    stack.push(v)
                                }
                            }
                        }
                    }
                }
            }
            let virt_len = self.units[u as usize].virt.len();
            for i in 0..virt_len {
                let (m, on) = self.units[u as usize].virt[i];
                let mut any = false;
                let count = created[idx].len();
                for j in 0..count {
                    let k = created[idx][j] as usize;
                    if !c.above[k].contains(&on) {
                        continue;
                    }
                    let to = c.chosen(k as u32, m, true);
                    if to != NONE {
                        any = true;
                        let v = self.method_unit[to as usize];
                        if v != NONE && self.mark[v as usize] != stamp {
                            self.mark[v as usize] = stamp;
                            self.parent[v as usize] = u;
                            stack.push(v)
                        }
                    }
                }
                if !any {
                    let v = self.method_unit[m as usize];
                    if v != NONE && self.mark[v as usize] != stamp {
                        self.mark[v as usize] = stamp;
                        self.parent[v as usize] = u;
                        stack.push(v)
                    }
                }
            }
        }
        changed
    }
    fn check(&mut self, c: &mut Checker) -> Vec<Violation> {
        let mut roots = Vec::new();
        let mut root_of = alloc::vec![NONE; c.fields.len()];
        for class in 0..c.classes.len() as u32 {
            let (from, to) = c.range(class);
            for i in from..to {
                if let Member::Field(f) = c.members[i] {
                    if self.field_unit[f as usize] != NONE {
                        root_of[f as usize] = roots.len() as u32;
                        roots.push(f)
                    }
                }
            }
        }
        let mut created: Vec<Vec<u32>> = alloc::vec![Vec::new(); roots.len()];
        let mut scratch = Vec::new();
        loop {
            let mut changed = false;
            for idx in 0..roots.len() {
                let f = roots[idx];
                let root = self.field_unit[f as usize];
                changed |= self.visit(c, f, root, idx, &mut created, &root_of, false, &mut scratch);
            }
            if !changed {
                break;
            }
        }
        let mut violations = Vec::new();
        for idx in 0..roots.len() {
            let f = roots[idx];
            if !self.late[f as usize] {
                continue;
            }
            let root = self.field_unit[f as usize];
            self.visit(c, f, root, idx, &mut created, &root_of, true, &mut violations);
        }
        violations
    }
}
/// Checks that static fields of the library do not read fields whose initializers run later.
pub fn check_initializers(c: &mut Checker) -> Option<String> {
    let mut a = InitAnalysis::build(c);
    let violations = a.check(c);
    if violations.is_empty() {
        return None;
    }
    let mut out = String::new();
    for (i, v) in violations.iter().enumerate() {
        if i > 0 {
            out.push('\n')
        }
        let chain = if v.chain.is_empty() { "directly".to_string() } else { v.chain.join(" -> ") };
        out.push_str(&format!("{} reads {}, which gets its value later: {}", field_name(c, v.f), field_name(c, v.g), chain))
    }
    Some(out)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn check(files: &[(&str, &str)]) -> Result<(), String> {
        let mut all: Vec<(&str, &str)> = vec![
            ("java/lang/Object.java", "package java.lang; public class Object {}"),
            ("java/lang/String.java", "package java.lang; public class String {}"),
            (
                "java/lang/Enum.java",
                "package java.lang; public abstract class Enum { private final String name; private final int ordinal; private final int type; protected Enum(String name, int ordinal) { this.name = name; this.ordinal = ordinal; } public final String name() { return name; } public final int ordinal() { return ordinal; } static Enum find(Object[] all, String name, String type) { return null; } }",
            ),
        ];
        all.extend_from_slice(files);
        let texts: Vec<Vec<u8>> = all.iter().map(|(_, text)| text.as_bytes().to_vec()).collect();
        let list: Vec<crate::source::File> = all
            .iter()
            .zip(&texts)
            .map(|((name, _), text)| crate::source::File { name: name.as_bytes(), text })
            .collect();
        let mut p = crate::source::Program::read(&list, crate::direct());
        let mut c = Checker::new(&mut p, 0);
        c.all_code();
        assert!(
            c.p.errors.is_empty(),
            "{:?}",
            c.p.diagnostics().iter().map(|d| (d.error.key(c.p.data.keys), d.file, d.line)).collect::<Vec<_>>()
        );
        assert!(c.unsupported.is_none(), "{:?}", c.unsupported.map(|u| (u.0, c.p.locate(u.1))));
        match check_initializers(&mut c) {
            Some(msg) => Err(msg),
            None => Ok(()),
        }
    }

    #[test]
    fn wrong_order_is_reported() {
        let msg = check(&[
            ("A.java", "public class A { static int x = B.y + 1; }"),
            ("B.java", "public class B { static int y = v(); static int v() { return 1; } }"),
        ])
        .unwrap_err();
        assert!(msg.contains("A.x reads B.y"), "{msg}");
        assert!(msg.contains("which gets its value later"), "{msg}");
    }

    #[test]
    fn right_order_passes() {
        check(&[
            ("B.java", "public class B { static int y = v(); static int v() { return 1; } }"),
            ("A.java", "public class A { static int x = B.y + 1; }"),
        ])
        .unwrap();
    }

    #[test]
    fn method_chain_is_named() {
        let msg = check(&[
            ("A.java", "public class A { static int x = B.m(); }"),
            (
                "B.java",
                "public class B { static int m() { return n(); } static int n() { return y; } static int y = v(); static int v() { return 1; } }",
            ),
        ])
        .unwrap_err();
        assert!(msg.contains("A.x reads B.y"), "{msg}");
        assert!(msg.contains("B.m -> B.n"), "{msg}");
    }

    #[test]
    fn later_field_of_same_class_is_reported() {
        let msg = check(&[(
            "A.java",
            "public class A { static int x = A.y + 1; static int y = v(); static int v() { return 2; } }",
        )])
        .unwrap_err();
        assert!(msg.contains("A.x reads A.y"), "{msg}");
    }

    #[test]
    fn constructor_and_instance_initializer_are_followed() {
        let msg = check(&[
            ("A.java", "public class A { static int x = new B().m; }"),
            ("B.java", "public class B { int m = C.y; }"),
            ("C.java", "public class C { static int y = v(); static int v() { return 1; } }"),
        ])
        .unwrap_err();
        assert!(msg.contains("A.x reads C.y"), "{msg}");
        assert!(msg.contains("B.<init>"), "{msg}");
        let msg = check(&[
            ("A.java", "public class A { static int x = new B().m; }"),
            ("B.java", "public class B { int m = 1; B() { n(); } void n() { m = C.y; } }"),
            ("C.java", "public class C { static int y = v(); static int v() { return 1; } }"),
        ])
        .unwrap_err();
        assert!(msg.contains("B.<init> -> B.n"), "{msg}");
    }

    #[test]
    fn virtual_calls_only_reach_created_classes() {
        // B is created, Sub is not: Sub.m cannot run in A.x.
        check(&[
            ("B.java", "public class B { int m() { return 1; } }"),
            ("Sub.java", "public class Sub extends B { int m() { return D.z; } }"),
            ("A.java", "public class A { static int x = new B().m(); }"),
            ("D.java", "public class D { static int z = v(); static int v() { return 1; } }"),
        ])
        .unwrap();
        // Sub is created: its replacement runs and is followed.
        let msg = check(&[
            ("B.java", "public class B { int m() { return 1; } }"),
            ("Sub.java", "public class Sub extends B { int m() { return D.z; } }"),
            ("A.java", "public class A { static int x = new Sub().m(); }"),
            ("D.java", "public class D { static int z = v(); static int v() { return 1; } }"),
        ])
        .unwrap_err();
        assert!(msg.contains("A.x reads D.z"), "{msg}");
        assert!(msg.contains("Sub.m"), "{msg}");
    }

    #[test]
    fn classes_created_by_a_read_field_reach_the_reader() {
        let msg = check(&[
            ("F.java", "public interface F { int get(); }"),
            ("A.java", "public class A { static F a = new Sub(); }"),
            ("B.java", "public class B { static int x = A.a.get(); }"),
            ("C.java", "public class C { static int z = v(); static int v() { return 1; } }"),
            ("Sub.java", "public class Sub implements F { public int get() { return C.z; } }"),
        ])
        .unwrap_err();
        assert!(msg.contains("B.x reads C.z"), "{msg}");
        assert!(msg.contains("Sub.get"), "{msg}");
    }

    #[test]
    fn lambda_and_enum_are_followed() {
        let msg = check(&[
            ("F.java", "public interface F { int get(); }"),
            ("A.java", "public class A { static F f = () -> B.y; }"),
            ("B.java", "public class B { static int y = v(); static int v() { return 1; } }"),
        ])
        .unwrap_err();
        assert!(msg.contains("A.f reads B.y"), "{msg}");
        let msg = check(&[
            ("A.java", "public class A { static int x = E.values().length; }"),
            ("E.java", "public enum E { X, Y }"),
        ])
        .unwrap_err();
        assert!(msg.contains("A.x reads E.$VALUES"), "{msg}");
        assert!(msg.contains("E.values"), "{msg}");
        let msg = check(&[
            ("A.java", "public class A { static int x = E.valueOf(\"X\").ordinal(); }"),
            ("E.java", "public enum E { X, Y }"),
        ])
        .unwrap_err();
        assert!(msg.contains("A.x reads E.$VALUES"), "{msg}");
        assert!(msg.contains("E.valueOf"), "{msg}");
    }
}
