# EcoTrack – Learn Hexagonal Architecture on Kubernetes (Spring Boot, Java)

Last updated: 2025-08-21

This is a practical learning guide for Java developers building microservices with Hexagonal Architecture (a.k.a. Ports & Adapters) using 
Spring Boot, JPA, Kafka, Docker, and Kubernetes. All examples are grounded in the EcoTrack codebase structure.

---

## 1) Architecture Overview

EcoTrack is a set of Spring Boot microservices deployed to Kubernetes:
- user-service: user registration/profile (PostgreSQL)
- tracking-service: record user activities and publish events (PostgreSQL + Kafka producer)
- notification-service: consume activity events and create notifications (Kafka consumer; in-memory store in this snapshot)
- analytics-service: simple reporting endpoints (stateless)
- payment-service: example of another stateless service

Foundational infrastructure components:
- PostgreSQL, Redis, Kafka (docker-compose for local; Kubernetes manifests for cluster)
- Observability via Micrometer/Prometheus patterns baked into configs

Key folders and files:
- Services root: services/<service-name>
- Dockerfiles: services/<service-name>/Dockerfile
- K8s manifests: k8s/*.yaml
- Local development: docker-compose.yml
- Docs: docs/

---

## 2) Hexagonal Architecture Implementation

Hexagonal Architecture (Ports & Adapters) separates the core domain and application logic from infrastructure details (web, database, messaging).

Typical layering in a Spring Boot microservice:
- Domain: Entities, domain services, value objects
- Application: Use cases, orchestrating domain operations (often service classes)
- Adapters Inbound (driving adapters): REST controllers, messaging listeners (consume/trigger use cases)
- Adapters Outbound (driven adapters): Repositories (JPA), Kafka producers, external APIs
- Configuration: Wiring, bean definitions, properties

EcoTrack’s snapshot uses a simplified structure but maps cleanly to hexagonal concepts:
- Domain: services/*/src/main/java/.../domain/
- Repositories (outbound adapter): services/*/src/main/java/.../repo/
- Inbound HTTP adapters: services/*/src/main/java/.../api/
- Messaging adapters: tracking (Kafka producer), notification (Kafka consumer)

Example domain entity (user-service):
```java
// services/user-service/src/main/java/com/lite/ecotrack/user/domain/User.java
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // getters/setters
}
```

Note: Domain behaviors are included in entities where appropriate to avoid anemic models. For example, User includes isActive() and updateProfile(name,email) with basic validation; Activity includes calculateCarbonImpact() and isHighEmission().

Outbound adapter (JPA repository):
```java
// services/user-service/src/main/java/com/lite/ecotrack/user/repo/UserRepository.java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
```

Inbound HTTP adapter (controller):
```java
// services/user-service/src/main/java/com/lite/ecotrack/user/api/UserController.java
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User API", description = "Auth and profile operations for EcoTrack")
public class UserController {
    private final UserRepository users;
    private final Counter userRegistrations;

    public UserController(UserRepository users, MeterRegistry registry) {
        this.users = users;
        this.userRegistrations = Counter.builder("ecotrack_user_registrations_total")
            .description("Total user registrations")
            .register(registry);
    }

    @GetMapping("/ping")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of("service", "user-service", "status", "ok"));
    }

    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@RequestBody CreateUserRequest request) {
        User user = new User();
        user.setEmail(request.email());
        user.setName(request.name());
        User saved = users.save(user);
        userRegistrations.increment();
        return ResponseEntity.ok(new UserDto(saved.getId(), saved.getEmail(), saved.getName(), saved.getCreatedAt()));
    }

    // ...other endpoints
}
```

Note: In the current codebase, controller request bodies are validated with Bean Validation (@Valid) and DTO constraints (e.g., @Email, @NotBlank, @NotNull, @Min). See services/user-service/src/main/java/com/lite/ecotrack/user/api/UserController.java and related DTOs, as well as services/tracking-service/.../CreateActivityRequest.java.

