# MeterFlow Utility Tree (initial scenarios)
| Attribute | Scenario | Measure / target from brief |
|---|---|---|
| Accuracy | Duplicate events are retried | Zero double billing across 1,000,000 events |
| Performance | Ingestion under load | 2,000 events/sec; p95 <= 100 ms |
| Restartability | Billing process is killed mid-run | Restart without duplicate invoices |
| Scalability | Monthly invoice run for many customers | 10,000 customers within 10 minutes |
| Transparency | Auditor traces an invoice line | One API call to usage and pricing rule |
| Adaptability | Add a new charge type | Existing pricing classes unchanged |
Sensitivity points: idempotency key design, transaction boundaries, pricing version selection, event-period assignment.
Trade-offs: synchronous persistence vs queueing; strict consistency vs ingestion availability; simple monolith vs distributed deployment.
These are targets, not measured results. Attach test output before claiming compliance.
