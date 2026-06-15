/**
 * Heuristic receipt field extraction (aligned with Android ReceiptTextParser).
 */
const segmentSplit = /\n{3,}|(?:\n\s*[-=*_]{3,}\s*\n)/g;

const txnLineRegexes: RegExp[] = [
  /(?:txn\.?\s*id|transaction\s*(?:id|#|no\.?)|trans\.?\s*id|ref(?:erence)?\.?\s*(?:no\.?|#)|authorization\s*code|auth\.?\s*code|receipt\s*#|invoice\s*#|order\s*#|confirmation\s*(?:#|code))\s*[:#\-]?\s*([A-Z0-9][A-Z0-9\-]{3,})/i,
  /(?:id|ref)\s*[:#]\s*([A-Z0-9]{6,})/i,
];

const looseTxn = /\b([A-Z]{2,}\d{6,}|\d{10,})\b/;

const amountRegexes: RegExp[] = [
  /(?:total|amount\s*due|grand\s*total|balance(?:\s*due)?|paid|payment|subtotal|charges)\s*[:]\s*(?:USD|CAD|EUR|INR)?\s*\$?\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d+(?:\.\d{1,2})?)/i,
  /(?:USD|CAD|EUR|INR)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d+(?:\.\d{1,2})?)/i,
  /\$\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d+(?:\.\d{1,2})?)/,
];

const dateRegexes: RegExp[] = [
  /\b(\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4})\b/,
  /\b(\d{4}[/.-]\d{1,2}[/.-]\d{1,2})\b/,
  /\b(\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)[a-z]*\.?\s+\d{2,4})\b/i,
];

export type ParsedReceipt = {
  pageIndex: number;
  segmentIndex: number;
  transactionId: string | null;
  amount: string | null;
  date: string | null;
  rawTextSnippet: string;
  confidence: number;
};

function extractTxn(text: string): string | null {
  for (const rx of txnLineRegexes) {
    const m = rx.exec(text);
    if (m) return m[1]!.trim();
  }
  const loose = looseTxn.exec(text);
  return loose ? loose[1]!.trim() : null;
}

function extractAmount(text: string): string | null {
  const candidates: { raw: string; n: number }[] = [];
  for (const rx of amountRegexes) {
    const r = new RegExp(rx.source, "gi");
    for (const m of text.matchAll(r)) {
      const raw = m[1]!.replace(/,/g, "");
      const n = parseFloat(raw);
      if (!Number.isNaN(n)) candidates.push({ raw, n });
    }
  }
  if (!candidates.length) return null;
  candidates.sort((a, b) => b.n - a.n);
  return candidates[0]!.raw;
}

function extractDate(text: string): string | null {
  for (const rx of dateRegexes) {
    const m = rx.exec(text);
    if (m) return m[1]!.trim();
  }
  return null;
}

function score(txn: string | null, amount: string | null, date: string | null, text: string): number {
  let s = 0;
  if (txn) s += 0.35;
  if (amount) s += 0.35;
  if (date) s += 0.3;
  const lower = text.toLowerCase();
  if (lower.includes("total") || lower.includes("amount")) s += 0.05;
  if (lower.includes("receipt") || lower.includes("invoice")) s += 0.03;
  return Math.min(1, s);
}

export function parsePage(pageIndex: number, fullText: string): ParsedReceipt[] {
  const normalized = fullText.replace(/\r\n/g, "\n").trim();
  if (!normalized.length) return [];

  const segments = normalized
    .split(segmentSplit)
    .map((s) => s.trim())
    .filter((s) => s.length >= 12);
  const chunks = segments.length <= 1 ? [normalized] : segments;

  return chunks.map((chunk, idx) => {
    const txn = extractTxn(chunk);
    const amount = extractAmount(chunk);
    const date = extractDate(chunk);
    const confidence = score(txn, amount, date, chunk);
    const lines = chunk.split("\n").slice(0, 6);
    let snippet = lines.join("\n");
    if (snippet.length > 400) snippet = snippet.slice(0, 400) + "…";
    return {
      pageIndex,
      segmentIndex: idx,
      transactionId: txn,
      amount,
      date,
      rawTextSnippet: snippet,
      confidence,
    };
  });
}

export function markDuplicates(
  receipts: ParsedReceipt[],
): (ParsedReceipt & { isDuplicate: boolean })[] {
  const seen = new Set<string>();
  return receipts.map((r) => {
    const key = [
      (r.transactionId ?? "").trim().toUpperCase(),
      (r.amount ?? "").replace(/[^0-9.]/g, "").trim(),
      (r.date ?? "").replace(/\s+/g, " ").trim().toUpperCase(),
    ].join("|");
    const dup = key.length > 0 && seen.has(key);
    if (key.length > 0) seen.add(key);
    return { ...r, isDuplicate: dup };
  });
}
