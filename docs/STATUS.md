# Skewer: where things stand

31 December 2026. How we work is in [AGENTS.md](../AGENTS.md), at its end under "Skewer".

## Handover

31 December 2026: 0.3.0-rc15 with kit 42 (`cbb11addca156a04a7f6a6b69c6b6142d56122ce`) is **not finished and not released**. Paul said "start" for it.
Remove this section when the version is out. Commits without `[skip ci]` start the tests again.

**Done** (commit `c7b5123a3`; the guide was read as it stood on `main` of `firelight_kit`):
- Points 1 to 11 of Paul's message, below. New tests: `MenusTest.kt` (menus, empty tabs, search, hints, both tours), `ClosingTest.kt` (closing, settings' last
  page), `ReachTest.kt`, `ReachSettingsTest.kt`, `QuickReachTest.kt`. `VERSION` and the version in `README.md` say rc15.
- The reach test passed on the old menus first (kit 41, 96 cases, nothing missing).
- Were there already: the menu's soft fade, the focus on the row that was left, "Screenshot" and "Go back to a save" always on the tab Game.

**Half done:**
- `eacfbea6a`, compiled, result not seen yet: fixes for the 13 failures below, in `Tour.kt`, `Room.kt`, `ReachTest.kt`, `LicenceTextTest.kt`, `MenusTest.kt`, `QuickReachTest.kt`.
- `7ff52a7fc`, point 12, brightness, compiled, a commit of its own: `skewer/java/app/hearth/skewer/GameBrightness.java`, `SidePanel.display()`, `CompanionPage.java`,
  `BrightnessTest.kt`. Its result wasn't seen yet.

**Tests:** the last full run (`c7b5123a3`): 336 tests, 13 failed. Both walks passed; the app and the emulator didn't run. What failed, and why:
- `LicenceTextTest` (2): expected the drawn lines that the kit now takes out.
- `ReachWideTest`, `ReachClassicTest`, `ReachUprightTest` (8): the test's own faults. It wanted more than "Favorite" for a game that isn't supported, and it
  didn't know the phone's button "Builds, 62%". Whether every action is reached is only proven when they pass.
- `TourFormsTest` (3): real faults. On a square screen the card "One game" covered the game; with large letters "Choose a folder" was cut, by touch without games.
- The menu pictures of a game (`menu-game-*`) showed no focus. Cause as far as known: the test's window opened in touch mode. Look at them again.

**Left:**
1. The run 52976449050 on GitHub tests `7ff52a7fc`, so all of the code; it was still going at the handover. Read its log first instead of
   starting a new one: `bash app/src/skewer/ci/wait.sh <log>` waits for the newest run. Then look at every changed picture. None of them is saved in `app/src/skewer/pictures` yet, and they come from that run.
2. `CHANGES.md` for rc15: three points for the update window first, "Firelight kit 42", installs over rc14, keep "Known".
3. A run with `[apk]`, this page, then the release and its checks as in `AGENTS.md`, and the report.