Messaging adapters:
- Producer (tracking-service):
```java
// services/tracking-service/src/main/java/com/lite/ecotrack/tracking/api/TrackingController.java
@PostMapping
public ResponseEntity<ActivityDto> ingest(@RequestBody CreateActivityRequest request) {
    Activity a = new Activity();
    a.setUserId(request.userId());
    a.setActivityType(request.activityType());
    a.setCarbonFootprint(request.carbonFootprint());
    Activity saved = activities.save(a);
    Map<String,Object> event = Map.of(
        "type","user.activity.created",
        "activityId", saved.getId(),
        "userId", saved.getUserId(),
        "activityType", saved.getActivityType(),
        "carbonFootprint", saved.getCarbonFootprint()
    );
    kafkaTemplate.send("user.activity.created", String.valueOf(saved.getUserId()), event);
    activityIngestions.increment();
    return ResponseEntity.ok(new ActivityDto(/*...*/));
}
```
- Consumer (notification-service):
```java
// services/notification-service/src/main/java/.../kafka/ActivityEventListener.java
@Component
public class ActivityEventListener {
    private final InMemoryNotificationRepo repo;

    public ActivityEventListener(InMemoryNotificationRepo repo) { this.repo = repo; }

    @KafkaListener(topics = "user.activity.created", groupId = "notification-service")
    public void handleActivityCreated(ConsumerRecord<String, Map<String,Object>> record) {
        Map<String,Object> event = record.value();
        Long userId = Long.valueOf(String.valueOf(event.get("userId")));
        String type = String.valueOf(event.get("activityType"));
        Double cf = Double.valueOf(String.valueOf(event.get("carbonFootprint")));
        String message = "New activity: %s (%.2f kg CO2e)".formatted(type, cf);
        repo.save(new Notification(null, userId, message));
    }
}
```

---

## 3) Spring Boot Services Structure

EcoTrack service directories:
```
services/
  user-service/
  tracking-service/
  notification-service/
  analytics-service/
  payment-service/
```
Typical service layout (example: user-service):
```
services/user-service/
  pom.xml
  Dockerfile
  src/main/java/com/lite/ecotrack/user/
    UserServiceApplication.java
    api/
      UserController.java
      dto/
        CreateUserRequest.java
        UserDto.java
    config/
      SecurityConfig.java
    domain/
      User.java
    repo/
      UserRepository.java
  src/main/resources/
    application.yml
    application.properties
  src/test/java/... (tests)
```

Configuration patterns (user-service):
```yaml
# services/user-service/src/main/resources/application.yml
spring:
  application:
    name: user-service
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:5432/${DB_NAME:userdb}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
  kafka:
    bootstrap-servers: ${KAFKA_BROKERS:localhost:9092}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
management:
  endpoints.web.exposure.include: health,metrics,prometheus
  endpoint.health.probes.enabled: true
logging:
  pattern.console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level [%X{traceId},%X{spanId}] %logger{36} - %msg%n"
server:
  port: 8081
```

---

## 4) Database Integration with JPA

- Entities annotated with @Entity and @Table; use IDENTITY for Postgres autoincrement.
- Repositories extend JpaRepository<T, ID> with derived query methods (findByEmail, findByUserId).
- Hibernate ddl-auto=update for dev/demo convenience; prefer migrations (Flyway/Liquibase) in production.

Example Activity entity and repository (tracking-service):
```java
// Entity
@Entity
@Table(name = "activities")
public class Activity {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(nullable=false) private Long userId;
  @Column(nullable=false) private String activityType;
  @Column(nullable=false) private Double carbonFootprint;
  @Column(nullable=false) private LocalDateTime timestamp = LocalDateTime.now();
  // getters/setters
}
```
```java
// Repository
@Repository
public interface ActivityRepository extends JpaRepository<Activity, Long> {
  List<Activity> findByUserId(Long userId);
}
```

Application configuration (tracking-service):
```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:5432/${DB_NAME:trackingdb}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate.ddl-auto: update
    properties.hibernate.dialect: org.hibernate.dialect.PostgreSQLDialect
```

Kubernetes Postgres (dev):
```yaml
# k8s/postgres.yaml (excerpt)
apiVersion: v1
kind: Service
metadata: { name: postgres, namespace: ecotrack }
spec:
  ports: [{ port: 5432, targetPort: 5432 }]
  selector: { app: postgres }
---
apiVersion: apps/v1
kind: Deployment
metadata: { name: postgres, namespace: ecotrack }
spec:
  template:
    spec:
      containers:
        - name: postgres
          image: postgres:15
          env:
            - name: POSTGRES_PASSWORD
              value: postgres
```

---

## 5) Event-driven Architecture with Kafka

- tracking-service publishes user.activity.created events upon new activity ingestion.
- notification-service consumes these events and creates notifications (currently in-memory example).
- Configured via spring.kafka.* in application.yml/properties.

Producer config (tracking-service):
```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BROKERS:localhost:9092}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
```

Consumer config (notification-service):
```properties
spring.kafka.bootstrap-servers=${KAFKA_BROKERS:localhost:9092}
spring.kafka.consumer.group-id=notification-service
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
spring.kafka.consumer.properties.spring.json.trusted.packages=*
spring.kafka.consumer.properties.spring.json.value.default.type=java.util.Map
```

