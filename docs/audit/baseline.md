# Baseline: Quick Settings, 2026-12-23 (sixth round)

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 126 pass | 129 pass |
| Android lint (debug) | 0 errors, 1 warning ("newer version available") | the same |
| gitleaks, full history | no leaks | |
| zizmor (workflows) | traced, see Q-14 | |
| Semgrep, OSV-Scanner | not run: blocked in this session | |

# Baseline: Quick Settings, 2026-12-23 (fifth round)

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 115 pass | 126 pass |
| Android lint (debug) | 0 errors, 2 warnings ("newer version available") | 0 errors, 1 warning |
| gitleaks, full history | no leaks | |
| zizmor (workflows) | traced, nothing reachable | |
| OSV-Scanner | not run: its service is blocked in this session | |

# Baseline: Quick Settings, 2026-12-23

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 100 pass | 103 pass |
| Android lint (debug and release) | 0 errors, 2 warnings ("newer version available") | the same |
| Script tests | 36 pass | 36 pass |
| gitleaks, git history (44 commits, shallow copy) | no leaks | |
| zizmor (workflows) | 25 findings | see Q-12, Q-14 |
| Semgrep (Kotlin, Android and workflow rules) | 28 leads, none a finding beyond Q-14 | |
| OSV-Scanner | not run: its service is blocked in this session | |

## Fourth audit, the same day

| Gate | Baseline | Final |
| --- | --- | --- |
| Unit tests | 103 pass | 115 pass |
| Android lint (debug) | 0 errors, 2 warnings | the same |
