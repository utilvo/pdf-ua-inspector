<?php
/**
 * Local ISO 14289-1 (PDF/UA-1), EN 301 549 & Matterhorn Protocol PDF Byte-Stream Auditor.
 *
 * @package Utilvo_PDF_Accessibility_Preflight
 */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

/**
 * Performs 100% local, zero-egress structural checks on PDF attachments.
 */
class Utilvo_PDFUA_Auditor {

	/**
	 * Meta key used to cache audit reports on attachment posts.
	 */
	const META_KEY = '_utilvo_pdfua_audit_report';

	/**
	 * Retrieve cached audit report or run local audit on an attachment.
	 *
	 * @param int  $attachment_id WordPress attachment ID.
	 * @param bool $force_refresh Whether to recompute the audit.
	 * @return array|null Structured audit report or null if unreadable.
	 */
	public static function get_or_audit_attachment( $attachment_id, $force_refresh = false ) {
		$attachment_id = absint( $attachment_id );
		if ( ! $attachment_id || 'application/pdf' !== get_post_mime_type( $attachment_id ) ) {
			return null;
		}

		if ( ! $force_refresh ) {
			$cached = get_post_meta( $attachment_id, self::META_KEY, true );
			if ( is_array( $cached ) && isset( $cached['version'] ) && UTILVO_PDFUA_VERSION === $cached['version'] ) {
				return $cached;
			}
		}

		$file_path = get_attached_file( $attachment_id );
		if ( ! $file_path || ! is_readable( $file_path ) ) {
			return null;
		}

		$report = self::audit_pdf_file( $file_path );
		if ( is_array( $report ) ) {
			update_post_meta( $attachment_id, self::META_KEY, $report );
		}

		return $report;
	}

