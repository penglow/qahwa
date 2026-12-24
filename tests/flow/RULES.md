# Control-flow tests: rules covered

Rule names are the sentence names of experiments/testing/jls (JLS 25).

| Rule | Tests |
|---|---|
| 6.3-310#1 | FieldForward, ShadowField |
| 6.3-520 | BadUseAfterBlock, BadUseBeforeDecl, LocalScope |
| 6.3-530 | BadForVarAfterLoop, LocalScope |
| 6.4.1-310 | ShadowField |
| 6.4.1-320 | ShadowField |
| 6.4-200 | BadRedeclareArgs, BadRedeclareParam |
| 6.4-210 | BadDuplicateLocal, BadForRedeclare, BadShadowInBlock, LocalScope |
| 7.3-125#1 | BadCompactNoMain, CompactMain, CompactStaticMain |
| 7.3-126#1 | CompactMain |
| 8.4.3.2-100 | Recursion |
| 8.4.7-240 | BadMissingReturnIf, BadMissingReturnIfFalse, BadMissingReturnLoopBreak, BadMissingReturnSwitch, NoReturnNeeded |
| 12.1.4-110-A | CompactStaticMain |
| 12.1.4-110-B | CompactMain, MainOtherOverload |
| 12.1.4-120-A#1 | MainPrefersArgs |
| 12.1.4-120-B#1 | MainNoArgs |
| 12.1.4-120-A#2 | CompactStaticMain |
| 12.1.4-120-B#2 | MainNoArgs |
| 12.1.4-120-B#3 | CompactMain |
| 14.5-170#1 | DanglingElse |
| 14.7-200 | LabelNames |
| 14.7-210 | BadDuplicateLabel |
| 14.7-220#1 | LabelNames |
| 14.7-300 | LabelNames |
| 14.7-310#1 | LabeledBreakContinue |
| 14.8-200 | VoidReturn |
| 14.9-100 | Loops |
| 14.11.1-210#2 | SwitchConstants |
| 14.11.1-230 | BadNonConstantCase, SwitchConstants |
| 14.11.1-270-A | BadDuplicateCase, BadDuplicateCaseValue |
| 14.11.1-270-C | BadDuplicateDefault |
| 14.11.1-300-C | BadCaseOutOfRange |
| 14.11.2-100 | SwitchOld |
| 14.11.3-200-C-A#1 | SwitchArrowStatement |
| 14.11.3-200-C-B#1 | SwitchArrowStatement |
| 14.11.3-200-C-D#1 | SwitchOld |
| 14.11.3-300-A | SwitchOld |
| 14.12-320 | Loops |
| 14.13-300#1 | Loops |
| 14.14-100-A | Loops |
| 14.15-300#1 | LabeledBreakContinue |
| 14.15-300#2 | LabeledBlockBreak |
| 14.15-400 | BadBreakOutside, BadBreakUnknownLabel |
| 14.15-410#1 | BadBreakAcrossSwitchExpr |
| 14.16-300#1 | LabeledBreakContinue |
| 14.16-300#2 | BadContinueBlockLabel |
| 14.16-400 | BadContinueOutside, BadContinueSwitch |
| 14.17-310 | BadReturnInSwitchExpr |
| 14.17-320 | BadBareReturn |
| 14.17-330 | BadReturnValueInVoid |
| 14.17-340 | BadReturnNarrowing |
| 14.17-400 | VoidReturn |
| 14.17-410#2 | UncaughtDivide |
| 14.17-410#3 | Recursion |
| 14.21-300 | BadYieldOutside |
| 14.21-400#3 | SwitchExprColon |
| 14.22-100 | BadAfterBreak, BadAfterContinue, BadAfterReturn |
| 14.22-300-I | BadMissingReturnIfFalse |
| 14.22-300-L | BadAfterSwitchReturns |
| 14.22-300-V | BadAfterReturn |
| 14.22-300-G-B | LabeledBlockBreak |
| 14.22-300-L-D | BadMissingReturnSwitch |
| 14.22-300-R-A | BadAfterInfiniteWhile, NoReturnNeeded |
| 14.22-300-R-B | BadMissingReturnLoopBreak |
| 14.22-300-S-A | BadAfterInfiniteDo |
| 14.22-300-I.1 | IfFalseAllowed |
| 14.22-300-R.1 | BadWhileFalse |
| 14.22-300-T.1 | BadForFalse |
| 14.22-300-I.2 | NoReturnNeeded |
| 14.22-300-B.3 | BadAfterBreak, BadAfterContinue |
| 14.22-300-I.4 | IfFalseAllowed |
| 15.12.2.2-220 | BadNoApplicable, PrimitiveOverloads |
| 15.12.2.5-100#2 | PrimitiveOverloads |
| 15.12.2.5-530#1 | BadAmbiguousOverload |
| 15.12.3-100 | Recursion |
| 15.12.3-300-A-A | BadInstanceFromStatic |
| 15.17.2-210#3 | UncaughtDivide |
| 15.28.1-110 | BadSwitchRuleCompletes |
| 15.28.1-120 | BadSwitchExprNoResult |
| 15.28.1-130 | BadSwitchExprNotExhaustive |
| 15.28.1-410-C | SwitchExprType |
| 15.28.2-200-C-A#1 | SwitchExprArrow |
| 15.28.2-200-C-B#1 | SwitchExprArrow |
| 15.28.2-200-C-D#1 | SwitchExprColon |
| 15.28.2-300-B | SwitchExprArrow |
| 15.28-200#2 | BadLongSelector |
| 16.1.2-100-A | BadUnassignedAnd, DefiniteOk |
| 16.1.3-100-A | BadUnassignedOr, DefiniteOk |
| 16.1.5-100 | DefiniteOk |
| 16.1.5-200-A | BadUnassignedConditional |
| 16.2.7-100-A | BadUnassignedIf |
| 16.2.7-110-A | DefiniteOk |
| 16.2.9-100-A | BadUnassignedSwitch, DefiniteOk |
| 16.2.10-100-A | BadUnassignedBreak, BadUnassignedWhile |
| 16.2.11-100-A | BadUnassignedContinue |
| 16.2.12-100-A | BadUnassignedFor |
| 16-100 | BadCompoundUnassigned, BadUnassigned |
| 16-200 | BadFinalInLoop, BadFinalInit, BadFinalMaybeTwice, BadFinalTwice, FinalOnce |

## Not covered

| Rules | Why |
|---|---|
| 6.3 packages, imports, types, patterns, catch, resources, lambdas | Outside milestone 1 |
| 6.4.1 type and package shadowing, 6.4.2 obscuring | Needs types, packages or imports |
| 6.4-220, 6.4-230 | Catch parameters and local classes are outside milestone 1 |
| 7.3 modules, host system, automatic imports | Not observable within milestone 1 |
| 14.4 var, repeated final, unnamed locals | No test |
| 14.11, 14.21, 15.28 patterns, null, enum, String selectors, MatchException | Needs references |
| 14.22 try, synchronized, assert, enhanced for, constructors, local classes | Outside milestone 1 |
| 14.22 empty statement, empty switch, switch-rule completion (300-M) | No dedicated test |
| 15.12 instance, interface, generic, boxing and varargs phases | Needs objects |
| 16 try, lambdas, constructors | Outside milestone 1 |
| 16 blank final static fields | No test |
| 16.1.1 constant expressions, 16.1.4 `!` | Only exercised indirectly (DefiniteOk, IfFalseAllowed) |
