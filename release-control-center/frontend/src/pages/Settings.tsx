import React, { useState } from 'react';
import { Settings as SettingsIcon, Server, Database, GitBranch, Radio, Check, Globe } from 'lucide-react';

export const Settings: React.FC = () => {
  const [profile, setProfile] = useState<'local' | 'k8s'>('local');

  const configs = {
    local: {
      argoCd: 'http://localhost:8080',
      prometheus: 'http://localhost:9090',
      cloudcart: 'http://localhost:8081',
      k8sMaster: 'http://localhost:6443',
      repo: 'Puneeth1079/CapstoneProject',
      description: 'Local development profile (Standalone host ports)'
    },
    k8s: {
      argoCd: 'http://argocd-server.argocd.svc:80',
      prometheus: 'http://prometheus-k8s.monitoring.svc:9090',
      cloudcart: 'http://cloudcart-backend-stable.cloudcart-system.svc:8081',
      k8sMaster: 'https://kubernetes.default.svc',
      repo: 'Puneeth1079/CapstoneProject',
      description: 'In-Cluster Kubernetes profile (Internal ClusterIP DNS)'
    }
  };

  const current = configs[profile];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-100 flex items-center gap-2">
          <SettingsIcon className="w-7 h-7 text-slate-400" />
          <span>Platform Settings & Integration Configurations</span>
        </h1>
        <p className="text-slate-400 text-sm">DevOps ecosystem endpoints, cluster topology parameters, and GitOps target repository</p>
      </div>

      <div className="bg-slate-900 border border-slate-800 p-6 rounded-2xl space-y-6 max-w-3xl">
        <div className="flex justify-between items-center pb-4 border-b border-slate-800">
          <div>
            <h2 className="text-sm font-bold uppercase tracking-wider text-slate-400 flex items-center gap-2">
              <Radio className="w-4 h-4 text-blue-400" />
              <span>Deployment Topology Profile</span>
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">{current.description}</p>
          </div>

          <div className="flex bg-slate-950 p-1 rounded-xl border border-slate-800 text-xs">
            <button
              onClick={() => setProfile('local')}
              className={`px-3 py-1.5 rounded-lg font-semibold transition ${
                profile === 'local' ? 'bg-blue-600 text-white shadow-md' : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              Local / Standalone
            </button>
            <button
              onClick={() => setProfile('k8s')}
              className={`px-3 py-1.5 rounded-lg font-semibold transition ${
                profile === 'k8s' ? 'bg-blue-600 text-white shadow-md' : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              Kubernetes In-Cluster
            </button>
          </div>
        </div>

        <div className="space-y-4">
          <div className="space-y-3 text-xs">
            <div>
              <label className="block text-slate-400 mb-1 font-semibold">GitHub GitOps Target Repository</label>
              <input
                type="text"
                readOnly
                value={current.repo}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 font-mono text-cyan-400 font-bold"
              />
            </div>

            <div>
              <label className="block text-slate-400 mb-1 font-semibold">Argo CD Reconciler Endpoint</label>
              <input
                type="text"
                readOnly
                value={current.argoCd}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 font-mono text-slate-200"
              />
            </div>

            <div>
              <label className="block text-slate-400 mb-1 font-semibold">Prometheus Metric Server URL</label>
              <input
                type="text"
                readOnly
                value={current.prometheus}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 font-mono text-slate-200"
              />
            </div>

            <div>
              <label className="block text-slate-400 mb-1 font-semibold">CloudCart Target Microservice URL</label>
              <input
                type="text"
                readOnly
                value={current.cloudcart}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 font-mono text-slate-200"
              />
            </div>

            <div>
              <label className="block text-slate-400 mb-1 font-semibold">Kubernetes API Master URL</label>
              <input
                type="text"
                readOnly
                value={current.k8sMaster}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-2.5 font-mono text-slate-200"
              />
            </div>
          </div>
        </div>

        <div className="pt-4 border-t border-slate-800 flex justify-between items-center text-xs text-slate-400 font-mono">
          <span>Platform: GitOps Release Control Center v2.0</span>
          <span className="text-emerald-400 font-bold flex items-center gap-1">
            <Check className="w-3.5 h-3.5" /> Credential Hardening: Zero frontend token exposure
          </span>
        </div>
      </div>
    </div>
  );
};
