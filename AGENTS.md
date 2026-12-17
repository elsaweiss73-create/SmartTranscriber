# Morin Keyboard project working instructions (technical)

- Before continuing, read `README-MORIN-KEYBOARD.md`, `android/README.md`, and the latest relevant dated records in `Chat History/`.
- Continue from the correct branch; do not recreate the project. Keep unrelated SmartTranscriber web work intact.
- At each completed or paused development milestone, commit the code, tests, technical conversation, design decisions, changes, limitations, remaining tasks, CI results, and deployment/release verification in `Chat History/`. Document the exact tested version/commit. Include relevant user-facing conversation verbatim when available, or label a summary as such.
- Keep sensitive personal information, API credentials, release keystore and passwords out of the repository. This repository may be public. Keep private full conversation exports and signing material only in owner-controlled private storage.
- Preserve app id, signing identity, and encrypted learning during updates; increase versionCode for new release. Never claim an unbuilt artifact is a signed installable version.
- User's engineering goal: standalone, free Android Hebrew-first AI keyboard that learns locally, preserves context, corrects transcription and punctuation, handles niqqud and self-corrections, and protects private fields. Do not add paid API/hosting or cloud inference without explicit user approval.
- Prefer opt-in approved-text learning and explicit preview/review controls; exclude private/sensitive fields. No passive keystroke capture, background microphone, automatic chat-history scraping, or automatic message sending.
- Test rules and models locally, run Android CI, verify actual APK signature against prior release, then record physical-device tests separately. When a session must pause, leave a precise next-step checkpoint.
