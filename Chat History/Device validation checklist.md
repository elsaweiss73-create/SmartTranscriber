# Physical Android validation — Morin Keyboard

Status: pending; these checks have not been recorded as passed. Use a test field with invented text, not credentials or private messages.

## Stable 0.2.0
1. Install signed 0.2.0 **without uninstalling** 0.1.0. Enable/select IME if needed. Confirm existing manual dictionary entries still appear and apply.
2. Enable adaptive learning in setup. Dictate a short sentence in Hebrew with voice recognition; inspect raw and corrected preview. Edit a word with preview keys (tap position, backspace, type replacement). Insert. Repeat the same correction twice in the same context. Restart the keyboard process and verify a later draft is corrected in that context.
3. Check a different app and a different nearby context: learned contextual correction should not apply incorrectly. Confirm ordinary typing does not increase accepted dictation count. Confirm private mode, password fields, and no-personalized-learning fields prevent learning. Test clear-adaptive-memory and clear-manual-dictionary separately.
4. Test RTL editing cursor, line wrap, multi-utterance dictation, mic stop, fallback speech not enabled by default, offline Hebrew recognition and switching apps mid-dictation. If offline Hebrew ASR is unavailable, record device/provider and permission details rather than assume a keyboard bug.
5. Record device model, Android version, observed behavior, version, reproduction steps, and outcome. No actual private text in screenshots or logs.

## Experimental 0.3.0 only after build verification
1. Install the separately identified package il.morin.keyboard.experimental only when explicitly labeled experimental and signed. It can coexist with stable 0.2.0; use the keyboard switcher to return to stable without uninstalling either.
2. Import a trusted, licensed, compact Hebrew-capable GGUF model from local storage with adequate free space. Record source/version/quantization, size, hash, and license. Do not include private file contents in Git.
3. Check ordinary correction still works with no GGUF model. Load a synthetic Hebrew transcript and press AI. Compare raw/ordinary/AI suggestions, elapsed time, model process memory, battery and stability. Do not use real conversations in benchmark logs.
4. Verify cancellation, field switching, private mode, low-memory fallback, removal of model, failed/corrupted import preserving previous valid file, and number preservation. Model output should never auto-insert.
5. Test language accuracy using diverse Hebrew text, named entities, deliberately ambiguous sentences, and punctuation/niqqud. Quantify edit accuracy and false changes. A successful build does not establish model quality.
6. Only promote after successful build and real-device tests. Keep model optional and use safe deterministic fallback when unsupported.


## Experimental 0.4.0 — automatic installation and inference

1. Install the signed 0.4.0 over the experimental 0.3.0 only; do not uninstall stable. Confirm separate keyboard labels and app IDs. Record Android version, architecture, RAM, free storage, model recommendation and installed APK version.
2. Tap recommended installation. Verify name and size, Wi-Fi-only default, explicit mobile-data confirmation and safe dismissal. Start download, background/close the app and reopen. Check resumable system progress and private verification. Test cancellation/retry, insufficient storage, disabled network, failed download, deletion and reinstall. Verify no unapproved model is used.
3. Confirm success status; switch to flight mode (ensure an offline speech provider is installed/configured separately) and dictate invented short Hebrew, English and Hebrew-English mixed sentences. Record normal/AI suggestions, time to first useful result, and whether the correct result can be inserted immediately while AI is processing. Check at least twenty varied synthetic sentences, including quoted negation, numbers, names and user-specific terms.
4. Test automatic AI toggle, explicitly start/cancel AI, app/field change during inference, removal during inference, simultaneous editing, long input, low-memory fallback, Android process restart, raw preview, explicit user approval, and private mode. Do not grant a language model access to password fields, clipboard or full conversation history without explicit consent. No draft text should be sent by the app.
5. Record peak process memory, response latency, battery use and any crashes, plus per-case exact match and undesired word changes. Host CI is not a substitute for the intended phone. Only promote after meaningful preservation and correction accuracy, no crashes or data-loss regressions, and acceptable device performance.
