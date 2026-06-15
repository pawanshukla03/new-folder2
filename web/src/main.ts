import { imageFileToCanvas } from "./imageLoad";
import { recognizeCanvas, terminateOcr } from "./ocr";
import { pdfToCanvases } from "./pdfRender";
import { markDuplicates, parsePage, type ParsedReceipt } from "./receiptParser";

type ReceiptRow = ParsedReceipt & { isDuplicate: boolean; previewDataUrl?: string };

const app = document.querySelector<HTMLDivElement>("#app")!;

app.innerHTML = `
  <header class="hero">
    <h1>Receipt Scanner <span class="tag">Web</span></h1>
    <p class="sub">Runs in your browser: Tesseract.js OCR + the same-style field parser. First OCR load downloads the language model (~few MB).</p>
  </header>

  <section class="panel">
    <label class="btn secondary">
      Upload PDF
      <input type="file" id="pdf" accept="application/pdf" hidden />
    </label>
    <label class="btn secondary">
      Select images (JPG / PNG)
      <input type="file" id="imgs" accept="image/jpeg,image/png,image/webp" multiple hidden />
    </label>
    <button type="button" class="btn" id="clear">Clear</button>
  </section>

  <p id="status" class="status" role="status"></p>
  <div id="results" class="results"></div>
`;

const elPdf = app.querySelector<HTMLInputElement>("#pdf")!;
const elImgs = app.querySelector<HTMLInputElement>("#imgs")!;
const elStatus = app.querySelector<HTMLParagraphElement>("#status")!;
const elResults = app.querySelector<HTMLDivElement>("#results")!;
const elClear = app.querySelector<HTMLButtonElement>("#clear")!;

let rows: ReceiptRow[] = [];

function setStatus(msg: string) {
  elStatus.textContent = msg;
}

function canvasToDataUrl(c: HTMLCanvasElement, max = 320): string {
  const m = Math.max(c.width, c.height);
  const scale = m > max ? max / m : 1;
  const w = Math.round(c.width * scale);
  const h = Math.round(c.height * scale);
  const o = document.createElement("canvas");
  o.width = w;
  o.height = h;
  o.getContext("2d")!.drawImage(c, 0, 0, w, h);
  return o.toDataURL("image/jpeg", 0.72);
}

function render() {
  if (!rows.length) {
    elResults.innerHTML = "<p class=\"empty\">No receipts yet. Upload a PDF or images.</p>";
    return;
  }
  elResults.innerHTML = rows
    .map(
      (r, i) => `
    <article class="card" data-i="${i}">
      <div class="thumb">${r.previewDataUrl ? `<img src="${r.previewDataUrl}" alt="" />` : ""}</div>
      <div class="fields">
        <div class="meta">
          <span>Page ${r.pageIndex + 1} · segment ${r.segmentIndex + 1}</span>
          <span class="conf">${Math.round(r.confidence * 100)}% confidence</span>
          ${r.isDuplicate ? `<span class="dup">Possible duplicate</span>` : ""}
        </div>
        <label>Transaction ID<input data-f="transactionId" data-i="${i}" value="${escapeAttr(r.transactionId ?? "")}" /></label>
        <label>Amount<input data-f="amount" data-i="${i}" value="${escapeAttr(r.amount ?? "")}" /></label>
        <label>Date<input data-f="date" data-i="${i}" value="${escapeAttr(r.date ?? "")}" /></label>
        <pre class="snippet">${escapeHtml(r.rawTextSnippet)}</pre>
      </div>
    </article>`,
    )
    .join("");

  elResults.querySelectorAll("input[data-f]").forEach((inp) => {
    inp.addEventListener("input", () => {
      const i = Number((inp as HTMLInputElement).dataset.i);
      const f = (inp as HTMLInputElement).dataset.f as keyof ParsedReceipt;
      const v = (inp as HTMLInputElement).value.trim();
      const cur = { ...rows[i]! };
      if (f === "transactionId") cur.transactionId = v || null;
      if (f === "amount") cur.amount = v || null;
      if (f === "date") cur.date = v || null;
      rows[i] = cur;
    });
  });
}

