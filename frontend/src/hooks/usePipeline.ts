import { useState, useCallback } from 'react';
import type { ProductResult, LegalCheckResult } from '../types';
import { DEFAULT_BRIEF } from '../types';
import { runPipeline } from '../services/pipeline';

interface PipelineState {
  briefText: string;
  assetMap: Record<string, File>;
  regenerateSet: Set<string>;
  logo: File | null;
  loading: boolean;
  error: string | null;
  results: ProductResult[];
  legalCheck: LegalCheckResult | null;
}

export function usePipeline() {
  const [state, setState] = useState<PipelineState>({
    briefText: JSON.stringify(DEFAULT_BRIEF, null, 2),
    assetMap: {},
    regenerateSet: new Set(),
    logo: null,
    loading: false,
    error: null,
    results: [],
    legalCheck: null,
  });

  const setBriefText = useCallback((text: string) => {
    setState((prev) => ({ ...prev, briefText: text }));
  }, []);

  const setAsset = useCallback((productId: string, file: File | null) => {
    setState((prev) => {
      const next = { ...prev.assetMap };
      if (file) {
        next[productId] = file;
      } else {
        delete next[productId];
      }
      return { ...prev, assetMap: next };
    });
  }, []);

  const toggleRegenerate = useCallback((productId: string) => {
    setState((prev) => {
      const next = new Set(prev.regenerateSet);
      if (next.has(productId)) {
        next.delete(productId);
      } else {
        next.add(productId);
      }
      return { ...prev, regenerateSet: next };
    });
  }, []);

  const setLogo = useCallback((file: File | null) => {
    setState((prev) => ({ ...prev, logo: file }));
  }, []);

  const execute = useCallback(async () => {
    setState((prev) => ({ ...prev, loading: true, error: null, results: [], legalCheck: null }));

    try {
      const regenerateIds = Array.from(state.regenerateSet);
      const data = await runPipeline(state.briefText, state.assetMap, undefined, regenerateIds, state.logo);

      setState((prev) => ({
        ...prev,
        results: data.results,
        legalCheck: data.legalCheck ?? null,
        loading: false,
      }));
    } catch (err: any) {
      setState((prev) => ({
        ...prev,
        error: err.message ?? 'Unknown error',
        loading: false,
      }));
    }
  }, [state.briefText, state.assetMap, state.regenerateSet, state.logo]);

  return {
    briefText: state.briefText,
    assetMap: state.assetMap,
    regenerateSet: state.regenerateSet,
    logo: state.logo,
    loading: state.loading,
    error: state.error,
    results: state.results,
    legalCheck: state.legalCheck,
    setBriefText,
    setAsset,
    toggleRegenerate,
    setLogo,
    execute,
  };
}
