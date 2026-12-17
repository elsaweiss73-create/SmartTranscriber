# Synthetic local-model evaluation
Use the experimental UI (or later automated local inference harness) to record one output per case in cases.json, along with elapsed latency and tested model's hash/revision/quantization. Store results JSONL with one object per line, e.g. `{"id":"punct-question","output":"מה שלומך היום?","latency_ms":1234}`.
Run `python3 tests/semantic_bench/evaluate.py results.jsonl`.
This is an initial regression fixture, not representative corpus evaluation. Exact-match is strict; assess alternative correct outputs manually; inspect all false word changes and compare unchanged/raw vs regular rules vs model. Self-correction cases intentionally stress currently incomplete functionality. Only synthetic text used. No API or paid component.
