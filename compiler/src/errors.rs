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
    IllegalChar "illegal.char" "this character cannot be used here";
    UnclosedChar "unclosed.char.lit" "this character literal is not closed";
    EmptyChar "empty.char.lit" "this character literal is empty";
    LineEndInChar "illegal.line.end.in.char.lit" "a character literal cannot contain a line end";
    TwoSurrogates "illegal.char.literal.multiple.surrogates" "this character does not fit in one char";
    EscapeChar "illegal.esc.char" "unknown escape sequence";
    UnclosedString "unclosed.str.lit" "this string is not closed";
    UnclosedText "unclosed.text.block" "this text block is not closed";
    TextOpen "illegal.text.block.open" "a text block must start on a new line after the opening quotes";
    UnclosedComment "unclosed.comment" "this comment is not closed";
    Underscore "illegal.underscore" "an underscore must be between digits";
    HexNumber "invalid.hex.number" "a hexadecimal number needs at least one digit";
    BinaryNumber "invalid.binary.number" "a binary number needs at least one digit";
    OctalDigit "illegal.digit.in.octal.literal" "this digit does not exist in octal, and a leading 0 means octal";
    BinaryDigit "illegal.digit.in.binary.literal" "only 0 and 1 exist in binary";
    MalformedFloat "malformed.fp.lit" "this floating-point number is not complete";
    UnicodeEscape "illegal.unicode.esc" "a Unicode escape needs four hexadecimal digits";
    IntTooLarge "int.number.too.large" "this number is too large";
    FloatTooLarge "fp.number.too.large" "this floating-point number is too large";
    FloatTooSmall "fp.number.too.small" "this floating-point number is too small";
    // Syntax
    Expected "expected" "something is missing here";
    Expected2 "expected2" "something is missing here";
    Expected3 "expected3" "something is missing here";
    Expected4 "expected4" "a class, interface, enum or record is expected here";
    PrematureEof "premature.eof" "the file ends too early; a closing brace may be missing";
    StartOfExpr "illegal.start.of.expr" "an expression cannot start here";
    StartOfStmt "illegal.start.of.stmt" "a statement cannot start here";
    StartOfType "illegal.start.of.type" "a type cannot start here";
    NotStmt "not.stmt" "this is not a statement";
    Member "class.method.or.field.expected" "a class, method or field is expected here";
    StatementHere "statement.not.expected" "a statement must be inside a method";
    RuleStatement "switch.case.unexpected.statement" "after -> comes an expression, a block or a throw";
    DotClass "dot.class.expected" "a type cannot be used as a value";
    IllegalDot "illegal.dot" "there is a dot too many here";
    ElseWithoutIf "else.without.if" "this else has no if";
    CatchWithoutTry "catch.without.try" "this catch has no try";
    FinallyWithoutTry "finally.without.try" "this finally has no try";
    TryAlone "try.without.catch.finally.or.resource.decls" "this try has no catch, finally or resources";
    Orphaned "orphaned" "this case or default is not inside a switch";
    MixedCases "switch.mixing.case.types" "one switch cannot mix -> and : cases";
    RepeatedModifier "repeated.modifier" "this modifier is repeated";
    MethodName "invalid.meth.decl.ret.type.req" "this method has no return type";
    ArrayDimension "array.dimension.missing" "the array needs a size or an initializer";
    VariableNotAllowed "variable.not.allowed" "a variable cannot be declared here";
    ClassNotAllowed "class.not.allowed" "a class cannot be declared here";
    VarCompound "restricted.type.not.allowed.compound" "var can declare only one variable at a time";
    VarArray "restricted.type.not.allowed.array" "var cannot be followed by [] after the name";
    RestrictedHere "restricted.type.not.allowed.here" "this word cannot be used as a type here";
    RestrictedName "restricted.type.not.allowed" "this word cannot be the name of a type";
    InvalidYield "invalid.yield" "to call a method named yield, write its class in front";
    TooDeep "qahwa.too.deep" "this program is nested too deeply";
    TooLarge "qahwa.too.large" "this program is too large";
    // Names and types
    ImplicitPackage "implicit.class.should.not.have.package.declaration" "a file without a class cannot have a package";
    DoesNotExist "doesnt.exist" "this package does not exist";
    CannotDeref "cant.deref" "a value of this type has no fields or methods";
    Access "report.access" "this is private to its class";
    CannotResolve "cant.resolve.location" "this name is not known here";
    CannotResolveArgs "cant.resolve.location.args" "no method has this name";
    AlreadyDefined "already.defined" "this name is already defined";
    DuplicateClass "duplicate.class" "this class is already defined";
    PublicFile "class.public.should.be.in.file" "a public class must be in a file with its name";
    Incompatible "prob.found.req" "this type does not fit here";
    BinaryOperator "operator.cant.be.applied.1" "this operator does not work on these two types";
    UnaryOperator "operator.cant.be.applied" "this operator does not work on this type";
    Incomparable "incomparable.types" "these two types cannot be compared";
    UnexpectedType "unexpected.type" "a variable is needed here";
    VoidHere "void.not.allowed.here" "this method returns nothing, so its result cannot be used";
    CannotApply "cant.apply.symbol" "this method does not accept these arguments";
    CannotApplyAny "cant.apply.symbols" "no version of this method accepts these arguments";
    Ambiguous "ref.ambiguous" "more than one version of this method fits equally well";
    NonStatic "non-static.cant.be.ref" "this belongs to an object, but the code here is static";
    AssignFinal "cant.assign.val.to.var" "a final variable cannot be changed";
    ForwardReference "illegal.forward.ref" "this field is used before it is declared";
    SelfReference "illegal.self.ref" "this field is used in its own initializer";
    CannotInfer "cant.infer.local.var.type" "the type of this variable cannot be worked out";
    MissingBody "missing.meth.body.or.decl.abstract" "this method has no body";
    ModifierHere "mod.not.allowed.here" "this modifier is not allowed here";
    ModifierPair "illegal.combination.of.modifiers" "these modifiers exclude each other";
    NoMain "implicit.class.does.not.have.main.method" "a file without a class needs a main method";
    // Statements
    BreakOutside "break.outside.switch.loop" "this break is not inside a switch or loop";
    ContinueOutside "cont.outside.loop" "this continue is not inside a loop";
    UnknownLabel "undef.label" "no enclosing statement has this label";
    NotLoopLabel "not.loop.label" "this label does not belong to a loop";
    LabelInUse "label.already.in.use" "this label is already in use";
    ReturnOutside "ret.outside.meth" "this return is not inside a method";
    BreakOutOfSwitch "break.outside.switch.expression" "a break cannot leave a switch expression";
    ContinueOutOfSwitch "continue.outside.switch.expression" "a continue cannot leave a switch expression";
    ReturnOutOfSwitch "return.outside.switch.expression" "a return cannot leave a switch expression";
    YieldOutside "no.switch.expression" "this yield is not inside a switch expression";
    YieldParen "no.switch.expression.qualify" "this yield is not inside a switch expression; a method with this name needs its class in front";
    ConstantNeeded "const.expr.req" "a case label must be a constant";
    ConstantLabel "constant.label.not.compatible" "this label does not fit the value of the switch";
    DuplicateCase "duplicate.case.label" "this case is already there";
    DuplicateDefault "duplicate.default.label" "this switch already has a default";
    Preview "preview.feature.disabled.plural" "a switch on this type is a preview feature of Java";
    SwitchEmpty "switch.expression.empty" "a switch expression needs at least one case";
    SwitchNoResult "switch.expression.no.result.expressions" "this switch expression never gives a value";
    LongString "limit.string" "this constant string is too long";
    // Flow
    NotExhaustive "not.exhaustive" "this switch expression does not cover every value";
    Unreachable "unreachable.stmt" "this statement can never run";
    MissingReturn "missing.ret.stmt" "this method can end without returning a value";
    RuleCompletes "rule.completes.normally" "this case can end without giving a value";
    SwitchCompletes "switch.expression.completes.normally" "this switch expression can end without giving a value";
    InitializerCompletes "initializer.must.be.able.to.complete.normally" "this initializer can never finish";
    Unassigned "var.might.not.have.been.initialized" "this variable might not have a value yet";
    AssignedTwice "var.might.already.be.assigned" "this final variable might already have a value";
    AssignedInLoop "var.might.be.assigned.in.loop" "this final variable might be assigned more than once in the loop";
    FinalParameter "final.parameter.may.not.be.assigned" "a final parameter cannot be changed";
}
