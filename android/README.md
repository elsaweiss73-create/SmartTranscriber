# Morin Keyboard — Android 0.2.0

Morin Keyboard is a standalone Android system keyboard. The inherited web SmartTranscriber is unchanged. There is no Morin server, paid API, INTERNET permission, or embedded secret.

## What's new in 0.2.0

- **Adaptive local language model:** after opting in, accepted dictations teach app-scoped word pairs and triples, and user-edited previews teach contextual replacements. Two agreeing confirmations are required. Competing evidence and context mismatches suppress a replacement. Recognition alternatives may be reranked only when repeated contextual evidence supports a small difference; the raw recognizer result remains reviewable.
- **Editable preview:** dictate, tap "ערוך", use the keyboard keys to correct the preview, then insert. Insertion approves learning; abandoning the preview does not. Manual dictionary learning remains available.
- **Encrypted memory:** the statistical model is separately encrypted with AES-256-GCM and an Android Keystore key, saved atomically in the app's no-backup directory. Disk I/O runs outside the input-method UI thread. The prior manual dictionary and its key alias are unchanged, so normal in-place upgrades with the same signer preserve it. Manual dictionary capacity increased from 500 to 10,000 rules. The adaptive model retains up to 16,000 recent language patterns and 4,000 contextual edit patterns; least recently used patterns are pruned. This is a bounded statistical memory, not a complete transcript archive.
- **Privacy:** learning is off by default and is enabled in settings. Learning uses approved dictation only, not passive keystrokes, other chats, audio, or background monitoring. App-declared private fields, passwords and other sensitive input types are excluded from personalization; obvious identifiers are also filtered. The private-mode button disables contextual access, learning and speech-provider cloud fallback. Settings allow disabling or clearing the adaptive model separately from the manual dictionary. Do not assume every sensitive sentence can be detected automatically.

## Existing capabilities

Hebrew and English key layouts, symbols and niqqud keys, selection deletion, language switch, explicitly activated voice dictation, raw/corrected preview, local correction rules, pause-based punctuation, optional vocalized form of Morin, and explicit global/ app-specific dictionary rules.

Android on-device speech recognition is used where available (Android 12+). The optional system provider fallback is disabled by default and can use cloud recognition according to that provider. Hebrew offline speech availability is device/provider dependent; it is not guaranteed. For the next dictation, the keyboard can use the current writable field and explicitly copied context (up to 3,000 characters). It cannot autonomously read other apps' full conversation histories.

## Installation and learning

Install the signed release APK as an update to 0.1.0, without uninstalling the old version. Open Morin Keyboard, enable and select it, grant microphone permission, and optionally enable local learning. If the device does not support offline dictation, install a supported speech language pack or explicitly enable the system provider fallback.

Dictate → stop → inspect raw/corrected preview → tap edit (optional) → insert. Use the private button to disable personalization for private text. Explicit correction learning: after insertion, manually edit the sentence in the target field, select that corrected sentence and tap Learn. This explicit manual route remains necessary for edits made outside the preview.

## Verification and remaining work

- Java correction, punctuation, adaptive-model, isolation, ambiguity, persistence, and filtering tests run in CI. They do not exercise an Android IME UI or Android Keystore.
- Required real-device validation: offline Hebrew ASR availability; microphone and stop/restart; editing cursor and RTL layout; learning after two confirmed edits; encrypted persistence across process death and in-place upgrade; delete and private-mode behavior; password/no-personalization flags; memory/latency during long use.
- Roadmap: a compact, pretrained fully local Hebrew-capable semantic model, comprehensive automatic Hebrew diacritization, robust multi-edit and spoken self-correction handling, speech recognition biasing or an independent offline ASR model, multilingual detection, swipe typing and predictions. 0.2.0 does not claim these features, automatic access to full chat history, or universal device support.

## Build

JDK 17; Android SDK 35; Gradle 8.9. Run `gradle -p android :app:assembleRelease`. CI compiles and runs Java tests then builds unsigned release + debug test APK. Sign the release with the same owner-controlled private key; never commit signing secrets. Public CI receives no signing keys.
