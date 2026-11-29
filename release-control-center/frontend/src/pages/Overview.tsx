import React, { useEffect, useState } from 'react';
import { devopsService } from '../services/devopsService';
import { DashboardSummary } from '../types';
import { Server, Activity, RefreshCcw, ShieldCheck, ArrowUpRight, Gauge, Layers, CheckCircle2, XCircle, Radio, Clock, TrendingUp } from 'lucide-react';
import { Link } from 'react-router-dom';

export const Overview: React.FC = () => {
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchSummary();
    const interval = setInterval(fetchSummary, 3000);
    return () => clearInterval(interval);
  }, []);

  const fetchSummary = () => {
    devopsService.getSummary()
      .then(data => {
        setSummary(data);
        setLoading(false);
      })
      .catch(err => {
        console.error('Error loading dashboard summary:', err);
        setLoading(false);
      });
  };

  if (loading || !summary) {
    return (
      <div className="flex items-center justify-center h-64 text-slate-400 space-x-2">
        <Activity className="w-6 h-6 animate-spin text-blue-500" />
        <span>Fetching live release control metrics...</span>
      </div>
    );
  }

  const statCards = [
    { label: 'Total Managed Apps', val: summary.totalApplications, icon: Server, color: 'text-blue-400', bg: 'bg-blue-500/10' },
    { label: 'Healthy Applications', val: summary.healthyApplications, icon: ShieldCheck, color: 'text-emerald-400', bg: 'bg-emerald-500/10' },
    { label: 'Active Rollouts', val: summary.activeRollouts, icon: Layers, color: 'text-amber-400', bg: 'bg-amber-500/10' },
    { label: 'Aborted / Failed', val: summary.failedDeployments, icon: RefreshCcw, color: summary.failedDeployments > 0 ? 'text-red-400' : 'text-slate-400', bg: 'bg-red-500/10' },
  ];

  const currentWeight = summary.activeRolloutSummary?.currentWeight ?? 0;
  const stableWeight = summary.activeRolloutSummary?.stableWeight ?? Math.max(0, 100 - currentWeight);
  const canaryWeight = summary.activeRolloutSummary?.canaryWeight ?? currentWeight;

  return (
    <div className="space-y-6">
      {/* Hero Banner */}
      <div className="p-6 rounded-2xl bg-gradient-to-r from-blue-950 via-slate-900 to-slate-950 border border-blue-800/40 relative overflow-hidden shadow-2xl">
        <div className="relative z-10 max-w-3xl space-y-2">
          <span className="text-xs font-bold uppercase tracking-widest text-blue-400 bg-blue-500/10 px-3 py-1 rounded-full border border-blue-500/20">
            GitOps Progressive Delivery & Release Control Platform
          </span>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight">
            {summary.heroMessage}
          </h1>
          <p className="text-xs sm:text-sm text-slate-300 leading-relaxed">
            Metric-driven release orchestration connected with GitHub Actions, Argo CD, Argo Rollouts, and Prometheus analysis.
          </p>
        </div>
      </div>

      {/* Primary KPI Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {statCards.map((c, i) => {
          const Icon = c.icon;
          return (
            <div key={i} className="bg-slate-900 border border-slate-800 p-5 rounded-2xl flex items-center justify-between shadow-sm">
              <div>
                <p className="text-slate-400 text-xs font-semibold uppercase tracking-wider">{c.label}</p>
                <p className="text-2xl font-bold text-slate-100 mt-1">{c.val}</p>
              </div>
              <div className={`p-3 rounded-xl ${c.bg} ${c.color}`}>
                <Icon className="w-6 h-6" />
              </div>
            </div>
          );
        })}
      </div>

      {/* Active Rollout & DORA Summary Cards */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Active Rollout Visual Card */}
        <div className="lg:col-span-2 bg-slate-900 border border-slate-800 p-6 rounded-2xl space-y-5">
          <div className="flex justify-between items-center">
            <div>
              <h2 className="text-lg font-bold text-slate-100 flex items-center gap-2">
                <Layers className="w-5 h-5 text-blue-400" />
                <span>Active Progressive Delivery Canary (CloudCart Backend)</span>
              </h2>
              <p className="text-xs text-slate-400">Argo Rollout Strategy: 10-Stage Canary (10% → 20% → ... → 100%)</p>
            </div>
            <Link to="/progressive-delivery" className="text-xs font-semibold text-blue-400 hover:text-blue-300 flex items-center gap-1">
              <span>View Controls</span>
              <ArrowUpRight className="w-4 h-4" />
            </Link>
          </div>

          {summary.activeRolloutSummary && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-slate-950 p-4 rounded-xl border border-slate-800/80 text-xs">
                <div>
                  <span className="text-slate-500 font-medium">Stable Version</span>
                  <p className="font-mono font-bold text-emerald-400 mt-0.5">{summary.activeRolloutSummary.stableVersion}</p>
                </div>
                <div>
                  <span className="text-slate-500 font-medium">Candidate Version</span>
                  <p className="font-mono font-bold text-cyan-400 mt-0.5">{summary.activeRolloutSummary.canaryVersion || 'N/A'}</p>
                </div>
                <div>
                  <span className="text-slate-500 font-medium">Current Stage</span>
                  <p className="font-bold text-blue-400 text-sm mt-0.5">Step {summary.activeRolloutSummary.currentStep} of 10 ({currentWeight}%)</p>
                </div>
                <div>
                  <span className="text-slate-500 font-medium">Analysis Status</span>
                  <p className={`font-bold mt-0.5 ${summary.activeRolloutSummary.analysisStatus === 'Failed' ? 'text-red-400' : 'text-emerald-400'}`}>
                    {summary.activeRolloutSummary.analysisStatus}
                  </p>
                </div>
              </div>

              {/* Authoritative Canary Traffic Visual Progress Bar */}
              <div className="space-y-1.5">
                <div className="flex justify-between text-xs font-semibold text-slate-300">
                  <span>Authoritative Traffic Distribution</span>
                  <span>{canaryWeight}% Candidate / {stableWeight}% Stable</span>
                </div>
                <div className="w-full h-3.5 bg-slate-800 rounded-full overflow-hidden flex">
                  <div
                    className="bg-emerald-500 h-full transition-all duration-500"
                    style={{ width: `${stableWeight}%` }}
                    title={`Stable Traffic: ${stableWeight}%`}
                  />
                  <div
                    className="bg-cyan-400 h-full transition-all duration-500"
                    style={{ width: `${canaryWeight}%` }}
                    title={`Canary Candidate Traffic: ${canaryWeight}%`}
                  />
                </div>
                {/* Dynamically derived authoritative labels */}
                <div className="flex justify-between text-[11px] text-slate-400 font-mono">
                  <span className="flex items-center gap-1.5">
                    <span className="w-2 h-2 rounded-full bg-emerald-500 inline-block" />
                    <span>Stable Release ({stableWeight}%)</span>
                  </span>
                  <span className="flex items-center gap-1.5">
                    <span className="w-2 h-2 rounded-full bg-cyan-400 inline-block" />
                    <span>Candidate Canary ({canaryWeight}%)</span>
                  </span>
                </div>
              </div>

              {/* Prometheus Analysis Template Checks */}
              <div className="space-y-2 pt-2">
                <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400">Prometheus Metric AnalysisTemplate Thresholds</h3>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  {summary.activeRolloutSummary.metricsAnalysis?.map((m: any, idx: number) => (
                    <div key={idx} className="p-3 bg-slate-950 border border-slate-800 rounded-xl flex items-center justify-between text-xs">
                      <div>
                        <p className="font-medium text-slate-300">{m.name}</p>
                        <p className="font-bold text-white mt-0.5">{m.value} <span className="text-slate-500 font-normal">({m.threshold})</span></p>
                      </div>
                      {m.status === 'PASS' ? (
                        <CheckCircle2 className="w-5 h-5 text-emerald-400 shrink-0" />
                      ) : (
                        <XCircle className="w-5 h-5 text-red-400 shrink-0" />
                      )}
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}
        </div>

        {/* DORA Metrics Overview Card */}
        <div className="bg-slate-900 border border-slate-800 p-6 rounded-2xl space-y-4">
          <div className="flex justify-between items-center">
            <h2 className="text-lg font-bold text-slate-100 flex items-center gap-2">
              <Gauge className="w-5 h-5 text-purple-400" />
              <span>DORA Metrics</span>
            </h2>
            <Link to="/dora-metrics" className="text-xs font-semibold text-purple-400 hover:text-purple-300">
              Details
            </Link>
          </div>

          {summary.doraSummary && (
            <div className="space-y-3">
              <div className="p-3.5 bg-slate-950 border border-slate-800/80 rounded-xl flex justify-between items-center">
                <div>
                  <p className="text-xs text-slate-400">Deployment Frequency</p>
                  <p className="text-lg font-bold text-white">{summary.doraSummary.deploymentFrequency.toFixed(1)} / day</p>
                </div>
                <span className="text-xs font-extrabold px-2.5 py-1 rounded-lg bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 uppercase">
                  {summary.doraSummary.deploymentFrequencyRating}
                </span>
              </div>

              <div className="p-3.5 bg-slate-950 border border-slate-800/80 rounded-xl flex justify-between items-center">
                <div>
                  <p className="text-xs text-slate-400">Lead Time for Changes</p>
                  <p className="text-lg font-bold text-white">{summary.doraSummary.leadTimeHours.toFixed(1)} hrs</p>
                </div>
                <span className="text-xs font-extrabold px-2.5 py-1 rounded-lg bg-cyan-500/20 text-cyan-400 border border-cyan-500/30 uppercase">
                  {summary.doraSummary.leadTimeRating}
                </span>
              </div>

              <div className="p-3.5 bg-slate-950 border border-slate-800/80 rounded-xl flex justify-between items-center">
                <div>
                  <p className="text-xs text-slate-400">Change Failure Rate</p>
                  <p className="text-lg font-bold text-white">{summary.doraSummary.changeFailureRatePct.toFixed(1)}%</p>
                </div>
                <span className="text-xs font-extrabold px-2.5 py-1 rounded-lg bg-amber-500/20 text-amber-400 border border-amber-500/30 uppercase">
                  {summary.doraSummary.changeFailureRateRating}
                </span>
              </div>

              <div className="p-3.5 bg-slate-950 border border-slate-800/80 rounded-xl flex justify-between items-center">
                <div>
                  <p className="text-xs text-slate-400">Failed Recovery Time (MTTR)</p>
                  <p className="text-lg font-bold text-white">{summary.doraSummary.mttrMinutes.toFixed(1)} mins</p>
                </div>
                <span className="text-xs font-extrabold px-2.5 py-1 rounded-lg bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 uppercase">
                  {summary.doraSummary.mttrRating}
                </span>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Live Integration Connectivity Status */}
      <div className="p-5 bg-slate-900 border border-slate-800 rounded-2xl space-y-3">
        <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400 flex items-center gap-2">
          <Radio className="w-4 h-4 text-blue-400" />
          <span>Live Infrastructure Integrations</span>
        </h3>
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 text-xs font-mono">
          <div className="p-3 bg-slate-950 rounded-xl border border-slate-800">
            <span className="text-slate-500 block text-[10px] uppercase font-bold">Argo CD Reconciler</span>
            <span className="font-semibold text-emerald-400">{summary.argoCdStatus}</span>
          </div>
          <div className="p-3 bg-slate-950 rounded-xl border border-slate-800">
            <span className="text-slate-500 block text-[10px] uppercase font-bold">Prometheus Scraper</span>
            <span className="font-semibold text-cyan-400">{summary.prometheusStatus}</span>
          </div>
          <div className="p-3 bg-slate-950 rounded-xl border border-slate-800">
            <span className="text-slate-500 block text-[10px] uppercase font-bold">GitHub Actions API</span>
            <span className="font-semibold text-purple-400">Connected (Puneeth1079/CapstoneProject)</span>
          </div>
          <div className="p-3 bg-slate-950 rounded-xl border border-slate-800">
            <span className="text-slate-500 block text-[10px] uppercase font-bold">Kubernetes Rollouts</span>
            <span className="font-semibold text-blue-400">Active (10-Stage Canary)</span>
          </div>
        </div>
      </div>
    </div>
  );
};
