package com.tryouraitools.wcaggpc;

import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class CheckLiveSecGpcAction extends AnAction implements DumbAware {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;
        String input = Messages.showInputDialog(
                project,
                "Enter a public HTTPS URL to audit live Sec-GPC: 1 headers & /.well-known/gpc.json (2 free calls/day per IP):",
                "Live URL Sec-GPC Verification",
                Messages.getQuestionIcon(),
                "https://example.com",
                null
        );
        if (input == null || input.isBlank()) return;
        String targetUrl = input.trim();
        if (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")) {
            Messages.showErrorDialog(project, "Enter a valid http:// or https:// URL.", "Invalid URL");
            return;
        }

        ProgressManager.getInstance().run(new Task.Backgroundable(project, "Checking live Sec-GPC headers & gpc.json", false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    String body = "{\"url\":\"" + WcagGpcAuditor.jsonEscape(targetUrl) + "\"}";
                    HttpRequest.Builder req = HttpRequest.newBuilder()
                            .uri(URI.create(WcagGpcAuditor.API_BASE_URL + "/v1/validate/sec-gpc"))
                            .timeout(Duration.ofSeconds(15))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(body));
                    String key = WcagGpcKeyStore.loadKey();
                    if (key != null && !key.isBlank()) {
                        req.header("Authorization", "Bearer " + key.trim());
                    }
                    HttpResponse<String> resp = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
                    int code = resp.statusCode();
                    String respBody = resp.body() == null ? "" : resp.body();

                    ApplicationManager.getApplication().invokeLater(() -> {
                        if (code == 402 || code == 429) {
                            WcagGpcToolWindowFactory.updateResults(
                                    project,
                                    "Free daily limit reached (2/day per IP). Upgrade to $9 30-Day API Pass for 1,000 checks.",
                                    respBody + "\n\nGet $9 API Pass (no auto-renew): " + WcagGpcAuditor.API_PASS_9_URL
                            );
                            int choice = Messages.showDialog(
                                    project,
                                    "Free daily live Sec-GPC limit reached (2/day per IP).\nUnlock 1,000 live checks for 30 days with the $9 Starter Pass (no auto-renew, instant PDF/VAT receipt).",
                                    "Quota Limit Reached",
                                    new String[]{"Get $9 API Pass", "Close"},
                                    0,
                                    Messages.getWarningIcon()
                            );
                            if (choice == 0) BrowserUtil.browse(WcagGpcAuditor.API_PASS_9_URL);
                        } else if (code >= 200 && code < 300) {
                            WcagGpcToolWindowFactory.updateResults(
                                    project,
                                    "Live Sec-GPC Check HTTP " + code + " for " + targetUrl,
                                    respBody
                            );
                        } else {
                            WcagGpcToolWindowFactory.updateResults(
                                    project,
                                    "Live Sec-GPC Check failed (HTTP " + code + ")",
                                    respBody
                            );
                        }
                    });
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() ->
                            WcagGpcToolWindowFactory.updateResults(project, "Live check error: " + ex.getMessage(), ex.toString()));
                }
            }
        });
    }
}
