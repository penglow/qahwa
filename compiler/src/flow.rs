//! What can be reached, and which variables have a value. Two walks over every body of a class, as in
//! `javac`: all errors of the first come before those of the second.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::literal::Value;
use crate::parse::place;
use crate::patterns::{HAS_ALL, NEEDS_ALL};
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

pub fn class(c: &mut Checker, class: u32) {
    alive(c, class);
    let mut all = assigned(c, class);
    crate::thrown::class(c, class);
    // At last, the variables that a class uses inside a method, and resources.
    let changed = |c: &Checker, n: usize| c.sym[n] != NONE && c.var(c.sym[n]).flags & CHANGED != 0;
    let held = core::mem::take(&mut c.held);
    for i in 0..held.len() {
        let n = held[i];
        if changed(c, n) {
            all.push((n, true))
        }
    }
    let closed = core::mem::take(&mut c.closed);
    for i in 0..closed.len() {
        let n = closed[i];
        let s = c.sym[n];
        if s != NONE && c.var(s).flags & FIN == 0 && (s & FIELD != 0 || changed(c, n)) {
            all.push((n, false))
        }
    }
    // In order. The library's `sort` would add 3 KB to the compiler.
    let mut i = 1;
    while i < all.len() {
        let x = all[i];
        let mut j = i;
        while j > 0 && all[j - 1] > x {
            all[j] = all[j - 1];
            j -= 1;
        }
        all[j] = x;
        i += 1;
    }
    for i in 0..all.len() {
        let (n, held) = all[i];
        c.error_at(if held { E::NotFinal } else { E::ResourceNotFinal }, n);
    }
    let guard_errors = core::mem::take(&mut c.guard_errors);
    for i in 0..guard_errors.len() {
        c.error_at(E::CannotAssignGuard, guard_errors[i]);
    }
}
/// Can the code after this block run? The block may be one that is not checked yet.
pub fn completes(c: &mut Checker, block: usize) -> bool {
    let errors = c.p.errors.len();
    let mut a = Alive {
        c,
        alive: Life::Yes,
        targets: Vec::new(),
    };
    a.stat(block);
    let alive = a.alive;
    c.p.errors.truncate(errors);
    alive != Life::No
}
/// Does a `break` in `body` leave the statement `n`?
pub fn leaves(c: &mut Checker, n: usize, body: usize) -> bool {
    let errors = c.p.errors.len();
    let mut a = Alive {
        c,
        alive: Life::Yes,
        targets: alloc::vec![(n, false, false)],
    };
    a.stat(body);
    let left = a.targets[0].1;
    c.p.errors.truncate(errors);
    left
}
fn members(c: &Checker, class: u32) -> Vec<Member> {
    let (from, to) = c.classes[class as usize].members;
    c.members[from..to].to_vec()
}
/// Classes inside come first here, and last in `assigned`.
fn alive(c: &mut Checker, class: u32) {
    let members = members(c, class);
    for i in 0..members.len() {
        if let Member::Class(inner) = members[i] {
            alive(c, inner)
        }
    }
    let mut a = Alive {
        c,
        alive: Life::Yes,
        targets: Vec::new(),
    };
    // Static initializers, then the others, then methods.
    for stat in [true, false] {
        for i in 0..members.len() {
            a.initializer(members[i], stat)
        }
    }
    for i in 0..members.len() {
        a.method(members[i])
    }
}
/// Returns where a class gives a variable of the method around it a value.
fn assigned(c: &mut Checker, class: u32) -> Vec<(usize, bool)> {
    let mut a = Assigned {
        c,
        state: Vec::new(),
        targets: Vec::new(),
        again: false,
        first: Vec::new(),
        fields: 0,
        exits: Vec::new(),
        outside: Vec::new(),
        base: 0,
        width: 0,
        sees: true,
        written: Vec::new(),
        lambda: 0,
        tried: Vec::new(),
    };
    a.class(class);
    let mut out = Vec::with_capacity(a.written.len());
    for i in 0..a.written.len() {
        out.push((a.written[i], true))
    }
    out
}

/// Reports the labels of the `switch` `n` with variables of patterns that other code or labels run into.
pub fn falls(c: &mut Checker, n: usize) {
    // The statements before the labels, if they can run into them.
    let mut before: Option<Vec<usize>> = None;
    // These come after the errors inside one `case`.
    let mut late = Vec::new();
    let cases = children(c, n);
    for ci in 2..cases.len() {
        let case = cases[ci];
        let mut parts = children(c, case);
        let mark = find_kind(c, &parts, CaseMark);
        let body = parts.split_off(mark);
        let mut kept = 0;
        for i in 0..parts.len() {
            let l = parts[i];
            if c.kind(l) != Guard {
                parts[kept] = l;
                kept += 1;
            }
        }
        parts.truncate(kept);
        let mut i = 0;
        while i < parts.len() {
            // One `case`: its labels have commas between them.
            let from = i;
            let mut first = None;
            loop {
                let (at, has) = c.pat_info(parts[i]);
                if has && first.is_none() {
                    first = Some(at)
                }
                i += 1;
                if i == parts.len() || c.p.toks.kind(c.p.tree.tok(parts[i] + 1 - c.p.tree.size(parts[i])) - 1) != COMMA {
                    break;
                }
            }
            let one = &parts[from..i];
            let k = c.kind(one[0]);
            let bad = if c.is_pattern(one[0]) {
                if first.is_some() {
                    one.get(1).copied()
                } else {
                    let mut bad = None;
                    for j in 0..one.len() {
                        if !c.is_pattern(one[j]) {
                            bad = Some(one[j]);
                            break;
                        }
                    }
                    bad
                }
            } else if k == LitNull {
                if one.len() > 1 && c.kind(one[1]) != CaseDefault { Some(one[1]) } else { None }
            } else {
                let mut bad = None;
                for j in 1..one.len() {
                    let l = one[j];
                    if c.is_pattern(l) || c.kind(l) == LitNull {
                        bad = Some(l);
                        break;
                    }
                }
                bad
            };
            if let Some(l) = bad {
                let at = if c.is_pattern(l) { c.pat_info(l).0 } else { place(&c.p.tree, l) };
                c.error(
                    if c.is_pattern(one[0]) && first.is_some() {
                        E::FlowFromPattern
                    } else {
                        E::InvalidCaseCombination
                    },
                    at,
                );
            }
            let Some(at) = first else { continue };
            if from == 0 && before.as_ref().is_some_and(|b| runs_on(c, n, b)) {
                late.push((E::FlowToPattern, at));
            }
            if i < parts.len() {
                late.push((E::FlowFromPattern, at));
            } else if from > 0 {
                late.push((E::FlowToPattern, at));
            }
        }
        before = (c.kind(case) != CaseArrow).then_some(body)
    }
    for i in 0..late.len() {
        let (e, at) = late[i];
        _ = c.error(e, at)
    }
}
/// Can the code after these statements of the `switch` `n` run?
fn runs_on(c: &mut Checker, n: usize, body: &[usize]) -> bool {
    let errors = c.p.errors.len();
    let mut a = Alive {
        c,
        alive: Life::Yes,
        targets: alloc::vec![(n, false, false)],
    };
    a.stats(&body[1..]);
    let alive = a.alive;
    c.p.errors.truncate(errors);
    alive != Life::No
}
fn is_static(c: &Checker, f: u32) -> bool {
    c.fields[f as usize].flags & STAT != 0
}
/// A constant condition.
fn known(c: &Checker, n: usize) -> Option<bool> {
    match c.value(n) {
        Some(Value::Int(v)) => Some(v != 0),
        // In a block that is not checked yet.
        _ if c.kind(n) == LitTrue => Some(true),
        _ => None,
    }
}
/// The closing brace that belongs to an opening one.
fn closing(c: &Checker, open: usize) -> usize {
    c.p.toks.val(open) as usize
}
fn children(c: &Checker, n: usize) -> Vec<usize> {
    let mut v = Vec::new();
    c.p.tree.children(n, &mut v);
    v
}
fn find_kind(c: &Checker, nodes: &[usize], kind: u8) -> usize {
    for i in 0..nodes.len() {
        if c.kind(nodes[i]) == kind {
            return i;
        }
    }
    0
}

