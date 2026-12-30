# Skewer: where things stand

30 December 2026. How we work is in [AGENTS.md](../AGENTS.md), at its end under "Skewer".

**Newest test version: 0.3.0-rc11**, a pre-release, tag `v0.3.0-rc11`, commit `7f01e5f19`, kit 39 (`243a43c`). Based on Peanuts Native 0.2.3.
`main` holds Peanuts 0.2.3 and Paul's README; nothing of 0.3.0 is merged. The signing key's certificate has the SHA-256 `9bc86b47d3e1392d…`.

## List for the next version

It waits for kit 40 and the guide chat's message for it, and starts when Paul says "start".

- A row that is greyed because it can't be used shows its words at full strength while it has the focus. Rows of settings do that already; sliders and
  rows with a picture or an icon still stay at 60 % then (`RowsPage.kt`, `val m`). With a test.
- Mods and cheat files installed after a restore take the backup's switches; today they all come in switched on. `SkewerSwitches.write` sets only what is
  installed at that moment. Skewer remembers the rest and uses it when that mod or cheat file is installed. Backups made in between have to carry what is
  remembered, else the next one loses it (`SkewerSwitches.read` lists only what is installed). With tests.
  **It changes restoring: stop before the release and report to Paul first.**
- The line with the version in the performance overlay says "Peanuts Native" with Skewer's version number: it has to say "Skewer". It is
  `nxPeanutsId` in `app/build.gradle`. The same text stands in About and in the first line of every log: first check what reads it there. With a test.
  Only the shown name changes: build kits keep getting Peanuts' version (`NX_KITS_APP`, from `VERSION`; `HandoverTest` checks it).
- The window "This kit needs a newer app" (`KitFile.java`) asks for a Peanuts version and then names Skewer's as the one the app is built on. It has to
  name Peanuts' (`NX_KITS_APP`). With a test.
- The quick menu's line "Menu by davdxpx" (`SidePanel.java`, `k.credit`) moves to About, to the credits: "Menu by davdxpx, design by Rob's Retro Room"
  (Paul's words). On one line if it fits, else on two; never cut. The credit itself always stays.

## Open faults

- **Spyro Reignited Trilogy** (Peanuts' engine): on hold until Peanuts 0.3.0, then look again first. Send no report before Paul says so.
  - The logs and the report's draft are in Paul's handover zip of 28 December. He keeps it; it never goes into the repo. Ask him for it then.
  - Movies are too dark: each declares color type 3 and the game converts it as full range. `DM_MOVIE_NV12_COLORSPACE` = 2 made no visible
    difference; no log proves yet that it reached the movies.
  - He is almost unlit on the loading screens, handheld and docked. Ruled out: his lamp's shadow map, missing textures, skipped draws, `DM_VK_ZSHARE`,
    `DM_VK_TBUF_STATIC`, `DM_VK_PSO_ASYNC`, waits on unfenced syncs. A frame capture would show more.
  - Its newest kit asks for `movies.eos-last-time` (Peanuts #1311), which comes with 0.3.0.
- A mod or cheat file installed after a restore comes in switched on, also when the backup had it off (on the list above). Until then: restore the same
  backup again after installing them; that also puts back the other settings.

## Only Paul can try

- A start from Roost up to the game, with Hearth and Roost on kit 39: nothing shows between the apps.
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
- **Bring saves from Peanuts** only reads the backups. Skewer's own are listed but never chosen by themselves. Nothing is copied before the last answer.
- **Saves folder:** Hearth/Saves/Skewer is only suggested; nothing is set or made before a yes, and nothing beside it is touched.
- **Second screen:** its settings are in Settings, not on that screen. Online play by account isn't built, and there is no row for it.
- **Words:** American, except "Accent colour". The questions and answers in `skewer_answers.txt` are ours; Paul read them.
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
