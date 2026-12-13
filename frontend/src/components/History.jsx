import React from 'react';
import { Trash2, Eye, Clock, ShieldCheck, RefreshCw } from 'lucide-react';

const VERDICT_PILL = {
  LOW_RISK: 'bg-teal-500/15 text-teal-300 border-teal-500/30',
  MODERATE_RISK: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  HIGH_RISK: 'bg-orange-500/15 text-orange-300 border-orange-500/30',
  VERY_HIGH_RISK: 'bg-red-500/15 text-red-300 border-red-500/30',
};

function formatDate(value) {
  if (!value) return 'N/A';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? 'N/A' : date.toLocaleString();
}

export default function History({ scans = [], onView, onDelete, loading = false, onRefresh }) {
  const safeScans = Array.isArray(scans) ? scans : [];

  return (
    <div className="glass-card rounded-2xl p-4 sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
        <div className="flex items-center gap-2">
          <Clock className="w-5 h-5 text-brand-indigo" />
          <h2 className="text-lg sm:text-xl font-bold text-white">Verification History</h2>
        </div>

        <div className="flex items-center gap-3">
          <span className="text-xs text-slate-400">{safeScans.length} saved scan(s)</span>
          {onRefresh && (
            <button
              type="button"
              onClick={onRefresh}
              disabled={loading}
              className="inline-flex items-center gap-2 px-3 py-2 rounded-lg bg-slate-800 hover:bg-slate-700 disabled:opacity-50 text-slate-200 text-xs transition"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
              Refresh
            </button>
          )}
        </div>
      </div>

      {loading ? (
        <div className="py-12 text-center text-slate-400 text-sm">
          <RefreshCw className="w-7 h-7 mx-auto mb-3 animate-spin text-brand-indigo" />
          Loading scan history...
        </div>
      ) : safeScans.length === 0 ? (
        <div className="py-12 text-center text-slate-400 space-y-3">
          <ShieldCheck className="w-10 h-10 mx-auto text-slate-600" />
          <p className="text-base font-medium text-slate-300">No scans found</p>
          <p className="text-sm">Upload an offer PDF or paste offer text to create your first scan.</p>
        </div>
      ) : (
        <>
          <div className="space-y-3 md:hidden">
            {safeScans.map((scan) => {
              const scanId = scan.scanId;
              const verdict = scan.verdict || 'UNKNOWN';
              return (
                <div
                  key={scanId}
                  className="p-4 rounded-xl bg-navy-900/70 border border-slate-700/60 space-y-3"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <p className="font-semibold text-white truncate">{scan.company || 'Unspecified'}</p>
                      <p className="text-xs text-slate-400 truncate">{scan.filename || 'Text submission'}</p>
                    </div>
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-xs font-semibold border shrink-0 ${
                        VERDICT_PILL[verdict] || 'bg-slate-500/15 text-slate-300 border-slate-500/30'
                      }`}
                    >
                      {verdict.replaceAll('_', ' ')}
                    </span>
                  </div>

                  <div className="flex items-center justify-between text-xs text-slate-400">
                    <span className="font-bold text-sm text-white">
                      {Number.isFinite(Number(scan.score)) ? `${scan.score} / 100` : 'N/A'}
                    </span>
                    <span>{formatDate(scan.createdAt)}</span>
                  </div>

                  <div className="flex items-center gap-2 pt-1">
                    <button
                      type="button"
                      onClick={() => onView?.(scanId)}
                      disabled={!scanId}
                      className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg bg-brand-indigo/20 hover:bg-brand-indigo/30 disabled:opacity-40 text-indigo-300 text-xs font-medium transition"
                    >
                      <Eye className="w-3.5 h-3.5" />
                      View
                    </button>
                    <button
                      type="button"
                      onClick={() => onDelete?.(scanId)}
                      disabled={!scanId}
                      className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-lg bg-red-500/15 hover:bg-red-500/25 disabled:opacity-40 text-red-300 text-xs font-medium transition"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                      Delete
                    </button>
                  </div>
                </div>
              );
            })}
          </div>

          <div className="hidden md:block overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-700/70 text-xs uppercase text-slate-400">
                  <th className="py-3 px-3">Scan ID</th>
                  <th className="py-3 px-3">Company</th>
                  <th className="py-3 px-3">Document</th>
                  <th className="py-3 px-3">Risk Score</th>
                  <th className="py-3 px-3">Verdict</th>
                  <th className="py-3 px-3">Date</th>
                  <th className="py-3 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70 text-sm">
                {safeScans.map((scan) => {
                  const scanId = scan.scanId;
                  const verdict = scan.verdict || 'UNKNOWN';
                  return (
                    <tr key={scanId} className="hover:bg-slate-800/30 transition-colors">
                      <td className="py-3 px-3 font-mono text-xs text-slate-300">{scanId || 'N/A'}</td>
                      <td className="py-3 px-3 font-medium text-white">{scan.company || 'Unspecified'}</td>
                      <td className="py-3 px-3 text-slate-400 max-w-[180px] truncate">
                        {scan.filename || 'Text submission'}
                      </td>
                      <td className="py-3 px-3 font-bold text-white">
                        {Number.isFinite(Number(scan.score)) ? `${scan.score} / 100` : 'N/A'}
                      </td>
                      <td className="py-3 px-3">
                        <span
                          className={`px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                            VERDICT_PILL[verdict] || 'bg-slate-500/15 text-slate-300 border-slate-500/30'
                          }`}
                        >
                          {verdict.replaceAll('_', ' ')}
                        </span>
                      </td>
                      <td className="py-3 px-3 text-xs text-slate-400 whitespace-nowrap">
                        {formatDate(scan.createdAt)}
                      </td>
                      <td className="py-3 px-3 text-right whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => onView?.(scanId)}
                          disabled={!scanId}
                          className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-brand-indigo/20 hover:bg-brand-indigo/30 disabled:opacity-40 text-indigo-300 text-xs font-medium transition mr-2"
                        >
                          <Eye className="w-3.5 h-3.5" />
                          View
                        </button>
                        <button
                          type="button"
                          onClick={() => onDelete?.(scanId)}
                          disabled={!scanId}
                          className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-red-500/15 hover:bg-red-500/25 disabled:opacity-40 text-red-300 text-xs font-medium transition"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                          Delete
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </>
      )}
    </div>
  );
}
