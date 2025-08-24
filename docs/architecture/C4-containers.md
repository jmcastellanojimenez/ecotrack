# EcoTrack - C4 Container Diagram (Text + Mermaid)

This page explains the container-level architecture for EcoTrack using the C4 Model. The diagram below is written in Mermaid with the C4 extension (note the `C4Context` keyword). You can paste it into a Mermaid-compatible viewer that supports the C4 plugin, or render it in documentation tools that have Mermaid+C4 enabled.

What is this diagram?
- It’s a C4 Container diagram describing the main runtime building blocks (containers/services) of the EcoTrack platform, their responsibilities, and how they interact within and outside the Kubernetes cluster.
- The syntax here uses Mermaid’s C4 notations (Container, ContainerDb, System_Ext, Boundary, Rel, etc.).

Does it belong to this application? Is it accurate?
- Yes. It represents this EcoTrack repository and aligns with the code and manifests present here. See the mappings below. A few SaaS integrations are shown as external dependencies that may be mocked or not fully wired in this snapshot.

How to read it (at a glance):
- Public Internet boundary contains the end user.
- Kubernetes boundary contains EcoTrack’s platform: an API gateway (Ambassador), the service mesh (Istio), the five microservices, and stateful components (PostgreSQL via CloudNativePG, Redis, Kafka). Supporting systems like observability, secrets, policy, security, and backups are shown as external systems in the cluster context.
- A separate boundary shows third-party SaaS providers (Stripe, SendGrid).

Repo mappings and notes:
- user-service → services/user-service; API, domain, repo; K8s manifests: k8s/user-service.yaml, k8s/user-service-deployment.yaml
- tracking-service → services/tracking-service; Kafka producer path present; K8s: k8s/tracking-service.yaml; Kafka infra: k8s/kafka.yaml
- notification-service → services/notification-service; Kafka consumer; in this snapshot uses in-memory repo (see docs/learn_hexagonal/learn_hexagonal.md)
- analytics-service → services/analytics-service; stateless; K8s: k8s/analytics-service.yaml
- payment-service → services/payment-service; stateless demo; K8s: k8s/payment-service.yaml; Stripe shown as external SaaS
- API Gateway (Ambassador/Emissary) → k8s/ambassador/* (dev portal, mappings, ratelimiting)
- Service mesh (Istio) → k8s/istio/* (gateway, virtual service, authz, peer auth, destination rules)
- PostgreSQL (CloudNativePG conceptually) → k8s/postgres.yaml (local/cluster manifest representation)
- Redis → k8s/redis.yaml
- Kafka (Strimzi conceptually) → k8s/kafka.yaml
- Observability (LGTM: Prometheus/Mimir/Loki/Tempo/Grafana) → k8s/monitoring/* dashboards and datasources
- Secrets (OpenBao + ExternalSecret) → k8s/security/openbao/* and k8s/security/externalsecret/*
- Policies (OPA Gatekeeper) → k8s/policies/gatekeeper/*; runtime security (Falco) → k8s/policies/falco/*
- Backups (Velero) → not fully provisioned here but reflected conceptually

FAQ
- Is it fine? Yes, it’s consistent with this repo’s current state. Some components (Stripe, SendGrid, S3/CloudFront, full CNPG operator) may be represented conceptually or as future/optional integrations. See Implementation_Status_Report.md for progress details.
- What does it represent? The main runtime containers/services and their interactions in and around the Kubernetes cluster for EcoTrack.
- Is this a Sequence Diagram? No — this is a C4 Container diagram. Sequence diagrams show time-ordered message flows between specific instances over time; container diagrams show static runtime building blocks (containers/services), responsibilities, and high-level relationships. If/when we add sequence diagrams, they would live under docs/architecture/ as separate files (e.g., Sequence: User registers and activity flows).

```mermaid
C4Context
title EcoTrack - Container Diagram
Boundary(internet, "Public Internet (Untrusted)") {
  Person(user, "End User")
}
Boundary(k8s, "Kubernetes Cluster (Trusted)") {
  System_Boundary(app, "EcoTrack Platform") {
    Container(lb, "Cloud Load Balancer", "L4/L7", "External traffic distribution, TLS termination")
    Container(api, "Ambassador API Gateway", "Envoy", "Routing, dev portal, rate limiting")
    Container(mesh, "Istio Service Mesh", "Istio", "mTLS, traffic & security policies")
    ContainerDb(pg, "CloudNativePG", "PostgreSQL", "User, Payment data")
    ContainerDb(redis, "Redis", "Cache", "Caching layer")
    ContainerDb(kafka, "Strimzi Kafka", "Kafka", "Event streaming")
    Container_Ext(s3, "S3 + CloudFront", "Object storage + CDN")
    Container(userSvc, "user-service", "Spring Boot", "Auth + profiles")
    Container(trackSvc, "tracking-service", "Spring Boot", "Activity ingestion")
    Container(analyticsSvc, "analytics-service", "Spring Boot", "Calculations + reports")
    Container(paymentSvc, "payment-service", "Spring Boot", "Subscriptions + payments")
    Container(notifySvc, "notification-service", "Spring Boot", "Email/SMS/Push")
  }
  System_Ext(lgtm, "LGTM Stack", "Prometheus/Mimir/Loki/Tempo/Grafana")
  System_Ext(secrets, "OpenBao + ExternalSecret", "Secrets mgmt")
  System_Ext(policies, "OPA Gatekeeper", "Policy enforcement")
  System_Ext(falco, "Falco", "Runtime security monitoring")
  System_Ext(velero, "Velero", "Backup/DR")
}
Boundary(saas, "External SaaS/Managed Services (Third-Party)") {
  System_Ext(stripe, "Stripe", "Payments API")
  System_Ext(sendgrid, "SendGrid", "Email API")
}
Rel(user, lb, "HTTPS/443")
Rel(lb, api, "HTTPS/443")
Rel(api, userSvc, "HTTP/1.1 JSON")
Rel(api, trackSvc, "HTTP/1.1 JSON")
Rel(api, analyticsSvc, "HTTP/1.1 JSON")
Rel(api, paymentSvc, "HTTP/1.1 JSON")
Rel(api, notifySvc, "HTTP/1.1 JSON")
Rel(userSvc, pg, "JDBC/5432 (mTLS via mesh)")
Rel(paymentSvc, pg, "JDBC/5432 (mTLS via mesh)")
```