---

## 6) Docker Containerization

Each service uses a lean runtime JRE image and runs the fat JAR:
```dockerfile
# services/user-service/Dockerfile
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
EXPOSE 8081
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar app.jar"]
```

Build locally (after mvn package):
- docker build -t ecotrack/user-service:latest services/user-service/
- Repeat for other services.

docker-compose for local infra and services:
```yaml
# docker-compose.yml (excerpt)
services:
  postgres: { image: postgres:15, ports: ["5432:5432"], environment: { POSTGRES_PASSWORD: postgres } }
  redis: { image: redis:7, ports: ["6379:6379"] }
  zookeeper: { image: bitnami/zookeeper:3.9, ports: ["2181:2181"], environment: { ALLOW_ANONYMOUS_LOGIN: "yes" } }
  kafka:
    image: bitnami/kafka:3.7
    environment:
      KAFKA_CFG_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_BROKER_ID: 1
      ALLOW_PLAINTEXT_LISTENER: "yes"
      KAFKA_LISTENERS: PLAINTEXT://:9092
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
    depends_on: [zookeeper]
    ports: ["9092:9092"]
  user-service:
    build: ./services/user-service
    environment:
      DB_HOST: postgres
      DB_NAME: userdb
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      KAFKA_BROKERS: kafka:9092
      REDIS_HOST: redis
    ports: ["8081:8081"]
    depends_on: [postgres, redis, kafka]
  tracking-service:
    build: ./services/tracking-service
    environment:
      DB_HOST: postgres
      DB_NAME: trackingdb
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      KAFKA_BROKERS: kafka:9092
    ports: ["8082:8082"]
    depends_on: [postgres, kafka]
  notification-service:
    build: ./services/notification-service
    environment: { KAFKA_BROKERS: kafka:9092 }
    ports: ["8085:8085"]
    depends_on: [kafka]
```

---

## 7) Kubernetes Deployment

Service manifest example (user-service):
```yaml
# k8s/user-service.yaml
apiVersion: v1
kind: Service
metadata:
  name: user-service
  namespace: ecotrack
spec:
  selector: { app: user-service }
  ports:
    - port: 8081
      targetPort: 8081
---
apiVersion: apps/v1
kind: Deployment
metadata:
  name: user-service
  namespace: ecotrack
spec:
  replicas: 1
  selector:
    matchLabels: { app: user-service }
  template:
    metadata:
      labels: { app: user-service }
    spec:
      containers:
        - name: user-service
          image: ecotrack/user-service:latest
          imagePullPolicy: IfNotPresent
          ports: [ { containerPort: 8081 } ]
          env:
            - { name: DB_HOST, value: postgres }
            - { name: DB_NAME, value: userdb }
            - { name: DB_USERNAME, value: postgres }
            - { name: DB_PASSWORD, value: postgres }
            - { name: KAFKA_BROKERS, value: kafka:9092 }
            - { name: REDIS_HOST, value: redis }
```

Basic rollout steps:
- kubectl apply -f k8s/namespace.yaml
- kubectl apply -f k8s/postgres.yaml k8s/redis.yaml k8s/kafka.yaml
- kubectl apply -f k8s/user-service.yaml k8s/tracking-service.yaml k8s/notification-service.yaml

Production hardening to consider:
- ExternalSecrets for credentials
- Resource requests/limits
- NetworkPolicies, PodSecurity
- Liveness/Readiness probes (Micrometer/Actuator already enabled)
- HorizontalPodAutoscaler

---

## 8) Development Workflow

