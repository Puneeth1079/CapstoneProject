import React, { useEffect, useState } from 'react';
import { devopsService } from '../services/devopsService';
import { PipelineRun } from '../types';
import { GitBranch, CheckCircle2, Clock, Container, ExternalLink, ShieldCheck, Check, AlertCircle } from 'lucide-react';

export const Pipelines: React.FC = () => {
  const [pipelines, setPipelines] = useState<PipelineRun[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchPipelines();
    const interval = setInterval(fetchPipelines, 5000);
    return () => clearInterval(interval);
  }, []);

  const fetchPipelines = () => {
    devopsService.getPipelines()
      .then(data => {
        setPipelines(data);
        setLoading(false);
      })
      .catch(err => {
        console.error(err);
        setLoading(false);
      });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-100 flex items-center gap-2">
            <GitBranch className="w-7 h-7 text-blue-400" />
            <span>GitHub Actions CI/CD Pipelines</span>
          </h1>
          <p className="text-slate-400 text-sm">Automated build, test, multi-stage container build, GHCR publishing, and GitOps manifest reconciliation</p>
        </div>
        <a
          href="https://github.com/Puneeth1079/CapstoneProject/actions"
          target="_blank"
          rel="noopener noreferrer"
          className="flex items-center space-x-2 bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-semibold px-4 py-2 rounded-xl border border-slate-700 transition"
        >
          <span>GitHub Actions Dashboard</span>
          <ExternalLink className="w-3.5 h-3.5" />
        </a>
      </div>

      <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-sm">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm text-slate-300">
            <thead className="bg-slate-950/80 text-[11px] font-semibold text-slate-400 uppercase tracking-wider border-b border-slate-800">
              <tr>
                <th className="px-5 py-3.5">Execution / ID</th>
                <th className="px-5 py-3.5">Commit SHA</th>
                <th className="px-5 py-3.5">Trigger</th>
                <th className="px-5 py-3.5">Build & Test</th>
                <th className="px-5 py-3.5">Container (GHCR)</th>
                <th className="px-5 py-3.5">GitOps Update</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5">Duration</th>
                <th className="px-5 py-3.5">Logs</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800 font-mono text-xs">
              {pipelines.map(pipe => (
                <tr key={pipe.id} className="hover:bg-slate-800/40 transition">
                  <td className="px-5 py-4">
                    <p className="font-sans font-bold text-slate-200 text-sm">{pipe.workflowName}</p>
                    <span className="text-[10px] text-slate-500">Run #{pipe.id}</span>
                  </td>
                  <td className="px-5 py-4 font-bold text-blue-400">
                    {pipe.commitSha}
                  </td>
                  <td className="px-5 py-4 font-sans text-xs">
                    <span className="px-2 py-0.5 rounded bg-slate-800 border border-slate-700 text-slate-300">
                      {pipe.trigger || 'push'}
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    <span className="flex items-center gap-1.5 text-emerald-400">
                      <CheckCircle2 className="w-4 h-4 shrink-0" />
                      <span>{pipe.testStatus || 'PASSED'}</span>
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    <span className="flex items-center gap-1.5 text-cyan-400">
                      <Container className="w-4 h-4 shrink-0" />
                      <span className="truncate max-w-[140px]">{pipe.imageTag}</span>
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    <span className="flex items-center gap-1.5 text-emerald-400 font-sans text-xs">
                      <Check className="w-3.5 h-3.5" />
                      <span>{pipe.gitopsUpdateStatus || 'SYNCD'}</span>
                    </span>
                  </td>
                  <td className="px-5 py-4 font-sans">
                    <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                      {pipe.conclusion.toUpperCase()}
                    </span>
                  </td>
                  <td className="px-5 py-4 text-slate-400">{pipe.durationSeconds}s</td>
                  <td className="px-5 py-4">
                    <a
                      href={pipe.htmlUrl || `https://github.com/Puneeth1079/CapstoneProject/actions`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="text-blue-400 hover:text-blue-300 font-sans text-xs flex items-center gap-1"
                    >
                      <span>Logs</span>
                      <ExternalLink className="w-3 h-3" />
                    </a>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
