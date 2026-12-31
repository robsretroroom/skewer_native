# Skewer's own files

Everything that is Skewer's and not Peanuts Native's lives here. Peanuts' files only get the few lines that call it.

| Folder or file | What it holds |
|---|---|
| `kotlin/app/hearth/skewer/` | Skewer's own screens: the splash |
| `java/app/hearth/skewer/FireHud.java` | The Firelight colours of the frame rate overlay, which Peanuts' own drawing uses |
| `res/` | Icon, start window, Fraunces (OFL, `FRAUNCES-OFL.txt`) |
| `VERSION` | Skewer's own version (0.3.0-rc14). Build kits go by Peanuts' version, never by this one |

The Firelight kit is not in here: it is the Git submodule `firelight_kit` in the root of the repository. The build writes its files in with the package
`app.hearth.skewer.firelight` (`app/build.gradle`). After cloning: `git submodule update --init firelight_kit`. Never change it here.
