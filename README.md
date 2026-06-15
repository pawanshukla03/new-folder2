# Receipt Scanner (Android)

Production-style Kotlin + Jetpack Compose sample for scanning medical receipts **fully offline** using **ML Kit Text Recognition** (Latin, on-device), **CameraX**, **PDFRenderer**, **Coil**, **Room**, and **Accompanist Permissions**.

## Architecture (MVVM + Repository)

- **UI (`ui/`)**: Compose screens, Material 3 theme, Navigation, runtime permissions.
- **ViewModel (`ui/viewmodel/`)**: `ReceiptScanViewModel` drives scan state (`ScanUiState`) and edits; `HistoryViewModel` exposes Room-backed history.
- **Domain (`domain/`)**: Models (`ExtractedReceipt`, `ReceiptDocument`, …) + `ReceiptRepository` interface.
- **Data (`data/`)**: `DefaultReceiptRepository` orchestrates PDF rendering, image prep, OCR, parsing, and persistence; `OcrService` wraps ML Kit; `ReceiptTextParser` applies regex/heuristics; `PdfPageExtractor` renders pages to JPEGs.
- **Utils (`util/`)**: Image downscale/enhance/trim, duplicate detection, CSV export.

## Requirements

- Android Studio Koala+ (AGP **8.7.2**, Gradle **8.9** wrapper recommended).
- **JDK 17**
- Android SDK **35** installed.
- Device/emulator with **Camera** (for capture flow).

## Open & sync

1. Android Studio → **Open** → select the `ReceiptScanner` project root (this folder).
2. Let Gradle sync finish; install any missing SDK platforms when prompted.

## Run

- Choose `app` configuration → **Run** on an emulator (API **34/35**, Google Play image) or a physical device.
- Grant **Camera** when prompted. Gallery flow uses the **Photo Picker** on Android 13+ (no broad storage permission). Legacy `GetMultipleContents` is used below API 33.

## Emulator testing checklist

1. **PDF**: push a sample PDF with `adb push sample.pdf /sdcard/Download` then use **Upload PDF** (SAF picker).
2. **Gallery**: use extended controls to inject images, then **Select images**.
3. **Camera**: launch **Capture receipt photos**; take 2–3 shots → **Done** → wait for OCR → review cards.

## Build release

```bash
./gradlew :app:assembleRelease
```

(Windows PowerShell: `.\gradlew.bat :app:assembleRelease` after generating the wrapper.)

## Offline behavior

- OCR uses **ML Kit bundled Latin recognizer**; no cloud OCR endpoints are called.
- History + CSV export use local storage (`Room`, app cache + `FileProvider`).

## Notes / limitations

- “Multiple receipts per page” uses **text segmentation heuristics**; it is not a full document-layout model.
- Auto-crop is a **bright-border trim** heuristic, not true contour detection.
- Large PDFs/images are **downscaled** before OCR to reduce memory pressure.

## Web app (browser)

The native Android UI does **not** run in a browser. A separate **Vite + TypeScript** client lives in `web/`: it renders PDF pages with **pdf.js**, runs **Tesseract.js** OCR in the browser (English model downloaded on first use), applies the same style of **regex parser**, and lets you **download CSV**.

### Run the web app

**Single click (Windows):** double-click **`Start Web App.bat`** in the project root. It opens a terminal that runs Vite and should open your browser when `http://localhost:5173` is ready. Close the Vite terminal window to stop the server.

Or manually:

1. Install [Node.js](https://nodejs.org/) (LTS, includes `npm`).
2. In a terminal:

```bash
cd web
npm install
npm run dev
```

3. Open the URL shown (usually **http://localhost:5173**).

Production build: `npm run build` then `npm run preview` to test the `dist/` output.

**Note:** Web OCR quality and speed differ from Android ML Kit; both stay off cloud OCR APIs for the scan step itself (Tesseract still loads its traineddata over the network the first time unless you self-host those assets).
