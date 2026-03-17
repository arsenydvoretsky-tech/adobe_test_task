import React, { useEffect, useMemo, useState } from 'react';
import { Upload, X, ImageIcon, RefreshCw, CheckCircle2 } from 'lucide-react';
import { fetchExistingOutputs } from '../services/pipeline';

interface ProductInfo {
  id: string;
  name: string;
  slug: string;
}

interface AssetUploaderProps {
  briefText: string;
  assetMap: Record<string, File>;
  regenerateSet: Set<string>;
  onAssetChange: (productId: string, file: File | null) => void;
  onRegenerateToggle: (productId: string) => void;
}

function sanitizeName(name: string): string {
  return name.replace(/[^a-zA-Z0-9]/g, '_').toLowerCase();
}

function parseProducts(briefText: string): ProductInfo[] {
  try {
    const brief = JSON.parse(briefText);
    if (!Array.isArray(brief.products)) return [];
    return brief.products
      .filter((p: any) => p && p.id && p.name)
      .map((p: any) => ({ id: p.id, name: p.name, slug: sanitizeName(p.name) }));
  } catch {
    return [];
  }
}

export function AssetUploader({
  briefText,
  assetMap,
  regenerateSet,
  onAssetChange,
  onRegenerateToggle,
}: AssetUploaderProps) {
  const products = useMemo(() => parseProducts(briefText), [briefText]);
  const [existingSlugs, setExistingSlugs] = useState<Record<string, string[]>>({});

  useEffect(() => {
    let cancelled = false;
    fetchExistingOutputs().then((data) => {
      if (!cancelled) setExistingSlugs(data.existing);
    });
    return () => { cancelled = true; };
  }, []);

  if (products.length === 0) {
    return (
      <div className="space-y-2">
        <label className="block text-sm font-medium text-slate-700">
          Input Assets (per product)
        </label>
        <p className="text-xs text-slate-400">
          Add products to the brief to upload assets for each one.
        </p>
      </div>
    );
  }

  return (
    <div className="space-y-3">
      <label className="block text-sm font-medium text-slate-700">
        Input Assets (per product)
      </label>
      <p className="text-xs text-slate-400">
        Upload an image for any product. If left empty, an image will be generated via AI.
      </p>

      <div className="space-y-2">
        {products.map((product) => {
          const file = assetMap[product.id] ?? null;
          const existingRatios = existingSlugs[product.slug] ?? [];
          const hasExisting = existingRatios.length > 0;
          const willRegenerate = regenerateSet.has(product.id);
          return (
            <ProductAssetSlot
              key={product.id}
              product={product}
              file={file}
              hasExisting={hasExisting}
              existingRatios={existingRatios}
              willRegenerate={willRegenerate}
              onFileChange={(f) => onAssetChange(product.id, f)}
              onRegenerateToggle={() => onRegenerateToggle(product.id)}
            />
          );
        })}
      </div>
    </div>
  );
}

function ProductAssetSlot({
  product,
  file,
  hasExisting,
  existingRatios,
  willRegenerate,
  onFileChange,
  onRegenerateToggle,
}: {
  product: ProductInfo;
  file: File | null;
  hasExisting: boolean;
  existingRatios: string[];
  willRegenerate: boolean;
  onFileChange: (file: File | null) => void;
  onRegenerateToggle: () => void;
}) {
  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selected = e.target.files?.[0] ?? null;
    onFileChange(selected);
    e.target.value = '';
  };

  const preview = useMemo(() => (file ? URL.createObjectURL(file) : null), [file]);

  return (
    <div className="p-3 rounded-xl border border-slate-200 bg-slate-50 space-y-2">
      <div className="flex items-center gap-3">
        <div className="w-10 h-10 rounded-lg bg-slate-200 flex items-center justify-center overflow-hidden flex-shrink-0">
          {preview ? (
            <img src={preview} alt="" className="w-full h-full object-cover" />
          ) : (
            <ImageIcon className="w-5 h-5 text-slate-400" />
          )}
        </div>

        <div className="flex-1 min-w-0">
          <p className="text-sm font-medium text-slate-700 truncate">{product.name}</p>
          {file ? (
            <p className="text-xs text-slate-400 truncate">{file.name}</p>
          ) : hasExisting ? (
            <p className="text-xs text-emerald-600 flex items-center gap-1">
              <CheckCircle2 className="w-3 h-3" />
              Existing outputs ({existingRatios.join(', ')})
            </p>
          ) : (
            <p className="text-xs text-slate-400">No asset — will generate via AI</p>
          )}
        </div>

        {file ? (
          <button
            type="button"
            onClick={() => onFileChange(null)}
            className="p-1.5 rounded-lg text-slate-400 hover:text-red-500 hover:bg-red-50 transition-colors"
            title="Remove asset"
          >
            <X className="w-4 h-4" />
          </button>
        ) : (
          <label className="cursor-pointer p-1.5 rounded-lg text-slate-400 hover:text-indigo-600 hover:bg-indigo-50 transition-colors" title="Upload asset">
            <Upload className="w-4 h-4" />
            <input
              type="file"
              accept="image/*"
              onChange={handleChange}
              className="hidden"
            />
          </label>
        )}
      </div>

      {hasExisting && (
        <button
          type="button"
          onClick={onRegenerateToggle}
          className={`w-full flex items-center justify-center gap-1.5 text-xs font-medium py-1.5 rounded-lg border transition-colors ${
            willRegenerate
              ? 'bg-amber-50 border-amber-200 text-amber-700 hover:bg-amber-100'
              : 'bg-emerald-50 border-emerald-200 text-emerald-700 hover:bg-emerald-100'
          }`}
        >
          {willRegenerate ? (
            <>
              <RefreshCw className="w-3 h-3" />
              Will regenerate
            </>
          ) : (
            <>
              <CheckCircle2 className="w-3 h-3" />
              Reuse existing
            </>
          )}
        </button>
      )}
    </div>
  );
}
