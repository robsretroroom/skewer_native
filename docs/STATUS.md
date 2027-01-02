# Skewer: where things stand

2 January 2027. How we work is in [AGENTS.md](../AGENTS.md), at its end under "Skewer".

**Newest test version: 0.3.0-rc32**, a pre-release, tag `v0.3.0-rc32`, version code 299932, kit beta (`d27003c`, 45 in the code). Before it: rc31, kit alpha (`283e6b6`). Based on Peanuts Native 0.2.3.
All Firelight apps share one number since rc31, so rc17 to rc30 never existed. The rounds stand in `rounds/` of `firelight_kit`.
`main` holds Peanuts 0.2.3 and Paul's README; nothing of 0.3.0 is merged. The signing key's certificate has the SHA-256 `9bc86b47d3e1392d…`.

## List for the next version

- **Seen in the code on 2 January, not reported by anybody:** the game's process asks Hearth too (`Themes.start`, `askHearth`) and then writes the whole file "skewer" from what it read at its start. A setting changed in the app
  while a game runs could be lost that way when Hearth changes something at the same time. Look at it: over a game only keep Hearth's answer, and write nothing.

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

- The sounds of the quick menu and of the windows over a real game: one for each press, also at the very first opening; louder, softer and off as set in the app while the game runs (rc32).
- "See-through menus" on and off, on Light and on Dark: the Start menu, the menu on X, "View", "Sort by" (rc32).
- The quick menu with glass over a real game: its ground shows the blurred game at once, and opening it doesn't stutter (rc32).
- "Place of the button" on "Right": the handheld in "Button mapping" lights the button that is pressed, over a game too (rc32).
- A B held on the library and let go closes Skewer only then, and Hearth does nothing with it (rc32).
- "Join a room" and "Host a room" with a second device: the code typed with Android's keyboard, the room's page, the start (rc32).
- "Button mapping" over a real game: the handheld with the pressed button lit, also with a separate controller (rc31).
- "This session" over a real game: saving and sharing the picture, on a square screen too (rc31).
- The chime: a check for updates, a finished download, one that didn't work; once, and never over a game (rc31).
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

- **Sounds over a game (rc32, 2 January):** the quick menu and the small windows sound like the rest of Skewer, one press, one sound (`MenuSounds`). The chime and Peanuts' messages stay silent there, and nothing plays while no menu is open.
- **A list on the rooms' pages that goes on** shows a part of its next line (`Peek` in `SkewerRooms`): lower rows or a little more air between them, never smaller letters (rc32).
- **Two pages scroll since rc32 and stay so**, both on a phone held upright: "Look and sound" by one row, and the settings' cards with large letters.
- **See-through menus (rc32, 2 January):** the switch is in the backup, off at first. Glass: menus and lists to choose one thing from, without buttons, and the quick menu's ground over a game.
  Solid: every window with buttons, sliders, typing, several to choose, messages, tours, the setup, everything about saves and backups, also as a list; and what fits no line of the guide's table: a text with rows
  to answer it ("Where should your saves go?", "Firmware", "Add a folder"), windows that show running work, "<user>'s saves", and the quick menu on a second screen. A list opened from a window with buttons is solid too.
- **Join a room, Host a room, the page of a room, "Play without Wi-Fi" (rc32):** a small lit ember stands where a check stood. The panel keeps its whole edge, only its rows fade. Every row takes the focus, also one that
  is only read; "A" leaves the bar where it does nothing. What doesn't fit in the panel goes to the end of the list. Typing stays with Android's keyboard.
  The way to the hotspot stands at the end of the list, as each room on the way there takes the panel.
- **Where the confirm button sits (rc32):** asked after its letter, once; the row "Place of the button" stands below "Letter on the button", is never locked, and isn't in the backup. The answer belongs to the button that confirms
  (A or B), the other three follow. It is stored as where Android's A sits, so "Button layout" doesn't turn the picture. What the controller's own set-up found counts first. Only the picture changes, no letters on it.
- **Every version (1 January):** compare every changed screen in 16:9, 4:3, square and on a phone, upright and sideways, also with large letters. Check all of them to the end first. If something is
  cut off, overlaps, or starts to scroll that didn't before, stop once and show Paul all of it together, with a proposal for each.
- **The tour shows the library as Grid (rc31)**, whatever view the player has: in List and Showcase a card covered the game it marks, or marked nothing. The view itself is never changed or stored;
  it is back with the tour's end, and after a tour that was closed in the middle.
- **Join a room (rc31):** no "Back" button, in no shape (the arrow and B do it), and "Code" only once a room is chosen. The focus moves to what comes in its place.
- **A row that Hearth sets (rc31):** A does nothing there, makes no sound and has no hint. Only a tap says "Hearth sets this. See Settings, Hearth".
- **Button mapping (rc31):** no picture on 4:3, square and upright. On a square screen with a controller the eighth row needs a short scroll; that stays.
- **News and its chime (rc31):** with an ember or a coal the chime in place of the press's sound; without one silent right after a press. Never over a game, never while Skewer isn't in front.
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
- **Never make a lambda or a function reference inside a condition of a page** (`if (x) FireHint("A", …, onClick = h::start)`): when the condition turns, Compose builds the whole page anew and the focus is stuck. Make it above
  (`SkewerRooms.HostPage`).
- Compose's `delay` counts with the world's clock, also in a test that moves its own: what a page asks for every few milliseconds comes late there. Let the test wait in real time until it shows (`OverGamePadTest`).
- The kit's `FreshFrames` was tried on 2 January and taken out again: the full run took as long with it as without (Robolectric 4.14.1, a new process for every class).
- `BoxWithConstraints` round the row that gets the first focus loses it. Android counts a list's height before its rows have their look (`SkewerWindow.rows`).
- A picture test of anything that moves for ever hangs for 30 minutes: switch the animations off first, as every walk does. One class for each start of the
  setup, and for every other test that waits for a picture (`HandoverTest`): Compose keeps the first test's main thread. Compose lays out only when it draws.
- A local name `app` in a test hides the package `app.hearth`. The page of the drivers shows live data from the internet in the walks.
- The emulator's walk presses fixed buttons: after a change of a menu, look at its pictures too. It stops when Skewer is not in front (`here`), and starts Skewer anew
  before it counts pages in the settings (`fresh`). `wait.sh` finds no run when the newest commit has `[skip ci]`: read that run by its number.
- In Robolectric a list scrolls on to its end at the first row below the edge (`STATE SIGHT` in the walks' log). On the emulator the row with the focus stays in sight (`emu-look-*`).
- A chat's own workspace can compile Skewer (`compileReleaseUnitTestKotlin`); Maven may refuse the library that draws the pictures, then the tests only run on GitHub.
- The emulator's job sometimes hangs before it starts: run only that job again.
- `gh` works with `gh api` and `gh run`; other commands may be blocked. Releases: `repos/robsretroroom/skewer_native/releases/tags/v0.3.0-rcN`.
- GitHub lists rc9 before rc10; the app compares the versions itself.
