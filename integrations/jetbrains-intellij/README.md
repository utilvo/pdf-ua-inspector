# PDF/UA Accessibility Inspector for JetBrains IDEs

Deterministic, **100% offline** structural accessibility preflight inspector for `.pdf` assets inside IntelliJ IDEA, WebStorm, PhpStorm, PyCharm, GoLand, Rider, CLion, RustRover, and Android Studio (`2023.2+`).

Built by **[Utilvo](https://utilvo.com)** alongside the browser-based **[Utilvo PDF Accessibility Checker](https://utilvo.com/pdf-tools/pdf-accessibility-checker)** and the Node/CLI **[pdf-ua-inspector](https://github.com/utilvo/pdf-ua-inspector)** engine.

## Standards Audited (8 Structural Checks)

1. **ISO 14289-1 §7.1 — Logical Structure Tree (`/StructTreeRoot`)**
2. **ISO 14289-1 §7.1 — Marked Content Dictionary (`/MarkInfo /Marked true`)**
3. **ISO 14289-1 §7.2 & WCAG 3.1.1 — Primary Natural Language (`/Lang` BCP-47 tag)**
4. **ISO 14289-1 §7.1 & WCAG 2.4.2 — Document Title Metadata (`dc:title` / `/Title`)**
5. **ISO 14289-1 §7.1 — Viewer Preferences (`/DisplayDocTitle true`)**
6. **ISO 14289-1 §5 — PDF/UA-1 XMP Conformance Identifier (`pdfuaid:part=1`)**
7. **EN 301 549 §10.2.4.5 — Navigational Bookmarks (`/Outlines` for >4 pages)**
8. **ISO 14289-1 §7.16 & §7.18 — Assistive Permissions (`/P` bit 10) & Form Widget Tooltips (`/TU`)**

Includes bounded in-memory `FlateDecode` decompression so PDF 1.5+ compressed object streams and XMP metadata streams are inspected accurately without uploading files anywhere.

## Usage Inside Any JetBrains IDE

- **Project View:** Right-click any `.pdf` file in your project tree and select **Inspect PDF/UA-1 Accessibility**.
- **Tools Menu:** Open **Tools → Inspect PDF/UA-1 Accessibility…** to pick any local `.pdf` file on disk.
- **Export:** Click **Copy Markdown Report** (for GitHub/GitLab PR reviews) or **Copy JSON** inside the report dialog.

## License

MIT — Copyright (c) 2026 [Utilvo](https://utilvo.com) (`info@utilvo.com`).
