# Skewer against the guide

31 December 2026. A report only: nothing was changed for it. Version 0.3.0-rc15 (kit 42, `cbb11ad`), compared with `FIRELIGHT.md` on `main` of `firelight_kit`,
commit `836da9d`. Looked at: the code, the pictures in `app/src/skewer/pictures`, and the emulator's pictures of the release run, which aren't in the repo.

- Pictures are named without `.jpg`. `ui/` is `app/src/skewer/kotlin/app/hearth/skewer/ui`, `peanuts/` is `app/src/main/java/dev/peanuts`.
- "My own decision": this app's chat, mostly from a comment in the code. "Don't know": no source was found.
- "Every shape": 16:9, 4:3, square, and a phone upright and sideways. What has no picture there stands in D.

| Part | Points |
|---|---|
| A. Different on purpose | 39 |
| B. Still to correct | 52 |
| C. Unclear in the guide | 18 |
| D. Not checked | 32 |


## A. Different on purpose

**A1. Tour, card "One game" on a square screen**
- Where: square, by touch and with a controller.
- Guide: "Screens" (Tours): a card 400 wide beside the item.
- App now: The card keeps its 400 and its whole text and lies over the upper part of the cover. The game's name stays in sight.
- Why: Paul decided it (31 December 2026, in this chat).
- Picture: `tour-square-3`, `tour-square-3-touch`. Code: ui/Tour.kt, Tour().
- Suggestion: keep it; the guide could name the square screen (see C).

**A2. Tour, buttons with large letters**
- Where: narrow screens with large letters.
- Guide: "Screens" (Tours): Back, Skip tour, and Next at the far right.
- App now: Where the three don't fit in one line, Next stands in a second line, still at the right.
- Why: my own decision: a word would be cut otherwise.
- Picture: no picture (a test measures it). Code: ui/Tour.kt, TourButtons().
- Suggestion: keep it.

**A3. Library, a tab "All"**
- Where: every shape, by touch and with a controller.
- Guide: "From the canvas to the code" (system tabs): there is no "All" tab, because covers have different shapes.
- App now: The tabs are All, Favorites, Recent, a line, Ready, To build. No counts.
- Why: my own decision: all covers here are square, and there are no systems.
- Picture: `home`, `home-43`, `up-home`, `search-square`. Code: ui/HomeScreen.kt, HomeScreen().
- Suggestion: keep it; the guide could say that this rule is only for Hearth and Cauldron.

**A4. Library, square covers**
- Where: every shape, by touch and with a controller.
- Guide: "Further decisions" (Cover shapes): five shapes.
- App now: Only square covers.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `home`, `up-showcase`. Code: ui/LibraryViews.kt, Cover().
- Suggestion: keep it.

**A5. Library, only three views**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (View): Grid, List, Showcase, in Hearth also Cards.
- App now: Grid, List, Showcase, stored as 0, 1, 2.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `home`, `home-list`, `home-showcase`, `home-view-choice`. Code: ui/LibraryViews.kt, chooseView().
- Suggestion: keep it.

**A6. Library, L2 and R2 jump to the next letter**
- Where: every shape with a controller.
- Guide: "Screen layout", 3 names the order of the hints, but no such jump.
- App now: L2/R2 "Letter" is the first hint. It leaves first when there is no room.
- Why: don't know.
- Picture: `home`, `home-43` (left out there). Code: ui/HomeScreen.kt, letter().
- Suggestion: keep it.

**A7. Library, two fingers change the size of the covers**
- Where: every shape, by touch.
- Guide: Nothing says it.
- App now: Six sizes, kept.
- Why: don't know.
- Picture: no picture. Code: ui/LibraryViews.kt, CoverGrid().
- Suggestion: keep it.

**A8. Library, two small cards beside Continue**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Home and lists): only the Continue tile.
- App now: "Update found" and "Next on the fire" stand beside it, or under it held upright.
- Why: don't know.
- Picture: `home`, `home-43`, `up-home`. Code: ui/HomeScreen.kt, TopCards().
- Suggestion: keep it.

**A9. Continue on a 4:3 screen**
- Where: 4:3.
- Guide: "Screens": the Continue tile of the kit.
- App now: A narrower card of Skewer's own: a smaller cover, only the play sign, the name in up to two lines.
- Why: my own decision: the name had no room beside the two other cards.
- Picture: `home-43`, `home-43-long`. Code: ui/HomeScreen.kt, ContinueNarrow().
- Suggestion: keep it.

**A10. What A, X and Y do in the library**
- Where: every shape, by touch and with a controller.
- Guide: "Lessons from Hearth" (Taps): first tap selects, second starts; in Skewer one tap opens the page.
- App now: One tap or A opens the game's page, X its options, Y the favorite; Continue plays at once.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there) and the guide.
- Picture: `home`, `game`. Code: ui/HomeScreen.kt, tap().
- Suggestion: keep it.

**A11. Start menu, "Build all"**
- Where: held upright, by touch and with a controller.
- Guide: "Shared parts" (Start menus): a fixed order, then what is only there in some cases.
- App now: "Build all" is the last row, only held upright; sideways the tab "To build" has the button.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `menu-start-up`, `home-build`. Code: ui/HomeScreen.kt, StartMenu().
- Suggestion: keep it.

**A12. Game page, areas as rows beside the name**
- Where: 16:9 and 4:3 sideways.
- Guide: "Screens" (Game page): logo, details, Play, Options, Favorite.
- App now: At the right stand up to seven rows: Picture and speed, Mods and cheats, Companion, Saves, Build kit, Storage. Held upright they are in the menu.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there) for what the menu holds; for the rows themselves: don't know.
- Picture: `game`, `game-all`, `up-game`, `menu-page-up`. Code: ui/GameScreen.kt, GameScreen(), AreaTile().
- Suggestion: keep it.

**A13. Game page, no logo of the game**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Game logos): the logo in a fixed box.
- App now: Always the name in the serif.
- Why: my own decision: there is no source for logos of these games.
- Picture: `game`, `up-game`. Code: ui/GameScreen.kt, GameScreen().
- Suggestion: keep it.

**A14. Settings, Skewer's own cards**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Settings): what the app does, then the shared three; Skewer isn't in the list of examples.
- App now: Library, Building, Playing, Second screen, Mods and cheats, Saves, Hearth, then the shared three.
- Why: Paul decided it (comment in SkewerSections.java: "Skewer's ten settings cards (Paul's choice)", the day isn't noted).
- Picture: `settings`, `up-settings`. Code: app/src/skewer/java/dev/peanuts/ui/SkewerSections.java, ALL.
- Suggestion: keep it; add Skewer's cards to the guide's list.

**A15. Settings, a search**
- Where: every shape, by touch and with a controller.
- Guide: "Screen layout", 1 names a search in the header; the settings' cards have none in the guide's picture.
- App now: Y or the round button opens a search over all settings.
- Why: don't know.
- Picture: `settings`, `settings-search`, `settings-search-result`. Code: ui/SettingsScreen.kt, SettingsSearchScreen().
- Suggestion: keep it.

**A16. Settings, group "Small messages"**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Messages): one line, 12 above the bar, 3 seconds.
- App now: Peanuts' own messages in the game have settings for place, time, size, number and sound.
- Why: don't know (they were in Peanuts already).
- Picture: `page-settings-look`, `pop-message-size`, `pop-place-in-games`. Code: ui/Words.kt, SETTINGS; peanuts/ui (Pop-ups).
- Suggestion: keep it.

