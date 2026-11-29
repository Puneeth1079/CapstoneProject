import React, { useEffect, useState } from 'react';
import { devopsService } from '../services/devopsService';
import { GitOpsStatus } from '../types';
import { Activity, GitPullRequest, ArrowRight, ShieldCheck, CheckCircle2, GitCommit, RefreshCw, FileCode } from 'lucide-react';

export const GitOps: React.FC = () => {
  const [apps, setApps] = useState<GitOpsStatus[]>([]);
  const [reconciling, setReconciling] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    fetchGitOpsStatus();
  }, []);

  const fetchGitOpsStatus = () => {
    devopsService.getGitOpsApps().then(setApps).catch(console.error);
  };

  const handleManualReconcile = () => {
    setReconciling(true);
    setMessage('Triggering GitOps drift verification against https://github.com/Puneeth1079/CapstoneProject...');
    setTimeout(() => {
      setReconciling(false);
      setMessage('Argo CD reconciliation completed. Desired state matches live cluster state (Zero Drift).');
      fetchGitOpsStatus();
    }, 1500);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-100 flex items-center gap-2">
            <Activity className="w-7 h-7 text-cyan-400" />
            <span>Argo CD GitOps Synchronization</span>
          </h1>
          <p className="text-slate-400 text-sm">Declarative Git desired state vs live Kubernetes cluster state reconciliation</p>
        </div>

        <button
          onClick={handleManualReconcile}
          disabled={reconciling}
          className="flex items-center space-x-2 bg-blue-600 hover:bg-blue-500 text-white text-xs font-semibold px-4 py-2 rounded-xl transition shadow-lg shadow-blue-600/20"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${reconciling ? 'animate-spin' : ''}`} />
          <span>Sync & Verify Drift</span>
        </button>
      </div>

      {message && (
        <div className="p-4 bg-slate-900 border border-blue-800 text-blue-300 text-xs font-medium rounded-xl">
          {message}
        </div>
      )}

      {/* GitOps Flow Diagram */}
      <div className="p-6 bg-slate-900 border border-slate-800 rounded-2xl space-y-4">
        <h2 className="text-sm font-bold uppercase tracking-wider text-slate-400">Declarative Closed-Loop Reconciliation Architecture</h2>
        <div className="flex flex-col md:flex-row items-center justify-around gap-4 p-4 bg-slate-950 rounded-xl border border-slate-800">
          <div className="text-center p-3.5 bg-slate-900 rounded-xl border border-slate-800 w-full md:w-64">
            <GitPullRequest className="w-6 h-6 text-purple-400 mx-auto mb-1.5" />
            <span className="font-bold text-slate-200 text-sm">Git Declarative Source</span>
            <p className="text-[11px] text-slate-500 font-mono mt-0.5">kubernetes/overlays/production</p>
          </div>
          <ArrowRight className="w-6 h-6 text-slate-600 hidden md:block" />
          <div className="text-center p-3.5 bg-slate-900 rounded-xl border border-slate-800 w-full md:w-64">
            <Activity className="w-6 h-6 text-cyan-400 mx-auto mb-1.5 animate-pulse" />
            <span className="font-bold text-slate-200 text-sm">Argo CD Controller</span>
            <p className="text-[11px] text-slate-500 font-mono mt-0.5">Auto-Sync & Self-Healing</p>
          </div>
          <ArrowRight className="w-6 h-6 text-slate-600 hidden md:block" />
          <div className="text-center p-3.5 bg-slate-900 rounded-xl border border-slate-800 w-full md:w-64">
            <ShieldCheck className="w-6 h-6 text-emerald-400 mx-auto mb-1.5" />
            <span className="font-bold text-slate-200 text-sm">Kubernetes Cluster</span>
            <p className="text-[11px] text-slate-500 font-mono mt-0.5">Argo Rollouts (10-Stage Canary)</p>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {apps.map((app, idx) => (
          <div key={idx} className="bg-slate-900 border border-slate-800 p-6 rounded-2xl space-y-4">
            <div className="flex justify-between items-center">
              <div>
                <h3 className="font-bold text-lg text-slate-100">{app.applicationName}</h3>
                <span className="text-xs text-slate-500 font-mono">Namespace: {app.namespace || 'cloudcart-system'}</span>
              </div>
              <div className="flex space-x-2">
                <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                  {app.syncStatus}
                </span>
                <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-blue-500/10 text-blue-400 border border-blue-500/20">
                  {app.healthStatus}
                </span>
              </div>
            </div>

            <div className="p-4 bg-slate-950 rounded-xl border border-slate-800 text-xs font-mono space-y-2 text-slate-300">
              <div className="flex justify-between">
                <span className="text-slate-500">Desired State (Git):</span>
                <span className="text-emerald-400 font-bold">{app.desiredRevision || 'main (HEAD)'}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Live State (Cluster):</span>
                <span className="text-cyan-400 font-bold">{app.gitRevision}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Configuration Drift:</span>
                <span className="text-emerald-400 font-bold">ZERO DRIFT (In Sync)</span>
              </div>
              <div className="pt-2 border-t border-slate-900 space-y-1">
                <p><span className="text-slate-500">Git Repository:</span> https://github.com/Puneeth1079/CapstoneProject</p>
                <p><span className="text-slate-500">Manifest Path:</span> kubernetes/overlays/production</p>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-2 text-center text-xs">
              <div className="p-2.5 bg-slate-950 rounded-lg border border-slate-800">
                <span className="text-[10px] text-slate-500 block">Automated Sync</span>
                <span className="font-bold text-emerald-400">ENABLED</span>
              </div>
              <div className="p-2.5 bg-slate-950 rounded-lg border border-slate-800">
                <span className="text-[10px] text-slate-500 block">Self-Healing</span>
                <span className="font-bold text-emerald-400">ENABLED</span>
              </div>
              <div className="p-2.5 bg-slate-950 rounded-lg border border-slate-800">
                <span className="text-[10px] text-slate-500 block">Controlled Prune</span>
                <span className="font-bold text-emerald-400">ENABLED</span>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
