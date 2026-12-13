import React, { useEffect, useState } from 'react';
import { ShieldCheck, History as HistoryIcon, AlertCircle, CheckCircle2, Loader2 } from 'lucide-react';
import { analyzeOffer, deleteScan, getScan, listScans } from './services/api';
import UploadBox from './components/UploadBox';
import ResultView from './components/ResultView';
import History from './components/History';

const STAGES = [
  'Extracting document text, emails, and links...',
  'Running text classification...',
  'Checking red-flag rules...',
  'Verifying company domain and links...',
  'Generating risk report...',
];

export default function App() {
  const [view, setView] = useState('upload');
  const [error, setError] = useState('');
  const [stageIndex, setStageIndex] = useState(0);
  const [result, setResult] = useState(null);
  const [scans, setScans] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(false);

  useEffect(() => {
    if (view !== 'analyzing') return;
    setStageIndex(0);
    const timer = setInterval(() => {
      setStageIndex((prev) => (prev < STAGES.length - 1 ? prev + 1 : prev));
    }, 450);
    return () => clearInterval(timer);
  }, [view]);

  const openHistory = async () => {
    setError('');
    setView('history');
    setHistoryLoading(true);
    try {
      const data = await listScans();
      setScans(Array.isArray(data) ? data : []);
    } catch (e) {
      setError(e.message || 'Could not load scan history.');
      setScans([]);
    } finally {
      setHistoryLoading(false);
    }
  };

  const runAnalysis = async (payload) => {
    setError('');
    setView('analyzing');
    try {
      const data = await analyzeOffer(payload);
      setResult(data);
      setView('results');
    } catch (e) {
      setError(e.message || 'Verification failed. Please check that the backend is running.');
      setView('upload');
    }
  };

  const handleViewScan = async (id) => {
    if (!id) return;
    setError('');
    try {
      const data = await getScan(id);
      setResult(data);
      setView('results');
    } catch (e) {
      setError(e.message || 'Failed to load scan report.');
    }
  };

  const handleDeleteScan = async (id) => {
    if (!id) return;
    setError('');
    try {
      await deleteScan(id);
      setScans((prev) => prev.filter((scan) => scan.scanId !== id));
    } catch (e) {
      setError(e.message || 'Failed to delete scan.');
    }
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#0B1020] text-slate-100">
      <header className="border-b border-slate-800/80 bg-[#0B1020]/95 backdrop-blur sticky top-0 z-30 w-full">
        <div className="w-[95%] mx-auto h-16 sm:h-20 flex items-center justify-between gap-2">
          <button
            onClick={() => {
              setError('');
              setView('upload');
            }}
            className="flex items-center gap-2.5 sm:gap-3 text-left min-w-0"
          >
            <div className="w-9 h-9 sm:w-11 sm:h-11 rounded-xl bg-gradient-to-br from-brand-indigo to-brand-teal flex items-center justify-center shadow-lg shadow-indigo-500/20 shrink-0">
              <ShieldCheck className="w-5 h-5 sm:w-6 sm:h-6 text-white" />
            </div>
            <div className="truncate">
              <span className="font-bold text-lg sm:text-xl tracking-tight text-white">OfferLens</span>
              <span className="hidden md:inline-block ml-3 text-sm text-slate-400">
                Verify Before You Trust
              </span>
            </div>
          </button>

          <div className="flex items-center gap-2 sm:gap-3 shrink-0">
            <button
              onClick={() => {
                setError('');
                setView('upload');
              }}
              className={`px-3 py-2 sm:px-5 sm:py-2.5 rounded-xl text-sm sm:text-base font-medium transition ${
                view === 'upload' || view === 'results'
                  ? 'bg-brand-indigo text-white'
                  : 'text-slate-300 hover:bg-slate-800'
              }`}
            >
              Verify Offer
            </button>
            <button
              onClick={openHistory}
              className={`inline-flex items-center gap-1.5 sm:gap-2 px-3 py-2 sm:px-5 sm:py-2.5 rounded-xl text-sm sm:text-base font-medium transition ${
                view === 'history'
                  ? 'bg-brand-indigo text-white'
                  : 'text-slate-300 hover:bg-slate-800'
              }`}
            >
              <HistoryIcon className="w-4 h-4" />
              <span>History</span>
            </button>
          </div>
        </div>
      </header>

      <main className="flex-1 w-[95%] mx-auto py-6 sm:py-10">
        {error && (
          <div className="mb-6 p-4 rounded-xl bg-red-500/15 border border-red-500/40 text-red-200 flex items-center gap-3 text-sm sm:text-base">
            <AlertCircle className="w-5 h-5 shrink-0 text-red-400" />
            <span>{error}</span>
          </div>
        )}

        {view === 'upload' && <UploadBox onAnalyze={runAnalysis} onError={setError} />}

        {view === 'analyzing' && (
          <div className="max-w-2xl mx-auto py-12 sm:py-16">
            <div className="glass-card rounded-2xl p-6 sm:p-10 space-y-6 text-center">
              <Loader2 className="w-12 h-12 sm:w-14 sm:h-14 text-brand-indigo animate-spin mx-auto" />
              <div className="space-y-1.5">
                <h2 className="text-xl sm:text-2xl font-bold text-white">Analyzing Offer Letter...</h2>
                <p className="text-sm text-slate-400">Running verification checks</p>
              </div>
              <div className="space-y-3 text-left">
                {STAGES.map((stage, idx) => {
                  const done = idx < stageIndex;
                  const active = idx === stageIndex;
                  return (
                    <div
                      key={idx}
                      className={`flex items-center gap-3 p-3.5 rounded-xl border text-xs sm:text-sm transition ${
                        done
                          ? 'bg-teal-500/10 border-teal-500/30 text-teal-200'
                          : active
                          ? 'bg-brand-indigo/15 border-brand-indigo/40 text-white'
                          : 'bg-navy-900/40 border-slate-800 text-slate-400'
                      }`}
                    >
                      {done ? (
                        <CheckCircle2 className="w-5 h-5 text-teal-400 shrink-0" />
                      ) : active ? (
                        <Loader2 className="w-5 h-5 text-brand-indigo animate-spin shrink-0" />
                      ) : (
                        <span className="w-5 h-5 rounded-full border border-slate-700 shrink-0" />
                      )}
                      <span>{stage}</span>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        )}

        {view === 'results' && result && (
          <ResultView result={result} onBack={() => setView('upload')} />
        )}

        {view === 'history' && (
          <History
            scans={scans}
            loading={historyLoading}
            onView={handleViewScan}
            onDelete={handleDeleteScan}
            onRefresh={openHistory}
          />
        )}
      </main>

      <footer className="border-t border-slate-800/80 py-5 text-center text-xs sm:text-sm text-slate-400">
        OfferLens • Job & Internship Offer Verification
      </footer>
    </div>
  );
}
