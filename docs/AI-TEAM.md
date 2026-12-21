# AURA CINEMA — AI Engineering Team

This document defines a low-cost, human-reviewed workflow for using independent AI assistants. Provider integrations are separate and must be explicitly configured.

## Team roles

| Assistant | Assigned responsibility | Required output |
|---|---|---|
| ChatGPT (coordinator) | Scope work, reconcile findings, prepare changes, track evidence and status | Implementation plan, reviewed pull requests, validation report |
| Qwen (architecture reviewer) | Review module boundaries, Kotlin architecture, dependency direction, extensibility and performance risks | Findings ranked Critical/High/Medium/Low, file/line references, minimal recommendations |
| DeepSeek (code auditor) | Find defects, nullability/lifecycle/concurrency issues, regressions, security and test gaps | Reproducible findings with exact file/line references and proposed tests |
| Gemini (Android TV reviewer) | Review Android TV/Google TV compatibility, remote/D-pad navigation, manifests, permissions, UX and device capability assumptions | Compatibility matrix, unsupported assumptions, UX/accessibility findings |
| GitHub Copilot Free (implementation assistant) | Implement only a narrowly scoped, human-approved issue or change request; suggest tests | Small diff, tests, rationale; no broad refactors |

## Non-negotiable rules

1. No assistant may merge a pull request, push directly to `main`, change production infrastructure, or alter secrets.
2. AI findings are hypotheses until verified against source and tests. Do not accept a recommendation solely because multiple models repeat it.
3. Every finding must include the exact file and symbol/line, impact, reproduction or reasoning, and a test strategy.
4. Do not upload credentials, signing keys, personal data, proprietary media, or private account information to AI chat services.
5. The Gemini free tier may use submitted content to improve Google products. The Gemini workflow therefore has a source-free `smoke` mode by default and a separate `review` mode that transmits eligible repository source only when deliberately selected by a maintainer.
6. Qwen and DeepSeek API access is not assumed to be free merely because their chat websites offer free use. Do not configure a paid endpoint or billing plan without explicit approval.
7. Keep implementation, automated CI validation, and physical Android TV validation as separate statuses. Hardware testing is pending until performed on the target device.

## Task sequence for the current baseline

### Qwen — architecture pass
Review the current `main` baseline and architecture documentation. Identify duplicate abstractions, incorrect dependency direction, missing interfaces, overengineering, lifecycle risks, and the next smallest coherent step for **Módulo 01 — AURA DESIGN SYSTEM**. Do not rewrite files. Return no more than 15 findings, ranked by severity, with exact paths and symbols.

### DeepSeek — defect and test audit
Review Kotlin source, Gradle configuration, AndroidManifest, and existing unit tests. Look for compile/runtime defects, unsafe API assumptions, lifecycle leaks, coroutine/threading mistakes, permission problems, and missing regression tests. Do not modify files. Return only actionable findings with evidence and a proposed test for each.

### Gemini — Android TV compatibility pass
Review the app as an Android TV/Google TV launcher targeting the Xiaomi TV Box S (3rd Gen), while preserving Google TV/Xiaomi components. Check Leanback/TV launcher declarations, D-pad focus, remote navigation, screen density/layout, app discovery, permissions, background behavior, and API-level assumptions. Clearly separate source-level observations from claims that require a physical device.

### Copilot Free — bounded implementation
Use only after a reviewed issue is created from accepted findings. Implement one issue at a time, keep the diff minimal, add/update tests, and do not merge. Do not assign Copilot a broad instruction such as "finish the whole app".

## Review record template

For every external review, record: provider/model and date; exact commit SHA reviewed; files supplied; findings with severity and evidence; accepted/rejected rationale; tests added; CI run URL; device validation status. Never mark a module complete without implementation and validation evidence.

## Direct API automation status

### Gemini

- Repository Actions secret `GEMINI_API_KEY` has been created and its name verified; its value is never stored in the repository.
- `.github/workflows/ai-review-packet.yml` is a manual workflow using `gemini-3.6-flash`.
- `smoke` mode sends only a connectivity prompt and no source code. `review` mode sends a bounded source snapshot (up to 100,000 characters) for static analysis and must be selected deliberately.
- The workflow is on the integration branch and has not yet been executed; it cannot be considered validated until the PR is merged or an eligible workflow dispatch is run.
- The API key was provisioned on the Free tier without enabling billing. Free-tier availability and quotas can change; the workflow does not use search grounding or paid-only model features.

### Qwen and DeepSeek

Not connected. Their free chat websites do not automatically provide free API credentials. Direct automation requires provider API access, a confirmed no-cost quota, and repository secrets. Never assume a free chat plan includes API usage.

### GitHub Copilot Free

Available as a bounded human-assisted coding tool in supported GitHub/development surfaces. It is not configured as a generic API callable by this Actions workflow.

### Data and review policy

AI reports are advisory static analysis, not proof of correctness. Verify findings with tests and source inspection. Do not transmit private data or secrets. The maintainer must understand and accept the provider's free-tier data handling before selecting source-review mode.
