//! Tokens to a tree. Recursive descent with a depth limit; left-leaning chains (`a + b + c`, `a.b().c()`,
//! `else if`) are loops, so ordinary long code never gets deep.
//!
//! The first error is stored and the cursor jumps to the end of the file. Every loop stops there, so no
//! function has to return a `Result` and no call has to test one.
use crate::errors::Error as E;
use crate::lex::*;
use crate::tok::*;
use crate::tree::*;
use alloc::vec::Vec;

const MAX_DEPTH: u32 = 256;

const PRIM: u8 = 1;
const MODIFIER: u8 = 2;
/// Starts an operand that cannot also continue a binary expression, so `(X)` before it is a cast.
const OPERAND: u8 = 4;
const LITERAL: u8 = 8;
const IN_TYPE_ARGS: u8 = 16;
const fn flags() -> [u8; 256] {
    let mut t = [0u8; 256];
    macro_rules! set { ($f:expr; $($k:ident)*) => { $(t[$k as usize] |= $f;)* } }
    set!(PRIM | OPERAND | IN_TYPE_ARGS; BOOLEAN BYTE CHAR DOUBLE FLOAT INT LONG SHORT);
    set!(MODIFIER; ABSTRACT FINAL NATIVE PRIVATE PROTECTED PUBLIC STATIC STRICTFP SYNCHRONIZED TRANSIENT VOLATILE DEFAULT);
    set!(LITERAL | OPERAND; INTLIT LONGLIT FLOATLIT DOUBLELIT CHARLIT STRLIT TEXTBLOCK TRUE FALSE NULL);
    set!(OPERAND; IDENT ENUM UNDERSCORE LPAREN BANG TILDE THIS SUPER NEW SWITCH VOID);
    set!(IN_TYPE_ARGS; IDENT DOT COMMA QUESTION EXTENDS SUPER AMP AT);
    t
}
static FLAGS: [u8; 256] = flags();
const SHIFT: u8 = 8;
/// Precedence of binary operators, 0 for everything else. `>` is handled apart.
const fn precs() -> [u8; 256] {
    let mut t = [0u8; 256];
    macro_rules! set { ($f:expr; $($k:ident)*) => { $(t[$k as usize] = $f;)* } }
    set!(1; OROR);
    set!(2; ANDAND);
    set!(3; BAR);
    set!(4; CARET);
    set!(5; AMP);
    set!(6; EQ NE);
    set!(7; LT GT LE INSTANCEOF);
    set!(SHIFT; SHL);
    set!(9; PLUS MINUS);
    set!(10; STAR SLASH PERCENT);
    t
}
static PREC: [u8; 256] = precs();

#[derive(Clone, Copy, PartialEq)]
pub enum Ctx {
    Top,
    Class,
    Interface,
    Record,
}

#[derive(Clone, Copy, PartialEq)]
enum Paren {
    Value,
    Cast,
    /// The parameters of a lambda without types.
    Names,
    /// And with types, or none at all.
    Params,
}

struct P<'a> {
    src: &'a [u8],
    identifiers: &'a [u8],
    t: &'a mut Toks,
    b: &'a mut Tree,
    i: usize,
    k: u8,
    first: usize,
    eof: usize,
    depth: u32,
    err: Option<(E, u32, usize)>,
    invalid_yield: Option<u32>,
    /// First token of the current expression statement.
    start: usize,
    /// Name of the class whose body is being read; only its constructors have no result type.
    class: u32,
    /// The parameters of the record around.
    header: usize,
    /// Inside a case label or guard, where `->` ends the label instead of making a lambda.
    label: bool,
    /// Can `<>` stand here?
    diamond: bool,
    /// In a method or constructor parameter, where `Outer.this` may be a receiver.
    receiver_ok: bool,
    /// Every `<` before this token index already knows its partner.
    angles: usize,
    stack: Vec<u32>,
    /// The last `(` that was looked into, and what it starts.
    paren: (usize, Paren),
    marks: Vec<(usize, usize)>,
}

/// Parses the file whose tokens start at `first` and end at the end-of-file token `eof`. The tree gets one
/// more `Unit`. The error, if any, is the first one, with its position, the last token read and the position of a trailing invalid yield diagnostic.
pub fn parse(src: &[u8], identifiers: &[u8], t: &mut Toks, b: &mut Tree, first: usize, eof: usize) -> Option<(E, u32, usize, Option<u32>)> {
    let k = t.kind(first);
    let mut p = P {
        src,
        identifiers,
        t,
        b,
        i: first,
        k,
        first,
        eof,
        depth: 0,
        err: None,
        invalid_yield: None,
        start: 0,
        class: u32::MAX,
        header: 0,
        label: false,
        diamond: false,
        receiver_ok: false,
        angles: first,
        stack: Vec::new(),
        paren: (usize::MAX, Paren::Value),
        marks: Vec::new(),
    };
    p.unit();
    p.err.map(|(e, pos, at)| (e, pos, at, p.invalid_yield))
}

