# SmartTranscriber

A Hebrew-first transcription workbench with a reviewable contextual correction layer.

## Current MVP
- Browser speech recognition when the browser supports the Web Speech API.
- Manual paste/edit fallback when speech recognition is unavailable (including many Firefox configurations).
- Separate raw and corrected text; the raw transcript is never overwritten.
- Narrow contextual rules for likely transcription confusions (for example, "מוריד" → "מורין" only in selected address-like contexts).
- User-managed phrase/word dictionary saved in localStorage on this device.
- Copy corrected output and clear the workspace.

## Run
Open through HTTPS or localhost. Microphone access requires a secure context and browser support.

## Important architecture boundary
The browser speech API performs speech recognition; this project adds a correction/review layer after recognition. It does not yet call an AI model. Do not put an AI provider secret/API key in browser JavaScript. The next integration should be a small server endpoint that receives text and returns suggested corrections, with secrets stored server-side.

## Known limitations
- Web Speech API support varies by browser and device. Firefox may not expose it.
- Context rules are deliberately conservative and are not a substitute for an LLM-based language understanding layer.
- The personal dictionary is local to this browser/device and is not synchronized.
