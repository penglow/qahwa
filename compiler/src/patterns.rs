//! Patterns: their types, which values they fit, and whether a `switch` has a case for every value.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::generic::{ANY, EXTENDS, has_u32};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

/// A mark of patterns: every value that comes here fits, also null inside a record.
pub const TOTAL: u8 = 1;
/// Marks of a `switch`: it needs a case for every value, and it has one for every value although it has no `default`.
pub const NEEDS_ALL: u8 = 1;
pub const HAS_ALL: u8 = 2;

/// How much work the question about all values may take.
const WORK: u32 = 1 << 20;

impl Checker<'_, '_> {
    pub fn is_pattern(&self, n: usize) -> bool {
        matches!(self.kind(n), TypePat | RecPat | AnyPat)
    }
    /// The parts of a pattern: its type, if it has one, and the patterns inside.
    pub fn pattern_parts(&mut self, n: usize) -> (usize, Vec<usize>) {
        let mut all = Vec::new();
        self.p.tree.children(n, &mut all);
        let mut kept = 0;
        for i in 0..all.len() {
            let k = all[i];
            if !matches!(self.kind(k), Mods | Anno) {
                all[kept] = k;
                kept += 1;
            }
        }
        all.truncate(kept);
        if all.is_empty() {
            return (NOWHERE, all);
        }
        (all.remove(0), all)
    }
    /// The components of a record: their fields.
    pub fn components(&self, class: u32) -> Vec<u32> {
        let (from, to) = self.range(class);
        let mut out = Vec::new();
        for i in from..to {
            if let Member::Field(f) = self.members[i] {
                if self.fields[f as usize].flags & STAT == 0 {
                    out.push(f)
                }
            }
        }
        out
    }
    /// Does this label name a constant of an enum?
    pub fn is_constant(&self, l: usize) -> bool {
        matches!(self.kind(l), Name | FieldGet) && self.value(l).is_none() && self.sym[l] < LENGTH && self.sym[l] & FIELD != 0
    }
    /// Is this the method of a record that reads a component?
    pub fn is_accessor(&self, m: u32) -> bool {
        let x = &self.methods[m as usize];
        if !self.is_record(x.class) || x.params.0 != x.params.1 {
            return false;
        }
        let (class, name) = (x.class, x.name);
        let components = self.components(class);
        for i in 0..components.len() {
            if self.fields[components[i] as usize].name == name {
                return true;
            }
        }
        false
    }
    /// The method that reads this component, if the program has its own.
    pub fn accessor(&mut self, f: u32) -> Option<u32> {
        let (class, name) = (self.fields[f as usize].class, self.fields[f as usize].name);
        let m = self.own_method(class, name, (0, 0));
        (m != NONE && self.kind(self.methods[m as usize].node) != RecGet).then_some(m)
    }
    /// The first token of a type.
    fn type_start(&self, r: usize) -> usize {
        self.tok(r + 1 - self.p.tree.size(r))
    }
    /// Checks the pattern `n` for a value of type `t`. Its variables are added to those that are there if a condition
    /// is true. `inside` a record a pattern can say `var` or nothing. `at` is where an error about the types is, if not
    /// at the pattern. `owner` is the record pattern around it, if any.
    pub fn pattern(&mut self, n: usize, t: Ty, inside: bool, at: Option<usize>, owner: u32) {
        if self.kind(n) == AnyPat {
            self.ty[n] = t;
            self.marks[n] |= TOTAL;
            return;
        }
        let (r, parts) = self.pattern_parts(n);
        let first = n + 1 - self.p.tree.size(n);
        let fin = self.kind(first) == Mods && self.modifiers(self.tok(first)) >> FINAL & 1 != 0;
        if self.kind(n) == RecPat {
            for i in first..=r {
                if self.kind(i) == Anno {
                    _ = self.error(E::RecordPatternAnno, self.tok(i));
                }
            }
            if fin {
                _ = self.error(E::ModifierHere, self.tok(first));
            }
        }
        if self.kind(n) == TypePat {
            let _ = self.notes_of(n, crate::notes::T_LOCAL, true);
        }
        let infer = inside && self.kind(r) == TyName && self.word(self.tok(r)) == W_VAR;
        let mut to = if infer {
            self.upward(t)
        } else {
            let to = self.type_of(r);
            self.validate(r);
            to
        };
        let written = to;
        if self.kind(n) == RecPat && to != ERR {
            to = self.record_type(to, t);
        }
        self.ty[n] = to;
        if self.kind(n) == TypePat {
            self.bind(n, to, if fin { FIN } else { 0 }, owner);
            if !(inside && t < T_NULL && t == to) {
                self.fits_test(t, to, r, at);
            }
            if t == to || t > T_NULL && to > T_NULL && self.all_are(t, to) {
                self.marks[n] |= TOTAL
            }
            return;
        }
        let class = self.base(to);
        let mut fields = Vec::new();
        let mut count = false;
        if to != ERR {
            if !self.is_record(class) {
                _ = self.error(E::NoRecord, self.type_start(r));
                to = ERR;
            } else if self.is_raw(written) && t != ERR && !self.within_bounds(to) {
                _ = self.error(E::PatternInfer, self.type_start(r));
                return;
            } else {
                fields = self.components(class);
                count = fields.len() != parts.len();
            }
        }
        for i in 0..parts.len() {
            let p = parts[i];
            let t = match fields.get(i) {
                Some(f) => self.seen(self.fields[*f as usize].ty, class, to),
                None => ERR,
            };
            self.pattern(p, t, true, None, n as u32);
        }
        if count {
            _ = self.error(E::PatternCount, self.type_start(r));
        }
        if to != ERR && !(inside && t < T_NULL && t == to) {
            // As it is written: arguments that are left out need no test, and neither does `?`.
            self.fits_test(t, written, r, at);
        }
    }
    /// A pattern's type token, and whether it declares a variable.
    pub fn pat_info(&self, p: usize) -> (usize, bool) {
        if !self.is_pattern(p) {
            return (0, false);
        }
        let start = p + 1 - self.p.tree.size(p);
        let mut has = false;
        for x in start..=p {
            if self.kind(x) == TypePat && self.p.toks.kind(self.tok(x)) == IDENT {
                has = true;
            }
        }
        (self.tok(start), has)
    }
    /// Reports a test whether a `t` is a `to`, the type at `r`, that makes no sense.
    pub fn fits_test(&mut self, t: Ty, to: Ty, r: usize, at: Option<usize>) {
        if t == ERR || to == ERR {
            return;
        }
        let e = if t == T_VOID {
            E::StartOfType
        } else if at.is_some() && t < T_NULL {
            E::Preview
        } else if t < T_NULL || to < T_NULL {
            let ok = if t < T_NULL && to < T_NULL {
                t == to || numeric(t) && numeric(to)
            } else if t < T_NULL {
                self.subtype(boxed(t), to)
            } else {
                let up = self.end_of(t);
                let mut p = T_BYTE;
                while p <= T_BOOL && !(widens(p, to) && self.subtype(boxed(p), up)) {
                    p += 1;
                }
                p <= T_BOOL
            };
            if ok { E::Preview } else { E::Incompatible }
        } else if !self.castable(t, to) {
            E::Incompatible
        } else if !self.reifiable(to) && !self.safe(t, to) {
            E::UnsafeTest
        } else {
            return;
        };
        match at {
            _ if t >= T_NULL && to < T_NULL => _ = self.error(e, self.type_start(r)),
            Some(q) if t < T_NULL => _ = self.error_at(e, q),
            Some(q) => self.error_before(e, q),
            None => _ = self.error(e, self.type_start(r)),
        }
    }
    /// Is every object of type `t` one of type `to`, as far as that can be seen at run time?
    fn all_are(&mut self, t: Ty, to: Ty) -> bool {
        let (t, to) = (self.erased(t), self.erased(to));
        self.subtype(t, to)
    }
    /// The type of a record pattern `to` for a value of type `t`: it can leave out its type arguments.
    fn record_type(&mut self, to: Ty, t: Ty) -> Ty {
        if !self.is_raw(to) || t == ERR {
            return self.capture(to);
        }
        let class = self.base(to);
        self.kind_of(class, t)
    }
    /// The type of the objects of `class` that a `t` can be: with the arguments that follow from `t`, and with unknown
    /// ones in the place of the others.
    fn kind_of(&mut self, class: u32, t: Ty) -> Ty {
        let own = self.this_type(class);
        let n = self.args(own).len();
        if n == 0 {
            return self.classes[class as usize].ty;
        }
        let any = self.wild(ANY, T_OBJECT);
        let mut args = alloc::vec![any; n];
        let mut ends = alloc::vec![t];
        while let Some(t) = ends.pop() {
            match self.types[t as usize] {
                Kind::Mix(c) => {
                    let direct = self.classes[c as usize].direct.clone();
                    for i in 0..direct.len() {
                        ends.push(direct[i])
                    }
                }
                Kind::Var(v) => ends.push(self.g.vars[v as usize].upper),
                Kind::Of(c, _) if has_u32(&self.above[class as usize], c) => {
                    let t = self.capture(t);
                    let from = self.super_type(own, c);
                    self.match_args(own, from, t, &mut args);
                }
                _ => {}
            }
        }
        for i in 0..n {
            // A value for a wildcard is also within the bound of the parameter: `capture` puts both together.
            let (a, v) = (args[i], self.classes[class as usize].params[i]);
            let (low, bound) = (self.lowest(a), self.g.vars[v as usize].upper);
            if low != a && !self.subtype(a, bound) {
                let high = self.highest(a);
                if if low == T_NULL { self.castable(high, bound) } else { self.subtype(low, bound) } {
                    args[i] = self.wild(EXTENDS, high)
                }
            }
        }
        let t = self.generic(class, &args);
        self.capture(t)
    }

