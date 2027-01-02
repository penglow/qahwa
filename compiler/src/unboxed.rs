//! Streams of boxes that do not need them. `numbers.boxed().filter(x -> x > 2).mapToLong(x -> x * x)` does the same
//! without `boxed()`, if the lambdas use their parameter only as a number: nobody can tell whether there was an object.
use crate::check::*;
use crate::fold::*;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

const NUMBERS: [Ty; 3] = [T_INT, T_LONG, T_DOUBLE];

#[inline(never)]
fn place(all: [u32; 3], x: u32) -> Option<usize> {
    for i in 0..3 {
        if all[i] == x {
            return Some(i);
        }
    }
    None
}
impl Checker<'_, '_> {
    pub fn unbox_streams(&mut self) {
        let package = self.p.names.id("java.util.stream");
        let class = self.library_class(package, "Stream");
        if self.classes[class as usize].unread.is_none() {
            let streams = ["IntStream", "LongStream", "DoubleStream"].map(|s| self.library_class(package, s));
            for n in 0..self.ty.len() {
                if self.class_called(n) == class {
                    self.unbox_stream(n, class, streams);
                }
            }
        }
    }
    /// The class with the method that `n` calls.
    fn class_called(&self, n: usize) -> u32 {
        if self.kind(n) == Call && self.sym[n] != NONE {
            self.methods[self.sym[n] as usize].class
        } else {
            NONE
        }
    }
    /// Takes the boxes out of the steps before `end`, if it makes something else of them.
    fn unbox_stream(&mut self, end: usize, class: u32, streams: [u32; 3]) -> Option<()> {
        let mut steps = Vec::new();
        let mut q = end;
        while self.class_called(q) == class {
            steps.push(q);
            q = self.qualifier_of(q)?
        }
        // A step of a stream is never null, so no message names `boxed`.
        let boxed_by = place(streams, self.class_called(q))?;
        let source = self.class_called(self.qualifier_of(q)?);
        let [map, boxed_name] = ["map", "boxed"].map(|s| self.p.names.id(s));
        if self.methods[self.sym[q] as usize].name != boxed_name || source != class && place(streams, source).is_none() {
            return None;
        }
        for write in [false, true] {
            let mut from = boxed_by;
            for i in (0..steps.len()).rev() {
                let (n, l, t) = (steps[i], steps[i] - 2, NUMBERS[from]);
                if !write && !self.only_number(l, t) {
                    return None;
                }
                let x = &self.methods[self.sym[n] as usize];
                let (mut name, ret, mut body) = (x.name, x.ret, self.ty[l - 1]);
                if self.kind(l - 1) == Name && self.sym[l - 1] == self.sym[self.lambda_params(l)[0]] {
                    body = t
                }
                let mut to = from;
                if name == map {
                    if i == 0 {
                        if body <= T_NULL || is_box(body) {
                            return None;
                        }
                        name = self.p.names.id("mapToObj")
                    } else {
                        to = place(NUMBERS, body)?;
                        if !write && self.args(self.ty[n])[0] != boxed(body) {
                            return None;
                        }
                        if to != from {
                            name = self.p.names.id(["mapToInt", "mapToLong", "mapToDouble"][to])
                        }
                    }
                } else if ret > T_NULL && body != T_BOOL {
                    to = place(streams, self.class_type(ret)?)?;
                    if !numeric(body) {
                        return None;
                    }
                    if to == from {
                        name = map
                    }
                } else if (i == 0) != (ret <= T_NULL) {
                    return None;
                }
                if write {
                    let m = self.method_named(streams[from], name);
                    self.sym[n] = m;
                    let ret = self.methods[m as usize].ret;
                    if ret > T_NULL && self.class_type(ret).is_some() {
                        self.ty[n] = ret
                    }
                    self.ty[l] = self.erased(self.types_of(m)[0]);
                    let id = self.sym[l] as usize;
                    self.lambdas[id].typed = None;
                    let v = self.sym[self.lambda_params(l)[0]];
                    self.locals[v as usize].ty = t;
                    for x in l + 1 - self.p.tree.size(l)..l {
                        if self.kind(x) == Name && self.sym[x] == v {
                            self.ty[x] = t
                        }
                    }
                }
                from = to
            }
        }
        let same = self.p.names.id("same");
        let pipe = self.library_class(self.classes[class as usize].package, "Pipe");
        self.sym[q] = self.method_named(pipe, same);
        self.ty[q] = self.classes[streams[boxed_by] as usize].ty;
        None
    }
    /// Does the lambda `l` use its parameter, a box of a `t`, only as a number?
    fn only_number(&mut self, l: usize, t: Ty) -> bool {
        if self.kind(l) != Lambda {
            return false;
        }
        let params = self.lambda_params(l);
        let v = self.sym[params[0]];
        if self.locals[v as usize].ty != boxed(t) {
            return false;
        }
        let is = |x: usize| self.kind(x) == Name && self.sym[x] == v;
        let number = |x: usize| primitive(self.ty[x]);
        let (mut uses, mut good) = (0, is(l - 1) as i32);
        for x in l + 1 - self.p.tree.size(l)..l {
            match self.kind(x) {
                Name if is(x) => uses += 1,
                NameLv if self.sym[x] == v => return false,
                Lambda | MethodRef | NewRef | Body | LocalClass => return false,
                Unary | Cast if is(x - 1) && number(x) => good += 1,
                Cond if number(x) => {
                    let (_, a, b) = self.arms(x);
                    good += is(a) as i32 + is(b) as i32
                }
                Call if self.sym[x] != NONE && self.spread(x).is_none() => {
                    let (args, types) = (self.children(self.args_of(x)), self.types_of(self.sym[x]));
                    for i in 0..args.len() {
                        good += (is(args[i]) && primitive(types[i])) as i32
                    }
                }
                Binary | BinShr | BinUshr | BinGe if number(x) => {
                    let (a, b) = (self.left(x), x - 1);
                    if !matches!(self.op(x), EQ | NE) || number(a) || number(b) {
                        good += is(a) as i32 + is(b) as i32
                    }
                }
                _ => {}
            }
        }
        uses == good
    }
}
