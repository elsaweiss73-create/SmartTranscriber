# Reference oracle diagnostic for version 0.4.0

For each input in the 71-case challenge, run the real CorrectionEngine and feed every prewritten acceptable target through the production SemanticGuard.validateContextual. An oracle failure means the guard rejects the proposed target or its returned text no longer matches any reference. This is not a test of model generation; it isolates a deterministic bottleneck. Exact-reference score does not capture all acceptable rewrites.

From repository root, compile and run:
```bash
mkdir -p /tmp/morin-audit
javac -encoding UTF-8 -d /tmp/morin-audit android/app/src/main/java/il/morin/keyboard/{CorrectionEngine,SemanticGuard,ContextAlternatives}.java tests/guard_audit/GuardOracle.java
python3 tests/guard_audit/audit.py /tmp/morin-audit /tmp/morin-audit-report.json
```
Local actual run used Java 21 compiler module via `java -m jdk.compiler/com.sun.tools.javac.Main` (javac executable absent), same Java production sources; compiling with --release 17 locally failed due missing platform symbols, normal JDK 17 compile is done by CI. See result JSON, exact count and individual proposals; distinguish this from model output and Android testing.
