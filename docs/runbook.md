# EcoTrack Runbook

Last updated: 2025-08-30

This runbook provides practical steps for developers and operators to run, observe, and troubleshoot EcoTrack locally and on Kubernetes.

---

## 1) Prerequisites

- JDK 21+
- Maven 3.9+
- Docker (for local containers) and/or a Kubernetes cluster (kind/minikube/remote)
- kubectl (and optionally k9s)

Optional but recommended:
- Docker Compose
- Helm (if you want to install Kafka/Redis/Postgres via charts)

---

## 2) Build Artifacts

From project root:

- Build all modules:
  - mvn -q -DskipTests clean package

- Or build a single service (example user-service):
  - mvn -q -DskipTests -pl services/user-service -am clean package

JARs are produced under services/<service>/target.

---

## 3) Local Development (docker-compose)

The repo contains docker-compose.yml with Postgres, Redis, Kafka, and services. Typical steps:

1) Build service images after packaging:
   - docker build -t ecotrack/user-service:latest services/user-service/
   - docker build -t ecotrack/tracking-service:latest services/tracking-service/
   - docker build -t ecotrack/notification-service:latest services/notification-service/
   - (optional) analytics/payment services as needed

2) Start infra and services:
   - docker compose up -d

3) Check health/ping endpoints:
   - GET http://localhost:8081/api/v1/users/ping
   - GET http://localhost:8082/api/v1/activities/ping
   - GET http://localhost:8085/api/v1/notifications/ping

4) Exercise core flow:
   - Register user: POST http://localhost:8081/api/v1/users/register {"email":"alice@example.com","name":"Alice"}
   - Create activity: POST http://localhost:8082/api/v1/activities {"userId":1,"activityType":"transport","carbonFootprint":4.2}
   - Check notifications (conceptual in-memory): GET http://localhost:8085/api/v1/notifications/users/1

5) Observe logs:
   - docker compose logs -f tracking-service notification-service

---

## 4) Kubernetes Deployment (dev)

Namespaces and core infra (example manifests exist under k8s/):

- kubectl apply -f k8s/namespace.yaml
- kubectl apply -f k8s/postgres.yaml
- kubectl apply -f k8s/redis.yaml
- kubectl apply -f k8s/kafka.yaml

Deploy services:

- kubectl apply -f k8s/user-service.yaml
- kubectl apply -f k8s/tracking-service.yaml
- kubectl apply -f k8s/notification-service.yaml
- (optional) analytics and payment manifests

Check status:

- kubectl get pods -n ecotrack
- kubectl logs -n ecotrack deploy/tracking-service -f

Port-forward for quick access (if no Ingress/Gateway configured):

- kubectl -n ecotrack port-forward svc/user-service 8081:8081
- kubectl -n ecotrack port-forward svc/tracking-service 8082:8082
- kubectl -n ecotrack port-forward svc/notification-service 8085:8085

---

## 5) Configuration

All services use environment variables exposed through application.yml/properties:

- DB_HOST, DB_NAME, DB_USERNAME, DB_PASSWORD (PostgreSQL)
- KAFKA_BROKERS (Kafka bootstrap servers)
- REDIS_HOST, REDIS_PORT (user-service)

Actuator and metrics are enabled; Prometheus scraping endpoints are exposed as configured in each service.

---

## 6) Validation, Error Handling, and DTOs

- Controllers validate request bodies via Bean Validation (@Valid).
- DTOs include constraints such as @Email, @NotBlank, @NotNull, @Min.
- If validation fails, Spring returns 400 Bad Request with details.

---

## 7) Testing Guidance

- Slice tests:
  - @WebMvcTest for controllers (UserController, TrackingController) with @MockBean for dependencies
  - @DataJpaTest for repositories (UserRepository, ActivityRepository) using Testcontainers PostgreSQL

- Integration tests (suggested):
  - Use Testcontainers for real PostgreSQL and Kafka to validate end-to-end event flow

Run specific tests with Maven (examples):

- mvn -pl services/user-service -am -Dtest="*ControllerTest" test
- mvn -pl services/tracking-service -am -Dtest="*RepositoryTest" test

---

## 8) Troubleshooting

- Database errors: confirm DB_HOST/DB_NAME/DB_USERNAME/DB_PASSWORD and that Postgres is reachable (compose service or K8s Service)
- Kafka errors: check KAFKA_BROKERS and that brokers are reachable; ensure topic user.activity.created exists (or auto-create configured)
- 401/403: user-service SecurityConfig currently permits public API paths; verify paths and method security if modified
- Validation 400s: ensure payload matches DTO constraints (e.g., valid email format, non-blank fields, non-negative numbers)

---

## 9) Production Notes

- Replace Hibernate ddl-auto with Flyway/Liquibase migrations
- Manage secrets via External Secret + OpenBao/Vault
- Configure resource limits/requests, liveness/readiness probes, HPA
- Apply NetworkPolicies and RBAC; consider mTLS via Istio service mesh
- Persist notifications in a datastore (notification-service currently uses in-memory example)

---

## 10) Useful Endpoints

- Health/metrics: /actuator/health, /actuator/metrics, /actuator/prometheus
- Pings:
  - /api/v1/users/ping
  - /api/v1/activities/ping
  - /api/v1/notifications/ping

---

## 11) Publishing the improved local codebase to GitHub

To replace the remote repository with this improved local version, use the helper script:

- Dry run (shows actions without executing):
  - DRY_RUN=1 ./scripts/publish-to-github.sh

- Publish current branch to the default remote (origin) and same branch name:
  - ./scripts/publish-to-github.sh

- Publish explicitly to a branch (e.g., main):
  - ./scripts/publish-to-github.sh main

- Override remote URL explicitly:
  - GITHUB_REMOTE_URL=git@github.com:jmcastellanojimenez/ecotrack.git ./scripts/publish-to-github.sh main

Notes:
- The script uses force-with-lease to safely overwrite the remote branch while protecting against unexpected remote updates.
- Ensure you have committed all changes locally and that you have appropriate permissions on the GitHub repo.

