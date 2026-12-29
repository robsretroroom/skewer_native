- **Backup of your settings:** in Settings, System, with "Back up now", "Weekly backup" and "Restore". It lies in Backups in the Hearth folder.
- **It holds what you can't get back otherwise:** every setting, your players, your own Miis, your amiibo with what games wrote on them, and the pictures you chose.
- **The setup finds it:** "Restore a backup" stands on its first step, before anything it would replace.

A test version of Skewer, based on Peanuts Native 0.2.3. Expect rough edges. It installs over 0.3.0-rc6 and keeps your games, builds, saves and settings.

## New
- "Weekly backup" is on at first and keeps the newest ten. It makes one when Skewer starts and something changed. Without a Hearth folder there is none; "Back up now" can make the folder.
- Not in the backup: games, builds, saves, keys, firmware, sign-ins, mods, cheat files, imported amiibo files, and what belongs only to this device, such as folders and the driver. Which mods and cheats are on is in it. Saves keep their own backup, on a game's page.
- "Restore" puts a backup's settings in place of yours, and Skewer starts again. Players, Miis and amiibo that are only on this device stay, and so does an amiibo a game has written to since. Mods and cheats have to be installed to get their switch back.
- While the SD card with the Hearth folder is out, Skewer says "Hearth folder not found" and writes nothing anywhere else.
- **In the setup:** after "Restore a backup" Skewer starts again and the setup goes on. Match Hearth, "Use Hearth's button layout" and the confirm button stay as they are when you set them by hand there.

## Changed
- The heading over the accent colours names the one with the focus. With Flare it says that its surfaces are grey, and while Skewer matches Hearth it says "Set in Hearth".

## Fixed
- In lists that scroll, the row with the focus stands clear of the soft fade at the edge.
- "Questions and answers" in Settings, System no longer says "Short ones, by topic" twice.

## Known
- Not tried yet on a real device: a restore with real Miis, amiibo and pictures, and one with Hearth on the device.
- A mod or cheat file you install after a restore starts switched on, also when it was off in the backup.