**Pictures expected to change** (115 changed, 36 new in that run; about half were looked at, on sheets):
- Start and X menus; the search on a square screen; empty Favorites and Recent; the tours; the message for closing.
- Setup: the cards' distances, "Confirm button" and its windows. That includes `walk-setup-*` and `flare-setup-*`.
- Settings: the page "Saves" and its name in the row of tabs, so every `page-settings-*`, `end-settings-*` and many `pop-*`; "Look for new games".
- The update window (quiet button), `about` (the version's number), the game's page (the filled play sign).

**For the report to Paul:**
- He said: if a tour card covers what it points at, shorten the text and show him. On a square screen even one line would be too much with large letters. So the
  card there is as wide as the room beside the game, with its whole text. This is not his decision yet: show him `tour-square-3`.
- With large letters the tour's last button stands on a second line when three don't fit.
- His message says A is always "Next" in the tours; the guide lets a last card name what A does ("Start playing"). It follows the guide.
- The guide also says that every window's second button is quiet. His message doesn't ask for it, so it isn't done.

**Paul's message for this version, in short** (31 December; all of it is decided):
- No new saved setting; if one is needed, ask him. Where his message and the guide differ, or clash with an older decision, stop and ask. Nothing that he didn't ask for.
1. "Every action can be reached" passes on the old menus, then on the new ones: sideways, upright, 4:3, controller and touch, also without "Open game page
   first", in Showcase upright, on Continue and for a game being built. For a row of the settings it is enough that it is there.
2. Start menu: Settings, View, Sort by (not on Recent), Look for new games; upright also "Build all" last, while a game isn't built. The rest has its other places.
3. X in the library and its search: first row, Game page (only when A does something else), Favorite, Mods and cheats, Saves, Picture and speed, Build again,
   Remove from list, each with an icon. It ends above the bar.
4. X on the game's page: sideways only what has no tile or button there, worked out from the tiles; nothing left: no X and no hint. Upright the whole list. "Play" filled.
5. Quick menu, "This session": without "Screenshot" and "Go back to a save".
6. Words: "Look for new games", never "Rescan"; the texts of the empty tabs and of the search; the card and the page are both called "Saves".
7. Settings open on the card of the page open last, after a new start on the first one.
8. Closing: "Go back again to close Skewer" after Android's back, "Press B again to close Skewer" after B, by the press itself; 3 seconds; any other press
   takes it away. It never stops a build, a copy or a game.
9. Tours: Start only ends them; the hint "Start Skip tour" or, by touch, the button, never both; Back and Skip tour quiet; A is "Next".
10. Setup: the words of "Confirm button" and its windows; rows of cards 12 apart, two cards 24.
11. Kit: `onFirst` for L1/R1 and L2/R2; `fireSearchBelow`; the kit takes the drawn lines out of the licences.
12. Brightness, a commit of its own: tab Display, first row, heading "This device", only the game's window, no permission, nothing saved; a second screen that
    matches the brightness follows. Leave it out if it needs a permission, changes Android's own, stays after the game or breaks a test, and say so.
- Tests: every point gets one, and no old check is loosened. Every changed screen in 16:9, 4:3, square and on a phone, both ways, with large letters, by
  controller and by touch. Changed menus as pictures in 16:9, 4:3 and phone upright, one each in Light and AMOLED.
- Cut off, overlapping or newly scrolling: stop and show him the picture. A tap on the hint "A" in a window never presses what lies behind it.
- Release it as a pre-release without asking when every test passed and only expected pictures changed. Stop first when backups, restoring, saves, or
  deleting and moving files change. Report in ten lines: version, tests, pictures and why, what was there already, what only he can try.

**Newest test version: 0.3.0-rc14**, a pre-release, tag `v0.3.0-rc14`, commit `4b7bc608b`, kit 41 (`d5612c8`). Based on Peanuts Native 0.2.3.
`main` holds Peanuts 0.2.3 and Paul's README; nothing of 0.3.0 is merged. The signing key's certificate has the SHA-256 `9bc86b47d3e1392d…`.

## List for the next version

It starts when Paul says "start".

- Nothing new. What Paul asked for is in "Handover"; the tour's first card (A says "Next", the button "Start the tour") is built there.

## Open faults

- **Spyro Reignited Trilogy** (Peanuts' engine): on hold until Peanuts 0.3.0, then look again first. Send no report before Paul says so.
  - The logs and the report's draft are in Paul's handover zip of 28 December. He keeps it; it never goes into the repo. Ask him for it then.
  - Movies are too dark: each declares color type 3 and the game converts it as full range. `DM_MOVIE_NV12_COLORSPACE` = 2 made no visible
    difference; no log proves yet that it reached the movies.
  - He is almost unlit on the loading screens, handheld and docked. Ruled out: his lamp's shadow map, missing textures, skipped draws, `DM_VK_ZSHARE`,
    `DM_VK_TBUF_STATIC`, `DM_VK_PSO_ASYNC`, waits on unfenced syncs. A frame capture would show more.
  - Its newest kit asks for `movies.eos-last-time` (Peanuts #1311), which comes with 0.3.0.
- **The dark moment at a start from Hearth** (rc12 only covers a start from Roost): the picture goes dark to about 75 % for less than a tenth of a second.
  - Paul's "hold" by `makeCustomAnimation` stays out: the game's screen lives in a task of its own, and between two tasks Android 14 and 15 leave out an app's
    own animations (`DefaultTransitionHandler.loadAnimation`: `ANIM_CUSTOM` only when it is no task) and play their slide. That would break his condition.
  - Not proven: the black ground of the game's `SurfaceView` may shine through while the window fades in; half of half of the picture would be just these 75 %.
    A next try would have to leave the start of the game and the engine's surface as they are. Only Paul's device can show it.

## Only Paul can try

- The tour and the setup with the G2's controller: no "Skip tour" on the cards, Start skips it, "Confirm button" is a card (rc14).
- The setup with the G2's controller ("Run the setup again"): "Back" shows the right letter (rc13).
- On a phone held upright: the time and the battery stand beside the camera, and nothing stands too far down, also in a window (rc13).
- A start from Roost up to the game, with Hearth and Roost on kit 40: nothing shows between the apps, and the picture doesn't go dark (rc12).
- An update of Skewer with a Hearth folder: a new backup lies in it when something changed; with its card out, or with two Hearth folders and none chosen, Skewer asks first (first seen at the update from rc12 to rc13).
- Mods and cheat files installed after a real restore come in as they were in the backup (rc12).
- "Stop" and "Back to Hearth" in a real game, also on the second screen; the quick menu's tour doesn't come back.
- Restoring a backup with real Miis, amiibo and pictures, with Hearth on the device, and after "Run the setup again"; the SD card taken out; two Hearth folders.
- Over a game: windows with several choices, "Play together", closing one game for another, a build cancelled from its question.
- The graphics self-test: the emulator ends it (SIGILL in `vk-enc`), and the emulator's walk lets only that pass.

## Paul's decisions that stand nowhere else

- **Library:** A or a tap on a cover opens the game's page, X its options, Y makes it a favorite; Continue plays at once. Covers stay square. Views: Grid,
  List, Showcase, stored as 0, 1, 2: never change these numbers. Starts from Hearth or a shortcut count for Recent and Continue.
- **In a game** only Android's Back opens the quick menu; Select stays the game's minus and only closes it. The player can set a button of his own.
- **Button layout** is one value for all of Skewer's own menus, also over a game. The game keeps its own.
- **Quick menu, tab Game:** the card "This session" stays above Resume. The menu opens on Resume; up goes to the two buttons at the bottom (his order), and
  down from them to the card. On narrow menus "Back to Hearth" goes without its symbol, so that no word is cut.
  The last line with "Stop" is the same on a second screen.
- **Told to Roost** (`SHOWS`) also when a question, the library or the running game shows instead of the card.
- **Questions** that delete, stop or replace something start on the safe button. Windows where choosing closes them have no buttons; "Who gets this player's
  saves?" keeps Cancel, because it stops the whole transfer.
- **Backup of the settings:** every setting, players, own Miis, own amiibo with what games wrote on them, own pictures, and which mods and cheats are on. Not
  in it: games, builds, saves, keys, firmware, sign-ins, mods, cheat files, imported amiibo files, the printed letter, folders, the driver. A new setting has
  to be sorted into `app/src/skewer/backup-keys.txt`, else a test fails.
- **Switches after a restore:** what is not installed waits under its name and is used once. A mod or cheat file with another name comes in switched on.
- **Two Hearth folders and none chosen:** Skewer never chooses one by itself. An update asks first and writes nothing; "Back up now" lets the player choose.
- **Credits:** "Menu by davdxpx, design by Rob's Retro Room" stands in the window "About Skewer" and always stays there.
- **Bring saves from Peanuts** only reads the backups. Skewer's own are listed but never chosen by themselves. Nothing is copied before the last answer.
- **Saves folder:** Hearth/Saves/Skewer is only suggested; nothing is set or made before a yes, and nothing beside it is touched.
- **Second screen:** its settings are in Settings, not on that screen. Online play by account isn't built, and there is no row for it.
- **Words:** American, except "Accent colour". The questions and answers in `skewer_answers.txt` are ours; Paul read them.
- **Setup:** windows over it show no hints, and its buttons stay dimmed behind them. The last step's button always has the accent, "Skip" never.
- **"What changed"** stays a page with the list of versions, with the hints of a page.
- The splash sounds are final. The setup can be passed at every step.

## Decided against

- Carousel, Covers, wide covers made of the game's picture, a switch "Ready games first": three views are enough, and the tab Ready does that.
- A swipe from the edge or Select for the quick menu: the game needs both. Ember inside Skewer: the kit's keys are there.
- "Skip this version" for updates: the message comes once for each version anyway. "Include API keys" for the backup: Skewer has none.
- "Pictures from Hearth" as a folder: it only read other frontends. An offer to save before a restart: the games save themselves.
- Holding the start screen longer for games that start fast. New boards on the old canvas: they come as PNG.

## Later

- With Peanuts 0.3.0: Spyro, #1311 and its commit 4e20447a, then the build kits that need them.
- `GameActivity.start` reads the game's files on the thread that draws, so the start can stutter. Moving it changes Peanuts' start code.
  Look at it again with Peanuts 0.3.0, and only if Paul still sees a stutter.
- The full 0.3.0 doesn't wait for Spyro: its release notes name it as a known fault.
- The full 0.3.0: the guide's 17 questions first, then `main` on Paul's word. Afterwards `skewer-trial` becomes `next`.
  The apps' order: Ember, Wildfire and Woodpile first, then Cauldron and Skewer, then Hearth, and Roost last. Each one only when Paul says so.
- Google's check of developers from 2027 on concerns all seven apps. The guide chat takes care of it; there is nothing to do here.

## Learned the hard way

- **Two processes, one settings file:** the library and the game overwrite each other's Android settings. What the game writes gets a file of its own
  (`SkewerFeel`, `skewer-menu-tour-seen`).
- Peanuts' unseen windows can take the focus: `SkewerSheets` takes it from them again. A window's `p.at` has to be read in the composition, not only in a `SideEffect`.
- `BoxWithConstraints` round the row that gets the first focus loses it. Android counts a list's height before its rows have their look (`SkewerWindow.rows`).
- A picture test of anything that moves for ever hangs for 30 minutes: switch the animations off first, as every walk does. One class for each start of the
  setup: Compose keeps the first test's main thread. Compose lays out only when it draws.
- A local name `app` in a test hides the package `app.hearth`. The page of the drivers shows live data from the internet in the walks.
- The emulator's job sometimes hangs before it starts: run only that job again.
- `gh` works with `gh api` and `gh run`; other commands may be blocked. Releases: `repos/robsretroroom/skewer_native/releases/tags/v0.3.0-rcN`.
- GitHub lists rc9 before rc10; the app compares the versions itself.