impl P<'_> {
    #[inline(always)]
    fn bump(&mut self) {
        self.i += 1;
        self.k = self.t.kind(self.i);
    }
    #[inline(always)]
    fn peek(&self, n: usize) -> u8 {
        self.t.kind(self.i + n)
    }
    #[inline(always)]
    fn eat(&mut self, k: u8) -> bool {
        let y = self.k == k;
        if y {
            self.bump()
        }
        y
    }
    #[inline(always)]
    fn want(&mut self, k: u8) {
        self.want_or(k, E::Expected)
    }
    #[inline(always)]
    fn want_or(&mut self, k: u8, e: E) {
        if self.k == k {
            self.bump()
        } else if k == IDENT {
            self.no_name()
        } else {
            self.missing(e)
        }
    }
    /// Something should have followed the previous token; that is where `javac` points.
    #[cold]
    #[inline(never)]
    fn missing(&mut self, e: E) {
        let at = if self.i > self.first {
            token_end(self.src, self.t.pos(self.i - 1) as usize, self.t.kind(self.i - 1), self.identifiers) as u32
        } else {
            self.t.pos(self.i)
        };
        self.stop(if self.k == EOF { E::PrematureEof } else { e }, at)
    }
    /// The current token cannot stand here.
    #[cold]
    #[inline(never)]
    fn fail(&mut self, e: E) {
        let e = if self.k == UNDERSCORE && matches!(e, E::StartOfExpr | E::StartOfType) {
            E::UnderscoreUse
        } else {
            e
        };
        if self.k == EOF && matches!(e, E::StartOfExpr | E::StartOfType) {
            self.stop(E::PrematureEof, self.t.pos(self.i))
        } else if self.k == EOF {
            self.missing(e)
        } else {
            self.stop(e, self.t.pos(self.i))
        }
    }
    #[cold]
    #[inline(never)]
    fn stop(&mut self, e: E, at: u32) {
        self.err.get_or_insert((e, at, self.i));
        self.i = self.eof;
        self.k = EOF;
    }
    #[inline(always)]
    fn enter(&mut self) -> bool {
        self.depth += 1;
        if self.depth > MAX_DEPTH {
            self.depth -= 1;
            self.fail(E::TooDeep);
            return false;
        }
        true
    }
    #[inline(always)]
    fn leave(&mut self) {
        self.depth -= 1
    }
    #[inline(always)]
    fn flag(&self, f: u8) -> bool {
        FLAGS[self.k as usize] & f != 0
    }
    /// The current token is this contextual word.
    #[inline(always)]
    fn word(&self, w: u32) -> bool {
        self.k == IDENT && self.t.val(self.i) == w
    }
    fn word_at(&self, i: usize, w: u32) -> bool {
        self.t.kind(i) == IDENT && self.t.val(i) == w
    }
    /// A declared name; `_` is allowed and the checker decides where.
    fn name(&mut self) -> usize {
        let i = self.i;
        if self.k != UNDERSCORE {
            self.want(IDENT)
        } else if self.peek(1) == LBRACK {
            self.fail(E::UnderscoreArray)
        } else {
            self.bump()
        }
        i
    }
    /// There is no name where one must be.
    #[cold]
    #[inline(never)]
    fn no_name(&mut self) {
        match self.k {
            THIS => self.fail(E::ThisAsIdentifier),
            UNDERSCORE => self.fail(E::UnderscoreUse),
            ENUM => self.fail(E::EnumAsIdentifier),
            ASSERT => self.fail(E::AssertAsIdentifier),
            _ => self.missing(E::Expected),
        }
    }
    /// Is everything since the node `m` a name like `a.b`?
    fn dotted_name(&self, m: usize) -> bool {
        (m..self.b.len()).all(|n| matches!(self.b.kind(n), Name | FieldGet | TyName | TyQual | TyArgs)) && self.b.open_paren(self.b.len() - 1).is_none()
    }
    #[inline(always)]
    fn node(&mut self, k: u8, t: usize, m: usize) {
        self.b.node(k, t, m)
    }
    #[inline(always)]
    fn leaf(&mut self, k: u8) {
        self.b.leaf(k, self.i)
    }

    // ---- lookahead ----

    /// Index after the annotations that start at token `i`. `@interface` is not one.
    fn after_annotations(&self, mut i: usize) -> usize {
        while self.t.kind(i) == AT && self.t.kind(i + 1) == IDENT {
            i = self.after_name(i + 1);
            if self.t.kind(i) == LPAREN {
                let c = self.t.val(i) as usize;
                if c == 0 {
                    return i;
                }
                i = c + 1
            }
        }
        i
    }
    /// Index after `a.b.c` starting at `i`.
    #[inline(always)]
    fn after_name(&self, i: usize) -> usize {
        let mut i = i + 1;
        while self.t.kind(i) == DOT && self.t.kind(i + 1) == IDENT {
            i += 2
        }
        i
    }
    fn after_dims(&self, mut i: usize) -> usize {
        while self.t.kind(i) == LBRACK && self.t.kind(i + 1) == RBRACK {
            i += 2
        }
        i
    }
    /// Index of the `>` that closes the `<` at `j` if what is between can be type arguments, else 0.
    /// Each token is looked at once in the whole file: a scan stores the partner of every `<` it passes.
    fn close_angle(&mut self, j: usize) -> usize {
        if j < self.angles {
            return self.t.val(j) as usize;
        }
        self.stack.clear();
        let mut i = j;
        loop {
            let k = self.t.kind(i);
            if k == LT {
                self.stack.push(i as u32)
            } else if k == GT {
                if let Some(l) = self.stack.pop() {
                    self.t.set_val(l as usize, i as u32)
                }
                if self.stack.is_empty() {
                    self.angles = i + 1;
                    return i;
                }
            } else if k == LBRACK && self.t.kind(i + 1) == RBRACK {
                i += 1
            } else if FLAGS[k as usize] & IN_TYPE_ARGS == 0 {
                self.angles = i;
                return 0;
            }
            i += 1;
        }
    }
    /// At a name: is it the type of a declaration (`T x`, `T<..> x`, `T[] x`)?
    /// `a < b` alone is not a statement, so a `<` settles it.
    fn declares(&self) -> bool {
        let i = self.after_name(self.i);
        match self.t.kind(i) {
            IDENT | UNDERSCORE | ENUM | ASSERT | LT | AT => true,
            DOT => self.t.kind(i + 1) == AT,
            LBRACK => {
                let j = self.after_dims(i);
                j > i && matches!(self.t.kind(j), IDENT | UNDERSCORE | ENUM | ASSERT | AT)
            }
            _ => false,
        }
    }
    /// At a name inside an expression: is it a type followed by `::` or `.class`?
    fn type_in_expr(&mut self) -> bool {
        let mut i = self.after_name(self.i);
        if self.t.kind(i) == LT {
            let c = self.close_angle(i);
            if c == 0 {
                return false;
            }
            i = c + 1;
            // `A<B>.C::new` continues a type; nothing else has `.` after `>`.
            return matches!(self.t.kind(i), COLONCOLON | DOT) || self.t.kind(i) == LBRACK && self.t.kind(i + 1) == RBRACK;
        }
        self.t.kind(i) == LBRACK && self.t.kind(i + 1) == RBRACK
    }
    /// Does a lambda start here?
    #[inline(always)]
    fn lambda_ahead(&mut self) -> bool {
        match self.k {
            IDENT | UNDERSCORE => self.peek(1) == ARROW && !self.label,
            LPAREN => matches!(self.paren_ahead(), Paren::Names | Paren::Params),
            _ => false,
        }
    }
    /// What `(` starts, as `javac` decides it: by the tokens up to the first one that settles it.
    fn paren_ahead(&mut self) -> Paren {
        if self.paren.0 == self.i {
            return self.paren.1;
        }
        let found = self.look_inside();
        self.paren = (self.i, found);
        found
    }
    fn look_inside(&mut self) -> Paren {
        let name = |k: u8| matches!(k, IDENT | UNDERSCORE | ENUM | ASSERT);
        let mut i = self.i + 1;
        if self.t.kind(i) == RPAREN {
            return Paren::Params;
        }
        // What it is if nothing settles it, and whether the last part can only be a type.
        let mut other = Paren::Value;
        let mut a_type = false;
        let mut noted = false;
        loop {
            let k = self.t.kind(i);
            let next = self.t.kind(i + 1);
            match k {
                IDENT | UNDERSCORE => {
                    if name(next) {
                        return Paren::Params;
                    }
                    if next == RPAREN && self.t.kind(i + 2) == ARROW && !self.label && !noted {
                        return Paren::Names;
                    }
                    if next == COMMA && !noted {
                        other = Paren::Names
                    }
                    a_type = false;
                }
                LBRACK if next == RBRACK => {
                    let after = self.t.kind(i + 2);
                    if name(after) {
                        return Paren::Params;
                    }
                    if matches!(after, RPAREN | AMP) {
                        return Paren::Cast;
                    }
                    a_type = true;
                    i += 1;
                }
                LT => match self.close_angle(i) {
                    0 => return other,
                    c => {
                        let after = self.t.kind(c + 1);
                        if matches!(after, RPAREN | AMP) {
                            return Paren::Cast;
                        }
                        let end = self.t.kind(c + 2);
                        if after == ELLIPSIS || name(after) && (end == COMMA || end == RPAREN && self.t.kind(c + 3) == ARROW) {
                            return Paren::Params;
                        }
                        a_type = true;
                        i = c;
                    }
                },
                COMMA => a_type = true,
                QUESTION if matches!(next, EXTENDS | SUPER) => a_type = true,
                DOT | AMP | QUESTION | EXTENDS | SUPER => {}
                AT => {
                    let after = self.after_annotations(i);
                    if after == i {
                        return other;
                    }
                    a_type = true;
                    noted = true;
                    i = after - 1;
                }
                FINAL | ELLIPSIS => return Paren::Params,
                LPAREN | LBRACK => return Paren::Value,
                RPAREN => return if a_type || FLAGS[next as usize] & OPERAND != 0 { Paren::Cast } else { other },
                _ if k == VOID || FLAGS[k as usize] & PRIM != 0 => {
                    if next == RPAREN {
                        return Paren::Cast;
                    }
                    if name(next) {
                        return Paren::Params;
                    }
                }
                _ => return other,
            }
            i += 1
        }
    }
    /// In a case label: does a pattern start here, not a constant? Like `javac`, it looks for the first tokens that only
    /// a pattern has, also behind the parentheses of a call.
    fn pattern_ahead(&mut self) -> bool {
        let name = |k: u8| matches!(k, IDENT | UNDERSCORE);
        let mut i = self.i;
        let mut depth = 0;
        // Many labels of one `case` must not all look at all others.
        while i < self.i + 4096 {
            let next = self.t.kind(i + 1);
            match self.t.kind(i) {
                IDENT if name(next) || depth == 0 && next == COMMA => return name(next),
                FINAL | AT | UNDERSCORE => return true,
                IDENT | DOT | COMMA => {}
                LT => {
                    let c = self.close_angle(i);
                    let after = self.t.kind(c + 1);
                    if c == 0 || name(after) || matches!(after, DOT | LPAREN) {
                        return c > 0;
                    }
                    i = c
                }
                LBRACK if next == RBRACK => {
                    i += 1;
                    if name(self.t.kind(i + 1)) {
                        return true;
                    }
                }
                LPAREN if next == RPAREN => return true,
                LPAREN => depth += 1,
                RPAREN => {
                    depth -= 1;
                    if depth == 0 && self.word_at(i + 1, W_WHEN) {
                        return true;
                    }
                }
                k if FLAGS[k as usize] & PRIM != 0 => {
                    if name(next) {
                        return true;
                    }
                }
                _ => return false,
            }
            i += 1
        }
        false
    }
    /// `sealed` or `non-sealed` used as a modifier; returns its length in tokens.
    fn sealed_ahead(&self) -> usize {
        let i = self.i;
        let n = if self.word(W_SEALED) {
            1
        } else if self.word(W_NON) && self.peek(1) == MINUS && self.word_at(i + 2, W_SEALED) && self.t.pos(i + 2) == self.t.pos(i) + 4 {
            3
        } else {
            return 0;
        };
        let k = self.peek(n);
        let next = matches!(k, CLASS | INTERFACE | ENUM)
            || FLAGS[k as usize] & MODIFIER != 0
            || k == AT && n == 3
            || k == IDENT && matches!(self.t.val(i + n), W_NON | W_SEALED);
        if next { n } else { 0 }
    }
    fn record_ahead(&self) -> bool {
        self.word(W_RECORD) && self.peek(1) == IDENT
    }
    /// The current token is a word that cannot name a type.
    fn restricted(&self) -> bool {
        self.k == IDENT && matches!(self.t.val(self.i), W_VAR | W_YIELD | W_RECORD | W_SEALED | W_PERMITS)
    }

    // ---- declarations ----

    fn unit(&mut self) {
        let m = self.b.len();
        if self.t.kind(self.after_annotations(self.i)) == PACKAGE {
            self.modifiers();
            self.bump();
            self.leaf(Package);
            self.dotted();
            self.want(SEMI);
        }
        while self.k == IMPORT || self.k == SEMI {
            if self.eat(SEMI) {
                continue;
            }
            self.bump();
            let stat = self.eat(STATIC);
            if !stat && self.word(W_MODULE) && self.peek(1) == IDENT {
                self.bump();
                self.leaf(ImportModule);
                self.dotted();
            } else {
                let j = self.after_name(self.i);
                let star = self.t.kind(j) == DOT && self.t.kind(j + 1) == STAR;
                self.leaf(match (stat, star) {
                    (false, false) => Import,
                    (false, true) => ImportStar,
                    (true, false) => ImportStatic,
                    (true, true) => ImportStaticStar,
                });
                self.dotted();
                if star {
                    self.bump();
                    self.bump();
                }
            }
            self.want(SEMI);
        }
        let j = self.after_annotations(self.i);
        let j = j + usize::from(self.word_at(j, W_MODULE + 1));
        if self.word_at(j, W_MODULE) && self.t.kind(self.after_name(j + 1)) == LBRACE {
            self.stop(E::ModuleDecl, self.t.pos(j))
        }
        while self.k != EOF {
            if !self.eat(SEMI) {
                self.member(Ctx::Top)
            }
        }
        self.node(Unit, self.first, m);
    }
    fn dotted(&mut self) {
        self.want(IDENT);
        while self.k == DOT && self.peek(1) != STAR {
            self.bump();
            self.want(IDENT);
        }
    }
    /// Annotations become nodes; the plain modifiers become one leaf at the first of them, and the
    /// checker reads the words from the token array.
    fn modifiers(&mut self) {
        let from = self.i;
        let mut first = usize::MAX;
        let mut seen = 0u64;
        loop {
            if self.flag(MODIFIER) {
                // `default` in a switch body never gets here.
                if seen & 1 << self.k != 0 {
                    return self.fail(E::RepeatedModifier);
                }
                seen |= 1 << self.k;
                first = first.min(self.i);
                self.bump();
            } else if self.k == AT && self.peek(1) != INTERFACE {
                self.annotation()
            } else if self.k == IDENT {
                let n = self.sealed_ahead();
                if n == 0 {
                    break;
                }
                first = first.min(self.i);
                // `javac` puts the error at the word `sealed` of `non-sealed`.
                for _ in 1..n {
                    self.bump()
                }
                let bit = if n == 1 { crate::declare::SEALED } else { crate::declare::OPEN };
                if seen & bit != 0 {
                    return self.fail(E::RepeatedModifier);
                }
                seen |= bit;
                self.bump()
            } else {
                break;
            }
        }
        if self.k == EOF && self.i > from {
            self.stop(E::PrematureEof, self.t.pos(self.i))
        }
        if first != usize::MAX {
            self.b.leaf(Mods, first)
        }
    }
    /// The modifiers of a parameter or of a variable of a pattern.
    fn only_final(&mut self) {
        let from = self.i;
        self.modifiers();
        if (from..self.i).any(|i| self.t.kind(i) != FINAL && FLAGS[self.t.kind(i) as usize] & MODIFIER != 0) {
            self.fail(E::ModifierHere)
        }
    }
    fn annotations(&mut self) {
        while self.k == AT {
            self.annotation()
        }
    }
    fn annotation(&mut self) {
        let m = self.b.len();
        let at = self.i;
        self.bump();
        if self.k != IDENT {
            return self.want(IDENT);
        }
        self.leaf(TyName);
        self.bump();
        while self.k == DOT && self.peek(1) != STAR {
            self.bump();
            let t = self.i;
            self.want(IDENT);
            self.node(TyQual, t, m);
        }
        if self.eat(LPAREN) {
            while self.k != RPAREN && self.k != EOF {
                if self.k == IDENT && self.peek(1) == ASSIGN {
                    let p = self.b.len();
                    let t = self.i;
                    self.bump();
                    self.bump();
                    self.element();
                    self.node(AnnoPair, t, p);
                } else {
                    self.element()
                }
                if !self.eat(COMMA) {
                    break;
                }
            }
            self.want(RPAREN);
        }
        self.node(Anno, at, m);
    }
    fn element(&mut self) {
        if !self.enter() {
            return;
        }
        match self.k {
            AT => self.annotation(),
            LBRACE => {
                let m = self.b.len();
                let t = self.i;
                self.bump();
                while self.k != RBRACE && self.k != EOF {
                    self.element();
                    if !self.eat(COMMA) {
                        break;
                    }
                }
                self.want(RBRACE);
                self.node(ArrayInit, t, m);
            }
            _ => self.ternary(),
        }
        self.leave();
    }

    fn member(&mut self, ctx: Ctx) {
        let m = self.b.len();
        if ctx != Ctx::Top {
            let t = self.i;
            // `javac` does not mind `default` here.
            let (one, two) = (self.k, self.peek(1));
            let words = match (one, two) {
                (STATIC | DEFAULT, LBRACE) => 1,
                (STATIC, DEFAULT) | (DEFAULT, STATIC) if self.peek(2) == LBRACE => 2,
                _ => 0,
            };
            let stat = words > 0 && (one == STATIC || two == STATIC);
            for _ in 0..words {
                self.bump()
            }
            if self.k == LBRACE {
                if ctx == Ctx::Interface {
                    self.fail(E::InitializerHere)
                }
                if ctx == Ctx::Record && !stat {
                    self.fail(E::RecordInit)
                }
                self.block();
                return self.node(if stat { StaticInit } else { Init }, t, m);
            }
        }
        let mods = self.i;
        self.modifiers();
        if self.k == IDENT && self.word(W_SEALED) && self.peek(1) == AT && self.peek(2) == INTERFACE {
            return self.fail(E::Member);
        }
        if self.type_decl(m) {
            return;
        }
        let start = self.i;
        if self.k == LT {
            self.type_params();
            self.annotations();
        }
        if ctx != Ctx::Top && self.k == IDENT && self.peek(1) == LPAREN {
            let t = self.i;
            if self.restricted() {
                return self.fail(E::RestrictedHere);
            }
            if ctx == Ctx::Interface {
                self.bump();
                return self.missing(E::Expected);
            }
            if self.t.val(t) != self.class {
                return self.fail(E::MethodName);
            }
            self.bump();
            self.params(false, false);
            self.throws();
            if self.k == LBRACE {
                self.block()
            } else {
                self.want_or(SEMI, E::Expected2)
            }
            return self.node(Ctor, t, m);
        }
        if ctx == Ctx::Record && self.k == IDENT && matches!(self.peek(1), LBRACE | THROWS) {
            let t = self.i;
            if self.t.val(t) != self.class {
                return self.fail(E::MethodName);
            }
            self.bump();
            self.throws();
            self.b.copy(self.header);
            self.block();
            // At its end it gives the fields their values.
            let block = self.b.len() - 1;
            if self.err.is_none() {
                let from = block + 1 - self.b.size(block);
                let tok = self.b.tok(block);
                self.b.pop();
                self.set_components();
                self.node(Block, tok, from)
            }
            return self.node(CompactCtor, t, m);
        }
        if self.k == VOID {
            self.leaf(TyVoid);
            self.bump();
        } else if self.k == IDENT || self.k == AT || self.flag(PRIM) {
            if self.k == IDENT && self.peek(1) == LPAREN {
                return self.fail(E::MethodName);
            }
            if ctx == Ctx::Top && self.k == IDENT && self.peek(1) == IDENT && !matches!(self.t.kind(start + 2), LPAREN | ASSIGN | SEMI | COMMA | LBRACK) {
                return self.fail(E::Member);
            }
            self.long_ty()
        } else if matches!(self.k, IF | WHILE | FOR | DO | TRY | SWITCH | RETURN | THROW | BREAK | CONTINUE | ASSERT) {
            // `javac` reads the statement first, and reports what is wrong inside it.
            self.stmt();
            return self.stop(E::StatementHere, self.t.pos(start));
        } else if ctx == Ctx::Top {
            return self.fail(E::Member);
        } else {
            return self.fail(E::StartOfType);
        }
        if ctx == Ctx::Top && (self.k != IDENT || !matches!(self.peek(1), LPAREN | ASSIGN | SEMI | COMMA | LBRACK)) && self.err.is_none() {
            let lone = self.k == EOF && self.t.kind(start) == IDENT;
            return self.stop(if lone { E::PrematureEof } else { E::Member }, self.t.pos(start));
        }
        let void = self.b.top() == TyVoid;
        if self.k == IDENT && self.peek(1) != LPAREN && (void || self.t.kind(start) == LT) {
            self.bump();
            return self.fail(E::Expected);
        }
        if self.k == IDENT && self.peek(1) == LPAREN {
            let t = self.i;
            self.bump();
            self.params(false, false);
            if !void {
                self.dims()
            }
            self.throws();
            let mut kind = Method;
            if self.eat(DEFAULT) {
                self.element();
                kind = AnnoMethod;
            }
            if self.k == LBRACE {
                self.block()
            } else {
                self.want_or(SEMI, E::Expected2)
            }
            self.node(kind, t, m);
        } else {
            let t = self.i;
            self.declarators(0, true, ctx == Ctx::Interface, false);
            self.want(SEMI);
            if ctx == Ctx::Record && !(mods..start).any(|i| self.t.kind(i) == STATIC) {
                self.stop(E::RecordField, self.t.pos(t))
            }
            self.node(Field, t, m);
        }
    }
    /// A class, interface, enum, record or annotation type, after its modifiers.
    fn type_decl(&mut self, m: usize) -> bool {
        let kind = match self.k {
            CLASS => Class,
            INTERFACE => Interface,
            ENUM => Enum,
            AT if self.peek(1) == INTERFACE => {
                self.bump();
                AnnoType
            }
            IDENT if self.record_ahead() => Record,
            _ => return false,
        };
        if !self.enter() {
            return true;
        }
        self.bump();
        let t = self.i;
        if self.restricted() {
            self.fail(E::RestrictedName)
        }
        self.want(IDENT);
        let class = core::mem::replace(&mut self.class, self.t.val(t));
        if self.k == LT {
            if kind == Enum && self.peek(1) == GT {
                self.fail(E::EnumCantBeGeneric)
            }
            let first = self.i + 1;
            self.type_params();
            if kind == Enum {
                self.stop(E::EnumCantBeGeneric, self.t.pos(first))
            }
        }
        let around = self.header;
        if kind == Record {
            self.params(false, true);
            self.header = self.b.len() - 1;
        }
        if self.k == EXTENDS && kind == Enum {
            self.missing(E::Expected)
        }
        if self.k == EXTENDS {
            if kind == Record {
                self.missing(E::Expected);
            } else {
                self.types(Extends, if kind == Interface { COMMA } else { EOF })
            }
        }
        if self.k == IMPLEMENTS && kind != Interface {
            self.types(Implements, COMMA)
        }
        if self.word(W_PERMITS) {
            if kind == Enum {
                self.missing(E::Expected)
            }
            let from = if m < self.b.len() { self.b.tok(m).min(t) } else { t };
            if !(from..t).any(|i| self.word_at(i, W_SEALED) && (i == 0 || self.t.kind(i - 1) != MINUS)) {
                self.fail(E::InvalidPermits)
            }
            self.types(Permits, COMMA)
        }
        self.body(kind);
        self.class = class;
        self.header = around;
        self.node(kind, t, m);
        self.leave();
        true
    }
    /// The name and the type of each component of the record around, and whether it takes any number of values.
    fn components(&self) -> Vec<(usize, usize, bool)> {
        let mut all = Vec::new();
        self.b.children(self.header, &mut all);
        let part = |p: &usize| {
            let mut kids = Vec::new();
            self.b.children(*p, &mut kids);
            let ty = kids.into_iter().find(|k| !matches!(self.b.kind(*k), Mods | Anno));
            ty.map(|ty| (self.b.tok(*p), ty, self.b.kind(*p) == VarParam))
        };
        all.iter().filter_map(part).collect()
    }
    /// `this.x = x;` for each component.
    fn set_components(&mut self) {
        for (t, ..) in self.components() {
            let m = self.b.len();
            self.b.leaf(This, t);
            self.node(FieldGet, t, m);
            self.b.leaf(Name, t);
            self.node(Assign, t, m);
            self.node(ExprStmt, t, m)
        }
    }
    /// What the header of a record stands for: private fields, and methods and a constructor for those that the
    /// program does not write itself; `declare.rs` leaves these out then.
    fn record_members(&mut self, t: usize) {
        let all = self.components();
        for (kind, (t, ty, many)) in [RecField, RecGet].into_iter().flat_map(|k| all.iter().map(move |c| (k, *c))) {
            let m = self.b.len();
            self.b.copy(ty);
            if many {
                self.node(TyArray, t, m)
            }
            if kind == RecField {
                self.b.leaf(VarDecl, t)
            } else {
                self.b.leaf(Params, t);
                let block = self.b.len();
                self.b.leaf(BlockMark, t);
                self.b.leaf(Name, t);
                self.node(Return, t, block + 1);
                self.node(Block, t, block)
            }
            self.node(kind, t, m);
        }
        let m = self.b.len();
        self.b.copy(self.header);
        let block = self.b.len();
        self.b.leaf(BlockMark, t);
        self.set_components();
        self.node(Block, t, block);
        self.node(RecCtor, t, m)
    }
    /// The current token, then a list of types.
    fn types(&mut self, kind: u8, sep: u8) {
        let m = self.b.len();
        let t = self.i;
        self.bump();
        loop {
            if kind == Permits {
                // Only names, without type arguments.
                let mut i = 0;
                while self.peek(i) == IDENT && self.peek(i + 1) == DOT {
                    i += 2
                }
                if self.peek(i) != IDENT || matches!(self.peek(i + 1), LT | LBRACK) {
                    self.i += i + (self.peek(i) == IDENT) as usize;
                    self.missing(E::Expected)
                }
            }
            self.ty();
            if sep == EOF || !self.eat(sep) {
                break;
            }
        }
        self.node(kind, t, m);
    }
    fn body(&mut self, kind: u8) {
        let m = self.b.len();
        let t = self.i;
        self.want(LBRACE);
        if kind == Enum {
            if self.k == COMMA {
                self.bump();
                if self.k != RBRACE {
                    self.want_or(SEMI, E::Expected2)
                }
            } else {
                if !matches!(self.k, IDENT | AT | RBRACE | SEMI) {
                    return self.fail(E::EnumConstantExpected);
                }
                while self.k == IDENT || self.k == AT {
                    let c = self.b.len();
                    self.annotations();
                    let n = self.i;
                    self.want(IDENT);
                    // The constant is a field with the value `new E(...) { ... }`.
                    let v = self.b.len();
                    self.b.leaf(TyOwn, n);
                    if self.k == LPAREN {
                        self.args()
                    } else {
                        self.b.leaf(Args, n)
                    }
                    if self.k == LBRACE {
                        let around = core::mem::replace(&mut self.class, u32::MAX);
                        self.body(Class);
                        self.class = around
                    }
                    self.node(New, n, v);
                    self.node(VarDecl, n, v);
                    self.node(EnumConst, n, c);
                    if !self.eat(COMMA) {
                        break;
                    }
                    if !matches!(self.k, IDENT | AT | RBRACE | SEMI) {
                        return self.fail(E::EnumConstantExpected);
                    }
                }
                if self.k != RBRACE {
                    self.want_or(SEMI, E::Expected3)
                }
            }
        }
        let ctx = match kind {
            Record => Ctx::Record,
            Interface | AnnoType => Ctx::Interface,
            _ => Ctx::Class,
        };
        while self.k != RBRACE && self.k != EOF {
            // In an enum, a name without a type looks like one more constant.
            if kind == Enum && self.k == IDENT && matches!(self.peek(1), LPAREN | LBRACE | SEMI | COMMA) && !(self.t.val(self.i) == self.class && self.peek(1) == LPAREN)
            {
                self.fail(E::ConstantLate)
            }
            if !self.eat(SEMI) {
                self.member(ctx)
            }
        }
        if kind == Record && self.err.is_none() {
            self.record_members(t)
        }
        self.want(RBRACE);
        self.node(Body, t, m);
    }
    fn type_params(&mut self) {
        let m = self.b.len();
        let t = self.i;
        self.bump();
        loop {
            let p = self.b.len();
            self.annotations();
            let n = self.i;
            if self.restricted() {
                self.fail(E::RestrictedName)
            }
            self.want(IDENT);
            if self.k == EXTENDS {
                self.types(Extends, AMP)
            }
            self.node(TypeParam, n, p);
            if !self.eat(COMMA) {
                break;
            }
        }
        self.want(GT);
        self.node(TypeParams, t, m);
    }
    fn params(&mut self, lambda: bool, components: bool) {
        let m = self.b.len();
        let t = self.i;
        self.want(LPAREN);
        // Of a lambda: is there a `var`, and is there another type?
        let mut kinds = [false; 2];
        let mut first = true;
        while self.k != RPAREN && self.k != EOF {
            let p = self.b.len();
            let mut infer = false;
            if lambda && self.k == IDENT && matches!(self.peek(1), COMMA | RPAREN) {
                return self.stop(E::LambdaParameter, self.t.pos(t));
            }
            if components {
                let first = self.i;
                self.modifiers();
                if (p..self.b.len()).any(|n| self.b.kind(n) == Mods) {
                    self.stop(E::ComponentModifier, self.t.pos(first))
                }
            } else {
                self.only_final();
            }
            if self.k == VOID {
                self.leaf(TyVoid);
                self.bump();
            } else if lambda {
                kinds[!self.word(W_VAR) as usize] = true;
                infer = self.word(W_VAR) && self.peek(1) != DOT;
                if infer {
                    self.any_ty()
                } else {
                    self.ty()
                }
                if self.flag(PRIM) {
                    self.missing(E::Expected3)
                }
            } else {
                let old = core::mem::replace(&mut self.receiver_ok, true);
                self.long_ty();
                self.receiver_ok = old
            }
            let mut kind = Param;
            if self.k == AT {
                self.annotations()
            }
            let mut varargs = false;
            if self.eat(ELLIPSIS) {
                kind = VarParam;
                varargs = true
            }
            // `Outer.Inner this` and `Outer Outer.this`
            let j = if self.k == IDENT { self.after_name(self.i) } else { self.i };
            let mut n = self.i;
            if !components && (self.t.kind(j) == THIS || self.t.kind(j) == DOT && self.t.kind(j + 1) == THIS) {
                let qualifier = if self.k == IDENT { Some(self.i) } else { None };
                let no_name = self.k == DOT;
                while self.k != THIS {
                    self.bump()
                }
                let this_tok = self.i;
                n = qualifier.unwrap_or(this_tok);
                self.bump();
                kind = Receiver;
                if varargs {
                    let at = token_end(self.src, self.t.pos(this_tok) as usize, THIS, self.identifiers) as u32;
                    return self.stop(E::VarargsAndReceiver, at);
                }
                if !first {
                    return self.stop(E::ThisAsIdentifier, self.t.pos(this_tok));
                }
                if no_name || lambda {
                    return self.missing(E::Expected);
                }
            } else {
                let array = self.b.top() == TyArray;
                if lambda {
                    _ = self.name()
                } else {
                    self.want(IDENT)
                }
                if infer && kind != VarParam && (array || self.k == LBRACK) || infer && kind == VarParam && self.k != LBRACK {
                    self.stop(E::VarArray, self.t.pos(n))
                }
                if self.k == LBRACK && kind == VarParam {
                    self.fail(E::VariableOldArray)
                }
                if components && self.k == LBRACK {
                    self.fail(E::RecordOldArray)
                }
                if components && self.k == COMMA && kind == VarParam {
                    self.stop(E::VariableLast, self.t.pos(n))
                }
                if self.k != DOT {
                    self.dims()
                } else if lambda {
                    while self.eat(DOT) {
                        self.want(IDENT)
                    }
                } else {
                    self.bump();
                    self.missing(E::Expected)
                }
            }
            self.node(kind, n, p);
            first = false;
            if !self.eat(COMMA) {
                break;
            }
            if self.k == RPAREN {
                self.fail(E::StartOfType)
            }
        }
        self.want_or(RPAREN, E::Expected3);
        if kinds == [true; 2] {
            return self.stop(E::LambdaParameter, self.t.pos(t));
        }
        self.node(Params, t, m);
    }
    fn throws(&mut self) {
        if self.k != THROWS {
            return;
        }
        let m = self.b.len();
        let t = self.i;
        self.bump();
        loop {
            self.annotations();
            let first = self.b.len();
            self.leaf(TyName);
            self.want(IDENT);
            while self.eat(DOT) {
                let name = self.i;
                self.want(IDENT);
                self.node(TyQual, name, first)
            }
            if !self.eat(COMMA) {
                break;
            }
        }
        self.node(Throws, t, m);
    }
    /// `[]` after a name.
    fn dims(&mut self) {
        if self.k == LBRACK || self.k == AT {
            self.leaf(Dims);
            loop {
                self.annotations();
                if self.k != LBRACK {
                    break;
                }
                self.bump();
                self.want(RBRACK);
            }
        }
    }
    /// `infer` is the token of the word `var`, or 0. `constants`: each must have a value.
    fn declarators(&mut self, infer: usize, field: bool, constants: bool, one: bool) {
        let first = self.i;
        loop {
            let m = self.b.len();
            let t = self.i;
            let unnamed = self.k == UNDERSCORE;
            if unnamed && field {
                return self.fail(match self.peek(1) {
                    _ if t == first => E::UnderscoreUse,
                    LBRACK => E::UnderscoreArray,
                    _ => E::UnderscoreField,
                });
            }
            self.name();
            if infer != 0 && t != first {
                self.stop(E::VarCompound, self.t.pos(infer))
            }
            if infer != 0 && self.k == LBRACK {
                self.stop(E::VarArray, self.t.pos(infer))
            }
            self.dims();
            if unnamed && self.k != ASSIGN {
                return self.missing(E::Expected);
            }
            if self.eat(ASSIGN) {
                if self.k == LBRACE { self.array_init() } else { self.expr() }
            } else if constants {
                return self.fail(E::Expected);
            }
            self.node(VarDecl, t, m);
            if one || !self.eat(COMMA) {
                break;
            }
        }
    }

    // ---- types ----

    fn ty(&mut self) {
        let mut j = self.i + 1;
        while self.t.kind(j) == LBRACK && self.t.kind(j + 1) == RBRACK {
            j += 2
        }
        let class_lit = (self.word(W_VAR) || self.word(W_YIELD)) && self.t.kind(j) == DOT && self.t.kind(j + 1) == CLASS;
        let restricted = self.restricted() && !matches!(self.peek(1), DOT | LT) && !class_lit;
        self.any_ty();
        if restricted && self.err.is_none() {
            self.stop(E::RestrictedHere, self.t.pos(self.b.tok(self.b.len() - 1)))
        }
    }
    /// The type of a local variable, lambda parameter or part of a pattern, where `var` is allowed.
    /// Returns the token of that word, or 0.
    fn local_ty(&mut self) -> usize {
        if !self.word(W_VAR) || self.peek(1) == DOT {
            self.ty();
            return 0;
        }
        let infer = self.i;
        self.any_ty();
        if self.b.top() == TyArray {
            self.stop(E::VarArray, self.t.pos(infer))
        }
        infer
    }
    fn any_ty(&mut self) {
        let m = self.b.len();
        self.ty_no_dims();
        self.array_dims(m)
    }
    /// `[]` after a type; the nodes wrap everything since `m`.
    fn array_dims(&mut self, m: usize) {
        while self.k == LBRACK && self.peek(1) == RBRACK || self.k == AT && self.t.kind(self.after_annotations(self.i)) == LBRACK {
            self.annotations();
            let t = self.i;
            self.bump();
            self.want(RBRACK);
            self.node(TyArray, t, m);
        }
        if self.k == LBRACK {
            // `int[5] a`
            self.bump();
            self.missing(E::Expected)
        }
    }
    fn ty_no_dims(&mut self) {
        let m = self.b.len();
        self.annotations();
        if self.flag(PRIM) {
            self.leaf(TyPrim);
            return self.bump();
        }
        if self.k != IDENT {
            return self.fail(E::StartOfType);
        }
        self.leaf(TyName);
        self.bump();
        loop {
            if self.k == LT {
                self.type_args(m, true)
            }
            if self.ends_empty() || self.k != DOT || self.peek(1) != IDENT && self.peek(1) != AT {
                break;
            }
            self.bump();
            self.annotations();
            let t = self.i;
            self.want(IDENT);
            self.node(TyQual, t, m);
        }
        if self.k == DOT && self.peek(1) != CLASS && !(self.peek(1) == THIS && self.receiver_ok) && !self.ends_empty() {
            self.bump();
            self.no_name()
        }
    }
    /// The type of a member, parameter or cast. There is no type like `int.A` or `A[].B`, but that is not an
    /// error of the syntax.
    fn long_ty(&mut self) {
        let m = self.b.len();
        self.ty();
        while self.k == DOT && self.peek(1) == IDENT {
            self.bump();
            self.node(TyQual, self.i, m);
            self.bump();
            self.array_dims(m)
        }
        if self.k == DOT && self.peek(1) != THIS && self.eat(DOT) {
            self.missing(E::Expected)
        }
    }
    /// Was `<>` read last?
    fn ends_empty(&self) -> bool {
        self.b.top() == TyArgs && self.b.kind(self.b.len() - 2) == Diamond
    }
    /// `<...>`; the node wraps everything since `m`. Those of a method cannot be wildcards.
    fn type_args(&mut self, m: usize, wild: bool) {
        if !self.enter() {
            return;
        }
        let t = self.i;
        let diamond = core::mem::replace(&mut self.diamond, false);
        self.bump();
        if self.k == GT && diamond {
            self.leaf(Diamond)
        } else {
            loop {
                let w = self.b.len();
                if self.k == AT {
                    self.annotations()
                }
                if self.k == QUESTION && wild {
                    let q = self.i;
                    self.bump();
                    let kind = match self.k {
                        EXTENDS => WildExt,
                        SUPER => WildSup,
                        _ => Wild,
                    };
                    if kind != Wild {
                        self.bump();
                        self.ty();
                    }
                    self.node(kind, q, w);
                } else {
                    self.ty()
                }
                if !self.eat(COMMA) {
                    break;
                }
            }
        }
        if self.k != GT {
            return self.fail(E::Expected2);
        }
        self.bump();
        self.node(TyArgs, t, m);
        self.diamond = diamond;
        self.leave();
    }

    // ---- statements ----

    fn block(&mut self) {
        let m = self.b.len();
        let t = self.i;
        self.leaf(BlockMark);
        self.want(LBRACE);
        while self.k != RBRACE && self.k != EOF {
            self.stmt()
        }
        self.want(RBRACE);
        self.node(Block, t, m);
    }
    fn paren_expr(&mut self) {
        self.want(LPAREN);
        self.expr();
        self.want(RPAREN);
    }
    fn local_var(&mut self, m: usize, one: bool) {
        let t = self.i;
        let infer = self.local_ty();
        self.declarators(infer, false, one, one);
        self.node(LocalVar, t, m);
    }
    fn expr_stmt(&mut self) {
        let m = self.b.len();
        let t = self.i;
        self.start = t;
        self.expr();
        // Only these may stand alone, and not inside parentheses.
        let ok = matches!(self.b.top(), Assign | AssignOp | PreInc | PostInc | Call | New);
        let paren = self.t.kind(t) == LPAREN && self.t.val(t) as usize + 1 == self.i;
        if (!ok || paren) && self.err.is_none() {
            let folded = if paren { 0 } else { self.str_concat(self.b.len() - 1) };
            let at = if paren {
                t
            } else if folded != 0 {
                folded
            } else {
                self.place(self.b.len() - 1)
            };
            return self.stop(E::NotStmt, self.t.pos(at));
        }
        self.node(ExprStmt, t, m);
    }
    /// The first token of a fold of string literals with `+`, or 0.
    fn str_concat(&self, mut n: usize) -> usize {
        let text = |n: usize| self.b.kind(n) == LitStr && self.b.open_paren(n).is_none();
        while self.b.kind(n) == Binary && self.t.kind(self.b.tok(n)) == PLUS && text(n - 1) {
            n = self.b.before(n - 1)
        }
        if text(n) { self.b.tok(n) } else { 0 }
    }
    /// The token `javac` points at for an expression.
    fn place(&self, n: usize) -> usize {
        place(self.b, n)
    }
    /// A statement that belongs to an `if`, loop or label, where a declaration makes no sense.
    fn inner(&mut self) {
        if matches!(self.k, CASE | DEFAULT) {
            return self.fail(E::StartOfStmt);
        }
        self.stmt();
        if self.err.is_none() {
            match self.b.top() {
                LocalVar => {
                    let v = self.b.len() - 2;
                    let mut first = v;
                    while self.b.kind(self.b.before(first)) == VarDecl {
                        first = self.b.before(first)
                    }
                    self.stop(E::VariableNotAllowed, self.t.pos(self.b.tok(first)))
                }
                // At the word in front of its name.
                LocalClass => self.stop(E::ClassNotAllowed, self.t.pos(self.b.tok(self.b.len() - 2) - 1)),
                _ => {}
            }
        }
    }
    /// `yield` starts a yield statement unless what follows can only continue an expression.
    fn yield_ahead(&self) -> bool {
        self.word(W_YIELD)
            && match self.peek(1) {
                PLUSPLUS | MINUSMINUS => self.peek(2) != SEMI,
                SEMI => true,
                k => FLAGS[k as usize] & OPERAND != 0 || matches!(k, PLUS | MINUS | UNDERSCORE),
            }
    }
    /// Does `yield (` look like the call of a method? `javac` counts the parentheses only: a comma in other brackets
    /// is for it one between arguments, unless a `<` came before it.
    fn yield_call(&self) -> bool {
        if self.peek(1) != LPAREN {
            return false;
        }
        let (mut i, mut open, mut comma, mut types) = (2, 1, self.peek(2) == RPAREN, false);
        while open > 0 {
            match self.peek(i) {
                LPAREN => open += 1,
                RPAREN => open -= 1,
                COMMA => comma |= open == 1 && !types,
                LT => types = true,
                GT => types = false,
                SEMI if open == 1 && comma => return true,
                EOF => return false,
                _ => {}
            }
            i += 1
        }
        comma && self.peek(i) != ARROW
    }
    fn stmt(&mut self) {
        if !self.enter() {
            return;
        }
        let m = self.b.len();
        let t = self.i;
        match self.k {
            LBRACE => self.block(),
            SEMI => {
                self.leaf(Empty);
                self.bump();
            }
            IF => {
                // `else if` chains loop here; their nodes are closed together at the end.
                let base = self.marks.len();
                loop {
                    self.marks.push((self.i, self.b.len()));
                    self.bump();
                    self.paren_expr();
                    self.leaf(ThenMark);
                    self.inner();
                    if self.k != ELSE {
                        break;
                    }
                    self.leaf(ElseMark);
                    self.bump();
                    if self.k != IF {
                        self.inner();
                        break;
                    }
                }
                while self.marks.len() > base {
                    if let Some((t, m)) = self.marks.pop() {
                        self.node(If, t, m)
                    }
                }
            }
            WHILE => {
                self.leaf(LoopMark);
                self.bump();
                self.paren_expr();
                self.leaf(BodyMark);
                self.inner();
                self.node(While, t, m);
            }
            DO => {
                self.leaf(LoopMark);
                self.bump();
                self.inner();
                self.want(WHILE);
                self.leaf(BodyMark);
                self.paren_expr();
                self.want(SEMI);
                self.node(Do, t, m);
            }
            FOR => self.for_stmt(),
            RETURN => {
                self.bump();
                if self.k == SEMI {
                    self.b.leaf(ReturnVoid, t)
                } else {
                    self.expr();
                    self.node(Return, t, m);
                }
                self.want(SEMI);
            }
            BREAK | CONTINUE => {
                let k = if self.k == BREAK { Break } else { Continue };
                self.b.leaf(k, t);
                self.bump();
                if self.k == IDENT {
                    self.bump()
                }
                self.want(SEMI);
            }
            THROW => {
                self.bump();
                self.expr();
                self.want(SEMI);
                self.node(Throw, t, m);
            }
            ASSERT => {
                self.bump();
                self.expr();
                if self.eat(COLON) {
                    self.expr()
                }
                self.want(SEMI);
                self.node(Assert, t, m);
            }
            SYNCHRONIZED => {
                self.bump();
                self.paren_expr();
                self.block();
                self.node(Sync, t, m);
            }
            TRY => self.try_stmt(),
            SWITCH => self.switch(Switch),
            CLASS | INTERFACE | ENUM | FINAL | ABSTRACT | STRICTFP | AT => self.declaration(m),
            RBRACE => self.fail(E::StartOfStmt),
            // These are read as if they had a partner, so that an error inside comes first.
            ELSE | FINALLY => {
                self.bump();
                self.stmt();
                self.stop(if self.t.kind(t) == ELSE { E::ElseWithoutIf } else { E::FinallyWithoutTry }, self.t.pos(t))
            }
            CATCH => {
                self.catch_clause();
                self.stop(E::CatchWithoutTry, self.t.pos(t))
            }
            CASE | DEFAULT => self.fail(E::Orphaned),
            IDENT => {
                if self.peek(1) == COLON {
                    self.bump();
                    self.bump();
                    self.inner();
                    self.node(Label, t, m);
                } else if self.word(W_YIELD) && self.yield_call() {
                    let at = self.t.pos(t);
                    self.bump();
                    self.args();
                    if self.err.is_some() {
                        self.invalid_yield = Some(at)
                    } else {
                        self.stop(E::InvalidYield, at)
                    }
                } else if self.yield_ahead() {
                    self.bump();
                    self.expr();
                    self.want(SEMI);
                    self.node(Yield, t, m);
                } else if self.sealed_ahead() != 0 {
                    self.fail(E::SealedLocal)
                } else if self.record_ahead() {
                    self.declaration(m)
                } else {
                    if self.declares() {
                        self.local_var(m, false)
                    } else {
                        self.expr_stmt()
                    }
                    self.want(SEMI);
                }
            }
            k => {
                let prim = FLAGS[k as usize] & PRIM != 0;
                let next = self.t.kind(self.after_dims(t + 1));
                if prim && !matches!(next, DOT | COLONCOLON | IDENT | UNDERSCORE | ENUM | ASSERT | LBRACK | AT) {
                    self.stop(E::NotStmt, self.t.pos(if self.t.kind(t + 1) == LBRACK && self.peek(2) == RBRACK { t + 1 } else { t }))
                }
                if prim && !matches!(next, DOT | COLONCOLON) {
                    self.local_var(m, false)
                } else {
                    self.expr_stmt()
                }
                self.want(SEMI);
            }
        }
        self.leave();
    }
    fn declaration(&mut self, m: usize) {
        let t = self.i;
        self.modifiers();
        if self.type_decl(m) {
            self.node(LocalClass, t, m)
        } else if matches!(self.t.kind(t), ABSTRACT | STRICTFP) {
            self.fail(E::Member)
        } else {
            self.local_var(m, false);
            self.want(SEMI);
        }
    }
    #[inline(never)]
    fn for_stmt(&mut self) {
        let m = self.b.len();
        let t = self.i;
        self.bump();
        self.want(LPAREN);
        let d = self.b.len();
        if self.k == SEMI {
            self.leaf(ForNone)
        } else if self.k == FINAL || self.k == AT || self.flag(PRIM) || self.k == IDENT && self.declares() {
            self.modifiers();
            let v = self.i;
            if self.flag(PRIM) {
                match self.t.kind(self.after_dims(v + 1)) {
                    IDENT | UNDERSCORE | LBRACK | AT => {}
                    COLON => return self.fail(E::BadInitializer),
                    _ => return self.fail(E::NotStmt),
                }
            }
            let infer = self.local_ty();
            if self.t.kind(self.after_dims(self.i + 1)) == COLON {
                let n = self.name();
                if infer != 0 && self.k == LBRACK {
                    return self.stop(E::VarArray, self.t.pos(infer));
                }
                self.dims();
                self.node(Param, n, d);
                self.bump();
                self.expr();
                self.want(RPAREN);
                self.leaf(BodyMark);
                self.inner();
                return self.node(ForEach, t, m);
            }
            self.declarators(infer, false, false, false);
            self.node(LocalVar, v, d);
        } else if self.k == IDENT && self.peek(1) == COLON {
            return self.fail(E::BadInitializer);
        } else {
            self.expr_stmts()
        }
        self.want(SEMI);
        self.leaf(LoopMark);
        if self.k == SEMI {
            self.leaf(ForNone)
        } else {
            self.expr()
        }
        self.want(SEMI);
        self.leaf(BodyMark);
        let u = self.b.len();
        let ut = self.i;
        if self.k != RPAREN {
            self.expr_stmts()
        }
        self.node(ForUpdate, ut, u);
        self.want(RPAREN);
        self.inner();
        self.node(For, t, m);
    }
    fn expr_stmts(&mut self) {
        loop {
            self.expr_stmt();
            if !self.eat(COMMA) {
                break;
            }
        }
    }
    #[inline(never)]
    fn try_stmt(&mut self) {
        let m = self.b.len();
        let t = self.i;
        self.bump();
        let mut complete = false;
        // Each resource is a `try` inside the one before it.
        let depth = self.depth;
        if self.eat(LPAREN) {
            complete = true;
            while self.k != EOF && self.enter() {
                let r = self.b.len();
                let rt = self.i;
                if self.k == FINAL || self.k == AT || (self.k == IDENT || self.flag(PRIM)) && self.declares() {
                    self.modifiers();
                    self.local_var(r, true);
                } else {
                    self.expr();
                    let e = self.b.len().wrapping_sub(1);
                    if self.err.is_none() && (!matches!(self.b.kind(e), Name | FieldGet) || self.b.open_paren(e).is_some()) {
                        let at = self.b.open_paren(e).unwrap_or(place(&self.b, e));
                        self.stop(E::ResourceVariable, self.t.pos(at))
                    }
                }
                self.node(Resource, rt, r);
                if !self.eat(SEMI) || self.k == RPAREN {
                    break;
                }
            }
            self.want(RPAREN);
        }
        self.block();
        self.depth = depth;
        while self.k == CATCH {
            complete = true;
            self.catch_clause();
        }
        if self.k == FINALLY {
            complete = true;
            let f = self.b.len();
            let ft = self.i;
            self.bump();
            self.block();
            self.node(Finally, ft, f);
        }
        if !complete {
            self.stop(E::TryAlone, self.t.pos(t));
        }
        self.node(Try, t, m);
    }
    fn catch_clause(&mut self) {
        let c = self.b.len();
        let ct = self.i;
        self.bump();
        self.want(LPAREN);
        let p = self.b.len();
        self.only_final();
        let u = self.b.len();
        let ut = self.i;
        self.ty();
        if self.k == BAR {
            while self.eat(BAR) {
                self.ty()
            }
            self.node(TyUnion, ut, u);
        }
        let n = self.name();
        self.node(Param, n, p);
        self.want(RPAREN);
        self.block();
        self.node(Catch, ct, c);
    }
    fn switch(&mut self, kind: u8) {
        let m = self.b.len();
        let t = self.i;
        let label = core::mem::replace(&mut self.label, false);
        self.bump();
        self.paren_expr();
        self.leaf(SwitchMark);
        self.want(LBRACE);
        let mut arrows = None;
        while self.k != RBRACE && self.k != EOF {
            if self.k != CASE && self.k != DEFAULT {
                self.fail(E::Expected3);
                break;
            }
            let c = self.b.len();
            let ct = self.i;
            loop {
                self.case_label();
                if self.k == COLON && matches!(self.peek(1), CASE | DEFAULT) {
                    self.bump()
                } else {
                    break;
                }
            }
            self.leaf(CaseMark);
            let arrow = self.k == ARROW;
            if *arrows.get_or_insert(arrow) != arrow && (arrow || self.k == COLON) {
                self.stop(E::MixedCases, self.t.pos(ct))
            }
            if arrow {
                self.bump();
                match self.k {
                    LBRACE | THROW => self.stmt(),
                    _ if kind == Switch => {
                        let at = self.t.pos(self.i);
                        self.inner();
                        if self.b.top() != ExprStmt {
                            self.stop(E::RuleStatement, at)
                        }
                    }
                    _ => {
                        let e = self.b.len();
                        let et = self.i;
                        self.expr();
                        self.node(ExprStmt, et, e);
                        self.want(SEMI);
                    }
                }
                self.node(CaseArrow, ct, c);
            } else {
                self.want_or(COLON, E::Expected2);
                while !matches!(self.k, CASE | DEFAULT | RBRACE | EOF) {
                    self.stmt()
                }
                self.node(CaseGroup, ct, c);
            }
        }
        self.want(RBRACE);
        self.label = label;
        self.node(kind, t, m);
    }
    fn case_label(&mut self) {
        if self.k == DEFAULT {
            self.leaf(CaseDefault);
            return self.bump();
        }
        self.want(CASE);
        self.label = true;
        loop {
            if self.k == DEFAULT {
                // Only `case null, default` may say it.
                if self.t.kind(self.i - 1) != COMMA || self.b.top() != LitNull {
                    return self.fail(E::DefaultLabel);
                }
                self.leaf(CaseDefault);
                self.bump();
            } else if self.k == UNDERSCORE && matches!(self.peek(1), ARROW | COLON) {
                self.fail(E::UnderscoreUse)
            } else if self.flag(MODIFIER) || self.pattern_ahead() {
                self.pattern(false)
            } else {
                self.expr()
            }
            if !self.eat(COMMA) {
                break;
            }
        }
        if self.word(W_WHEN) {
            if !matches!(self.b.top(), TypePat | RecPat | AnyPat) {
                return self.fail(E::GuardNotAllowed);
            }
            let g = self.b.len();
            let t = self.i;
            self.bump();
            self.ternary();
            self.node(Guard, t, g);
        }
        self.label = false;
    }
    fn pattern(&mut self, nested: bool) {
        if !self.enter() {
            return;
        }
        if self.k == UNDERSCORE {
            self.leaf(AnyPat);
            self.bump();
        } else if nested && self.k == FINAL && self.peek(1) == UNDERSCORE {
            self.bump();
            self.leaf(AnyPat);
            self.bump();
        } else {
            let m = self.b.len();
            self.only_final();
            if nested {
                self.local_ty();
            } else {
                self.ty()
            }
            self.pattern_rest(m);
        }
        self.leave();
    }
    /// After the type of a pattern.
    fn pattern_rest(&mut self, m: usize) {
        let t = self.i;
        if self.eat(LPAREN) {
            while self.k != RPAREN && self.k != EOF {
                self.pattern(true);
                if !self.eat(COMMA) {
                    break;
                }
                if self.k == RPAREN {
                    self.fail(E::StartOfType)
                }
            }
            self.want(RPAREN);
            self.node(RecPat, t, m);
        } else {
            self.name();
            self.node(TypePat, t, m);
        }
    }

    // ---- expressions ----

    fn expr(&mut self) {
        if !self.enter() {
            return;
        }
        if self.lambda_ahead() {
            self.lambda()
        } else {
            let m = self.b.len();
            self.ternary();
            // Assignment operators, `>>=` and `>>>=` being several tokens.
            let (kind, n) = match self.k {
                ASSIGN => (Assign, 1),
                PLUSEQ..=USHREQ => (AssignOp, 1),
                GT => (AssignOp, self.gt_run().1),
                _ => (0, 0),
            };
            if n != 0 {
                if self.b.top() == Name {
                    self.b.retag(NameLv)
                }
                let t = self.i;
                for _ in 0..n {
                    self.bump()
                }
                self.expr();
                self.node(kind, t, m);
            }
        }
        self.leave();
    }
    /// At `>`: the operator that the adjacent characters form, and its length in tokens.
    fn gt_run(&self) -> (u8, usize) {
        let p = self.t.pos(self.i);
        let mut n = 1;
        while n < 3 && self.peek(n) == GT && self.t.pos(self.i + n) == p + n as u32 {
            n += 1
        }
        if self.peek(n) == ASSIGN && self.t.pos(self.i + n) == p + n as u32 {
            return if n == 1 { (GE, 2) } else { (SHREQ, n + 1) };
        }
        (
            if n == 1 {
                GT
            } else if n == 2 {
                SHR
            } else {
                USHR
            },
            n,
        )
    }
    fn ternary(&mut self) {
        let m = self.b.len();
        self.binary(0);
        if self.k == QUESTION {
            if !self.enter() {
                return;
            }
            let t = self.i;
            self.leaf(CondMark);
            self.bump();
            let label = core::mem::replace(&mut self.label, false);
            self.expr();
            self.label = label;
            self.leaf(CondElse);
            self.want(COLON);
            if self.lambda_ahead() {
                self.lambda()
            } else {
                self.ternary()
            }
            self.node(Cond, t, m);
            self.leave();
        }
    }
    fn binary(&mut self, min: u8) {
        let m = self.b.len();
        self.unary();
        loop {
            let k = self.k;
            let mut prec = PREC[k as usize];
            // A `>` may be the start of a shift, which binds tighter.
            if prec <= min && (k != GT || min >= SHIFT) {
                return;
            }
            let t = self.i;
            let mut kind = Binary;
            let mut n = 1;
            if k == GT {
                let (op, len) = self.gt_run();
                n = len;
                match op {
                    GT => {}
                    GE => kind = BinGe,
                    SHR => (kind, prec) = (BinShr, SHIFT),
                    USHR => (kind, prec) = (BinUshr, SHIFT),
                    _ => return, // an assignment
                }
                if prec <= min {
                    return;
                }
            } else if k == ANDAND {
                kind = And;
                self.leaf(AndMark);
            } else if k == OROR {
                kind = Or;
                self.leaf(OrMark);
            } else if k == INSTANCEOF {
                self.bump();
                let p = self.b.len();
                let is_final = self.k == FINAL;
                self.only_final();
                let of = self.i;
                if self.k == VOID && self.peek(1) == IDENT {
                    self.fail(E::VoidHere)
                }
                self.ty();
                if matches!(self.k, IDENT | UNDERSCORE | LPAREN) {
                    self.pattern_rest(p)
                } else if is_final {
                    self.stop(E::ModifierHere, self.t.pos(of))
                }
                self.node(InstanceOf, t, m);
                continue;
            }
            for _ in 0..n {
                self.bump()
            }
            self.binary(prec);
            self.node(kind, t, m);
        }
    }
    fn unary(&mut self) {
        let k = self.k;
        let kind = match k {
            IDENT => return self.primary(),
            PLUSPLUS | MINUSMINUS => PreInc,
            MINUS | PLUS | BANG | TILDE => Unary,
            LPAREN if self.paren_ahead() == Paren::Cast => Cast,
            SWITCH => return self.switch(SwitchExpr),
            _ => return self.primary(),
        };
        if !self.enter() {
            return;
        }
        let m = self.b.len();
        let t = self.i;
        self.bump();
        if kind == Cast {
            if self.k == VOID {
                self.leaf(TyVoid);
                self.bump()
            } else {
                self.long_ty()
            }
            if self.k == AMP {
                while self.eat(AMP) {
                    self.ty()
                }
                self.node(TyInter, t, m);
            }
            self.want(RPAREN);
            if self.lambda_ahead() { self.lambda() } else { self.unary() }
        } else {
            self.unary()
        }
        if kind == PreInc && self.b.top() == Name {
            self.b.retag(NameLv)
        }
        self.node(kind, t, m);
        self.leave();
    }
    fn primary(&mut self) {
        let m = self.b.len();
        let t = self.i;
        match self.k {
            IDENT => match self.peek(1) {
                LPAREN => {
                    if self.word(W_YIELD) {
                        return self.fail(E::InvalidYield);
                    }
                    self.bump();
                    self.args();
                    self.node(Call, t, m);
                }
                DOT | LT | LBRACK if self.type_in_expr() => {
                    self.ty();
                    if self.k == DOT && self.peek(1) != CLASS && self.b.top() == TyArray {
                        self.bump();
                        return self.missing(E::Expected);
                    }
                    if self.k != COLONCOLON && self.k != DOT && self.b.top() == TyArray {
                        let mut n = self.b.len() - 1;
                        while self.b.kind(n - 1) == TyArray {
                            n -= 1
                        }
                        let array = self.b.tok(n);
                        return if t == self.start {
                            self.stop(E::NotStmt, self.t.pos(array))
                        } else {
                            self.fail(E::DotClass)
                        };
                    }
                }
                // `javac` reads a lambda here, too, and complains later.
                _ if self.lambda_ahead() => self.lambda(),
                _ => {
                    self.leaf(Name);
                    self.bump();
                }
            },
            INTLIT..=TEXTBLOCK => {
                self.leaf(LitInt + (self.k - INTLIT));
                self.bump();
            }
            TRUE | FALSE | NULL => {
                self.leaf(LitTrue + (self.k - TRUE));
                self.bump();
            }
            LPAREN => {
                if self.lambda_ahead() {
                    return self.lambda();
                }
                let open = self.i;
                self.bump();
                let label = core::mem::replace(&mut self.label, false);
                self.expr();
                self.label = label;
                self.want(RPAREN);
                self.b.mark_paren(self.b.len().saturating_sub(1), open);
                // `(x) = 1` is an assignment to x in Java, so the name stays a name.
            }
            THIS | SUPER => {
                let k = if self.k == THIS { This } else { Super };
                self.bump();
                if k == Super && self.k == DOT && matches!(self.peek(1), NEW | CLASS) {
                    self.bump();
                    return self.missing(E::Expected);
                }
                if k == Super && !matches!(self.k, LPAREN | DOT | COLONCOLON) {
                    return self.missing(E::Expected);
                }
                if self.k == LPAREN {
                    self.args();
                    self.node(Call, t, m);
                } else {
                    self.b.leaf(k, t)
                }
            }
            NEW => self.creator(m),
            LT => {
                // `<T>this(...)`
                self.type_args(m, false);
                let t = self.i;
                if self.k != THIS && self.k != SUPER {
                    return self.fail(E::StartOfExpr);
                }
                self.bump();
                self.args();
                self.node(Call, t, m);
            }
            VOID if self.peek(1) == DOT => {
                self.leaf(TyVoid);
                self.bump();
                if self.peek(1) != CLASS {
                    self.bump();
                    return self.missing(E::Expected);
                }
            }
            AT => {
                let at = self.t.pos(self.i);
                self.annotations();
                if self.k != IDENT && !self.flag(PRIM) {
                    return self.fail(E::StartOfExpr);
                }
                self.ty();
                if self.k != DOT && self.k != COLONCOLON {
                    return self.stop(E::StartOfExpr, at);
                }
            }
            _ if self.flag(PRIM) => {
                self.ty();
                if self.k == DOT && self.peek(1) != CLASS {
                    self.bump();
                    return self.missing(E::Expected);
                }
                if self.k != DOT && self.k != COLONCOLON {
                    return self.fail(E::DotClass);
                }
            }
            ENUM => return self.fail(E::EnumAsIdentifier),
            ASSERT => return self.fail(E::AssertAsIdentifier),
            _ => return self.fail(E::StartOfExpr),
        }
        loop {
            match self.k {
                DOT => {
                    self.bump();
                    let mut t = self.i;
                    match self.k {
                        IDENT => {
                            self.bump();
                            if self.k == LPAREN {
                                self.args();
                                self.node(Call, t, m);
                            } else {
                                self.node(FieldGet, t, m)
                            }
                        }
                        LT => {
                            let a = self.b.len();
                            self.type_args(a, false);
                            t = self.i;
                            if self.k == SUPER {
                                self.bump()
                            } else {
                                self.want(IDENT)
                            }
                            self.args();
                            self.node(Call, t, m);
                        }
                        NEW => self.creator(m),
                        THIS if !self.dotted_name(m) => return self.stop(E::ThisAsIdentifier, self.t.pos(self.i)),
                        THIS => {
                            self.bump();
                            self.node(This, t, m);
                        }
                        SUPER => {
                            self.bump();
                            let named = self.dotted_name(m);
                            if self.k != LPAREN && !(named && matches!(self.k, DOT | COLONCOLON)) {
                                return if named { self.missing(E::Expected) } else { self.fail(E::Expected) };
                            }
                            if self.k == LPAREN {
                                self.args();
                                self.node(Call, t, m);
                            } else {
                                self.node(Super, t, m)
                            }
                        }
                        CLASS if !matches!(self.b.top(), TyPrim | TyVoid | TyArray) && !self.dotted_name(m) => return self.missing(E::Expected),
                        CLASS => {
                            self.bump();
                            self.node(ClassLit, t, m);
                        }
                        _ => return self.no_name(),
                    }
                }
                LBRACK => {
                    let t = self.i;
                    self.bump();
                    let label = core::mem::replace(&mut self.label, false);
                    self.expr();
                    self.label = label;
                    self.want(RBRACK);
                    self.node(Index, t, m);
                }
                COLONCOLON => {
                    self.bump();
                    if self.k == LT {
                        let a = self.b.len();
                        self.type_args(a, false);
                    }
                    let t = self.i;
                    let kind = if self.k == NEW { NewRef } else { MethodRef };
                    if self.k == NEW {
                        self.bump()
                    } else {
                        self.want(IDENT)
                    }
                    self.node(kind, t, m);
                }
                PLUSPLUS | MINUSMINUS => {
                    if self.b.top() == Name {
                        self.b.retag(NameLv)
                    }
                    self.node(PostInc, self.i, m);
                    self.bump();
                    // `a++.b` is not an expression.
                    if self.k != PLUSPLUS && self.k != MINUSMINUS {
                        return;
                    }
                }
                _ => return,
            }
        }
    }
    fn args(&mut self) {
        let m = self.b.len();
        let t = self.i;
        let label = core::mem::replace(&mut self.label, false);
        self.want(LPAREN);
        while self.k != RPAREN || self.t.kind(self.i - 1) == COMMA {
            self.expr();
            if self.k != COMMA {
                break;
            }
            self.bump();
        }
        self.want_or(RPAREN, E::Expected2);
        self.label = label;
        self.node(Args, t, m);
    }
    fn creator(&mut self, m: usize) {
        let t = self.i;
        let outer = self.b.len() > m;
        self.bump();
        if self.k == LT {
            let a = self.b.len();
            self.type_args(a, false);
        }
        if self.k != IDENT && self.k != AT && (outer || !self.flag(PRIM)) {
            return self.no_name();
        }
        if outer && self.peek(1) == DOT {
            self.bump();
            return self.fail(E::Expected);
        }
        let diamond = core::mem::replace(&mut self.diamond, true);
        self.ty_no_dims();
        self.diamond = diamond;
        if self.ends_empty() {
            if self.k == DOT {
                return self.fail(E::StartOfType);
            } else if self.k == LBRACK {
                return self.stop(E::DiamondArray, self.t.pos(self.i - 2));
            }
        }
        if self.k == DOT && self.b.top() != TyPrim {
            self.bump();
            return self.fail(E::Expected);
        }
        if outer && self.k != LPAREN {
            return self.fail(E::Expected);
        }
        if self.k == LPAREN {
            if self.b.top() == TyPrim {
                return self.missing(E::Expected);
            }
            self.args();
            if self.k == LBRACE {
                let label = core::mem::replace(&mut self.label, false);
                if self.enter() {
                    let class = core::mem::replace(&mut self.class, u32::MAX);
                    self.body(Class);
                    self.class = class;
                    self.leave();
                }
                self.label = label;
            }
            return self.node(New, t, m);
        }
        let mut sized = false;
        let mut open = false;
        loop {
            self.annotations();
            if self.k != LBRACK {
                break;
            }
            if self.peek(1) == RBRACK {
                self.leaf(Dims);
                self.bump();
                self.bump();
                open = true;
            } else if open {
                // `new int[][3]`
                self.bump();
                return self.missing(E::Expected);
            } else {
                let d = self.b.len();
                let dt = self.i;
                self.bump();
                let label = core::mem::replace(&mut self.label, false);
                self.expr();
                self.label = label;
                self.want(RBRACK);
                self.node(DimExpr, dt, d);
                sized = true;
            }
        }
        if self.k == LBRACE && !sized && open {
            self.array_init()
        } else if self.k == LBRACE && sized {
            let at = self.t.pos(self.i);
            self.array_init();
            self.stop(E::SizeAndValues, at)
        } else if !sized && open {
            self.fail(E::ArrayDimension)
        } else if !sized {
            if self.b.top() == TyPrim {
                self.missing(E::Expected)
            } else {
                self.fail(E::Expected2)
            }
        }
        self.node(NewArray, t, m);
    }
    fn array_init(&mut self) {
        if !self.enter() {
            return;
        }
        let m = self.b.len();
        let t = self.i;
        self.bump();
        if self.eat(COMMA) && self.k != RBRACE {
            self.missing(E::Expected)
        }
        while self.k != RBRACE && self.k != EOF {
            if self.k == LBRACE {
                self.array_init()
            } else {
                self.expr()
            }
            if !self.eat(COMMA) {
                break;
            }
        }
        self.want(RBRACE);
        self.node(ArrayInit, t, m);
        self.leave();
    }
    fn lambda(&mut self) {
        let m = self.b.len();
        if self.k == LPAREN {
            if self.paren_ahead() == Paren::Names {
                let p = self.b.len();
                let t = self.i;
                self.bump();
                loop {
                    self.leaf(Param);
                    if self.k == THIS {
                        return self.missing(E::Expected);
                    }
                    if self.k == IDENT && self.peek(1) == DOT {
                        if self.peek(2) == THIS {
                            return self.stop(E::ThisAsIdentifier, self.t.pos(self.i + 2));
                        }
                        return self.fail(E::Expected);
                    }
                    self.name();
                    if !self.eat(COMMA) {
                        break;
                    }
                }
                self.want(RPAREN);
                self.node(Params, t, p);
            } else {
                self.params(true, false)
            }
        } else {
            self.leaf(Param);
            self.bump();
        }
        let t = self.i;
        self.leaf(LambdaMark);
        self.want(ARROW);
        if self.k == LBRACE {
            self.block()
        } else {
            self.expr()
        }
        self.node(Lambda, t, m);
    }
}

/// The token `javac` points at for the expression `n`: the operator, or the start of a simple one.
pub fn place(b: &Tree, n: usize) -> usize {
    let k = b.tok(n);
    match b.kind(n) {
        Call => {
            // The opening parenthesis of the arguments, which are the last child.
            b.tok(n - 1)
        }
        FieldGet | ClassLit => k - 1,
        This | Super if b.size(n) > 1 => k - 1,
        MethodRef | NewRef => {
            // The first token of what is in front.
            let (mut i, first) = (n - 1, n + 1 - b.size(n));
            let mut at = k;
            loop {
                at = at.min(b.open_paren(i).unwrap_or(k)).min(b.tok(i));
                if i == first {
                    return at;
                }
                i = b.before_all(i)
            }
        }
        TypePat | RecPat => b.tok(n + 1 - b.size(n)),
        // The first token of its parameters.
        Lambda => b.tok(b.before(n - 1) - 1),
        _ => k,
    }
}
