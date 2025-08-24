# EcoTrack Operational Runbook

This runbook describes production-like operations for EcoTrack platform validation with minimal resources.

- Services: user-service (8081), tracking-service (8082), analytics-service (8083), payment-service (8084), notification-service (8085)
- Resource limits per service: requests 100m/256Mi, limits 300m/512Mi

## Day-1
- Deploy ArgoCD and Tekton
- Apply base kustomize and overlays for environment
- Ensure CNPG, Redis Operator, Strimzi, ExternalSecrets are installed

## Day-2 Operations
- Secret rotation: Trigger ExternalSecret refresh and verify services reload
- Observability: Check Prometheus targets, Grafana dashboards, Loki logs, Tempo traces
- Policies: Validate OPA Gatekeeper constraints; simulate violations
- Runtime security: Simulate Falco trigger (file/net access in tracking-service pod)
- Mesh: Verify Istio mTLS STRICT, deny-all then allow policies work

## SLOs
- Availability: 99% for APIs during tests
- Latency (P95): < 300ms for ping endpoints
- Error rate: < 1%

## On-call Playbook
- High latency: Inspect Istio telemetry, check retries/timeouts, scale Redis/Kafka partitions if needed
- Auth failures: Validate OpenBao connectivity and ExternalSecret status
- Kafka lag: Check consumer groups (analytics, notifications), scale deployment
- DB errors: Check CNPG cluster status, connection pool exhaustion

## Runbooks
- Rollback with ArgoCD: app rollback to last healthy revision
- Pipeline failures: Tekton logs (tkn), re-run tasks; verify SAST/container scan steps
- Incident comms: Grafana alert routes to Slack; acknowledge, link incident doc

## Security
- OPA templates enforce resource limits, images from trusted registries, non-root UID, readOnlyRootFilesystem
- Falco rules monitor unexpected syscalls, crypto miners, privilege escalations

## Backups/DR
- CNPG backups to S3-compatible store
- Grafana/Mimir/Loki data retention set to minimal for tests

