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

## First experimental CI result and next revision

Native build CI [49950298981](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49950298981), source ca2b8a2abb0cdeeb776cc9c4fb39d4c1e2c2dbbe, completed successfully. This validates compilation, Java tests and Android native packaging only; no Hebrew GGUF was loaded on a physical phone.

To allow safe side-by-side testing, change experimental APK application id to `il.morin.keyboard.experimental` and label it "Morin Keyboard AI (Experiment)"; primary `il.morin.keyboard` remains untouched. The experimental app starts with separate learning storage. The native model can use up to 600 characters of consented temporary editing/copy context on explicit AI request; the original draft alone is used for output validation. Strengthen numeric token preservation (separate numbers and decimal boundaries); 9 semantic guard tests now pass, 68 total local checks. A fresh CI build is required for these changes.

## Benchmark preparation
Created `tests/semantic_bench/`: 14 synthetic Hebrew/mixed-language/English cases covering context, names, punctuation, ambiguity, numeric preservation, and self-correction; offline JSONL scoring script reports exact-match, reference word edit rate, preservation errors and median latency. A dry run using fixture references produced 14/14 and zero word edit errors; this tests the scorer, not real model accuracy. Run actual results on a compatible device/model before promotion.

## Verified experimental build checkpoint

- Source: `b289e3cba401833928039a454179e136d70a2e7f`; CI [49951045163](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49951045163) **successful** including all 68 Java tests, native ARM64 build, APK staging and artifact upload.
- Verified ZIP SHA-256 `ae01636621f2b6bc889833a25aaca57d6b69d029ee4d28a4fac60088a193cf60`; both APK checksums match CI.
- Release `Morin-Keyboard-AI-0.3.0-experimental.apk`, 6,914,849 bytes; SHA-256 `a87e052ca5f88e7a65cee908a340ee15b807269113930259019aaca6bd29b68d`. Stored in private project Library. Signature v1/v2/v3 verified; certificate matches the stable release.
- Parsed compiled manifests: stable package `il.morin.keyboard` v2; experimental package `il.morin.keyboard.experimental` v3; both declare RECORD_AUDIO only, no INTERNET. Native library `lib/arm64-v8a/libmorin_semantic.so` and upstream license present.
- The experimental app installs separately; no shared dictionary or model storage with stable. It has no model weights. No physical install, model import, inference-quality, latency, battery, runtime or memory-pressure verification yet. Stable 0.2.0 stays recommended.
- Next: run benchmark with a trusted Hebrew-capable quantized GGUF and verify on the intended phone before merging; device test checklist and synthetic benchmark already committed. Improve automatic multi-edit learning, spoken self-correction, Hebrew diacritization and offline ASR support in subsequent stages. Do not label the overall product complete until remaining functional and device checks pass.
