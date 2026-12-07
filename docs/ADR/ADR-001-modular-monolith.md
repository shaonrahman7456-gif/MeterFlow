# ADR-001: Use a modular monolith
- Status: Proposed
- Context: MeterFlow has related modules for metering, catalogue, subscriptions, invoicing, payments and notifications. The course asks for Spring Modulith-style boundaries.
- Options: Microservices; modular monolith.
- Decision: Start with a modular monolith to simplify local deployment and transactions.
- Consequences: Easier development and testing; modules must remain independently structured. Revisit only with measured scaling evidence.
- Evidence required: startup resource use, module verification tests and integration test results.
