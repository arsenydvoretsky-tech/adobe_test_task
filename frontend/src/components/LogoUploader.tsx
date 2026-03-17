import React, { useMemo } from 'react';
import { Upload, X, ShieldCheck } from 'lucide-react';

interface LogoUploaderProps {
  logo: File | null;
  onLogoChange: (file: File | null) => void;
}

export function LogoUploader({ logo, onLogoChange }: LogoUploaderProps) {
  const preview = useMemo(() => (logo ? URL.createObjectURL(logo) : null), [logo]);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] ?? null;
    onLogoChange(file);
    e.target.value = '';
  };

  return (
    <div className="space-y-2">
      <label className="block text-sm font-medium text-slate-700">
        Company Logo
      </label>
      <p className="text-xs text-slate-400">
        Upload a logo to overlay on all generated creatives.
      </p>

      {logo ? (
        <div className="flex items-center gap-3 p-3 rounded-xl border border-emerald-200 bg-emerald-50">
          <div className="w-10 h-10 rounded-lg bg-white border border-slate-200 flex items-center justify-center overflow-hidden flex-shrink-0">
            {preview && <img src={preview} alt="Logo" className="w-full h-full object-contain" />}
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-emerald-700 flex items-center gap-1.5">
              <ShieldCheck className="w-3.5 h-3.5" />
              Logo uploaded
            </p>
            <p className="text-xs text-emerald-600 truncate">{logo.name}</p>
          </div>
          <button
            type="button"
            onClick={() => onLogoChange(null)}
            className="p-1.5 rounded-lg text-emerald-400 hover:text-red-500 hover:bg-red-50 transition-colors"
            title="Remove logo"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      ) : (
        <label className="flex items-center gap-3 p-3 rounded-xl border-2 border-dashed border-slate-300 hover:border-indigo-400 hover:bg-slate-50 transition-colors cursor-pointer">
          <div className="w-10 h-10 rounded-lg bg-slate-100 flex items-center justify-center flex-shrink-0">
            <Upload className="w-5 h-5 text-slate-400" />
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-slate-600">Upload company logo</p>
            <p className="text-xs text-slate-400">PNG or SVG recommended</p>
          </div>
          <input
            type="file"
            accept="image/*"
            onChange={handleChange}
            className="hidden"
          />
        </label>
      )}
    </div>
  );
}
