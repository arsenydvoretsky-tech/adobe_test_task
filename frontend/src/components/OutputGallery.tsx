import React from 'react';
import {
  CheckCircle,
  Image as ImageIcon,
  Loader2,
} from 'lucide-react';
import type { ProductResult } from '../types';
import { ProductCard } from './ProductCard';

interface OutputGalleryProps {
  results: ProductResult[];
  loading: boolean;
  hasResults?: boolean;
}

export function OutputGallery({ results, loading, hasResults }: OutputGalleryProps) {
  return (
    <div
      className={`relative w-full bg-white p-6 rounded-2xl shadow-sm border border-slate-200 ${
        hasResults ? 'min-h-[600px]' : 'min-h-[320px]'
      }`}
    >
      <h2 className="text-xl font-semibold text-slate-900 mb-6 flex items-center space-x-2">
        <CheckCircle className="w-5 h-5 text-emerald-500" />
        <span>Generated Outputs</span>
      </h2>

      {results.length === 0 && !loading && (
        <div className="flex flex-col items-center justify-center text-slate-400 space-y-4 py-20">
          <ImageIcon className="w-16 h-16 opacity-20" />
          <p>Run the pipeline to see generated creatives here.</p>
        </div>
      )}

      {loading && (
        <div className="absolute inset-0 flex flex-col items-center justify-center text-slate-500 space-y-4 bg-white/95 rounded-2xl z-10">
          <Loader2 className="w-12 h-12 animate-spin text-indigo-500" />
          <p className="animate-pulse font-medium">Generating images via HuggingFace…</p>
          <p className="text-sm text-slate-400">This may take 30–60 seconds</p>
        </div>
      )}

      <div className={`space-y-12 ${loading ? 'invisible' : ''}`}>
        {results.map((result) => (
          <React.Fragment key={result.product}>
            <ProductCard
              productName={result.product}
              images={result.images}
              compliance={result.compliance}
            />
          </React.Fragment>
        ))}
      </div>
    </div>
  );
}
