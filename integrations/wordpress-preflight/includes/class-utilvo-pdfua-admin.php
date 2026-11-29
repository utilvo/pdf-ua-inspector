<?php
/**
 * WordPress Media Library Column & Attachment Metabox UI.
 *
 * @package Utilvo_PDF_Accessibility_Preflight
 */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

/**
 * Integrates PDF/UA preflight reports into the WordPress Media Library.
 */
class Utilvo_PDFUA_Admin {

	/**
	 * Register WordPress admin hooks.
	 */
	public function register_hooks() {
		add_filter( 'wp_generate_attachment_metadata', array( $this, 'audit_on_upload' ), 10, 2 );
		add_filter( 'manage_media_columns', array( $this, 'add_media_column' ) );
		add_action( 'manage_media_custom_column', array( $this, 'render_media_column' ), 10, 2 );
		add_action( 'add_meta_boxes_attachment', array( $this, 'register_attachment_metabox' ) );
		add_action( 'admin_post_utilvo_pdfua_rescan', array( $this, 'handle_manual_rescan' ) );
	}

	/**
	 * Automatically run local preflight when a PDF is uploaded.
	 *
	 * @param array $metadata      Attachment metadata.
	 * @param int   $attachment_id Attachment ID.
	 * @return array Unmodified metadata.
	 */
	public function audit_on_upload( $metadata, $attachment_id ) {
		if ( 'application/pdf' === get_post_mime_type( $attachment_id ) ) {
			Utilvo_PDFUA_Auditor::get_or_audit_attachment( $attachment_id, true );
		}
		return $metadata;
	}

	/**
	 * Add PDF/UA Preflight column to Media Library list table.
	 *
	 * @param array $columns Existing columns.
	 * @return array Updated columns.
	 */
	public function add_media_column( $columns ) {
		$columns['utilvo_pdfua_status'] = esc_html__( 'PDF/UA Preflight', 'utilvo-pdf-accessibility-preflight' );
		return $columns;
	}

	/**
	 * Render compliance badge inside the Media Library list view.
	 *
	 * @param string $column_name   Column slug.
	 * @param int    $attachment_id Attachment post ID.
	 */
	public function render_media_column( $column_name, $attachment_id ) {
		if ( 'utilvo_pdfua_status' !== $column_name ) {
			return;
		}
		if ( 'application/pdf' !== get_post_mime_type( $attachment_id ) ) {
			echo '<span aria-hidden="true" style="color:#9ca3af;">&mdash;</span>';
			return;
		}

		$report = Utilvo_PDFUA_Auditor::get_or_audit_attachment( $attachment_id );
		if ( ! is_array( $report ) ) {
			echo esc_html__( 'Unreadable', 'utilvo-pdf-accessibility-preflight' );
			return;
		}

		$score = absint( $report['score'] );
		$total = max( 1, absint( $report['total'] ) );
		$pct   = (int) round( ( $score / $total ) * 100 );

		$bg = $pct >= 80 ? '#dcfce7' : ( $pct >= 50 ? '#fef3c7' : '#fee2e2' );
		$fg = $pct >= 80 ? '#166534' : ( $pct >= 50 ? '#92400e' : '#991b1b' );

		printf(
			'<a href="%1$s" style="display:inline-block;padding:3px 8px;border-radius:4px;font-weight:600;font-size:12px;text-decoration:none;background:%2$s;color:%3$s;">%4$d/%5$d (%6$d%%)</a>',
			esc_url( get_edit_post_link( $attachment_id ) ),
			esc_attr( $bg ),
			esc_attr( $fg ),
			$score,
			$total,
			$pct
		);
	}

	/**
	 * Register detailed checkpoint metabox on the Edit Media screen for PDFs.
	 *
	 * @param WP_Post $post Attachment post object.
	 */
	public function register_attachment_metabox( $post ) {
		if ( $post && 'application/pdf' === $post->post_mime_type ) {
			add_meta_box(
				'utilvo-pdfua-preflight-box',
				esc_html__( 'ISO 14289-1 (PDF/UA-1) & EN 301 549 Accessibility Preflight', 'utilvo-pdf-accessibility-preflight' ),
				array( $this, 'render_attachment_metabox' ),
				'attachment',
				'normal',
				'high'
			);
		}
	}

