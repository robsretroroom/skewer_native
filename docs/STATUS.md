# Skewer: where things stand

1 January 2027. How we work is in [AGENTS.md](../AGENTS.md), at its end under "Skewer".

**Newest test version: 0.3.0-rc31**, a pre-release, tag `v0.3.0-rc31`, version code 299931, kit alpha (`283e6b6`, 44 in the code). Before it: rc16, kit 43 (`e81ab4d`). Based on Peanuts Native 0.2.3.
From this round on all Firelight apps share one number, so rc17 to rc30 never existed. The round stands in `rounds/rc31.md` of `firelight_kit`.
`main` holds Peanuts 0.2.3 and Paul's README; nothing of 0.3.0 is merged. The signing key's certificate has the SHA-256 `9bc86b47d3e1392d…`.

## List for the next version

It is **0.3.0-rc32 with kit beta** (`19a74001638a2c45a4d34cec4704b7b51d2f56a1`, 45 in the code). It starts when Paul says "start".

- **The round** (Paul, 2 January, 06:52): `rounds/rc32.md` on main of `firelight_kit`, "For every app", "See-through menus" and "Skewer". Read it again at the start, it still changes. The points below come on top.
  The switch "See-through menus" gets into the backup by itself (the store "skewer"), so **stop before the release and report**.
