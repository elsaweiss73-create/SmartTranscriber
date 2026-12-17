# 2026-12-17 — Experiment: offline semantic correction

Avi's direction: continue engineering rather than wait for the dictionary to fill; preserve work, chats and technical notes in Git. 0.2.0 was built, signed and saved first; see the prior dated record. To avoid destabilizing that build, a separate `morin-keyboard-local-model` branch was created, based on 0.2.0 release documentation commit `b224cab3c18de7c72d6eb526a3699e4544814e54`.

## Implementation

- Runtime: llama.cpp pinned at upstream commit `26c4f74c721af944961d61e71f27a9ad41021027`. CPU-only arm64 native build with Android NDK, upstream license copied into assets at build time. No GGUF model included in APK or downloaded without user selection.
- `semantic.cpp`/CMake: byte-array JNI avoids modified UTF-8, uses the model's built-in chat template, bounded context/output, greedy sampler, cancellation and deadline callbacks. Explicit cleanup of batch/sampler/context/model. Logs suppressed to avoid leaking text.
- `SemanticModelFile`: user-selected local GGUF import, magic/header size check, file-size/free-storage limit, private no-backup atomic rename. No public storage permissions, no Internet.
- `LocalSemanticService`: separate private app process to avoid running native model in IME process. Memory preflight, single request, asynchronous service; best-effort native cancellation and bounded wait.
- `SemanticClient`: frame request tied to preview/input field; cancellation on navigation/clear, no stale output inserted.
- `SemanticGuard`: conservative bounded word-edit distance, number preservation, reject explanations/control markers and unfinished reasoning; model output remains preview only. Seven new pure Java checks passed locally (66 total).
- `SetupActivity`: import/delete model and status; `MorinInputService`: explicit AI button and normal rule/statistical fallback. Branch version 0.3.0-experimental, versionCode 3.

## Important limits

Actual local semantic inference has not yet run against a Hebrew model on the user's Android device. CI native compilation is required first. Do not claim a working pretrained model or deliver an experimental package as production before verification. No model weights were downloaded or installed. A trusted compact Hebrew GGUF test model and device-specific RAM/storage/latency/battery evaluation remain necessary. Comprehensive niqqud, independent offline speech recognition, full self-correction and keyboard prediction are separate open tasks. No API fees or hosting purchased.
