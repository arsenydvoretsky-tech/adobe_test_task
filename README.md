# Creative Automation Pipeline

A proof-of-concept application that automates creative asset generation for social ad campaigns using AI image generation via the Hugging Face Inference API.

## Features

- **Campaign Brief Parsing** — accepts a JSON brief with products, target region, audience, campaign message, brand colors, and prohibited words.
- **AI Image Generation** — generates product creatives via Hugging Face text-to-image models (FLUX.1, Stable Diffusion XL, etc.).
- **Asset Reuse** — upload existing product assets; they are resized and reused across all aspect ratios instead of generating new ones.
- **Multi-Format Output** — produces creatives in three aspect ratios: 1:1 (1024x1024), 9:16 (576x1024), and 16:9 (1024x576).
- **Text Overlay** — overlays the campaign message onto every generated creative.
- **Logo Overlay** — optionally places an uploaded logo in the top-right corner of each creative.
- **Brand Compliance Check** — samples pixel colors to measure how well the generated image matches declared brand colors; reports per-color coverage percentage.
- **Legal Content Checks** — comprehensive pre-generation legal screening that flags prohibited words (user-defined and built-in), profanity, misleading claims (e.g., "100% effective", "miracle"), unsubstantiated superlatives (e.g., "#1", "best"), health/finance regulatory terms, embedded contact information (emails, phone numbers, URLs), and excessive capitalization. Errors block generation; warnings are surfaced in the UI alongside results.
- **Organized Output** — saves files to `outputs/`, organized by product name and aspect ratio.

## Tech Stack

| Layer       | Technology                                |
| ----------- | ----------------------------------------- |
| Frontend    | React 19, TypeScript, Vite 6, Tailwind CSS 4 |
| Backend     | Java 21, Spring Boot 3                    |
| AI          | Hugging Face Inference API                |
| Image Proc  | Java2D (resize, text overlay, logo overlay) |
| Containerization | Docker, Docker Compose, nginx        |

## How to Run

### Option 1 — Docker (recommended)

**Prerequisites:** Docker + Docker Compose.

1. Create a `.env` file in the repo root (next to `docker-compose.yml`):

```bash
cp .env.example .env
```

2. Open `.env` and set your Hugging Face token (required, free):

```
HF_TOKEN=hf_your_token_here
```

Get a token at https://huggingface.co/settings/tokens

3. Start the application:

```bash
docker compose up --build
```

4. Open in browser:

| Service  | URL                        |
| -------- | -------------------------- |
| Frontend | http://localhost:5173      |
| Backend  | http://localhost:8080      |

To stop: 
```bash
docker compose down
```

### Option 2 — Local development (no Docker)

**Prerequisites:** Node.js v20+, Java 21+, Gradle wrapper (included).

1. **Create `.env`** in the project root (if not done already):

```bash
cp .env.example .env
```

Open `.env` and set your `HF_TOKEN`.

2. **Backend** — in one terminal:

```bash
cd backend
./gradlew bootRun
```

The backend starts on http://localhost:8080 by default (configured via `PORT` env var or `application.properties`).

3. **Frontend** — in another terminal:

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server starts on http://localhost:5173 and proxies `/api` and `/outputs` requests to the backend at http://localhost:8080.

### Environment Variables

| Variable   | Required | Default                                    | Description                          |
| ---------- | -------- | ------------------------------------------ | ------------------------------------ |
| `HF_TOKEN` | Yes      | —                                          | Hugging Face API token               |
| `HF_MODEL` | No       | `stabilityai/stable-diffusion-xl-base-1.0` | Hugging Face model ID for generation |
| `PORT`     | No       | `8080`                                     | Backend server port                  |
| `OUTPUT_DIR`| No      | `outputs`                                  | Directory for generated images       |

## Example Input and Output

### Input (Campaign Brief JSON)

Paste or edit this JSON in the UI's brief editor, then click **Generate Creatives**:

```json
{
  "campaignName": "Summer Refresh",
  "products": [
    { "id": "prod_1", "name": "Citrus Splash Energy Drink", "assetName": "citrus_splash.png" },
    { "id": "prod_2", "name": "Berry Blast Energy Drink", "assetName": "berry_blast.png" }
  ],
  "targetRegion": "North America",
  "targetAudience": "Gen Z and Millennials",
  "campaignMessage": "Refresh your summer with explosive flavor!",
  "brandColors": ["#FF5733", "#33FF57"],
  "prohibitedWords": ["guaranteed", "cure", "miracle"]
}
```

Optionally upload a **logo** (PNG) and/or **existing product assets** via the UI before generating.

