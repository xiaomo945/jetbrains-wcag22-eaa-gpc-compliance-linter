# WCAG 2.2, EAA & GPC Privacy Linter (JetBrains Marketplace)

Audit **WCAG 2.2 AA**, **EU European Accessibility Act (EAA)** overlay risks, and **US State Global Privacy Control (`Sec-GPC`)** opt-out gaps directly inside IntelliJ IDEA, WebStorm, PhpStorm, PyCharm, GoLand, and Rider with **100% local zero-upload static scanning**.

## Features
- **Zero-upload local scanner ($0)**: Detects missing `alt`, unlabeled `<input>`, clickable non-interactive `div/span`, `outline: none` without `:focus-visible`, `<24px` tap targets, third-party overlay scripts (`accessiBe`, `UserWay`, `AudioEye`, `EqualWeb`, `Recite Me`, `MaxAccess`), and tracking pixels missing `navigator.globalPrivacyControl` / `Sec-GPC` guards.
- **SARIF 2.1.0 & Markdown export**: Writes `.wcag-gpc-audit/report.sarif.json` and `compliance-report.md`.
- **Opt-in live `Sec-GPC` verification**: Calls `POST https://einvoice-api.tryouraitools.com/v1/validate/sec-gpc` (2 free calls/day per IP, or 1,000 checks/30d with the `$9` Compliance API Pass via instant `ch_...` activation).

## Links
- Free Web Checker: https://tryouraitools.com/tools/wcag-overlay-risk-gpc-speed-checker/?utm_source=jetbrains&utm_medium=github&utm_campaign=wcag_eaa_gpc_jb
- 30-Day Compliance API Pass ($9, no auto-renew): https://www.creem.io/product/prod_2yrRHr0OZdowtBmDmryynL
- 2027 ADA/WCAG & GPC Remediation Vault (DP-14, $39 with `EARLY2027`): https://www.creem.io/product/prod_6hElfFz23ep6kLqpktwaxE?discount_code=EARLY2027
- 2027 Compliance Starter Pack ($9): https://www.creem.io/product/prod_4PLpRylHKkJvatLkeJQiUX

## Companion IDE Editions

- **VS Code Marketplace**: [Install flyinghippo.wcag22-eaa-gpc-compliance-linter](https://marketplace.visualstudio.com/items?itemName=flyinghippo.wcag22-eaa-gpc-compliance-linter)
- **Open VSX (Cursor / Windsurf / VSCodium)**: [Install flyinghippo.wcag22-eaa-gpc-compliance-linter](https://open-vsx.org/extension/flyinghippo/wcag22-eaa-gpc-compliance-linter)
