# Security and Privacy Baseline

**Security is a release requirement, not a later enhancement.**

## Threat model

Protect users against malicious or compromised dependencies, unauthorized access to local data, account/session leakage, tampered updates, insecure network traffic, supply-chain compromise, and accidental damage to the host TV operating system.

## Mandatory controls

### Secrets and credentials
- Never commit API keys, passwords, signing keys, tokens, private certificates, or personal data.
- Use platform secret stores or managed CI secrets.
- Rotate exposed credentials immediately and remove them from active use; deleting a visible file alone does not invalidate a leaked secret.

### Data minimization
- Collect only data required for a clearly described feature.
- Prefer local processing and local preferences.
- Explain permissions at the point of use; deny-by-default.
- Provide user controls for account data, sync, and deletion where accounts are implemented.
- Do not transmit viewing history, device identifiers, or home-device data without explicit purpose and consent.

### Network and backend
- Use TLS with normal certificate validation.
- Do not disable hostname or certificate checks.
- Authenticate and authorize every sensitive server operation.
- Apply rate limits, input validation, bounded payloads, and abuse monitoring.
- Keep development, staging, and production environments separate.

### Dependencies and build
- Pin and review dependencies; track licenses and known vulnerabilities.
- Generate an SBOM for release artifacts.
- Use reproducible or verifiable builds where feasible.
- Protect CI workflows with least-privilege tokens and reviewed changes.
- Never execute downloaded code or APKs without integrity and provenance checks.

### Updates and signing
- Sign release artifacts and verify signatures before installation/update.
- Protect signing keys outside the repository.
- Use authenticated update metadata and integrity hashes.
- Support rollback or recovery from failed updates.
- Publish release notes and supported-device information.

### TV OS safety
- Do not instruct users to remove, disable, or modify essential Google TV/Xiaomi/system packages.
- Do not require root, bootloader unlocking, or firmware replacement for baseline launcher operation.
- Do not bundle modified, cracked, or untrusted APKs.
- Request only the permissions necessary for the feature.

## Security reporting

Do not publish exploitable vulnerabilities, credentials, or private user data in public issues. Use the repository owner's private security reporting channel or GitHub's private vulnerability reporting if enabled. If no private channel is configured, contact the maintainer privately before disclosing details publicly.

## Release gate

A release must not be called secure or production-ready until dependency review, secret scanning, permission review, update-integrity validation, and platform-specific security testing have evidence recorded.
