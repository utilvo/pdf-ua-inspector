<?php
/**
 * Cleanly remove cached post meta when the plugin is uninstalled.
 *
 * @package Utilvo_PDF_Accessibility_Preflight
 */

if ( ! defined( 'WP_UNINSTALL_PLUGIN' ) ) {
	exit;
}

delete_post_meta_by_key( '_utilvo_pdfua_audit_report' );
