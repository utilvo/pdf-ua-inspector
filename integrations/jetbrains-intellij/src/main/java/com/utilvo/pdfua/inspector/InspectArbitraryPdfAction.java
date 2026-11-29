package com.utilvo.pdfua.inspector;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptor;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;

/**
 * Tools menu action allowing developers to pick any local .pdf file for ISO 14289-1 (PDF/UA-1)
 * & EN 301 549 accessibility preflight inspection.
 */
public final class InspectArbitraryPdfAction extends DumbAwareAction {

    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        FileChooserDescriptor descriptor = FileChooserDescriptorFactory.createSingleFileDescriptor("pdf");
        descriptor.setTitle("Select PDF Document for PDF/UA-1 Accessibility Audit");
        descriptor.setDescription("Inspect ISO 14289-1 (PDF/UA-1), EN 301 549, Section 508, and WCAG 2.1 structural tags locally.");

        VirtualFile chosen = FileChooser.chooseFile(descriptor, project, null);
        if (chosen != null && !chosen.isDirectory()) {
            InspectPdfFileAction.runInspectionOnVirtualFile(project, chosen);
        }
    }
}
