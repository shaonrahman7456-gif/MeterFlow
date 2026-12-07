# ADR-004: Decouple event ingestion from invoice calculation
- Status: Proposed
- Context: High-volume ingestion should not wait for invoice calculation.
- Options: synchronous calculation in request; persist events and calculate later; Kafka/outbox.
- Decision: Persist usage events separately and calculate during billing. A production extension should add an outbox or broker.
- Consequences: Simple starter implementation; event-to-invoice pipeline still needs robust late-event handling and asynchronous scaling.
- Evidence required: load tests at 2,000 events/second and billing-run overlap tests.
