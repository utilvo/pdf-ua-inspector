package com.utilvo.pdfua.inspector;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;

/**
 * Project View & Editor popup action enabled whenever a .pdf file is selected in the IDE.
 */
public final class InspectPdfFileAction extends DumbAwareAction {

    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(AnActionEvent e) {
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
        boolean isPdf = file != null
                && !file.isDirectory()
                && "pdf".equalsIgnoreCase(file.getExtension());
        e.getPresentation().setEnabledAndVisible(isPdf);
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
        if (file == null || file.isDirectory()) {
            return;
        }
        runInspectionOnVirtualFile(project, file);
    }

    static void runInspectionOnVirtualFile(Project project, VirtualFile file) {
        try {
            if (file.getLength() > 100L * 1024L * 1024L) {
                Messages.showWarningDialog(
                        project,
                        "Selected PDF exceeds 100 MB safety limit for in-IDE memory inspection.",
                        "PDF/UA Accessibility Inspector");
                return;
            }
            byte[] bytes = file.contentsToByteArray();
            PdfUaAuditReport report = PdfUaAuditEngine.inspect(file.getName(), bytes);
            PdfUaReportDialog dialog = new PdfUaReportDialog(project, report);
            dialog.show();
        } catch (Exception ex) {
            Messages.showErrorDialog(
                    project,
                    "Unable to inspect PDF file: " + ex.getMessage(),
                    "PDF/UA Accessibility Inspector");
        }
    }
}
