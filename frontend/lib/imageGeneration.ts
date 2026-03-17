const HF_API_BASE = 'https://router.huggingface.co/hf-inference/models';

export const IMAGE_MODELS = [
  { id: 'black-forest-labs/FLUX.1-schnell', name: 'FLUX.1 Schnell (fast)' },
  { id: 'black-forest-labs/FLUX.1-dev', name: 'FLUX.1 Dev (high quality)' },
  { id: 'stabilityai/stable-diffusion-xl-base-1.0', name: 'Stable Diffusion XL' },
  { id: 'ByteDance/SDXL-Lightning', name: 'SDXL Lightning (fast)' },
  { id: 'ByteDance/Hyper-SD', name: 'Hyper-SD' },
] as const;

export type ImageModelId = (typeof IMAGE_MODELS)[number]['id'];

const ASPECT_DIMENSIONS: Record<string, { width: number; height: number }> = {
  '1:1': { width: 1024, height: 1024 },
  '9:16': { width: 576, height: 1024 },
  '16:9': { width: 1024, height: 576 },
};

export function getModel(override?: string): string {
  if (override) return override;
  return process.env.HF_MODEL || 'black-forest-labs/FLUX.1-schnell';
}

function getApiKey(): string {
  const key = process.env.HF_TOKEN;
  if (!key) throw new Error('HF_TOKEN is required in .env (project root) — get one free at https://huggingface.co/settings/tokens');
  return key;
}

export async function generateImage(
  prompt: string,
  aspectRatio: string,
  modelOverride?: string,
): Promise<string> {
  const model = getModel(modelOverride);
  const apiKey = getApiKey();
  const dims = ASPECT_DIMENSIONS[aspectRatio] || ASPECT_DIMENSIONS['1:1'];

  const res = await fetch(`${HF_API_BASE}/${model}`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${apiKey}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      inputs: prompt,
      parameters: {
        width: dims.width,
        height: dims.height,
        num_inference_steps: 4,
        seed: Math.floor(Math.random() * 2_147_483_647),
      },
    }),
  });

  if (!res.ok) {
    const errBody = await res.text();
    let message = `HuggingFace API error (${res.status})`;
    try {
      const parsed = JSON.parse(errBody);
      message = parsed.error || parsed.message || message;
    } catch {
      if (errBody) message += `: ${errBody.slice(0, 200)}`;
    }
    throw new Error(message);
  }

  const contentType = res.headers.get('content-type') || '';

  if (contentType.includes('image')) {
    const arrayBuffer = await res.arrayBuffer();
    return Buffer.from(arrayBuffer).toString('base64');
  }

  const data = (await res.json()) as any;
  if (data?.image) {
    return data.image;
  }
  if (Array.isArray(data) && data[0]?.image) {
    return data[0].image;
  }

  throw new Error('HuggingFace returned unexpected response format');
}
