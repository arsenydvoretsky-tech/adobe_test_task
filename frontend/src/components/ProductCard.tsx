import { ShieldCheck, ShieldAlert, CheckCircle2, AlertTriangle, Scale, Info } from 'lucide-react';
import type { OutputImage, ComplianceResult, LegalCheckResult, LegalIssue } from '../types';

interface ProductCardProps {
  productName: string;
  images: OutputImage[];
  compliance?: ComplianceResult;
}

const CATEGORY_LABELS: Record<string, string> = {
  prohibited_word: 'Prohibited Word',
  misleading_claim: 'Misleading Claim',
  excessive_caps: 'Excessive Caps',
  contact_info: 'Contact Info',
  profanity: 'Profanity',
  regulatory: 'Regulatory',
  unsubstantiated: 'Unsubstantiated',
};

export function ProductCard({ productName, images, compliance }: ProductCardProps) {
  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between border-b border-slate-100 pb-2 gap-4">
        <h3 className="text-lg font-medium text-slate-800">
          {productName}
        </h3>
        <div className="flex items-center gap-2 flex-wrap justify-end">
          {compliance?.legalCheck && <LegalSummaryBadge legalCheck={compliance.legalCheck} />}
          {compliance && <BrandComplianceBadge compliance={compliance} />}
        </div>
      </div>

      {images.length === 0 ? (
        <p className="text-sm text-amber-600 py-4">
          No images generated. Add HF_TOKEN to .env in project root (free at huggingface.co/settings/tokens)
        </p>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {images.map((img) => (
            <div key={img.ratio} className="space-y-2">
              <div className="aspect-square bg-slate-100 rounded-xl overflow-hidden border border-slate-200 flex items-center justify-center relative group">
                <img
                  src={img.url}
                  alt={`${productName} – ${img.ratio}`}
                  className="w-full h-full object-contain"
                  referrerPolicy="no-referrer"
                />
                <div className="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
                  <a
                    href={img.url}
                    target="_blank"
                    rel="noreferrer"
                    className="bg-white text-slate-900 px-4 py-2 rounded-lg text-sm font-medium hover:bg-slate-50"
                  >
                    View Full Size
                  </a>
                </div>
              </div>
              <p className="text-center text-sm font-medium text-slate-500 uppercase tracking-wider">
                {img.ratio}
              </p>
            </div>
          ))}
        </div>
      )}

      <div className="space-y-3">
        {compliance?.legalCheck && compliance.legalCheck.issues.length > 0 && (
          <LegalCompliancePanel legalCheck={compliance.legalCheck} />
        )}
        {compliance && <BrandComplianceDetails compliance={compliance} />}
      </div>
    </div>
  );
}

function LegalSummaryBadge({ legalCheck }: { legalCheck: LegalCheckResult }) {
  const warningCount = legalCheck.issues.filter(i => i.severity === 'warning').length;

  if (legalCheck.issues.length === 0) {
    return (
      <span className="inline-flex items-center gap-1.5 text-xs font-medium px-2.5 py-1 rounded-full bg-emerald-50 text-emerald-700">
        <Scale className="w-3.5 h-3.5" /> Legal clear
      </span>
    );
  }

  return (
    <span className="inline-flex items-center gap-1.5 text-xs font-medium px-2.5 py-1 rounded-full bg-amber-50 text-amber-700">
      <Scale className="w-3.5 h-3.5" /> {warningCount} legal warning{warningCount !== 1 ? 's' : ''}
    </span>
  );
}

function BrandComplianceBadge({ compliance }: { compliance: ComplianceResult }) {
  const allGood = compliance.logoPresent && compliance.colorsPassed;
  return (
    <span
      className={`inline-flex items-center gap-1.5 text-xs font-medium px-2.5 py-1 rounded-full ${
        allGood
          ? 'bg-emerald-50 text-emerald-700'
          : 'bg-amber-50 text-amber-700'
      }`}
    >
      {allGood ? (
        <><ShieldCheck className="w-3.5 h-3.5" /> Brand compliant</>
      ) : (
        <><ShieldAlert className="w-3.5 h-3.5" /> Review needed</>
      )}
    </span>
  );
}

