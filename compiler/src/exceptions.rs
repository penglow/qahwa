//! The code of `try`, `catch` and `finally`.
//!
//! A `finally` is written once. What leaves the statement notes its way in a number and goes there, and the end of
//! the `finally` goes on that way. The failures inside a `try` lie after its code, like those of a function; how many
//! there are is only known at the end, so a function with a `try` is written twice.
use crate::check::*;
use crate::emit::{Emitter, FAILED};
use crate::link::Need;
use crate::objects::Cold;
use crate::tok::{EOF, LBRACE, RBRACE};
use crate::tree::*;
use crate::wasm::*;
use alloc::vec::Vec;

/// What can leave a statement.
#[derive(Clone, Copy, PartialEq)]
pub enum Exit {
    Return,
    /// To a statement: its end, or its next round.
    Jump(usize, bool),
}
/// A `try` with a `finally` around the code.
pub struct Guard {
    /// How many targets are outside of it.
    targets: usize,
    /// The block that ends before the `finally`.
    end: u32,
    /// The local with the way: 0 for the end of the statement, 1 for an exception, or the place in the list, plus 2.
    way: u32,
    /// Each with the local for its value, if it has one.
    pub exits: Vec<(Exit, Option<(W, u32)>)>,
}
/// The failures inside each `try` of the function, in order.
#[derive(Default)]
pub struct Regions {
    /// How many there were when the function was written the last time.
    pub known: Vec<u32>,
    pub found: Vec<u32>,
    /// The depth from which the ways out of the innermost one count.
    pub base: u32,
}

