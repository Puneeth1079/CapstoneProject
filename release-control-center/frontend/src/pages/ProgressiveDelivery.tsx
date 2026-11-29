import React, { useEffect, useState } from 'react';
import { devopsService } from '../services/devopsService';
import { Rollout } from '../types';
import { Layers, Play, Pause, AlertOctagon, RotateCcw, CheckCircle2, XCircle, Clock, ShieldCheck, Activity, Target } from 'lucide-react';

export const ProgressiveDelivery: React.FC = () => {
  const [rollout, setRollout] = useState<Rollout | null>(null);
  const [loading, setLoading] = useState(true);
  const [actionMessage, setActionMessage] = useState<string | null>(null);
  const [countdown, setCountdown] = useState<number>(15);

  const fetchRollout = () => {
    devopsService.getRollout('cloudcart-backend')
      .then(data => {
        setRollout(data);
        setLoading(false);
      })
      .catch(console.error);
  };

  useEffect(() => {
    fetchRollout();
    const interval = setInterval(fetchRollout, 3000);
    return () => clearInterval(interval);
  }, []);

  useEffect(() => {
    const timer = setInterval(() => {
      setCountdown(prev => (prev > 1 ? prev - 1 : 15));
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  const handleAction = async (action: 'promote' | 'pause' | 'resume' | 'abort' | 'retry') => {
    if (!rollout) return;
    setActionMessage(`Executing ${action.toUpperCase()} operation on Argo Rollout...`);
    try {
      let updated: Rollout;
      if (action === 'promote') updated = await devopsService.promoteRollout(rollout.applicationName);
      else if (action === 'pause') updated = await devopsService.pauseRollout(rollout.applicationName);
      else if (action === 'resume') updated = await devopsService.resumeRollout(rollout.applicationName);
      else if (action === 'abort') updated = await devopsService.abortRollout(rollout.applicationName);
      else updated = await devopsService.retryRollout(rollout.applicationName);

      setRollout(updated);
      setActionMessage(`Operation ${action.toUpperCase()} completed successfully.`);
      setCountdown(15);
    } catch (err: any) {
      setActionMessage(`Operation failed: ${err.message}`);
    }
  };

  if (loading || !rollout) {
    return <div className="p-8 text-slate-400">Loading Argo Rollout Canary State...</div>;
  }

  // Authoritative ten stages: 10% -> 20% -> ... -> 100%
  const steps = rollout.canarySteps || [10, 20, 30, 40, 50, 60, 70, 80, 90, 100];
  const currentWeight = rollout.currentWeight;
  const stableWeight = rollout.stableWeight ?? Math.max(0, 100 - currentWeight);
  const canaryWeight = rollout.canaryWeight ?? currentWeight;
  const isDegraded = rollout.phase === 'Degraded' || rollout.analysisStatus === 'Failed';
  const isPaused = rollout.phase === 'Paused';
  const isHealthy = rollout.phase === 'Healthy' || currentWeight === 100;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-100 flex items-center gap-2">
            <Layers className="w-7 h-7 text-blue-400" />
            <span>Progressive Delivery Control Center</span>
          </h1>
          <p className="text-slate-400 text-sm">Argo Rollouts 10-Stage Canary progression and live Prometheus metric gating</p>
        </div>

        {/* Live Operator Action Controls with State Safeguards */}
        <div className="flex flex-wrap gap-2">
          <button
            onClick={() => handleAction('promote')}
            disabled={isDegraded || isHealthy}
            title={isDegraded ? "Cannot promote degraded release. Resolve fault or retry." : "Advance to next canary stage"}
            className="flex items-center space-x-1.5 bg-blue-600 hover:bg-blue-500 disabled:bg-slate-800 disabled:text-slate-600 text-white text-xs font-semibold px-3 py-2 rounded-xl transition shadow-lg shadow-blue-600/20"
          >
            <Play className="w-3.5 h-3.5 fill-white" />
            <span>Promote (+10%)</span>
          </button>

          <button
            onClick={() => handleAction('pause')}
            disabled={isPaused || isDegraded || isHealthy}
            className="flex items-center space-x-1.5 bg-amber-600 hover:bg-amber-500 disabled:bg-slate-800 disabled:text-slate-600 text-white text-xs font-semibold px-3 py-2 rounded-xl transition"
          >
            <Pause className="w-3.5 h-3.5" />
            <span>Pause</span>
          </button>

          <button
            onClick={() => handleAction('resume')}
            disabled={!isPaused}
            className="flex items-center space-x-1.5 bg-emerald-600 hover:bg-emerald-500 disabled:bg-slate-800 disabled:text-slate-600 text-white text-xs font-semibold px-3 py-2 rounded-xl transition"
          >
            <Play className="w-3.5 h-3.5" />
            <span>Resume</span>
          </button>

          <button
            onClick={() => handleAction('abort')}
            disabled={isHealthy}
            className="flex items-center space-x-1.5 bg-red-600 hover:bg-red-500 disabled:bg-slate-800 disabled:text-slate-600 text-white text-xs font-semibold px-3 py-2 rounded-xl transition shadow-lg shadow-red-600/20"
          >
            <AlertOctagon className="w-3.5 h-3.5" />
            <span>Abort / Rollback</span>
          </button>

          <button
            onClick={() => handleAction('retry')}
            className="flex items-center space-x-1.5 bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-semibold px-3 py-2 rounded-xl border border-slate-700 transition"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            <span>Retry (Reset 10%)</span>
          </button>
        </div>
      </div>

      {actionMessage && (
        <div className="p-4 bg-slate-900 border border-blue-800 text-blue-300 text-xs font-medium rounded-xl">
          {actionMessage}
        </div>
      )}

      {/* Main Rollout Card */}
      <div className="bg-slate-900 border border-slate-800 p-6 rounded-2xl space-y-6">
        {/* Release Metadata Header */}
        <div className="grid grid-cols-2 md:grid-cols-5 gap-4 p-4 bg-slate-950 rounded-xl border border-slate-800 text-xs">
          <div>
            <span className="text-slate-500">Application</span>
            <p className="font-bold text-slate-100 text-sm mt-0.5">{rollout.applicationName}</p>
          </div>
          <div>
            <span className="text-slate-500">Namespace</span>
            <p className="font-mono text-slate-300 mt-0.5">{rollout.namespace}</p>
          </div>
          <div>
            <span className="text-slate-500">Stable Release</span>
            <p className="font-mono font-bold text-emerald-400 mt-0.5">{rollout.stableVersion}</p>
          </div>
          <div>
            <span className="text-slate-500">Candidate Release</span>
            <p className="font-mono font-bold text-cyan-400 mt-0.5">{rollout.canaryVersion || 'N/A'}</p>
          </div>
          <div>
            <span className="text-slate-500">Rollout Phase</span>
            <p className={`font-bold text-sm mt-0.5 ${
              isDegraded ? 'text-red-400' : isHealthy ? 'text-emerald-400' : 'text-blue-400'
            }`}>
              {rollout.phase} ({rollout.analysisStatus})
            </p>
          </div>
        </div>

        {/* Timed Observation Bar & Traffic Split */}
        <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 p-4 bg-slate-950 rounded-xl border border-slate-800">
          <div className="flex items-center space-x-3 text-xs">
            <Clock className="w-5 h-5 text-amber-400" />
            <div>
              <span className="font-semibold text-slate-300">Observation Profile: </span>
              <span className="text-amber-400 font-bold font-mono">DEMONSTRATION (15s per stage)</span>
            </div>
          </div>
          {!isDegraded && !isHealthy && (
            <div className="flex items-center space-x-2 text-xs font-mono text-slate-300">
              <Activity className="w-4 h-4 text-cyan-400 animate-pulse" />
              <span>Next Stage Analysis Countdown: </span>
              <span className="text-cyan-400 font-extrabold text-sm bg-cyan-950/60 px-2.5 py-0.5 rounded-lg border border-cyan-800/40">
                {countdown}s
              </span>
            </div>
          )}
        </div>

        {/* 10-Stage Canary Traffic Progression Stepper */}
        <div className="space-y-3">
          <div className="flex justify-between items-center text-xs">
            <h3 className="font-bold uppercase tracking-wider text-slate-400">10-Stage Progressive Delivery Timeline</h3>
            <span className="font-mono text-slate-400">Step {rollout.currentStep} of 10</span>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-5 lg:grid-cols-10 gap-2">
            {steps.map((weight, idx) => {
              const stepNumber = idx + 1;
              const isCurrent = currentWeight === weight && !isDegraded;
              const isPassed = (currentWeight > weight || (isHealthy && weight <= 100)) && !isDegraded;
              const isFailed = isDegraded && currentWeight === 0 && rollout.currentStep === stepNumber;

              return (
                <div
                  key={weight}
                  className={`p-3 rounded-xl border text-center transition flex flex-col justify-between ${
                    isFailed
                      ? 'bg-red-950/30 border-red-500 text-red-300 ring-2 ring-red-500/40'
                      : isCurrent
                      ? 'bg-blue-600/20 border-blue-500 text-blue-300 ring-2 ring-blue-500/50 shadow-lg shadow-blue-500/10'
                      : isPassed
                      ? 'bg-slate-950 border-emerald-800 text-emerald-400'
                      : 'bg-slate-950 border-slate-800 text-slate-500'
                  }`}
                >
                  <p className="text-[10px] font-semibold">Step {stepNumber}</p>
                  <p className="text-base font-extrabold my-1">{weight}%</p>
                  <span className="text-[9px] uppercase font-bold tracking-tight">
                    {isFailed ? 'FAILED' : isCurrent ? 'ACTIVE' : isPassed ? 'PASSED' : 'PENDING'}
                  </span>
                </div>
              );
            })}
          </div>
        </div>

        {/* Authoritative Traffic Split Visualization */}
        <div className="space-y-2 p-4 bg-slate-950 rounded-xl border border-slate-800">
          <div className="flex justify-between text-xs font-semibold text-slate-300">
            <span>Authoritative Cluster Traffic Weights</span>
            <span className="font-mono text-cyan-400">{canaryWeight}% Canary Candidate / {stableWeight}% Stable</span>
          </div>
          <div className="w-full h-3 bg-slate-800 rounded-full overflow-hidden flex">
            <div
              className="bg-emerald-500 h-full transition-all duration-500"
              style={{ width: `${stableWeight}%` }}
              title={`Stable Traffic: ${stableWeight}%`}
            />
            <div
              className="bg-cyan-400 h-full transition-all duration-500"
              style={{ width: `${canaryWeight}%` }}
              title={`Canary Traffic: ${canaryWeight}%`}
            />
          </div>
          <div className="flex justify-between text-[11px] text-slate-400 font-mono">
            <span className="flex items-center gap-1.5">
              <span className="w-2 h-2 rounded-full bg-emerald-500" />
              <span>Stable Service: cloudcart-backend-stable ({stableWeight}%)</span>
            </span>
            <span className="flex items-center gap-1.5">
              <span className="w-2 h-2 rounded-full bg-cyan-400" />
              <span>Canary Service: cloudcart-backend-canary ({canaryWeight}%)</span>
            </span>
          </div>
        </div>

        {/* Live Prometheus Metrics Analysis */}
        <div className="space-y-3 pt-2">
          <h3 className="text-xs font-bold uppercase tracking-wider text-slate-400">AnalysisTemplate Evaluation Status</h3>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {rollout.metricsAnalysis?.map((m: any, idx: number) => (
              <div key={idx} className="p-4 bg-slate-950 border border-slate-800 rounded-xl flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-slate-300">{m.name}</p>
                  <p className="text-base font-bold text-white mt-1">{m.value}</p>
                  <p className="text-[11px] text-slate-500">Threshold: {m.threshold}</p>
                </div>
                {m.status === 'PASS' ? (
                  <CheckCircle2 className="w-6 h-6 text-emerald-400" />
                ) : (
                  <XCircle className="w-6 h-6 text-red-400" />
                )}
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
