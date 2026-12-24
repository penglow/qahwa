//! One parser, three tree shapes. The parser only says "leaf" and "close everything since this mark",
//! in source order, and a `Build` decides how to store it.
#[cfg(feature = "boxed")]
use crate::alloc::boxed::Box;
use crate::alloc::vec::Vec;

macro_rules! nodes {
    ($($n:ident)*) => { nodes!(@ 0u8; $($n)*); #[cfg(not(target_arch = "wasm32"))] pub const NODE_NAMES: &[&str] = &[$(stringify!($n)),*]; };
    (@ $i:expr; $h:ident $($t:ident)*) => { #[allow(non_upper_case_globals)] pub const $h: u8 = $i; nodes!(@ $i + 1; $($t)*); };
    (@ $i:expr;) => { pub const N_NODE_KINDS: u8 = $i; };
}
nodes! {
    // Declarations
    Unit Package Import ImportStatic ImportStar ImportStaticStar ImportModule
    Mods Anno AnnoPair Class Interface Enum Record AnnoType
    TypeParams TypeParam Extends Implements Permits Body EnumConst
    Field Method Ctor CompactCtor Init StaticInit AnnoMethod
    Params Param VarParam Receiver Throws VarDecl Dims
    // Types
    TyPrim TyVoid TyName TyQual TyArgs TyArray Wild WildExt WildSup TyInter TyUnion Diamond
    // Statements. The *Mark leaves sit between children so that a consumer reading the array once,
    // in order, sees where a condition ends or a loop begins.
    BlockMark Block LocalVar LocalClass ExprStmt Empty
    ThenMark ElseMark If LoopMark BodyMark While Do For ForUpdate ForNone ForEach
    Return ReturnVoid Break Continue Throw Try Catch Finally Resource Sync
    Switch SwitchExpr SwitchMark CaseMark CaseGroup CaseArrow CaseDefault Guard Label Assert Yield
    TypePat RecPat AnyPat
    // Expressions
    Name NameLv LitInt LitLong LitFloat LitDouble LitChar LitStr LitText LitTrue LitFalse LitNull
    This Super FieldGet Index Args Call New NewArray DimExpr ArrayInit AnonBody
    Unary PreInc PostInc Binary BinShr BinUshr BinGe AndMark OrMark And Or CondMark CondElse Cond
    Assign AssignOp Cast InstanceOf Lambda LambdaMark MethodRef NewRef ClassLit
    Error
}

pub trait Build {
    type Mark: Copy;
    fn new(tokens: usize) -> Self;
    fn mark(&self) -> Self::Mark;
    fn leaf(&mut self, kind: u8, tok: usize);
    /// A node whose children are everything added since `m`.
    fn node(&mut self, kind: u8, tok: usize, m: Self::Mark);
    /// Changes the kind of the node added last.
    fn retag(&mut self, kind: u8);
    fn top(&self) -> u8;
    /// Calls `f(kind, token)` for every node, children before parents.
    fn walk(&self, f: &mut dyn FnMut(u8, u32));
    fn count(&self) -> usize;
    fn bytes(&self) -> usize;
}

/// Postorder, eight bytes a node: `kind | token << 8`, then the number of nodes in its subtree.
pub struct Post {
    pub n: Vec<[u32; 2]>,
}
impl Build for Post {
    type Mark = usize;
    fn new(tokens: usize) -> Post {
        Post { n: Vec::with_capacity(tokens + tokens / 4 + 16) }
    }
    #[inline(always)]
    fn mark(&self) -> usize {
        self.n.len()
    }
    #[inline(always)]
    fn leaf(&mut self, kind: u8, tok: usize) {
        self.n.push([kind as u32 | (tok as u32) << 8, 1])
    }
    #[inline(always)]
    fn node(&mut self, kind: u8, tok: usize, m: usize) {
        self.n.push([kind as u32 | (tok as u32) << 8, (self.n.len() - m) as u32 + 1])
    }
    #[inline(always)]
    fn retag(&mut self, kind: u8) {
        if let Some(l) = self.n.last_mut() {
            l[0] = l[0] & !0xff | kind as u32
        }
    }
    #[inline(always)]
    fn top(&self) -> u8 {
        self.n.last().map_or(Error, |l| l[0] as u8)
    }
    fn walk(&self, f: &mut dyn FnMut(u8, u32)) {
        for x in &self.n {
            f(x[0] as u8, x[0] >> 8)
        }
    }
    fn count(&self) -> usize {
        self.n.len()
    }
    fn bytes(&self) -> usize {
        self.n.len() * 8
    }
}

/// Zig's shape: a node names its first two children by index, longer lists go to a side array.
#[cfg(feature = "indexed")]
pub struct Indexed {
    /// kind | token << 8, then two children, or start and end in `extra`.
    n: Vec<[u32; 3]>,
    extra: Vec<u32>,
    /// Finished nodes that have no parent yet.
    open: Vec<u32>,
}
#[cfg(feature = "indexed")]
const NONE: u32 = u32::MAX;
#[cfg(feature = "indexed")]
impl Build for Indexed {
    type Mark = usize;
    fn new(tokens: usize) -> Indexed {
        Indexed { n: Vec::with_capacity(tokens + tokens / 4 + 16), extra: Vec::with_capacity(tokens / 2 + 16), open: Vec::with_capacity(256) }
    }
    #[inline(always)]
    fn mark(&self) -> usize {
        self.open.len()
    }
    #[inline(always)]
    fn leaf(&mut self, kind: u8, tok: usize) {
        self.open.push(self.n.len() as u32);
        self.n.push([kind as u32 | (tok as u32) << 8, NONE, NONE]);
    }
    #[inline(always)]
    fn node(&mut self, kind: u8, tok: usize, m: usize) {
        let kids = self.open.get(m..).unwrap_or(&[]);
        let (a, b) = match *kids {
            [] => (NONE, NONE),
            [a] => (a, NONE),
            [a, b] => (a, b),
            _ => {
                let s = self.extra.len() as u32;
                self.extra.extend_from_slice(kids);
                (s | 1 << 31, self.extra.len() as u32)
            }
        };
        self.open.truncate(m);
        self.open.push(self.n.len() as u32);
        self.n.push([kind as u32 | (tok as u32) << 8, a, b]);
    }
    #[inline(always)]
    fn retag(&mut self, kind: u8) {
        if let Some(l) = self.n.last_mut() {
            l[0] = l[0] & !0xff | kind as u32
        }
    }
    #[inline(always)]
    fn top(&self) -> u8 {
        self.n.last().map_or(Error, |l| l[0] as u8)
    }
    fn walk(&self, f: &mut dyn FnMut(u8, u32)) {
        fn go(t: &Indexed, i: u32, f: &mut dyn FnMut(u8, u32)) {
            let Some(&[k, a, b]) = t.n.get(i as usize) else { return };
            if a != NONE && a >> 31 == 1 {
                for c in t.extra.get((a & !(1 << 31)) as usize..b as usize).unwrap_or(&[]) {
                    go(t, *c, f)
                }
            } else {
                if a != NONE {
                    go(t, a, f)
                }
                if b != NONE {
                    go(t, b, f)
                }
            }
            f(k as u8, k >> 8)
        }
        for r in &self.open {
            go(self, *r, f)
        }
    }
    fn count(&self) -> usize {
        self.n.len()
    }
    fn bytes(&self) -> usize {
        self.n.len() * 12 + self.extra.len() * 4
    }
}

/// The usual design: every node is its own allocation, linked by pointers.
#[cfg(feature = "boxed")]
pub enum Node {
    Leaf(u8, u32),
    One(u8, u32, Box<Node>),
    Two(u8, u32, Box<Node>, Box<Node>),
    Many(u8, u32, Vec<Node>),
}
#[cfg(feature = "boxed")]
pub struct Boxed {
    open: Vec<Node>,
    n: usize,
    last: u8,
}
#[cfg(feature = "boxed")]
impl Build for Boxed {
    type Mark = usize;
    fn new(_: usize) -> Boxed {
        Boxed { open: Vec::with_capacity(256), n: 0, last: Error }
    }
    #[inline(always)]
    fn mark(&self) -> usize {
        self.open.len()
    }
    #[inline(always)]
    fn leaf(&mut self, kind: u8, tok: usize) {
        self.n += 1;
        self.last = kind;
        self.open.push(Node::Leaf(kind, tok as u32))
    }
    #[inline(always)]
    fn node(&mut self, kind: u8, tok: usize, m: usize) {
        self.n += 1;
        self.last = kind;
        let t = tok as u32;
        let x = match self.open.len().wrapping_sub(m) {
            0 => Node::Leaf(kind, t),
            1 => match self.open.pop() {
                Some(a) => Node::One(kind, t, Box::new(a)),
                None => Node::Leaf(kind, t),
            },
            2 => match (self.open.pop(), self.open.pop()) {
                (Some(b), Some(a)) => Node::Two(kind, t, Box::new(a), Box::new(b)),
                _ => Node::Leaf(kind, t),
            },
            _ => Node::Many(kind, t, self.open.drain(m.min(self.open.len())..).collect()),
        };
        self.open.push(x)
    }
    fn retag(&mut self, kind: u8) {
        self.last = kind;
        if let Some(Node::Leaf(k, _) | Node::One(k, ..) | Node::Two(k, ..) | Node::Many(k, ..)) = self.open.last_mut() {
            *k = kind
        }
    }
    fn top(&self) -> u8 {
        self.last
    }
    fn walk(&self, f: &mut dyn FnMut(u8, u32)) {
        fn go(n: &Node, f: &mut dyn FnMut(u8, u32)) {
            match n {
                Node::Leaf(k, t) => f(*k, *t),
                Node::One(k, t, a) => {
                    go(a, f);
                    f(*k, *t)
                }
                Node::Two(k, t, a, b) => {
                    go(a, f);
                    go(b, f);
                    f(*k, *t)
                }
                Node::Many(k, t, v) => {
                    for c in v {
                        go(c, f)
                    }
                    f(*k, *t)
                }
            }
        }
        for r in &self.open {
            go(r, f)
        }
    }
    fn count(&self) -> usize {
        self.n
    }
    fn bytes(&self) -> usize {
        fn go(n: &Node) -> usize {
            match n {
                Node::Leaf(..) => 0,
                Node::One(_, _, a) => size_of::<Node>() + go(a),
                Node::Two(_, _, a, b) => 2 * size_of::<Node>() + go(a) + go(b),
                Node::Many(_, _, v) => v.capacity() * size_of::<Node>() + v.iter().map(go).sum::<usize>(),
            }
        }
        self.open.iter().map(|n| size_of::<Node>() + go(n)).sum()
    }
}