impl Emitter<'_, '_, '_> {
    /// Leaves for `x`, with a value of the type `value` on the stack if there is one.
    pub fn exit(&mut self, x: Exit, value: Option<W>) {
        let target = match x {
            Exit::Return => 0,
            Exit::Jump(node, _) => {
                let mut found = None;
                let mut i = self.targets.len();
                while i > 0 {
                    i -= 1;
                    if self.targets[i].node == node {
                        found = Some(i);
                        break;
                    }
                }
                match found {
                    Some(i) => i,
                    None => return,
                }
            }
        };
        if self.guards.last().is_some_and(|g| x == Exit::Return || target < g.targets)
            && let Some(mut g) = self.guards.pop()
        {
            let mut found = None;
            for i in 0..g.exits.len() {
                if g.exits[i].0 == x {
                    found = Some(i);
                    break;
                }
            }
            let i = match found {
                Some(i) => i,
                None => {
                    let local = value.map(|w| (w, self.take(w)));
                    g.exits.push((x, local));
                    g.exits.len() - 1
                }
            };
            if let Some((_, local)) = g.exits[i].1 {
                self.arg(LOCAL_SET, local)
            }
            self.int(i as i32 + 2);
            self.arg(LOCAL_SET, g.way);
            self.br(BR, g.end);
            return self.guards.push(g);
        }
        match x {
            Exit::Return => {
                self.freed();
                if self.creates {
                    self.arg(LOCAL_GET, self.this)
                }
                self.op(RETURN)
            }
            Exit::Jump(_, again) => {
                let t = &self.targets[target];
                self.br(BR, if again { t.again } else { t.end })
            }
        }
    }
    pub fn try_stat(&mut self, n: usize) {
        let mut parts = self.children(n);
        if self.c.kind(n - 1) != Finally {
            return self.catches(n, &parts);
        }
        parts.pop();
        self.at_end(|e| e.catches(n, &parts), |e, _| e.stat(n - 2), self.c.sym[n] == NONE)
    }
    /// Runs `last` after `body`, whichever way that ends. If `last` ends, the code goes on that way. `last` gets the
    /// way and the local with what `body` threw, if it can throw.
    fn at_end(&mut self, body: impl FnOnce(&mut Self), last: impl FnOnce(&mut Self, Option<(u32, u32)>), ends: bool) {
        let way = self.take(I32);
        self.int(0);
        self.arg(LOCAL_SET, way);
        let end = self.open(BLOCK, EMPTY);
        self.guard(end, way);
        let error = self.protect(|e| {
            body(e);
            e.br(BR, end)
        });
        if error.is_some() {
            self.int(1);
            self.arg(LOCAL_SET, way)
        }
        let exits = match self.guards.pop() {
            Some(g) => g.exits,
            None => Vec::new(),
        };
        self.end();
        last(self, error.map(|e| (way, e)));
        if ends {
            if let Some(error) = error {
                self.if_way(way, 1);
                self.arg(LOCAL_GET, error);
                self.arg(THROW, FAILED);
                self.end()
            }
            self.go_on(way, &exits);
        } else {
            self.give(I32, way)
        }
        if let Some(error) = error {
            let w = self.thrown();
            self.give(w, error)
        }
    }
    pub fn guard(&mut self, end: u32, way: u32) {
        self.guards.push(Guard {
            targets: self.targets.len(),
            end,
            way,
            exits: Vec::new(),
        })
    }
    /// Goes on with the way that `way` names, and frees the locals.
    pub fn go_on(&mut self, way: u32, exits: &[(Exit, Option<(W, u32)>)]) {
        for (i, (x, value)) in exits.iter().enumerate() {
            self.if_way(way, i as i32 + 2);
            if let Some((_, local)) = value {
                self.arg(LOCAL_GET, *local)
            }
            self.exit(*x, value.map(|v| v.0));
            self.end()
        }
        self.give(I32, way);
        for (_, value) in exits {
            if let Some((w, local)) = value {
                self.give(*w, *local)
            }
        }
    }
    fn if_way(&mut self, way: u32, i: i32) {
        self.arg(LOCAL_GET, way);
        self.int(i);
        self.op(I32_EQ);
        self.open(IF, EMPTY);
    }
    /// The body of a `try` and its `catch` clauses.
    fn catches(&mut self, n: usize, parts: &[usize]) {
        let mut first = parts.len();
        for i in 0..parts.len() {
            if self.c.kind(parts[i]) == Catch {
                first = i;
                break;
            }
        }
        if first == parts.len() || !self.l.throws {
            return self.guarded(self.c.tok(n), &parts[..first]);
        }
        let end = self.open(BLOCK, EMPTY);
        let error = self.protect(|e| {
            e.guarded(e.c.tok(n), &parts[..first]);
            e.br(BR, end)
        });
        let Some(error) = error else { return };
        let throwable = self.c.classes[self.c.throwable as usize].ty;
        let mut all = false;
        for &k in &parts[first..] {
            let p = self.c.p.tree.before(k - 1);
            let mut types = self.c.caught_types(p);
            // Those of which there are no objects need no code.
            let mut kept = 0;
            for i in 0..types.len() {
                let t = types[i];
                if self.l.lowest[t as usize] != NONE {
                    types[kept] = t;
                    kept += 1;
                }
            }
            types.truncate(kept);
            all = false;
            for &t in &types {
                if self.c.is_a(throwable, t) {
                    all = true;
                    break;
                }
            }
            if types.is_empty() {
                continue;
            }
            if !all {
                for i in 0..types.len() {
                    let t = types[i];
                    self.arg(LOCAL_GET, error);
                    self.is_of(t);
                    if i > 0 {
                        self.op(I32_OR)
                    }
                }
                self.open(IF, EMPTY);
            }
            let scope = (self.scope.len(), self.places);
            let v = self.c.sym[p] as usize;
            let ty = self.c.locals[v].ty;
            self.new_local(v, ty);
            self.arg(LOCAL_GET, error);
            let (w, from) = (self.wasm(ty), self.thrown());
            if w != from {
                self.gc(REF_CAST, &[w & !(REF | SOLID)])
            }
            self.arg(LOCAL_SET, self.c.locals[v].slot);
            self.stat(k - 1);
            self.leave(scope.0);
            self.places = scope.1;
            self.br(BR, end);
            if all {
                break;
            }
            self.end()
        }
        if !all {
            self.arg(LOCAL_GET, error);
            self.arg(THROW, FAILED)
        }
        self.end();
        let w = self.thrown();
        self.give(w, error)
    }
    /// The resources and the body. The second resource is inside the `try` of the first, and so on.
    fn guarded(&mut self, start: usize, parts: &[usize]) {
        let k = parts[0];
        if self.c.kind(k) != Resource {
            return self.stat(k);
        }
        self.resource(start, parts)
    }
    #[inline(never)]
    fn resource(&mut self, start: usize, parts: &[usize]) {
        let k = parts[0];
        let scope = (self.scope.len(), self.places);
        let ty = self.c.resource_type(k);
        let w = self.wasm(ty);
        let unnamed = self.c.kind(k - 1) != LocalVar;
        let object = if unnamed {
            self.value(k - 1);
            let object = self.take(w);
            self.arg(LOCAL_SET, object);
            self.places += 1;
            object
        } else {
            self.stat(k - 1);
            self.c.locals[self.c.sym[k - 2] as usize].slot
        };
        // `javac` closes on the line of the `}`, and after an exception on the line of the `try`.
        let (mut end, mut open) = (self.c.tok(parts[parts.len() - 1]), 1);
        while open > 0 {
            end += 1;
            match self.c.p.toks.kind(end) {
                LBRACE => open += 1,
                RBRACE | EOF => open -= 1,
                _ => {}
            }
        }
        self.at_end(
            |e| e.guarded(start, &parts[1..]),
            |e, error| {
                e.arg(LOCAL_GET, object);
                e.op(REF_IS_NULL);
                e.op(I32_EQZ);
                e.open(IF, EMPTY);
                if let Some((way, error)) = error {
                    e.if_way(way, 1);
                    e.mark = start;
                    let done = e.open(BLOCK, EMPTY);
                    let second = e.protect(|e| {
                        e.close(k, object);
                        e.br(BR, done)
                    });
                    if let Some(second) = second {
                        // The object comes last.
                        e.arg(LOCAL_GET, second);
                        e.arg(LOCAL_GET, error);
                        e.op(REF_AS_NON_NULL);
                        e.needed(Need::Suppress);
                        let w = e.thrown();
                        e.give(w, second)
                    }
                    e.end();
                    e.op(ELSE)
                }
                e.mark = end;
                e.close(k, object);
                if error.is_some() {
                    e.end()
                }
                e.end()
            },
            true,
        );
        if unnamed {
            self.give(w, object)
        }
        self.leave(scope.0);
        self.places = scope.1
    }
    /// Calls the `close` of a resource.
    fn close(&mut self, k: usize, object: u32) {
        let m = self.c.sym[k];
        let class = self.c.methods[m as usize].class;
        let (from, to) = (self.c.resource_type(k), self.c.classes[class as usize].ty);
        self.arg(LOCAL_GET, object);
        self.op(REF_AS_NON_NULL);
        if !self.c.is_a(from, to) {
            self.recast(from, to)
        }
        self.dispatch(m, class)
    }
    /// Writes code that must leave at its end, and returns the local with what it throws, if that is possible. Only
    /// that comes to the code after this.
    pub fn protect(&mut self, body: impl FnOnce(&mut Self)) -> Option<u32> {
        if !self.l.throws {
            body(self);
            return None;
        }
        let outer = core::mem::take(&mut self.cold);
        let i = self.regions.found.len();
        self.regions.found.push(0);
        self.catch();
        let known = self.regions.known.get(i).copied().unwrap_or(0);
        for _ in 0..known {
            self.open(BLOCK, EMPTY);
        }
        let base = core::mem::replace(&mut self.regions.base, self.depth);
        body(self);
        self.regions.base = base;
        let own: Vec<(Cold, usize)> = core::mem::replace(&mut self.cold, outer);
        self.regions.found[i] = own.len() as u32;
        let mark = self.mark;
        for (i, (c, mark)) in own.iter().enumerate() {
            if (i as u32) < known {
                self.end()
            }
            self.mark = *mark;
            self.fail(c)
        }
        self.mark = mark;
        self.end();
        self.op(UNREACHABLE);
        self.end();
        let w = self.thrown();
        let error = self.take(w);
        self.arg(LOCAL_SET, error);
        self.caught();
        Some(error)
    }
}
