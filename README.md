# EcoTrack

A production‑like, cloud‑native microservices reference that demonstrates Hexagonal Architecture (Ports & Adapters) with Spring Boot 3 (Java 21) on Kubernetes. EcoTrack models a simple activity tracking domain and showcases clean boundaries between business logic and infrastructure across HTTP, persistence, and messaging.

## What’s inside
- Five Spring Boot services:
  - user‑service (PostgreSQL) — registration/profile
  - tracking‑service (PostgreSQL + Kafka producer) — records activities and emits events
  - notification‑service (Kafka consumer) — derives notifications from activity events
  - analytics‑service — simple reporting endpoints
  - payment‑service — stateless example service
- Architecture:
  - Hexagonal (domain, application/use‑cases, inbound adapters: REST/Kafka; outbound adapters: JPA/Kafka/external APIs)
  - Service mesh and gateway ready (Istio + Ambassador/Emissary configs included)
- Async + Sync APIs:
  - OpenAPI specs for HTTP endpoints
  - AsyncAPI spec for Kafka events
- Observability:
  - Micrometer/Prometheus metrics, Grafana dashboards, logs via Loki, traces via Tempo
- Platform & Ops:
  - Kubernetes manifests (deployments, networking, monitoring)
  - Security & policy examples (NetworkPolicies, Gatekeeper, Falco)
  - Secrets via External Secrets/OpenBao (Vault)
  - GitOps/CI‑CD samples (Argo CD manifests, Tekton pipelines)
- Local development:
  - docker‑compose for Postgres, Redis, Kafka and all services

## Structure
- services/<service>/ — Spring Boot services (api, domain, repo, config)
- k8s/ — Kubernetes manifests (services, mesh, security, monitoring)
- specs/ — OpenAPI & AsyncAPI contracts
- docs/ — Architecture notes (C4, hexagonal guide), runbook

## Why hexagonal here
- Business logic lives in domain while adapters (HTTP controllers, Kafka listeners, JPA repos) stay at the edges
- Enables testability and easy swapping of infrastructure components without touching core rules

## Quick start
- Local: docker compose up — build and run infra + services
- Kubernetes: apply k8s/* manifests (optionally enable Istio/Ambassador); see docs/runbook.md

## More docs
- docs/learn_hexagonal/learn_hexagonal.md — step‑by‑step hexagonal mapping in this codebase
- docs/architecture/C4‑containers.md — system/container views
- docs/runbook.md — operational tips
