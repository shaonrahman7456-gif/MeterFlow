# ADR-002: Use BigDecimal for monetary arithmetic
- Status: Accepted
- Context: Billing must match to the last paisa; binary floating point can introduce rounding errors.
- Options: double; BigDecimal.
- Decision: Use BigDecimal with explicit scale and rounding policy.
- Consequences: Correct decimal arithmetic; callers must consistently specify rounding.
- Evidence required: boundary and rounding unit tests.
