# Braine

An offline Android brain-training app. Sixteen short games, a daily workout and progress charts, all
computed on the device. Built with [Weave](https://github.com/muthhukumar/weave-android), the shared
Jetpack Compose design system.

<table>
<tr>
<td align="center" valign="top" width="260"><picture><source media="(prefers-color-scheme: dark)" srcset="design/screenshots/home.webp"><source media="(prefers-color-scheme: light)" srcset="design/screenshots/home-light.webp"><img src="design/screenshots/home.webp" width="240" alt="Braine Train tab showing a 1/3 daily goal ring, streak and points tiles, a Start today's workout button, and today's three-game workout"></picture><br><sub>Train: daily goal ring, streak, today's points, and your three-game workout</sub></td>
<td align="center" valign="top" width="260"><picture><source media="(prefers-color-scheme: dark)" srcset="design/screenshots/zip.webp"><source media="(prefers-color-scheme: light)" srcset="design/screenshots/zip-light.webp"><img src="design/screenshots/zip.webp" width="240" alt="Braine Zip logic puzzle at Level 5 Normal on a 6x6 grid with numbered checkpoints 1 to 8, amber walls, and a line dragged through the cells"></picture><br><sub>Zip: drag one line from 1 through every cell and avoid amber walls</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/progress.webp" width="240" alt="Braine Progress tab showing streak, total points, and session tiles, a 14-day bar chart, and a 10-week activity heatmap"><br><sub>Progress: streak and session totals, 14-day bar chart, and 10-week activity grid</sub></td>
</tr>
</table>

<p align="center"><sub>Screenshots are from the Android emulator and show made-up data. Train and Zip switch between light and dark themes to match GitHub.</sub></p>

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

**Game list and skills**

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/games.webp" width="240" alt="Braine Train tab scrolled to All games, listing 13 games including N-Back, Digit Span, Reverse Span, Sequence, Pattern Grid, Color Clash, Pairs, Blind Path, and Code Breaker with skill labels and best levels"><br><sub>All games: the other 13 games below today's 3 workout games, with each skill and your best level</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/skills.webp" width="240" alt="Braine Progress tab scrolled to Skills showing 15-step level bars for Working Memory, Short-term Memory, Visual Memory, Attention, Processing, and Logic, above N-Back and Digit Span cards with sparklines"><br><sub>Skills and game cards: level bars for all six skills and recent score sparklines for each game</sub></td>
</tr>
</table>

**Memory and attention**

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/n-back.webp" width="240" alt="Braine N-Back game at Level 6 Normal, showing a 2-back 3x3 grid with the top-right square lit purple and a MATCH button below"><br><sub>N-Back: watch squares light up and tap MATCH when one repeats from N steps back</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/color-clash.webp" width="240" alt="Braine Color Clash game at Level 6 Normal with two hearts left, showing the word PURPLE in green ink under Tap the INK colour and five colour buttons"><br><sub>Color Clash: tap the ink colour, not the word, before the timer runs out</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/code-breaker.webp" width="240" alt="Braine Code Breaker game at Level 6 Normal with guess 1 hidden as remember it, guesses 2 and 3 shown with peg clues, four empty slots, and six colour pegs"><br><sub>Code Breaker: guess the hidden colour code; older guesses hide from level 5</sub></td>
</tr>
</table>

**Logic puzzles**

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/queens.webp" width="240" alt="Braine Queens puzzle at Level 4 Normal on a 7x7 grid with coloured regions, crowns, and cross notes"><br><sub>Queens: one crown per row, column, and colour region with none touching; tap once for an × note</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/tango.webp" width="240" alt="Braine Tango puzzle at Level 4 Normal on a 6x6 grid with sun and moon tiles and amber equals and cross clues"><br><sub>Tango: balance suns and moons in each row and column using = (same) and × (opposite) clues</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/sudoku.webp" width="240" alt="Braine Mini Sudoku puzzle at Level 5 Normal on a 6x6 grid with 2x3 boxes, number buttons 1 to 6, and an Erase button"><br><sub>Mini Sudoku: fill every row, column, and box with each number once (4×4 first, then 6×6)</sub></td>
</tr>
</table>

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