    /// Checks a constant or pattern of a `switch` over a `t` that is not a number or text, or is an enum.
    pub fn label(&mut self, l: usize, t: Ty, seen: &mut Vec<i32>) -> bool {
        let class = self.base(t);
        let own = matches!(self.types[t as usize], Kind::Class(c) if self.is_enum(c));
        if own {
            self.read(class)
        }
        if own && self.kind(l) == Name && self.p.tree.open_paren(l).is_none() {
            let name = self.word(self.tok(l));
            let mut f = self.field_of.get(name as usize).copied().unwrap_or(NONE);
            while f != NONE && (self.fields[f as usize].class != class || self.fields[f as usize].flags & CONSTANT == 0) {
                f = self.fields[f as usize].next
            }
            if f == NONE {
                if let crate::declare::Named::Class(c) = self.find_class(name) {
                    self.error_at(if c == class { E::EnumLabel } else { E::Incompatible }, l);
                } else {
                    let of = self.known(l);
                    if of != ERR {
                        let e = if self.assignable(of, t) { E::EnumLabel } else { E::Incompatible };
                        self.error_at(e, l);
                    }
                }
                return false;
            }
            self.sym[l] = f | FIELD;
            self.ty[l] = self.classes[class as usize].ty;
        } else {
            if !own
                && self.kind(l) == Name
                && self.lookup(l).is_none()
                && let crate::declare::Named::Class(c) = self.find_class(self.word(self.tok(l)))
            {
                let ct = self.classes[c as usize].ty;
                if t != ERR {
                    let fits = self.assignable(ct, t);
                    self.error_at(if fits { E::PatternExpected } else { E::Incompatible }, l);
                }
                return false;
            }
            let of = self.known_label(l);
            if of == ERR || t == ERR {
                return false;
            }
            let f = self.sym[l];
            let constant = matches!(self.kind(l), FieldGet | Name) && f < LENGTH && f & FIELD != 0 && self.fields[(f & !FIELD) as usize].flags & CONSTANT != 0;
            if !constant {
                let e = if own {
                    E::Incompatible
                } else if self.value(l).is_some() && self.assignable(boxed(of), t) {
                    E::LabelType
                } else {
                    E::Incompatible
                };
                self.error_at(e, l);
                return false;
            }
            let target = self.capture(t);
            if !self.subtype(of, target) {
                self.error_at(E::Incompatible, l);
                return false;
            }
        }
        let f = (self.sym[l] & !FIELD) as i32;
        let (mut lo, mut hi) = (0, seen.len());
        while lo < hi {
            let mid = lo + (hi - lo) / 2;
            if seen[mid] < f {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        if lo < seen.len() && seen[lo] == f {
            self.duplicate(l)
        } else {
            seen.insert(lo, f)
        }
        !own
    }
    /// What a constant label means, with `javac`'s error for a name whose first class does not exist.
    pub fn known_label(&mut self, l: usize) -> Ty {
        let before = self.p.errors.len();
        let t = self.known(l);
        if t == ERR && self.kind(l) == FieldGet && self.p.errors.len() > before {
            let mut root = l;
            while self.kind(root) == FieldGet {
                root -= 1;
            }
            if self.sym[root] == NONE && matches!(self.find_class(self.word(self.tok(root))), crate::declare::Named::None) {
                let dot = self.pos(self.tok(l) - 1);
                let mut earlier = false;
                for i in before..self.p.errors.len() {
                    if self.p.errors[i].1 < dot {
                        earlier = true;
                        break;
                    }
                }
                if earlier {
                    self.p.errors.truncate(before);
                    self.error_at_pos(E::DoesNotExist, dot);
                }
            }
        }
        t
    }
    /// Notes the reads and assignments of the guard `n`; variables from `own` on are declared inside it.
    pub fn guard_scan(&mut self, n: usize, own: usize) {
        let from = self.guard_errors.len();
        let mut x = n + 1;
        while x > n + 1 - self.p.tree.size(n) {
            x -= 1;
            let k = self.kind(x);
            let t = match k {
                Lambda | Body => {
                    x -= self.p.tree.size(x) - 1;
                    continue;
                }
                Name => {
                    self.guard_reads(x, own);
                    continue;
                }
                Assign | AssignOp => self.p.tree.before(x - 1),
                PreInc | PostInc => x - 1,
                _ => continue,
            };
            if k != Assign {
                self.guard_reads(t, own)
            }
            let s = self.sym[t];
            if matches!(self.kind(t), Name | NameLv | FieldGet) && (s == NONE || s & FIELD != 0 || (s as usize) < own) {
                self.guard_errors.push(t)
            }
        }
        self.guard_errors[from..].reverse()
    }
    fn guard_reads(&mut self, n: usize, own: usize) {
        let s = self.sym[n];
        if matches!(self.kind(n), Name | NameLv) && s & FIELD == 0 && (s as usize) < own {
            self.locals[s as usize].flags |= HELD;
            self.held.push(n);
        }
    }
    /// Reports the cases that never run, because one before them has all of their values.
    pub fn dominated(&mut self, labels: &[(usize, bool)]) {
        let (mut default, mut all) = (false, false);
        for i in 0..labels.len() {
            let (l, when) = labels[i];
            let k = self.kind(l);
            let own = self.is_pattern(l) || k == LitNull;
            if k == CaseDefault {
                default = true;
                // `case null, default` has every value, `default` only those of the constants.
                all |= i > 0 && self.kind(labels[i - 1].0) == LitNull && self.p.toks.kind(self.tok(l) - 1) == COMMA
            } else {
                let mut earlier = false;
                if !all && !(default && own && (k == LitNull || when || self.marks[l] & TOTAL == 0)) {
                    for j in 0..i {
                        let (b, guarded) = labels[j];
                        if !guarded && self.is_pattern(b) && self.dominates(b, l) {
                            earlier = true;
                            break;
                        }
                    }
                }
                if all || default && own && (k == LitNull || when || self.marks[l] & TOTAL == 0) || earlier {
                    self.error(E::Dominated, self.tok(l + 1 - self.p.tree.size(l)));
                }
            }
        }
    }
    /// Has the pattern `a` all values of the pattern or constant `b`?
    fn dominates(&mut self, a: usize, b: usize) -> bool {
        let (t, to) = (boxed(self.ty[b]), self.ty[a]);
        match self.kind(a) {
            AnyPat => true,
            _ if t == ERR || to == ERR => false,
            TypePat => self.ty[b] == to || t > T_NULL && to > T_NULL && self.all_are(t, to),
            _ if self.kind(b) != RecPat || self.base(t) != self.base(to) => false,
            _ => {
                let (a, b) = (self.pattern_parts(a).1, self.pattern_parts(b).1);
                let count = a.len().min(b.len());
                for i in 0..count {
                    if !self.dominates(a[i], b[i]) {
                        return false;
                    }
                }
                true
            }
        }
    }

    // ---- is there a case for every value? ----

    /// Is there one in the `switch` `n`? A constant counts only for an enum.
    pub fn exhausts(&mut self, n: usize) -> bool {
        let mut all = Vec::new();
        self.p.tree.children(n, &mut all);
        let object = all[0];
        let mut rows = Vec::new();
        for ci in 2..all.len() {
            let c = all[ci];
            let mut parts = Vec::new();
            self.p.tree.children(c, &mut parts);
            let mut labels = Vec::new();
            for i in 0..parts.len() {
                if self.kind(parts[i]) == CaseMark {
                    break;
                }
                labels.push(parts[i]);
            }
            // A guard that is always true is none.
            if !labels.is_empty() {
                let g = labels[labels.len() - 1];
                if self.kind(g) == Guard && self.value(g - 1).is_none() {
                    continue;
                }
            }
            for i in 0..labels.len() {
                let l = labels[i];
                if self.is_pattern(l) || self.sym[l] != NONE && matches!(self.kind(l), Name | FieldGet) {
                    rows.push(alloc::vec![l])
                }
            }
        }
        let mut work = 0;
        let all = self.covers(rows, alloc::vec![self.ty[object]], ERR, &mut work);
        if work > WORK {
            self.todo("a switch that is this complex", n);
        }
        all
    }
    /// The class that a pattern or constant is about.
    fn about(&self, p: usize) -> u32 {
        match self.kind(p) {
            TypePat | RecPat => self.base(self.ty[p]),
            Name | FieldGet => self.fields[(self.sym[p] & !FIELD) as usize].class,
            _ => NONE,
        }
    }
    /// Do these rows of patterns fit every row of values of these types? The last pattern and type of each row come
    /// first. If the last type is one of a `mix`, the values are of all its types. `NOWHERE` stands for a pattern that fits everything.
    fn covers(&mut self, rows: Vec<Vec<usize>>, mut types: Vec<Ty>, mix: Ty, work: &mut u32) -> bool {
        *work += rows.len() as u32 + 1;
        if *work > WORK || rows.is_empty() {
            return *work > WORK;
        }
        let Some(t) = types.pop() else { return true };
        let end = self.end_of(t);
        let fits = |c: &mut Self, p: usize, t: Ty| {
            p == NOWHERE
                || match c.kind(p) {
                    AnyPat => true,
                    TypePat => t == c.ty[p] || t > T_NULL && c.ty[p] > T_NULL && c.all_are(t, c.ty[p]),
                    _ => false,
                }
        };
        // The rows whose pattern fits everything here, without it.
        let whole = |c: &mut Self, rows: &[Vec<usize>], t: Ty| {
            let mut left = Vec::new();
            for i in 0..rows.len() {
                let r = &rows[i];
                let (p, rest) = (r[r.len() - 1], &r[..r.len() - 1]);
                if fits(c, p, t) {
                    left.push(rest.to_vec())
                }
            }
            left
        };
        let left = whole(self, &rows, end);
        if left.len() == rows.len() || t < T_NULL {
            return self.covers(left, types, ERR, work);
        }
        if let Kind::Mix(c) = self.types[end as usize] {
            // One of the types is enough.
            let direct = self.classes[c as usize].direct.clone();
            for i in 0..direct.len() {
                let p = direct[i];
                let mut types = types.clone();
                types.push(p);
                if self.covers(rows.clone(), types, end, work) {
                    return true;
                }
            }
            return false;
        }
        let class = self.base(end);
        if class == NONE {
            return self.covers(left, types, ERR, work);
        }
        let last = |r: &Vec<usize>| r[r.len() - 1];
        let mut has_record = false;
        if self.is_record(class) {
            for i in 0..rows.len() {
                let r = &rows[i];
                let p = last(r);
                if p != NOWHERE && self.kind(p) == RecPat && self.about(p) == class {
                    has_record = true;
                    break;
                }
            }
        }
        if has_record {
            let on = self.capture(end);
            let fields = self.components(class);
            let mut i = fields.len();
            while i > 0 {
                i -= 1;
                types.push(self.seen(self.fields[fields[i] as usize].ty, class, on))
            }
            let mut inner = Vec::new();
            for ri in 0..rows.len() {
                let mut r = rows[ri].clone();
                let p = last(&r);
                r.pop();
                if fits(self, p, end) {
                    for _ in 0..fields.len() {
                        r.push(NOWHERE)
                    }
                } else if self.kind(p) == RecPat && self.about(p) == class {
                    let parts = self.pattern_parts(p).1;
                    let mut i = parts.len();
                    while i > 0 {
                        i -= 1;
                        r.push(parts[i])
                    }
                    if parts.len() != fields.len() {
                        return true;
                    }
                } else {
                    continue;
                }
                inner.push(r)
            }
            return self.covers(inner, types, ERR, work);
        }
        if self.is_enum(class) {
            let (from, to) = self.range(class);
            let mut constants = Vec::new();
            for i in from..to {
                if let Member::Field(f) = self.members[i] {
                    if self.fields[f as usize].flags & CONSTANT != 0 {
                        constants.push(f)
                    }
                }
            }
            for ci in 0..constants.len() {
                let f = constants[ci];
                let mut left = Vec::new();
                for ri in 0..rows.len() {
                    let r = &rows[ri];
                    let p = last(r);
                    let own = fits(self, p, end) || matches!(self.kind(p), Name | FieldGet) && self.sym[p] == f | FIELD;
                    if own {
                        left.push(r[..r.len() - 1].to_vec())
                    }
                }
                if !self.covers(left, types.clone(), ERR, work) {
                    return false;
                }
            }
            return true;
        }
        // `javac` only looks into a sealed type if a pattern is about something below it.
        let inside = |c: &Self, p: usize| {
            let about = if p == NOWHERE { NONE } else { c.about(p) };
            about != NONE && has_u32(&c.above[about as usize], class)
        };
        if self.classes[class as usize].sort & IS_SEALED != 0 && self.has(class, ABS) {
            let mut any_inside = false;
            for i in 0..rows.len() {
                if inside(self, last(&rows[i])) {
                    any_inside = true;
                    break;
                }
            }
            if any_inside {
                let permits = self.classes[class as usize].permits.clone();
                for pi in 0..permits.len() {
                    let s = permits[pi];
                    let below = self.kind_of(s, end);
                    if !self.castable(if mix == ERR { end } else { mix }, below) || !self.within_bounds(below) {
                        continue;
                    }
                    let mut left = Vec::new();
                    for ri in 0..rows.len() {
                        let r = &rows[ri];
                        let p = last(r);
                        let about = if p == NOWHERE { NONE } else { self.about(p) };
                        let near = |c: &Self, k: u32| has_u32(&c.above[s as usize], k) || has_u32(&c.above[k as usize], s) || !c.has(s, FIN);
                        if fits(self, p, below) || about != NONE && near(self, about) {
                            left.push(r.clone())
                        }
                    }
                    let mut types = types.clone();
                    types.push(below);
                    if !self.covers(left, types, ERR, work) {
                        return false;
                    }
                }
                return true;
            }
        }
        self.covers(left, types, ERR, work)
    }
    /// Can the arguments of this type stand for the type parameters?
    fn within_bounds(&mut self, t: Ty) -> bool {
        let class = self.base(t);
        let args = self.args(t).to_vec();
        for i in 0..args.len() {
            let a = args[i];
            let v = self.classes[class as usize].params[i];
            let upper = self.seen(self.g.vars[v as usize].upper, class, t);
            if upper == T_OBJECT {
                continue;
            }
            let lo = self.lowest(a);
            let fits = if let Kind::Var(av) = self.types[a as usize]
                && lo != a
            {
                if lo != T_NULL {
                    self.subtype(lo, upper)
                } else {
                    let hi = self.g.vars[av as usize].upper;
                    let (bc, bu) = (self.base(hi), self.base(upper));
                    let iface = bc != NONE && self.has(bc, FACE) || bu != NONE && self.has(bu, FACE);
                    if iface { self.castable(hi, upper) } else { !self.apart_above(hi, upper) }
                }
            } else {
                self.subtype(a, upper)
            };
            if !fits {
                return false;
            }
        }
        true
    }
}
