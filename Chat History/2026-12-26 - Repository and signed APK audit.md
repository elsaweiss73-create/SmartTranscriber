# Repository and signed APK audit — 2026-12-26 (Israel time)

Scope: requested current status check, not a new implementation or product release. This is a technical summary; no private chat, secrets, or personal data included.

## Verified source and artifacts
- Repository: `elsaweiss73-create/SmartTranscriber`; Android AI branch `morin-keyboard-local-model`, pre-audit HEAD `443333048fb1b467ad1749084e9e74f0829ea820` (2026-12-18 22:41:44 UTC).
- Android build commit `d98d4ee0297de4465424cc7cdf4667466536239d`, successful [build run](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49972523551) and local correction test step. All 30 tracked Android files were compared by Git blob SHA between build commit and pre-audit HEAD: no additions, deletions, or changes.
- Owner's private storage contains signed 0.2.0 stable and 0.3.0 / 0.4.0 experimental APKs. Independently downloaded the latter two authorized artifacts, verified ZIP CRCs, APK Signature Scheme v2 signed-data signatures and recomputed signed content digests; both use the same signing certificate SHA-256 `6d25bd1579cb6aef17302fc79d2dcfc251ddc612917dea06515a5633a1878f62`. Both contain ARM64 native inference library. 0.4.0: 6,931,233 bytes, SHA-256 `d331260512ada4557d6db82be8e18e78439d2549086c275aad49086383ea6717`. This audit does not simulate Android's installer or confirm physical-device behavior. No public GitHub releases; CI artifact expiration is 2026-12-31. Private saved release is independent of that expiry.
- 0.4.0 source package id `il.morin.keyboard.experimental`, versionCode 4, versionName 0.4.0-model-install. Model weights not bundled: one-time Qwen3 1.7B (~1.28 GB) or DictaLM 3.0 1.7B (~1.11 GB) install, conditional on RAM/storage. Device readiness remains unverified.

## Quality and cloud checkpoint
- [71-case challenge](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/50076594430): all four jobs succeeded; rule baseline 15/71 exact, guarded Qwen 15/71, guarded DictaLM 17/71; strict curated-reference scores, not general speech accuracy. Raw Qwen 16/71, DictaLM 22/71. Guard oracle rejects prewritten correct targets in 41/71 cases; false-positive name substitution documented in prior audit. No production promotion.
- Archived free OpenRouter test: Nemotron Lightning 24 successful synthetic replies, 9 exact and 14 lexical, one preservation regression. Larger model test interrupted after one successful reply, not enough to judge. Verified failed [resume run](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/50403460055): offline checkpoint succeeds; log explicitly states missing OPENROUTER_API_KEY Actions secret; no inference sent. No key read or written during this audit.
- Translation capability is not verified in the current Android implementation; no claim of finished multilingual translation. Full spoken self-repair, semantic correction quality, Hebrew ASR and Galaxy device latency remain pending.

## Recommended next work
1. Fix ambiguous unconditional name replacement and review-tier guard; keep explicit approval and semantic preservation.
2. Retest on independent held-out examples; add self-repair, punctuation, mixed-language, and intentional repetition cases. Run CI.
3. If authorized, resume free synthetic cloud comparison using a properly configured private Actions secret and bounded ledger; verify before selecting any model or enabling a remote application path. No paid service or user data transmission.
4. Run physical-device checklist, including install/upgrade, model loading, speech recognition, memory, latency, stability, learning, privacy. Build and sign new APK only after version increment and successful tests.
No application source, existing APK, key, model or deployment changed by this audit.
