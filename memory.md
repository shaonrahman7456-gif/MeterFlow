# MeterFlow Project Memory
## Purpose
Usage-based billing engine for SaaS/API products, based on the CSE 444 Project 2 brief.
## Current implementation
- Spring Boot REST API with basic authentication.
- PostgreSQL persistence for customers, plans, subscriptions, usage events and invoices.
- Usage ingestion accepts up to 1,000 events per request and ignores duplicate idempotency keys.
- Per-unit pricing strategy with free allowance.
- Billing endpoint calculates subtotal, tax and total and prevents a second invoice for the same customer/period.
- Static starter dashboard and OpenAPI/Swagger UI.
## Important design decisions
- BigDecimal is used for monetary values.
- PricingStrategy is an extension point for additional pricing models.
- Database uniqueness protects idempotency keys and invoice period uniqueness.
## Not yet implemented / must be completed
- Graduated/volume tiers, packages, per-seat and flat-fee pricing.
- Subscription proration, pause/resume/cancel and trials.
- Credit balances, credit notes and late-arrival adjustments.
- Live estimates and budget alerts.
- Scheduled/retryable dunning workflow and mock payment provider.
- HMAC webhooks with retry/backoff/replay.
- Immutable plan version migration and last-month simulator.
- Spring Batch partitioned billing job, Kafka/outbox, caching, tracing.
- Full RFC 9457 error contract, pagination, robust authorization and load/chaos tests.
- Utility tree, C4 diagrams, four measured ADRs and evidence report.
## Next steps
Implement missing requirements one module at a time, adding tests and updating this file.