Recommended day-to-day workflow:
1) Code: implement domain/entities, repositories, REST controllers, Kafka producers/consumers.
2) Run locally with docker-compose bringing up infra and services.
3) Health checks: GET /api/v1/*/ping for each service.
4) Persist data: call POST /api/v1/users/register and POST /api/v1/activities to verify JPA.
5) Observe events: notification-service logs upon activity ingestion.
6) Build containers and validate K8s manifests in a kind/minikube cluster.

Branching and integration:
- Maintain consistent package and module structure across services.
- Reuse configuration patterns (application.yml) to standardize environment variables.

---

## 9) Testing Strategies

- Unit tests: domain and application services (pure Java); mock outbound adapters.
- Slice tests: @WebMvcTest for controllers; @DataJpaTest for JPA repositories.
- Integration tests: Testcontainers for PostgreSQL and Kafka.
- Contract tests: OpenAPI and AsyncAPI alignment for endpoints/events.
- End-to-end smoke tests: after deployment, ping/health endpoints and basic flows.

Example ideas:
- @DataJpaTest for ActivityRepository.findByUserId
- @WebMvcTest for UserController /register scenario, mocking UserRepository
- Kafka integration test using Testcontainers Kafka broker

---

## 10) Production Considerations

- Configuration and secrets:
  - Use ExternalSecret/Secret for DB and Kafka credentials
  - Avoid ddl-auto=update; migrate to Flyway/Liquibase
- Observability:
  - Metrics via Micrometer Prometheus; ServiceMonitor/PodMonitor in cluster
  - Structured logging; include trace/span IDs if using tracing
- Resilience:
  - Retries and circuit breakers (Resilience4j) for outbound adapters
  - Idempotency for event processing
- Scalability:
  - Horizontal scaling and partitioning for Kafka topics
  - Database indexing for high-volume queries
- Security:
  - Spring Security enforcing authN/Z; service-to-service mTLS if mesh present
  - NetworkPolicies & RBAC in Kubernetes

---

## 11) Step-by-step Development Guide for a New Service

Goal: Add a new hexagonal microservice (e.g., goal-service) to manage user sustainability goals.

1) Bootstrap module
- Create services/goal-service with standard Maven Spring Boot skeleton (pom.xml, Application class).
- Set package: com.lite.ecotrack.goal

2) Define domain model
- Add src/main/java/.../domain/Goal.java (@Entity with fields: id, userId, title, target, status, createdAt)

3) Outbound adapter (repository)
- Add GoalRepository extends JpaRepository<Goal, Long>

4) Application/service layer (optional in this snapshot)
- Add GoalService to encapsulate use cases (createGoal, listGoalsByUser, updateStatus)

5) Inbound adapter (REST)
- Add api/GoalController with endpoints:
  - GET /api/v1/goals/ping
  - POST /api/v1/goals
  - GET /api/v1/goals/users/{userId}

6) Configuration
- Add application.yml similar to tracking-service:
  - spring.datasource.* env-driven (DB_HOST, DB_NAME, DB_USERNAME, DB_PASSWORD)
  - spring.jpa.*
  - management endpoints exposure

7) Kafka integration (optional)
- If goals should emit domain events, configure spring.kafka.producer and publish events like goal.created

8) Docker
- Add Dockerfile same pattern as other services (temurin:21-jre, ARG JAR_FILE, COPY app.jar, EXPOSE port)

9) Kubernetes
- Add k8s/goal-service.yaml with Service + Deployment
- Environment variables for DB/Kafka consistent with others

10) Tests
- @DataJpaTest for repository queries
- @WebMvcTest for controller validation
- Testcontainers for integration if needed

11) Build & Run
- mvn -q -DskipTests clean package
- docker build -t ecotrack/goal-service:latest services/goal-service/
- docker-compose up goal-service (add to compose) or deploy to K8s manifest

---

## 12) Using EcoTrack Structures as Templates

- Directory structure for services is consistent; replicate for new services.
- Adopt the application.yml pattern with environment overrides for DB/Kafka/Redis.
- Follow the REST controller conventions: base path /api/v1/<resource> and lightweight DTOs.
- Use JpaRepository for simple persistence; add custom queries as needed.
- For events, copy the tracking-service producer approach and notification-service consumer approach.
- For containers, reuse Dockerfile template.
- For Kubernetes, copy user-service.yaml and adapt names/ports/env vars.

---

## 13) Appendix: Quick Reference Snippets

- REST Controller ping endpoint pattern:
```java
@GetMapping("/ping")
public ResponseEntity<Map<String,Object>> ping() {
  return ResponseEntity.ok(Map.of("service","<name>","status","ok"));
}
```

- Basic JPA repository method naming:
```java
List<Activity> findByUserId(Long userId);
Optional<User> findByEmail(String email);
```

- Kafka send with key and JSON payload:
```java
kafkaTemplate.send("topic.name", key, payloadMap);
```

- K8s env vars in Deployment:
```yaml
env:
  - name: DB_HOST
    value: postgres
  - name: DB_NAME
    value: userdb
  - name: DB_USERNAME
    value: postgres
  - name: DB_PASSWORD
    value: postgres
```

---

## 14) Next Steps

- Implement a new microservice by following section 11.
- Introduce migrations (Flyway) and production secrets management.
- Add more robust tests with Testcontainers.
- Consider adding async API specs for events.

This guide should equip you to design, build, containerize, and deploy hexagonal Spring Boot services on Kubernetes using EcoTrack as a working example.
