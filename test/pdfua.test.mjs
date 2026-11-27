import assert from 'node:assert/strict';
import { inspectPdfUaBuffer } from '../src/index.js';

const encoder = new TextEncoder();

const compliantSample = encoder.encode(`%PDF-1.7
1 0 obj
<< /Type /Catalog /Pages 2 0 R /MarkInfo << /Marked true >> /StructTreeRoot 3 0 R /Lang (en-US) /ViewerPreferences << /DisplayDocTitle true >> /Metadata 4 0 R >>
endobj
4 0 obj
<< /Type /Metadata /Subtype /XML >>
stream
<x:xmpmeta xmlns:x="adobe:ns:meta/"><rdf:RDF><rdf:Description pdfuaid:part="1"><dc:title><rdf:Alt><rdf:li xml:lang="x-default">Accessible Technical Report</rdf:li></rdf:Alt></dc:title></rdf:Description></rdf:RDF></x:xmpmeta>
endstream
endobj
%%EOF`);

const reportOk = inspectPdfUaBuffer(compliantSample);
assert.equal(reportOk.pdfVersion, '1.7');
assert.equal(reportOk.documentLang, 'en-US');
assert.equal(reportOk.passedCount, 8);
assert.equal(reportOk.isPdfUaCandidate, true);

const untaggedSample = encoder.encode(`%PDF-1.4
1 0 obj << /Type /Catalog /Pages 2 0 R /Encrypt 5 0 R >> endobj
5 0 obj << /Filter /Standard /P -3904 >> endobj
%%EOF`);

const reportBad = inspectPdfUaBuffer(untaggedSample);
assert.equal(reportBad.isPdfUaCandidate, false);
assert.equal(reportBad.assistiveExtractAllowed, false);
console.log('ALL PDF/UA & SECTION 508 TESTS PASSED!');
