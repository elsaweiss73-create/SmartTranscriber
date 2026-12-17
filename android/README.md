# Morin Keyboard — Android

> This file preserves the stable 0.2.0 and historical 0.3.0 documentation below. For the current experimental branch, read the 0.4.0 section at the end. Only the experimental branch adds Internet permission for the one-time model download.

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

## Experimental branch morin-keyboard-local-model (0.3.0-experimental)

This branch adds an optional native ARM64 CPU-only llama.cpp GGUF inference runtime. It does **not** replace the verified 0.2.0 branch. The pinned upstream revision is `26c4f74c721af944961d61e71f27a9ad41021027`; see official Android build docs: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md. CI fetches it to `android/external/llama.cpp`; local developers must clone and check out that exact revision there. Native build requires NDK 27.2.12479018 and CMake 3.22.1 as well as the existing Android SDK. Keep upstream license in packaged assets. The APK does not include model weights.

Setup imports a user-selected local GGUF file, up to 1,900 MiB, into private no-backup storage. No download is initiated by the application. Use a trusted, licensed, compatible model. A promising Hebrew-specific model is DictaLM 3.0 1.7B Instruct (https://huggingface.co/dicta-il/DictaLM-3.0-1.7B-Instruct); community GGUF conversion: https://huggingface.co/Aminadaven/DictaLM-3.0-1.7B-Instruct-GGUF. This conversion has not been tested here and is not bundled. Extra disk space is needed to import a copy.

After importing the model, dictate and tap AI in the preview. The separate private Android service process performs native inference only on the active requested draft. Requests are bounded to 1,000 characters, 1,536 context tokens, 384 generated tokens, 45-second native limit and available-memory preflight. User may cancel; focus/field changes lose pending drafts and cancel requests. The regular correction remains a fallback on failure. Candidate output must pass a conservative edit-distance/number preservation guard and is never inserted without approval. No raw audio, networking or passive capture. Native process/OOM, actual model compatibility, Hebrew accuracy, performance, memory use and cancellation are not yet verified on a real phone.

This is an experimental integration, not a completed semantic feature: a real loaded Hebrew GGUF inference test and on-device UX tests are required before promoting it to primary release. The statistical and rule-only 0.2.0 remains the recommended installed version meanwhile.

Experimental revision: package id `il.morin.keyboard.experimental`; label Morin Keyboard AI (Experiment). Installs beside stable Morin Keyboard and has separate storage/learning. Choose the experimental keyboard explicitly to test. The optional semantic request also includes up to 600 characters of the already-consented temporary context; the model is instructed to correct only the draft, and the guard compares the draft. It does not persist this context. The stable 0.2.0 remains the normal keyboard.


## Experimental branch 0.4.0 — built-in model installer

The app installs the highest-scoring pinned public quantized model that fits conservative memory and spare-storage requirements. Qwen3 1.7B Q4_K_M (1,282,439,264 bytes) is preferred after the hybrid benchmark (11/14 exact versus 9/14 rule-only); DictaLM 3.0 1.7B Instruct Q4_K_M (1,107,404,704 bytes, 10/14) is an automatic lower-resource alternative. Qwen3 0.6B did not improve the baseline and is excluded from selection. These are synthetic host results, not phone accuracy; unsupported devices retain standard correction. No need to locate, import, convert or configure a GGUF manually. Open Morin Keyboard AI, enable/select the keyboard, grant microphone access, and tap the recommended model installation. Review the displayed download size and choose Wi-Fi (default) or explicitly authorize mobile data. Keep the app open, reopen setup or activate the keyboard after the Android download completes, so the file is verified and promoted to internal private storage. The app checks the GGUF header, exact byte count and SHA-256 identifier before an atomic rename. The model can be removed without deleting learned corrections.

The application label and package remain experimental; the 0.3.0 installation can be updated in place without affecting stable 0.2.0. A small model is not guaranteed to work on every device; ARM64, available RAM, temporary storage (approximately twice the model size plus 128 MiB) and on-device speech availability matter. Automatic AI is enabled by default for normal approved dictation when a verified model is installed; the ordinary correction remains usable immediately, and only tapping Insert commits text. Disable automatic AI in setup if undesired. Private/sensitive fields do not invoke it. Voice recognition is separate from the language model.

- The model licenses are Apache-2.0. Original model cards and pinned quantized source revisions/hashes are documented in the catalog and benchmark candidates. The runtime is llama.cpp; its LICENSE is included in APK assets. Model weights are downloaded directly from the pinned public source, not redistributed inside the APK.
- Internet permission is for model download only; there is no Morin server, paid API or text upload. The separate opt-in system speech provider can use cloud recognition. Do not describe the entire APK as permission-free or universally offline before installing a compatible speech provider/pack and model.
- Local Java checks include model selection, hash/length/magic verification, corrupt input, cancellation, semantic numeric/negation/Latin word preservation, ordinary and adaptive corrections.
- Reproducible real-file inference test: `.github/workflows/morin-model-benchmark.yml`, `tests/semantic_bench/run_host.py` and `cases.json`. It uses a Linux CI host and native code shared with Android; small synthetic exact-match results are not real-device or comprehensive linguistic validation.
- Follow `Chat History/Device validation checklist.md` before promoting the AI branch to production. Report model refusal/unavailability honestly; an unchanged ordinary-correction fallback is not proof of the model generating a good answer.
