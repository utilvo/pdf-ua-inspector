/**
 * @module @utilvo/pdf-ua-inspector
 *
 * Zero-dependency byte-buffer auditor for ISO 32000-1, ISO 14289-1 (PDF/UA-1),
 * Matterhorn Protocol 1.1, and US Section 508 PDF accessibility checkpoints.
 *
 * Interactive reference suite: [Utilvo PDF Tools](https://utilvo.com/pdf-tools)
 */

export interface PdfUaCheckpointResult {
  readonly id: string;
  readonly passed: boolean;
  readonly desc: string;
}

export interface PdfUaAuditReport {
  readonly pdfVersion: string;
  readonly hasEof: boolean;
  readonly documentLang: string | null;
  readonly isEncrypted: boolean;
  readonly assistiveExtractAllowed: boolean;
  readonly passedCount: number;
  readonly totalChecks: number;
  readonly isPdfUaCandidate: boolean;
  readonly checks: readonly PdfUaCheckpointResult[];
}

import { inspectPdfUaBuffer as _inspect } from "./src/index.js";

/** Audits a raw PDF `Uint8Array` or `ArrayBuffer` against machine-testable PDF/UA-1 & Section 508 checkpoints. */
export function inspectPdfUaBuffer(input: Uint8Array | ArrayBuffer): PdfUaAuditReport {
  return _inspect(input) as PdfUaAuditReport;
}
