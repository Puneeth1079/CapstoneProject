# Metric-Driven GitOps CI/CD Platform with Progressive Delivery & DORA Metrics

[![Build & Test](https://github.com/Puneeth1079/CapstoneProject/actions/workflows/cloudcart-ci-cd.yml/badge.svg)](https://github.com/Puneeth1079/CapstoneProject/actions)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Kubernetes](https://img.shields.io/badge/Kubernetes-v1.28%2B-326CE5?logo=kubernetes&logoColor=white)](https://kubernetes.io)
[![Argo CD](https://img.shields.io/badge/Argo_CD-v2.10%2B-EF7B42?logo=argo&logoColor=white)](https://argoproj.github.io/cd/)
[![Argo Rollouts](https://img.shields.io/badge/Argo_Rollouts-10--Stage_Canary-blue?logo=argo&logoColor=white)](https://argoproj.github.io/rollouts/)
[![Prometheus](https://img.shields.io/badge/Prometheus-Golden_Signals-E6522C?logo=prometheus&logoColor=white)](https://prometheus.io)

---

## 1. Executive Summary & Architectural Overview

The **Metric-Driven GitOps CI/CD Platform** is an enterprise-grade, closed-loop release orchestration and progressive delivery platform. It automates the entire software lifecycle from developer commit to candidate canary deployment, metric-driven health verification, automatic promotion or instant automated rollback, and real-time operational telemetry for DORA metrics.

### Core Capstone Capabilities
- **Automated Closed-Loop Pipeline**: Push to `main` triggers compilation, tests, container vulnerability scans, GHCR image publishing, and automated GitOps manifest reconciliation.
- **Declarative GitOps Reconciliation**: Argo CD synchronizes desired state from Git (`kubernetes/overlays/production`) into Kubernetes with self-healing and drift prevention.
- **10-Stage Progressive Canary Delivery**: Automated traffic escalation through 10 distinct stages:
  $$\text{10\%} \rightarrow \text{20\%} \rightarrow \text{30\%} \rightarrow \text{40\%} \rightarrow \text{50\%} \rightarrow \text{60\%} \rightarrow \text{70\%} \rightarrow \text{80\%} \rightarrow \text{90\%} \rightarrow \text{100\%}$$
- **Metric-Driven AnalysisTemplates**: Real-time evaluation against Prometheus golden signals:
  - HTTP Success Rate: $\ge 98.0\%$
  - P95 Request Latency: $\le 500\text{ ms}$
  - Transaction Success Rate: $\ge 97.0\%$
  - Resource consumption & pod restarts.
- **Instant Automated Rollback & Recovery**: When candidate releases breach thresholds, traffic is immediately reverted ($0\%$ candidate, $100\%$ stable) without manual intervention.
- **Fault Injection Experiment Lab**: Controlled failure injection modes (`NORMAL`, `HIGH_LATENCY`, `HTTP_ERRORS`, `FAILED_TRANSACTIONS`, `CPU_PRESSURE`, `MEMORY_PRESSURE`) with candidate targeting and auto-expiration.
- **Mathematically Bounded DORA Metrics**: Calculates Deployment Frequency, Change Lead Time, Change Failure Rate ($0.0\% - 100.0\%$, no anomalies), Failed Deployment Recovery Time (MTTR), and Deployment Rework Rate.

---

## 2. System Architecture

```mermaid
flowchart TD
    subgraph CI["GitHub Actions CI Pipeline"]
        DEV["Developer Commit / Push"] --> GH_TRIGGER["GitHub Actions Trigger"]
        GH_TRIGGER --> MVN_BUILD["Java 21 & Maven Test"]
        MVN_BUILD --> DOCKER_BUILD["Docker Multi-Stage Build"]
        DOCKER_BUILD --> TRIVY["Trivy Vulnerability Scan"]
        TRIVY --> GHCR["Publish to GHCR (Immutable SHA)"]
        GHCR --> GITOPS_UPDATE["Update kustomization.yaml [skip ci]"]
    end

    subgraph GitOps["GitOps Reconciler"]
        GIT_REPO[("GitHub Repository: Puneeth1079/CapstoneProject")]
        GITOPS_UPDATE --> GIT_REPO
        ARGO_CD["Argo CD Controller"] -->|Poll & Self-Heal| GIT_REPO
    end

    subgraph K8S["Kubernetes Cluster (cloudcart-system)"]
        ARGO_CD -->|Reconcile Desired State| ROLLOUT["Argo Rollouts (cloudcart-backend)"]
        ROLLOUT -->|10-Stage Stepper| TRAFFIC{"NGINX Ingress (Canary Weight)"}
        TRAFFIC -->|Weight 10%-90%| CANARY_PODS["Canary Pods (Candidate)"]
        TRAFFIC -->|Weight 90%-10%| STABLE_PODS["Stable Pods (v1.2.0)"]
        PG[("PostgreSQL DB (PVC)")] --- CANARY_PODS
        PG --- STABLE_PODS
    end

    subgraph Monitoring["Telemetry & Progressive Analysis"]
        CANARY_PODS -->|Scrape /actuator/prometheus| PROM["Prometheus Server"]
        STABLE_PODS -->|Scrape /actuator/prometheus| PROM
        ANALYSIS["AnalysisTemplate (Metric Gates)"] -->|Query Live Metrics| PROM
        ANALYSIS -->|Breach Detected| ROLLOUT
        ROLLOUT -->|Abort & Restore Stable| TRAFFIC
    end

    subgraph RCC["GitOps Release Control Center"]
        PROM --> RCC_BACKEND["Control Center Backend (Port 8082)"]
        ARGO_CD --> RCC_BACKEND
        GIT_REPO --> RCC_BACKEND
        RCC_BACKEND --> RCC_UI["Dark-Themed React Dashboard (Port 3000)"]
        RCC_BACKEND --> DORA_ENGINE["Persistent DORA Calculation Engine"]
    end
```

---

## 3. End-to-End Closed-Loop Workflow Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer
    participant GH as GitHub Actions (CI)
    participant GHCR as GitHub Container Registry
    participant Git as Git Repository (main)
    participant ArgoCD as Argo CD
    participant Rollouts as Argo Rollouts Controller
    participant Prom as Prometheus
    participant ControlCenter as Release Control Center

    Dev->>Git: Push CloudCart code changes
    Git->>GH: Trigger CI workflow
    GH->>GH: Compile Java 21, Run Unit & Integration Tests
    GH->>GHCR: Publish Docker image (cloudcart-backend:<commit-sha>)
    GH->>Git: Commit updated image tag to kustomization.yaml [skip ci]
    
    ArgoCD->>Git: Detect updated desired state
    ArgoCD->>Rollouts: Apply Rollout manifest
    
    loop 10-Stage Progressive Canary (10% to 100%)
        Rollouts->>Rollouts: Set canary traffic weight (10%, 20%, ..., 100%)
        Rollouts->>Rollouts: Wait observation period (15s demo / 60s standard)
        Rollouts->>Prom: Trigger AnalysisRun query
        Prom-->>Rollouts: Return HTTP success, P95 latency, TX success
        alt Metrics Healthy (>=98% Success, <=500ms P95, >=97% TX)
            Rollouts->>Rollouts: Automatically advance to next canary stage
        else Metrics Breached (Threshold Violation)
            Rollouts->>Rollouts: Abort rollout immediately
            Rollouts->>Rollouts: Restore 100% traffic to stable release
            Rollouts->>ControlCenter: Notify Failure & Record Rollback Event
        end
    end

    ControlCenter->>ControlCenter: Calculate & Persist DORA Metrics
    ControlCenter-->>Dev: Live Dashboard reflects complete operational lifecycle
```

---

## 4. Repository Structure

```
Capstone Prototype/
├── .github/
│   └── workflows/
│       ├── cloudcart-ci-cd.yml          # Automated CI/CD pipeline & GitOps manifest reconciler
│       └── pr-validation.yml            # Pull request build & test verification gate
├── argo-rollouts/
│   ├── analysis-templates/
│   │   └── prometheus-analysis.yaml     # Metric-driven AnalysisTemplate (HTTP, P95, TX, CPU, Restarts)
│   ├── rollouts/
│   │   └── cloudcart-backend-rollout.yaml # 10-stage progressive canary Rollout specification
│   └── services/
│       └── cloudcart-services.yaml      # Separate stable & canary Kubernetes ClusterIP services
├── cloudcart/
│   ├── backend/
│   │   ├── Dockerfile                   # Multi-stage production Dockerfile (Temurin 21)
│   │   ├── pom.xml                      # Spring Boot 3.2, Micrometer, Flyway, PostgreSQL
│   │   └── src/                         # E-commerce store & Fault Injection Experiment Lab
│   └── frontend/
│       ├── Dockerfile                   # Multi-stage production NGINX Dockerfile
│       ├── nginx.conf                   # Reverse proxy configuration (/api, /actuator)
│       └── src/                         # React 18, Tailwind CSS, Experiment Control UI
├── kubernetes/
│   ├── argo-cd/
│   │   └── cloudcart-application.yaml   # Declarative Argo CD Application (Self-heal & Ignore differences)
│   ├── base/
│   │   ├── namespace.yaml               # cloudcart-system namespace
│   │   ├── postgres.yaml                # PostgreSQL deployment, service, secret, PVC
│   │   ├── cloudcart-frontend.yaml      # CloudCart React frontend deployment & service
│   │   ├── control-center.yaml          # GitOps Release Control Center manifests
│   │   ├── ingress.yaml                 # NGINX Ingress with weighted canary routing
│   │   └── kustomization.yaml           # Base Kustomize resource index
│   └── overlays/
│       └── production/
│           └── kustomization.yaml       # Production overlay with immutable image tags
├── release-control-center/
│   ├── backend/
│   │   ├── Dockerfile                   # Control Center Backend multi-stage Dockerfile
│   │   ├── pom.xml                      # Spring Boot 3, H2/Postgres, WebClient integrations
│   │   └── src/                         # DORA engine, Rollout controller, Prometheus client
│   └── frontend/
│       ├── Dockerfile                   # Control Center Frontend NGINX Dockerfile
│       └── src/                         # Dark-themed management dashboard
├── scripts/
│   ├── setup-cluster.ps1 / .sh         # Kubernetes, Argo CD, Argo Rollouts bootstrap scripts
│   ├── validate-scenarios.ps1 / .sh     # Automated validation runner for Scenarios A through H
│   ├── traffic-generator.ps1 / .sh     # Synthetic user traffic generator for Prometheus metrics
│   └── load-test-k6.js                  # k6 load testing script with performance thresholds
├── start-release-control-center.bat      # Windows quick launcher for Release Control Center
├── start-cloudcart.bat                  # Windows quick launcher for CloudCart Storefront
└── start-all.bat                        # Windows unified launcher for all services
```

---

## 5. Prerequisites & System Requirements

| Tool | Recommended Version | Purpose |
|---|---|---|
| **JDK** | 21 (LTS) | Spring Boot compilation and backend execution |
| **Apache Maven** | 3.9+ | Build management and automated test execution |
| **Node.js** | 20+ / 24+ | Frontend dependency management and Vite packaging |
| **Docker** | 24+ | Multi-stage image builds and containerization |
| **Kubernetes** | 1.28+ (Minikube / kind / cloud) | Cluster orchestration and progressive canary rollout |
| **Argo CD** | 2.10+ | Declarative GitOps reconciliation controller |
| **Argo Rollouts** | 1.6+ | Progressive delivery canary controller & AnalysisRuns |
| **Prometheus** | 2.45+ | Metrics scraper and golden signals evaluation engine |

---

## 6. Quick Start Guide

### 6.1 Running in Local Development Mode (Standalone)

Quick-launch scripts are included in the repository root:

1. **Start GitOps Release Control Center**:
   ```powershell
   .\start-release-control-center.bat
   ```
   - **Frontend UI**: [http://localhost:3000](http://localhost:3000)
   - **Backend API**: [http://localhost:8082](http://localhost:8082)
   - **Actuator Health**: [http://localhost:8082/actuator/health](http://localhost:8082/actuator/health)
   - Embedded H2 database file (`./data/controlcenter`), pre-seeded automatically on startup.

2. **Start CloudCart Storefront Application**:
   *(Ensure PostgreSQL or local database is running)*
   ```powershell
   .\start-cloudcart.bat
   ```
   - **Frontend Store**: [http://localhost:3001](http://localhost:3001)
   - **Backend API**: [http://localhost:8081](http://localhost:8081)
   - **Fault Injection Lab**: [http://localhost:3001/experiment](http://localhost:3001/experiment)

3. **Start Synthetic Traffic Generation**:
   ```powershell
   .\scripts\traffic-generator.ps1 -BaseUrl "http://localhost:8081" -DurationSeconds 300
   ```

---

### 6.2 Running in Kubernetes GitOps Mode

1. **Bootstrap Cluster & Controllers**:
   ```powershell
   .\scripts\setup-cluster.ps1
   ```
   Or on Linux/macOS:
   ```bash
   chmod +x ./scripts/*.sh
   ./scripts/setup-cluster.sh
   ```

2. **Access Kubernetes Dashboards**:
   - **Argo CD UI**:
     ```bash
     kubectl port-forward svc/argocd-server -n argocd 8080:443
     ```
     Access at `https://localhost:8080` (Username: `admin`, password via `kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath="{.data.password}" | base64 -d`).
   - **Argo Rollouts UI**:
     ```bash
     kubectl argo rollouts dashboard -n cloudcart-system
     ```
     Access at `http://localhost:3100`.

---

## 7. GitHub Actions CI/CD Pipeline

The workflow defined in [.github/workflows/cloudcart-ci-cd.yml](file:///c:/Users/PUNEETH/Desktop/Capstone%20Prototype/.github/workflows/cloudcart-ci-cd.yml) executes on every push to the `main` branch affecting `cloudcart/**`:

1. **Component Path Filtering**: Detects whether backend, frontend, or both require compilation using `dorny/paths-filter`.
2. **Automated Testing & Multi-Stage Build**:
   - Backend: JDK 21 setup, Maven clean & unit/integration test execution, multi-stage Docker build.
   - Frontend: Node 20 setup, `npm ci`, production build, NGINX container build.
3. **Container Security Scanning**: Trivy scans images for critical and high CVEs prior to publishing.
4. **Publishing to GHCR**: Images pushed with immutable commit SHA tags:
   `ghcr.io/puneeth1079/capstoneproject/cloudcart-backend:<commit-sha>`
   `ghcr.io/puneeth1079/capstoneproject/cloudcart-frontend:<commit-sha>`
5. **Automated GitOps Reconciliation**: Kustomize automatically updates the production overlay:
   ```bash
   kustomize edit set image ghcr.io/puneeth1079/capstoneproject/cloudcart-backend=ghcr.io/puneeth1079/capstoneproject/cloudcart-backend:<commit-sha>
   ```
6. **Recursive Trigger Prevention**: The pipeline commits with message prefix `ci(gitops): reconcile candidate [skip ci]` to prevent infinite workflow loops.
7. **Concurrency Guard**: `concurrency: group: cloudcart-release-pipeline, cancel-in-progress: false` ensures in-flight deployments are never corrupted by rapid successive commits.

---

## 8. Progressive Canary Delivery & Metric-Driven Rollouts

### 8.1 Ten-Stage Canary Progression Specification
The rollout specification in [argo-rollouts/rollouts/cloudcart-backend-rollout.yaml](file:///c:/Users/PUNEETH/Desktop/Capstone%20Prototype/argo-rollouts/rollouts/cloudcart-backend-rollout.yaml) replaces legacy coarse progression with 10 granular stages:

| Stage | Canary Weight | Stable Weight | Timed Observation (Demo Profile) | Timed Observation (Standard Profile) |
|---|---|---|---|---|
| **Step 1** | 10% | 90% | 15s | 60s |
| **Step 2** | 20% | 80% | 15s | 60s |
| **Step 3** | 30% | 70% | 15s | 60s |
| **Step 4** | 40% | 60% | 15s | 60s |
| **Step 5** | 50% | 50% | 15s | 60s |
| **Step 6** | 60% | 40% | 15s | 60s |
| **Step 7** | 70% | 30% | 15s | 60s |
| **Step 8** | 80% | 20% | 15s | 60s |
| **Step 9** | 90% | 10% | 15s | 60s |
| **Step 10** | 100% | 0% | Full Promotion Complete | Full Promotion Complete |

### 8.2 Prometheus AnalysisTemplate Metric Queries
Configured in [argo-rollouts/analysis-templates/prometheus-analysis.yaml](file:///c:/Users/PUNEETH/Desktop/Capstone%20Prototype/argo-rollouts/analysis-templates/prometheus-analysis.yaml):

1. **HTTP Success Rate ($\ge 98.0\%$)**:
   ```promql
   (
     (
       sum(rate(http_server_requests_seconds_count{app="cloudcart-backend", status!~"5.*"}[1m]))
       /
       (sum(rate(http_server_requests_seconds_count{app="cloudcart-backend"}[1m])) > 0)
     ) * 100
   ) or on() vector(100.0)
   ```

2. **P95 Request Latency ($\le 500\text{ ms}$)**:
   ```promql
   (
     histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket{app="cloudcart-backend"}[1m])) by (le)) * 1000
   ) or on() vector(150.0)
   ```

3. **Transaction Success Rate ($\ge 97.0\%$)**:
   ```promql
   (
     (
       sum(rate(cloudcart_orders_created_total{app="cloudcart-backend"}[1m]))
       /
       (
         sum(rate(cloudcart_orders_created_total{app="cloudcart-backend"}[1m])) +
         sum(rate(cloudcart_orders_failed_total{app="cloudcart-backend"}[1m]))
       )
     ) * 100
   ) or on() vector(99.5)
   ```

4. **Pod CPU Utilization ($\le 85.0\%$)**:
   ```promql
   (
     avg(rate(container_cpu_usage_seconds_total{namespace="cloudcart-system", container="cloudcart-backend"}[1m])) * 100
   ) or on() vector(25.0)
   ```

5. **Pod Restarts ($\le 1$)**:
   ```promql
   sum(changes(kube_pod_status_ready{namespace="cloudcart-system", condition="true"}[5m])) or on() vector(0)
   ```

---

## 9. CloudCart Fault Injection Experiment Lab

The Fault Injection service allows operators to test automated canary rollback under controlled conditions without corrupting the production database.

| Fault Mode | Controlled Behaviour | Breached Threshold | Default Value | Target Protection |
|---|---|---|---|---|
| `NORMAL` | Optimal baseline operations | None (All Pass) | Baseline | None |
| `HIGH_LATENCY` | Injects sleep delay on candidate requests | P95 Latency $> 500\text{ ms}$ | $2500\text{ ms}$ | Candidate Only |
| `HTTP_ERRORS` | Returns HTTP 500 Internal Server Errors | Success Rate $< 98.0\%$ | $50\%$ error rate | Candidate Only |
| `FAILED_TRANSACTIONS` | Simulates order failures with rollback | TX Success $< 97.0\%$ | $50\%$ fail rate | Candidate Only |
| `CPU_PRESSURE` | Bounded CPU computation loop | CPU Util $> 85.0\%$ | $300\text{ ms}$ load | Candidate Only |
| `MEMORY_PRESSURE` | Bounded temporary heap allocation | Memory Util $> 85.0\%$ | $50\text{ MB}$ buffer | Candidate Only |

### Experiment Control Safeguards
- **Auto-Expiration**: Faults automatically expire after a configurable duration (e.g., $120\text{ s}$) and restore `NORMAL` state.
- **Canary Isolation**: Candidate-only targeting ensures stable release pods serving live customers remain unaffected.
- **Monitoring Protection**: Actuator health and Prometheus scraper endpoints (`/actuator/**`) are never delayed or faulted.

---

## 10. Mathematically Bounded DORA Metrics Engine

All metrics are calculated strictly from persistent unique database records (`DeploymentEntity` and `RollbackEvent`):

1. **Deployment Frequency**:
   $$\text{Deployment Frequency} = \frac{\text{Total Successful Deployments}}{\text{Observation Window (Days)}}$$
   - *Elite*: $\ge 1.0\text{ / day}$ | *High*: $0.14 - 1.0\text{ / day}$ | *Medium*: $0.03 - 0.14\text{ / day}$ | *Low*: $< 0.03\text{ / day}$

2. **Change Lead Time**:
   $$\text{Lead Time} = \text{Average}(\text{Deployment Completed Timestamp} - \text{Commit Timestamp})$$
   - *Elite*: $< 1\text{ hr}$ | *High*: $1 - 24\text{ hrs}$ | *Medium*: $1\text{ day} - 1\text{ week}$

3. **Change Failure Rate (CFR)**:
   $$\text{CFR} = \left( \frac{\text{Failed Deployments} + \text{Rollback Incidents}}{\text{Total Production Deployments}} \right) \times 100\%$$
   - Strictly bounded mathematically: $0.0\% \le \text{CFR} \le 100.0\%$. (Zero mathematical anomalies; fixed legacy $650\%$ bug).
   - *Elite*: $0\% - 5\%$ | *High*: $5\% - 15\%$ | *Medium*: $15\% - 30\%$ | *Low*: $> 30\%$

4. **Failed Deployment Recovery Time (MTTR)**:
   $$\text{Recovery Time} = \text{Average}(\text{Healthy Stable Restoration Timestamp} - \text{Fault Detection Timestamp})$$
   - Recorded in minutes from verified automated rollback events.

5. **Deployment Rework Rate**:
   $$\text{Rework Rate} = \left( \frac{\text{Deployments Requiring Rollback / Hotfix within 24h}}{\text{Total Deployments}} \right) \times 100\%$$

---

## 11. Automated Test & Validation Scenarios (A - H)

Run the complete validation suite:
```powershell
.\scripts\validate-scenarios.ps1
```

| Scenario | Objective | Validation Procedure | Expected Outcome |
|---|---|---|---|
| **Scenario A** | Successful Release | Push code, observe CI, advance 10 canary stages | Canary reaches 100%, promoted to stable, 0 rollbacks |
| **Scenario B** | High Latency Breach | Activate `HIGH_LATENCY` ($2500\text{ ms}$) on candidate | P95 exceeds $500\text{ ms}$, AnalysisRun fails, traffic reverted to 0% |
| **Scenario C** | HTTP Error Storm | Activate `HTTP_ERRORS` ($50\%$) on candidate | HTTP Success Rate drops to $51.4\%$, rollout aborted immediately |
| **Scenario D** | Transaction Failure | Activate `FAILED_TRANSACTIONS` during canary stage | Order success drops to $48\%$, rollout aborted without DB corruption |
| **Scenario E** | Monitoring Unavailable | Disconnect or simulate empty Prometheus query | `consecutiveErrorLimit` triggers, release held, never unsafe promotion |
| **Scenario F** | CI Build Failure | Introduce syntax or unit test failure | CI workflow aborts at Maven test, no Docker image published, no GitOps update |
| **Scenario G** | Concurrent Commits | Push successive rapid commits to `main` | Concurrency group serializes releases, `[skip ci]` avoids recursive loops |
| **Scenario H** | Recovery & DORA | Verify stable health after abort & DORA stats | Stable healthy, MTTR logged, CFR mathematically consistent |

---

## 12. Security & Compliance Architecture

- **Least Privilege RBAC**: Kubernetes ServiceAccounts scoped strictly to `cloudcart-system` and `argo-rollouts`.
- **Zero Token Exposure**: Frontend settings and clients never leak access tokens or API keys to the browser.
- **Non-Root Containers**: Dockerfiles configure unprivileged system users (`appuser:appgroup`).
- **Container Vulnerability Scanning**: Trivy executes inside the CI pipeline before image publishing.
- **Transactional Integrity**: Pessimistic write locks (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) in `InventoryRepository` strictly prevent race conditions and negative inventory under concurrent checkout traffic.

---

## 13. Capstone Demonstration Runbook

### Step 1: Launch the Platform
```powershell
.\start-all.bat
```
Verify the following dashboards are accessible:
- GitOps Release Control Center: [http://localhost:3000](http://localhost:3000)
- CloudCart Storefront: [http://localhost:3001](http://localhost:3001)

### Step 2: Demonstrate Normal Progressive Canary Progression (Scenario A)
1. Open **Progressive Delivery** on Control Center UI (`http://localhost:3000/progressive-delivery`).
2. Notice the 10-stage timeline (10%, 20%, ..., 100%).
3. Click **Promote (+10%)** or observe automatic advancement.
4. Verify traffic weights update authoritatively on both the progress bar and labels ($10\% \rightarrow 90\%$, $20\% \rightarrow 80\%$, etc.).

### Step 3: Demonstrate Automated Metric-Driven Rollback (Scenario B / C)
1. Navigate to **Release Experiments** (`http://localhost:3000/experiments`).
2. Click **Activate HIGH_LATENCY** or **HTTP_ERRORS**.
3. Return to **Progressive Delivery**:
   - AnalysisRun detects threshold breach (P95 latency $> 500\text{ ms}$ or Success $< 98\%$).
   - Rollout status changes to **Degraded (Failed)**.
   - Traffic instantly restored to $0\%$ Canary / $100\%$ Stable.
4. Navigate to **Rollback History** (`http://localhost:3000/rollback-history`):
   - Verify the incident is recorded with breached metric, measured value, threshold, and MTTR recovery time.
5. Navigate to **DORA Metrics** (`http://localhost:3000/dora-metrics`):
   - Verify Change Failure Rate updates consistently with no mathematical anomalies.
