# Skewer: where things stand

1 January 2027. How we work is in [AGENTS.md](../AGENTS.md), at its end under "Skewer".

**Newest test version: 0.3.0-rc16**, a pre-release, tag `v0.3.0-rc16`, commit `e6dda7dd8`, version code 299916, kit 43 (`e81ab4d`). Before it: rc15, kit 42 (`cbb11ad`). Based on Peanuts Native 0.2.3.
The guide chat has checked rc16 and found nothing to correct. [GUIDE-CHECK.md](GUIDE-CHECK.md) is the report on rc15, which rc16 answers; it stays until the guide chat's big check of all seven apps is done.
`main` holds Peanuts 0.2.3 and Paul's README; nothing of 0.3.0 is merged. The signing key's certificate has the SHA-256 `9bc86b47d3e1392d…`.

## List for the next version

It starts when Paul says "start".

- **With kit 44** (planned, not built; wait for Paul's message): the Start menu and the menu on X get the same blurred glass, 82 % solid. Fully solid on AMOLED and over a game.
  Paul sees it in Light before any app gets it. And a tap on a row that Hearth locks says "Hearth sets this". The details stand in `docs/STATUS.md` of `firelight_kit`.
- **The session card over a game** ("This session", `SessionCard.open`): on a square screen and a phone held upright its buttons are wider than the screen. To be fixed, also if Peanuts has it too.
  1. The switch "Show my device" and "Close", "Save picture" and "Share" stand in one row, only as wide as the card. Where they fit in one row, everything stays exactly as it is.
  2. Where they don't fit: the switch gets a line of its own under the card, the three buttons one row below it, in the same order. If even those don't fit, they stand under each other.
     No word is cut and no button gets smaller.
  3. Measure what fits, never guess from the screen's shape. Count the longest words the buttons can show ("Saving", "Not saved", "Not shared"), so nothing moves or is cut after a press, and large letters.
  4. The card gives way in height, so that card, switch, buttons and the controller's hints are all on the screen. Today 104 is reserved for the one row; more lines need more.
  5. The focus starts on "Share" as today. Up, down, left and right reach the switch and every button, B closes, touch works as before. What the buttons do stays the same.
  6. Test: `OverGameTest.card()` lets the card's own buttons be too wide on narrow screens (`w < 900 && ...`). That exception goes. Check them all in every shape, by touch and with a controller,
     with large letters and with the longest words. The test has to fail with the code of rc16.
  7. New pictures of the card: 16:9, 4:3, square, a phone upright and sideways; with large letters on square and upright.
- **The tour over Showcase on a square screen** has no test and no picture yet: add both, and tell Paul if something is covered or cut.
  Read in the code: only Grid gives way for the card (`tourPush` in `LibraryViews.kt`), and Showcase reports only the part of the cover that is on the screen (`boundsInRoot`).

After the big check of all seven apps (Paul, 1 January). Words and pictures stand in `mockups/README.md` on `main` of `firelight_kit`; its table counts before the pictures, and the guide before both.
The words in the pictures are meant exactly, the sizes come from the kit.

- **1, "Starting"** (waits for kit 44): a name in two lines is centered, with 24 free at each side. Skewer does the same in its own `HandWords` (`Starting.kt`).
- **2, the accent on Light** (waits for kit 44): the kit gets one function that darkens an app's own accent; Skewer calls it once in place of its 22 % (`SkewerLook.palOf`). An accent that comes from
  Hearth is darkened already and is used as it is, with Match Hearth and at a start from Hearth or Roost. Look out: with Match Hearth, Skewer keeps only the accent's name (`hearth_accent`) and takes
  the color from its own list, where it isn't darkened. Suggested, Paul is asked: keep Hearth's color itself (`accentBase`)
  beside Hearth's other answers, not in the backup. Otherwise the accent gets too bright there.
- **12, questions over a game:** 10 between buttons that stand below each other. The order and the focus stay.
- **12b, "Button mapping":** the handheld drawn as in Ember (`HandheldPicture`), also over a game and with a separate controller. On 4:3, square and upright no picture, so the eight rows have room (`PadMapUi.java`).
- **19, second lines of shared settings** (waits for kit 44): one line for each, from the kit, also "Animations" ("The splash and everything that moves"), "Button layout" and "Letter on the button".
  Only "Vibration" keeps Skewer's own: "In the menus, not in games".
- **20, "Join a room" from a game's page:** "Looking for rooms…" and "Checking…", no round spinner (`RoomsView.java`), with a first picture of it. Over a game it stays as it is.
- **21, the chime is for news:** the last column of the table counts. New in Skewer: a chime for the answer to "Check for updates", a finished download (once), one that didn't work, and
  "Update without a backup?"; none for "Still downloading, 52%". Every other message: with an ember or a coal the chime, in place of the press's sound, never both; without one silent right
  after a press ("Hearth sets this"), and the chime when it comes later by itself or after a search. Over a running game no chime, as today. A test for the three cases.
- **22, a preview of the theme** in "Look and sound" (waits for kit 44), with Skewer's own small picture.

## Open faults

- **Spyro Reignited Trilogy** (Peanuts' engine): on hold until Peanuts 0.3.0, then look again first. Send no report before Paul says so.
  - The logs and the report's draft are in Paul's handover zip of 28 December. He keeps it; it never goes into the repo. Ask him for it then.
  - Movies are too dark: each declares color type 3 and the game converts it as full range. `DM_MOVIE_NV12_COLORSPACE` = 2 made no visible
    difference; no log proves yet that it reached the movies.
  - He is almost unlit on the loading screens, handheld and docked. Ruled out: his lamp's shadow map, missing textures, skipped draws, `DM_VK_ZSHARE`,
    `DM_VK_TBUF_STATIC`, `DM_VK_PSO_ASYNC`, waits on unfenced syncs. A frame capture would show more.
  - Its newest kit asks for `movies.eos-last-time` (Peanuts #1311), which comes with 0.3.0.
- **Large letters on a square screen** (rc16, seen only in test pictures): a few words still end in "…": lines of the game page's rows and the small cards beside Continue. Paul leaves that as it is for now.
- **The dark moment at a start from Hearth** (rc12 only covers a start from Roost): the picture goes dark to about 75 % for less than a tenth of a second.
  - Paul's "hold" by `makeCustomAnimation` stays out: the game's screen lives in a task of its own, and between two tasks Android 14 and 15 leave out an app's
    own animations (`DefaultTransitionHandler.loadAnimation`: `ANIM_CUSTOM` only when it is no task) and play their slide. That would break his condition.
  - Not proven: the black ground of the game's `SurfaceView` may shine through while the window fades in; half of half of the picture would be just these 75 %.
    A next try would have to leave the start of the game and the engine's surface as they are. Only Paul's device can show it.

## Only Paul can try

- The hints in windows over a real game: the questions, "Your note", "Button mapping", "This session's" card; they go with a finger and come back with a button (rc16).
- The quick menu's handle in a real game: pull it or flick it, and it closes (rc16).
- "Background blur" with Hearth on the device: Hearth's value counts while Match Hearth is on (rc16).
- An update from rc16 on: "Install apps" turned off first, then allowed in Android, and it goes on by itself; no Hearth folder, and Skewer asks (rc16).
- Access in System: files, alarms and notifications after a "no" in Android (rc16).
- Brightness in the quick menu, tab Display, in a real game: it changes at once, also on a second screen that matches it, and Android's own is back after the game (rc15).
- Closing with B and with Android's back, also while a build runs: the build goes on. "Go back to a save" on the quick menu's first tab, in a real game (rc15).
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

- **Every version (1 January):** compare every changed screen in 16:9, 4:3, square and on a phone, upright and sideways, also with large letters. Check all of them to the end first. If something is
  cut off, overlaps, or starts to scroll that didn't before, stop once and show Paul all of it together, with a proposal for each.
- **Library:** A or a tap on a cover opens the game's page, X its options, Y makes it a favorite; Continue plays at once. Covers stay square. Views: Grid,
  List, Showcase, stored as 0, 1, 2: never change these numbers. Starts from Hearth or a shortcut count for Recent and Continue.
- **Menus (rc15):** Start has Settings, View, Sort by (not on Recent), Look for new games, and held upright "Build all" last. X in the library has the few rows used most; on the
  game's page sideways only what has no button there, held upright everything. An action leaves a menu only if it has another place in every form (`ReachTest`).
- **Settings** open on the card of the page open last, after a new start on the first one. Nothing of it is saved.
- **Closing** never stops a build, a copy or a game. The words follow the press itself: B, or Android's back.
- **Questions (rc16):** the button that deletes, clears or restores has the accent, the focus is on Cancel. A lone "OK" or "Close" is quiet. Only "Stop" is red.
- **Values (rc16):** every slider opens the window for a value; only Touch controls, the Mii editor and the quick menu over a game keep theirs in the row; in the quick menu they are locked at first.
- **Background blur (rc16):** 0 to 30, 12 at first, Hearth's while Match Hearth is on. It is in the backup, as every setting; an older backup without it gives 12.
- **Backup before an update (rc16):** also with "Weekly backup" off; without a Hearth folder Skewer asks, with the focus on "Not now".
- **Corners of a cover (rc16):** 14 on Continue, 8 in Builds.
- **The rows of a game's page** stay 50 high: six rows of 54 don't fit in 16:9 without scrolling.
- **Brightness** is only the game's window: no permission, nothing saved, gone with the game.
- **Tour (rc16):** no card covers what it marks, and a test says so for every card in every shape, also in the quick menu's tour. Card 3 on a square screen has short words, keeps its
  full width, and the library gives way until the whole game stands clear (this replaced his choice of 31 December, there only). With large letters it is narrower and stands beside the game.
- **Windows over a game (rc16)** have hints as Peanuts' lists there: one button "A" and its word, else "A Select" and "B Back", only what works, only with a controller. None while a press is
  awaited or the keyboard is open (`SkewerHints`). Where they have no room, they stand in the buttons' row.
- **Narrow words (rc16):** "Update", "Next" and "55 min in all" on the small cards, "Map, second screen", "Leftovers". Words get shorter, never the letters smaller.
- **"Press the button you use to confirm" (rc16):** Start cancels, and nothing has the focus there.
- **About (rc16):** only "About Skewer", "Source code" and "Licences". "Games Skewer can build" opened nothing; Peanuts' list of games was never taken over.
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
- **Setup (rc16):** "Only while charging" is only in Settings. The tour's first card says "Next".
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
- Google's check of developers from 2027 on concerns all seven apps. Paul decides about it before the full versions.

## Learned the hard way

- **Two processes, one settings file:** the library and the game overwrite each other's Android settings. What the game writes gets a file of its own
  (`SkewerFeel`, `skewer-menu-tour-seen`).
- Peanuts' unseen windows can take the focus: `SkewerSheets` takes it from them again. A window's `p.at` has to be read in the composition, not only in a `SideEffect`.
- `BoxWithConstraints` round the row that gets the first focus loses it. Android counts a list's height before its rows have their look (`SkewerWindow.rows`).
- A picture test of anything that moves for ever hangs for 30 minutes: switch the animations off first, as every walk does. One class for each start of the
  setup: Compose keeps the first test's main thread. Compose lays out only when it draws.
- A local name `app` in a test hides the package `app.hearth`. The page of the drivers shows live data from the internet in the walks.
- The emulator's walk presses fixed buttons: after a change of a menu, look at its pictures too. It stops when Skewer is not in front (`here`), and starts Skewer anew
  before it counts pages in the settings (`fresh`). `wait.sh` finds no run when the newest commit has `[skip ci]`: read that run by its number.
- The emulator's job sometimes hangs before it starts: run only that job again.
- `gh` works with `gh api` and `gh run`; other commands may be blocked. Releases: `repos/robsretroroom/skewer_native/releases/tags/v0.3.0-rcN`.
- GitHub lists rc9 before rc10; the app compares the versions itself.
