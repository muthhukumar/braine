# Braine

An offline Android brain-training app. Sixteen short games, a daily workout and progress charts, all
computed on the device. Built with [Weave](../../weave), the shared Jetpack Compose design system.

**Status:** personal project, private repo. Android only. No network code, no accounts, no analytics.

## What's inside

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
| Blind Path | Working memory | Keep the start square in mind, follow arrows in your head, tap the end |
| Tally | Working memory | Count several shape kinds at once; from level 4 shapes can leave again |
| Code Breaker | Working memory | Mastermind-style colour code; from level 5 older guesses are covered |
| Queens | Logic | One crown per row, column and colour region; no touching queens |
| Tango | Logic | Balance suns and moons with = and × clues |
| Zip | Logic | Draw one line through every cell, passing numbers in order, avoiding walls |
| Mini Sudoku | Logic | 4×4, then 6×6 grids with fewer clues |

Every session starts at level 1 (or "skip ahead" to near your best) and levels up on success; three
lives per session. Difficulty (Easy / Normal / Hard) scales timing and the score multiplier.

Also included: daily streak, daily goal, a daily three-game workout, progress charts, per-skill
levels and an optional daily reminder.

## Architecture

```
Android app ──► Weave (design system) ──► local storage on the device
```

- Kotlin, Jetpack Compose, Weave 0.5.0, light and dark modes.
- Braine's own Weave theme lives in `tokens/braine.tokens.json` and the `:themes:braine` module
  (warm graphite with a bright lichen accent in dark mode, clean paper with deep forest lichen in
  light mode; Inter + Geist Mono).
- Screens use WeaveScaffold / WeaveNavBar / WeaveTabScreens for the three tabs and WeaveScreens for
  the Intro → Play → Result stack. Every standard control is the real Weave component (WeaveButton,
  WeaveKeypad, WeaveChip, WeaveSegmented, WeaveDialog, WeaveListRow, WeaveGroup, …); only the
  game boards and tiles are app-domain UI, built from Weave surfaces and tokens under Weave's
  spacing, sizing, shape, type, colour and motion conventions.
- No backend, no Firebase, no HTTP client.
- All progress stays in app-private storage and is removed when you uninstall.
- Design notes: [`design/README.md`](design/README.md).

## Requirements

| | Required | Notes |
|---|---|---|
| JDK | 17 | Homebrew `openjdk@17` on this machine |
| Android device | 8.0+ (`minSdk` 26) | `targetSdk` 37 |
| Gradle | 9.9.1 | Wrapper included |
| Weave packages token | read-only GitHub Packages | `~/.config/weave/packages-token` locally, `WEAVE_PACKAGES_TOKEN` in CI |

To build against the local Weave checkout instead of the published packages, set
`weave.local=true` in `local.properties` (the default `weave.dir` is `../weave`).

## Build and install

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug -PnoBump
~/kit/scripts/emu install app/build/outputs/apk/debug/app-debug.apk
```

Release builds are signed with `braine-release.keystore` (via the git-ignored
`keystore.properties`). Do not commit either file.

## Releases (Parcel)

Pushing to `main` triggers `.github/workflows/release-apk.yml`, which runs the unit tests, builds
and signs the release APK with the `RELEASE_*` GitHub Actions secrets, and publishes a GitHub
Release. Parcel on the phone installs it from that release. The workflow also needs the
`WEAVE_PACKAGES_TOKEN` secret to download Weave from GitHub Packages. Local `assembleRelease`
builds use a lower version code than CI, so release from a push, not the laptop.

## Data ownership

- **You own your data.** It lives only on your device.
- Uninstalling the app deletes it. There is no cloud backup and no export, so treat a reinstall as a
  reset.
- Nothing is sent anywhere. The app makes no network calls.

## Research

See [`docs/brain-games-research.md`](docs/brain-games-research.md) for evidence-informed ideas for
future games and non-game features.

## License

MIT. See [LICENSE](LICENSE).
