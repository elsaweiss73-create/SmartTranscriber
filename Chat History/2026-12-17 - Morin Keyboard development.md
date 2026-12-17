# Morin Keyboard — development conversation and handoff

Date: 2026-12-17 (Asia/Jerusalem). Repository: SmartTranscriber, branch `morin-keyboard-android`. Project title: Morin keyboard. This technical record contains the user-visible messages from this development exchange and implementation notes; credentials, private signing material, and unrelated personal context are deliberately excluded. The repository may be public. A private complete chat export should be kept outside a public repository.

## Conversation

**Avi:** האם מבחינת פיתוח חסר משהו כי אמרת שזה גרסה אלפא ועדיין אין לה את כל ההיסטוריה אין לי בעיה עם הזמן יהיה לה היסטוריה בהקשר אם פיתחת את זה בצורה סגורה

**Morin:** אבי, בדקתי עכשיו את קוד המקור של Morin Keyboard 0.1.0. התשובה הכנה היא שעדיין נדרש פיתוח. לא מדובר רק בזמן הדרוש לצבירת היסטוריה.

המקלדת העצמאית בעברית ובאנגלית, ההכתבה הקולית, המילון האישי המוצפן ופעולה ללא API בתשלום מומשו. פיסוק, תיקון לפי הקשר וניקוד חלקיים. חסרים למידה אוטומטית מתיקונים, זיכרון היסטורי מצטבר ומודל שפה מקומי להבנת משמעות המשפט. בגרסה הראשונה הלמידה ידנית בלחיצה על למד, עם מגבלה של 500 תיקונים. המטרה היא למידה מתמשכת, הבנת הקשר, הבחנה בין טעות לביטוי מכוון, שימור הלמידה בשדרוג והיעדר עלויות. סיום הפיתוח הוא כאשר המקלדת יכולה להמשיך ללמוד ולהשתפר בלי לשנות קוד בכל פעם שהיא נתקלת בטעות חדשה. עדיין לא הגענו לשם.

**Avi:** אז תמשיכי ואל תפסיקי - לעבוד אגב היא בשביל לסיים אם בשביל לסיים את צריכה שאני אעביר את השיחה למצב וורק בבקשה תגידי

**Morin (progress):** אין צורך להעביר את השיחה למצב Work. אני ממשיכה מהקוד הקיים: קודם אשדרג את מנגנון הלמידה והזיכרון המקומי, אחר כך את התיקון לפי הקשר, ואבדוק שהעדכון שומר תאימות לגרסה שכבר בניתי.

**Avi:** כן אבל במצב רגיל את לא ממשיכה עד שזה נגמר אלא את עוצרת כי יש לך הגבלה של זמן בכל תגובה והגבלה של טוקנים

**Morin:** אתה צודק שיש מגבלת זמן לכל סבב עבודה. המעבר למצב אחר לא מבטל אותה. אמשיך ככל שהסבב מאפשר, ואשמור שלבים בדוקים ב-GitHub כדי שאפשר יהיה להמשיך מנקודת העצירה בלי לאבד עבודה.

**Avi:** תזכרי לתעד הכל בגיט גם את השיחה הזאת וגם הערות בכל על כל מה שעושים שם כדי שאם תוכלי פעם כן להסתכל על זה הוא יבין הכל

**Morin:** בהחלט. אוסיף ל־Git תיקיית Chat History עם השיחה, החלטות התכנון, שינויים, תוצאות הבדיקות וגם מה שנותר להשלים. מפתחות חתימה וסיסמאות יישארו מחוץ למאגר.

## Implementation decisions for 0.2.0

