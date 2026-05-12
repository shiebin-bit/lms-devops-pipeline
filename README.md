# LMS DevOps Pipeline

Angular and Spring Boot Learning Management System prepared for a DevOps pipeline demo with GitHub Actions, GHCR, Snyk, Terraform, Kubernetes k3s, and Google Cloud.

Repository: [shiebin-bit/lms-devops-pipeline](https://github.com/shiebin-bit/lms-devops-pipeline)

## Overview

This project is a microservices-based LMS used to demonstrate CI/CD and cloud deployment. The application code is split into an Angular frontend, Spring Boot backend services, a MySQL database seed, Kubernetes manifests, Terraform infrastructure, and separate testing workflows.

The current deployment target is one Google Compute Engine VM running k3s. GitHub Actions builds and publishes Docker images to GitHub Container Registry, then the manual CD workflow provisions the VM and deploys the Kubernetes manifests.

## Project Structure

```text
backend/        Spring Boot microservices
frontend/       Angular application
database/       MySQL initialization SQL for local and k3s database seed
k8s/            Kubernetes manifests for k3s
terraform/      Google Cloud VM and k3s infrastructure
e2e/            Cypress and Playwright smoke tests
performance/   JMeter smoke test plan
.github/        GitHub Actions workflows
```

## Services

| Component | Path | Port | Purpose |
| --- | --- | --- | --- |
| Frontend | `frontend/` | `4200` / NodePort `30420` | Angular UI |
| API Gateway | `backend/api-gateway` | `8600` / NodePort `30600` | Spring Cloud Gateway |
| Eureka Server | `backend/eureka-server` | `8761` / NodePort `30761` | Service discovery |
| Auth Service | `backend/auth-service` | `8601` | Login and registration |
| User Service | `backend/user-service` | `8602` | User management |
| Course Service | `backend/course-service` | `8603` | Courses and assignments |
| Enrollment Service | `backend/enrollment-service` | `8604` | Enrollments |
| Assessment Service | `backend/assessment-service` | `8605` | Assessments |
| MySQL | `database/init-db.sql` | `3306` | LMS databases |

The Angular app builds its API gateway URL from the browser hostname and port `8600`, so it can work locally and on the GCP VM external IP.

## Local Run

Build the Spring Boot jars:

```powershell
.\build-all.sh
```

Start the stack:

```powershell
docker compose up --build
```

Open:

```text
Frontend: http://localhost:4200
Gateway:  http://localhost:8600
Eureka:   http://localhost:8761
```

Seed users:

```text
admin / admin123
instructor / instructor123
student / student123
```

## CI Pipeline

Workflow: `.github/workflows/ci.yml`

Runs on push to `main` and pull requests.

CI stages:

| Stage | Tooling | What it does |
| --- | --- | --- |
| Frontend build/test | npm, Angular CLI, Jasmine headless | Installs Angular dependencies, builds the app, runs Jasmine tests |
| Backend test | Maven, JUnit, Mockito | Runs tests for every Spring Boot service |
| Snyk scans | Snyk npm, Maven, Docker, IaC | Runs dependency, image, Kubernetes, and Terraform scans when `SNYK_TOKEN` is configured |
| Docker build/push | Docker, GHCR | Builds one image per service and pushes to GHCR on non-PR runs |

GHCR images:

```text
ghcr.io/shiebin-bit/lms-devops-pipeline/frontend
ghcr.io/shiebin-bit/lms-devops-pipeline/eureka-server
ghcr.io/shiebin-bit/lms-devops-pipeline/api-gateway
ghcr.io/shiebin-bit/lms-devops-pipeline/auth-service
ghcr.io/shiebin-bit/lms-devops-pipeline/user-service
ghcr.io/shiebin-bit/lms-devops-pipeline/course-service
ghcr.io/shiebin-bit/lms-devops-pipeline/enrollment-service
ghcr.io/shiebin-bit/lms-devops-pipeline/assessment-service
```

## CD Pipeline

Workflow: `.github/workflows/cd.yml`

CD is manually triggered from GitHub Actions using `Run workflow`.

CD stages:

| Stage | Tooling | What it does |
| --- | --- | --- |
| Terraform init/apply | Terraform, Google provider | Creates or updates one GCE VM |
| k3s bootstrap | VM startup script | Installs k3s on Ubuntu |
| Manifest deployment | kubectl through k3s | Deploys MySQL, Eureka, API Gateway, backend services, and frontend |
| Image rollout | kubectl set image | Updates deployments to the selected GHCR tag |

Default cloud setup:

```text
Cloud: Google Cloud
Region: asia-southeast1
Zone: asia-southeast1-a
VM: e2-medium
OS: Ubuntu 22.04
Runtime: k3s
```

Exposed demo URLs after CD:

```text
Frontend: http://<GCP_VM_EXTERNAL_IP>:30420
Gateway:  http://<GCP_VM_EXTERNAL_IP>:30600
Eureka:   http://<GCP_VM_EXTERNAL_IP>:30761
```

## Extra Test Workflows

These are separate from mandatory CI so normal push builds stay stable.

| Workflow | Schedule | Tool | Purpose |
| --- | --- | --- | --- |
| `.github/workflows/e2e.yml` | Manual and nightly | Cypress | Browser smoke test |
| `.github/workflows/e2e.yml` | Manual and nightly | Playwright | Browser smoke test |
| `.github/workflows/performance.yml` | Manual and nightly | JMeter | Frontend and login API performance smoke test |

Manual E2E input:

```text
base_url=http://<GCP_VM_EXTERNAL_IP>:30420
```

Manual JMeter input:

```text
host=<GCP_VM_EXTERNAL_IP>
```

## GitHub Actions Variables

Add these under `Settings > Secrets and variables > Actions > Variables`.

| Variable | Required | Example | Used by | Purpose |
| --- | --- | --- | --- | --- |
| `GCP_PROJECT_ID` | Yes for CD | `my-gcp-project` | CD / Terraform | Google Cloud project ID |
| `TF_STATE_BUCKET` | Yes for CD | `my-lms-tf-state` | CD / Terraform | GCS bucket for Terraform remote state |
| `LMS_BASE_URL` | Optional | `http://34.126.x.x:30420` | E2E workflow | Default frontend URL for scheduled Cypress/Playwright |
| `LMS_HOST` | Optional | `34.126.x.x` | Performance workflow | Default host for scheduled JMeter |

Create the `TF_STATE_BUCKET` bucket before the first CD run.

## GitHub Actions Secrets

Add these under `Settings > Secrets and variables > Actions > Secrets`.

| Secret | Required | Used by | Purpose |
| --- | --- | --- | --- |
| `SNYK_TOKEN` | Recommended | CI | Enables Snyk npm, Maven, Docker image, Kubernetes, and Terraform scans |
| `GCP_SA_KEY` | Yes for CD | CD | Google service account JSON used by Terraform |
| `GCE_SSH_PRIVATE_KEY` | Yes for CD | CD | Private SSH key used by GitHub Actions to connect to the GCE VM |
| `GCE_SSH_PUBLIC_KEY` | Yes for CD | CD / Terraform | Public SSH key injected into the GCE VM metadata |
| `MYSQL_ROOT_PASSWORD` | Yes for CD | CD / k3s | MySQL root password and Spring datasource password in Kubernetes |
| `GHCR_READ_TOKEN` | Only if GHCR package is private | CD / k3s | GitHub PAT with `read:packages` for pulling private GHCR images |

Built-in secret:

| Secret | Set manually? | Purpose |
| --- | --- | --- |
| `GITHUB_TOKEN` | No | GitHub automatically provides this for CI image push to GHCR |

For the simplest demo, keep the repository and GHCR packages public so k3s does not need `GHCR_READ_TOKEN`.

## Kubernetes

Kubernetes manifests are in `k8s/`.

Apply order for local k3s or Docker Desktop Kubernetes:

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secret.yaml
kubectl apply -f k8s/mysql.yaml
kubectl apply -f k8s/eureka-server.yaml
kubectl apply -f k8s/backend-services.yaml
kubectl apply -f k8s/frontend.yaml
```

Use `k8s/secret.yaml.example` as the local template. Do not commit real secrets.

## Terraform

Terraform files are in `terraform/`.

Firewall ports:

```text
22     SSH
30420  Frontend NodePort
30600  API Gateway NodePort
30761  Eureka dashboard NodePort
```

Manual Terraform flow:

```powershell
terraform -chdir=terraform init `
  -backend-config="bucket=<TF_STATE_BUCKET>" `
  -backend-config="prefix=lms/k3s"

terraform -chdir=terraform apply
```

## Current Status

The current `main` branch CI validates:

```text
Angular build and Jasmine tests
Maven JUnit/Mockito tests for all backend services
Docker image build and GHCR push
Kubernetes/Terraform Snyk IaC step when SNYK_TOKEN is configured
```
