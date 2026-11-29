=== Utilvo PDF Accessibility Preflight ===
Contributors: utilvo
Tags: pdf, accessibility, wcag, a11y, media
Requires at least: 6.2
Tested up to: 7.1
Requires PHP: 7.4
Stable tag: 1.0.0
License: GPLv2 or later
License URI: https://www.gnu.org/licenses/gpl-2.0.html

Audits PDF files in the WordPress Media Library locally against ISO 14289-1 (PDF/UA-1), EN 301 549, and WCAG 2.1 with zero external uploads.

== Description ==

**Utilvo PDF Accessibility Preflight** helps universities, municipalities, healthcare providers, agencies, and editorial teams verify whether PDF documents uploaded to the WordPress Media Library satisfy core machine-testable checkpoints of **ISO 14289-1 (PDF/UA-1)**, **European Standard EN 301 549**, the **Matterhorn Protocol 1.1**, **WCAG 2.1**, and **US Section 508** before publishing links to visitors.

Every inspection runs **100% locally in PHP** on your own WordPress server with **zero external API calls, zero telemetry, and zero third-party cloud uploads**, ensuring strict GDPR and document confidentiality compliance.

= Automated Checkpoints Audited =

1. **Tagged Structure Tree (`/StructTreeRoot`)** — Verifies logical reading structure for screen readers (ISO 14289-1 §7.1 / Matterhorn 01-001).
2. **Marked Content Flag (`/MarkInfo /Marked true`)** — Verifies catalog marked-content declaration (Matterhorn 01-002).
3. **XMP Metadata Stream (`/Metadata`)** — Checks for embedded XMP packet in the document catalog (Matterhorn 06-001).
4. **PDF/UA Conformance Identifier (`pdfuaid:part`)** — Checks XMP conformance declaration (ISO 14289-1 §5 / Matterhorn 06-002).
5. **Display Document Title (`/DisplayDocTitle true`)** — Checks viewer preferences so assistive tools announce the document title rather than the raw filename (WCAG 2.4.2).
6. **Non-Empty Document Title (`/Title` or `dc:title`)** — Verifies presence of a populated document title (EN 301 549 §10.2.4.2).
7. **Primary Natural Language (`/Lang`)** — Verifies BCP-47 language declaration for screen reader pronunciation (WCAG 3.1.1 / Matterhorn 11-001).
8. **Assistive Technology Permissions** — Ensures PDF encryption flags do not block screen reader text extraction (ISO 14289-1 §7.16 / Section 508).

= Key Features =

* Automatic local preflight scan whenever a PDF is uploaded to the Media Library.
* Instant **PDF/UA Preflight** score column in the Media Library list view.
* Detailed 8-checkpoint pass/fail table and remediation guidance metabox on the Edit Media screen.
* Optional `[utilvo_pdf_ua_badge id="123"]` shortcode to display a compliance summary badge beside public document downloads.
* Clean `uninstall.php` routine that removes cached post meta if the plugin is deleted.

== Installation ==

1. Upload the `utilvo-pdf-accessibility-preflight` folder to `/wp-content/plugins/`, or install the ZIP directly via **Plugins > Add New > Upload Plugin**.
2. Activate **Utilvo PDF Accessibility Preflight** through the **Plugins** menu in WordPress.
3. Open **Media > Library** (List View) to view the **PDF/UA Preflight** score column for any uploaded PDF, or click any PDF attachment to inspect its full 8-checkpoint report.

== Frequently Asked Questions ==

= Are my PDF documents sent to any external server or API? =

No. All byte-stream checks run locally inside PHP on your own server using bounded file reads. No files, filenames, or analytics ever leave your WordPress installation.

= Does passing all 8 automated checks guarantee full human accessibility compliance? =

Automated preflight verifies essential structural prerequisites (tags, language, title, XMP metadata, and assistive permissions). Human editors should still verify logical reading order, color contrast, and meaningful alternative text for figures.

== Changelog ==

= 1.0.0 =
* Initial public release with 8-checkpoint local ISO 14289-1 (PDF/UA-1), EN 301 549, Matterhorn Protocol 1.1, and WCAG 2.1 Media Library preflight auditor.