- Existing branch and package `il.morin.keyboard` retained. Increase versionCode 1 → 2, versionName 0.1.0 → 0.2.0. Preserve existing dictionary preferences and Keystore alias. Reuse existing release signer for APK delivery. Do not commit secrets.
- `AdaptiveModel.java`: pure Java, app-scoped n-grams, contextual confirmed edits, conservative N-best ASR reranking, binary format versioning and bounded LRU memory. Two matching explicit edits minimum; competing options and evidence of intentional original wording inhibit risky changes.
- `AdaptiveMemory.java`: async local encrypted atomic storage (AES/GCM, Android Keystore, no backup). Model updates published only after a save succeeds; corrupted/unavailable model is not overwritten automatically.
- `MorinInputService.java`: opt-in adaptive observation only after insertion succeeds, editable draft, raw/corrected preview, private mode, exclusion of protected/sensitive fields. No passive keyboard capture or complete cross-app conversation archives. Explicit edits after insertion still use Learn.
- `SetupActivity.java`: explicit learning opt-in, status/count, clear controls. Locality and limits explained.
- `PersonalStore.java`: singleton to avoid simultaneous dictionary edits, ceiling increased to 10,000; kept old encrypted storage schema.
- `android/tests/AdaptiveModelTest.java`: 44 checks; pre-existing 15 correction tests passed locally. The local runtime lacks javac executable and JDK 17 --release support, so tests were compiled with the JDK compiler module, source/target 17 on Java 21. CI uses JDK 17 proper.
- No paid dependencies were introduced. The statistical model improves based on user approvals, but is not a pretrained semantic LLM and does not promise comprehensive Hebrew niqqud.
- CI and physical Android device verification are distinct. Do not mark the release as fully verified before Android build and real-device checks. Append exact CI run and signed artifact status after verification.
- Future work: see android/README.md, especially local semantic model, full offline Hebrew ASR availability, automatic comprehensive niqqud, self-correction and prediction.

## Continuation checklist

1. Read this file and android/README.md before modifying the branch.
2. Inspect latest commit and CI run; compare source and existing artifacts.
3. Build and run tests; sign and verify the release with the existing key locally, not in the repository.
4. Test installing directly over 0.1.0. On a physical device ensure manual dictionary preservation, learning, encrypted restart persistence, clearance, incognito, Hebrew ASR, editing, and raw/corrected preview.
5. Continue semantic-model and language feature work; add versioned notes, tests, and limitations in this directory at each milestone.

## Build and release checkpoint — 0.2.0

- Source commit: `e0e026d7ab366ff91ccd5906f9204fa34bbfcdb5`.
- CI run: https://github.com/elsaweiss73-create/SmartTranscriber/actions/runs/49948918405 — **success**, including JDK 17 correction/adaptive tests, Android release and debug builds, and artifact staging.
- Artifact ZIP SHA-256 verified: `3f307a289432e43819a13b8dadb088f186424a8fe295b65f9b610c9a04ae764e`; CI APK checksums matched.
- Signed release filename: `Morin-Keyboard-0.2.0-release.apk` (45,703 bytes), saved in Avi's private ChatGPT Library within the Morin keyboard project. SHA-256: `0ebe46cfa038aae1f50a78e4d49b388e33cf9a52a906688b505f09b3d27806a0`.
- Android signature schemes v1/v2/v3 verified, and SHA-256 release certificate matches 0.1.0: `6d25bd1579cb6aef17302fc79d2dcfc251ddc612917dea06515a5633a1878f62`.
- This validates the build and signing, not installation or actual IME behavior on Avi's device. No physical-device test has been performed.
- Install directly over 0.1.0 (do not uninstall), enable opt-in learning in setup, and check Hebrew recognition and contextual correction. There is no paid API and no Internet permission in the APK.

## Next semantic-model investigation

The adaptive statistical model is compact and useful now, but it is not a general Hebrew language model. A candidate Hebrew-English local pretrained model is DictaLM-3.0-1.7B-Instruct: https://huggingface.co/dicta-il/DictaLM-3.0-1.7B-Instruct (Apache-2.0). A community quantization lists an approximately 1.05–1.11 GB 4-bit GGUF: https://huggingface.co/Aminadaven/DictaLM-3.0-1.7B-Instruct-GGUF. Official Android runtime reference: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md. These are candidates, not embedded, tested, or certified compatible with the user's phone. Assess RAM, storage, cold start, latency, battery and Hebrew correction accuracy before selecting a model. Prefer a user-selected local model/file import, private storage, a strict preview-only correction workflow and a fail-safe rule/statistical fallback. Never upload dictation or add a paid inference dependency. Keep all source, model provenance/license, build notes and validation results documented in Git.
