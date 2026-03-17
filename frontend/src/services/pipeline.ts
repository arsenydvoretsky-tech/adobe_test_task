import type { PipelineResponse, ExistingOutputsResponse } from '../types';

export async function fetchExistingOutputs(): Promise<ExistingOutputsResponse> {
  const response = await fetch('/api/existing-outputs');
  if (!response.ok) return { existing: {} };
  return response.json();
}

export async function runPipeline(
  briefJson: string,
  assetMap: Record<string, File>,
  modelId?: string,
  regenerateIds?: string[],
  logo?: File | null,
): Promise<PipelineResponse> {
  const formData = new FormData();
  formData.append('brief', briefJson);
  if (modelId) formData.append('model', modelId);

  for (const [productId, file] of Object.entries(assetMap)) {
    formData.append(`asset_${productId}`, file);
  }

  if (regenerateIds && regenerateIds.length > 0) {
    formData.append('regenerate', JSON.stringify(regenerateIds));
  }

  if (logo) {
    formData.append('logo', logo);
  }

  const response = await fetch('/api/pipeline', {
    method: 'POST',
    body: formData,
  });

  const data = await response.json();

  if (!response.ok) {
    throw new Error(data.error || 'Pipeline request failed');
  }

  return data as PipelineResponse;
}
