# LMS DevOps Pipeline

Learning Management System built with Angular and Spring Boot microservices, prepared for GitHub Actions CI/CD, GHCR images, Google Cloud, Terraform, and k3s.

## Architecture

| Component | Port | Purpose |
| --- | --- | --- |
| `frontend/` | `4200` / NodePort `30420` | Angular UI |
| `backend/api-gateway` | `8600` / NodePort `30600` | Spring Cloud Gateway |
| `backend/eureka-server` | `8761` / NodePort `30761` | Service discovery |
| `backend/auth-service` | `8601` | Login and registration |
| `backend/user-service` | `8602` | User management |
| `backend/course-service` | `8603` | Courses and assignments |
| `backend/enrollment-service` | `8604` | Enrollments |
| `backend/assessment-service` | `8605` | Assessments |
| `mysql` | `3306` | LMS databases |

The Angular app calls the API gateway using the current browser hostname on port `8600`, so it works locally and from the GCP VM external IP.

## Project Structure

```text
backend/      Spring Boot microservices and Maven projects
frontend/     Angular application
database/     Local MySQL seed script for Docker Compose
k8s/          Kubernetes manifests for k3s
terraform/    Google Cloud VM and k3s infrastructure
e2e/          Cypress and Playwright smoke tests
performance/ JMeter smoke test plan
```

## Local Docker Run

Build Spring Boot jars first:

```powershell
.\build-all.sh
```

Then run all services:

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

## CI Workflow

`.github/workflows/ci.yml` runs on push and pull request.

It performs:

```text
Angular build
Jasmine headless tests
Maven JUnit/Mockito tests for all Spring Boot services
Snyk npm/Maven/container/IaC scans when SNYK_TOKEN is configured
Docker build for each service
GHCR push for each service on non-PR runs
```

GHCR image names:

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

## CD Workflow

`.github/workflows/cd.yml` is manual through GitHub Actions `Run workflow`.

It performs:

```text
Terraform init/apply
Create/update one Google Compute Engine VM
Install k3s through startup script
Copy Kubernetes manifests to the VM
Deploy MySQL, Eureka, API Gateway, Spring services, and Angular frontend
Set Kubernetes deployments to the selected GHCR image tag
```

After deploy:

```text
Frontend: http://<GCP_VM_EXTERNAL_IP>:30420
Gateway:  http://<GCP_VM_EXTERNAL_IP>:30600
Eureka:   http://<GCP_VM_EXTERNAL_IP>:30761
```

## E2E And Performance Workflows

These are manual/nightly workflows so normal push CI stays stable.

| Workflow | Tool | Purpose |
| --- | --- | --- |
| `.github/workflows/e2e.yml` | Cypress | Browser smoke test |
| `.github/workflows/e2e.yml` | Playwright | Browser smoke test |
| `.github/workflows/performance.yml` | JMeter | Frontend + login API smoke performance test |

For manual E2E runs, pass:

```text
base_url=http://<GCP_VM_EXTERNAL_IP>:30420
```

For manual JMeter runs, pass:

```text
host=<GCP_VM_EXTERNAL_IP>
```

## GitHub Variables

Add these under `Settings > Secrets and variables > Actions > Variables`:

| Variable | Example | Purpose |
| --- | --- | --- |
| `GCP_PROJECT_ID` | `my-gcp-project` | GCP project for Terraform |
| `TF_STATE_BUCKET` | `my-lms-tf-state` | GCS bucket for Terraform remote state |
| `LMS_BASE_URL` | `http://34.126.x.x:30420` | Optional default for scheduled E2E |
| `LMS_HOST` | `34.126.x.x` | Optional default for scheduled JMeter |

Create the `TF_STATE_BUCKET` bucket before the first CD run.

## GitHub Secrets

Add these under `Settings > Secrets and variables > Actions > Secrets`:

| Secret | Required | Purpose |
| --- | --- | --- |
| `SNYK_TOKEN` | Recommended | Snyk dependency, container, and IaC scans |
| `GCP_SA_KEY` | Yes for CD | Google service account JSON for Terraform |
| `GCE_SSH_PRIVATE_KEY` | Yes for CD | Private SSH key used by GitHub Actions |
| `GCE_SSH_PUBLIC_KEY` | Yes for CD | Public SSH key injected into the GCE VM |
| `MYSQL_ROOT_PASSWORD` | Yes for CD | MySQL root password used by the k3s deployment |
| `GHCR_READ_TOKEN` | Only if GHCR private | GitHub PAT with `read:packages` |

For the simplest demo, keep the GitHub repo and GHCR packages public so k3s can pull images without `GHCR_READ_TOKEN`.

## Kubernetes

Kubernetes manifests are in `k8s/`.

Apply order:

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

Default infrastructure:

```text
Cloud: Google Cloud
Region: asia-southeast1
Zone: asia-southeast1-a
VM: e2-medium
OS: Ubuntu 22.04
Runtime: k3s
```

Firewall ports:

```text
22 SSH
30420 Frontend
30600 API Gateway
30761 Eureka dashboard
```