	/**
	 * Render the 8-checkpoint ISO 14289-1 & WCAG 2.1 table.
	 *
	 * @param WP_Post $post Attachment post object.
	 */
	public function render_attachment_metabox( $post ) {
		$report = Utilvo_PDFUA_Auditor::get_or_audit_attachment( $post->ID );
		if ( ! is_array( $report ) || empty( $report['checks'] ) ) {
			echo '<p>' . esc_html__( 'Unable to inspect local PDF byte stream.', 'utilvo-pdf-accessibility-preflight' ) . '</p>';
			return;
		}

		$rescan_url = wp_nonce_url(
			admin_url( 'admin-post.php?action=utilvo_pdfua_rescan&attachment_id=' . absint( $post->ID ) ),
			'utilvo_pdfua_rescan_' . absint( $post->ID )
		);

		printf(
			'<p><strong>%1$s:</strong> %2$d / %3$d &nbsp;|&nbsp; <a href="%4$s" class="button button-small">%5$s</a> &nbsp;|&nbsp; <code>[utilvo_pdf_ua_badge id="%6$d"]</code></p>',
			esc_html__( 'Passed Checkpoints', 'utilvo-pdf-accessibility-preflight' ),
			absint( $report['score'] ),
			absint( $report['total'] ),
			esc_url( $rescan_url ),
			esc_html__( 'Re-run Local Audit', 'utilvo-pdf-accessibility-preflight' ),
			absint( $post->ID )
		);

		echo '<table class="widefat striped" style="margin-top:8px;"><thead><tr>';
		echo '<th>' . esc_html__( 'Status', 'utilvo-pdf-accessibility-preflight' ) . '</th>';
		echo '<th>' . esc_html__( 'Checkpoint', 'utilvo-pdf-accessibility-preflight' ) . '</th>';
		echo '<th>' . esc_html__( 'Standard / Clause', 'utilvo-pdf-accessibility-preflight' ) . '</th>';
		echo '<th>' . esc_html__( 'Remediation Note', 'utilvo-pdf-accessibility-preflight' ) . '</th>';
		echo '</tr></thead><tbody>';

		foreach ( $report['checks'] as $check ) {
			$passed = ! empty( $check['passed'] );
			echo '<tr>';
			printf(
				'<td><strong style="color:%1$s;">%2$s</strong></td>',
				esc_attr( $passed ? '#166534' : '#991b1b' ),
				esc_html( $passed ? __( 'PASS', 'utilvo-pdf-accessibility-preflight' ) : __( 'FAIL', 'utilvo-pdf-accessibility-preflight' ) )
			);
			echo '<td>' . esc_html( $check['label'] ) . '</td>';
			echo '<td><code>' . esc_html( $check['clause'] ) . '</code></td>';
			echo '<td>' . esc_html( $check['guidance'] ) . '</td>';
			echo '</tr>';
		}

		echo '</tbody></table>';
		echo '<p class="description" style="margin-top:8px;">' . esc_html__( '100% local PHP byte-stream inspection — files are never transmitted to external servers.', 'utilvo-pdf-accessibility-preflight' ) . '</p>';
	}

	/**
	 * Handle manual rescan request with capability & nonce verification.
	 */
	public function handle_manual_rescan() {
		$attachment_id = isset( $_GET['attachment_id'] ) ? absint( wp_unslash( $_GET['attachment_id'] ) ) : 0;
		if ( ! $attachment_id || ! current_user_can( 'edit_post', $attachment_id ) ) {
			wp_die( esc_html__( 'You do not have permission to audit this attachment.', 'utilvo-pdf-accessibility-preflight' ) );
		}

		check_admin_referer( 'utilvo_pdfua_rescan_' . $attachment_id );
		Utilvo_PDFUA_Auditor::get_or_audit_attachment( $attachment_id, true );

		wp_safe_redirect( get_edit_post_link( $attachment_id, 'raw' ) );
		exit;
	}
}
