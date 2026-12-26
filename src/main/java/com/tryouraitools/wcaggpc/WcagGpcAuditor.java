package com.tryouraitools.wcaggpc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WcagGpcAuditor {

    public static final String API_BASE_URL = "https://einvoice-api.tryouraitools.com";
    public static final String WEB_TOOL_URL = "https://tryouraitools.com/tools/wcag-overlay-risk-gpc-speed-checker/?utm_source=jetbrains&utm_medium=marketplace&utm_campaign=wcag_eaa_gpc_jb";
    public static final String API_PASS_9_URL = "https://www.creem.io/product/prod_2yrRHr0OZdowtBmDmryynL";
    public static final String DP14_VAULT_URL = "https://www.creem.io/product/prod_6hElfFz23ep6kLqpktwaxE?discount_code=EARLY2027";
    public static final String STARTER_PACK_9_URL = "https://www.creem.io/product/prod_4PLpRylHKkJvatLkeJQiUX";

    public static final String MANAGER_EXPENSE_NOTE =
            "Subject: Expense Reimbursement - WCAG 2.2 AA / EU EAA & US GPC Compliance Toolkit ($9-$39)\n\n" +
            "Hi Manager,\n" +
            "I am using WCAG 2.2, EAA & GPC Privacy Linter in our JetBrains IDE to catch accessibility overlay risks, WCAG 2.2 AA defects, and Sec-GPC gaps before merge:\n" +
            "- 30-Day Compliance API Pass ($9 one-time, 1,000 live Sec-GPC & E-Invoice checks, no auto-renew): " + API_PASS_9_URL + "\n" +
            "- 2027 ADA/WCAG 2.2 AA & US GPC Remediation Vault ($39, 40% off with EARLY2027): " + DP14_VAULT_URL + "\n" +
            "- 2027 Compliance Starter Pack ($9 one-time): " + STARTER_PACK_9_URL + "\n\n" +
            "Creem issues an instant PDF tax/VAT receipt at checkout for accounting.\n" +
            "Best regards,";

    private static final Set<String> IGNORED_DIRS = Set.of(
            "node_modules", ".git", ".idea", ".gradle", "build", "dist", "target", "out",
            ".venv", "venv", ".next", ".nuxt", "coverage", ".wcag-gpc-audit"
    );

    private static final Set<String> MARKUP_EXTS = Set.of(
            ".html", ".htm", ".jsx", ".tsx", ".vue", ".astro", ".svelte", ".liquid", ".hbs", ".ejs", ".php"
    );

    private static final Set<String> CSS_EXTS = Set.of(".css", ".scss", ".sass", ".less", ".styl");
    private static final Set<String> SCRIPT_EXTS = Set.of(".js", ".mjs", ".cjs", ".ts", ".jsx", ".tsx", ".vue", ".astro", ".svelte", ".html", ".htm");

    private static final Pattern LABEL_FOR = Pattern.compile("<label\\b[^>]*\\b(?:for|htmlFor)\\s*=\\s*(?:[\"']([^\"']+)[\"']|\\{[\"']([^\"']+)[\"']\\})", Pattern.CASE_INSENSITIVE);
    private static final Pattern IMG_TAG = Pattern.compile("<img\\b([^>]*?)/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAS_ALT = Pattern.compile("\\balt\\s*=|\\{\\.\\.\\.", Pattern.CASE_INSENSITIVE);
    private static final Pattern IS_HIDDEN_IMG = Pattern.compile("\\baria-hidden\\s*=\\s*(?:[\"']true[\"']|\\{true\\})|\\brole\\s*=\\s*[\"']presentation[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern INPUT_TAG = Pattern.compile("<input\\b([^>]*?)/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern INPUT_IGNORED_TYPE = Pattern.compile("\\btype\\s*=\\s*[\"'](?:hidden|submit|reset|button|image)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern INPUT_ARIA_LABEL = Pattern.compile("\\b(?:aria-label|aria-labelledby|title)\\s*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern INPUT_ID = Pattern.compile("\\bid\\s*=\\s*(?:[\"']([^\"']+)[\"']|\\{[\"']([^\"']+)[\"']\\})", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLICKABLE_NON_INTERACTIVE = Pattern.compile("<(div|span)\\b([^>]*?\\b(?:onClick|onclick|@click|v-on:click)\\s*=[^>]*?)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAS_ROLE = Pattern.compile("\\brole\\s*=\\s*[\"'](?:button|link|menuitem|tab|option|checkbox|switch)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern HAS_TABINDEX = Pattern.compile("\\btab[Ii]ndex\\s*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern INLINE_SMALL_TARGET = Pattern.compile("<(button|a)\\b([^>]*?\\bstyle\\s*=\\s*[\"'][^\"']*\\b(?:width|height)\\s*:\\s*(\\d+(?:\\.\\d+)?)px[^\"']*[\"'][^>]*?)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern OUTLINE_NONE = Pattern.compile("\\boutline\\s*:\\s*(?:none|0(?:px)?)\\b([^;\\n}]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern REPLACEMENT_FOCUS = Pattern.compile(":focus-visible|box-shadow\\s*:\\s*(?!none\\b|0\\b)|ring-\\d|outline-offset|border-color", Pattern.CASE_INSENSITIVE);
    private static final Pattern CSS_RULE = Pattern.compile("([^{}]*(?:\\bbutton\\b|\\ba\\b|\\.btn|\\.icon-btn)[^}]*)\\{([^}]*)\\}", Pattern.CASE_INSENSITIVE);
    private static final Pattern CSS_DIM = Pattern.compile("\\b(?:width|height|min-width|min-height)\\s*:\\s*(\\d+(?:\\.\\d+)?)px\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRACKER_RE = Pattern.compile("\\b(gtag\\s*\\(|fbq\\s*\\(|ttq\\.(?:track|page)\\s*\\(|_paq\\.push|analytics\\.track\\s*\\(|googletagmanager\\.com/gtm\\.js|connect\\.facebook\\.net|static\\.ads-twitter\\.com)", Pattern.CASE_INSENSITIVE);
    private static final Pattern GPC_SIGNAL_RE = Pattern.compile("\\b(globalPrivacyControl|Sec-GPC|sec-gpc|gpc\\.json|__gpp|uspapi)\\b", Pattern.CASE_INSENSITIVE);

    private record OverlayVendor(Pattern pattern, String vendor) {}

    private static final List<OverlayVendor> OVERLAY_VENDORS = List.of(
            new OverlayVendor(Pattern.compile("acsbapp\\.com|accessibe\\.com", Pattern.CASE_INSENSITIVE), "accessiBe"),
            new OverlayVendor(Pattern.compile("cdn\\.userway\\.org|userway\\.org", Pattern.CASE_INSENSITIVE), "UserWay"),
            new OverlayVendor(Pattern.compile("ws\\.audioeye\\.com|audioeye\\.com", Pattern.CASE_INSENSITIVE), "AudioEye"),
            new OverlayVendor(Pattern.compile("cdn\\.equalweb\\.com|equalweb\\.com", Pattern.CASE_INSENSITIVE), "EqualWeb"),
            new OverlayVendor(Pattern.compile("reciteme\\.com", Pattern.CASE_INSENSITIVE), "Recite Me"),
            new OverlayVendor(Pattern.compile("maxaccess\\.io", Pattern.CASE_INSENSITIVE), "MaxAccess")
    );

    private WcagGpcAuditor() {}

    public static final class Finding {
        public final String code;
        public final String severity;
        public final String standard;
        public final String filePath;
        public final int line;
        public final String message;

        public Finding(String code, String severity, String standard, String filePath, int line, String message) {
            this.code = code;
            this.severity = severity;
            this.standard = standard;
            this.filePath = filePath;
            this.line = line;
            this.message = message;
        }
    }

    public static final class AuditResult {
        public final List<String> scannedFiles;
        public final List<Finding> findings;
        public final int criticalCount;
        public final int highCount;
        public final int warnCount;

        public AuditResult(List<String> scannedFiles, List<Finding> findings) {
            this.scannedFiles = scannedFiles;
            this.findings = findings;
            int c = 0, h = 0, w = 0;
            for (Finding f : findings) {
                if ("CRITICAL".equals(f.severity)) c++;
                else if ("HIGH".equals(f.severity)) h++;
                else w++;
            }
            this.criticalCount = c;
            this.highCount = h;
            this.warnCount = w;
        }
    }

    private static String extOf(String fileName) {
        if (fileName == null) return "";
        String norm = fileName.replace('\\', '/').toLowerCase(Locale.ROOT);
        int dot = norm.lastIndexOf('.');
        return dot >= 0 ? norm.substring(dot) : "";
    }

    public static boolean isSupportedFile(String fileName) {
        String ext = extOf(fileName);
        return MARKUP_EXTS.contains(ext) || CSS_EXTS.contains(ext) || SCRIPT_EXTS.contains(ext);
    }

    private static int lineOf(String text, int offset) {
        int line = 1;
        int lim = Math.min(Math.max(0, offset), text.length());
        for (int i = 0; i < lim; i++) {
            if (text.charAt(i) == '\n') line++;
        }
        return line;
    }

    public static AuditResult auditContent(String fileName, String content, int minTargetSizePx) {
        String norm = fileName == null ? "index.html" : fileName.replace('\\', '/');
        String source = content == null ? "" : content;
        String ext = extOf(norm);
        boolean isMarkup = MARKUP_EXTS.contains(ext);
        boolean isCss = CSS_EXTS.contains(ext);
        boolean isScript = SCRIPT_EXTS.contains(ext);
        int minPx = minTargetSizePx > 0 ? minTargetSizePx : 24;

        List<Finding> findings = new ArrayList<>();

        if (isMarkup) {
            Matcher imgM = IMG_TAG.matcher(source);
            while (imgM.find()) {
                String attrs = imgM.group(1) == null ? "" : imgM.group(1);
                if (!HAS_ALT.matcher(attrs).find() && !IS_HIDDEN_IMG.matcher(attrs).find()) {
                    findings.add(new Finding("WCAG_111_IMG_MISSING_ALT", "HIGH", "WCAG 2.2 AA SC 1.1.1 / EU EAA", norm,
                            lineOf(source, imgM.start()),
                            "<img> element is missing an alt attribute. Add descriptive alt text or alt=\"\" for decorative images."));
                }
            }

            Set<String> labelForIds = new HashSet<>();
            Matcher lm = LABEL_FOR.matcher(source);
            while (lm.find()) {
                String id = lm.group(1) != null ? lm.group(1) : lm.group(2);
                if (id != null && !id.isBlank()) labelForIds.add(id.trim());
            }

            Matcher im = INPUT_TAG.matcher(source);
            while (im.find()) {
                String attrs = im.group(1) == null ? "" : im.group(1);
                if (INPUT_IGNORED_TYPE.matcher(attrs).find() || attrs.contains("{...")) continue;
                boolean hasAria = INPUT_ARIA_LABEL.matcher(attrs).find();
                Matcher idM = INPUT_ID.matcher(attrs);
                String idVal = "";
                if (idM.find()) idVal = idM.group(1) != null ? idM.group(1) : idM.group(2);
                boolean hasLabel = idVal != null && !idVal.isBlank() && labelForIds.contains(idVal.trim());
                if (!hasAria && !hasLabel) {
                    findings.add(new Finding("WCAG_131_INPUT_NO_LABEL", "HIGH", "WCAG 2.2 AA SC 1.3.1 & 3.3.2 / EU EAA", norm,
                            lineOf(source, im.start()),
                            "<input> lacks an associated <label for=\"...\">, aria-label, or aria-labelledby."));
                }
            }

            Matcher dm = CLICKABLE_NON_INTERACTIVE.matcher(source);
            while (dm.find()) {
                String tag = dm.group(1).toLowerCase(Locale.ROOT);
                String attrs = dm.group(2) == null ? "" : dm.group(2);
                if (!HAS_ROLE.matcher(attrs).find() || !HAS_TABINDEX.matcher(attrs).find()) {
                    findings.add(new Finding("WCAG_412_CLICKABLE_NON_INTERACTIVE", "HIGH", "WCAG 2.2 AA SC 2.1.1 & 4.1.2 / ADA", norm,
                            lineOf(source, dm.start()),
                            "Clickable <" + tag + "> is missing semantic role=\"button\" and keyboard tabIndex. Prefer a native <button type=\"button\">."));
                }
            }

            Matcher sm = INLINE_SMALL_TARGET.matcher(source);
            while (sm.find()) {
                double px = Double.parseDouble(sm.group(3));
                if (px > 0 && px < minPx) {
                    findings.add(new Finding("WCAG_258_SMALL_TAP_TARGET", "WARN", "WCAG 2.2 AA SC 2.5.8", norm,
                            lineOf(source, sm.start()),
                            "Interactive <" + sm.group(1).toLowerCase(Locale.ROOT) + "> has a " + px + "px dimension (< " + minPx + "px minimum)."));
                }
            }
        }

        if (isCss || isMarkup) {
            Matcher om = OUTLINE_NONE.matcher(source);
            while (om.find()) {
                int start = Math.max(0, om.start() - 120);
                int end = Math.min(source.length(), om.end() + 220);
                String around = source.substring(start, end);
                if (!REPLACEMENT_FOCUS.matcher(around).find()) {
                    findings.add(new Finding("WCAG_247_OUTLINE_NONE", "CRITICAL", "WCAG 2.2 AA SC 2.4.7 & 2.4.11", norm,
                            lineOf(source, om.start()),
                            "outline: none / 0 suppresses keyboard focus visibility without a visible :focus-visible or box-shadow replacement."));
                }
            }

            if (isCss) {
                Matcher rm = CSS_RULE.matcher(source);
                while (rm.find()) {
                    String body = rm.group(2) == null ? "" : rm.group(2);
                    int bodyOffset = rm.start(2);
                    Matcher dmm = CSS_DIM.matcher(body);
                    while (dmm.find()) {
                        double px = Double.parseDouble(dmm.group(1));
                        if (px > 0 && px < minPx) {
                            findings.add(new Finding("WCAG_258_SMALL_TAP_TARGET", "WARN", "WCAG 2.2 AA SC 2.5.8", norm,
                                    lineOf(source, bodyOffset + dmm.start()),
                                    "Interactive CSS rule sets " + dmm.group(0) + " (< " + minPx + "px minimum target size)."));
                        }
                    }
                }
            }
        }

        if (isMarkup || isScript) {
            for (OverlayVendor ov : OVERLAY_VENDORS) {
                Matcher vm = ov.pattern.matcher(source);
                while (vm.find()) {
                    findings.add(new Finding("EAA_ACCESSIBILITY_OVERLAY_RISK", "CRITICAL", "EU EAA 2025/2026 & US ADA", norm,
                            lineOf(source, vm.start()),
                            "Third-party accessibility overlay (" + ov.vendor + ") detected. Remediate native DOM semantics instead of relying on an overlay widget."));
                }
            }
        }

        if (isScript) {
            Matcher tm = TRACKER_RE.matcher(source);
            if (tm.find() && !GPC_SIGNAL_RE.matcher(source).find()) {
                findings.add(new Finding("US_GPC_MISSING_SIGNAL_CHECK", "HIGH", "US State Privacy (CCPA/CPRA, CO, CT, NJ, DE) Sec-GPC", norm,
                        lineOf(source, tm.start()),
                        "Tracking/ad pixel (" + tm.group(1).trim() + ") found without navigator.globalPrivacyControl or Sec-GPC opt-out guard."));
            }
        }

        findings.sort(Comparator.comparingInt(f -> f.line));
        return new AuditResult(List.of(norm), findings);
    }

    public static AuditResult scanWorkspace(Path rootDir) throws IOException {
        List<String> scanned = new ArrayList<>();
        List<Finding> allFindings = new ArrayList<>();
        if (rootDir == null || !Files.exists(rootDir)) {
            return new AuditResult(scanned, allFindings);
        }

        Files.walkFileTree(rootDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(rootDir) && IGNORED_DIRS.contains(dir.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (scanned.size() >= 300) return FileVisitResult.TERMINATE;
                String rel = rootDir.relativize(file).toString().replace('\\', '/');
                if (isSupportedFile(rel) && attrs.size() <= 1_500_000L) {
                    try {
                        String text = Files.readString(file, StandardCharsets.UTF_8);
                        AuditResult r = auditContent(rel, text, 24);
                        scanned.add(rel);
                        allFindings.addAll(r.findings);
                    } catch (IOException ignored) {
                        // Skip unreadable files
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });

        return new AuditResult(scanned, allFindings);
    }

    public static String buildMarkdownReport(AuditResult res) {
        StringBuilder sb = new StringBuilder();
        sb.append("# WCAG 2.2 AA, EU EAA & US Sec-GPC Compliance Audit Report\n\n");
        sb.append("- **Files Audited**: ").append(res.scannedFiles.size()).append("\n");
        sb.append("- **Findings**: ")
                .append(res.criticalCount).append(" CRITICAL | ")
                .append(res.highCount).append(" HIGH | ")
                .append(res.warnCount).append(" WARN\n\n");
        if (res.findings.isEmpty()) {
            sb.append("No WCAG 2.2 AA, EU EAA overlay, or Sec-GPC gaps detected.\n");
        } else {
            sb.append("## Findings\n\n");
            for (Finding f : res.findings) {
                sb.append("- **[").append(f.severity).append("]** `")
                        .append(f.filePath).append(":").append(f.line).append("` `")
                        .append(f.code).append("`: ").append(f.message).append("\n");
            }
        }
        sb.append("\n---\n");
        sb.append("- **Live Web WCAG & GPC Risk Checker**: ").append(WEB_TOOL_URL).append("\n");
        sb.append("- **30-Day Compliance API Pass ($9 via Creem, 1,000 live checks, no auto-renew)**: ").append(API_PASS_9_URL).append("\n");
        sb.append("- **2027 ADA/WCAG & GPC Remediation Vault (DP-14, $39 with EARLY2027)**: ").append(DP14_VAULT_URL).append("\n");
        sb.append("- **2027 Compliance Starter Pack ($9 via Creem)**: ").append(STARTER_PACK_9_URL).append("\n");
        return sb.toString();
    }

    public static String buildSarifJson(AuditResult res) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"version\": \"2.1.0\",\n");
        sb.append("  \"$schema\": \"https://json.schemastore.org/sarif-2.1.0.json\",\n");
        sb.append("  \"runs\": [{\n    \"tool\": { \"driver\": { \"name\": \"WCAG 2.2, EAA & GPC Privacy Linter\", \"informationUri\": \"")
                .append(jsonEscape(WEB_TOOL_URL)).append("\" } },\n");
        sb.append("    \"results\": [\n");
        for (int i = 0; i < res.findings.size(); i++) {
            Finding f = res.findings.get(i);
            String level = "CRITICAL".equals(f.severity) ? "error" : ("HIGH".equals(f.severity) ? "warning" : "note");
            sb.append("      { \"ruleId\": \"").append(jsonEscape(f.code))
                    .append("\", \"level\": \"").append(level)
                    .append("\", \"message\": { \"text\": \"").append(jsonEscape(f.message))
                    .append("\" }, \"locations\": [{ \"physicalLocation\": { \"artifactLocation\": { \"uri\": \"")
                    .append(jsonEscape(f.filePath)).append("\" }, \"region\": { \"startLine\": ")
                    .append(Math.max(1, f.line)).append(" } } }] }")
                    .append(i + 1 < res.findings.size() ? "," : "").append("\n");
        }
        sb.append("    ]\n  }]\n}\n");
        return sb.toString();
    }

    public static String jsonEscape(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.toString();
    }
}
