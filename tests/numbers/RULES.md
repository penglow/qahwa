# Number rules and their tests

Rule names are those of `experiments/testing/jls`.

| Rule | Tests |
| --- | --- |
| 3.10.1-210#2 | BadUnderscoreAfterPrefix |
| 3.10.1-220#2 | BadOctalDigit, BadUnderscoreTrailing |
| 3.10.1-720 | BadIntParenMin, BadIntTooLarge, IntLiteralBases |
| 3.10.1-760 | BadHexTooLarge |
| 3.10.1-820 | BadLongTooLarge, LongLiteralBases |
| 3.10.1-860 | BadHexLongTooLarge |
| 3.10.2-120#1 | FloatLiterals |
| 3.10.2-130#1 | FloatLiterals |
| 3.10.2-260 | BadFloatTooLarge |
| 3.10.2-280 | BadDoubleTooSmall |
| 3.10.2-290 | FloatLiterals |
| 3.10.4-210 | BadCharTwo |
| 3.10.4-300#2 | BadCharSupplementary |
| 3.10.4-300#3 | CharLiterals |
| 4.2.1-100-A | IntegralRanges |
| 4.2.1-100-B | IntegralRanges |
| 4.2.1-100-C | IntLiteralBases, IntegralRanges |
| 4.2.1-100-D | IntegralRanges |
| 4.2.1-100-E | IntegralRanges |
| 4.2.2-200#1 | PromoteToLongFloatDouble |
| 4.2.2-200#2 | PromoteToLongFloatDouble |
| 4.2.2-210#1 | PromoteByteShortChar |
| 4.2.2-210#2 | PromoteByteShortChar |
| 4.2.2-220 | IntOverflow |
| 4.2.2-400-B | IntDivByZero |
| 4.2.3-220#1 | NegativeZero |
| 4.2.3-220#2 | NegativeZero |
| 4.2.4-200 | PromoteToLongFloatDouble |
| 4.2.4-210#1 | PromoteToLongFloatDouble |
| 4.2.4-210#2 | PromoteToLongFloatDouble |
| 4.2.4-220#1 | PromoteToLongFloatDouble |
| 4.2.4-220#2 | PromoteToLongFloatDouble |
| 5.1.2-200-A | OverloadPrimitive, WideningSignExtend |
| 5.1.2-200-B | OverloadPrimitive |
| 5.1.2-200-C | OverloadPrimitive |
| 5.1.2-200-D | OverloadPrimitive |
| 5.1.2-300#1 | WideningPrecision |
| 5.1.2-300#2 | WideningPrecision |
| 5.1.2-400 | WideningSignExtend |
| 5.1.2-410 | WideningSignExtend |
| 5.1.2-420 | WideningPrecision |
| 5.1.2-500 | WideningPrecision |
| 5.1.3-200 | ByteToChar |
| 5.1.3-300#1 | NarrowIntegral |
| 5.1.3-300#2 | NarrowIntegral |
| 5.1.3-310#1 | NarrowIntegral |
| 5.1.3-310#2 | NarrowIntegral |
| 5.1.3-320-A-A | FpToIntSpecial |
| 5.1.3-320-A-B#1 | FpToIntRounding |
| 5.1.3-320-A-B-A | FpToIntRounding |
| 5.1.3-320-A-B-B | FpToIntRounding |
| 5.1.3-320-A-C-A | FpToIntSpecial |
| 5.1.3-320-A-C-B | FpToIntSpecial |
| 5.1.3-320-B-A | FpToIntRounding |
| 5.1.3-320-B-B | FpToIntRounding, FpToIntSpecial |
| 5.1.3-330#1 | DoubleToFloat |
| 5.1.3-330#2 | DoubleToFloat |
| 5.1.3-330#3 | FpToIntSpecial |
| 5.2-100 | BadArgumentNarrowing, BadAssignDoubleToFloat, BadByteSum, BadCharNegative, BadConstantTooBig, BadLongConstantNarrow, BadNonConstantNarrow, ConstantNarrowing |
| 5.6-200-A | UnaryPromotion |
| 5.6-200-C | PromoteByteShortChar |
| 5.6-200-D#2 | ShiftPromotion |
| 5.6-200-D#3 | ShiftPromotion |
| 5.6-500#1 | BadByteSum |
| 5.6-500#2 | PromoteByteShortChar |
| 4.2.4-310 | FloatPrecision |
| 4.2.4-350 | NanComparisons |
| 15.7-100 | EvaluationOrder |
| 15.7.1-100 | EvaluationOrder |
| 15.7.1-110 | CompoundLeftSavedFirst |
| 15.7.2-110 | DivisorEvaluatedBeforeThrow |
| 15.7.4-100#2 | EvaluationOrder |
| 15.12.2.5-530-C | BadOverloadAmbiguous |
| 15.14.2-120 | BadIncrementValue |
| 15.14.2-200#2 | ByteShortIncrement |
| 15.14.2-200#3 | ByteShortIncrement, CharArithmetic |
| 15.14.2-200#5 | ByteShortIncrement, IncrementInExpression |
| 15.14.3-200#2 | ByteShortIncrement |
| 15.14.3-200#5 | ByteShortIncrement |
| 15.15.1-200#2 | IncrementInExpression |
| 15.15.1-200#5 | ByteShortIncrement, IncrementInExpression |
| 15.15.1-210#1 | BadPreIncrementFinal |
| 15.15.1-210#2 | BadPreIncrementFinal |
| 15.15.3-200 | UnaryPromotion |
| 15.15.4-200 | UnaryPromotion |
| 15.15.4-210#2 | LongOverflow |
| 15.15.4-210#3 | IntOverflow |
| 15.15.4-220#1 | NegativeZero |
| 15.15.4-220#2 | NegativeZero |
| 15.15.4-220-C | NegativeZero |
| 15.15.5-100 | BadComplementDouble |
| 15.15.5-200#1 | BitwiseOps |
| 15.15.5-200#2 | BitwiseOps |
| 15.15.6-100 | BadNotInt |
| 15.16-310 | BadBooleanToInt |
| 15.16-320 | CastPrecedence |
| 15.17.1-200#1 | IntOverflow, LongOverflow |
| 15.17.1-300-A | FloatSpecialArithmetic |
| 15.17.1-300-C | FloatSpecialArithmetic |
| 15.17.2-200#1 | DivRemainderSigns |
| 15.17.2-200#3 | DivRemainderSigns |
| 15.17.2-210#1 | MinDivMinusOne |
| 15.17.2-210#2 | MinDivMinusOne |
| 15.17.2-210#3 | CharDivByZero, CompoundDivByZero, DivisorEvaluatedBeforeThrow, IntDivByZero, LongDivByZero |
| 15.17.2-300-A | FloatDivByZero |
| 15.17.2-300-B | FloatDivByZero |
| 15.17.2-300-C | FloatSpecialArithmetic |
| 15.17.2-300-F#1 | FloatDivByZero |
| 15.17.2-300-G#1 | FloatDivByZero |
| 15.17.3-200 | DivRemainderSigns |
| 15.17.3-210 | MinDivMinusOne |
| 15.17.3-220#1 | DivRemainderSigns |
| 15.17.3-230 | IntRemByZero, LongRemByZero |
| 15.17.3-310-A | FloatRemainder |
| 15.17.3-310-B | FloatRemainder |
| 15.17.3-310-C | FloatRemainder |
| 15.17.3-310-D | FloatRemainder |
| 15.17.3-310-E | FloatRemainder |
| 15.17.3-310-F | FloatRemainder |
| 15.17.3-400#1 | FloatDivByZero |
| 15.18-210 | BadAddBoolean |
| 15.18.2-320 | FloatPrecision |
| 15.18.2-400#1 | IntOverflow, LongOverflow |
| 15.18.2-400#2 | IntOverflow |
| 15.18.2-500-B | FloatSpecialArithmetic |
| 15.18.2-500-C | FloatSpecialArithmetic |
| 15.18.2-500-E | FloatSpecialArithmetic |
| 15.18.2-500-F | FloatSpecialArithmetic |
| 15.18.2-500-I.1 | FloatPrecision |
| 15.18.2-500-I.2#1 | FloatPrecision |
| 15.18.2-620#2 | NegativeZero |
| 15.19-210 | BadShiftCountFloat, BadShiftFloat |
| 15.19-400 | ShiftLongCounts |
| 15.19-410 | ShiftIntCounts |
| 15.19-420#1 | ShiftIntCounts |
| 15.19-430 | ShiftIntCounts |
| 15.19-430-B | ShiftIntCounts, ShiftPromotion |
| 15.19-430-C | ShiftLongCounts |
| 15.20.1-100 | BadCompareBoolean |
| 15.20.1-130 | MixedComparisonRounds |
| 15.20.1-200-A | NanComparisons |
| 15.21-200#2 | BadEqualIntBoolean |
| 15.21.1-120 | MixedComparisonRounds |
| 15.21.1-200-A | NanComparisons |
| 15.21.1-200-A.1 | NanComparisons |
| 15.22-200#2 | BadAndIntBoolean |
| 15.22.1-200 | BitwiseOps |
| 15.22.1-210 | BitwiseOps |
| 15.22.1-220 | BitwiseOps |
| 15.22.2-200 | BooleanNonShortCircuit |
| 15.22.2-210 | BooleanNonShortCircuit |
| 15.22.2-220 | BooleanNonShortCircuit |
| 15.23-100 | BooleanNonShortCircuit |
| 15.23-200 | BadConditionalAndInt |
| 15.23-430#2 | BooleanNonShortCircuit |
| 15.24-100 | BooleanNonShortCircuit |
| 15.24-430#2 | BooleanNonShortCircuit |
| 15.25-500#1 | ConditionalOnlyChosen |
| 15.25-510-A | ConditionalNumeric |
| 15.25-510-B | ConditionalNumeric |
| 15.25-520 | ConditionalNumeric |
| 15.25-540 | ConditionalOnlyChosen |
| 15.26-400#1 | IncrementInExpression |
| 15.26-410 | BadAssignFinal |
| 15.26.1-100 | BadAssignLongToInt |
| 15.26.2-100 | BadCompoundBoolean |
| 15.26.2-300-B#1 | CompoundLeftSavedFirst |
| 15.26.2-300-C#1 | CompoundLeftSavedFirst |
| 15.26.2-300-C#2 | CompoundDivByZero |
| 15.26.2-300-D | CharArithmetic, CompoundHiddenCast |
| 15.29-110 | ConstantFolding |
| 15.29-110-A | ConstantFolding |
| 15.29-110-B | ConstantFolding |
| 15.29-110-C#1 | ConstantFolding |
| 15.29-110-D | ConstantFolding |
| 15.29-110-E | ConstantFolding |
| 15.29-110-F | ConstantFolding |
| 15.29-110-G | ConstantFolding |
| 15.29-110-H | ConstantFolding |
| 15.29-110-J | ConstantFolding |
| 15.29-110-K | ConstantFolding |
| 15.29-110-M | BadNonConstantNarrow, ConstantNarrowing |

