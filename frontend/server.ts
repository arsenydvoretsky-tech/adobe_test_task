import express from 'express';
import multer from 'multer';
import sharp from 'sharp';
import fs from 'fs/promises';
import path from 'path';
import { fileURLToPath } from 'url';
import dotenv from 'dotenv';
import { generateImage, IMAGE_MODELS } from './lib/imageGeneration.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
dotenv.config({ path: path.resolve(__dirname, '..', '.env') });

const app = express();
const PORT = Number(process.env.PORT) || 8080;
const OUTPUT_DIR = path.join(process.cwd(), 'outputs');

const upload = multer({ storage: multer.memoryStorage() });

app.use(express.json());

async function ensureDir(dirPath: string): Promise<void> {
  await fs.mkdir(dirPath, { recursive: true });
}

function sanitizeName(name: string): string {
  return name.replace(/[^a-z0-9]/gi, '_').toLowerCase();
}

const DIMENSIONS: Record<string, { width: number; height: number }> = {
  '1:1': { width: 1024, height: 1024 },
  '9:16': { width: 576, height: 1024 },
  '16:9': { width: 1024, height: 576 },
};

async function overlayText(
  imageBuffer: Buffer,
  text: string,
): Promise<Buffer> {
  const { width = 1024, height = 1024 } =
    await sharp(imageBuffer).metadata();

  const escapedText = text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');

  const svg = `
    <svg width="${width}" height="${height}">
      <rect x="0" y="${height - 100}" width="${width}" height="100"
            fill="rgba(0,0,0,0.6)" />
      <text x="50%" y="${height - 40}"
            font-family="Arial, sans-serif" font-size="32"
            font-weight="bold" fill="white"
            text-anchor="middle" alignment-baseline="middle">
        ${escapedText}
      </text>
    </svg>`;

  return sharp(imageBuffer)
    .composite([{ input: Buffer.from(svg), top: 0, left: 0 }])
    .png()
    .toBuffer();
}

app.post('/api/pipeline', upload.array('assets'), async (req, res) => {
  try {
    const brief = JSON.parse(req.body.brief);
    const files = (req.files as Express.Multer.File[]) ?? [];
    const modelOverride = req.body.model || null;
    const generatedImagesRaw = req.body.generatedImages;
    let generatedImages: Record<string, Record<string, string>> = {};
    try {
      if (generatedImagesRaw) generatedImages = JSON.parse(generatedImagesRaw);
    } catch {
      generatedImages = {};
    }

    const {
      products,
      campaignMessage,
      prohibitedWords,
      targetRegion,
      targetAudience,
    }: {
      products: { name: string; assetName: string }[];
      campaignMessage: string;
      prohibitedWords?: string[];
      targetRegion?: string;
      targetAudience?: string;
    } = brief;

    if (prohibitedWords?.length) {
      const lower = campaignMessage.toLowerCase();
      const hit = prohibitedWords.find((w: string) =>
        lower.includes(w.toLowerCase()),
      );
      if (hit) {
        return res
          .status(400)
          .json({ error: `Campaign message contains prohibited word: ${hit}` });
      }
    }

    await ensureDir(OUTPUT_DIR);

    const results = [];

    for (const product of products) {
      const slug = sanitizeName(product.name);
      const productDir = path.join(OUTPUT_DIR, slug);
      await ensureDir(productDir);

      const uploadedAsset = files.find(
        (f) => f.originalname === product.assetName,
      );
      const images = [];

      for (const [ratio, dims] of Object.entries(DIMENSIONS)) {
        let buffer: Buffer;

        if (uploadedAsset) {
          buffer = await sharp(uploadedAsset.buffer)
            .resize(dims.width, dims.height, { fit: 'cover' })
            .toBuffer();
        } else {
          let b64 = generatedImages[product.name]?.[ratio];
          if (!b64) {
            const prompt = [
              `A high quality promotional image for a product named "${product.name}".`,
              targetAudience ? `Target audience: ${targetAudience}.` : '',
              targetRegion ? `Region: ${targetRegion}.` : '',
              'Professional photography, studio lighting, clean background.',
            ]
              .filter(Boolean)
              .join(' ');
            b64 = await generateImage(prompt, ratio, modelOverride);
          }
          buffer = Buffer.from(b64, 'base64');
        }

        const final = await overlayText(buffer, campaignMessage);
        const filename = `${ratio.replace(':', 'x')}.png`;
        await fs.writeFile(path.join(productDir, filename), final);

        images.push({ ratio, url: `/outputs/${slug}/${filename}` });
      }

      results.push({ product: product.name, images });
    }

    res.json({ success: true, results });
  } catch (err: any) {
    console.error('Pipeline error:', err);
    res.status(500).json({ error: err.message || 'Internal server error' });
  }
});

app.get('/api/models', (_req, res) => {
  res.json({ models: IMAGE_MODELS });
});

app.use('/outputs', express.static(OUTPUT_DIR));

async function startServer(): Promise<void> {
  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer, loadEnv } = await import('vite');
    const tailwindcss = (await import('@tailwindcss/vite')).default;
    const react = (await import('@vitejs/plugin-react')).default;
    const env = loadEnv(process.env.NODE_ENV || 'development', path.resolve(__dirname, '..'), '');

    const vite = await createViteServer({
      configFile: false,
      plugins: [react(), tailwindcss()],
      define: {},
      resolve: {
        alias: { '@': path.resolve(process.cwd(), '.') },
      },
      server: {
        middlewareMode: true,
        hmr: process.env.DISABLE_HMR !== 'true',
      },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.join(process.cwd(), 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Server running on http://localhost:${PORT}`);
  });
}

startServer();
