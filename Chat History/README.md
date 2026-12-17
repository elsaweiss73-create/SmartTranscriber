# Morin Keyboard development history
Read the latest dated development notes and android/README.md before changing the project. Keep new technical conversation records, implementation decisions, versioned milestones, tests, bugs, CI links and artifact verification status in this directory. Preserve relevant user/assistant exchanges where available. Do not commit private keys, passwords, access tokens, private user data, unrelated conversations or unredacted sensitive screenshots to a Git repository; use private user-controlled storage for those.

## Checkpoints

- Stable development branch `morin-keyboard-android`: signed 0.2.0 source commit e0e026d7ab366ff91ccd5906f9204fa34bbfcdb5, CI run [49948918405](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49948918405).
- Experimental branch [morin-keyboard-local-model](https://github.com/elsaweiss73-create/SmartTranscriber/tree/morin-keyboard-local-model): optional native GGUF runtime source commit ca2b8a2abb0cdeeb776cc9c4fb39d4c1e2c2dbbe, CI [49950298981](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49950298981). Do not install or merge until native build and model/device checks pass. Read its dated technical record.

### Latest experimental checkpoint
- 0.3.0-experimental: separate app id `il.morin.keyboard.experimental`, source b289e3cba401833928039a454179e136d70a2e7f, verified native CI [49951045163](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49951045163), 68 logic checks passed. Signed `Morin-Keyboard-AI-0.3.0-experimental.apk` saved privately. The native library is included; no GGUF model weights. Real-device and model tests remain pending; consult the experimental branch's latest dated record before continuing.
