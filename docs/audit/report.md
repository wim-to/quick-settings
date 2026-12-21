Second audit of Quick Settings, 2026-12-22 (the first was on 2026-12-04). Areas: bugs, every screen, architecture, data and account security, performance, gaps in functionality.

# Counts

| Severity | Found | Fixed | Won't fix |
| --- | --- | --- | --- |
| Critical | 0 | 0 | 0 |
| High | 1 | 1 | 0 |
| Medium | 5 | 5 | 0 |
| Low | 8 | 7 | 1 |

The findings with their status are in `docs/audit/findings.md`. Q-5 (a short blocking read at the
start) stays as designed.

# Visual pass

125 rendered screenshots before and after (every popup, tune sheet and page; light, dark, German at
200% text, Dutch landscape, tablet). Rendered on the JVM, not on a phone.

# Checked and sound

- Gitleaks on the full history: nothing. OSV scan of the 118 libraries in the release: nothing.
- No account, no sync and no internet permission, so nothing can leak between accounts or devices;
  the backup holds only `backed_up_settings`.
- Writes are read-modify-write inside one DataStore edit, so quick changes don't overwrite each other.
- Exported parts, PendingIntents, hostname validation, and every string in six languages.

# Residual risks

The unlock prompt, the volume keys and the notifications need a real phone (`docs/testing.md`, "Manual").

# Gates

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 92 pass | 100 pass |
| Lint | 0 errors, 5 version warnings | 0 errors, 5 version warnings |
| Script tests | 36 pass | 36 pass (untouched) |
