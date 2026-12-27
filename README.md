# Braine

An offline Android brain-training app. Sixteen short games, a daily workout and progress charts, all
computed on the device. Built with [Weave](https://github.com/muthhukumar/weave-android), the shared
Jetpack Compose design system.

> [!IMPORTANT]
> **This is a self-hosted template, not a hosted service.**
>
> I built Braine for my own use and publish the source so you can run your own copy.
>
> - There is **no public instance**, no sign-up, and no account you can use.
> - I **do not provide** credentials, API keys, or access to anything of mine.
> - Prebuilt APKs may be published under [Releases](https://github.com/muthhukumar/braine/releases), signed with my key and provided as-is. You can also build the app yourself.
> - It is provided **as-is**: no uptime, support, or update guarantee.
>
> Braine is fully offline, so there is nothing to connect. Build it, install it, use it.

**Status:** personal project, published as open source. Android only. No network code, no accounts,
no analytics.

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
| JDK | 25 | Bundled with Android Studio (JBR 25) |
| Android Studio | Latest stable | Or the command-line SDK |
| Android device | 8.0+ (`minSdk` 26) | `targetSdk` 37 |
| Gradle | 9.9.1 | Wrapper included |
| Weave checkout | sibling `../weave` | This repo builds Weave from source when `../weave` exists |

The build uses the local [Weave](https://github.com/muthhukumar/weave-android) checkout beside this
repo (`../weave`). Set `weave.local=false` in `local.properties` to use the published Weave
packages from GitHub Packages instead (needs a `read:packages` token: `gpr.key`,
`WEAVE_PACKAGES_TOKEN`, or `~/.config/weave/packages-token`).

## Build and install

```bash
git clone https://github.com/muthhukumar/braine.git
git clone https://github.com/muthhukumar/weave-android.git weave
cd braine

./gradlew :app:testDebugUnitTest :app:assembleDebug -PnoBump
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Release builds are signed with **your** key — create a git-ignored `keystore.properties`:

```properties
storeFile=your-release.keystore
storePassword=…
keyAlias=…
keyPassword=…
```

then `./gradlew :app:assembleRelease -PnoBump`.

## Releases

Pushing to `main` triggers `.github/workflows/release-apk.yml`, which runs the unit tests, builds
and signs the release APK with the `RELEASE_*` GitHub Actions secrets, and publishes a GitHub
Release. The workflow also needs the `WEAVE_PACKAGES_TOKEN` secret to download Weave from GitHub
Packages in CI. Local `assembleRelease` builds use a lower version code than CI, so releases come
from a push, not the laptop.

## Data ownership

- **You own your data.** It lives only on your device.
- Uninstalling the app deletes it. There is no cloud backup and no export, so treat a reinstall as a
  reset.
- Nothing is sent anywhere. The app makes no network calls.

## Research

See [`docs/brain-games-research.md`](docs/brain-games-research.md) for evidence-informed ideas for
future games and non-game features.

## License

MIT. See [LICENSE](LICENSE). Bundled fonts (Inter and Geist Mono) are under the SIL Open Font
License; see `themes/braine/src/main/assets/licenses/`.
