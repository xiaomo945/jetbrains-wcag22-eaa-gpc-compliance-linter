package com.tryouraitools.wcaggpc;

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SaveKeyAction extends AnAction implements DumbAware {

    private static final Pattern API_KEY_FIELD = Pattern.compile("\"apiKey\"\\s*:\\s*\"([^\"]+)\"");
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
        String input = Messages.showInputDialog(
                project,
                "Paste your Creem Checkout ID (ch_...) to auto-activate or paste your Bearer API Key (hei_...) to save in PasswordSafe:",
                "Activate $9 Compliance API Pass",
                Messages.getQuestionIcon()
        );
        if (input == null || input.isBlank()) return;
        String clean = input.trim();

        if (!clean.toLowerCase().startsWith("ch_")) {
            WcagGpcKeyStore.saveKey(clean);
            Messages.showInfoMessage(project, "API key saved securely in JetBrains PasswordSafe.", "Key Saved");
            return;
        }

        ProgressManager.getInstance().run(new Task.Backgroundable(project, "Activating Creem Checkout ID", false) {
            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                try {
                    String payload = "{\"checkout_id\":\"" + WcagGpcAuditor.jsonEscape(clean) + "\"}";
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create(WcagGpcAuditor.API_BASE_URL + "/v1/keys/claim"))
                            .timeout(Duration.ofSeconds(15))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(payload))
                            .build();
                    HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                    String body = resp.body() == null ? "" : resp.body();
                    Matcher m = API_KEY_FIELD.matcher(body);
                    if (resp.statusCode() >= 200 && resp.statusCode() < 300 && m.find()) {
                        WcagGpcKeyStore.saveKey(m.group(1));
                        ApplicationManager.getApplication().invokeLater(() ->
                                Messages.showInfoMessage(project, "30-Day API Pass activated and saved securely in PasswordSafe.", "Pass Activated"));
                    } else {
                        ApplicationManager.getApplication().invokeLater(() ->
                                Messages.showErrorDialog(project, "Activation failed (HTTP " + resp.statusCode() + "). Verify your ch_... ID.\n" + body, "Activation Error"));
                    }
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showErrorDialog(project, "Claim error: " + ex.getMessage(), "Activation Error"));
                }
            }
        });
    }
}
