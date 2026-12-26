package com.tryouraitools.wcaggpc;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

public final class CopyExpenseNoteAction extends AnAction implements DumbAware {

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        Toolkit.getDefaultToolkit()
                .getSystemClipboard()
                .setContents(new StringSelection(WcagGpcAuditor.MANAGER_EXPENSE_NOTE), null);

        int choice = Messages.showDialog(
                project,
                "60s Manager Expense Note copied to clipboard (instant Creem PDF/VAT receipt included).",
                "Expense Note Copied",
                new String[]{"Get $9 API Pass", "Open DP-14 Vault", "Close"},
                0,
                Messages.getInformationIcon()
        );
        if (choice == 0) BrowserUtil.browse(WcagGpcAuditor.API_PASS_9_URL);
        else if (choice == 1) BrowserUtil.browse(WcagGpcAuditor.DP14_VAULT_URL);
    }
}
