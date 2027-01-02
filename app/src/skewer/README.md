# Skewer's own files

Everything that is Skewer's and not Peanuts Native's lives here. Peanuts' files only get the few lines that call it.

| Folder or file | What it holds |
|---|---|
| `kotlin/app/hearth/skewer/` | What belongs to no single screen: the look (`SkewerLook`), the backup, the switches after a restore, sounds, the logo and the splash |
| `kotlin/app/hearth/skewer/ui/` | Skewer's own screens, in Compose: library, game page, builds, settings, setup, tours, windows. `Words.kt` holds the words and the order of the rows |
| `java/app/hearth/skewer/` | What Peanuts' own views need: the colours of the quick menu and of the frame rate overlay, the handle of the quick menu |
| `java/dev/peanuts/ui/` | The bridge to Peanuts (`SkewerBridge`) and the order of the settings (`SkewerSections`) |
| `res/` | Icon, start window, Fraunces (OFL, `FRAUNCES-OFL.txt`), sounds |
| `test/` | The tests. They draw every screen and compare it with `pictures/` |
| `pictures/` | What every screen looked like in the last version |
| `baseline/` | The profile that makes the first start faster |
| `ci/` | What GitHub runs: the walk on the emulator, the comparison of the pictures, `wait.sh` |
| `backup-keys.txt` | Every setting, sorted into what a backup holds and what stays on the device |
| `CHANGES.md` | The notes of the next release; its first three points stand in the update window |
| `VERSION` | Skewer's own version (0.3.0-rc34). Build kits go by Peanuts' version, never by this one |

The Firelight kit is not in here: it is the Git submodule `firelight_kit` in the root of the repository. The build writes its files in with the package
`app.hearth.skewer.firelight` (`app/build.gradle`). After cloning: `git submodule update --init firelight_kit`. Never change it here.
