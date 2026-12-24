//! Every error the compiler reports, with the key `javac` uses for it and a plain sentence.
macro_rules! errors {
    ($($name:ident $key:literal $text:literal;)*) => {
        #[derive(Clone, Copy, PartialEq, Eq, Debug)]
        pub enum Error { $($name),* }
        impl Error {
            pub fn key(self) -> &'static str { match self { $(Error::$name => $key),* } }
            pub fn text(self) -> &'static str { match self { $(Error::$name => $text),* } }
        }
    };
}
errors! {
    // Characters and literals
    IllegalChar "illegal.char" "this character cannot be used";
    UnclosedChar "unclosed.char.lit" "the char literal is not closed";
    EmptyChar "empty.char.lit" "the char literal is empty";
    LineEndInChar "illegal.line.end.in.char.lit" "a line end cannot be in a char literal";
    TwoSurrogates "illegal.char.literal.multiple.surrogates" "this character needs two chars";
    EscapeChar "illegal.esc.char" "unknown escape sequence";
    UnclosedString "unclosed.str.lit" "the string is not closed";
    UnclosedText "unclosed.text.block" "the text block is not closed";
    TextOpen "illegal.text.block.open" "a text block must start on a new line";
    UnclosedComment "unclosed.comment" "the comment is not closed";
    Underscore "illegal.underscore" "underscore must be between digits";
    HexNumber "invalid.hex.number" "hexadecimal needs at least one digit";
    BinaryNumber "invalid.binary.number" "binary needs at least one digit";
    OctalDigit "illegal.digit.in.octal.literal" "not an octal digit; a leading 0 is octal";
    BinaryDigit "illegal.digit.in.binary.literal" "only 0 and 1 exist in binary";
    MalformedFloat "malformed.fp.lit" "this floating-point is incomplete";
    UnicodeEscape "illegal.unicode.esc" "Unicode escape needs four hex digits";
    IntTooLarge "int.number.too.large" "this number is too large";
    FloatTooLarge "fp.number.too.large" "floating-point number is too large";
    FloatTooSmall "fp.number.too.small" "floating-point number is too small";
    // Syntax
    Expected "expected" "something is missing here";
    Expected2 "expected2" "something is missing here";
    Expected3 "expected3" "something is missing here";
    PrematureEof "premature.eof" "file ends too early; a brace may be missing";
    StartOfExpr "illegal.start.of.expr" "an expression cannot start here";
    StartOfStmt "illegal.start.of.stmt" "a statement cannot start here";
    StartOfType "illegal.start.of.type" "a type cannot start here";
    NotStmt "not.stmt" "this is not a statement";
    Member "class.method.or.field.expected" "class, method or field expected";
    StatementHere "statement.not.expected" "a statement must be in a method";
    RuleStatement "switch.case.unexpected.statement" "after -> comes an expression or block";
    DotClass "dot.class.expected" "a type has no value here";
    IllegalDot "illegal.dot" "there is a dot too many here";
    ElseWithoutIf "else.without.if" "this else has no if";
    CatchWithoutTry "catch.without.try" "this catch has no try";
    FinallyWithoutTry "finally.without.try" "this finally has no try";
    TryAlone "try.without.catch.finally.or.resource.decls" "this try has no catch or finally";
    Orphaned "orphaned" "this case is not inside a switch";
    MixedCases "switch.mixing.case.types" "one switch cannot mix -> and :";
    RepeatedModifier "repeated.modifier" "this modifier is repeated";
    MethodName "invalid.meth.decl.ret.type.req" "this method needs a return type";
    ArrayDimension "array.dimension.missing" "the array needs a size or initializer";
    VariableNotAllowed "variable.not.allowed" "a variable cannot be declared here";
    ClassNotAllowed "class.not.allowed" "a class cannot be declared here";
    VarCompound "restricted.type.not.allowed.compound" "var declares only one variable at a time";
    VarArray "restricted.type.not.allowed.array" "var cannot be followed by []";
    RestrictedHere "restricted.type.not.allowed.here" "this word cannot be a type here";
    RestrictedName "restricted.type.not.allowed" "this word cannot name a type";
    EnumAsIdentifier "enum.as.identifier" "enum cannot be used as a name";
    InvalidYield "invalid.yield" "write the class before a method named yield";
    TooDeep "qahwa.too.deep" "this program is nested too deeply";
    TooLarge "qahwa.too.large" "this program is too large";
    // Names and types
    ImplicitPackage "implicit.class.should.not.have.package.declaration" "a file without a class cannot have a package";
    DoesNotExist "doesnt.exist" "this package does not exist";
    CannotDeref "cant.deref" "this type has no fields or methods";
    Access "report.access" "this is private to its class";
    CannotResolve "cant.resolve.location" "this name is not known here";
    CannotResolveArgs "cant.resolve.location.args" "no method has this name";
    AlreadyDefined "already.defined" "this name is already defined";
    DuplicateClass "duplicate.class" "this class is already defined";
    PublicFile "class.public.should.be.in.file" "a public class needs a file of its name";
    Incompatible "prob.found.req" "this type does not fit here";
    BinaryOperator "operator.cant.be.applied.1" "this operator does not work on these types";
    UnaryOperator "operator.cant.be.applied" "this operator cannot be used here";
    Incomparable "incomparable.types" "these two types cannot be compared";
    UnexpectedType "unexpected.type" "a variable is needed here";
    VoidHere "void.not.allowed.here" "a void method has no result";
    CannotApply "cant.apply.symbol" "this method does not take these arguments";
    CannotApplyAny "cant.apply.symbols" "no method accepts these arguments";
    Ambiguous "ref.ambiguous" "more than one method fits equally well";
    NonStatic "non-static.cant.be.ref" "this belongs to an object, not static code";
    AssignFinal "cant.assign.val.to.var" "a final variable cannot be changed";
    ForwardReference "illegal.forward.ref" "this field is used before declaration";
    SelfReference "illegal.self.ref" "this field is used in its initializer";
    CannotInfer "cant.infer.local.var.type" "this variable has no known type";
    MissingBody "missing.meth.body.or.decl.abstract" "this method needs a body or abstract";
    ModifierHere "mod.not.allowed.here" "this modifier is not allowed here";
    ModifierPair "illegal.combination.of.modifiers" "these modifiers exclude each other";
    NoMain "implicit.class.does.not.have.main.method" "a file without a class needs main";
    // Statements
    BreakOutside "break.outside.switch.loop" "break is not inside a switch or loop";
    ContinueOutside "cont.outside.loop" "continue is not inside a loop";
    UnknownLabel "undef.label" "no enclosing statement has label";
    NotLoopLabel "not.loop.label" "label does not belong to a loop";
    LabelInUse "label.already.in.use" "label already in use";
    ReturnOutside "ret.outside.meth" "return is not inside a method";
    BreakOutOfSwitch "break.outside.switch.expression" "break cannot leave a switch expression";
    ContinueOutOfSwitch "continue.outside.switch.expression" "continue cannot leave a switch";
    ReturnOutOfSwitch "return.outside.switch.expression" "return cannot leave a switch expression";
    YieldOutside "no.switch.expression" "yield is not inside a switch expression";
    YieldParen "no.switch.expression.qualify" "yield is not in a switch; write the class before yield as a method name";
    ConstantNeeded "const.expr.req" "a case label must be a constant";
    DuplicateCase "duplicate.case.label" "this case is already there";
    DuplicateDefault "duplicate.default.label" "this switch already has a default";
    Preview "preview.feature.disabled.plural" "this switch type is a preview feature";
    SwitchEmpty "switch.expression.empty" "a switch expression needs a case";
    SwitchNoResult "switch.expression.no.result.expressions" "this switch never gives a value";
    LongString "limit.string" "this constant string is too long";
    // Flow
    NotExhaustive "not.exhaustive" "this switch does not cover every value";
    Unreachable "unreachable.stmt" "this statement can never run";
    MissingReturn "missing.ret.stmt" "this method can end without a value";
    RuleCompletes "rule.completes.normally" "this case can end without a value";
    SwitchCompletes "switch.expression.completes.normally" "this switch can end without a value";
    InitializerCompletes "initializer.must.be.able.to.complete.normally" "this initializer can never finish";
    Unassigned "var.might.not.have.been.initialized" "variable might not have a value yet";
    AssignedTwice "var.might.already.be.assigned" "this final variable might already be set";
    AssignedInLoop "var.might.be.assigned.in.loop" "final variable might be assigned twice in loop";
    FinalParameter "final.parameter.may.not.be.assigned" "a final parameter cannot change";
}