function escapeAttr(s: string) {
  return s.replace(/&/g, "&amp;").replace(/"/g, "&quot;").replace(/</g, "&lt;");
}
function escapeHtml(s: string) {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;");
}

function csvEscape(s: string) {
  return `"${s.replace(/"/g, '""')}"`;
}

function downloadCsv() {
  const header = "transaction_id,amount,date,confidence,is_duplicate,page,segment,snippet";
  const lines = rows.map((r) =>
    [
      csvEscape(r.transactionId ?? ""),
      csvEscape(r.amount ?? ""),
      csvEscape(r.date ?? ""),
      r.confidence,
      r.isDuplicate,
      r.pageIndex + 1,
      r.segmentIndex + 1,
      csvEscape(r.rawTextSnippet.slice(0, 200)),
    ].join(","),
  );
  const blob = new Blob([[header, ...lines].join("\n")], { type: "text/csv;charset=utf-8" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `receipts_${new Date().toISOString().slice(0, 19).replace(/[:T]/g, "_")}.csv`;
  a.click();
  URL.revokeObjectURL(a.href);
}

async function runPipeline(canvases: HTMLCanvasElement[], label: string) {
  setStatus(`${label}: running OCR (this can take a while)…`);
  const collected: ReceiptRow[] = [];
  let p = 0;
  for (const canvas of canvases) {
    p += 1;
    setStatus(`OCR page ${p} / ${canvases.length}…`);
    const text = await recognizeCanvas(canvas);
    const previewDataUrl = canvasToDataUrl(canvas);
    const parsed = parsePage(p - 1, text);
    if (!parsed.length) {
      collected.push({
        pageIndex: p - 1,
        segmentIndex: 0,
        transactionId: null,
        amount: null,
        date: null,
        rawTextSnippet: text.trim() ? text.slice(0, 400) : "No readable text.",
        confidence: 0,
        isDuplicate: false,
        previewDataUrl,
      });
    } else {
      for (const pr of parsed) {
        collected.push({ ...pr, isDuplicate: false, previewDataUrl });
      }
    }
  }
  const marked = markDuplicates(collected);
  rows = marked;
  render();
  setStatus(`Done. ${rows.length} receipt row(s).`);
}

elPdf.addEventListener("change", async () => {
  const f = elPdf.files?.[0];
  elPdf.value = "";
  if (!f) return;
  try {
    setStatus("Rendering PDF pages…");
    const canvases = await pdfToCanvases(f);
    await runPipeline(canvases, f.name);
  } catch (e) {
    console.error(e);
    setStatus("PDF error: " + (e instanceof Error ? e.message : String(e)));
  }
});

elImgs.addEventListener("change", async () => {
  const files = elImgs.files ? Array.from(elImgs.files) : [];
  elImgs.value = "";
  if (!files.length) return;
  try {
    const canvases: HTMLCanvasElement[] = [];
    for (const file of files) {
      setStatus(`Loading ${file.name}…`);
      canvases.push(await imageFileToCanvas(file));
    }
    await runPipeline(canvases, "Images");
  } catch (e) {
    console.error(e);
    setStatus("Image error: " + (e instanceof Error ? e.message : String(e)));
  }
});

elClear.addEventListener("click", () => {
  rows = [];
  render();
  setStatus("Cleared.");
  void terminateOcr();
});

// Toolbar for CSV
const toolbar = document.createElement("div");
toolbar.className = "toolbar";
toolbar.innerHTML = `<button type="button" class="btn" id="csv">Download CSV</button>`;
app.querySelector("header")!.after(toolbar);
toolbar.querySelector("#csv")!.addEventListener("click", () => {
  if (!rows.length) {
    setStatus("Nothing to export.");
    return;
  }
  downloadCsv();
});

render();
setStatus("Ready. Choose a PDF or images.");

window.addEventListener("beforeunload", () => {
  void terminateOcr();
});