/// `Told`: an error was already reported here, so say nothing more.
#[derive(Clone, Copy, PartialEq)]
enum Life {
    No,
    Yes,
    Told,
}
impl Life {
    fn or(self, o: Life) -> Life {
        match (self, o) {
            (Life::Yes, _) | (_, Life::Yes) => Life::Yes,
            (Life::No, _) => o,
            _ => self,
        }
    }
    fn when(b: bool) -> Life {
        if b { Life::Yes } else { Life::No }
    }
}
struct Alive<'c, 'p, 'a> {
    c: &'c mut Checker<'p, 'a>,
    alive: Life,
    /// The statement, and whether a `break` or `yield`, or a `continue`, leads to it.
    targets: Vec<(usize, bool, bool)>,
}
impl Alive<'_, '_, '_> {
    fn initializer(&mut self, m: Member, stat: bool) {
        self.alive = Life::Yes;
        match m {
            Member::Init(n, s) if s == stat => {
                self.stat(n - 1);
                if self.alive == Life::No {
                    self.c.error(E::InitializerCompletes, self.c.tok(n));
                }
            }
            Member::Field(f) if is_static(self.c, f) == stat && self.c.fields[f as usize].flags & HAS_INIT != 0 => self.expr(self.c.fields[f as usize].node - 1),
            _ => {}
        }
    }
    fn method(&mut self, m: Member) {
        let Member::Method(m) = m else { return };
        let x = &self.c.methods[m as usize];
        let ret = x.ret;
        let Some(body) = x.body else { return };
        self.alive = Life::Yes;
        self.stat(body);
        if self.alive == Life::Yes && ret != T_VOID {
            let end = closing(self.c, self.c.tok(body));
            self.c.error(E::MissingReturn, end);
        }
    }
    fn stats(&mut self, nodes: &[usize]) {
        for i in 0..nodes.len() {
            self.stat(nodes[i])
        }
    }
    fn stat(&mut self, n: usize) {
        let k = self.c.kind(n);
        if k == BlockMark {
            return;
        }
        // What the compiler adds to a short constructor of a record is no error, but does not run either.
        if self.alive == Life::No && !(k == ExprStmt && self.c.kind(n - 1) == Assign && self.c.p.toks.kind(self.c.tok(n - 1)) == IDENT) {
            let at = match k {
                LocalVar => {
                    let kids = children(self.c, n);
                    let mut at = n;
                    for i in 0..kids.len() {
                        if self.c.kind(kids[i]) == VarDecl {
                            at = kids[i];
                            break;
                        }
                    }
                    at
                }
                _ => n,
            };
            let tok = if k == LocalClass { self.c.tok(n - 1) - 1 } else { self.c.tok(at) };
            self.c.error(E::Unreachable, tok);
            if k != Empty {
                self.alive = Life::Told
            }
        }
        match k {
            Block => {
                let kids = children(self.c, n);
                self.stats(&kids)
            }
            LocalClass if self.c.sym[n - 1] != NONE => alive(self.c, self.c.sym[n - 1]),
            LocalClass => {}
            If => {
                // Each `else if` adds the outcome of the statement before it.
                let mut n = n;
                let mut before = Life::No;
                loop {
                    let kids = children(self.c, n);
                    self.expr(kids[0]);
                    self.stat(kids[2]);
                    let Some(&other) = kids.get(4) else {
                        self.alive = Life::Yes;
                        break;
                    };
                    before = before.or(self.alive);
                    self.alive = Life::Yes;
                    if self.c.kind(other) != If {
                        self.stat(other);
                        break;
                    }
                    n = other;
                }
                self.alive = self.alive.or(before);
            }
            ForEach => {
                self.expr(self.c.each_values(n));
                self.targets.push((n, false, false));
                self.stat(n - 1);
                self.targets.pop();
                self.alive = Life::Yes;
            }
            While | Do | For => self.repeat(n, k),
            Label => {
                self.targets.push((n, false, false));
                self.stat(n - 1);
                self.arrive();
            }
            Switch => self.switch(n),
            Try => self.tries(n),
            Break | Continue => {
                self.reach(self.target_of(n), k == Continue);
                self.alive = Life::No;
            }
            Yield => {
                self.expr(n - 1);
                self.reach(self.target_of(n), false);
                self.alive = Life::No;
            }
            Return | Throw => {
                self.expr(n - 1);
                self.alive = Life::No;
            }
            ReturnVoid => self.alive = Life::No,
            Sync => {
                let b = n - 1;
                self.expr(self.c.p.tree.before(b));
                self.stat(b);
            }
            _ => self.expr(n),
        }
    }
    /// The statement that a jump leaves or repeats, also in code that is not checked yet.
    fn target_of(&self, n: usize) -> usize {
        let c = &self.c;
        if c.sym[n] != NONE {
            return c.sym[n] as usize;
        }
        let k = c.kind(n);
        let label = if k != Yield && c.p.toks.kind(c.tok(n) + 1) == IDENT {
            c.word(c.tok(n) + 1)
        } else {
            NONE
        };
        let fits = |t: usize| match c.kind(t) {
            Label => label != NONE && c.word(c.tok(t)) == label,
            SwitchExpr => k == Yield,
            Switch => k == Break && label == NONE,
            _ => k != Yield && label == NONE,
        };
        let mut found = NOWHERE;
        let mut i = self.targets.len();
        while i > 0 {
            i -= 1;
            let t = self.targets[i].0;
            if fits(t) {
                found = t;
                break;
            }
        }
        if k == Continue && label != NONE { found.wrapping_sub(1) } else { found }
    }
    fn reach(&mut self, target: usize, again: bool) {
        let mut i = self.targets.len();
        while i > 0 {
            i -= 1;
            if self.targets[i].0 == target {
                if again {
                    self.targets[i].2 = true
                } else {
                    self.targets[i].1 = true
                }
                break;
            }
        }
    }
    /// The end of the innermost target: a `break` to it makes the code after it reachable.
    fn arrive(&mut self) {
        if let Some((_, true, _)) = self.targets.pop() {
            self.alive = Life::Yes
        }
    }
    fn again(&mut self) {
        if let Some((_, _, true)) = self.targets.last() {
            self.alive = Life::Yes
        }
    }
    fn repeat(&mut self, n: usize, k: u8) {
        let kids = children(self.c, n);
        let mark = find_kind(self.c, &kids, LoopMark);
        self.stats(&kids[..mark]);
        let (a, b) = (kids[mark + 1], kids[mark + 3]);
        self.targets.push((n, false, false));
        if k == Do {
            self.stat(a);
            self.again();
            self.expr(b);
            if known(self.c, b) == Some(true) {
                self.alive = Life::No
            }
        } else {
            let cond = if self.c.kind(a) == ForNone { Some(true) } else { known(self.c, a) };
            self.expr(a);
            self.alive = Life::when(cond != Some(false));
            self.stat(n - 1);
            self.again();
            if k == For {
                self.expr(b)
            }
            self.alive = Life::when(cond != Some(true));
        }
        self.arrive();
    }
    fn switch(&mut self, n: usize) {
        let statement = self.c.kind(n) == Switch;
        let before = self.alive;
        let kids = children(self.c, n);
        self.expr(kids[0]);
        self.targets.push((n, false, false));
        for ci in 2..kids.len() {
            let i = ci - 2;
            let c = kids[ci];
            self.alive = Life::Yes;
            let parts = children(self.c, c);
            let mark = find_kind(self.c, &parts, CaseMark);
            let arrow = self.c.kind(c) == CaseArrow;
            let body = &parts[mark + 1..];
            self.stats(body);
            if statement {
                if arrow && self.alive != Life::No {
                    self.reach(n, false);
                    self.alive = Life::No;
                }
            } else if arrow && self.c.kind(c - 1) == ExprStmt {
                self.reach(n, false)
            } else if self.alive == Life::Yes {
                if arrow {
                    let end = closing(self.c, self.c.tok(c - 1));
                    self.c.error(E::RuleCompletes, end);
                } else if i + 3 == kids.len() {
                    let end = closing(self.c, self.c.tok(kids[1]));
                    self.c.error(E::SwitchCompletes, end);
                }
            }
        }
        let needs = !statement || self.c.marks[n] & NEEDS_ALL != 0;
        if needs && !self.c.complete(n) {
            if self.c.exhausts(n) {
                self.c.marks[n] |= HAS_ALL
            } else {
                self.c.error(if statement { E::NotExhaustiveStatement } else { E::NotExhaustive }, self.c.tok(n));
            }
        }
        if !statement {
            self.alive = before
        } else if !self.c.complete(n) {
            self.alive = Life::Yes
        }
        self.arrive();
    }
    fn tries(&mut self, n: usize) {
        let kids = children(self.c, n);
        let before = self.targets.clone();
        let mut end = Life::No;
        for i in 0..kids.len() {
            let k = kids[i];
            match self.c.kind(k) {
                Resource => self.expr(k),
                Finally => {}
                _ => {
                    if self.c.kind(k) == Catch {
                        self.alive = Life::Yes
                    }
                    self.stat(if self.c.kind(k) == Catch { k - 1 } else { k });
                    end = end.or(self.alive)
                }
            }
        }
        if self.c.kind(n - 1) == Finally {
            let jumps = core::mem::replace(&mut self.targets, before);
            self.alive = Life::Yes;
            self.stat(n - 2);
            if self.alive == Life::No {
                // Then nothing that was on its way before gets there.
                self.c.sym[n] = 0;
                return;
            }
            let count = self.targets.len().min(jumps.len());
            for i in 0..count {
                let j = jumps[i];
                let t = &mut self.targets[i];
                (t.1, t.2) = (t.1 | j.1, t.2 | j.2)
            }
        }
        self.alive = end
    }
    fn lambda(&mut self, n: usize) {
        let around = (self.alive, core::mem::take(&mut self.targets));
        self.alive = Life::Yes;
        if self.c.kind(n - 1) == Block {
            self.stat(n - 1)
        } else {
            self.expr(n - 1)
        }
        (self.alive, self.targets) = around
    }
    /// Only switch expressions, lambdas and classes hold statements; everything else in an expression is passed over.
    fn expr(&mut self, n: usize) {
        let first = n + 1 - self.c.p.tree.size(n);
        let mut found = Vec::new();
        let mut i = n + 1;
        while i > first {
            i -= 1;
            if matches!(self.c.kind(i), SwitchExpr | Body | Lambda) {
                found.push(i);
                i = i + 1 - self.c.p.tree.size(i);
            }
        }
        let mut i = found.len();
        while i > 0 {
            i -= 1;
            let s = found[i];
            match self.c.kind(s) {
                Lambda => self.lambda(s),
                Body if self.c.sym[s] == NONE => {}
                Body => alive(self.c, self.c.sym[s]),
                _ => self.switch(s),
            }
        }
    }
}

