# GitHub Copilot Instructions (Android)

These rules are mandatory. Do not ignore them.

## company-sdk-usage

- Use the company SDK for all platform-related operations.
- Do NOT call Android framework APIs directly when a company SDK equivalent exists.
- Follow the SDK initialization order exactly. Do not reorder.
- Do NOT copy SDK internal code into the app.
- Handle SDK errors explicitly. Do not swallow exceptions.
- If SDK usage is unclear, stop and ask for clarification.

See .claude/skills/company-sdk-usage/SKILL.md for details.

---

## system-app-constraints

- This project contains system / priv-app components.
- Do NOT add new permissions without explicit approval.
- Do NOT mark components as `exported=true` unless explicitly required.
- Do NOT use hidden APIs or `@SystemApi` without justification.
- Do NOT modify signing configs, platform keys, or sharedUserId.
- Do NOT bypass framework responsibilities in the app layer.

See .claude/skills/system-app-constraints/SKILL.md for details.

---

## android-security-review

- Assume attacker-controlled inputs by default.
- Validate all Intents, Bundles, and IPC inputs.
- Protect all exported components with permissions.
- Do NOT log sensitive data or identifiers.
- Use Android Keystore for secrets. Do NOT hardcode secrets.
- Do NOT enable debuggable or test-only code in production.

All changes must pass a security review.

See .claude/skills/android-security-review/SKILL.md for details.
