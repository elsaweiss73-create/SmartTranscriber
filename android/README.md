# Morin Keyboard — Android 0.1.0
The product name is Morin Keyboard, an Android system keyboard, not a web dictation page. The existing web SmartTranscriber remains intact.

## What this alpha implements
- Standard Android input method (IME), with original Hebrew and English letter layouts, spaces, punctuation, numeric/symbol and Hebrew niqqud keys, selection deletion, input action and a language toggle.
- Voice dictation activated and stopped explicitly in the keyboard, with a short multi-utterance session, partial preview, raw/corrected choice and insertion only when the user taps Insert.
- On-device Android speech recognition when available (Android 12+). Optional Android system provider fallback, off by default: it may process speech in the cloud. No paid API, no service operated by this app, no INTERNET permission, no secret key. Hebrew model availability is device/provider dependent; it is not promised.
- Local conservative correction rules derived from the original prototype, app identity and optional text in the active input field. Explicitly copy conversation text and tap Context to use up to 3,000 characters in memory for the next dictation. A keyboard cannot automatically read another app's whole chat history.
- Exact phrase personal dictionary, with app-specific explicit learning from an edited, selected sentence. Global rules entered in setup. Stored locally and encrypted with an Android Keystore key. Clear dictionary command.
- Request provider punctuation where supported, add conservative sentence endings and experimental pauses based on recognition callbacks. Raw text remains available separately. Manually type niqqud or enable the optional vocalized form of Morin.
- No dictation or personalization in password fields. No context/dictionary learning in fields marked no-personalized-learning; the user can disable field context globally. No accessibility or background monitoring. No automatic message sending.

## Setup on Android
Install the signed APK. Open Morin Keyboard, enable and select the input method, grant microphone permission. If no on-device service or Hebrew pack is available, either install a supported local language pack or explicitly enable the system speech fallback. Dictate, stop, inspect and insert. For learning: correct the inserted sentence, select the entire corrected sentence, tap Learn. For a permanent rule independently of the current app, use the setup screen.

## Limits
This is a first native alpha, not a Gboard-equivalent finished product. Rules and pause cues are heuristics, not a semantic LLM, and recognition accuracy, pauses, field behavior and device-specific permission behavior need testing. Automatic full-chat history access, robust self-correction removal, contextual ASR biasing, automatic Hebrew-wide niqqud, multilingual language detection, swipe typing, autocorrect predictions and a free fully local model are roadmap work. The original text is maintained in the preview so ambiguous wording can be checked. Do not claim a full AI semantic model or validated device compatibility.

## Build
JDK 17; Android SDK 35; Gradle 8.9. Run `gradle -p android :app:assembleRelease`. CI runs pure Java correction tests and builds release unsigned + debug test APK. A release APK must be signed using the same owner-controlled private key for future updates; never commit the key or password. Public CI receives no signing secrets.
