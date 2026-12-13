import React from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';

const VERDICT_COLORS = {
  LOW_RISK: { stroke: '#14B8A6', badge: 'bg-teal-500/15 text-teal-300 border-teal-500/30' },
  MODERATE_RISK: { stroke: '#F59E0B', badge: 'bg-amber-500/15 text-amber-300 border-amber-500/30' },
  HIGH_RISK: { stroke: '#F97316', badge: 'bg-orange-500/15 text-orange-300 border-orange-500/30' },
  VERY_HIGH_RISK: { stroke: '#EF4444', badge: 'bg-red-500/15 text-red-300 border-red-500/30' },
};

const SUMMARY_TEXT = {
  LOW_RISK: 'No major scam patterns were detected. Still confirm the offer through official company channels.',
  MODERATE_RISK: 'Some reviewable clauses or unverified contact details were found. Verify before proceeding.',
  HIGH_RISK: 'Multiple risk indicators were detected. Do not share sensitive IDs or pay any fees without verification.',
  VERY_HIGH_RISK: 'Strong scam indicators detected (such as upfront payment requests). Exercise extreme caution.',
};

export default function RiskGauge({ score, verdict, verdictLabel, breakdown }) {
  const style = VERDICT_COLORS[verdict] || VERDICT_COLORS.MODERATE_RISK;
  const radius = 66;
  const circumference = 2 * Math.PI * radius;
  const offset = circumference - (Math.min(100, Math.max(0, score)) / 100) * circumference;

  const chartData = breakdown
    ? [
        { name: 'Rules (35)', value: breakdown.ruleRisk, max: 35, fill: '#EF4444' },
        { name: 'ML (25)', value: breakdown.mlRisk, max: 25, fill: '#6366F1' },
        { name: 'Domain (25)', value: breakdown.domainRisk, max: 25, fill: '#F59E0B' },
        { name: 'Links (15)', value: breakdown.linkRisk, max: 15, fill: '#14B8A6' },
      ]
    : [];

  return (
    <div className="glass-card rounded-2xl p-5 sm:p-8 flex flex-col lg:flex-row items-center gap-6 sm:gap-8">
      <div className="relative flex items-center justify-center shrink-0">
        <svg className="w-36 h-36 sm:w-44 sm:h-44 -rotate-90" viewBox="0 0 160 160">
          <circle
            cx="80"
            cy="80"
            r={radius}
            fill="transparent"
            stroke="rgba(148,163,184,0.15)"
            strokeWidth="13"
          />
          <circle
            cx="80"
            cy="80"
            r={radius}
            fill="transparent"
            stroke={style.stroke}
            strokeWidth="13"
            strokeDasharray={circumference}
            strokeDashoffset={offset}
            strokeLinecap="round"
            className="transition-all duration-700"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className="text-4xl font-bold text-white">{score}</span>
          <span className="text-xs text-slate-400 uppercase tracking-wider mt-0.5">/ 100 Heuristic</span>
        </div>
      </div>

      <div className="flex-1 w-full space-y-4">
        <div className="flex flex-wrap items-center gap-3">
          <span className={`px-4 py-1.5 rounded-full text-sm font-semibold border ${style.badge}`}>
            {verdictLabel}
          </span>
          <span className="text-sm text-slate-400">
            Heuristic risk score (0–100), not a probability of fraud
          </span>
        </div>

        <p className="text-base text-slate-200 leading-relaxed">
          {SUMMARY_TEXT[verdict] || SUMMARY_TEXT.MODERATE_RISK}
        </p>

        <div className="h-40 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData} layout="vertical" margin={{ top: 0, right: 12, left: 0, bottom: 0 }}>
              <XAxis type="number" domain={[0, 35]} hide />
              <YAxis type="category" dataKey="name" width={86} tick={{ fill: '#CBD5E1', fontSize: 12 }} />
              <Tooltip
                contentStyle={{ backgroundColor: '#0B1020', borderColor: '#334155', borderRadius: 8, color: '#F8FAFC' }}
                formatter={(val, _, item) => [`${val} / ${item.payload.max} pts`, 'Risk Contribution']}
              />
              <Bar dataKey="value" radius={[0, 6, 6, 0]} barSize={16}>
                {chartData.map((entry, idx) => (
                  <Cell key={idx} fill={entry.fill} />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
}
