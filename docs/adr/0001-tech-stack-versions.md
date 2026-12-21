# ADR-0001: Pinned Technology Stack Versions & Local Compose Strategy

- **Status:** Accepted
- **Date:** 2026-12-20
- **Milestone:** M0 — Foundation

## Context

The LIEN Master Blueprint specifies the approved technology families (Java / Spring Boot, Next.js / React / TypeScript, PostgreSQL / PostGIS, Redis, RabbitMQ, NGINX, and the deployment and observability toolchain) but leaves exact version pinning and local resource sizing to implementation kickoff.

Running all 10 domain microservices, 3 Next.js portals, stateful data stores, CI tools, and observability stacks simultaneously on a single laptop would exceed typical RAM budgets.

## Decisions

### 1. Pinned Runtime & Infrastructure Versions

| Layer | Component | Pinned Version / Tag | Notes |
| --- | --- | --- | --- |
| Backend Runtime | Eclipse Temurin JDK | `21 LTS` (`eclipse-temurin:21-jre-alpine` runtime) | Local host installed: `21.0.13.1` |
| Backend Framework | Spring Boot | `3.4.x` (managed via Maven Wrapper `mvnw`) | Root parent POM under `services/pom.xml` |
| Frontend Runtime | Node.js | `22 LTS` (`node:22-alpine`) | Compatible with Next.js 15 |
| Frontend Framework | Next.js / React / TypeScript | `15.x` / `19.x` / `5.x` | Three portals under `apps/{customer,partner,admin}` |
| API Gateway | NGINX | `1.27-alpine` | Reverse proxy, `/api/v1`, WebSockets, `X-Request-ID` |
| Database | PostgreSQL + PostGIS | `postgis/postgis:16-3.4-alpine` | Isolated schemas and least-privilege roles per service |
| Cache / Geo | Redis | `7-alpine` | Ephemeral state & Redis Geo with TTL expiry |
| Message Broker | RabbitMQ | `3.13-management-alpine` | Durable queues, DLQs, management UI for local dev |
| Build & Security | Docker / Jenkins / SonarQube / Trivy | Latest pinned tags added in M7 | Multi-stage, non-root images; no mutable `:latest` deploys |
| K8s & GitOps | Kind / Helm / ArgoCD | Added in M7 | Local Kubernetes target before optional cloud |
| Observability | Prometheus / Grafana / Loki | Added in M7 | Correlation IDs & Actuator endpoints built from M0/M1 |

### 2. Resource-Conscious Docker Compose Strategy

- Use **Compose profiles** (`core`, `ride`, `parcel`, `grocery`, `observability`, `ci`) so only required services run during each milestone.
- Apply explicit container memory limits in `docker-compose.yml`.
- Configure Spring Boot containers with `-XX:MaxRAMPercentage=75.0` (and local dev caps around `256m–384m` per service).

### 3. Build Consistency & Observability Baseline

- Use a shared parent POM (`services/pom.xml`) and the Maven Wrapper (`mvnw`) so all 10 services share pinned dependency versions without requiring a global Maven install.
- Propagate `X-Request-ID` from NGINX and expose `/actuator/health` + `/actuator/prometheus` from the first service onward.

### 4. Optional Cloud Deployment Path (M7/M8)

- Retain the blueprint's EKS Terraform module (validated with `terraform plan` / `checkov`, not applied without budget approval).
- Document and support an **AWS Free Tier–safe** Terraform target (EC2 `t2.micro`/`t3.micro` running `k3s` + AWS ECR + S3 + GitHub OIDC) for live zero-cost demonstrations.

## Tradeoffs

- **Multi-service Compose vs. local speed:** Starting services via profiles keeps RAM usage low, though switching between domains requires enabling the corresponding profile.
- **Single Postgres instance locally:** Lower resource footprint than 10 separate Postgres containers; strict schema and role isolation preserves service boundaries until production.
- **Pinning minor tags (`16-3.4-alpine`, `7-alpine`):** Avoids breaking major upgrades while still receiving patch/security fixes; production/CI releases will pin immutable image digests.
