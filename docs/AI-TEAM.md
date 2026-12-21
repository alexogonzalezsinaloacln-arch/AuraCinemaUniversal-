# AURA CINEMA — AI Engineering Team

This document defines a low-cost, human-reviewed workflow for using independent AI assistants. It does not grant external services repository access and does not imply that an AI provider has been connected.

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
5. Do not send the entire repository to an external provider unless the maintainer explicitly enables that provider and accepts its data terms.
6. No model/API calls are made by this repository workflow. Provider API credentials and explicit opt-in are prerequisites for direct automated delegation.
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

Not configured. Qwen, DeepSeek and Gemini chat accounts are not GitHub Actions API credentials. Direct provider calls require the corresponding API access, billing/free-tier eligibility, repository Actions secrets, and a separately reviewed workflow. GitHub Copilot Free is a product entitlement, not a general-purpose API key for Actions. Do not add guessed endpoints or secrets.
