#!/bin/bash
set -e

echo "=========================================================="
echo "  Bootstrapping Metric-Driven GitOps Kubernetes Cluster"
echo "=========================================================="

echo "[1/6] Verifying cluster connectivity..."
kubectl cluster-info || minikube start --cpus=4 --memory=8192

echo "[2/6] Enabling Ingress controller..."
minikube addons enable ingress || true

echo "[3/6] Installing Argo Rollouts Controller..."
kubectl create namespace argo-rollouts --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -n argo-rollouts -f https://github.com/argoproj/argo-rollouts/releases/latest/download/install.yaml

echo "[4/6] Installing Argo CD Controller..."
kubectl create namespace argocd --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml

echo "[5/6] Applying CloudCart Production Manifests..."
kubectl apply -k kubernetes/overlays/production

echo "[6/6] Registering GitOps Application with Argo CD..."
kubectl apply -f kubernetes/argo-cd/cloudcart-application.yaml

echo "=========================================================="
echo " Cluster bootstrap complete! GitOps Reconciliation active."
echo "=========================================================="
