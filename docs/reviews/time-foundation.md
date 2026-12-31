# Milestone 7 — java.time foundation

Deferred on 2026-12-31. These findings apply to `feature/time-base` at
`70c4b4ad`. The implementation remains on that branch.

## Exception traces

The reported `TimeFailures` run covered 285 cases. Of those, 220 matched
JDK 25 including the JDK's own stack frames. The comparison also accepts
traces that omit all JDK frames if the remaining lines match.

The run excluded 20 cases with missing or incorrect JDK frames. The report
grouped them by operation and did not list the individual inputs.

- Overflow through `Period.addTo` or `minus`
- `Duration.minus(n, MONTHS)`
- `LocalDateTime.plus` and `minus` with `FOREVER`
- `LocalTime.with` given a date
- Week, ISO and Julian fields on a `LocalTime`

Parsing has a separate trace difference. For example, the message for
`LocalDate.parse("2023-02-29")` matches, but the JDK frames and the
`... n more` count differ when the exception has a cause. Without a
cause, the implementation prints no JDK frames.

## Other limits of the comparison

The six million random operations used a comparison that sorts fields in
some parse messages because the JDK can print them in different orders.
It also treats messages beginning with `Cannot ` as equivalent for the same
exception class. Operations needing a real `ZoneOffset` and `atTime` on a
user-defined date class were outside the comparison.

The foundation added 22,323 bytes to the WebAssembly build, bringing it
from 606,789 to 629,112 bytes against a planned increase of about 16,000.
