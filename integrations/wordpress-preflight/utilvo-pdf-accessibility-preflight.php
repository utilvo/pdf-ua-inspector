<?php
/**
 * Plugin Name:       Utilvo PDF Accessibility Preflight
 * Plugin URI:        https://github.com/utilvo/pdf-ua-inspector
 * Description:       Audits PDF files uploaded to the WordPress Media Library locally against ISO 14289-1 (PDF/UA-1), EN 301 549, Matterhorn Protocol 1.1, and WCAG 2.1 document accessibility checkpoints with zero external server uploads.
 * Version:           1.0.0
 * Requires at least: 6.2
 * Requires PHP:      7.4
 * Author:            Utilvo
 * Author URI:        https://utilvo.com
 * License:           GPL-2.0-or-later
 * License URI:       https://www.gnu.org/licenses/gpl-2.0.html
 * Text Domain:       utilvo-pdf-accessibility-preflight
 */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

define( 'UTILVO_PDFUA_VERSION', '1.0.0' );
define( 'UTILVO_PDFUA_PLUGIN_DIR', plugin_dir_path( __FILE__ ) );

require_once UTILVO_PDFUA_PLUGIN_DIR . 'includes/class-utilvo-pdfua-auditor.php';
require_once UTILVO_PDFUA_PLUGIN_DIR . 'includes/class-utilvo-pdfua-admin.php';

/**
 * Initialize plugin hooks.
 */
function utilvo_pdfua_init() {
	$admin = new Utilvo_PDFUA_Admin();
	$admin->register_hooks();
}
add_action( 'init', 'utilvo_pdfua_init' );

/**
 * Render an accessibility compliance summary badge next to a PDF download link.
 *
 * Usage: [utilvo_pdf_ua_badge id="123"]
 *
 * @param array $atts Shortcode attributes.
 * @return string Safe HTML output.
 */
function utilvo_pdfua_badge_shortcode( $atts ) {
	$atts          = shortcode_atts(
		array(
			'id' => 0,
		),
		$atts,
		'utilvo_pdf_ua_badge'
	);
	$attachment_id = absint( $atts['id'] );
	if ( ! $attachment_id || 'application/pdf' !== get_post_mime_type( $attachment_id ) ) {
		return '';
	}

	$report = Utilvo_PDFUA_Auditor::get_or_audit_attachment( $attachment_id );
	if ( empty( $report ) || ! isset( $report['score'], $report['total'] ) ) {
		return '';
	}

	$score = absint( $report['score'] );
	$total = max( 1, absint( $report['total'] ) );
	$pct   = (int) round( ( $score / $total ) * 100 );
	$label = sprintf(
		/* translators: 1: passed checks count, 2: total checks count, 3: percentage */
		esc_html__( 'PDF/UA Preflight: %1$d/%2$d (%3$d%%)', 'utilvo-pdf-accessibility-preflight' ),
		$score,
		$total,
		$pct
	);

	$bg_color = $pct >= 80 ? '#ecfdf5' : ( $pct >= 50 ? '#fffbeb' : '#fef2f2' );
	$tx_color = $pct >= 80 ? '#065f46' : ( $pct >= 50 ? '#92400e' : '#991b1b' );
	$bd_color = $pct >= 80 ? '#a7f3d0' : ( $pct >= 50 ? '#fde68a' : '#fecaca' );

	return sprintf(
		'<span class="utilvo-pdfua-badge" style="display:inline-block;padding:2px 8px;border-radius:4px;font-size:12px;font-weight:600;background:%1$s;color:%2$s;border:1px solid %3$s;">%4$s</span>',
		esc_attr( $bg_color ),
		esc_attr( $tx_color ),
		esc_attr( $bd_color ),
		$label
	);
}
add_shortcode( 'utilvo_pdf_ua_badge', 'utilvo_pdfua_badge_shortcode' );