## Not covered

Rows the index classes as `static` or `text` are definitions or explanation and are not listed.

| Why | Rules |
| --- | --- |
| objects and reference types (later milestone) | 3.10.2-270, 4.2.2-400-A, 4.2.2-400-C, 4.2.4-400-A, 4.2.4-400-B, 5.2-300, 5.2-500-A, 5.2-500-B, 5.2-500-C, 15.14.2-200#4, 15.14.3-200#4, 15.15.1-200#4, 15.15.2-200#4, 15.15.6-200#1, 15.16-210-A, 15.16-210-C, 15.20.2-200, 15.20.2-200-A, 15.20.2-200-B, 15.20.2-200-C, 15.20.2-200-C-A, 15.20.2-200-C-B, 15.20.2-300, 15.20.2-300-A, 15.20.2-300-B, 15.20.2-300-D, 15.20.2-300-D-A, 15.20.2-300-D-B, 15.21-200#1, 15.21.2-200, 15.21.2-300, 15.21.3-110#1, 15.21.3-110#2, 15.23-400, 15.23-420#1, 15.24-400, 15.24-420#1, 15.25-500#2, 15.25-530, 15.26.1-300, 15.26.1-300-A#1, 15.26.1-300-A#2, 15.26.1-300-B#1, 15.26.1-300-B#2, 15.26.1-300-C, 15.26.1-300-D |
| not cited by any test (some are exercised in passing) | 3.10.4-220, 4.2-120, 4.2-300, 4.2.1-100, 4.2.2-400, 4.2.3-100, 4.2.3-110#1, 4.2.3-110#2, 4.2.3-110#3, 4.2.3-120, 4.2.3-120-A, 4.2.3-120-B, 4.2.3-120-C, 4.2.3-120-D, 4.2.3-130#1, 4.2.3-130#2, 4.2.3-140#1, 4.2.3-140#2, 4.2.3-150, 4.2.3-200#1, 4.2.3-200#2, 4.2.3-210#1, 4.2.3-210#2, 4.2.4-230, 4.2.4-400, 5.1.2-200, 5.1.2-430, 5.1.3-320, 5.1.3-320-A, 5.1.3-320-A-B#2, 5.1.3-320-A-C, 5.1.3-320-B, 5.1.3-400, 5.2-500, 4.2.4-320, 4.2.4-330, 4.2.4-340, 15.14.2-200#1, 15.14.2-210#1, 15.14.2-210#2, 15.14.3-120, 15.14.3-200#1, 15.14.3-200#3, 15.14.3-210#1, 15.14.3-210#2, 15.15.1-110, 15.15.1-200#1, 15.15.1-200#3, 15.15.2-110, 15.15.2-200#1, 15.15.2-200#2, 15.15.2-200#3, 15.15.2-200#5, 15.15.2-210#1, 15.15.2-210#2, 15.15.3-100, 15.15.4-100, 15.15.4-210#1, 15.15.4-210#4, 15.15.4-220#3, 15.15.4-220-A#1, 15.15.4-220-A#2, 15.15.4-220-B, 15.15.6-200#2, 15.16-210, 15.16-210-B, 15.16-400, 15.17-200, 15.17-320, 15.17-330, 15.17.1-100, 15.17.1-110, 15.17.1-120, 15.17.1-130, 15.17.1-200#2, 15.17.1-300, 15.17.1-300-B, 15.17.1-300-D#1, 15.17.1-300-D#2, 15.17.1-300-E, 15.17.1-300-E.1, 15.17.1-300-E.2#1, 15.17.1-300-E.2#2, 15.17.1-400, 15.17.2-100#1, 15.17.2-100#2, 15.17.2-200#2, 15.17.2-300, 15.17.2-300-D#1, 15.17.2-300-D#2, 15.17.2-300-E#1, 15.17.2-300-E#2, 15.17.2-300-F#2, 15.17.2-300-G#2, 15.17.2-300-H, 15.17.2-300-H.1, 15.17.2-300-H.2#1, 15.17.2-300-H.2#2, 15.17.2-400, 15.17.3-220#2, 15.17.3-310, 15.17.3-400#2, 15.18-300, 15.18.2-100, 15.18.2-110, 15.18.2-220, 15.18.2-230, 15.18.2-300, 15.18.2-310, 15.18.2-500, 15.18.2-500-A, 15.18.2-500-D, 15.18.2-500-G, 15.18.2-500-H, 15.18.2-500-I, 15.18.2-500-I.2#2, 15.18.2-600, 15.18.2-610, 15.18.2-620#1, 15.18.2-700, 15.19-420#2, 15.19-420#3, 15.19-430-A, 15.20.1-120, 15.20.1-200, 15.20.1-200-B, 15.20.1-200-C, 15.20.1-210-A, 15.20.1-210-B, 15.20.1-210-C, 15.20.1-210-D, 15.21-130, 15.21-300, 15.21.1-110, 15.21.1-200, 15.21.1-200-B, 15.21.1-200-C, 15.21.1-200-C.1, 15.21.1-210, 15.21.1-210-A, 15.21.1-210-B, 15.21.2-400, 15.22-120, 15.22-130, 15.22-140, 15.22-150, 15.22-200#1, 15.23-410, 15.23-420#2, 15.23-430#1, 15.24-200, 15.24-410, 15.24-420#2, 15.24-430#1, 15.25-210, 15.25-220, 15.25-510, 15.26-200, 15.26-400#2, 15.26.1-200, 15.26.1-500, 15.26.1-500-A#1, 15.26.1-500-A#2, 15.26.1-500-B#1, 15.26.1-500-B#2, 15.26.1-500-C, 15.26.2-200, 15.26.2-300-A#1, 15.26.2-300-A#2, 15.26.2-300-B#2 |
| arrays (later milestone) | 5.2-500-D, 15.21.3-200, 15.21.3-300, 15.26.1-400, 15.26.1-400-A#1, 15.26.1-400-A#2, 15.26.1-400-B#1, 15.26.1-400-B#2, 15.26.1-400-C#1, 15.26.1-400-C#2, 15.26.1-400-D, 15.26.1-400-E#1, 15.26.1-400-E#2, 15.26.1-400-F, 15.26.1-400-F.1#1, 15.26.1-400-F.1#2, 15.26.1-400-F.1#3, 15.26.1-400-F.1-A, 15.26.1-400-F.1-A.1, 15.26.1-400-F.1-B, 15.26.1-400-F.1-B.2#1, 15.26.1-400-F.1-B.2#2, 15.26.1-400-F.1-B.3, 15.26.1-400-F.1-B.4, 15.26.2-300, 15.26.2-400, 15.26.2-400-A#1, 15.26.2-400-A#2, 15.26.2-400-B#1, 15.26.2-400-B#2, 15.26.2-400-C, 15.26.2-400-D#1, 15.26.2-400-D#2, 15.26.2-400-E#1, 15.26.2-400-E#2, 15.26.2-400-E#3, 15.26.2-400-F#1, 15.26.2-400-F#2, 15.26.2-400-F#3, 15.26.2-400-F-A, 15.26.2-400-F-A.1, 15.26.2-400-F-A.2, 15.26.2-400-F-A.3, 15.26.2-400-F-B#1, 15.26.2-400-F-B#2, 15.26.2-400-F-B.1#1, 15.26.2-400-F-B.1#2, 15.26.2-400-F-B.2 |
| strings (later milestone) | 15.18.1-100, 15.18.1-110#1, 15.18.1-110#2, 15.18.1-120, 15.29-200 |
