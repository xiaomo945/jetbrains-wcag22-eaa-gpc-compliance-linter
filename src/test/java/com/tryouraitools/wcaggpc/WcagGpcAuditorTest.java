package com.tryouraitools.wcaggpc;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WcagGpcAuditorTest {

    @Test
    void detectsMarkupOverlayCssAndGpcFindings() {
        String html = """
                <html>
                  <body>
                    <img src="hero.png" />
                    <input type="text" placeholder="Email" />
                    <div onClick="open()">Click</div>
                    <button style="width:16px;height:16px;">x</button>
                    <script src="https://acsbapp.com/apps/app/dist/js/app.js"></script>
                    <style>a { outline: none; }</style>
                  </body>
                </html>
                """;
        WcagGpcAuditor.AuditResult res = WcagGpcAuditor.auditContent("index.html", html, 24);
        assertTrue(res.findings.stream().anyMatch(f -> "WCAG_111_IMG_MISSING_ALT".equals(f.code)));
        assertTrue(res.findings.stream().anyMatch(f -> "WCAG_131_INPUT_NO_LABEL".equals(f.code)));
        assertTrue(res.findings.stream().anyMatch(f -> "WCAG_412_CLICKABLE_NON_INTERACTIVE".equals(f.code)));
        assertTrue(res.findings.stream().anyMatch(f -> "WCAG_258_SMALL_TAP_TARGET".equals(f.code)));
        assertTrue(res.findings.stream().anyMatch(f -> "EAA_ACCESSIBILITY_OVERLAY_RISK".equals(f.code)));
        assertTrue(res.findings.stream().anyMatch(f -> "WCAG_247_OUTLINE_NONE".equals(f.code)));
        assertTrue(res.criticalCount >= 2);
    }

    @Test
    void detectsMissingGpcGuardAndRespectsCompliantCode() {
        String badJs = "gtag('js', new Date()); gtag('config', 'G-TEST');";
        WcagGpcAuditor.AuditResult bad = WcagGpcAuditor.auditContent("analytics.js", badJs, 24);
        assertTrue(bad.findings.stream().anyMatch(f -> "US_GPC_MISSING_SIGNAL_CHECK".equals(f.code)));

        String goodJs = "if (!navigator.globalPrivacyControl) { gtag('config', 'G-TEST'); }";
        WcagGpcAuditor.AuditResult good = WcagGpcAuditor.auditContent("analytics.js", goodJs, 24);
        assertEquals(0, good.findings.size());
    }

    @Test
    void buildsValidSarifAndMarkdown() {
        WcagGpcAuditor.AuditResult res = WcagGpcAuditor.auditContent("index.html", "<img src=\"a.png\">", 24);
        String sarif = WcagGpcAuditor.buildSarifJson(res);
        assertTrue(sarif.contains("\"version\": \"2.1.0\""));
        assertTrue(sarif.contains("WCAG_111_IMG_MISSING_ALT"));
        String md = WcagGpcAuditor.buildMarkdownReport(res);
        assertTrue(md.contains("prod_2yrRHr0OZdowtBmDmryynL"));
        assertFalse(md.contains("useaitools.me"));
        assertFalse(md.contains("\u2014"));
    }
}
