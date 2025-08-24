# EcoTrack – Sequence Diagram: User Registration and Activity Flow

Last updated: 2025-08-21

What is this?
- A sequence diagram showing a common end-to-end flow in EcoTrack: a user registers, logs an activity, an event is published to Kafka, and the notification-service consumes it to create a notification. It also shows a simple analytics/report request.
- This complements the C4 Container diagram by illustrating time-ordered interactions.

How to render:
- Paste the Mermaid block into any Mermaid-compatible viewer (e.g., Mermaid Live Editor). No special C4 plugin is needed for sequence diagrams.

Assumptions aligned with repository:
- HTTP paths are based on controller sources documented in Implementation_Status_Report.md.
- Kafka topic name: `user.activity.created` (tracking-service → notification-service).
- Infra such as Istio mTLS and exact headers are abstracted for clarity.

```mermaid
sequenceDiagram
    autonumber
    actor U as End User
    participant LB as Cloud Load Balancer
    participant API as Ambassador API Gateway
    participant US as user-service (Spring Boot)
    participant TS as tracking-service (Spring Boot)
    participant K as Kafka (user.activity.created)
    participant NS as notification-service (Spring Boot)
    participant AS as analytics-service (Spring Boot)

    Note over U: New user joins EcoTrack

    U->>LB: HTTPS POST /api/v1/users/register {email, name}
    LB->>API: HTTPS /api/v1/users/register
    API->>US: HTTP/1.1 JSON /api/v1/users/register
    US-->>API: 201 Created {userId}
    API-->>LB: 201 Created {userId}
    LB-->>U: 201 Created {userId}

    Note over U: User logs an activity (e.g., run 5km)

    U->>LB: HTTPS POST /api/v1/activities {userId, type, value}
    LB->>API: HTTPS /api/v1/activities
    API->>TS: HTTP/1.1 JSON /api/v1/activities
    TS->>TS: Persist Activity (PostgreSQL)
    TS-->>API: 202 Accepted
    API-->>LB: 202 Accepted
    LB-->>U: 202 Accepted

    TS-->>K: async Publish event user.activity.created {userId, activityId, ...}
    K-->>NS: async Consume event user.activity.created
    NS->>NS: Create Notification (in-memory repo in this snapshot)

    Note over U: User checks notifications

    U->>LB: HTTPS GET /api/v1/notifications/users/{userId}
    LB->>API: HTTPS /api/v1/notifications/users/{userId}
    API->>NS: HTTP/1.1 JSON /api/v1/notifications/users/{userId}
    NS-->>API: 200 OK [Notification...]
    API-->>LB: 200 OK
    LB-->>U: 200 OK [Notification...]

    Note over U: User requests a simple analytics report

    U->>LB: HTTPS POST /api/v1/analytics/report {userId, range}
    LB->>API: HTTPS /api/v1/analytics/report
    API->>AS: HTTP/1.1 JSON /api/v1/analytics/report
    AS-->>API: 200 OK {stats}
    API-->>LB: 200 OK {stats}
    LB-->>U: 200 OK {stats}

    %% Optional payment flow (conceptual)
    %% U->>LB: HTTPS POST /api/v1/payments {userId, plan}
    %% LB->>API: HTTPS /api/v1/payments
    %% API->>PS: HTTP/1.1 JSON /api/v1/payments
    %% PS-->>API: 200 OK {status: "charged"}
    %% API-->>LB: 200 OK
    %% LB-->>U: 200 OK
```

Notes:
- Database and cache layers (PostgreSQL, Redis) and service mesh (Istio) are implicit in this view to keep the interaction timeline readable. See docs/architecture/C4-containers.md for the static topology.
- Notification persistence is in-memory in this snapshot (see docs/learn_hexagonal/learn_hexagonal.md). Replace with a real datastore in production.
