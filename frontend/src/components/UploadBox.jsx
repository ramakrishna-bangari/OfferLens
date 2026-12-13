import React, { useState } from 'react';
import { UploadCloud, FileText } from 'lucide-react';

export default function UploadBox({ onAnalyze, onError }) {
  const [mode, setMode] = useState('pdf');
  const [file, setFile] = useState(null);
  const [dragActive, setDragActive] = useState(false);
  const [offerText, setOfferText] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    if (mode === 'pdf' && !file) {
      onError('Please select or drop a PDF offer letter, or switch to Paste Text.');
      return;
    }
    if (mode === 'text' && !offerText.trim()) {
      onError('Please paste the offer letter text.');
      return;
    }
    onAnalyze({
      file: mode === 'pdf' ? file : null,
      offerText: mode === 'text' ? offerText : null,
    });
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setDragActive(false);
    const dropped = e.dataTransfer?.files?.[0];
    if (dropped) {
      setFile(dropped);
      setMode('pdf');
      onError('');
    }
  };

  return (
    <div className="space-y-8 w-full">
      <div className="text-center max-w-4xl mx-auto space-y-3 pt-2">
        <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-white">
          Before you accept.{' '}
          <span className="bg-gradient-to-r from-brand-indigo to-brand-teal bg-clip-text text-transparent">
            Verify your offer.
          </span>
        </h1>
        <p className="text-slate-400 text-sm sm:text-lg">
          Upload your job or internship offer letter PDF. OfferLens automatically extracts the company
          email, website, links, and suspicious clauses to calculate a risk report.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="glass-card rounded-2xl p-4 sm:p-8 lg:p-10 space-y-5 sm:space-y-6 w-full">
        <div className="flex flex-wrap items-center gap-2 sm:gap-3 border-b border-slate-800 pb-4">
          <button
            type="button"
            onClick={() => setMode('pdf')}
            className={`flex-1 sm:flex-none justify-center px-4 sm:px-5 py-2.5 rounded-xl text-sm font-medium transition flex items-center gap-2 ${
              mode === 'pdf'
                ? 'bg-brand-indigo text-white'
                : 'text-slate-400 hover:text-white hover:bg-slate-800/60'
            }`}
          >
            <UploadCloud className="w-4 h-4" />
            Upload Offer PDF
          </button>
          <button
            type="button"
            onClick={() => setMode('text')}
            className={`flex-1 sm:flex-none justify-center px-4 sm:px-5 py-2.5 rounded-xl text-sm font-medium transition flex items-center gap-2 ${
              mode === 'text'
                ? 'bg-brand-indigo text-white'
                : 'text-slate-400 hover:text-white hover:bg-slate-800/60'
            }`}
          >
            <FileText className="w-4 h-4" />
            Paste Offer Text
          </button>
        </div>

        {mode === 'pdf' ? (
          <div
            onDragOver={(e) => {
              e.preventDefault();
              setDragActive(true);
            }}
            onDragLeave={() => setDragActive(false)}
            onDrop={handleDrop}
            className={`border-2 border-dashed rounded-2xl p-7 sm:p-12 lg:p-16 text-center transition ${
              dragActive
                ? 'border-brand-teal bg-teal-500/10'
                : 'border-slate-700 hover:border-brand-indigo/60 bg-navy-900/50'
            }`}
          >
            <UploadCloud className="w-14 h-14 mx-auto text-brand-indigo mb-4" />
            {file ? (
              <div className="space-y-1.5">
                <p className="text-base font-semibold text-teal-300">{file.name}</p>
                <p className="text-sm text-slate-400">
                  {(file.size / 1024).toFixed(1)} KB • Ready to verify
                </p>
              </div>
            ) : (
              <div className="space-y-1.5">
                <p className="text-base sm:text-lg font-medium text-slate-200">
                  Drag & drop your offer letter PDF here
                </p>
                <p className="text-sm text-slate-400">
                  Maximum file size 5 MB • Company email & links are detected automatically
                </p>
              </div>
            )}
            <label className="mt-6 inline-block px-6 py-2.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-sm font-semibold text-white cursor-pointer transition">
              Browse PDF File
              <input
                type="file"
                accept=".pdf,application/pdf"
                className="hidden"
                onChange={(e) => {
                  if (e.target.files?.[0]) {
                    setFile(e.target.files[0]);
                    onError('');
                  }
                }}
              />
            </label>
          </div>
        ) : (
          <div>
            <textarea
              rows={10}
              value={offerText}
              onChange={(e) => setOfferText(e.target.value)}
              placeholder="Paste the full job or internship offer letter text here..."
              className="w-full rounded-xl bg-navy-900/80 border border-slate-700 focus:border-brand-indigo focus:outline-none p-5 text-base text-slate-200 placeholder-slate-500"
            />
          </div>
        )}

        <div className="flex justify-end pt-2">
          <button
            type="submit"
            className="w-full sm:w-auto px-8 py-3.5 rounded-xl bg-gradient-to-r from-brand-indigo to-indigo-500 hover:from-indigo-500 hover:to-brand-indigo text-white font-semibold text-base shadow-lg shadow-indigo-500/25 transition"
          >
            Verify Offer Now
          </button>
        </div>
      </form>
    </div>
  );
}