**A17. System, no row for API keys**
- Where: every shape, by touch and with a controller.
- Guide: "Further decisions" (Same order everywhere): Backup has "Include API keys".
- App now: The row isn't there.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there): Skewer has none.
- Picture: `rows-backup`. Code: SkewerSections.java.
- Suggestion: keep it.

**A18. "What changed" is a page**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Update): a window with the installed version; Skewer's page stays.
- App now: A page with every version and its notes, also from the internet.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there) and the guide.
- Picture: `deep-changes`, `up-changes`. Code: ui/Reading.kt, ChangesPage().
- Suggestion: keep it.

**A19. About Skewer, one more line**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (About): what the app is, the copyright, what it is based on, the licence.
- App now: Also "Menu by davdxpx, design by Rob's Retro Room".
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `about`, `43-about`, `low-about`, `up-about`. Code: ui/AboutScreen.kt, AboutWindow.BASED.
- Suggestion: keep it.

**A20. "Accent colour" and American words**
- Where: every shape, by touch and with a controller.
- Guide: "Further decisions" (Same setting, same name): "Accent colour".
- App now: That name is British, every other word is meant to be American.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `rows-accent`. Code: ui/Words.kt, SWAPS.
- Suggestion: keep it.

**A21. Setup, a low screen**
- Where: a phone held sideways, or large letters.
- Guide: "Screens" (Setup): what a step holds scrolls, the words above it stay.
- App now: Below 400 units of height the sentence under the title scrolls with the step.
- Why: my own decision: only one row of cards stayed in sight otherwise.
- Picture: `setup-low-1` to `setup-low-5`, `walk-setup-low-2` to -5. Code: ui/SetupScreen.kt, `low`.
- Suggestion: keep it.

**A22. Setup, the last step has three buttons**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Setup): three buttons where their words fit.
- App now: Back, "Build later" and "Build all now". The main one always has the accent.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `setup-5`, `up-setup-360-5`, `up-setup-360-letters-5`. Code: ui/SetupScreen.kt, SetupScreen().
- Suggestion: keep it.

**A23. Splash each time the app opens**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Splash): after the setup.
- App now: The full one after every setup, and a short one of 1.5 seconds each time Skewer is opened from its icon.
- Why: don't know for the short one; Paul decided it (docs/STATUS.md, the day isn't noted there) that its sounds are final.
- Picture: `splash-9`, `splash-17`, `splash-43`, `splash-57`, `splash-80` (only the full one). Code: app/src/skewer/kotlin/app/hearth/skewer/SkewerSplash.kt, onOpen().
- Suggestion: keep it; the guide's sound table names Cauldron's short splash, Skewer's could stand there too.

**A24. The splash's sounds are not in the kit**
- Where: every shape, by touch and with a controller.
- Guide: "Sounds": a table with a splash sound for each app.
- App now: Skewer makes its own two in the same voice.
- Why: my own decision: `FireSounds` has none for Skewer.
- Picture: no picture. Code: SkewerSounds.kt.
- Suggestion: change the guide: name Skewer in the table, or take the sounds into the kit.

**A25. Starting a game**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Handover to Skewer, Handover from Roost).
- App now: Skewer's own moving picture: the cover becomes the round piece of the skewer. While shaders are prepared the bar fills, because they are counted. X "Play now".
- Why: the guide has it; for the counted bar: my own decision, the number is real.
- Picture: `start-game`, `start-move-1` to -3, `hand-29` to `hand-220`, `roost-note`, `roost-shaders`. Code: ui/Starting.kt.
- Suggestion: keep it.

**A26. Building a game: page, logo, steps**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (Skewer's own parts).
- App now: As the guide says; beside it "Next on the fire", and two switches in the bar.
- Why: the guide has it (Paul's decision); for the two switches: don't know.
- Picture: `build`, `build-none`, `build-stopped`, `up-build`. Code: ui/BuildScreen.kt.
- Suggestion: keep it.

**A27. Closing Skewer while a build runs**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Closing an app).
- App now: Never stops a build, a copy or a game. The words follow the press.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `home-close`, `home-close-touch`, `setup-close`. Code: ui/Closing.kt.
- Suggestion: keep it.

**A28. Quick menu, only Android's Back opens it**
- Where: in a game, by touch and with a controller.
- Guide: "Screens" (Each button has one job, Quick menus): Select.
- App now: Back opens it. Select is the game's minus and only closes the menu. A button of the player's own can be set.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `menu-game`, `paused`, `pop-press-a-button`. Code: peanuts/app/InGamePanel.java, backKey().
- Suggestion: keep it.

**A29. Quick menu, card "This session" above Resume**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (What a quick menu says and does): what is used most comes first.
- App now: The card stands first, but the menu opens on Resume.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `menu-game`, `menu-way-43-stop`, `menu-way-phone-stop`. Code: peanuts/ingame/GameRows.java.
- Suggestion: keep it.

**A30. Quick menu, red "Stop"**
- Where: every shape, by touch and with a controller.
- Guide: "Colours, type and logos" (Red).
- App now: As the guide says: red, also in the question after it.
- Why: the guide has it (Paul's decision).
- Picture: `menu-stop-focus`. Code: peanuts/ingame/GameRows.java, footer().
- Suggestion: keep it.

**A31. Quick menu, no picture on "Back to Hearth" when narrow**
- Where: 4:3, square, phone upright.
- Guide: "Screens" (The two ways out): with Hearth's logo or the books.
- App now: On a narrow menu the symbol goes, so that no word is cut.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there).
- Picture: `menu-way-43-letters-back`, `menu-way-phone-letters-back`. Code: peanuts/ingame/GameRows.java.
- Suggestion: keep it.

**A32. Quick menu, its size and letters can be set**
- Where: every shape, by touch and with a controller.
- Guide: "Screen layout" and "Further decisions" (Text size) know no such setting.
- App now: Tab with the sliders: "Size" and "Text".
- Why: don't know (it was in Peanuts already).
- Picture: no picture. Code: peanuts/app/SidePanel.java, "This menu".
- Suggestion: keep it.

**A33. Windows over a running game**
- Where: in a game, every shape.
- Guide: "Shared parts" (Dialogs): the kit's `FireDialogCard`.
- App now: They are Android's own windows, dressed in the kit's colours, corners and buttons.
- Why: my own decision: Peanuts makes them, and its code should change as little as possible (AGENTS.md).
- Picture: `gamewin-dark-message`, `gamewin-dark-several`, `gamewin-dark-one`, `gamewin-light-message`. Code: app/src/skewer/java/dev/peanuts/ui/SkewerWindow.java.
- Suggestion: keep it.

**A34. Overlay with the frame rate**
- Where: in a game.
- Guide: "Colours, type and logos": it follows the accent, its warnings are yellow and red.
- App now: As the guide says. It stays dark with the Light look.
- Why: the guide has it; dark on Light: my own decision, it stands over a game.
- Picture: `overlay-pills`, `overlay-table`, `overlay-table-flare`. Code: app/src/skewer/java/app/hearth/skewer/FireHud.java; SkewerLook.hudPal().
- Suggestion: keep it.

**A35. Touch controls look like Peanuts'**
- Where: in a game, by touch.
- Guide: "Shared parts" (Touch controls): the name is for Cauldron and Skewer, the three styles are Cauldron's.
- App now: Peanuts' own look, with skins and colors to choose, and its own editor.
- Why: don't know.
- Picture: `deep-touch`, `deep-colors`. Code: peanuts/touch, peanuts/app/TouchEditor.java.
- Suggestion: keep it, and say in the guide that the three styles are Cauldron's alone.

**A36. Setting up a controller's buttons**
- Where: every shape, with a controller.
- Guide: "Screen layout", 3: the way out is the round button in the header, and hints that are pressed.
- App now: No back button in the header; the buttons are for a finger only; "Hold B" ends it.
- Why: my own decision: every press of the controller is an answer there.
- Picture: `deep-step`, `deep-step-done`, `up-step`. Code: ui/ControllerPages.kt, StepsScreen().
- Suggestion: keep it.

**A37. Second screen**
- Where: the second screen, by touch.
- Guide: "Focus" and "Screen layout" know only one screen.
- App now: No focus and no hints there; the game's page can be pure black, and moves a little against burn-in.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there) for the settings; no focus: my own decision, the controller never gets there.
- Picture: `second-library`, `second-build`, `second-game`, `second-game-black`, `second-start`. Code: ui/Second.kt.
- Suggestion: keep it.

**A38. Text size follows Android**
- Where: every shape, by touch and with a controller.
- Guide: "Further decisions" (Text size): Ember and Skewer up to 1.3 times.
- App now: As the guide says.
- Why: the guide has it.
- Picture: `windows-letters-many`, `up-setup-360-letters-5`. Code: ui/Kit.kt, SkewerTheme().
- Suggestion: keep it.

**A39. Restoring starts on Cancel and has no accent**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Dialogs): the main action has the accent; the focus starts on Cancel when something is deleted.
- App now: "Restore" is quiet and the focus stands on Cancel, because it replaces the settings of now. "Update anyway" has the accent.
- Why: Paul decided it (docs/STATUS.md, the day isn't noted there) (questions that replace something start on the safe button); the quiet look: my own decision.
- Picture: `setup-backup-question`, `update-no-backup`. Code: ui/Popups.kt, PopupCard(); SkewerSheets.careful().
- Suggestion: keep it; the guide could name "replace" beside "delete".


## B. Still to correct

**B1. On the list: "Clear the list?"**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Dialogs): no button on a window has the glass look.
- App now: Cancel and "Clear all" are glass.
- Why: a fault. Paul said yes to the change on 31 December 2026; it waits for "start".
- Picture: no picture (emulator only). Code: ui/BuildScreen.kt, Ask().
- Suggestion: correct it.

