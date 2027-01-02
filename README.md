# Braine

An offline Android brain-training game. It opens on a card table: a few cards are dealt to you every
day, the rest of the sixteen games are the hand you hold. You play with pieces on the cloth, and when
you get further than ever, your card gets a higher number.

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/home.webp" width="240" alt="Braine on a green card table: a stack of chips for 18 days in a row, three cards dealt for today, and the other games fanned out as a hand of cards"><br><sub>The table: today's cards in the middle, the rest of the deck in your hand</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/queens.webp" width="240" alt="A Queens board of coloured regions with four crowns placed and crosses in the other squares, under three red chips"><br><sub>A round: three chips to lose, and pieces on the cloth</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/end.webp" width="240" alt="The Queens card with a gold 7 stamped in its corner, above 548 points and the words The most you have won with it"><br><sub>The end: a new best level is stamped on your card</sub></td>
</tr>
</table>

<p align="center"><sub>Screenshots are from the Android emulator and show made-up data.</sub></p>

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
| N-Back | Working memory | 1-back → 2-back → 3-back…, faster pace within each N; two slips per block |
| Digit Span | Short-term memory | +1 digit per level, faster display |
| Reverse Span | Working memory (manipulation) | Recall digits backwards, +1 digit per level |
| Sequence | Visuospatial memory | Longer sequences, 3×3 → 4×4 → 5×5 grid |
| Pattern Grid | Visual memory | More tiles, grid grows up to 7×7; one slip for every five tiles |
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

A session starts two levels below your best (or at level 1, if you want) and levels up on success. The
first round you win also pays for the levels you skipped, so a short run can still beat your best score.
You have three chips to lose. Difficulty (Easy / Normal / Hard) is what you play for: it scales the time
you get and the points (×1, ×1.5, ×2).

The logic puzzles have no clock to beat. A solved board stays until you take the next puzzle or stop,
every move can be undone, and giving up costs a chip and shows the answer.

Also included: days in a row, one to eight cards dealt a day, all cards laid out with their best levels,
and an optional daily reminder.

**The cards**

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/all-cards.webp" width="240" alt="All cards laid out by skill on the cloth, each with its best level in the corner, under totals for days in a row, points and games"><br><sub>All cards: the deck by what it trains, with your best levels</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/rules.webp" width="240" alt="The Queens card turned over, with its rules, best level and score, and three chips for easy, normal and hard"><br><sub>The rules: read how it's played, and choose what you play for</sub></td>
</tr>
</table>

**Memory and attention**

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/n-back.webp" width="240" alt="N-Back with one of nine tiles lit in gold and a Match button, asking Same as 3 ago?"><br><sub>N-Back: tap Match when a tile repeats from N steps back</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/color-clash.webp" width="240" alt="Color Clash showing the word YELLOW in red ink above buttons for red, blue, green and yellow"><br><sub>Color Clash: tap the ink, not the word, before the time runs out</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/code-breaker.webp" width="240" alt="Code Breaker with the first guess covered and two older guesses with their clues"><br><sub>Code Breaker: guess the hidden colours; older guesses get covered from level 5</sub></td>
</tr>
</table>

**Logic puzzles**

<table>
<tr>
<td align="center" valign="top" width="260"><img src="design/screenshots/tango.webp" width="240" alt="A Tango board half filled with suns and moons and two opposite signs"><br><sub>Tango: as many suns as moons in every row and column, never three side by side</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/zip.webp" width="240" alt="A Zip board with a gold line drawn through the tiles from 1 to 3"><br><sub>Zip: one line from 1 through every tile, in order</sub></td>
<td align="center" valign="top" width="260"><img src="design/screenshots/sudoku.webp" width="240" alt="A 4 by 4 Mini Sudoku half filled, with number keys below"><br><sub>Mini Sudoku: every number once in each row, column and box (4×4 first, then 6×6)</sub></td>
</tr>
</table>

## Architecture

- Kotlin and Jetpack Compose (Foundation only, no Material and no design-system library).
- `table/` is the app's own kit: the cloth, cards, chips, pieces and the sixteen drawn symbols. Every
  screen is laid out on one canvas that is scaled to the phone, so nothing is cut off on a small one.
- `games/` holds the boards, `logic/` the rules and puzzle generators (plain Kotlin, unit-tested),
  `ui/` the screens around the games, `data/` the saved state.
- No backend, no Firebase, no HTTP client.
- All progress stays in app-private storage and is removed when you uninstall.
- A small local game log (JSONL, app-private no-backup storage) records session, round and timing details for tuning the games; Settings has **Save game logs** when you want to look at it.
- Design notes: [`design/README.md`](design/README.md).

## Requirements

| | Required | Notes |
|---|---|---|
| JDK | 25 | Bundled with Android Studio (JBR 25) |
| Android Studio | Latest stable | Or the command-line SDK |
| Android device | 8.0+ (`minSdk` 26) | `targetSdk` 37 |
| Gradle | 9.9.1 | Wrapper included |

## Build and install

```bash
git clone https://github.com/muthhukumar/braine.git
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
Release. Local `assembleRelease` builds use a lower version code than CI, so releases come from a
push, not the laptop.

## Data ownership

- **You own your data.** It lives only on your device.
- Uninstalling the app deletes it. There is no cloud backup and no export of scores or progress, so
  treat a reinstall as a reset.
- Nothing is sent anywhere. The app makes no network calls. Game logs stay in app-private no-backup storage; they leave the phone only if you choose **Save game logs** in Settings, and **Start over** deletes them.

## Research

See [`docs/brain-games-research.md`](docs/brain-games-research.md) for evidence-informed ideas for
future games and non-game features.

## License

MIT. See [LICENSE](LICENSE). Bundled fonts (Abril Fatface and Figtree) are under the SIL Open Font
License; see `app/src/main/assets/licenses/`.
