package com.tryouraitools.wcaggpc;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.ex.ActionUtil;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class WcagGpcToolWindowFactory implements ToolWindowFactory, DumbAware {

    private static final Map<Project, JTextArea> OUTPUT_BY_PROJECT = new ConcurrentHashMap<>();
    private static final Map<Project, JBLabel> STATUS_BY_PROJECT = new ConcurrentHashMap<>();

    public static void updateResults(Project project, String statusLine, String body) {
        if (project == null) return;
        JBLabel lbl = STATUS_BY_PROJECT.get(project);
        if (lbl != null) lbl.setText(statusLine);
        JTextArea area = OUTPUT_BY_PROJECT.get(project);
        if (area != null) {
            area.setText(body);
            area.setCaretPosition(0);
        }
    }

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        JBPanel<?> root = new JBPanel<>(new BorderLayout(0, 8));
        root.setBorder(JBUI.Borders.empty(10));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JBLabel title = new JBLabel("WCAG 2.2, EAA & GPC Privacy Linter");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
        top.add(title);
        top.add(Box.createVerticalStrut(4));

        JBLabel status = new JBLabel("Ready. Zero-upload WCAG 2.2 AA, EU EAA overlay & US Sec-GPC auditor.");
        STATUS_BY_PROJECT.put(project, status);
        top.add(status);
        top.add(Box.createVerticalStrut(8));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        buttons.add(makeActionButton(project, "Audit Workspace", "com.tryouraitools.wcaggpc.ScanWorkspace"));
        buttons.add(makeActionButton(project, "Export SARIF", "com.tryouraitools.wcaggpc.ExportReport"));
        buttons.add(makeActionButton(project, "Verify Live Sec-GPC", "com.tryouraitools.wcaggpc.CheckLiveSecGpc"));
        buttons.add(makeActionButton(project, "Activate $9 Pass", "com.tryouraitools.wcaggpc.SaveKey"));
        buttons.add(makeActionButton(project, "Copy Expense Note", "com.tryouraitools.wcaggpc.CopyExpenseNote"));

        JButton passBtn = new JButton("Get $9 API Pass");
        passBtn.addActionListener(e -> BrowserUtil.browse(WcagGpcAuditor.API_PASS_9_URL));
        buttons.add(passBtn);

        top.add(buttons);
        root.add(top, BorderLayout.NORTH);

        JTextArea output = new JTextArea();
        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        output.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        output.setText(
                "Zero-upload WCAG 2.2 AA, EU EAA & US Sec-GPC auditor ready.\n\n" +
                "Local Rules ($0):\n" +
                "  - Missing alt, unlabeled <input>, clickable <div>/<span>, <24px targets\n" +
                "  - outline: none without :focus-visible replacement\n" +
                "  - Risky overlay widgets (accessiBe, UserWay, AudioEye, EqualWeb)\n" +
                "  - Tracking pixels missing navigator.globalPrivacyControl / Sec-GPC checks\n\n" +
                "Opt-in Live Check:\n" +
                "  - POST einvoice-api.tryouraitools.com/v1/validate/sec-gpc (2 free calls/day per IP)\n" +
                "  - $9 30-Day API Pass: 1,000 live checks, no auto-renew"
        );
        OUTPUT_BY_PROJECT.put(project, output);

        root.add(new JBScrollPane(output), BorderLayout.CENTER);
        Content content = ContentFactory.getInstance().createContent(root, "", false);
        toolWindow.getContentManager().addContent(content);
    }

    private static JButton makeActionButton(Project project, String label, String actionId) {
        JButton btn = new JButton(label);
        btn.addActionListener(e -> {
            AnAction action = ActionManager.getInstance().getAction(actionId);
            if (action != null) {
                DataContext ctx = dataId -> CommonDataKeys.PROJECT.is(dataId) ? project : null;
                ActionUtil.invokeAction(action, ctx, ActionPlaces.TOOLWINDOW_CONTENT, null, null);
            }
        });
        return btn;
    }
}
