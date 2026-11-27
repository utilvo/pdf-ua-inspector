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

export declare function inspectPdfUaBuffer(input: Uint8Array | ArrayBuffer): PdfUaAuditReport;