/// Two bits per variable: it certainly has a value; it certainly has none yet (kept for final variables
/// only). Code that cannot run has all bits set, so that it never spoils a meeting of paths.
type State = Vec<[u64; 2]>;
fn meet(a: &mut State, b: &State) {
    let count = a.len().min(b.len());
    for i in 0..count {
        let y = b[i];
        let x = &mut a[i];
        x[0] &= y[0];
        x[1] &= y[1];
    }
}
fn from_start(a: &mut State, start: &State) {
    let count = a.len().min(start.len());
    for i in 0..count {
        let y = start[i];
        let x = &mut a[i];
        *x = [y[0], x[1] & y[1]];
    }
}
fn with_second(a: &State, second: &[u64]) -> State {
    let count = a.len().min(second.len());
    let mut out = Vec::with_capacity(count);
    for i in 0..count {
        out.push([a[i][0], second[i]]);
    }
    out
}
fn second_bits(a: &State) -> Vec<u64> {
    let mut out = Vec::with_capacity(a.len());
    for i in 0..a.len() {
        out.push(a[i][1]);
    }
    out
}
struct Target {
    node: usize,
    end: State,
    again: State,
    /// For a switch expression that gives a `boolean`: the states when it is true, and when false.
    when: Option<(State, State)>,
}
struct Assigned<'c, 'p, 'a> {
    c: &'c mut Checker<'p, 'a>,
    state: State,
    targets: Vec<Target>,
    /// In the second look at a loop, where an assignment meets the one of the round before.
    again: bool,
    /// In a constructor: the field initializers and blocks that run at the end of `super(...)`.
    first: Vec<usize>,
    /// How many fields have a place in this constructor.
    fields: usize,
    /// In a constructor: the state at every `return`, and where it is.
    exits: Vec<(State, usize)>,
    /// For a class in a method: the state in front of it, and how many variables that has.
    outside: State,
    base: u32,
    /// Can the code run before the constructor around it is done? Then it must not read a final field too early.
    sees: bool,
    /// How many variables have a place now.
    width: u32,
    /// Where a class gives a variable of the method around it a value.
    written: Vec<usize>,
    /// The innermost lambda around the code, or 0.
    lambda: usize,
    /// The second bits as they are at the worst place since the innermost `try`: a `catch` can start anywhere.
    tried: Vec<u64>,
}
impl Assigned<'_, '_, '_> {
    fn class(&mut self, class: u32) {
        let members = members(self.c, class);
        self.statics(&members);
        // A constructor that is not written down is the last member, but it goes first.
        let mut last = members.len();
        let mut i = members.len();
        while i > 0 {
            i -= 1;
            if let Member::Method(m) = members[i]
                && self.c.methods[m as usize].body.is_none()
                && self.c.methods[m as usize].name == self.c.words.init
            {
                last = i;
                break;
            }
        }
        let first = members.len() - last;
        for i in 0..members.len() {
            let idx = if i < first { last + i } else { i - first };
            self.method(members[idx], &members)
        }
        for i in 0..members.len() {
            if let Member::Class(inner) = members[i] {
                self.class(inner)
            }
        }
    }
    /// A class in the code that is being read. Its code sees the variables as they are in front of it.
    fn nested(&mut self, class: u32) {
        let state = self.state.clone();
        let outside = core::mem::replace(&mut self.outside, state.clone());
        let around = (self.base, self.width, self.fields, self.again, self.sees, core::mem::take(&mut self.lambda));
        self.sees &= self.c.classes[class as usize].name == self.c.words.empty;
        let tried = core::mem::take(&mut self.tried);
        let (first, exits, targets) = (core::mem::take(&mut self.first), core::mem::take(&mut self.exits), core::mem::take(&mut self.targets));
        (self.base, self.again) = (self.width, false);
        self.class(class);
        (self.base, self.width, self.fields, self.again, self.sees, self.lambda) = around;
        (self.first, self.exits, self.targets) = (first, exits, targets);
        (self.outside, self.state, self.tried) = (outside, state, tried);
    }
    /// Gives every variable declared below `n` a place, and starts with an empty state.
    fn places(&mut self, n: usize, mut next: u32) -> u32 {
        let code = self.c.code_in(n);
        for ci in 0..code.len() {
            let i = code[ci];
            if matches!(self.c.kind(i), VarDecl | Param | VarParam | TypePat) && self.c.sym[i] != NONE {
                self.c.locals[self.c.sym[i] as usize].slot = next;
                next += 1;
            }
        }
        next
    }
    /// The final fields without an initializer. Each gets a place.
    fn blank(&mut self, members: &[Member], stat: bool) -> Vec<u32> {
        let mut blank = Vec::new();
        for i in 0..members.len() {
            if let Member::Field(f) = members[i]
                && self.c.fields[f as usize].flags & (FIN | HAS_INIT | STAT) == FIN | if stat { STAT } else { 0 }
            {
                self.c.fields[f as usize].slot = self.base + blank.len() as u32;
                blank.push(f)
            }
        }
        blank
    }
    /// The initializers and blocks in order.
    fn initializers(&self, members: &[Member], stat: bool) -> Vec<usize> {
        let mut out = Vec::new();
        for i in 0..members.len() {
            match members[i] {
                Member::Init(n, s) if s == stat => out.push(n - 1),
                Member::Field(f) if is_static(self.c, f) == stat && self.c.fields[f as usize].flags & HAS_INIT != 0 => out.push(self.c.fields[f as usize].node - 1),
                _ => {}
            }
        }
        out
    }
    fn run(&mut self, nodes: &[usize]) {
        for i in 0..nodes.len() {
            let n = nodes[i];
            if self.c.kind(n) == Block { self.stat(n) } else { self.expr(n) }
        }
    }
    /// An empty state in which the fields, whose places come first, have no value yet.
    fn start(&mut self, fields: usize, width: u32) {
        self.width = width;
        self.state = self.outside.clone();
        self.state.resize(width as usize / 64 + 1, [0; 2]);
        for i in self.base as usize..self.state.len() * 64 {
            let bit = 1 << (i % 64);
            let w = &mut self.state[i / 64];
            w[0] &= !bit;
            if i < self.base as usize + fields { w[1] |= bit } else { w[1] &= !bit }
        }
    }
    fn statics(&mut self, members: &[Member]) {
        let blank = self.blank(members, true);
        let nodes = self.initializers(members, true);
        let first = self.base + blank.len() as u32;
        let mut width = first;
        for i in 0..nodes.len() {
            width = width.max(self.places(nodes[i], first));
        }
        self.start(blank.len(), width);
        self.run(&nodes);
        for i in 0..blank.len() {
            let f = blank[i];
            let v = &mut self.c.fields[f as usize];
            let (tok, slot) = (v.tok, v.slot);
            v.slot = NONE;
            self.read(slot, tok, E::Unassigned);
        }
    }
    fn method(&mut self, m: Member, members: &[Member]) {
        let Member::Method(m) = m else { return };
        let x = &self.c.methods[m as usize];
        let (node, count, body, call) = (x.node, x.params.1 - x.params.0, x.body, x.call);
        let ctor = x.name == self.c.words.init;
        if body.is_none() && !ctor {
            return;
        }
        let sees = self.sees;
        self.sees &= ctor;
        let blank = if ctor { self.blank(members, false) } else { Vec::new() };
        let fields = blank.len();
        self.first = if ctor { self.initializers(members, false) } else { Vec::new() };
        let first = self.base as usize + fields;
        let mut width = (first + count) as u32;
        if body.is_some() {
            width = self.places(node, first as u32)
        }
        for i in 0..self.first.len() {
            width = width.max(self.places(self.first[i], width));
        }
        self.start(fields, width);
        self.fields = fields;
        // The parameters come after the fields.
        for i in first..first + count {
            self.state[i / 64][0] |= 1 << (i % 64)
        }
        self.exits.clear();
        if ctor && call.is_none() {
            self.object();
        }
        if let Some(b) = body {
            self.stat(b)
        }
        for i in 0..blank.len() {
            let f = blank[i];
            let v = &self.c.fields[f as usize];
            let (tok, slot) = (v.tok, v.slot);
            match body {
                Some(b) => self.read(slot, closing(self.c, self.c.tok(b)), E::Unassigned),
                None => self.read(slot, tok, E::UnassignedDefault),
            }
        }
        let mut exits = core::mem::take(&mut self.exits);
        for i in 0..exits.len() {
            let (state, tok) = (core::mem::take(&mut exits[i].0), exits[i].1);
            self.state = state;
            for j in 0..blank.len() {
                let f = blank[j];
                self.read(self.c.fields[f as usize].slot, tok, E::Unassigned)
            }
        }
        for i in 0..blank.len() {
            let f = blank[i];
            self.c.fields[f as usize].slot = NONE
        }
        self.sees = sees
    }
    /// At the end of `super(...)`: the initializers run.
    fn object(&mut self) {
        let nodes = core::mem::take(&mut self.first);
        self.run(&nodes);
    }

    fn full(&self) -> State {
        alloc::vec![[!0; 2]; self.state.len()]
    }
    fn dead(&mut self) {
        self.state.fill([!0; 2])
    }
    fn read(&mut self, slot: u32, tok: usize, e: E) {
        let w = &mut self.state[slot as usize / 64][0];
        let bit = 1 << (slot % 64);
        if *w & bit == 0 {
            *w |= bit;
            self.c.error(e, tok);
        }
    }
    /// The place of the variable that the expression names, if it is one we follow.
    fn slot(&self, n: usize) -> Option<(u32, u16)> {
        let s = self.c.sym[n];
        if s == NONE || !self.simple(n) {
            return None;
        }
        let v = self.c.var(s);
        if v.slot == NONE { None } else { Some((v.slot, v.flags)) }
    }
    /// Is this `x` or `this.x`?
    fn simple(&self, n: usize) -> bool {
        match self.c.kind(n) {
            Name | NameLv => true,
            FieldGet => self.c.kind(n - 1) == This && self.c.p.tree.size(n - 1) == 1,
            _ => false,
        }
    }
    fn write(&mut self, n: usize) {
        if let Some((slot, flags)) = self.slot(n) {
            if self.lambda != 0 && !self.inside(n) {
                if flags & (FIN | PARAM) == FIN {
                    self.c.error(E::AssignedTwice, place(&self.c.p.tree, n));
                } else if flags & FIN == 0 {
                    self.written.push(n)
                }
            }
            if slot < self.base {
                return if flags & FIN == 0 {
                    self.written.push(n)
                };
            }
            if flags & HELD != 0 && self.state[slot as usize / 64][1] & 1 << (slot % 64) == 0 {
                self.c.locals[self.c.sym[n] as usize].flags |= CHANGED
            }
            self.set(slot, flags, place(&self.c.p.tree, n))
        }
    }
    /// Is the variable that `n` names declared in the innermost lambda around it?
    fn inside(&self, n: usize) -> bool {
        let s = self.c.sym[n];
        s & FIELD == 0 && self.c.locals[s as usize].node + self.c.p.tree.size(self.lambda) > self.lambda
    }
    fn lambda(&mut self, n: usize) {
        let around = (self.state.clone(), self.lambda, self.again);
        let (exits, targets, tried) = (core::mem::take(&mut self.exits), core::mem::take(&mut self.targets), core::mem::take(&mut self.tried));
        (self.lambda, self.again) = (n, false);
        let params = self.c.lambda_params(n);
        for pi in 0..params.len() {
            let p = params[pi];
            let v = &self.c.locals[self.c.sym[p] as usize];
            let (slot, flags) = (v.slot, v.flags);
            self.fresh(slot, flags);
            self.state[slot as usize / 64][0] |= 1 << (slot % 64);
            self.state[slot as usize / 64][1] &= !(1 << (slot % 64))
        }
        if self.c.kind(n - 1) == Block {
            self.stat(n - 1)
        } else {
            self.expr(n - 1)
        }
        (self.state, self.lambda, self.again) = around;
        (self.exits, self.targets, self.tried) = (exits, targets, tried)
    }
    fn set(&mut self, slot: u32, flags: u16, tok: usize) {
        let bit = 1 << (slot % 64);
        let w = &mut self.state[slot as usize / 64];
        let free = w[1] & bit != 0;
        if w[0] & bit == 0
            && let Some(t) = self.tried.get_mut(slot as usize / 64)
        {
            *t &= !bit
        }
        w[0] |= bit;
        w[1] &= !bit;
        if flags & FIN != 0 {
            if flags & PARAM != 0 {
                self.c.error(if flags & UNION != 0 { E::CatchAssigned } else { E::FinalParameter }, tok);
            } else if !free {
                self.c.error(if self.again { E::AssignedInLoop } else { E::AssignedTwice }, tok);
            }
        }
    }
    fn target(&mut self, node: usize) {
        self.targets.push(Target {
            node,
            end: self.full(),
            again: self.full(),
            when: None,
        })
    }
    fn arrive(&mut self) {
        if let Some(t) = self.targets.pop() {
            meet(&mut self.state, &t.end)
        }
    }
    fn stats(&mut self, nodes: &[usize]) {
        for i in 0..nodes.len() {
            self.stat(nodes[i])
        }
    }
    fn stat(&mut self, n: usize) {
        let k = self.c.kind(n);
        match k {
            BlockMark | Empty => {}
            Block => {
                let kids = children(self.c, n);
                self.stats(&kids)
            }
            LocalVar => {
                let kids = children(self.c, n);
                for i in 0..kids.len() {
                    let v = kids[i];
                    if self.c.kind(v) == VarDecl {
                        self.declare(v)
                    }
                }
            }
            If => {
                let mut n = n;
                let mut before = self.full();
                loop {
                    let kids = children(self.c, n);
                    let (t, f) = self.cond(kids[0]);
                    self.state = t;
                    self.stat(kids[2]);
                    let then = core::mem::replace(&mut self.state, f);
                    meet(&mut before, &then);
                    let Some(&other) = kids.get(4) else { break };
                    if self.c.kind(other) != If {
                        self.stat(other);
                        break;
                    }
                    n = other;
                }
                meet(&mut self.state, &before);
            }
            While | Do | For | ForEach => self.repeat(n, k),
            Label => {
                self.target(n);
                self.stat(n - 1);
                self.arrive();
            }
            Switch => _ = self.switch(n),
            Try => self.tries(n),
            Break | Continue => {
                let to = self.c.sym[n] as usize;
                let mut i = self.targets.len();
                while i > 0 {
                    i -= 1;
                    if self.targets[i].node == to {
                        let t = &mut self.targets[i];
                        meet(if k == Break { &mut t.end } else { &mut t.again }, &self.state);
                        break;
                    }
                }
                self.dead();
            }
            Yield => self.give(self.c.sym[n] as usize, n - 1),
            Return | Throw => {
                self.expr(n - 1);
                self.dead();
            }
            ReturnVoid => {
                self.exits.push((self.state.clone(), self.c.tok(n)));
                self.dead()
            }
            ExprStmt => self.expr(n - 1),
            Assert => self.assert_stmt(n),
            Sync => {
                let b = n - 1;
                self.expr(self.c.p.tree.before(b));
                self.stat(b);
            }
            LocalClass => self.nested(self.c.sym[n - 1]),
            Body => self.nested(self.c.sym[n]),
            _ => {}
        }
    }
    /// Checks the expressions, then restores definite assignment: an assertion is off.
    fn assert_stmt(&mut self, n: usize) {
        let (cond, value) = if self.c.p.tree.size(n) == self.c.p.tree.size(n - 1) + 1 {
            (n - 1, None)
        } else {
            (self.c.p.tree.before(n - 1), Some(n - 1))
        };
        let saved = self.state.clone();
        self.expr(cond);
        let after = self.state.clone();
        if let Some(v) = value {
            if known(self.c, cond) == Some(true) {
                for i in 0..self.state.len() {
                    self.state[i][0] = !0
                }
            }
            self.expr(v)
        }
        let count = self.state.len().min(saved.len()).min(after.len());
        for i in 0..count {
            self.state[i][0] = saved[i][0];
            self.state[i][1] = after[i][1];
        }
    }
    fn tries(&mut self, n: usize) {
        let kids = children(self.c, n);
        let last = self.c.kind(n - 1) == Finally;
        let start = self.state.clone();
        let tried = core::mem::replace(&mut self.tried, second_bits(&start));
        // With a `finally`, what leaves the statement is kept apart until that has run.
        let full = self.full();
        let mut jumps = Vec::new();
        let exits = self.exits.len();
        if last {
            for i in 0..self.targets.len() {
                let t = &mut self.targets[i];
                let when = match t.when.as_mut() {
                    Some((a, b)) => Some((core::mem::replace(a, full.clone()), core::mem::replace(b, full.clone()))),
                    None => None,
                };
                jumps.push((core::mem::replace(&mut t.end, full.clone()), core::mem::replace(&mut t.again, full.clone()), when))
            }
        }
        let mut end = full.clone();
        let mut caught = None;
        for i in 0..kids.len() {
            let k = kids[i];
            match self.c.kind(k) {
                Resource if self.c.kind(k - 1) == LocalVar => self.stat(k - 1),
                Resource => self.expr(k - 1),
                Finally => {}
                kind => {
                    if kind == Catch {
                        let free = caught.get_or_insert_with(|| self.tried.clone());
                        self.state = with_second(&start, free);
                        let v = &self.c.locals[self.c.sym[self.c.p.tree.before(k - 1)] as usize];
                        let (slot, bit) = (v.slot as usize / 64, 1 << (v.slot % 64));
                        self.state[slot][0] |= bit;
                        self.state[slot][1] &= !bit;
                        self.stat(k - 1)
                    } else {
                        self.stat(k);
                        let count = self.tried.len().min(self.state.len());
                        for i in 0..count {
                            self.tried[i] &= self.state[i][1]
                        }
                    }
                    meet(&mut end, &self.state)
                }
            }
        }
        if last {
            let mut left = self.exits.split_off(exits);
            let count = self.targets.len().min(jumps.len());
            for i in 0..count {
                let t = &mut self.targets[i];
                let (end, again, when) = &mut jumps[i];
                core::mem::swap(&mut t.end, end);
                core::mem::swap(&mut t.again, again);
                core::mem::swap(&mut t.when, when)
            }
            self.state = with_second(&start, &self.tried);
            self.stat(n - 2);
            if self.c.sym[n] == NONE {
                let done = self.state.clone();
                let after = |s: &mut State| {
                    let count = s.len().min(done.len());
                    for i in 0..count {
                        let d = done[i];
                        let w = &mut s[i];
                        *w = [w[0] | d[0], w[1] & d[1]]
                    }
                };
                let join = |to: &mut State, mut from: State| {
                    if from != full {
                        after(&mut from);
                        meet(to, &from)
                    }
                };
                let count = self.targets.len().min(jumps.len());
                for i in 0..count {
                    let (end, again, when) = (
                        core::mem::replace(&mut jumps[i].0, Vec::new()),
                        core::mem::replace(&mut jumps[i].1, Vec::new()),
                        jumps[i].2.take(),
                    );
                    let t = &mut self.targets[i];
                    join(&mut t.end, end);
                    join(&mut t.again, again);
                    if let (Some(to), Some(from)) = (&mut t.when, when) {
                        join(&mut to.0, from.0);
                        join(&mut to.1, from.1)
                    }
                }
                for i in 0..left.len() {
                    after(&mut left[i].0)
                }
                for i in 0..left.len() {
                    self.exits.push((core::mem::take(&mut left[i].0), left[i].1))
                }
                after(&mut end);
                self.state = end
            }
        } else {
            self.state = end
        }
        let inside = core::mem::replace(&mut self.tried, tried);
        let count = self.tried.len().min(inside.len()).min(self.state.len());
        for i in 0..count {
            self.tried[i] &= inside[i] & self.state[i][1]
        }
    }
    fn declare(&mut self, v: usize) {
        let x = &self.c.locals[self.c.sym[v] as usize];
        let (slot, flags) = (x.slot, x.flags);
        self.fresh(slot, flags);
        if flags & HAS_INIT != 0 {
            self.expr(v - 1);
            self.set(slot, flags, self.c.tok(v));
        }
    }
    fn fresh(&mut self, slot: u32, flags: u16) {
        let w = &mut self.state[slot as usize / 64];
        let bit = 1 << (slot % 64);
        w[0] &= !bit;
        if flags & (FIN | HELD) != 0 { w[1] |= bit } else { w[1] &= !bit }
    }
    fn repeat(&mut self, n: usize, k: u8) {
        let kids = children(self.c, n);
        let mark = find_kind(self.c, &kids, LoopMark);
        let (a, b) = (kids[mark + 1], kids[mark + 3]);
        if k == ForEach {
            self.expr(a);
            let x = &self.c.locals[self.c.sym[kids[0]] as usize];
            let (slot, flags) = (x.slot, x.flags);
            self.fresh(slot, flags);
            self.set(slot, flags, self.c.tok(kids[0]));
        } else {
            self.stats(&kids[..mark])
        }
        self.target(n);
        let errors = self.c.p.errors.len();
        let outer = self.again;
        self.again = false;
        let mut skip: Option<State> = None;
        loop {
            let entry = self.state.clone();
            if k == Do {
                self.stat(a);
                self.continued();
            }
            let (t, f) = match k {
                Do => self.cond(b),
                ForEach => (self.state.clone(), self.state.clone()),
                _ if self.c.kind(a) == ForNone => (self.state.clone(), self.full()),
                _ => self.cond(a),
            };
            skip.get_or_insert(f);
            self.state = t;
            if k != Do {
                self.stat(n - 1);
                self.continued();
                if k == For {
                    self.stats(&children(self.c, b));
                }
            }
            // A final variable that was free before the loop and set inside is met again by the next round.
            let mut set = false;
            let count = entry.len().min(self.state.len());
            for i in 0..count {
                if entry[i][1] & !self.state[i][1] != 0 {
                    set = true;
                    break;
                }
            }
            if self.again || !set || self.c.p.errors.len() != errors {
                break;
            }
            from_start(&mut self.state, &entry);
            self.again = true;
        }
        self.again = outer;
        self.state = skip.unwrap_or_default();
        self.arrive();
    }
    fn continued(&mut self) {
        let full = self.full();
        if let Some(t) = self.targets.last_mut() {
            let again = core::mem::replace(&mut t.again, full);
            meet(&mut self.state, &again)
        }
    }
    /// One result of a switch expression.
    fn give(&mut self, switch: usize, n: usize) {
        if self.c.ty[switch] == T_BOOL {
            let (t, f) = self.cond(n);
            let mut i = self.targets.len();
            while i > 0 {
                i -= 1;
                if self.targets[i].node == switch {
                    if let Some(w) = self.targets[i].when.as_mut() {
                        meet(&mut w.0, &t);
                        meet(&mut w.1, &f);
                    }
                    break;
                }
            }
            // `cond` took the state; a dead state still needs the right width for the arms after this one.
            self.state = t;
        } else {
            self.expr(n);
            let mut i = self.targets.len();
            while i > 0 {
                i -= 1;
                if self.targets[i].node == switch {
                    meet(&mut self.targets[i].end, &self.state);
                    break;
                }
            }
        }
        self.dead();
    }
    /// The variables of a pattern get their values.
    fn pattern(&mut self, n: usize) {
        for p in n + 1 - self.c.p.tree.size(n)..=n {
            if self.c.kind(p) == TypePat && self.c.sym[p] != NONE {
                let v = &self.c.locals[self.c.sym[p] as usize];
                let (slot, flags) = (v.slot, v.flags);
                self.fresh(slot, flags);
                self.set(slot, flags, self.c.tok(p))
            }
        }
    }
    fn switch(&mut self, n: usize) -> Option<(State, State)> {
        let statement = self.c.kind(n) == Switch;
        let kids = children(self.c, n);
        self.expr(kids[0]);
        self.target(n);
        let full = self.full();
        if let Some(t) = self.targets.last_mut() {
            t.when = Some((full.clone(), full))
        }
        let mut start = self.state.clone();
        for ci in 2..kids.len() {
            let c = kids[ci];
            from_start(&mut self.state, &start);
            let parts = children(self.c, c);
            let mark = find_kind(self.c, &parts, CaseMark);
            for li in 0..mark {
                let l = parts[li];
                match self.c.kind(l) {
                    CaseDefault => {}
                    TypePat | RecPat | AnyPat => self.pattern(l),
                    Guard => {
                        let (yes, _) = self.cond(l - 1);
                        self.state = yes
                    }
                    _ => self.expr(l),
                }
            }
            if self.c.kind(c) == CaseArrow {
                if !statement && self.c.kind(c - 1) == ExprStmt {
                    self.give(n, c - 2)
                } else {
                    self.stat(c - 1);
                    if let Some(t) = self.targets.last_mut() {
                        meet(&mut t.end, &self.state)
                    }
                    self.dead();
                }
                continue;
            }
            self.stats(&parts[mark + 1..]);
            // A variable of this group can be used in later ones, but its initializer did not run there.
            let mut now = core::mem::replace(&mut self.state, start);
            for si in mark + 1..parts.len() {
                let s = parts[si];
                if self.c.kind(s) != LocalVar {
                    continue;
                }
                let vars = children(self.c, s);
                for vi in 0..vars.len() {
                    let v = vars[vi];
                    if self.c.kind(v) == VarDecl {
                        let x = &self.c.locals[self.c.sym[v] as usize];
                        self.fresh(x.slot, x.flags)
                    }
                }
            }
            core::mem::swap(&mut self.state, &mut now);
            start = now;
        }
        if statement && !self.c.complete(n) {
            from_start(&mut self.state, &start);
        }
        if statement {
            self.arrive();
            return None;
        }
        let t = self.targets.pop()?;
        self.state = t.end;
        t.when
    }
    /// The variables that `javac` sees read in a constant expression, from last to first.
    fn names(&self, n: usize, all: &mut Vec<usize>) {
        let end = n - self.c.p.tree.size(n);
        let mut i = n;
        while i != end {
            i -= match self.c.kind(i) {
                Name => {
                    all.push(i);
                    1
                }
                // What only decides between ways is not looked at if it is constant.
                And | Or | FieldGet => self.c.p.tree.size(i),
                Unary | Cond if self.c.ty[i] == T_BOOL => self.c.p.tree.size(i),
                Cond => {
                    let (cond, a, b) = self.c.arms(i);
                    let yes = self.c.value(cond) == Some(Value::Int(1));
                    self.names(if yes { a } else { b }, all);
                    self.c.p.tree.size(i)
                }
                _ => 1,
            }
        }
    }
    fn expr(&mut self, n: usize) {
        let k = self.c.kind(n);
        if self.simple(n) {
            if let Some((slot, _)) = self.slot(n)
                && (self.sees || slot >= self.base || self.c.sym[n] & FIELD == 0)
            {
                self.read(slot, place(&self.c.p.tree, n), E::Unassigned)
            }
            return;
        }
        if self.c.cst[n] != 0 {
            let mut names = Vec::new();
            self.names(n, &mut names);
            let mut i = names.len();
            while i > 0 {
                i -= 1;
                self.expr(names[i])
            }
            return;
        }
        match k {
            Assign => {
                let l = self.c.p.tree.before(n - 1);
                if !self.simple(l) {
                    self.expr(l)
                }
                self.expr(n - 1);
                self.write(l);
            }
            AssignOp => {
                let l = self.c.p.tree.before(n - 1);
                self.expr(l);
                self.expr(n - 1);
                self.write(l);
            }
            PreInc | PostInc => {
                self.expr(n - 1);
                self.write(n - 1);
            }
            Binary | BinShr | BinUshr | BinGe => {
                // The left side can be long.
                let mut rights = Vec::new();
                let mut m = n;
                while matches!(self.c.kind(m), Binary | BinShr | BinUshr | BinGe) {
                    rights.push(m - 1);
                    m = self.c.left(m);
                }
                self.expr(m);
                let mut i = rights.len();
                while i > 0 {
                    i -= 1;
                    self.expr(rights[i])
                }
            }
            And | Or => self.merge(n),
            Unary if self.c.ty[n] == T_BOOL => self.merge(n),
            Cond | SwitchExpr if self.c.ty[n] == T_BOOL => self.merge(n),
            Cond => {
                let (c, a, b) = self.c.arms(n);
                let (t, f) = self.cond(c);
                self.state = t;
                self.expr(a);
                let then = core::mem::replace(&mut self.state, f);
                self.expr(b);
                meet(&mut self.state, &then);
            }
            SwitchExpr => _ = self.switch(n),
            Lambda => self.lambda(n),
            InstanceOf => {
                self.expr(self.c.p.tree.before(n - 1));
                self.pattern(n - 1)
            }
            _ => {
                let kids = children(self.c, n);
                for i in 0..kids.len() {
                    let c = kids[i];
                    if self.c.kind(c) == Body { self.stat(c) } else { self.expr(c) }
                }
                if self.c.is_constructor_call(n) {
                    if self.c.p.toks.kind(self.c.tok(n)) == SUPER {
                        self.object()
                    } else {
                        // The other constructor gives every field its value.
                        for i in 0..self.fields {
                            self.set(self.base + i as u32, FIN, place(&self.c.p.tree, n))
                        }
                    }
                }
            }
        }
    }
    fn merge(&mut self, n: usize) {
        let (t, f) = self.cond(n);
        self.state = t;
        meet(&mut self.state, &f);
    }
    /// The states after `n` when it is true, and when it is false.
    fn cond(&mut self, n: usize) -> (State, State) {
        if let Some(v) = known(self.c, n) {
            let now = core::mem::take(&mut self.state);
            let full = alloc::vec![[!0; 2]; now.len()];
            return if v { (now, full) } else { (full, now) };
        }
        match self.c.kind(n) {
            And | Or => {
                let mut chain = Vec::new();
                let mut m = n;
                while matches!(self.c.kind(m), And | Or) && known(self.c, m).is_none() {
                    chain.push(m);
                    m = self.c.left(m);
                }
                let (mut t, mut f) = self.cond(m);
                let mut ci = chain.len();
                while ci > 0 {
                    ci -= 1;
                    let m = chain[ci];
                    if self.c.kind(m) == And {
                        self.state = t;
                        let (t2, f2) = self.cond(m - 1);
                        t = t2;
                        meet(&mut f, &f2);
                    } else {
                        self.state = f;
                        let (t2, f2) = self.cond(m - 1);
                        f = f2;
                        meet(&mut t, &t2);
                    }
                }
                (t, f)
            }
            Unary if self.c.p.toks.kind(self.c.tok(n)) == BANG => {
                let (t, f) = self.cond(n - 1);
                (f, t)
            }
            Cond => {
                let (c, a, b) = self.c.arms(n);
                let (t, f) = self.cond(c);
                self.state = t;
                let (mut at, mut af) = self.cond(a);
                self.state = f;
                let (bt, bf) = self.cond(b);
                meet(&mut at, &bt);
                meet(&mut af, &bf);
                (at, af)
            }
            SwitchExpr => self.switch(n).unwrap_or_default(),
            _ => {
                self.expr(n);
                let now = core::mem::take(&mut self.state);
                (now.clone(), now)
            }
        }
    }
}
