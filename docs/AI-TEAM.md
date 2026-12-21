# AURA CINEMA — AI Engineering Team

This document defines a zero-budget, human-reviewed workflow. Only tools already available on the project are included.

## Active team

| Assistant | Assigned responsibility | Required output |
|---|---|---|
| ChatGPT (coordinator) | Scope work, inspect the repository, reconcile findings, prepare changes, track evidence and status | Implementation plan, reviewed changes, validation report |
| Gemini Free (Android TV reviewer) | Review Android TV/Google TV compatibility, D-pad navigation, manifests, permissions, UX and device-capability assumptions | Compatibility findings with exact paths, evidence, and tests |
| GitHub Copilot Free (bounded coding assistant) | Assist with one narrowly scoped, human-approved issue at a time | Minimal diff, tests, and rationale |

## Removed from scope

Qwen and DeepSeek have been removed from the project workflow. Do not create accounts, configure integrations, add API keys, or spend automation credits for them.

## Non-negotiable rules

1. No assistant may merge a pull request, push directly to `main`, change production infrastructure, or alter secrets.
2. AI findings are hypotheses until verified against source and tests.
3. Every finding must include the exact file and symbol/line, impact, evidence, and a test strategy.
4. Do not upload credentials, signing keys, personal data, proprietary media, or private account information to AI chat services.
5. The Gemini Free-tier workflow defaults to source-free `smoke`. The separate `review` mode transmits a bounded source snapshot to Google; use it only when the maintainer explicitly accepts the provider's data-handling terms.
6. Do not enable billing, paid API endpoints, subscriptions, or trials. Free quotas can change and must not be treated as unlimited.
7. Keep implementation, automated CI validation, and physical Android TV validation as separate statuses. Hardware testing remains pending until performed on the target device.
8. Never mark a module complete without implementation and validation evidence.

## Task sequence

### Gemini Free — Android TV compatibility pass

Review the app as an Android TV/Google TV launcher targeting Xiaomi TV Box S (3rd Gen), while preserving Google TV/Xiaomi components. Check TV launcher declarations, D-pad focus, remote navigation, screen density/layout, app discovery, permissions, background behavior, and API-level assumptions. Separate source-level observations from claims requiring physical-device testing.

### GitHub Copilot Free — bounded implementation

Use only after a reviewed issue is created from accepted findings. Implement one issue at a time, keep the diff minimal, add/update tests, and do not merge. Do not assign broad instructions such as "finish the whole app".

## Review record template

For every external review, record: provider/model and date; exact commit SHA reviewed; files supplied; findings with severity and evidence; accepted/rejected rationale; tests added; CI run URL; device-validation status.

## Direct API automation status

### Gemini Free

- Repository Actions secret `GEMINI_API_KEY` was created; its value is never stored in the repository.
- `.github/workflows/ai-review-packet.yml` is a manual workflow using `gemini-3.6-flash`.
- `smoke` mode sends only a connectivity prompt and no source code.
- `review` mode sends a bounded source snapshot (up to 100,000 characters) for static analysis and must be selected deliberately.
- The workflow is on this integration branch and has not yet been executed. Do not call it validated until a successful Actions run exists.
- The key was provisioned on the Free tier without enabling billing. Availability and quotas can change; no paid features are intended.

### GitHub Copilot Free

- Copilot Free was confirmed active in account settings.
- It is a human-assisted coding tool in supported GitHub/development surfaces, not a generic API callable by this Actions workflow.
- Respect Free-plan usage limits.

### Validation and data policy

AI reports are advisory static analysis, not proof of correctness. Verify findings with source inspection and tests. Do not transmit private data or secrets. Physical validation on the Xiaomi TV Box remains separate and pending.