function LegalCompliancePanel({ legalCheck }: { legalCheck: LegalCheckResult }) {
  const warnings = legalCheck.issues.filter(i => i.severity === 'warning');
  const errors = legalCheck.issues.filter(i => i.severity === 'error');

  const grouped = new Map<string, LegalIssue[]>();
  for (const issue of legalCheck.issues) {
    const list = grouped.get(issue.category) || [];
    list.push(issue);
    grouped.set(issue.category, list);
  }

  return (
    <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-3">
      <div className="flex items-center justify-between">
        <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider flex items-center gap-1.5">
          <Scale className="w-3.5 h-3.5" />
          Legal Compliance
        </p>
        <div className="flex items-center gap-2">
          {errors.length > 0 && (
            <span className="text-xs font-medium text-red-700 bg-red-50 border border-red-200 px-2 py-0.5 rounded-md">
              {errors.length} error{errors.length !== 1 ? 's' : ''}
            </span>
          )}
          {warnings.length > 0 && (
            <span className="text-xs font-medium text-amber-700 bg-amber-50 border border-amber-200 px-2 py-0.5 rounded-md">
              {warnings.length} warning{warnings.length !== 1 ? 's' : ''}
            </span>
          )}
        </div>
      </div>

      <div className="space-y-2">
        {Array.from(grouped.entries()).map(([category, issues]) => (
          <div key={category} className="space-y-1">
            <p className="text-xs font-medium text-slate-600">
              {CATEGORY_LABELS[category] || category}
            </p>
            {issues.map((issue, idx) => (
              <LegalIssueItem key={`${category}-${idx}`} issue={issue} />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}

function LegalIssueItem({ issue }: { issue: LegalIssue; key?: string }) {
  const isError = issue.severity === 'error';

  return (
    <div
      className={`flex items-start gap-2 text-xs rounded-lg px-3 py-2 border ${
        isError
          ? 'bg-red-50 border-red-200 text-red-800'
          : 'bg-amber-50 border-amber-200 text-amber-800'
      }`}
    >
      {isError ? (
        <AlertTriangle className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
      ) : (
        <Info className="w-3.5 h-3.5 flex-shrink-0 mt-0.5" />
      )}
      <div className="flex-1 min-w-0">
        <p>{issue.description}</p>
        <p className="text-[10px] mt-0.5 opacity-70">
          Matched: <code className="bg-black/5 px-1 py-0.5 rounded">{issue.matchedText}</code>
        </p>
      </div>
    </div>
  );
}

function BrandComplianceDetails({ compliance }: { compliance: ComplianceResult }) {
  const colorEntries = Object.entries(compliance.colorCoverage);

  return (
    <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-3">
      <p className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
        Brand Compliance
      </p>

      <div className="flex items-center gap-2">
        {compliance.logoPresent ? (
          <span className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-700 bg-emerald-50 border border-emerald-200 px-2 py-1 rounded-lg">
            <CheckCircle2 className="w-3 h-3" /> Logo present
          </span>
        ) : (
          <span className="inline-flex items-center gap-1.5 text-xs font-medium text-amber-700 bg-amber-50 border border-amber-200 px-2 py-1 rounded-lg">
            <AlertTriangle className="w-3 h-3" /> No logo
          </span>
        )}
      </div>

      {colorEntries.length > 0 && (
        <div className="space-y-1.5">
          <p className="text-xs text-slate-500">Color coverage:</p>
          <div className="flex flex-wrap gap-2">
            {colorEntries.map(([hex, pct]) => (
              <div
                key={hex}
                className="flex items-center gap-1.5 text-xs font-medium text-slate-700 bg-white border border-slate-200 px-2 py-1 rounded-lg"
              >
                <span
                  className="w-3 h-3 rounded-full border border-slate-300 flex-shrink-0"
                  style={{ backgroundColor: hex }}
                />
                <span>{hex}</span>
                <span className={pct >= 3 ? 'text-emerald-600' : 'text-amber-600'}>
                  {pct}%
                </span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
