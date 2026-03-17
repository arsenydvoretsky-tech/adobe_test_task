import React from 'react';
import { Image as ImageIcon, Loader2, AlertCircle, Scale } from 'lucide-react';
import { usePipeline } from './hooks/usePipeline';
import { BriefEditor } from './components/BriefEditor';
import { AssetUploader } from './components/AssetUploader';
import { LogoUploader } from './components/LogoUploader';
import { OutputGallery } from './components/OutputGallery';

export default function App() {
  const {
    briefText,
    assetMap,
    regenerateSet,
    logo,
    loading,
    error,
    results,
    legalCheck,
    setBriefText,
    setAsset,
    toggleRegenerate,
    setLogo,
    execute,
  } = usePipeline();

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    execute();
  };

  const hasResults = results.length > 0;

  return (
    <div className="min-h-screen bg-slate-50 p-6 lg:p-8 font-sans">
      <div className="w-full max-w-[1600px] mx-auto space-y-8">
        <header className="text-center space-y-2">
          <h1 className="text-4xl font-bold text-slate-900 tracking-tight">
            Creative Automation Pipeline
          </h1>
          <p className="text-slate-500 text-lg">
            Generate localized social ad campaigns at scale
          </p>
        </header>

        <div className="grid grid-cols-1 lg:grid-cols-[minmax(400px,560px)_1fr] gap-8">
          <div className="min-w-0 space-y-6">
            <form
              onSubmit={handleSubmit}
              className="bg-white p-6 rounded-2xl shadow-sm border border-slate-200 space-y-6"
            >
              <BriefEditor value={briefText} onChange={setBriefText} />
              <LogoUploader logo={logo} onLogoChange={setLogo} />
              <AssetUploader
                briefText={briefText}
                assetMap={assetMap}
                regenerateSet={regenerateSet}
                onAssetChange={setAsset}
                onRegenerateToggle={toggleRegenerate}
              />

              <button
                type="submit"
                disabled={loading}
                className="w-full bg-indigo-600 hover:bg-indigo-700 text-white font-medium py-3 px-4 rounded-xl transition-colors flex items-center justify-center space-x-2 disabled:opacity-70 disabled:cursor-not-allowed"
              >
                {loading ? (
                  <>
                    <Loader2 className="w-5 h-5 animate-spin" />
                    <span>Processing Pipeline…</span>
                  </>
                ) : (
                  <>
                    <ImageIcon className="w-5 h-5" />
                    <span>Generate Creatives</span>
                  </>
                )}
              </button>

              {error && (
                <div className="p-4 bg-red-50 text-red-700 rounded-xl flex items-start space-x-3 border border-red-100">
                  <AlertCircle className="w-5 h-5 flex-shrink-0 mt-0.5" />
                  <p className="text-sm">{error}</p>
                </div>
              )}

              {legalCheck && legalCheck.issues.length > 0 && (
                <div className="p-4 bg-amber-50 rounded-xl border border-amber-200 space-y-2">
                  <div className="flex items-center gap-2">
                    <Scale className="w-4 h-4 text-amber-600" />
                    <p className="text-sm font-semibold text-amber-800">
                      Legal Content Warnings ({legalCheck.issues.length})
                    </p>
                  </div>
                  <ul className="space-y-1">
                    {legalCheck.issues.map((issue, i) => (
                      <li key={i} className="text-xs text-amber-700 flex items-start gap-1.5">
                        <span className="mt-0.5 flex-shrink-0">
                          {issue.severity === 'error' ? (
                            <AlertCircle className="w-3 h-3 text-red-500" />
                          ) : (
                            <AlertCircle className="w-3 h-3 text-amber-500" />
                          )}
                        </span>
                        <span>{issue.description}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </form>
          </div>

          <div className="min-w-0">
            <OutputGallery results={results} loading={loading} hasResults={hasResults} />
          </div>
        </div>
      </div>
    </div>
  );
}