**B2. On the list: "Close" in About Skewer**
- Where: every shape, seen only by touch.
- Guide: "Shared parts" (Dialogs): a button that only closes is quiet.
- App now: It is glass while it hasn't the focus.
- Why: a fault. Paul said yes to the change on 31 December 2026; it waits for "start".
- Picture: `about`, `up-about` (with the focus). Code: ui/AboutScreen.kt, AboutCard().
- Suggestion: correct it.

**B3. No test for the quiet buttons**
- Where: all windows, the tour, the tips.
- Guide: "Shared parts" (Dialogs): each app has a test for this.
- App now: There is none.
- Why: the rule is new since 31 December 2026.
- Picture: no picture. Code: app/src/skewer/test, ListsTest or WindowsTest.
- Suggestion: correct it.

**B4. A button alone in a window has the accent**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Dialogs): a button that stands alone and only closes is quiet.
- App now: "OK" ("No log yet.") and "Close" beside "Remove" (Game folder) count as the main action: they are in the accent when the focus is elsewhere, and by touch.
- Why: don't know.
- Picture: `pop-skewer`, `pop-game-folder` (with the focus). Code: ui/Popups.kt, PopupCard(); SkewerSheets.read().
- Suggestion: correct it.

**B5. Hints of a window with one button**
- Where: every shape, wide or with a controller.
- Guide: "Screen layout", 3: if Close is the only button, only "A Close".
- App now: Only a button called "Close" gets this. With "OK" or "Cancel" the bar says "A Select" and "B Back".
- Why: don't know.
- Picture: `pop-skewer`, `popup-reading`. Code: ui/Popups.kt, PopupCard(), `shut`.
- Suggestion: correct it.

**B6. "A Select" on a greyed button of a window**
- Where: every shape with a controller.
- Guide: "Screen layout", 3: while a button is greyed, its hint leaves the bar.
- App now: The hint stays, and A only plays the sound for an end.
- Why: don't know.
- Picture: no picture. Code: ui/Popups.kt, PopupCard().
- Suggestion: correct it.

**B7. A window called only "Skewer"**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Errors): the title says what happened.
- App now: A window without a title of its own gets the app's name: "Skewer. No log yet.".
- Why: my own decision: Peanuts gives it no title.
- Picture: `pop-skewer`. Code: ui/Popups.kt, PopupCard().
- Suggestion: correct it: give those windows real titles.

**B8. The menu of a game keeps the page's hints**
- Where: library and game page, sideways and 4:3 with hints.
- Guide: "Screen layout", 3: an open window shows its own hints, the page's old ones never stand dimmed behind it; only menus that open from the bar keep it.
- App now: L2 R2 Letter, A Open, X Options, Y Favorite, Start Menu stand dimmed below the open menu. They do nothing then.
- Why: don't know.
- Picture: `home-options`, `menu-page-43`. Code: ui/HomeScreen.kt, OptionsMenu() and `hints`; ui/GameScreen.kt.
- Suggestion: correct it.

**B9. The hint for A on the Builds page**
- Where: 16:9 and 4:3 with a controller.
- Guide: "Screen layout", 3: the word says what the button does there.
- App now: "A Pause" (or "A Build all") stays, also when the focus is on a waiting game, a switch, History or "Choose games". A does something else there.
- Why: don't know.
- Picture: `build`, `build-none`. Code: ui/BuildScreen.kt, BuildScreen(), `hints`.
- Suggestion: correct it.

**B10. The hint for A on the game's page**
- Where: 16:9 and 4:3 with a controller.
- Guide: "Screen layout", 3: the word says what the button does there.
- App now: "A Play" stays when the focus is on the star, the menu or the back button.
- Why: don't know; for the rows at the right it changes to "Open".
- Picture: `game`, `game-plain`. Code: ui/GameScreen.kt, GameScreen(), `hints`.
- Suggestion: correct it.

**B11. The hint for A in Finished builds and on the cards**
- Where: 16:9 and 4:3 with a controller.
- Guide: "Screen layout", 3: the word says what the button does there.
- App now: "A Open" stays when the focus is on the back button or on "Clear all"; on the settings' cards the same with the back button.
- Why: don't know.
- Picture: `history`, `settings`. Code: ui/BuildScreen.kt, HistoryScreen(); ui/SettingsScreen.kt.
- Suggestion: correct it.

