export interface Product {
  id: string;
  name: string;
  assetName: string;
}

export interface CampaignBrief {
  campaignName: string;
  products: Product[];
  targetRegion: string;
  targetAudience: string;
  campaignMessage: string;
  brandColors: string[];
  prohibitedWords: string[];
}

export interface OutputImage {
  ratio: string;
  url: string;
}

export interface LegalIssue {
  severity: 'error' | 'warning';
  category: string;
  description: string;
  matchedText: string;
}

export interface LegalCheckResult {
  passed: boolean;
  issues: LegalIssue[];
}

export interface ComplianceResult {
  logoPresent: boolean;
  colorCoverage: Record<string, number>;
  colorsPassed: boolean;
  legalCheck?: LegalCheckResult;
}

export interface ProductResult {
  product: string;
  images: OutputImage[];
  compliance?: ComplianceResult;
}

export interface PipelineResponse {
  success: boolean;
  results: ProductResult[];
  error?: string;
  legalCheck?: LegalCheckResult;
}

export interface ExistingOutputsResponse {
  existing: Record<string, string[]>;
}

export type AspectRatio = '1:1' | '9:16' | '16:9';

export const ASPECT_RATIOS: AspectRatio[] = ['1:1', '9:16', '16:9'];

export const DEFAULT_BRIEF: CampaignBrief = {
  campaignName: 'Summer Refresh',
  products: [
    {
      id: 'prod_1',
      name: 'Citrus Splash Energy Drink',
      assetName: 'citrus_splash.png',
    },
    {
      id: 'prod_2',
      name: 'Berry Blast Energy Drink',
      assetName: 'berry_blast.png',
    },
  ],
  targetRegion: 'North America',
  targetAudience: 'Gen Z and Millennials',
  campaignMessage: 'Refresh your summer with explosive flavor!',
  brandColors: ['#FF5733', '#33FF57'],
  prohibitedWords: ['guaranteed', 'cure', 'miracle'],
};
