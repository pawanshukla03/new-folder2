import { createWorker, type Worker as TesseractWorker } from "tesseract.js";

let workerPromise: Promise<TesseractWorker> | null = null;

function getWorker(): Promise<TesseractWorker> {
  if (!workerPromise) {
    workerPromise = createWorker("eng", 1, {
      logger: () => {},
    });
  }
  return workerPromise;
}

/** Downscale image data on canvas; returns new canvas (caller may discard source). */
export function downscaleCanvas(
  source: HTMLCanvasElement,
  maxEdge: number,
): HTMLCanvasElement {
  const w = source.width;
  const h = source.height;
  const m = Math.max(w, h);
  if (m <= maxEdge) return source;
  const scale = maxEdge / m;
  const nw = Math.max(1, Math.round(w * scale));
  const nh = Math.max(1, Math.round(h * scale));
  const out = document.createElement("canvas");
  out.width = nw;
  out.height = nh;
  const ctx = out.getContext("2d")!;
  ctx.drawImage(source, 0, 0, nw, nh);
  return out;
}

export async function recognizeCanvas(canvas: HTMLCanvasElement): Promise<string> {
  const scaled = downscaleCanvas(canvas, 1600);
  const worker = await getWorker();
  const {
    data: { text },
  } = await worker.recognize(scaled);
  return text ?? "";
}

export async function terminateOcr(): Promise<void> {
  if (workerPromise) {
    const w = await workerPromise;
    await w.terminate();
    workerPromise = null;
  }
}
