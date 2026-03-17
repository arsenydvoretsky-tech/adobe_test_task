import React, { useCallback, useMemo, useRef, useState } from 'react';
import { Copy, RotateCcw, Braces, CheckCircle2, AlertCircle } from 'lucide-react';
import { DEFAULT_BRIEF } from '../types';

interface BriefEditorProps {
  value: string;
  onChange: (value: string) => void;
}

function validateJson(text: string): { valid: boolean; error?: string } {
  if (!text.trim()) return { valid: false, error: 'Brief is empty' };
  try {
    JSON.parse(text);
    return { valid: true };
  } catch (e) {
    const err = e instanceof Error ? e : new Error(String(e));
    return { valid: false, error: err.message };
  }
}

function formatJson(text: string): string {
  try {
    const parsed = JSON.parse(text);
    return JSON.stringify(parsed, null, 2);
  } catch {
    return text;
  }
}

export function BriefEditor({ value, onChange }: BriefEditorProps) {
  const [copied, setCopied] = useState(false);
  const textareaRef = useRef<HTMLTextAreaElement>(null);
  const lineNumbersRef = useRef<HTMLDivElement>(null);
  const validation = useMemo(() => validateJson(value), [value]);

  const handleScroll = useCallback(() => {
    const ta = textareaRef.current;
    const ln = lineNumbersRef.current;
    if (ta && ln) ln.scrollTop = ta.scrollTop;
  }, []);

  const handleFormat = useCallback(() => {
    if (validation.valid) {
      onChange(formatJson(value));
    }
  }, [value, validation.valid, onChange]);

  const handleCopy = useCallback(async () => {
    try {
      await navigator.clipboard.writeText(value);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {}
  }, [value]);

  const handleReset = useCallback(() => {
    onChange(JSON.stringify(DEFAULT_BRIEF, null, 2));
  }, [onChange]);

  const handleKeyDown = useCallback((e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Tab') {
      e.preventDefault();
      const ta = e.currentTarget;
      const start = ta.selectionStart;
      const end = ta.selectionEnd;
      const before = value.slice(0, start);
      const after = value.slice(end);
      const indent = '  ';
      onChange(before + indent + after);
      requestAnimationFrame(() => {
        ta.selectionStart = ta.selectionEnd = start + indent.length;
      });
    }
  }, [value, onChange]);

  const lineCount = value.split('\n').length;

  return (
    <div className="space-y-2">
      <div className="flex items-center justify-between gap-3 flex-wrap">
        <label className="block text-sm font-medium text-slate-700">
          Campaign Brief (JSON)
        </label>
        <div className="flex items-center gap-2 flex-wrap">
          <span
            className={`inline-flex items-center gap-1.5 text-xs font-medium px-2 py-1 rounded-md ${
              validation.valid
                ? 'text-emerald-700 bg-emerald-50'
                : 'text-amber-700 bg-amber-50'
            }`}
          >
            {validation.valid ? (
              <>
                <CheckCircle2 className="w-3.5 h-3.5" />
                Valid JSON
              </>
            ) : (
              <>
                <AlertCircle className="w-3.5 h-3.5" />
                Invalid
              </>
            )}
          </span>
          <button
            type="button"
            onClick={handleFormat}
            disabled={!validation.valid}
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-slate-900 px-2 py-1.5 rounded-md hover:bg-slate-100 transition-colors disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:bg-transparent"
            title="Format JSON"
          >
            <Braces className="w-3.5 h-3.5" />
            Format
          </button>
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-slate-900 px-2 py-1.5 rounded-md hover:bg-slate-100 transition-colors"
            title="Copy to clipboard"
          >
            <Copy className="w-3.5 h-3.5" />
            {copied ? 'Copied!' : 'Copy'}
          </button>
          <button
            type="button"
            onClick={handleReset}
            className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-slate-900 px-2 py-1.5 rounded-md hover:bg-slate-100 transition-colors"
            title="Reset to example"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Reset
          </button>
        </div>
      </div>

      <div className="relative rounded-xl border border-slate-200 bg-slate-50 overflow-hidden focus-within:ring-2 focus-within:ring-indigo-500 focus-within:border-indigo-500">
        <div className="flex min-h-[240px] max-h-[400px]">
          <div
            ref={lineNumbersRef}
            className="flex-shrink-0 py-3 pl-3 pr-2 text-right select-none text-slate-400 text-sm font-mono leading-[1.5] overflow-y-auto overflow-x-hidden [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
            style={{ minWidth: '2.5rem' }}
            aria-hidden
          >
            {Array.from({ length: Math.max(1, lineCount) }, (_, i) => (
              <div key={i}>{i + 1}</div>
            ))}
          </div>
          <textarea
            ref={textareaRef}
            value={value}
            onChange={(e) => onChange(e.target.value)}
            onKeyDown={handleKeyDown}
            onScroll={handleScroll}
            spellCheck={false}
            className="flex-1 min-w-0 py-3 pr-3 pl-2 text-sm font-mono text-slate-800 bg-transparent border-0 outline-none resize-y leading-[1.5] placeholder:text-slate-400"
            style={{ tabSize: 2 }}
            placeholder='{"campaignName": "...", "products": [...], ...}'
            required
          />
        </div>
      </div>

      {!validation.valid && validation.error && (
        <p className="text-xs text-amber-600 flex items-center gap-1.5">
          <AlertCircle className="w-3.5 h-3.5 flex-shrink-0" />
          {validation.error}
        </p>
      )}
    </div>
  );
}
