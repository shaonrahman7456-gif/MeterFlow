# ADR-003: Enforce idempotency with database uniqueness
- Status: Proposed
- Context: Retries and duplicate events must not cause duplicate charges.
- Options: in-memory deduplication; database unique key.
- Decision: Persist a unique idempotency key on each usage event; invoice customer-period uniqueness prevents duplicate invoice creation.
- Consequences: Durable protection across restarts; production code should handle concurrent unique-key conflicts explicitly.
- Evidence required: duplicate replay and concurrent request tests.
