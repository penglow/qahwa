//! Token kinds are plain bytes. Keyword kinds are also the first name ids, so one lookup in the
//! name table answers both "is it a keyword" and "which name is it".
macro_rules! kinds {
    ($($n:ident)*) => { kinds!(@ 0u8; $($n)*); #[cfg(not(target_arch = "wasm32"))] pub const NAMES: &[&str] = &[$(stringify!($n)),*]; };
    (@ $i:expr; $h:ident $($t:ident)*) => { pub const $h: u8 = $i; kinds!(@ $i + 1; $($t)*); };
    (@ $i:expr;) => { pub const COUNT: u8 = $i; };
}
kinds! {
    ABSTRACT ASSERT BOOLEAN BREAK BYTE CASE CATCH CHAR CLASS CONST CONTINUE DEFAULT DO DOUBLE ELSE ENUM
    EXTENDS FINAL FINALLY FLOAT FOR GOTO IF IMPLEMENTS IMPORT INSTANCEOF INT INTERFACE LONG NATIVE NEW
    PACKAGE PRIVATE PROTECTED PUBLIC RETURN SHORT STATIC STRICTFP SUPER SWITCH SYNCHRONIZED THIS THROW
    THROWS TRANSIENT TRY VOID VOLATILE WHILE UNDERSCORE TRUE FALSE NULL
    IDENT INTLIT LONGLIT FLOATLIT DOUBLELIT CHARLIT STRLIT TEXTBLOCK
    LPAREN RPAREN LBRACE RBRACE LBRACK RBRACK SEMI COMMA DOT AT ELLIPSIS COLONCOLON ARROW QUESTION COLON
    // Assignment operators, in the order of ASSIGN + (binary operator - PLUS).
    ASSIGN PLUSEQ MINUSEQ STAREQ SLASHEQ PERCENTEQ AMPEQ BAREQ CARETEQ SHLEQ SHREQ USHREQ
    // Binary operators.
    PLUS MINUS STAR SLASH PERCENT AMP BAR CARET SHL SHR USHR LT GT LE GE EQ NE ANDAND OROR
    BANG TILDE PLUSPLUS MINUSMINUS
    EOF BAD
}
pub const KEYWORDS: &str = "abstract assert boolean break byte case catch char class const continue default do double else enum \
extends final finally float for goto if implements import instanceof int interface long native new \
package private protected public return short static strictfp super switch synchronized this throw \
throws transient try void volatile while _ true false null \
var yield record sealed permits when non module open";
pub const N_KEYWORDS: u32 = IDENT as u32;
pub const W_VAR: u32 = N_KEYWORDS;
pub const W_YIELD: u32 = W_VAR + 1;
pub const W_RECORD: u32 = W_VAR + 2;
pub const W_SEALED: u32 = W_VAR + 3;
pub const W_PERMITS: u32 = W_VAR + 4;
pub const W_WHEN: u32 = W_VAR + 5;
pub const W_NON: u32 = W_VAR + 6;
pub const W_MODULE: u32 = W_VAR + 7;
pub const W_OPEN: u32 = W_VAR + 8;
