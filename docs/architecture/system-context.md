# System context (textual C4)
Actors: SaaS customer/admin; billing operator.
MeterFlow system: REST API, billing dashboard, usage ingestion, pricing engine, subscription service, invoice service.
External systems (mocked in this MVP): payment provider, webhook consumer.
Data store: PostgreSQL.
Production evolution: outbox/Kafka, Redis estimate cache, scheduled Spring Batch billing.
