## 1. Add parallel verification

- [x] 1.1 Add manual and scheduled default-branch verification with independent core and viewer jobs at the event SHA.
- [x] 1.2 Capture timings, summaries and per-scope diagnostic artifacts on success and failure.
- [x] 1.3 Document reproduction and comparison with existing CI, preserving current workflows, scripts and check requirements.

## 2. Check behavior

- [x] 2.1 Validate workflow syntax, scope isolation, viewer failure reporting and local verification at a revision with existing CI results.
- [ ] 2.2 Demonstrate one hosted manual run and one scheduled run and record the same-revision comparisons.

## Archive exception — 2026-12-31

Task 2.2 remains unchecked with maintainer approval to archive.
The [manual run](https://github.com/apache/causeway/actions/runs/52922273799) passed both scopes and the [same-revision comparisons](manual-tests.md) were completed.
The scheduled trigger, its artifacts and the corresponding comparison were not checked before archive.
