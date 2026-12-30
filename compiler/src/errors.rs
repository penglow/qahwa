//! Every error the compiler reports, with the key `javac` uses for it and a plain sentence.
//! The keys are in `error_keys.txt`, one to a line, in this order.
macro_rules! errors {
    ($($name:ident;)*) => {
        #[derive(Clone, Copy, PartialEq, Eq, Debug)]
        pub enum Error { $($name),* }
        impl Error {
            /// How many errors there are, and how many lines the keys have.
            pub const COUNT: usize = [$(Error::$name as usize),*].len();
            /// The key `javac` uses, from the text of all keys, one to a line.
            pub fn key(self, keys: &[u8]) -> &str {
                let mut skip = self as usize;
                let mut start = 0;
                let mut at = 0;
                while at < keys.len() {
                    if keys[at] == b'\n' {
                        if skip == 0 {
                            return core::str::from_utf8(&keys[start..at]).unwrap_or("");
                        }
                        skip -= 1;
                        start = at + 1;
                    }
                    at += 1;
                }
                core::str::from_utf8(&keys[start..]).unwrap_or("")
            }
        }
    };
}
errors! {
    IllegalChar; ForeignDigit; UnclosedChar; EmptyChar; LineEndInChar; TwoSurrogates; EscapeChar; UnclosedString;
    UnclosedText; TextOpen; UnclosedComment; Underscore; HexNumber; BinaryNumber; OctalDigit; BinaryDigit;
    MalformedFloat; UnicodeEscape; IntTooLarge; FloatTooLarge; FloatTooSmall; Expected; Expected2; Expected3;
    PrematureEof; StartOfExpr; StartOfStmt; StartOfType; NotStmt; Member; StatementHere; RuleStatement;
    DotClass; IllegalDot; ElseWithoutIf; CatchWithoutTry; FinallyWithoutTry; TryAlone; Orphaned; MixedCases;
    RepeatedModifier; ComponentModifier; RecordField; RecordInit; RecordComponentName; RecordOldArray; RecordPatternAnno; InvalidSuperRecord;
    InvalidCanonical; NonCanonical; InvalidAccessor; MethodName; ArrayDimension; VariableNotAllowed; ClassNotAllowed; DiamondArray;
    VarCompound; VarArray; RestrictedHere; RestrictedName; RestrictedUse; AssertAsIdentifier; EnumAsIdentifier; ConstantLate;
    ThisAsIdentifier; UnexpectedLambda; UnexpectedRef; InvalidRef; RefThrows; LambdaNeither; NotFunctional; LambdaParameter;
    DefaultLabel; PatternExpected; UnderscoreUse; UnderscoreField; UnderscoreArray; ParenType; InvalidYield; TooDeep;
    TooLarge; TooComplex; ImplicitPackage; DoesNotExist; CannotDeref; Access; NotPublic; ClassAccess;
    NotCanonical; CannotResolve; CannotResolveArgs; CannotResolveParams; AlreadyDefined; BindingExists; DefinedInBlock; DuplicateClass;
    PublicFile; Incompatible; BinaryOperator; UnaryOperator; Incomparable; AssignThis; UnexpectedType; VoidHere;
    CannotApply; CannotApplyAny; WrongTypeArguments; CannotApplyDiamond; CannotApplyDiamonds; Ambiguous; NonStatic; AssignFinal;
    ForwardReference; SelfReference; CannotInfer; MissingBody; BadInitializer; SizeAndValues; ModifierHere; ModifierPair;
    NoMain; BreakOutside; ContinueOutside; UnknownLabel; NotLoopLabel; LabelInUse; ReturnOutside; BreakOutOfSwitch;
    ContinueOutOfSwitch; ReturnOutOfSwitch; YieldOutside; YieldParen; NoRecord; PatternInfer; PatternCount; TotalAndDefault;
    TwoTotals; Dominated; GuardFalse; GuardNotAllowed; CannotAssignGuard; FlowToPattern; FlowFromPattern; EnumLabel;
    LabelType; InvalidCaseCombination; ConstantNeeded; DuplicateCase; DuplicateDefault; Preview; SwitchEmpty; SwitchNoResult;
    LongString; StringOverflow; LimitParameters; LimitCode; NotExhaustive; NotExhaustiveStatement; Unreachable; MissingReturn;
    RuleCompletes; SwitchCompletes; InitializerCompletes; Unassigned; AssignedTwice; AssignedInLoop; FinalParameter; ResolveType;
    ResolveArgs; ResolveParams; ImportTwice; ImportTwiceStatic; ImportOwn; NoModule; ModuleDecl; OtherModule;
    CyclicClass; FinalClass; InheritSealed; SealedNoSubclass; InvalidPermits; SealedLocal; InterfaceExpected; NonSealedNoParent;
    SealedDiffPackage; NotInterface; NotClass; TypeNeeded; TypeVarDeref; RepeatedInterface; NotAbstract; Clash;
    OverrideStatic; OverrideMethod; OverrideAccess; OverrideResult; OverrideObject; OverridesNothing; OverrideOnStatic; AnnotationHere;
    AttributeMustBeConstant; VarargsAndReceiver; AnnotationHereToType; TypeAnnotationInadmissible; SafeVarargsHere; InvalidAnnotationMemberType; CyclicAnnotationElement; MissingDefaultValue;
    MissingDefaultValue1; AnnotationValueNotAllowable; AnnotationMustBeAnnotation; AnnotationNotValidForType; AnnotationMustBeNameValue; AnnotationMemberClash; AnnotationThrows; EnumConstantRequired;
    ExpressionNotAllowable; DuplicateMemberValue; RepeatedTarget; AnnotationDeclHere; AnnotationExtends; AnnotationTypeParams; AnnotationMembersParams; AnnotationMembersTypeParams;
    DuplicateAnnotation; RepNoValue; RepValueReturn; RepElemNonDefault; RepRetention; RepTarget; RepNotDocumented; RepNotInherited;
    RepNotApplicable; RepAndContainer; IncorrectReceiverType; IncorrectCtorReceiverType; IncorrectReceiverName; IncorrectCtorReceiverName; ToplevelCtorReceiver; AbstractBody;
    InterfaceBody; NativeBody; InitializerHere; CannotCreate; CannotCreateEnum; EnumCantBeGeneric; EnumNoSubclassing; EnumNotExtensible;
    NonSealedExpected; LocalExtendSealed; EnumConstantExpected; EnumNoFinalize; IllegalEnumStaticRef; AbstractCall; StaticInterfaceCall; CallInConstructor;
    CallAboveEnum; SecondCall; CallHere; EndlessConstructor; EarlyUse; EarlyAssign; EarlyReturn; NotEnclosing;
    DefaultCall; ArrayNeeded; InitializerType; ForEachType; StringNeeded; ArrayAndVariable; VariableOldArray; VariableLast;
    TypeCount; NoTypeParameters; TypeBounds; VariableBounds; MissingArguments; RawOuter; StaticOfGeneric; TwoArguments;
    GenericArray; UnsafeTest; SameErasure; SameErasureAbove; SameErasureTwo; SameErasureHidden; ResultsOfOne; TwoBodies;
    UnassignedDefault; OuterNeeded; OuterOfStatic; StaticWithOuter; OuterInScope; LocalFromStatic; InterfaceWithOuter; InterfaceArguments;
    InterfaceTypeArguments; DiamondMethod; NotFinal; Unreported; UnreportedConstructor; UnreportedClose; CaughtBefore; NeverThrown;
    OverrideThrows; GenericThrowable; CatchRelated; CatchAssigned; ResourceAssigned; ResourceNotFinal; ResourceVariable;
}
