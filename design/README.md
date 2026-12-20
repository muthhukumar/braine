# Braine — design

**Idea in one sentence:** It is a daily brain gym that feels like a fresh field notebook — warm
graphite and paper grounds, a living lichen-green accent for "go", and bold tabular scores that make
each session feel worth starting.

## Theme

- **Weave theme:** `braine`, generated from Weave's base tokens with `newTheme` and edited in
  `tokens/braine.tokens.json` (module `:themes:braine`).
- **Modes:** System dark/light. Dark is warm graphite (`#0F1110` background, `#171A17` surface)
  with a bright lichen accent (`#A7CD9A`). Light is clean off-white paper (`#F4F4EF`) with a deep
  forest lichen accent (`#3F6B33`) — designed as its own mode, not an inversion.
- **Type:** Inter variable for UI and figures, Geist Mono variable for timers; bolder display and
  score roles (display 34/700, headline 28/700, title 20/600, numeral 48/700 tabular).
- **Shape and elevation:** hairline borders (`borders`), control 14, container 18, sheet 28,
  dialog 24, pill; sentence-case section headers.
- **Colour use:** the single lichen-green accent carries primary actions and scores; six categorical
  palette colours tag the skills and game states, and status colours carry right / wrong / missed
  feedback (mint green, coral red, amber, sky blue).
- **Motion:** only `Weave.motion`: `screenPush` between screens, `tabSwitch` between tabs,
  `dialog` for the quit and reset confirmations, `fadeThrough` for changing phase labels and
  arrows, `flip` for Pairs cards, `color` / `enter` for tile colours and feedback flashes.

## Structure

- **Three tabs** in one `WeaveScaffold`: **Train** (a Today card with the goal ring, streak/points
  and one primary `Start today's workout` / `Play <game> again` action; then today's workout and all
  16 games as grouped rows with skill-coloured meta), **Progress** (streaks, 14-day bar chart,
  10-week heatmap, skill levels, per-game stats), and **Settings** (daily goal, haptics, reminder +
  time slider, reset progress, version). `WeaveNavBar` + `WeaveTabScreens` keep each tab's scroll
  and state.
- **Pushed stack** via `WeaveScreens`: Intro (large emoji tile, title and tagline, how to play
  card, stats, difficulty segmented control, Start / Skip ahead) → Play → Result (a trophy card
  with the emoji, score numeral and NEW BEST badge, then level/accuracy/streak, Play again / Back to
  home). Intro is replaced by Play and Play by Result, so Back from Result lands on the tabs.
- **One primary action per screen:** Start on Intro, Submit/Check/Done/MATCH/OK in a game, Play
  again on Result. Secondary actions are outlined; quitting/replacing a session and resetting
  progress confirm in `WeaveDialog`.
- **Standard controls** are Weave components with their standard sizes and behaviour — `WeaveButton`
  (Small 32 / Medium 44 / Large 52; stacked full-width actions share Large), `WeaveKeypad` for every
  digit pad, `WeaveChip` for word choices, `WeaveSegmented` for difficulty, `WeaveDialog` for
  confirmations, `WeaveScaffold` + `WeaveTopBar` for the game host. No app-local button, keypad or
  chip wrappers.
- **Games** keep their domain boards as custom UI, built to Weave conventions: `WeaveSurface` with
  `WeaveAction`/`WeaveIndication` (press scale, wash, focus), `Weave.space` spacing and
  `screenGutter`, `Weave.size.touchMin` targets, `Weave.shapes`, `Weave.type` roles,
  `Weave.colors` roles/palette and `Weave.motion` only.
- **Haptics:** Weave components own their haptics and the `hapticsEnabled` theme flag follows the
  Vibration feedback setting; game answer feedback honours the same setting.
