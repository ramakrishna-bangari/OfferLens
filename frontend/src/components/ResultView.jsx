import React from 'react';
import { ArrowLeft, Cpu, Globe, Link2 } from 'lucide-react';
import RiskGauge from './RiskGauge';
import EvidenceView from './EvidenceView';

const VERDICT_LABELS = {
  LOW_RISK: 'Low Risk — Appears Legitimate',
  MODERATE_RISK: 'Moderate Risk — Needs Review',
  HIGH_RISK: 'High Risk — Caution Advised',
  VERY_HIGH_RISK: 'Very High Risk — Likely Scam',
};

function StatusBadge({ label, value }) {
  const good = value === 'PASSED' || value === 'MATCH' || value === 'VERIFIED_DOMAIN' || value === 'LEGITIMATE';
  const bad = value === 'FAILED' || value === 'MISMATCH' || value === 'HIGH_RISK' || value === 'FRAUDULENT';
  const warn = value === 'SUSPICIOUS' || value === 'UNVERIFIED' || value === 'INSUFFICIENT_EVIDENCE';
  const color = good
    ? 'bg-teal-500/15 text-teal-300 border-teal-500/30'
    : bad
    ? 'bg-red-500/15 text-red-300 border-red-500/30'
    : warn
    ? 'bg-amber-500/15 text-amber-300 border-amber-500/30'
    : 'bg-slate-500/15 text-slate-300 border-slate-500/30';

  return (
    <div className="flex items-center justify-between text-sm py-2.5 border-b border-slate-800/70 last:border-0">
      <span className="text-slate-400">{label}</span>
      <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold border ${color}`}>{value}</span>
    </div>
  );
}

export default function ResultView({ result, onBack }) {
  const ml = result.ml || {};
  const fraudPct = ml.sufficientEvidence ? `${Math.round((ml.fraudProb || 0) * 100)}%` : 'N/A (Insufficient text)';

  return (
    <div className="space-y-8 w-full">
      <div className="flex items-center gap-4">
        <button
          onClick={onBack}
          className="p-2.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-200 transition"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <div>
          <div className="flex flex-wrap items-center gap-3">
            <h2 className="text-2xl sm:text-3xl font-bold text-white">Verification Report</h2>
            <span className="text-xs font-mono px-2.5 py-1 rounded bg-slate-800 text-slate-300">
              {result.scanId}
            </span>
          </div>
          <p className="text-sm text-slate-400 mt-0.5">
            {result.company} • {result.filename}
          </p>
        </div>
      </div>

      <RiskGauge
        score={result.score}
        verdict={result.verdict}
        verdictLabel={VERDICT_LABELS[result.verdict] || result.verdict}
        breakdown={result.breakdown}
      />

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="glass-card rounded-2xl p-6 space-y-4">
          <div className="flex items-center gap-2.5 text-base font-semibold text-white">
            <Cpu className="w-5 h-5 text-brand-indigo" />
            <span>ML Classifier</span>
          </div>
          <div>
            <StatusBadge label="Prediction" value={ml.label || 'INSUFFICIENT_EVIDENCE'} />
            <StatusBadge label="ML Fraud Score" value={fraudPct} />
            <StatusBadge label="Model Version" value={ml.version || 'N/A'} />
          </div>
          <p className="text-xs text-slate-400 leading-relaxed">
            Heuristic text score from TF-IDF + Logistic Regression; not a calibrated real-world probability.
          </p>
        </div>

        <div className="glass-card rounded-2xl p-6 space-y-4">
          <div className="flex items-center gap-2.5 text-base font-semibold text-white">
            <Globe className="w-5 h-5 text-brand-teal" />
            <span>Domain & Identity</span>
          </div>
          <div>
            <StatusBadge label="Target Domain" value={result.domain?.domain || 'N/A'} />
            <StatusBadge label="DNS Lookup" value={result.domain?.dnsStatus || 'SKIPPED'} />
            <StatusBadge label="HTTPS TLS" value={result.domain?.tlsStatus || 'SKIPPED'} />
            <StatusBadge label="Email Match" value={result.domain?.emailMatch || 'UNKNOWN'} />
          </div>
          <p className="text-xs text-slate-400 leading-relaxed">{result.domain?.notes}</p>
        </div>

        <div className="glass-card rounded-2xl p-6 space-y-4">
          <div className="flex items-center gap-2.5 text-base font-semibold text-white">
            <Link2 className="w-5 h-5 text-amber-400" />
            <span>Link Inspection</span>
          </div>
          {!result.links || result.links.length === 0 ? (
            <p className="text-sm text-slate-400 py-4">No URLs extracted from document.</p>
          ) : (
            <div className="space-y-2.5 max-h-48 overflow-y-auto pr-1">
              {result.links.map((lk, idx) => (
                <div key={idx} className="p-3 rounded-xl bg-navy-900/70 border border-slate-800 text-sm">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono text-xs text-slate-300 truncate">{lk.host}</span>
                    <span
                      className={`text-xs font-semibold shrink-0 ${
                        lk.status === 'VERIFIED_DOMAIN'
                          ? 'text-teal-300'
                          : lk.status === 'HIGH_RISK'
                          ? 'text-red-400'
                          : lk.status === 'SUSPICIOUS'
                          ? 'text-amber-300'
                          : 'text-slate-300'
                      }`}
                    >
                      {lk.status}
                    </span>
                  </div>
                  <p className="text-xs text-slate-400 mt-1">{lk.reason}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <EvidenceView result={result} />
    </div>
  );
}
