A test build of Skewer, based on Peanuts Native 0.2.3. Expect rough edges. It installs over 0.3.0-rc2 and keeps your games, builds, saves and settings.

## New
- **Accent "Flare":** a glowing red-orange, the last one under Settings, Look and sound. Everything around it is grey instead of brown, in Dark, Light and AMOLED.
- **Hearth's game folder** can be turned off again, in the setup and in Settings, Hearth. It says how many games are in that folder. Turning it off deletes no files.

## Fixed
- Games open again after you close Skewer with B and open it again.
- Games are no longer missing when a folder is added, or when Skewer starts, while the library is still being read.

## Changed
- A game that only needs a build kit says so, and a game without one says "There is no build kit for this game yet."
- "Pictures from Hearth" is gone from "Add a folder": it only ever read folders of ES-DE and Cocoon. A folder you had set is still in Settings, Library.
- The GPU driver page names the game it was opened from. The word beside A says what it does on each row there, and in "Colors of the buttons".
- A download of unknown size shows an empty bar while animations are off.

## Known
- Not tried yet on a real device: closing one game for another, the self-test, and the whole build with the new pages.
- The frame rate overlay keeps its own warm colors with every accent.
- The pages behind Play together are still Peanuts' own.

Skewer only runs games you dumped yourself. It contains no games, keys or firmware.

Skewer is a fork of [Peanuts Native](https://github.com/igawa6/peanuts-native) by igawa6, davdxpx and its contributors, and is GPL-3.0. The source is the commit this release points to; all notices are in `app/NOTICE.md`. GitHub's ZIP of the source does not contain the Firelight kit. Its source is here: https://github.com/robsretroroom/firelight_kit/tree/58b6d5c