**B12. Hints for rows that aren't there**
- Where: Build kits and Companions with no games, with a controller.
- Guide: "Screen layout", 3: the same goes for an empty list.
- App now: The focus is on "Update all", and the bar says A Versions, X Remove.
- Why: don't know.
- Picture: no picture in the repo (the emulator's walk shows it). Code: ui/RowsPage.kt, hintsOf(); ui/Words.kt, KitsPage.
- Suggestion: correct it.

**B13. Library without access to files**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Empty screens, Permissions): logo, title, a sentence, one button; our own window says why first.
- App now: One row in a list, "Allow file access", on an empty page. The bar says "A Choose", and a tap on that hint opens the choice of a folder instead of the access.
- Why: don't know.
- Picture: `home-empty`. Code: ui/HomeScreen.kt, `accessNeeded` and `hints`.
- Suggestion: correct it.

**B14. Empty tabs "Ready" and "To build"**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Empty screens): one sentence and one button that fixes it.
- App now: "Build a game first", "New games show up here" and "In your game folder" have no full stop, and there is no button, so nothing has the focus.
- Why: don't know.
- Picture: no picture. Code: ui/LibraryViews.kt, Empty().
- Suggestion: correct it: full stops, and a button "To build" or "Look for new games".

**B15. The logo on empty pages isn't dim**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Empty screens): the logo is dim, and equally large everywhere (`FireDimMark`).
- App now: The library draws the whole logo in `markDim` at full strength; the page of a stopped game uses `FireDimMark`.
- Why: don't know; an old way to draw it.
- Picture: `none-favorites-wide`, `none-recent-wide`, `start-stopped`. Code: ui/LibraryViews.kt, Empty().
- Suggestion: correct it.

**B16. Empty pages that are only words**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Empty screens): logo or icon, serif title, a sentence, a button.
- App now: "Finished builds" shows one line of text; "Bring saves from Peanuts" has a title but no logo; Build kits, Companions and "Leftovers" show rows such as "No games yet"; "Go back to a save" shows a sentence.
- Why: don't know.
- Picture: `bring-none`, `pop-leftovers-and-old-files`; the others: no picture. Code: ui/BuildScreen.kt, HistoryScreen(); ui/BringPage.kt; ui/RowsPage.kt, RowList(); ui/SavesScreen.kt.
- Suggestion: correct it.

