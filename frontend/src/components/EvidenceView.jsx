import React, { useState } from 'react';
import { AlertTriangle, CheckCircle2, ShieldAlert, FileText, ChevronDown, ChevronUp } from 'lucide-react';

const SEVERITY_BADGES = {
  CRITICAL: 'bg-red-500/20 text-red-300 border-red-500/40',
  HIGH: 'bg-orange-500/20 text-orange-300 border-orange-500/40',
  MEDIUM: 'bg-amber-500/20 text-amber-300 border-amber-500/40',
  LOW: 'bg-slate-500/20 text-slate-300 border-slate-500/40',
};

function HighlightedText({ text, flags }) {
  if (!text) return null;
  const snippets = (flags || [])
    .map((f) => f.evidence)
    .filter((ev) => ev && ev.length > 4 && text.includes(ev));

  if (snippets.length === 0) {
    return <pre className="whitespace-pre-wrap font-sans text-base text-slate-300 leading-relaxed">{text}</pre>;
  }

  let parts = [text];
  snippets.forEach((snippet) => {
    const next = [];
    parts.forEach((part) => {
      if (typeof part !== 'string') {
        next.push(part);
        return;
      }
      const idx = part.indexOf(snippet);
      if (idx === -1) {
        next.push(part);
      } else {
        if (idx > 0) next.push(part.slice(0, idx));
        next.push(
          <mark
            key={`${snippet}-${idx}-${next.length}`}
            className="bg-red-500/25 text-red-200 border-b-2 border-red-400 px-1 rounded"
          >
            {snippet}
          </mark>
        );
        if (idx + snippet.length < part.length) {
          next.push(part.slice(idx + snippet.length));
        }
      }
    });
    parts = next;
  });

  return <div className="whitespace-pre-wrap font-sans text-base text-slate-300 leading-relaxed">{parts}</div>;
}

export default function EvidenceView({ result }) {
  const [showDoc, setShowDoc] = useState(true);
  const [expandedRule, setExpandedRule] = useState(null);
  const flags = result.flags || [];
  const advice = result.breakdown?.advice || [];

  return (
    <div className="space-y-5">
      <div className="flex items-center gap-2.5">
        <ShieldAlert className="w-6 h-6 text-brand-indigo" />
        <h3 className="text-xl font-semibold text-white">Side-by-Side Evidence Explorer</h3>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="glass-card rounded-2xl p-6 flex flex-col">
          <button
            type="button"
            onClick={() => setShowDoc((prev) => !prev)}
            className="flex items-center justify-between border-b border-slate-700/60 pb-3.5 mb-4 w-full text-left"
          >
            <div className="flex items-center gap-2.5 text-base font-semibold text-slate-200">
              <FileText className="w-5 h-5 text-brand-teal" />
              <span>Extracted Offer Text (Highlighted Evidence)</span>
            </div>
            <div className="flex items-center gap-2 text-xs text-slate-400">
              <span className="truncate max-w-[200px]">{result.filename}</span>
              {showDoc ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
            </div>
          </button>
          {showDoc && (
            <div className="overflow-y-auto pr-2 max-h-[500px]">
              <HighlightedText text={result.text} flags={flags} />
            </div>
          )}
        </div>

        <div className="space-y-5">
          <div className="glass-card rounded-2xl p-6">
            <h4 className="text-sm font-semibold text-slate-200 uppercase tracking-wider mb-4">
              Detected Red Flags & Rules ({flags.length})
            </h4>

            {flags.length === 0 ? (
              <div className="flex items-center gap-3 p-4 rounded-xl bg-teal-500/10 border border-teal-500/25 text-teal-200 text-base">
                <CheckCircle2 className="w-5 h-5 shrink-0" />
                <span>No deterministic red-flag rules were triggered.</span>
              </div>
            ) : (
              <div className="space-y-3 max-h-[340px] overflow-y-auto pr-1">
                {flags.map((flag) => {
                  const isOpen = expandedRule === flag.id || flags.length <= 2;
                  return (
                    <div
                      key={flag.id}
                      className="p-4 rounded-xl bg-navy-900/80 border border-slate-700/60 space-y-2.5"
                    >
                      <button
                        type="button"
                        onClick={() => setExpandedRule(isOpen ? null : flag.id)}
                        className="w-full flex items-center justify-between gap-2 text-left"
                      >
                        <span className="text-base font-semibold text-white">
                          {flag.id}: {flag.title}
                        </span>
                        <span
                          className={`px-2.5 py-0.5 text-xs font-semibold rounded-full border shrink-0 ${
                            SEVERITY_BADGES[flag.severity] || SEVERITY_BADGES.MEDIUM
                          }`}
                        >
                          {flag.severity}
                        </span>
                      </button>
                      {isOpen && (
                        <div className="space-y-2 pt-1">
                          <p className="text-xs sm:text-sm text-red-300 bg-red-500/10 border border-red-500/20 rounded px-3 py-1.5 font-mono break-words">
                            Evidence: "{flag.evidence}"
                          </p>
                          <p className="text-sm text-slate-300 leading-relaxed">{flag.reason}</p>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          <div className="glass-card rounded-2xl p-6">
            <h4 className="text-sm font-semibold text-slate-200 uppercase tracking-wider mb-3">
              Actionable Recommendations
            </h4>
            <p className="text-sm text-amber-300/90 mb-3 flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 shrink-0" />
              <span>Do not share sensitive IDs or transfer money until all warnings are verified.</span>
            </p>
            <ul className="space-y-2.5">
              {advice.map((item, i) => (
                <li key={i} className="text-base text-slate-200 flex items-start gap-2.5">
                  <span className="text-brand-teal mt-0.5">•</span>
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
      </div>
    </div>
  );
}
