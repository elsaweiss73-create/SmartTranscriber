# Morin Keyboard development history
Read the latest dated development notes and android/README.md before changing the project. Keep new technical conversation records, implementation decisions, versioned milestones, tests, bugs, CI links and artifact verification status in this directory. Preserve relevant user/assistant exchanges where available. Do not commit private keys, passwords, access tokens, private user data, unrelated conversations or unredacted sensitive screenshots to a Git repository; use private user-controlled storage for those.

## Checkpoints

- Stable development branch `morin-keyboard-android`: signed 0.2.0 source commit e0e026d7ab366ff91ccd5906f9204fa34bbfcdb5, CI run [49948918405](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49948918405).
- Experimental branch [morin-keyboard-local-model](https://github.com/elsaweiss73-create/SmartTranscriber/tree/morin-keyboard-local-model): optional native GGUF runtime source commit ca2b8a2abb0cdeeb776cc9c4fb39d4c1e2c2dbbe, CI [49950298981](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49950298981). Do not install or merge until native build and model/device checks pass. Read its dated technical record.

### Latest experimental checkpoint
- 0.3.0-experimental: separate app id `il.morin.keyboard.experimental`, source b289e3cba401833928039a454179e136d70a2e7f, verified native CI [49951045163](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49951045163), 68 logic checks passed. Signed `Morin-Keyboard-AI-0.3.0-experimental.apk` saved privately. The native library is included; no GGUF model weights. Real-device and model tests remain pending; consult the experimental branch's latest dated record before continuing.

### 0.4.0-model-install checkpoint (model selection complete)

- Latest model selection source: `d98d4ee0297de4465424cc7cdf4667466536239d`, Android CI [49972523551](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49972523551). CI successful; signed APK and verification recorded in the dated technical record.
- Reproducible full hybrid benchmark: [49971772207](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49971772207). Actual pinned weights and host JNI engine tested: Qwen3 1.7B Q4_K_M 11/14; DictaLM 1.7B Q4_K_M 10/14; rule-only 9/14; tiny Qwen 9/14 (excluded). User no longer chooses/imports a GGUF manually; installer recommends the highest-scoring tested model fitting conservative device RAM/free-space criteria. Signed `Morin-Keyboard-AI-0.4.0-release.apk` saved privately, SHA-256 `d331260512ada4557d6db82be8e18e78439d2549086c275aad49086383ea6717`. Native phone testing remains pending.
- Read [the technical record](2026-12-17%20-%20Model%20installation%20development.md) and [the archived technical dialogue](2026-12-17%20-%20Model%20selection%20and%20automatic%20installation.html). Earlier conversations not available in the current context are not reconstructed. All public notes contain synthetic tests and technical project decisions only. Signing secrets are never committed.

- [Galaxy A07 test readiness](2026-12-17%20-%20Galaxy%20A07%20test%20readiness.html): ARM64 compatibility checked; 4GB RAM may be marginal, physical device validation still pending.

- [Hybrid local and remote inference proposal](2026-12-17%20-%20Hybrid%20local%20and%20remote%20inference%20proposal.html): optional server fallback after real-device measurements; consent and cost limits, no deployment yet.

- [Flagship Android and iOS compatibility](2026-12-17%20-%20Flagship%20Android%20and%20iOS%20compatibility.html): hardware comparison, CPU-only current runtime, larger model/accelerator and native iOS possibilities; no physical benchmarks yet.

- [Flagship throughput and Google ASR regression](2026-12-17%20-%20Flagship%20throughput%20and%20Google%20ASR%20regression.html): external model throughput, estimated latency and concrete context/repetition regression cases; no physical benchmark or code change.

- [Text correction benchmark review](2026-12-17%20-%20Text%20correction%20benchmark%20review.html): actual 14-case outcomes, three limitations, need for expanded independent language corpus and physical-device tests.

- [Language challenge corpus](2026-12-17%20-%20Language%20challenge%20corpus.html): 71 annotated harder text cases, both pinned models versus rule-only baseline; CI results pending; APK unchanged.

- [Guard oracle diagnostic](2026-12-17%20-%20Guard%20oracle%20diagnostic.html): actual local Java test; 15/71 rule-exact, 41 of 56 errors had all target proposals blocked; false-positive name substitution documented. Real-language model CI running separately.

- [Completed 71-case model benchmark](2026-12-17%20-%20Language%20challenge%20results.html): actual 142 inferences across both released models. Rule-only 15/71, Qwen 15/71, DictaLM 17/71 exact; all 8 observed-derived challenge cases failed exact. 0.4.0 is not language-quality approved. Raw model outputs, guarded corrections, digest verification and next steps recorded.

- [OpenRouter cloud-first proposal and synthetic benchmark](2026-12-17%20-%20OpenRouter%20cloud-first%20benchmark.html): user directs remote semantic inference as primary on weak devices; free candidates Gemma 4 31B and Nemotron 3.5 Lightning; 48-call comparison prepared, 5 offline unit checks passed; live key/results and app changes pending.

  - CI [50082810031](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/50082810031): 5 unit tests passed; live step stopped before inference because `OPENROUTER_API_KEY` Actions secret is missing. No live model score or charge.

- [OpenRouter key setup and copyable links](2026-12-17%20-%20OpenRouter%20key%20setup%20and%20copyable%20links.html): step-by-step free account key creation; GitHub encrypted Actions secret, no public key in code; user prefers copy buttons for links. No key received, no live test yet.

- [OpenRouter live benchmark and resume checkpoint](2026-12-19%20-%20OpenRouter%20live%20benchmark%20and%20interrupted%20run.html): 25 actual zero-cost replies, Gemma 31B/26B 429, Lightning 9/24 exact and 14/24 lexical, Ultra one case then environment policy block. Bounded continuation workflow and 2 offline checks added. Credential not committed, no APK change.

  - CI [50403460055](https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/50403460055) on `9487f5a`: both offline checkpoint/quota and partial summary tests passed; live stage explicitly failed before any inference because the Actions secret `OPENROUTER_API_KEY` was missing. No additional requests or cost. Resume after provisioning the secret; no APK change.
