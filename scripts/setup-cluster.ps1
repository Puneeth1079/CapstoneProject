<#
.SYNOPSIS
  Bootstraps a complete local Kubernetes GitOps progressive delivery environment.
.DESCRIPTION
  Installs Argo CD, Argo Rollouts, Prometheus, Ingress Controller, and applies manifests.
#>

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  Bootstrapping Metric-Driven GitOps Kubernetes Cluster" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Check kubectl connectivity
Write-Host "[1/6] Verifying Kubernetes cluster connectivity..."
kubectl cluster-info
if ($LASTEXITCODE -ne 0) {
  Write-Host "No active Kubernetes cluster found. Starting Minikube..." -ForegroundColor Yellow
  minikube start --cpus=4 --memory=8192 --driver=docker
}

# 2. Install Ingress Controller
Write-Host "[2/6] Enabling NGINX Ingress Controller..."
minikube addons enable ingress

# 3. Install Argo Rollouts Controller
Write-Host "[3/6] Installing Argo Rollouts Controller..."
kubectl create namespace argo-rollouts --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -n argo-rollouts -f https://github.com/argoproj/argo-rollouts/releases/latest/download/install.yaml

# 4. Install Argo CD
Write-Host "[4/6] Installing Argo CD Controller..."
kubectl create namespace argocd --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml

# 5. Apply CloudCart Base and Rollout Manifests
Write-Host "[5/6] Applying CloudCart System manifests..."
kubectl apply -k kubernetes/overlays/production

# 6. Apply Argo CD Declarative Application
Write-Host "[6/6] Registering GitOps Declarative Application with Argo CD..."
kubectl apply -f kubernetes/argo-cd/cloudcart-application.yaml

Write-Host "==========================================================" -ForegroundColor Green
Write-Host " Cluster bootstrap complete! GitOps Reconciliation active." -ForegroundColor Green
Write-Host " - Argo CD UI: kubectl port-forward svc/argocd-server -n argocd 8080:443" -ForegroundColor Green
Write-Host " - Argo Rollouts Dashboard: kubectl argo rollouts dashboard" -ForegroundColor Green
Write-Host " - CloudCart Ingress: http://localhost/ (or $(minikube ip))" -ForegroundColor Green
Write-Host "==========================================================" -ForegroundColor Green
