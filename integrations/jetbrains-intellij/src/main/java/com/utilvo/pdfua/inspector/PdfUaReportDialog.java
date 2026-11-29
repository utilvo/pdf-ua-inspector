package com.utilvo.pdfua.inspector;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.util.List;

/**
 * Interactive IntelliJ Platform DialogWrapper displaying the 8-check ISO 14289-1 (PDF/UA-1)
 * & EN 301 549 preflight report with Markdown/JSON export actions.
 */
public final class PdfUaReportDialog extends DialogWrapper {
    private final Project project;
    private final PdfUaAuditReport report;

    public PdfUaReportDialog(Project project, PdfUaAuditReport report) {
        super(project, true);
        this.project = project;
        this.report = report;
        setTitle("PDF/UA-1 & EN 301 549 Accessibility Report — " + report.getFileName());
        setOKButtonText("Close");
        init();
    }

    @Override
    protected JComponent createCenterPanel() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setPreferredSize(new Dimension(920, 420));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setBorder(BorderFactory.createEmptyBorder(4, 4, 6, 4));

        JLabel titleLabel = new JLabel(
                "Score: " + report.getPassedCount() + " / " + report.getTotalChecks()
                        + "  —  " + report.getSummaryGrade());
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));

        JLabel metaLabel = new JLabel(
                "File: " + report.getFileName()
                        + "   |   PDF Version: " + report.getPdfVersion()
                        + "   |   Estimated Pages: " + report.getEstimatedPages()
                        + "   |   Size: " + report.getFileSizeBytes() + " bytes (100% local analysis)");

        header.add(titleLabel, BorderLayout.NORTH);
        header.add(metaLabel, BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);

        JTable table = new JTable(new AuditTableModel(report.getResults()));
        table.setRowHeight(28);
        table.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(250);
        table.getColumnModel().getColumn(4).setPreferredWidth(240);

        JScrollPane scrollPane = new JScrollPane(table);
        root.add(scrollPane, BorderLayout.CENTER);

        return root;
    }

    @Override
    protected Action[] createLeftSideActions() {
        Action copyMarkdown = new AbstractAction("Copy Markdown Report") {
            @Override
            public void actionPerformed(ActionEvent e) {
                CopyPasteManager.getInstance().setContents(new StringSelection(report.toMarkdown()));
                Messages.showInfoMessage(
                        project,
                        "Markdown PDF/UA-1 audit table copied to clipboard for Pull Request or issue comments.",
                        "Copied Markdown Report");
            }
        };

        Action copyJson = new AbstractAction("Copy JSON") {
            @Override
            public void actionPerformed(ActionEvent e) {
                CopyPasteManager.getInstance().setContents(new StringSelection(report.toJson()));
                Messages.showInfoMessage(
                        project,
                        "Structured JSON audit report copied to clipboard.",
                        "Copied JSON Report");
            }
        };

        Action openReference = new AbstractAction("PDF/UA Remediation Guide") {
            @Override
            public void actionPerformed(ActionEvent e) {
                BrowserUtil.browse("https://utilvo.com/pdf-tools/pdf-accessibility-checker");
            }
        };

        return new Action[]{copyMarkdown, copyJson, openReference};
    }

    private static final class AuditTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "Standard Clause",
                "Accessibility Check",
                "Status",
                "Finding",
                "Remediation"
        };
        private final List<PdfUaCheckResult> rows;

        AuditTableModel(List<PdfUaCheckResult> rows) {
            this.rows = rows;
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            PdfUaCheckResult r = rows.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return r.getClause();
                case 1:
                    return r.getCheckName();
                case 2:
                    return r.getStatus().name();
                case 3:
                    return r.getFinding();
                case 4:
                    return r.getRemediation();
                default:
                    return "";
            }
        }
    }
}
