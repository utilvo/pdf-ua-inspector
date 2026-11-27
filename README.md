# pdf-ua-inspector

Zero-dependency byte-buffer auditor for **ISO 32000-1**, **ISO 14289-1 (PDF/UA-1)**, **Matterhorn Protocol 1.1**, and **US Section 508** machine-testable PDF accessibility checkpoints.

## Audited Checkpoints

| Matterhorn ID | Standard Clause | Audited PDF Structure |
| :--- | :--- | :--- |
| `01-001` | ISO 14289-1 §7.1 | Catalog `MarkInfo` dictionary contains `/Marked true` |
| `01-002` | ISO 14289-1 §7.1 | Document Catalog contains `/StructTreeRoot` logical structure hierarchy |
| `06-001` | ISO 14289-1 §7.1 | Document Catalog contains XMP `/Metadata` XML packet |
| `06-002` | ISO 14289-1 §5 | XMP stream declares `pdfuaid:part` (`1` or `2`) |
| `06-003` | WCAG 2.1 SC 2.4.2 | XMP stream contains non-empty `dc:title` |
| `07-001` | ISO 14289-1 §7.1 | `ViewerPreferences` sets `/DisplayDocTitle true` |
| `11-001` | WCAG 2.1 SC 3.1.1 | Catalog specifies primary natural language via `/Lang` BCP-47 tag |
| `26-002` | Section 508 §502.3 | `/Encrypt` `/P` bitmask permits assistive text extraction (`bit 10`) |

## Quickstart (ESM / Browser / Node.js)

```js
import { inspectPdfUaBuffer } from 'pdf-ua-inspector';

const report = inspectPdfUaBuffer(pdfUint8Array);
console.log(report.isPdfUaCandidate, report.documentLang, report.checks);
```

## Reference Web Suite

Interactive zero-upload browser PDF processing & inspection tools: [https://utilvo.com/pdf-tools](https://utilvo.com/pdf-tools)

## License

MIT