### Output

For each product, the pipeline generates three images (one per aspect ratio) and saves them to `outputs/`:

```
outputs/citrus_splash_energy_drink/1x1.png    (1024x1024)
outputs/citrus_splash_energy_drink/9x16.png   (576x1024)
outputs/citrus_splash_energy_drink/16x9.png   (1024x576)
outputs/berry_blast_energy_drink/1x1.png      (1024x1024)
outputs/berry_blast_energy_drink/9x16.png     (576x1024)
outputs/berry_blast_energy_drink/16x9.png     (1024x576)
```

The API response (also displayed in the UI gallery) looks like:

```json
{
  "success": true,
  "results": [
    {
      "product": "Citrus Splash Energy Drink",
      "images": [
        { "ratio": "1:1",  "url": "/outputs/citrus_splash_energy_drink/1x1.png?t=..." },
        { "ratio": "9:16", "url": "/outputs/citrus_splash_energy_drink/9x16.png?t=..." },
        { "ratio": "16:9", "url": "/outputs/citrus_splash_energy_drink/16x9.png?t=..." }
      ],
      "compliance": {
        "logoPresent": true,
        "colorCoverage": { "#FF5733": 2.1, "#33FF57": 0.8 },
        "colorsPassed": false,
        "legalCheck": {
          "passed": true,
          "issues": []
        }
      }
    }
  ]
}
```

## Key Design Decisions

1. **Hugging Face Inference API** — chosen for free-tier text-to-image generation via a simple HTTP POST; no GPU or local model hosting required.
2. **Server-side generation** — all AI calls and image processing happen on the backend so that the HF_TOKEN stays secure and is never exposed to the browser.
3. **Java2D for image processing** — resizing (bicubic cover-crop), text overlay (semi-transparent bar), and logo overlay are done with Java2D to avoid additional native dependencies.
4. **Prompt construction** — the backend builds a structured prompt from the product name, audience, region, and brand colors, appending a random UUID suffix to get visual variation across ratios.
5. **Multi-stage Docker builds** — the backend image uses a JDK stage to compile (`bootJar`) then copies the fat JAR into a slim JRE image; the frontend builds with Node then copies static assets into an nginx image. This keeps final images small.
6. **nginx reverse proxy in frontend container** — serves the SPA and proxies `/api` + `/outputs` to the backend container, so the browser only talks to one origin.
7. **Brand compliance via pixel sampling** — every 4th pixel is sampled and compared to each declared brand color using Euclidean RGB distance (threshold = 80). Coverage percentage is reported per color; any color above 3% is considered "passed".
8. **Legal content checks with severity levels** — `LegalComplianceService` runs seven categories of checks (prohibited words, profanity, misleading claims, unsubstantiated superlatives, regulatory terms, contact info, excessive caps). Issues are classified as errors (block generation) or warnings (allow generation, report in response). This avoids wasting API calls on clearly non-compliant content while still surfacing softer issues for human review.
9. **Model configured via environment only** — the image model is set via `HF_MODEL` on the backend; the UI does not expose a model selector, keeping configuration centralized.

## Assumptions and Limitations

- **Hugging Face free tier** — generation speed and availability depend on the HF Inference API free tier. Models may be cold-started (extra latency on first call) or rate-limited under heavy use.
- **No persistent database** — all state is file-based (`outputs/` directory). There is no user/session management; the tool is designed for single-user PoC usage.
- **Sequential product processing** — products are processed one at a time. For a brief with many products and three ratios each, total generation time scales linearly.
- **Fixed output dimensions** — the three aspect ratios (1:1 at 1024x1024, 9:16 at 576x1024, 16:9 at 1024x576) are hardcoded. Custom sizes require code changes.
- **Text overlay is basic** — uses a single hardcoded font (SansSerif Bold 32px) with a semi-transparent black bar. Long messages may be clipped rather than wrapped.
- **Brand color matching is approximate** — Euclidean RGB distance is a rough heuristic; perceptually uniform color spaces (e.g., CIELAB) would be more accurate but add complexity.
- **Legal checks use static word/phrase lists** — the built-in prohibited terms, profanity, and regulatory phrases are hardcoded. A production system would use a configurable database or external content-moderation API.
- **No authentication** — the application has no login or access control. It is intended for local/internal use.
- **Logo placement is fixed** — the logo is always placed in the top-right corner at 12% of image width. Position/size are not configurable via the UI.
- **`.env` file required** — the backend will fail at runtime if `HF_TOKEN` is not provided (either via environment variable or `.env` file).
