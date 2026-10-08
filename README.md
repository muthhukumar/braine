# Braine

Offline Android brain-training app (Kotlin + Jetpack Compose, dark theme). All data lives on the device.

## Games
| Game | Trains | How it ramps up |
|---|---|---|
| N-Back | Working memory | 1-back → 2-back → 3-back…, faster pace within each N |
| Digit Span | Short-term memory | +1 digit per level, faster display |
| Reverse Span | Working memory (manipulation) | Recall digits backwards, +1 digit per level |
| Sequence | Visuospatial memory | Longer sequences, 3×3 → 4×4 → 5×5 grid |
| Pattern Grid | Visual memory | More tiles, grid grows up to 7×7 |
| Word Recall | Verbal memory | Longer word lists |
| Mental Math | Processing / working memory | Harder problems; from level 6 the problem hides and must be held in mind |
| Color Clash | Attention / inhibition | More colours, less time, rule switching from level 5 |
| Pairs | Visual memory | More pairs, shorter preview, fewer allowed misses |

Every session starts at level 1 (or "skip ahead" to near your best) and levels up on success; 3 lives per session.
Difficulty (Easy / Normal / Hard) scales timing and score multiplier.

Also: daily streak, daily goal, daily 3-game workout, progress charts, per-skill levels, optional daily reminder.

## Build & release
```bash
# builds release APK (auto-bumps version.properties) and uploads to the APK Release Manager server
apk-publisher build-and-publish --release-notes "..."
```
Requires the release manager server on `http://localhost:8090`. Uses Gradle 9.3 (runs on JDK 25).