- **"See-through menus", Skewer's windows by the round's table** (looked through on 2 January; Paul's answer to the unclear ones is open). Peanuts' lists count as "only a list": Skewer leaves out their Cancel or Close.
  - *Glass:* the Start menu, the menu on X, the small menu beside a round button, "View", and every list to choose one thing from, without buttons: "Sort by", what a row can do (X), the choices of the settings and of a game's page,
    Player 1, a waiting build, "Who's playing?", a Mii's menu, the countries, where to import a pack, a driver or a mod from. The quick menu's ground over a game.
  - *Solid:* questions, windows with buttons, several to choose (DLC), sliders, typing, "Press the button you use to confirm", updates, changelog, licences, messages, tours, the setup, every small window over a game, and all about backups and
    saves, also as a list: "Restore a backup", "Which Hearth folder?", "Make a Hearth folder?", "Backups of ...", "Restore / Import / Copy ... save", "Import which?", "Games with their own layout" (it resets one), the panel with the earlier saves,
    and what a row can do on the pages of saves and backups.
  - *Fits no line, solid until Paul says otherwise:* a text with rows to answer it ("Where should your saves go?", "Firmware", "Add a folder"), windows that show running work ("Bringing saves over", "Reading the releases"),
    and "<user>'s saves", which only opens a game.
  - The quick menu on the second screen has no game behind it: solid.
- **Seen in the code on 2 January:** B counts on the way down only (`Layer.pressed`), so a B let go here does nothing already; `Closing.back` has to wait for the release, also on the setup's first step. The hints of a window and of the menu on X stand on
  a band today (`WindowPlace`, `OptionsMenu`): `band = false` there. `GameCapture.look` and `GameActivity.look` are there for the quick menu's still.
- **"Join a room" and "Host a room", opened from a game's page** (Paul, 1 January, 22:38; `LocalPage`, `PlayTogether`, `RoomsView`). **First a picture of both pages** in 16:9, 4:3, square and on a phone, upright and sideways; only then build.
  1. The same frame as Skewer's other pages, as the guide has it: the header with the time and the battery, the hints at the bottom, room below the header, a list that fades out at its end, no grey scroll bar over the rows.
  2. The focus is always visible, and everything can be reached with the controller and by touch.
  3. A room one can join has no check: it looks as if it were chosen already. Only the room that was picked is marked. "Build first" and "Checking…" stay.
  4. A long room name takes two lines where it doesn't fit in one.
  5. What the pages do stays: looking for rooms, the code, joining and hosting. Over a running game nothing changes. "Join a room" stays without its "Back" button (rc31).
- **"Button mapping", the handheld has A and B in the wrong places** (Paul, 1 January, 22:41, on his Retroid: A is at the right there, and he set it so). Decided, see below.
  - Cause: for the built-in controls Peanuts takes Android's places (`PadSetup.parts`: BUTTON_A at the bottom, BUTTON_B at the right); only the AYN Thor is known to be otherwise (`defaultParts`). "Button layout" and
    "Letter on the button" are not asked. The old controller picture had the same places.
  - Paul's answers (22:44): his right button acts as A in games, so it sends BUTTON_A and only the places in the picture are wrong. **No letters on the drawn buttons.** What a button does doesn't change.
  - Android says which button was pressed, never where it sits. Decided (22:45): the place counts in this order: what the controller's own set-up found (`PadPrefs.parts`, it asks for each place), then
    one more question in "Learn the confirm button", in the settings and in the setup: "Where is it?", "Right" or "Bottom", each with the handheld and that button lit; from it X and Y follow. Without an answer as today.
    Never by the model alone: some handhelds can switch what their buttons send. A mockup of the question before it is built.

## Open faults

- **Spyro Reignited Trilogy** (Peanuts' engine): on hold until Peanuts 0.3.0, then look again first. Send no report before Paul says so.
  - The logs and the report's draft are in Paul's handover zip of 28 December. He keeps it; it never goes into the repo. Ask him for it then.
  - Movies are too dark: each declares color type 3 and the game converts it as full range. `DM_MOVIE_NV12_COLORSPACE` = 2 made no visible
    difference; no log proves yet that it reached the movies.
  - He is almost unlit on the loading screens, handheld and docked. Ruled out: his lamp's shadow map, missing textures, skipped draws, `DM_VK_ZSHARE`,
    `DM_VK_TBUF_STATIC`, `DM_VK_PSO_ASYNC`, waits on unfenced syncs. A frame capture would show more.
  - Its newest kit asks for `movies.eos-last-time` (Peanuts #1311), which comes with 0.3.0.
- **Large letters on a phone held upright** (rc31, test pictures): on the settings card "Mods and cheats" the line below the name is cut. The card is the kit's; it is on the guide chat's list for the next kit.
- **Large letters on a square screen** (rc16, seen only in test pictures): a few words still end in "…": lines of the game page's rows and the small cards beside Continue. Paul leaves that as it is for now.
- **The dark moment at a start from Hearth** (rc12 only covers a start from Roost): the picture goes dark to about 75 % for less than a tenth of a second.
  - Paul's "hold" by `makeCustomAnimation` stays out: the game's screen lives in a task of its own, and between two tasks Android 14 and 15 leave out an app's
    own animations (`DefaultTransitionHandler.loadAnimation`: `ANIM_CUSTOM` only when it is no task) and play their slide. That would break his condition.
  - Not proven: the black ground of the game's `SurfaceView` may shine through while the window fades in; half of half of the picture would be just these 75 %.
    A next try would have to leave the start of the game and the engine's surface as they are. Only Paul's device can show it.

## Only Paul can try

- The glass of the Start menu and the menu on X on the device, on Light and on Dark (rc31).
- "Button mapping" over a real game: the handheld with the pressed button lit, also with a separate controller (rc31).
- "This session" over a real game: saving and sharing the picture, on a square screen too (rc31).
- "Join a room" with a real room: "Checking…" on its row, and the start (rc31).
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
- `BoxWithConstraints` round the row that gets the first focus loses it. Android counts a list's height before its rows have their look (`SkewerWindow.rows`).
- A picture test of anything that moves for ever hangs for 30 minutes: switch the animations off first, as every walk does. One class for each start of the
  setup: Compose keeps the first test's main thread. Compose lays out only when it draws.
- A local name `app` in a test hides the package `app.hearth`. The page of the drivers shows live data from the internet in the walks.
- The emulator's walk presses fixed buttons: after a change of a menu, look at its pictures too. It stops when Skewer is not in front (`here`), and starts Skewer anew
  before it counts pages in the settings (`fresh`). `wait.sh` finds no run when the newest commit has `[skip ci]`: read that run by its number.
- In Robolectric a list scrolls on to its end at the first row below the edge (`STATE SIGHT` in the walks' log). On the emulator the row with the focus stays in sight (`emu-look-*`).
- A chat's own workspace can compile Skewer (`compileReleaseUnitTestKotlin`); Maven may refuse the library that draws the pictures, then the tests only run on GitHub.
- The emulator's job sometimes hangs before it starts: run only that job again.
- `gh` works with `gh api` and `gh run`; other commands may be blocked. Releases: `repos/robsretroroom/skewer_native/releases/tags/v0.3.0-rcN`.
- GitHub lists rc9 before rc10; the app compares the versions itself.