**B17. Wrong words on the Companions page**
- Where: 16:9 sideways.
- Guide: none; the text is simply wrong.
- App now: The panel says "Kits hold what Skewer needs to build a game", which is for Build kits. Both pages share it.
- Why: don't know.
- Picture: no picture in the repo (the emulator's walk shows it). Code: ui/Words.kt, PAGES["KitsPage"].
- Suggestion: correct it.

**B18. The background of Showcase and the upright game page**
- Where: Showcase in every shape, the game page held upright.
- Guide: "Surfaces" (Background): `fireBlur`, a setting "Background blur" from 0 to 30, Hearth's own value while Skewer matches it, a veil of 42 % and on Light 72 %.
- App now: A blur of its own with a fixed strength, stretched over the screen, 42 % and on Light 62 %. There is no setting, and Hearth's `backgroundBlur` isn't read.
- Why: don't know.
- Picture: `home-showcase`, `home-showcase-light`, `up-showcase`, `up-game`. Code: ui/LibraryViews.kt, SoftArt(), soften(); SkewerLook.askHearth().
- Suggestion: correct it.

**B19. The background fades a little slower**
- Where: Showcase.
- Guide: "Surfaces": it fades in 0.3 seconds.
- App now: 0.35 seconds.
- Why: don't know.
- Picture: no picture. Code: ui/LibraryViews.kt, SoftArt().
- Suggestion: correct it.

**B20. Clock on the picture of the game's page**
- Where: 16:9 and 4:3 sideways, only with a picture.
- Guide: "Screens" (Game page): the clock with the battery sits on a `FireArtLabel`.
- App now: Only the word "Library" has one; the clock stands bare on the picture.
- Why: don't know.
- Picture: `game`, `game-all`. Code: ui/GameScreen.kt; ui/Kit.kt, Screen().
- Suggestion: correct it.

**B21. The fade of the banner doesn't follow the name**
- Where: 16:9 and 4:3 sideways, names of two lines.
- Guide: "Screens" (Game page): both fades follow the name (`nameTop`).
- App now: A fixed value (`FireBannerSpec.NAME`).
- Why: don't know.
- Picture: `game` (one line; none with two). Code: ui/GameScreen.kt, `background`.
- Suggestion: correct it.

**B22. Showcase held upright, the play sign**
- Where: phone upright.
- Guide: "Shared parts" (The game page): a filled play sign; "Screens": Showcase upright is the game's page too.
- App now: The sign is only an outline there. On the game's page it is filled.
- Why: don't know.
- Picture: `up-showcase`, `up-game`. Code: ui/LibraryViews.kt, UprightShowcase(), ThumbRow().
- Suggestion: correct it.

**B23. Space between covers in Showcase**
- Where: Showcase sideways.
- Guide: "Focus": tiles that grow need 24 between each other.
- App now: 20.
- Why: don't know.
- Picture: `home-showcase`, `home-showcase-next`. Code: ui/LibraryViews.kt, Showcase().
- Suggestion: correct it.

**B24. Space between tiles on other pages**
- Where: amiibo, pictures of a player, sideways and upright.
- Guide: "Focus": 24 between tiles that grow, 12 to the header and the bar.
- App now: amiibo cards 14 apart and 10 between the rows, 6 below the tabs; round pictures 16 apart and 6 to the edge.
- Why: don't know.
- Picture: `deep-amiibo`, `deep-picture`, `page-pictureactivity`. Code: ui/FiguresPage.kt; ui/RowsPage.kt, PicturePage().
- Suggestion: correct it.

**B25. Covers that aren't square**
- Where: second screen; Finished builds.
- Guide: "Further decisions" (Cover shapes); docs/STATUS.md: covers stay square.
- App now: The second screen crops the cover to 3:4, Finished builds to 34 x 42.
- Why: don't know.
- Picture: `second-library`, `history`. Code: ui/Second.kt, SecondCardScreen(); ui/BuildScreen.kt, HistoryScreen().
- Suggestion: correct it.

**B26. Main button on the second screen**
- Where: second screen, by touch.
- Guide: "Screen layout" (Action buttons): the main action stands at the right.
- App now: "Play" and "Pause" of a build stand at the left, in the game "Pause" stands at the right.
- Why: don't know.
- Picture: `second-library`, `second-build`, `second-game`. Code: ui/Second.kt, SecondFrame().
- Suggestion: correct it.

**B27. The rows of the game's page are 50 high**
- Where: 16:9 and 4:3 sideways.
- Guide: "Screens" (Settings): a row is 52 high, 54 with a line under its title.
- App now: 50, 7 apart.
- Why: don't know; probably so that six fit.
- Picture: `game`, `game-all`. Code: ui/GameScreen.kt, AreaTile().
- Suggestion: look at it in a mockup: 54 may make the list scroll.

**B28. L1, R1 and a page's first row**
- Where: settings and the areas of a game, with a controller.
- Guide: "Screens": after L1 or R1 the focus is on the new page's first row; "Shared parts": a page itself opens on its first row.
- App now: It holds for L1 and R1 in the settings. A tap on a tab, a page opened from its card, and L1 and R1 in the areas of a game go back to the row that was left.
- Why: don't know.
- Picture: no picture. Code: ui/RowsPage.kt, `lastRow`, RowsPage() step() and tab().
- Suggestion: correct it.

**B29. Panels beside the deeper pages**
- Where: 16:9 sideways: Build kits, drivers, storage, Miis, pictures, What changed, Questions.
- Guide: "Screens" (Settings): the panel is 244 wide, never takes the focus and doesn't scroll.
- App now: 280 wide, for questions 360, for What changed and Bring saves half the screen or 300. They scroll, and some hold buttons and rows that take the focus.
- Why: my own decision: they aren't "About this setting", they hold drawings and buttons.
- Picture: `deep-kits`, `deep-storage`, `deep-picture`, `page-settings-app-questions-and-a`, `bring`. Code: ui/RowsPage.kt, Aside(), SideRow(); ui/AboutScreen.kt; ui/Reading.kt.
- Suggestion: change the guide: a rule for such panels (see C).

**B30. A button cut off in a panel**
- Where: Picture of a player with many colors, 16:9.
- Guide: "Shared parts": the buttons are never squashed.
- App now: "Use this" fades out at the lower edge of the panel; one has to scroll there.
- Why: don't know.
- Picture: `page-pictureactivity`. Code: ui/RowsPage.kt, PicturePage().
- Suggestion: correct it.

**B31. "About this setting" with buttons**
- Where: settings, Saves, 16:9.
- Guide: "Screens" (Settings): the panel never takes the focus.
- App now: "Change the picture", "Rename" and "Saves" stand in it and can take the focus.
- Why: don't know; X opens the same actions.
- Picture: `page-settings-users`, `deep-players`. Code: ui/RowsPage.kt, RowsPage(), `about`.
- Suggestion: correct it: there only for a finger.

**B32. Sliders in rows**
- Where: Touch controls, the Mii editor and others, with a controller.
- Guide: "Shared parts" (Sliders): Hearth's slider dialog.
- App now: Left and right change the row at once. Only "Sound volume" opens the window.
- Why: don't know.
- Picture: `deep-touch`, `up-row-mii`, `pop-sound-volume`. Code: ui/RowsPage.kt, BarRow().
- Suggestion: open the window as everywhere, or allow it in the guide for pages that show the effect beside it.

**B33. Search held upright by a finger, in the settings**
- Where: phone upright, by touch.
- Guide: "Shared parts" (Search): "Type above. Results show up here.".
- App now: "Results show up here." The library has the right words.
- Why: don't know.
- Picture: `up-search-finger` (the library's). Code: ui/Search.kt, pickLetters().
- Suggestion: correct it.

**B34. The field for Android's keyboard**
- Where: phone upright, by touch.
- Guide: "The same everywhere", 2: one look per element.
- App now: A field drawn by Skewer beside the kit's `FireField`; the one with several lines too.
- Why: my own decision: the kit's field takes no text from Android's keyboard.
- Picture: `up-search-finger`, `up-text-lines`. Code: ui/HomeScreen.kt, PhoneField(); ui/TextEntry.kt, PhoneLines().
- Suggestion: ask for it in the kit.

**B35. Text pages have no back button sideways**
- Where: text entry, 16:9 and 4:3.
- Guide: "Screen layout" (On a phone): the way out is always the round button in the header.
- App now: It is only there where no hints show. Sideways there is only "B Cancel".
- Why: don't know.
- Picture: `text-entry`, `text-one-line`, `text-lines`. Code: ui/TextEntry.kt, TextEntry().
- Suggestion: correct it.

**B36. "Go back to a save" held upright has no way out by touch**
- Where: phone upright, by touch, over a game.
- Guide: "Screen layout", 3: every action has a touch button; the way out is a round button in the header.
- App now: The sheet fills the whole width, so there is nothing beside it to tap, and no back button. Only Android's back closes it.
- Why: don't know.
- Picture: `up-row-saves`. Code: ui/SavesScreen.kt, SavesScreen().
- Suggestion: correct it.

**B37. The quick menu's handle does nothing**
- Where: in a game, by touch, sideways and upright.
- Guide: "Screens" (The quick menu moves): a finger pulls it shut by the handle, upright also by the tabs.
- App now: The handle is drawn, but no code answers a pull.
- Why: don't know.
- Picture: `menu-game`, `menu-way-phone-stop`. Code: app/src/skewer/java/app/hearth/skewer/MenuSheet.java; peanuts/app/SidePanel.java.
- Suggestion: correct it.

**B38. The quick menu's focus comes too early**
- Where: in a game with a controller.
- Guide: "Screens" (The quick menu moves): the focus goes in only when the menu is fully open; on the way buttons do nothing.
- App now: The focus is set as soon as the menu begins to move (0.24 s), and buttons work at once.
- Why: don't know.
- Picture: no picture. Code: peanuts/app/SidePanel.java, open().
- Suggestion: ask Paul: his menu opens fast, a press could get lost.

**B39. Order of the hints in the quick menu**
- Where: in a game with a controller.
- Guide: "Screen layout", 3: L and R keys, A, X, Y, B.
- App now: A Change, L1 R1 Tab, B Back.
- Why: don't know.
- Picture: `menu-hints`. Code: peanuts/ingame/Pop.java, menuHints().
- Suggestion: correct it.

**B40. Peanuts' words in the quick menu**
- Where: in a game.
- Guide: docs/STATUS.md (Words: American); "Further decisions": the same setting has the same name.
- App now: "Centre" (position of the picture), "Also on the bottom screen", "Hide while the bottom screen shows stats", "on the controller or the phone", "D-pad centre". Elsewhere it is "second screen" and "device".
- Why: don't know: these words don't go through say().
- Picture: no picture. Code: peanuts/app/SidePanel.java; peanuts/ingame/OverlayLook.java; peanuts/ui/QuickButton.java.
- Suggestion: correct it.

**B41. Messages that are Android's own**
- Where: every shape, by touch and with a controller.
- Guide: "Shared parts" (Messages): one pill, 12 above the bar, with an ember.
- App now: What Peanuts says on its pages ("Keys loaded", "No browser here", "1 game is in the build queue" and more) comes as Android's message or as Peanuts' note at the top.
- Why: don't know: Skewer never sends them on to its own pill.
- Picture: no picture. Code: peanuts/ui/Toasts.java, show(); ui/Message.kt.
- Suggestion: correct it.

**B42. A message before a restart**
- Where: after restoring a backup with missing pictures.
- Guide: "Shared parts" (Messages): never right before another app takes over; nobody can read it.
- App now: "Restored, but 2 pictures are not there any more" comes as Android's message, and Skewer starts again at once.
- Why: my own decision: it outlives the restart.
- Picture: no picture. Code: ui/BackupAsk.kt, go().
- Suggestion: correct it: show it after the restart.

**B43. The end of a build says "Starting"**
- Where: the last part of a build, every shape.
- Guide: "Lessons from Hearth": say the state.
- App now: The page shows "Starting" and the game's name, while the build's graphics are made. The true line stands small in the bar.
- Why: don't know: the kit's `FireStarting` has this word fixed.
- Picture: `build-graphics`, `up-row-graphics`. Code: ui/Overlay.kt, GraphicsScreen().
- Suggestion: correct it.

**B44. Two "Builds" on one page**
- Where: tab "To build", sideways.
- Guide: "Screens" (Setup): two buttons never do the same.
- App now: "Builds" stands beside "Build all" and once more at the left of the bar.
- Why: don't know.
- Picture: `home-build`. Code: ui/LibraryViews.kt, BuildBar().
- Suggestion: take the upper one away.

**B45. Two widths for the small menu**
- Where: rows and tiles, by touch.
- Guide: "The same everywhere", 2: one look per element.
- App now: The menu of a game is 300 wide (the kit's), the one behind a row's round button 260. The second one also can't scroll.
- Why: don't know.
- Picture: no picture. Code: ui/Kit.kt, TouchMenuHost().
- Suggestion: correct it.

**B46. Names on the Hearth page**
- Where: every shape, by touch and with a controller.
- Guide: "Further decisions" (Same order everywhere): Match Hearth, Use Hearth's button layout, Hearth folder.
- App now: The third row is called "Hearth's game folder", because it takes only the games' folder.
- Why: don't know.
- Picture: `deep-hearth`, `page-settings-hearth`. Code: ui/Words.kt, SETTINGS["hearth"].
- Suggestion: ask Paul: another name, or a real row "Hearth folder".

**B47. System has no group "Access"**
- Where: every shape, by touch and with a controller.
- Guide: "Further decisions" (Same order everywhere): Updates, Backup, Access, Help, About.
- App now: Files, alarms and notifications have no rows there. "Check this device" shows the access to files.
- Why: don't know.
- Picture: `page-settings-app`. Code: SkewerSections.java.
- Suggestion: correct it.

**B48. File access in the setup's first step**
- Where: every shape, by touch and with a controller.
- Guide: "Screens" (What a setup asks): Welcome, then what the app can't work without.
- App now: "File access" is a card of the first step; keys, firmware and games follow in the second.
- Why: don't know; a backup can only be found once the files can be read, and it is offered in the first step.
- Picture: `setup-1`, `setup-43-touch`, `up-setup-1`. Code: ui/SetupScreen.kt, SetupScreen().
- Suggestion: keep it, and allow it in the guide.

**B49. A black strip beside the camera**
- Where: phones with a camera in the screen, sideways.
- Guide: "Further decisions" (Phones keep clear of the camera): the background always fills the whole screen.
- App now: Outside a game no window asks for the room beside the camera. On the emulator a black strip stands there; I take it for Android's own strip.
- Why: don't know.
- Picture: no picture in the repo (the emulator's walk shows it). Code: app/src/skewer/res/values/skewer.xml, Theme.Skewer.
- Suggestion: correct it after a look on a phone.

**B50. The folder's README is out of date**
- Where: app/src/skewer/README.md.
- Guide: AGENTS.md calls it the description of Skewer's code.
- App now: It says that `kotlin` holds only the splash, and `FireHud.java` only the overlay.
- Why: my own fault.
- Picture: no picture. Code: app/src/skewer/README.md.
- Suggestion: correct it.

**B51. Spyro Reignited is too dark**
- Where: in that one game.
- Guide: nothing on it.
- App now: Movies are too dark and he is almost unlit on the loading screens.
- Why: a fault of the engine, on hold until Peanuts 0.3.0 (docs/STATUS.md).
- Picture: no picture, never one of a real `game`. Code: engine/gfx.
- Suggestion: wait for Peanuts 0.3.0.

**B52. A dark moment at a start from Hearth**
- Where: a start from Hearth.
- Guide: "Screens" (Handover to Skewer): nothing shows between the apps.
- App now: The picture goes dark to about 75 % for less than a tenth of a second.
- Why: a known fault (docs/STATUS.md), its cause isn't proven.
- Picture: no picture. Code: ui/Handover.kt.
- Suggestion: only Paul's device can show it; try again when he wants.


## C. Unclear in the guide

**C1. Corners of covers**
- Where: every shape.
- Guide: "The same everywhere", 7 is only for Hearth and Cauldron. For the big cover held upright it says 22, "Screens" (Showcase upright) says "the corners of the tiles".
- App now: Grid and Showcase 14, beside the list 18, list on a phone 6, search 8, Continue 10, the big one upright the corner of the tiles, Builds 7.
- Why: my own decision, place by place.
- Picture: `home`, `home-list`, `up-list`, `up-showcase`, `home-search-result`. Code: ui/LibraryViews.kt, ui/HomeScreen.kt, ui/BuildScreen.kt.
- Suggestion: change the guide: name Skewer in rule 7; then Continue gets 14 and Builds 8.

**C2. Star in a list**
- Where: every shape.
- Guide: "The same everywhere", 8 speaks of covers in "both apps".
- App now: 18 on covers, 15 in a row of the list, 18 on the button.
- Why: my own decision: smaller beside a time.
- Picture: `home-list`, `up-list`. Code: ui/LibraryViews.kt, GameRow().
- Suggestion: keep it; the guide could name rows.

**C3. Panels beside a list that aren't "About this setting"**
- Where: 16:9 sideways.
- Guide: "Screens" (Settings) has a rule only for "About this setting" (244). The licences have their own.
- App now: 280, with drawings, numbers, rows and buttons.
- Why: my own decision.
- Picture: `deep-kits`, `deep-storage`, `deep-drivers`. Code: ui/RowsPage.kt, Aside().
- Suggestion: change the guide: one width, and whether such a panel may hold buttons and scroll.

**C4. Width of `FireAboutPanel`**
- Where: 16:9 sideways.
- Guide: The guide says 244 in every app, the kit's part itself is 380.
- App now: Skewer passes 244.
- Why: the guide counts.
- Picture: `page-settings-look`. Code: ui/RowsPage.kt, RowsPage().
- Suggestion: change the kit: 244 as its own width.

**C5. Tour on a small screen**
- Where: square, 4:3, phone.
- Guide: "Screens" (Tours): 400 wide and beside the item, but not what counts when there is no room.
- App now: The width stays, and the card may cover a part of the item; its name stays in sight.
- Why: Paul decided it for the square screen (31 December 2026).
- Picture: `tour-square-3`, `tour-square-5`. Code: ui/Tour.kt, Tour().
- Suggestion: change the guide: say what gives way first.

**C6. Third button of a tour card**
- Where: narrow, large letters.
- Guide: The order is fixed, a second line isn't mentioned.
- App now: "Next" goes into a second line.
- Why: my own decision.
- Picture: no picture. Code: ui/Tour.kt, TourButtons().
- Suggestion: change the guide: allow it.

**C7. Name of A on the last card**
- Where: last tour card, with a controller.
- Guide: "In the hints A is always called Next … only a last card names what A does there".
- App now: "Start playing" in the library's tour, "Close the tour" in the quick menu's.
- Why: as the guide says; Paul's message for rc15 said always "Next".
- Picture: `tour-1` to `tour-5` (not the last card). Code: ui/Tour.kt, Tour(), menuSteps().
- Suggestion: keep it; Paul may confirm it.

**C8. Message over a running game**
- Where: in a game.
- Guide: "Sounds": no chime over a game. Where such a message stands isn't said.
- App now: 24 above the lower edge, 5 seconds, no sound.
- Why: my own decision: there is no hint bar there.
- Picture: no picture. Code: ui/Message.kt, overGame().
- Suggestion: change the guide: one place for all.

**C9. Words for B while typing**
- Where: text entry, with a controller.
- Guide: "Shared parts" (Search): "B Back". For other text pages nothing is said.
- App now: "B Cancel", because the text isn't kept.
- Why: my own decision.
- Picture: `text-entry`, `game-keys`. Code: ui/TextEntry.kt.
- Suggestion: keep it, and name it in the guide.

**C10. Keys and firmware, are they "something the player entered"?**
- Where: settings, Library, every shape.
- Guide: "Embers" (Something the player entered): an ember and "Set" at the right, else "Not set".
- App now: "Set, from your own console" stands under the title, at the right nothing; without them "Not set" and "Not added".
- Why: don't know.
- Picture: `page-settings-library`. Code: ui/Words.kt, SETTINGS["library"].
- Suggestion: change it to the ember and "Set", if the rule is meant for files too.

**C11. Arrow on the row "Confirm button"**
- Where: setup, first step, with Hearth's rows.
- Guide: "Screens" (The confirm button): the row has no value at its right. Is an arrow a value?
- App now: No value, but an arrow.
- Why: my own decision: it opens a window.
- Picture: `setup-low-1`, `setup-hearth-all`. Code: ui/SetupScreen.kt.
- Suggestion: keep it.

**C12. A setting in the setup's last step**
- Where: setup, "The fire is lit".
- Guide: "Screens" (What a setup asks): only what is needed, the rest is in Settings.
- App now: "Only while charging" stands there as a switch.
- Why: don't know.
- Picture: `setup-5`, `up-setup-360-5`. Code: ui/SetupScreen.kt, SetupScreen().
- Suggestion: ask Paul: it fits "Build all now", but it is in Settings too.

**C13. Is the quick menu's rule on movement meant for Skewer?**
- Where: in a game.
- Guide: "Screens" (The quick menu moves) ends with "Hearth and Wildfire work the same"; Skewer isn't named, though its room and tabs follow the same part.
- App now: It slides in 0.24 s and out in 0.18 s; pulling and the late focus are missing (see B).
- Why: don't know.
- Picture: `menu-game`. Code: peanuts/app/InGamePanel.java, slideIn(), slideOut().
- Suggestion: change the guide: name Skewer, or leave it out.

**C14. Icon of the last tab of the quick menu**
- Where: in a game.
- Guide: "The sliders are for settings", but Quick settings has "two switches".
- App now: The sliders, for the settings of this menu.
- Why: my own decision.
- Picture: `menu-game`. Code: SkewerMenuLook.kt.
- Suggestion: keep it.

**C15. Sideways, a page of several actions in the bar**
- Where: 16:9: Build kits, Mii editor, Bring saves.
- Guide: "Screen layout", 3: the left has one button of the app's own, on its main screen; settings and windows have none. Other pages aren't named.
- App now: Up to two glass buttons stand there: "Update all", "Import…", "Undo", "Random".
- Why: my own decision: they belong to the whole page.
- Picture: `deep-kits`, `deep-mii-edit`, `deep-report`, `history`. Code: ui/RowsPage.kt, DeepPage(), `barLeft`.
- Suggestion: change the guide: allow it on such pages.

**C16. Hints at the first card of the settings**
- Where: settings, 16:9.
- Guide: "On the cards, L1 and R1 both open that page", the hint's word isn't given.
- App now: "L1 R1 Page"; held upright they are left out.
- Why: my own decision.
- Picture: `settings`, `up-settings`. Code: ui/SettingsScreen.kt.
- Suggestion: keep it.

**C17. Drawings with colors of their own**
- Where: controllers, 16:9 and upright.
- Guide: "Colours, type and logos": no colour is written into a screen.
- App now: The drawn controller has its own dark and light greys; with Flare they turn grey through `pal.tint`.
- Why: my own decision: it is a picture of a thing.
- Picture: `deep-step`, `flare-pad-dark`, `flare-pad-light`. Code: ui/SkewerPad.kt.
- Suggestion: keep it, and name such drawings in the guide.

**C18. A picture for every screen, in which shapes?**
- Where: every shape.
- Guide: "A new or changed screen" asks for a picture of every screen, not for every shape.
- App now: Most pages have one, 16:9 and dark. The walks open the settings and windows on the smallest screen too, but keep no picture.
- Why: my own decision, to keep the runs short.
- Picture: see D. Code: app/src/skewer/test.
- Suggestion: change the guide: say which shapes every page needs.


## D. Not checked

Screens and shapes without a picture, then what only Paul can try.

**D1. Settings pages in 4:3, square and on a phone**
- Where: all ten pages.
- Guide: "A new or changed screen": a picture for every screen.
- Now: Only the cards and "Look and sound" have an upright picture. The walk opens the pages on a phone held sideways, without pictures.
- Why: my own decision, to keep the runs short.
- Nearest picture: `up-settings`, `up-rows-accent`. Code: ui/RowsPage.kt, RowsPage().
- Suggestion: a picture with the next version that touches it.

**D2. Windows of the settings in 4:3 and square**
- Where: all that begin with `pop-`.
- Guide: "A new or changed screen": a picture for every screen.
- Now: Only 16:9. The kit's window with invented content was looked at on a phone, upright and with large letters.
- Why: my own decision, to keep the runs short.
- Nearest picture: `windows-up-several`, `windows-letters-several`. Code: ui/Popups.kt, PopupCard().
- Suggestion: a picture with the next version that touches it.

**D3. Deeper pages in 4:3, square and on a phone sideways**
- Where: Build kits, folders, drivers, storage, Miis, amiibo, touch controls, controllers.
- Guide: "A new or changed screen": a picture for every screen.
- Now: 16:9, a few upright; none in 4:3 or square.
- Why: my own decision, to keep the runs short.
- Nearest picture: `up-storage`, `up-amiibo-one`, `up-changes`, `up-step`. Code: ui/RowsPage.kt, DeepPage(); ui/MiiEditPage.kt; ui/FiguresPage.kt.
- Suggestion: a picture with the next version that touches it.

**D4. Game page in 4:3, square and on a phone sideways**
- Where: with a picture, without one, not built yet.
- Guide: "A new or changed screen": a picture for every screen.
- Now: Only its menu was drawn there.
- Why: my own decision, to keep the runs short.
- Nearest picture: `menu-page-43`. Code: ui/GameScreen.kt, GameScreen().
- Suggestion: a picture with the next version that touches it.

**D5. Library: list and Showcase in 4:3, square and on a phone sideways**
- Where: both views.
- Guide: "A new or changed screen": a picture for every screen.
- Now: Only the grid in 4:3; square only below the menu and the tour.
- Why: my own decision, to keep the runs short.
- Nearest picture: `home-43`, `menu-start-square`. Code: ui/LibraryViews.kt, GameList(), Showcase().
- Suggestion: a picture with the next version that touches it.

**D6. Empty tabs "Ready" and "To build", no folder, no games**
- Where: every shape.
- Guide: "A new or changed screen": a picture for every screen.
- Now: No picture of the four pages.
- Why: my own decision, to keep the runs short.
- Nearest picture: `none-favorites-wide` (Favorites). Code: ui/LibraryViews.kt, Empty().
- Suggestion: a picture with the next version that touches it.

**D7. Builds, Finished builds, a stopped build in 4:3 and square**
- Where: four pages.
- Guide: "A new or changed screen": a picture for every screen.
- Now: 16:9 and upright only.
- Why: my own decision, to keep the runs short.
- Nearest picture: `build`, `up-build`, `up-row-stopped`, `up-row-history`. Code: ui/BuildScreen.kt.
- Suggestion: a picture with the next version that touches it.

**D8. Setup in 4:3 and square, all steps**
- Where: steps 1 to 5.
- Guide: "A new or changed screen": a picture for every screen.
- Now: 4:3: all steps, some only from the walk. Square: only the third step.
- Why: my own decision, to keep the runs short.
- Nearest picture: `walk-setup-43-2` to -5, `setup-square-cards`. Code: ui/SetupScreen.kt, SetupScreen().
- Suggestion: a picture with the next version that touches it.

**D9. Search in 4:3, search of the settings upright**
- Where: by touch and with a controller.
- Guide: "A new or changed screen": a picture for every screen.
- Now: None.
- Why: my own decision, to keep the runs short.
- Nearest picture: `search-square`, `up-search-pad`. Code: ui/Search.kt, SearchPage(); ui/SettingsScreen.kt.
- Suggestion: a picture with the next version that touches it.

**D10. Quick menu: its other tabs in 4:3, square and upright**
- Where: Performance, Display, Mods and cheats, Controls, the menu itself.
- Guide: "A new or changed screen": a picture for every screen.
- Now: 16:9 for Performance, Display, General and Controls. In the other shapes only the tab Game and a session. The tab Mods and cheats has no picture at all.
- Why: my own decision, to keep the runs short.
- Nearest picture: `ink-controls`, `ink-general`, `menu-session-up`. Code: peanuts/app/SidePanel.java; peanuts/ingame/Rail.java.
- Suggestion: a picture with the next version that touches it.

**D11. "Go back to a save", Paused, Starting, a stopped game in 4:3 and square**
- Where: over a game.
- Guide: "A new or changed screen": a picture for every screen.
- Now: 16:9; upright only the saves and the start.
- Why: my own decision, to keep the runs short.
- Nearest picture: `saves`, `up-row-saves`, `up-start`. Code: ui/SavesScreen.kt; ui/Overlay.kt; ui/Starting.kt.
- Suggestion: a picture with the next version that touches it.

**D12. Second screen in other shapes**
- Where: upright or 16:9.
- Guide: "A new or changed screen": a picture for every screen.
- Now: Only a landscape screen of about 4:3.
- Why: my own decision, to keep the runs short.
- Nearest picture: `second-game`. Code: ui/Second.kt.
- Suggestion: a picture with the next version that touches it.

**D13. Light, AMOLED and Flare on the settings and deeper pages**
- Where: every shape.
- Guide: "From the canvas to the code": nothing else changes.
- Now: Looked at on the library, the game page, the builds, the setup, the quick menu, the start and one page of rows; not on the deeper pages.
- Why: my own decision, to keep the runs short.
- Nearest picture: `rows-light`, `flare-accents-light`. Code: app/src/skewer/kotlin/app/hearth/skewer/SkewerLook.kt.
- Suggestion: a picture with the next version that touches it.

**D14. Large letters outside windows, setup and tour**
- Where: every shape.
- Guide: "Further decisions" (Text size).
- Now: Tests look for cut words in some menus. No pictures of the library, the settings or the game's page.
- Why: my own decision, to keep the runs short.
- Nearest picture: `windows-letters-many`. Code: ui/Kit.kt, SkewerTheme().
- Suggestion: a picture with the next version that touches it.

**D15. Camera in the screen, sideways**
- Where: a phone.
- Guide: "Further decisions" (Phones keep clear of the camera).
- Now: Tested upright only.
- Why: my own decision, to keep the runs short.
- Nearest picture: `up-camera`. Code: ui/Kit.kt, Screen(), Ground().
- Suggestion: a picture with the next version that touches it.

**D16. Editor of the touch controls and the controls over a game**
- Where: in a game, by touch.
- Guide: "Shared parts" (Touch controls).
- Now: Only the emulator's walk shows the editor; its pictures aren't in the repo. I looked at one: its tools don't use the kit's parts.
- Why: don't know; nobody looked yet.
- Nearest picture: no picture. Code: peanuts/app/TouchEditor.java; peanuts/touch.
- Suggestion: a picture with the next version that touches it.

**D17. Peanuts' own pages in a game**
- Where: companion beside the game, Arrange screens, amiibo card, Play together.
- Guide: "A new or changed screen": a picture for every screen.
- Now: None of them was looked at.
- Why: don't know; nobody looked yet.
- Nearest picture: no picture. Code: peanuts/companion; peanuts/amiibo; peanuts/local.
- Suggestion: look at it on the device.

**D18. Error windows and the page after a crash**
- Where: every shape.
- Guide: "Shared parts" (Errors, Crash).
- Now: A stopped game has its page. When Skewer itself crashes nothing of its own shows; I didn't test it.
- Why: don't know; nobody looked yet.
- Nearest picture: `start-stopped`. Code: peanuts/app/ExitWatch.java, OnCrash; ui/Starting.kt.
- Suggestion: a picture with the next version that touches it.

**D19. Pictures with old sample words**
- Where: settings, players, tabs.
- Guide: "Picture comparison".
- Now: The invented data still says "Players and saves", "Graphics", "Screens", and the cards have longer lines than the real ones, so three of them look cut. The emulator shows the real, short ones.
- Why: my own fault, the tests were not renamed.
- Nearest picture: `settings`, `deep-players`, `rows-look-matched`. Code: app/src/skewer/test (HomeShotsTest, PagesShotsTest).
- Suggestion: renew the invented data.

**D20. Movement, sounds and vibration**
- Where: every shape.
- Guide: "Sounds", "Focus", "Screens".
- Now: Read in the code, not seen or heard.
- Why: don't know; nobody looked yet.
- Nearest picture: no picture. Code: ui/Kit.kt; app/src/skewer/kotlin/app/hearth/skewer/SkewerSounds.kt, SkewerFeel.
- Suggestion: look at it on the device.

What only Paul can try on a device. No picture can show it; the code is named at the same screen in A or B; suggestion: try it when it fits.

- **D21.** Brightness in the quick menu in a real game, also on a second screen, and that Android's own is back afterwards.
- **D22.** Closing with B and with Android's back while a build runs.
- **D23.** "Go back to a save" in a real game; "Stop" and "Back to Hearth", also from the second screen.
- **D24.** The tour and the setup with the G2's controller: the printed letters, Start skips the tour, "Confirm button".
- **D25.** On a phone held upright: the strip beside the camera; sideways: whether a black strip stands beside it.
- **D26.** A start from Roost and from Hearth: nothing shows between the apps, and the picture doesn't go dark.
- **D27.** An update with a Hearth folder, with its card out, and with two Hearth folders.
- **D28.** Restoring a backup with real Miis, amiibo, pictures, mods and cheats.
- **D29.** Windows over a real game: several choices, "Play together", closing one game for another, a cancelled build.
- **D30.** The graphics self-test: the emulator ends it.
- **D31.** How the quick menu feels: the handle, the speed, a press while it still moves.
- **D32.** How loud the splash and the messages are beside a game.