	/**
	 * Inspect a local PDF file against 8 core machine-testable ISO 14289-1 / Matterhorn checkpoints.
	 *
	 * Reads up to the first 4 MB and final 512 KB so large PDFs never exhaust PHP memory limits.
	 *
	 * @param string $file_path Absolute local path to the PDF file.
	 * @return array|null Audit report array.
	 */
	public static function audit_pdf_file( $file_path ) {
		if ( ! is_string( $file_path ) || '' === $file_path || ! file_exists( $file_path ) || ! is_readable( $file_path ) ) {
			return null;
		}

		$size = filesize( $file_path );
		if ( false === $size || $size < 16 ) {
			return null;
		}

		$head_limit = min( $size, 4 * 1024 * 1024 );
		$buf        = file_get_contents( $file_path, false, null, 0, $head_limit );
		if ( false === $buf ) {
			return null;
		}
		if ( $size > $head_limit ) {
			$tail_len  = min( 512 * 1024, $size - $head_limit );
			$tail_part = file_get_contents( $file_path, false, null, $size - $tail_len, $tail_len );
			if ( is_string( $tail_part ) ) {
				$buf .= "\n" . $tail_part;
			}
		}

		if ( ! is_string( $buf ) || 0 !== strpos( $buf, '%PDF-' ) ) {
			return null;
		}

		$checks = array();

		// 1. Matterhorn 01-001 / ISO 14289-1 7.1: Tagged PDF (/StructTreeRoot).
		$has_struct_tree = ( false !== strpos( $buf, '/StructTreeRoot' ) );
		$checks[]        = array(
			'id'       => 'struct_tree_root',
			'clause'   => 'ISO 14289-1 §7.1 (Matterhorn 01-001)',
			'label'    => __( 'Tagged Structure Tree (/StructTreeRoot)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_struct_tree,
			'guidance' => $has_struct_tree
				? __( 'Logical structure tree detected for screen readers.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Untagged PDF: export with "Tagged PDF" enabled in LibreOffice, Word, or InDesign.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 2. Matterhorn 01-002: MarkInfo /Marked true.
		$has_marked_true = ( 1 === preg_match( '/\/Marked\s+true\b/', $buf ) );
		$checks[]        = array(
			'id'       => 'mark_info',
			'clause'   => 'ISO 14289-1 §7.1 (Matterhorn 01-002)',
			'label'    => __( 'Marked Content Flag (/MarkInfo /Marked true)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_marked_true,
			'guidance' => $has_marked_true
				? __( 'Document declares /Marked true in catalog.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Catalog is missing /MarkInfo << /Marked true >>.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 3. Matterhorn 06-001: XMP Metadata Stream (/Metadata).
		$has_xmp  = ( false !== strpos( $buf, '/Metadata' ) && ( false !== strpos( $buf, '<x:xmpmeta' ) || false !== strpos( $buf, 'http://ns.adobe.com/xap/1.0/' ) ) );
		$checks[] = array(
			'id'       => 'xmp_metadata',
			'clause'   => 'ISO 14289-1 §7.1 (Matterhorn 06-001)',
			'label'    => __( 'XMP Metadata Stream (/Metadata)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_xmp,
			'guidance' => $has_xmp
				? __( 'Catalog contains an XMP metadata packet.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Embed an XMP metadata stream containing Dublin Core title and PDF/UA identifier.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 4. Matterhorn 06-002: PDF/UA-1 Conformance Identifier (pdfuaid:part).
		$has_pdfua_id = ( false !== strpos( $buf, 'pdfuaid:part' ) );
		$checks[]     = array(
			'id'       => 'pdfua_id',
			'clause'   => 'ISO 14289-1 §5 (Matterhorn 06-002)',
			'label'    => __( 'PDF/UA Conformance Claim (pdfuaid:part)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_pdfua_id,
			'guidance' => $has_pdfua_id
				? __( 'XMP declares pdfuaid:part conformance.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'No pdfuaid:part identifier found in XMP packet.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 5. Matterhorn 07-001 / WCAG 2.4.2: DisplayDocTitle true.
		$has_display_title = ( 1 === preg_match( '/\/DisplayDocTitle\s+true\b/', $buf ) );
		$checks[]          = array(
			'id'       => 'display_doc_title',
			'clause'   => 'ISO 14289-1 §7.1 / WCAG 2.4.2',
			'label'    => __( 'Viewer Preferences (/DisplayDocTitle true)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_display_title,
			'guidance' => $has_display_title
				? __( 'Viewer displays document title rather than filename.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Set /ViewerPreferences << /DisplayDocTitle true >> so assistive tools announce the title.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 6. Matterhorn 06-003 / WCAG 2.4.2: Non-empty Document Title.
		$has_title = ( 1 === preg_match( '/\/Title\s*(\([^\)\s][^\)]*\)|<[0-9A-Fa-f]{4,}>)/', $buf ) || 1 === preg_match( '/<dc:title>[\s\S]*?<rdf:li[^>]*>[^<\s]/', $buf ) );
		$checks[]  = array(
			'id'       => 'doc_title',
			'clause'   => 'ISO 14289-1 §7.1 / EN 301 549 §10.2.4.2',
			'label'    => __( 'Non-Empty Document Title (/Title or dc:title)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_title,
			'guidance' => $has_title
				? __( 'Descriptive document title is populated.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Populate a descriptive Document Title in document properties before exporting.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 7. Matterhorn 11-001 / WCAG 3.1.1: Primary Natural Language (/Lang).
		$has_lang = ( 1 === preg_match( '/\/Lang\s*\([A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?\)/', $buf ) );
		$checks[] = array(
			'id'       => 'natural_lang',
			'clause'   => 'ISO 14289-1 §7.2 / WCAG 3.1.1',
			'label'    => __( 'Primary Natural Language (/Lang BCP-47)', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $has_lang,
			'guidance' => $has_lang
				? __( 'BCP-47 natural language tag found in catalog.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Specify primary document language (e.g. en-US, de-DE, ar-EG) for screen reader pronunciation.', 'utilvo-pdf-accessibility-preflight' ),
		);

		// 8. ISO 32000-1 / Section 508: Assistive Text Access Not Blocked by Encryption.
		$is_encrypted       = ( 1 === preg_match( '/\/Encrypt\s+\d+\s+\d+\s+R/', $buf ) );
		$assistive_allowed  = true;
		if ( $is_encrypted && 1 === preg_match( '/\/P\s+(-?\d+)/', $buf, $p_match ) ) {
			$p_flags           = (int) $p_match[1];
			$assistive_allowed = ( 0 !== ( $p_flags & 512 ) );
		}
		$checks[] = array(
			'id'       => 'assistive_permissions',
			'clause'   => 'ISO 14289-1 §7.16 / US Section 508',
			'label'    => __( 'Assistive Technology Text Extraction Allowed', 'utilvo-pdf-accessibility-preflight' ),
			'passed'   => $assistive_allowed,
			'guidance' => $assistive_allowed
				? __( 'Text extraction for screen readers is permitted.', 'utilvo-pdf-accessibility-preflight' )
				: __( 'Encryption P-flag bit 10 blocks screen reader text extraction.', 'utilvo-pdf-accessibility-preflight' ),
		);

		$passed_count = 0;
		foreach ( $checks as $c ) {
			if ( ! empty( $c['passed'] ) ) {
				++$passed_count;
			}
		}

		return array(
			'version'    => UTILVO_PDFUA_VERSION,
			'audited_at' => gmdate( 'c' ),
			'file_size'  => (int) $size,
			'score'      => $passed_count,
			'total'      => count( $checks ),
			'checks'     => $checks,
		);
	}
}
