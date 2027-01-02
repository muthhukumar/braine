# Braine — design

**Idea in one sentence:** Braine opens on a card table; you play with pieces on the cloth, and when you
finish, your card gets a higher number.

## The table

- **One look, day and night.** Green cloth (`#0B2217`–`#1D4A33`), cream cards (`#F3EAD6`), brass
  (`#E0AD3C`), deep red (`#A51D2D`) and navy (`#1F3F78`). There is no light mode: a table is a table.
- **Type:** Abril Fatface for what is printed on cards and pieces, Figtree for everything you read.
- **Everything is a thing.** A game is a card, a life is a red chip, points are chips won, a day in a row
  is a chip on the stack, a tile is a thick piece that sinks when touched, difficulty is the chip you
  play for, a setting is something in the game box. There are no app bars, tabs, list rows or switches.
- **Suits.** Each skill has a colour and each game a drawn symbol (`table/Symbols.kt`). The number in the
  corner of a card is the best level.
- **One canvas.** Screens are laid out for 390 × 780 and scaled to the phone by `Stage`, like a board.

## Screens

- **Table:** today's cards in the middle, the next one on top, played ones face down; the other games
  fanned in your hand; the chip stack for days in a row.
- **Rules:** the card turned over: how to play, how you did, what to play it for.
- **Round:** chips to lose, level and chips won on top, one line that says what to do now, then the board.
- **End:** the card comes back. A new best level is stamped over the old one in gold.
- **All cards:** the deck laid out by suit. A game never played is an empty place on the cloth.
- **The box:** settings.

## Rules for the games

- **Say what is going on.** One line above the board names the step, with real counts ("2 of 7").
- **Show every tap at once,** right or wrong, and nothing else that moves.
- **A mistake stays long enough to be read:** red is what you did, a gold ring is what was right. The last
  mistake stays as long as the others before the result.
- **The player sets the pace** where there is no clock: boards stay until the player moves on.
- **Leaving the app pauses the game.** It never costs a chip.
- **Doing nothing never wins,** and a question never repeats twice in a row.
- **Color Clash keeps the rule on the word card:** a badge stuck to the top of the word card says `Tap the INK` or `Tap the WORD` (gold when it switches, with a short pop and halo), the timer is the thin strip on the card, and the keys sit below with a little extra air.

## Motion

150–300 ms, no bounce, nothing that loops while idle. Cards are dealt once when the app opens, turn over
when picked up and get stamped at the end.

## Icon

One card on the cloth, with the star of Sequence.
