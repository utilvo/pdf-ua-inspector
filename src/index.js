/**
 * pdf-ua-inspector v1.0.0
 * Zero-dependency byte-stream inspector for ISO 32000-1, ISO 14289-1 (PDF/UA-1),
 * Matterhorn Protocol 1.1, and US Section 508 machine-testable PDF accessibility checkpoints.
 *
 * Interactive browser PDF suite: https://utilvo.com/pdf-tools
 * License: MIT
 */

const LATIN1_DECODER = new TextDecoder('latin1');

/**
 * Inspects a PDF byte buffer (Uint8Array or ArrayBuffer) for structural ISO 14289-1 (PDF/UA-1)
 * and US Section 508 machine-verifiable accessibility markers without uploading data.
 */
export function inspectPdfUaBuffer(input) {
  const bytes = input instanceof Uint8Array ? input : new Uint8Array(input);
  if (bytes.byteLength < 16) {
    throw new RangeError('Buffer is too short to be a valid ISO 32000 PDF stream');
  }

  const raw = LATIN1_DECODER.decode(bytes);
  const headerMatch = raw.slice(0, 64).match(/%PDF-(\d+\.\d+)/);
  if (!headerMatch) {
    throw new Error('Missing %PDF-x.y header signature');
  }

  const pdfVersion = headerMatch[1];
  const hasEof = raw.includes('%%EOF');
  const hasMarkedTrue = /\/MarkInfo\s*<<[^>]*\/Marked\s+true/i.test(raw) || /\/Marked\s+true\b/.test(raw);
  const hasStructTreeRoot = /\/StructTreeRoot\b/.test(raw);
  const langMatch = raw.match(/\/Lang\s*\(([A-Za-z]{2,3}(?:-[A-Za-z0-9]{2,8})*)\)/);
  const documentLang = langMatch ? langMatch[1] : null;
  const hasDisplayDocTitle = /\/DisplayDocTitle\s+true\b/.test(raw);
  const hasXmpMetadata = /\/Metadata\b/.test(raw) && raw.includes('<x:xmpmeta');
  const hasPdfUaId = /pdfuaid:part[^>]*>\s*[12]\s*</.test(raw) || /pdfuaid:part=["'][12]["']/.test(raw);
  const hasDcTitle = /<dc:title>[\s\S]*?<rdf:li[^>]*>[^<\s][^<]*<\/rdf:li>/.test(raw);
  const isEncrypted = /\/Encrypt\b/.test(raw);

  let assistiveExtractAllowed = true;
  if (isEncrypted) {
    const pMatch = raw.match(/\/P\s+(-?\d+)/);
    if (pMatch) {
      const perms = parseInt(pMatch[1], 10);
      // ISO 32000-1 Table 22: Bit 10 (value 512, 1-indexed -> 1 << 9) controls accessibility extraction
      assistiveExtractAllowed = (perms & (1 << 9)) !== 0;
    }
  }

  const checks = [
    { id: '01-001', passed: hasMarkedTrue, desc: 'MarkInfo /Marked true present' },
    { id: '01-002', passed: hasStructTreeRoot, desc: 'Catalog /StructTreeRoot logical structure tree present' },
    { id: '06-001', passed: hasXmpMetadata, desc: 'XMP /Metadata packet present' },
    { id: '06-002', passed: hasPdfUaId, desc: 'XMP pdfuaid:part conformance identifier present' },
    { id: '06-003', passed: hasDcTitle, desc: 'XMP dc:title document title present' },
    { id: '07-001', passed: hasDisplayDocTitle, desc: 'ViewerPreferences /DisplayDocTitle true set' },
    { id: '11-001', passed: Boolean(documentLang), desc: 'Catalog /Lang BCP-47 language tag present' },
    { id: '26-002', passed: assistiveExtractAllowed, desc: 'Assistive technology text access permitted (ISO 32000 bit 10)' },
  ];

  const passedCount = checks.filter((c) => c.passed).length;
  return {
    pdfVersion,
    hasEof,
    documentLang,
    isEncrypted,
    assistiveExtractAllowed,
    passedCount,
    totalChecks: checks.length,
    isPdfUaCandidate: passedCount === checks.length && hasEof,
    checks,
  };
}
