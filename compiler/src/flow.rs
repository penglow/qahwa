//! What can be reached, and which variables have a value. Two walks over every body of a class, as in
//! `javac`: all errors of the first come before those of the second.
use crate::check::*;
use crate::errors::Error as E;
use crate::fold::*;
use crate::literal::Value;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

pub fn class(c: &mut Checker, class: u32) {
    let (from, to) = c.classes[class as usize].members;
    let members: Vec<Member> = c.members[from..to].to_vec();
    let mut a = Alive {
        c,
        alive: Life::Yes,
        targets: Vec::new(),
    };
    // Static initializers, then the others, then methods.
    for stat in [true, false] {
        for m in &members {
            a.initializer(*m, stat)
        }
    }
    for m in &members {
        a.method(*m)
    }
    let mut a = Assigned {
        c,
        state: Vec::new(),
        targets: Vec::new(),
        fields: 0,
        again: false,
    };
    for stat in [true, false] {
        a.initializers(&members, stat)
    }
    for m in &members {
        a.method(*m)
    }
    for m in members {
        if let Member::Class(inner) = m {
            self::class(c, inner)
        }
    }
}

fn is_static(c: &Checker, f: u32) -> bool {
    c.fields[f as usize].flags & STAT != 0
}
/// A constant condition.
fn known(c: &Checker, n: usize) -> Option<bool> {
    match c.value(n) {
        Some(Value::Int(v)) => Some(v != 0),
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
        for n in nodes {
            self.stat(*n)
        }
    }
    fn stat(&mut self, n: usize) {
        let k = self.c.kind(n);
        if k == BlockMark {
            return;
        }
        if self.alive == Life::No {
            let at = match k {
                LocalVar => children(self.c, n).into_iter().find(|v| self.c.kind(*v) == VarDecl).unwrap_or(n),
                _ => n,
            };
            self.c.error(E::Unreachable, self.c.tok(at));
            if k != Empty {
                self.alive = Life::Told
            }
        }
        match k {
            Block => {
                let kids = children(self.c, n);
                self.stats(&kids)
            }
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
            While | Do | For => self.repeat(n, k),
            Label => {
                self.targets.push((n, false, false));
                self.stat(n - 1);
                self.arrive();
            }
            Switch => self.switch(n),
            Break | Continue => {
                self.reach(self.c.sym[n] as usize, k == Continue);
                self.alive = Life::No;
            }
            Yield => {
                self.expr(n - 1);
                self.reach(self.c.sym[n] as usize, false);
                self.alive = Life::No;
            }
            Return => {
                self.expr(n - 1);
                self.alive = Life::No;
            }
            ReturnVoid => self.alive = Life::No,
            _ => self.expr(n),
        }
    }
    fn reach(&mut self, target: usize, again: bool) {
        if let Some(t) = self.targets.iter_mut().rev().find(|t| t.0 == target) {
            if again { t.2 = true } else { t.1 = true }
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
        let mark = kids.iter().position(|x| self.c.kind(*x) == LoopMark).unwrap_or(0);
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
        for (i, c) in kids[2..].iter().enumerate() {
            self.alive = Life::Yes;
            let parts = children(self.c, *c);
            let mark = parts.iter().position(|x| self.c.kind(*x) == CaseMark).unwrap_or(0);
            let arrow = self.c.kind(*c) == CaseArrow;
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
        if statement {
            if !self.c.has_default(n) {
                self.alive = Life::Yes
            }
        } else {
            if !self.c.has_default(n) {
                self.c.error(E::NotExhaustive, self.c.tok(n));
            }
            self.alive = before;
        }
        self.arrive();
    }
    /// Only switch expressions hold statements; everything else in an expression is passed over.
    fn expr(&mut self, n: usize) {
        let first = n + 1 - self.c.p.tree.size(n);
        let mut found = Vec::new();
        let mut i = n + 1;
        while i > first {
            i -= 1;
            if self.c.kind(i) == SwitchExpr {
                found.push(i);
                i = i + 1 - self.c.p.tree.size(i);
            }
        }
        for s in found.into_iter().rev() {
            self.switch(s)
        }
    }
}

/// Two bits per variable: it certainly has a value; it certainly has none yet (kept for final variables
/// only). Code that cannot run has all bits set, so that it never spoils a meeting of paths.
type State = Vec<[u64; 2]>;
fn meet(a: &mut State, b: &State) {
    for (x, y) in a.iter_mut().zip(b) {
        x[0] &= y[0];
        x[1] &= y[1];
    }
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
    /// How many places belong to fields.
    fields: u32,
    /// In the second look at a loop, where an assignment meets the one of the round before.
    again: bool,
}
impl Assigned<'_, '_, '_> {
    /// Gives every variable declared below `n` a place, and starts with an empty state.
    fn places(&mut self, n: usize, mut next: u32) -> u32 {
        for i in n + 1 - self.c.p.tree.size(n)..n {
            if matches!(self.c.kind(i), VarDecl | Param) {
                self.c.locals[self.c.sym[i] as usize].slot = next;
                next += 1;
            }
        }
        next
    }
    fn initializers(&mut self, members: &[Member], stat: bool) {
        self.fields = 0;
        let blank: Vec<u32> = members
            .iter()
            .filter_map(|m| match m {
                Member::Field(f) if is_static(self.c, *f) == stat && self.c.fields[*f as usize].flags & (FIN | HAS_INIT) == FIN => Some(*f),
                _ => None,
            })
            .collect();
        if !stat && let Some(f) = blank.first() {
            self.c.todo("final fields that are set later", self.c.fields[*f as usize].node);
        }
        for f in &blank {
            self.c.fields[*f as usize].slot = self.fields;
            self.fields += 1;
        }
        let mut width = self.fields;
        let mut bodies = Vec::new();
        for m in members {
            let n = match *m {
                Member::Init(n, s) if s == stat => n - 1,
                Member::Field(f) if is_static(self.c, f) == stat && self.c.fields[f as usize].flags & HAS_INIT != 0 => self.c.fields[f as usize].node - 1,
                _ => continue,
            };
            width = width.max(self.places(n, self.fields));
            bodies.push(n);
        }
        self.state = alloc::vec![[0; 2]; width as usize / 64 + 1];
        for i in 0..self.fields {
            self.state[i as usize / 64][1] |= 1 << (i % 64)
        }
        for n in bodies {
            if self.c.kind(n) == Block { self.stat(n) } else { self.expr(n) }
        }
        for f in blank {
            let v = &self.c.fields[f as usize];
            let (tok, slot) = (v.tok, v.slot);
            if stat {
                self.read(slot, tok);
            }
            self.c.fields[f as usize].slot = NONE;
        }
        self.fields = 0;
    }
    fn method(&mut self, m: Member) {
        let Member::Method(m) = m else { return };
        let x = &self.c.methods[m as usize];
        let (node, count) = (x.node, x.params.1 - x.params.0);
        let Some(body) = x.body else { return };
        let width = self.places(node, 0);
        self.state = alloc::vec![[0; 2]; width as usize / 64 + 1];
        // The parameters come first.
        for i in 0..count {
            self.state[i / 64][0] |= 1 << (i % 64)
        }
        self.stat(body);
    }

    fn full(&self) -> State {
        alloc::vec![[!0; 2]; self.state.len()]
    }
    fn dead(&mut self) {
        self.state.fill([!0; 2])
    }
    fn read(&mut self, slot: u32, tok: usize) {
        let w = &mut self.state[slot as usize / 64][0];
        let bit = 1 << (slot % 64);
        if *w & bit == 0 {
            *w |= bit;
            self.c.error(E::Unassigned, tok);
        }
    }
    /// The place of the variable that the expression names, if it is one we follow.
    fn slot(&self, n: usize) -> Option<(u32, u8)> {
        let s = self.c.sym[n];
        if s == NONE || !matches!(self.c.kind(n), Name | NameLv) {
            return None;
        }
        let v = self.c.var(s);
        if v.slot == NONE { None } else { Some((v.slot, v.flags)) }
    }
    fn write(&mut self, n: usize) {
        if let Some((slot, flags)) = self.slot(n) {
            self.set(slot, flags, self.c.tok(n))
        }
    }
    fn set(&mut self, slot: u32, flags: u8, tok: usize) {
        let bit = 1 << (slot % 64);
        let w = &mut self.state[slot as usize / 64];
        let free = w[1] & bit != 0;
        w[0] |= bit;
        w[1] &= !bit;
        if flags & FIN != 0 {
            if flags & PARAM != 0 {
                self.c.error(E::FinalParameter, tok);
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
        for n in nodes {
            self.stat(*n)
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
                for v in children(self.c, n) {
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
            While | Do | For => self.repeat(n, k),
            Label => {
                self.target(n);
                self.stat(n - 1);
                self.arrive();
            }
            Switch => _ = self.switch(n),
            Break | Continue => {
                let to = self.c.sym[n] as usize;
                if let Some(t) = self.targets.iter_mut().rev().find(|t| t.node == to) {
                    meet(if k == Break { &mut t.end } else { &mut t.again }, &self.state)
                }
                self.dead();
            }
            Yield => self.give(self.c.sym[n] as usize, n - 1),
            Return => {
                self.expr(n - 1);
                self.dead();
            }
            ReturnVoid => self.dead(),
            ExprStmt => self.expr(n - 1),
            _ => {}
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
    fn fresh(&mut self, slot: u32, flags: u8) {
        let w = &mut self.state[slot as usize / 64];
        let bit = 1 << (slot % 64);
        w[0] &= !bit;
        if flags & FIN != 0 { w[1] |= bit } else { w[1] &= !bit }
    }
    fn repeat(&mut self, n: usize, k: u8) {
        let kids = children(self.c, n);
        let mark = kids.iter().position(|x| self.c.kind(*x) == LoopMark).unwrap_or(0);
        self.stats(&kids[..mark]);
        let (a, b) = (kids[mark + 1], kids[mark + 3]);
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
            let set = entry.iter().zip(&self.state).any(|(x, y)| x[1] & !y[1] != 0);
            if self.again || !set || self.c.p.errors.len() != errors {
                break;
            }
            for (x, y) in self.state.iter_mut().zip(entry) {
                *x = [y[0], y[1] & x[1]]
            }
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
            if let Some(w) = self.targets.iter_mut().rev().find(|t| t.node == switch).and_then(|t| t.when.as_mut()) {
                meet(&mut w.0, &t);
                meet(&mut w.1, &f);
            }
            // `cond` took the state; a dead state still needs the right width for the arms after this one.
            self.state = t;
        } else {
            self.expr(n);
            if let Some(t) = self.targets.iter_mut().rev().find(|t| t.node == switch) {
                meet(&mut t.end, &self.state)
            }
        }
        self.dead();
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
        for &c in &kids[2..] {
            for (x, y) in self.state.iter_mut().zip(&start) {
                *x = [y[0], x[1] & y[1]]
            }
            let parts = children(self.c, c);
            let mark = parts.iter().position(|x| self.c.kind(*x) == CaseMark).unwrap_or(0);
            for l in &parts[..mark] {
                if self.c.kind(*l) != CaseDefault {
                    self.expr(*l)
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
            for &s in &parts[mark + 1..] {
                if self.c.kind(s) != LocalVar {
                    continue;
                }
                for v in children(self.c, s) {
                    if self.c.kind(v) == VarDecl {
                        let x = &self.c.locals[self.c.sym[v] as usize];
                        self.fresh(x.slot, x.flags & FIN)
                    }
                }
            }
            core::mem::swap(&mut self.state, &mut now);
            start = now;
        }
        if statement && !self.c.has_default(n) {
            for (x, y) in self.state.iter_mut().zip(&start) {
                *x = [y[0], x[1] & y[1]]
            }
        }
        if statement {
            self.arrive();
            return None;
        }
        let t = self.targets.pop()?;
        self.state = t.end;
        t.when
    }
    fn expr(&mut self, n: usize) {
        let k = self.c.kind(n);
        if matches!(k, Name | NameLv) {
            if let Some((slot, _)) = self.slot(n) {
                self.read(slot, self.c.tok(n))
            }
            return;
        }
        if self.c.cst[n] != 0 {
            return;
        }
        match k {
            Assign => {
                let l = self.c.p.tree.before(n - 1);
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
                for r in rights.into_iter().rev() {
                    self.expr(r)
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
            _ => {
                for c in children(self.c, n) {
                    self.expr(c)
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
                for m in chain.into_iter().rev() {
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
