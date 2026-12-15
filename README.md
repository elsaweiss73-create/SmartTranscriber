# SmartTranscriber

Hebrew-first transcription workbench with a reviewable correction layer and optional server-side AI correction.

## Features
- Browser speech recognition where supported.
- Manual paste/edit fallback when speech recognition is unavailable.
- Separate raw and corrected transcript; raw text is never overwritten.
- Local personal dictionary with contextual phrase matching.
- Optional AI correction through the OpenAI Responses API.
- API key stays on the server and is never sent to browser JavaScript.
- Basic per-IP request throttling and input length limits.

## Run locally
1. Install Node.js 20 or newer.
2. Run `npm install`.
3. Set `OPENAI_API_KEY` in the server environment.
4. Optionally set `OPENAI_MODEL` (default: `gpt-6.3-astra`).
5. Run `npm start` and open `http://localhost:3000`.

Without `OPENAI_API_KEY`, the local dictionary correction still works, while the AI button reports that the server key is not configured.

## Deploy on Render
The repository includes `render.yaml`. Create a Blueprint from this repository, then add `OPENAI_API_KEY` in the service's Environment settings. Do not commit API keys to GitHub. The service health endpoint is `/api/health`.

## Notes
- The Web Speech API is browser-dependent; Firefox may not support it. Manual text input remains available.
- The AI correction layer only suggests corrections and preserves the original transcript. Review the result before copying.
- The personal dictionary is stored in localStorage on the current browser/device and is sent with a correction request to improve contextual spelling.
