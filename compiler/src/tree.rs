//! The syntax tree: one array in postorder. A node is `kind | token << 8`, then the number of nodes in
//! its subtree, itself included. Its last child is the node before it.
use alloc::vec::Vec;

macro_rules! nodes {
    ($($n:ident)*) => { nodes!(@ 0u8; $($n)*); };
    (@ $i:expr; $h:ident $($t:ident)*) => { #[allow(non_upper_case_globals)] pub const $h: u8 = $i; nodes!(@ $i + 1; $($t)*); };
    (@ $i:expr;) => {};
}
nodes! {
    // Declarations
    Unit Package Import ImportStatic ImportStar ImportStaticStar ImportModule
    Mods Anno AnnoPair Class Interface Enum Record AnnoType
    TypeParams TypeParam Extends Implements Permits Body EnumConst
    Field RecField Method Ctor RecGet RecCtor CompactCtor Init StaticInit AnnoMethod
    Params Param VarParam Receiver Throws VarDecl Dims
    // Types. `TyOwn` is the class around it, for the constants of an enum.
    TyPrim TyVoid TyOwn TyName TyQual TyArgs TyArray Wild WildExt WildSup TyInter TyUnion Diamond
    // Statements. The *Mark leaves sit between children so that a consumer reading the array once,
    // in order, sees where a condition ends or a loop begins.
    BlockMark Block LocalVar LocalClass ExprStmt Empty
    ThenMark ElseMark If LoopMark BodyMark While Do For ForUpdate ForNone ForEach
    Return ReturnVoid Break Continue Throw Try Catch Finally Resource Sync
    Switch SwitchExpr SwitchMark CaseMark CaseGroup CaseArrow CaseDefault Guard Label Assert Yield
    TypePat RecPat AnyPat
    // Expressions
    Name NameLv LitInt LitLong LitFloat LitDouble LitChar LitStr LitText LitTrue LitFalse LitNull
    This Super FieldGet Index Args Call New NewArray DimExpr ArrayInit
    Unary PreInc PostInc Binary BinShr BinUshr BinGe AndMark OrMark And Or CondMark CondElse Cond
    Assign AssignOp Cast InstanceOf Lambda LambdaMark MethodRef NewRef ClassLit
    Error
}

#[derive(Default)]
pub struct Tree {
    pub n: Vec<[u32; 2]>,
    /// For a parenthesized expression, the token of its outermost opening parenthesis plus 1.
    pub paren: Vec<u32>,
}
impl Tree {
    #[inline(always)]
    pub fn len(&self) -> usize {
        self.n.len()
    }
    #[inline(always)]
    pub fn leaf(&mut self, kind: u8, tok: usize) {
        self.n.push([kind as u32 | (tok as u32) << 8, 1]);
        self.paren.push(0);
    }
    /// A node whose children are everything added since `from`.
    #[inline(always)]
    pub fn node(&mut self, kind: u8, tok: usize, from: usize) {
        self.n.push([kind as u32 | (tok as u32) << 8, (self.n.len() - from) as u32 + 1]);
        self.paren.push(0);
    }
    #[inline(always)]
    pub fn mark_paren(&mut self, n: usize, tok: usize) {
        if let Some(p) = self.paren.get_mut(n) {
            *p = tok as u32 + 1
        }
    }
    #[inline(always)]
    pub fn open_paren(&self, n: usize) -> Option<usize> {
        self.paren.get(n).copied().filter(|p| *p != 0).map(|p| p as usize - 1)
    }
    pub fn pop(&mut self) {
        self.n.pop();
        self.paren.pop();
    }
    /// Adds a copy of the subtree that ends with `n`.
    pub fn copy(&mut self, n: usize) {
        for i in n + 1 - self.size(n)..=n {
            self.n.push(self.n[i]);
            self.paren.push(self.paren[i])
        }
    }
    /// Changes the kind of the node added last.
    #[inline(always)]
    pub fn retag(&mut self, kind: u8) {
        if let Some(l) = self.n.last_mut() {
            l[0] = l[0] & !0xff | kind as u32
        }
    }
    #[inline(always)]
    pub fn top(&self) -> u8 {
        self.n.last().map_or(Error, |l| l[0] as u8)
    }
    #[inline(always)]
    pub fn kind(&self, n: usize) -> u8 {
        match self.n.get(n) {
            Some(x) => x[0] as u8,
            None => Error,
        }
    }
    #[inline(always)]
    pub fn tok(&self, n: usize) -> usize {
        match self.n.get(n) {
            Some(x) => (x[0] >> 8) as usize,
            None => 0,
        }
    }
    #[inline(always)]
    pub fn size(&self, n: usize) -> usize {
        self.n[n][1] as usize
    }
    /// Pushes the children of `n` onto `to`, first child first.
    pub fn children(&self, n: usize, to: &mut Vec<usize>) {
        let from = to.len();
        let first = n + 1 - self.size(n);
        let mut c = n;
        while c > first {
            c -= 1;
            to.push(c);
            c = c + 1 - self.size(c);
        }
        to[from..].reverse();
    }
    /// The first child of `n`.
    pub fn before_all(&self, n: usize) -> usize {
        let first = n + 1 - self.size(n);
        let mut c = n - 1;
        while c + 1 - self.size(c) > first {
            c = self.before(c)
        }
        c
    }
    /// The last child of `n`, or the one before the subtree at `next`.
    #[inline(always)]
    pub fn before(&self, next: usize) -> usize {
        next - self.size(next)
    }
}
