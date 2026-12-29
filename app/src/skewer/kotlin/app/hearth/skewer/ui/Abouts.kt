package app.hearth.skewer.ui

/** The most letters a text of Peanuts' may have to stand in "About this setting" as it is. That panel does not scroll; AboutTest measures every text. */
internal const val ABOUT_MOST = 125

/** Peanuts' longer texts in short, by the title of their row, where Skewer has no text of its own ([R.about]). */
internal val ABOUTS: Map<String, String> = mapOf(
    // Settings
    "Update and DLC folder" to "Updates and DLC as NSP or NSZ files. Skewer finds the game they belong to. Open it to take it off the list; its files stay.",
    "Frontend pictures" to "Covers and pictures that ES-DE or Cocoon collected. A game takes its cover from there. Skewer only reads the folder.",
    "Add folder" to "Skewer asks what is in it, then you pick it. Add as many as you like, also on an SD card.",
    "Load NSP / XCI directly" to "Builds and plays these files without a copy, which saves gigabytes. The files and your keys have to stay where they are.",
    "Free up space" to "Deletes your copy of a game that is built already. The game keeps playing. A later update needs your copy again.",
    "Played" to "The time you played in Skewer, counted only while a game runs. A game's own time is on its page.",
    "Ignore PCs" to "A builder on a computer can show here what it does for this device. On, Skewer doesn't read that. Commands by adb still work.",
    "Firmware" to "From your own console, as a folder or a .zip. Skewer takes its fonts and Mii parts from it. Use the same version as your keys.",
    "Console language" to "The language and region every game starts in. A game can have a language of its own, in its options.",
    "CRT filter" to "The picture as an old TV shows it, with its lines and its curve. A game can have its own, and the quick menu changes it at once.",
    "CRT filter on the bottom screen" to "The same look on a game's companion on the second screen. From Android 13, and not beside the game.",
    "Frame generation" to "Draws frames between the game's own: smoother, with a little more delay. ZeroFG is built in, LSFG needs your own Lossless.dll.",
    "Learn shaders while playing" to "Remembers a game's effects and has them ready at its next start, so nothing shows up late. A game can have its own choice.",
    "Controller: in-game panel" to "How a controller opens the quick menu: pressed, on Game; held, on the tab you used last.",
    "Quick menu button" to "A shortcut of your own that opens the quick menu, for a controller without Back. Android's Back always opens it.",
    "Match main screen brightness" to "The companion's screen follows the brightness of the main one. Off, each screen keeps its own. From the next game start.",
    "Companions" to "Pages made for one game, such as its map or its items, that show while you play. Get, update or remove them here.",
    "Companion beside the game" to "On a device with one screen the game and its companion share it, while a controller is connected.",
    "Companion on a TV" to "While you play on this device, the TV shows the companion. With Play on the TV it is the other way round.",
    "TV and monitors" to "What a connected TV shows. System leaves it to Android. Play on the TV starts a game there, and this screen goes black.",
    "Arrange screens" to "Where the picture sits when it leaves black bars. It counts for all games, and is kept for each shape of screen.",
    "amiibo pictures" to "Loads each picture from AmiiboAPI on GitHub when a page shows it, and keeps it here. Off, nothing is loaded.",
    "Sounds" to "Soft sounds for each step and choice. Silent when Android's touch sounds are off or the device is on silent.",
    "Place in games" to "Where small messages show over a game: from the top, or from the left or right at the bottom. In Skewer they show at the top.",
    "Pop-up time" to "How long a message stays. A warning stays half as long again. With TalkBack on, Android's own time counts.",
    "Build kits" to "What Skewer needs to know of a game to build it. New games and fixes come as new kits. Each is signed, and Skewer checks it.",
    "Mod kits" to "They fit a mod to your version of the game. An installed mod changes only when you update it.",
    "Frame generation options" to "The frame rate to reach and how many frames are added. LSFG's Lossless.dll is chosen here too.",
    "Saves folder" to "One folder for the saves of all games. They are copied there and stay when Skewer is uninstalled. Nothing is deleted.",
    "Smooth Experience" to "A game starts and plays without technical details or notices over it. The log keeps every detail.",
    "Preparing graphics notice" to "No notice while a game makes graphics in the background. At first parts of the picture may be missing for a moment.",
    "Play with other apps' sound" to "Off, starting a game pauses music or a video. On, they go on. A phone call always pauses the game. From the next game start.",
    "Send log" to "Sends the newest log of a game to peanuts-native.dev, after you say how the game runs. The first time you sign in there.",
    "My reports" to "Your reports on peanuts-native.dev with their answers, and the versions that fix them.",
    "peanuts-native.dev" to "Links this player to an account there, so Skewer can send your reports and logs. Unlink takes the link away on both sides.",
    "Developer view" to "Shows the messages only testers need over the game. Off, they go into the log only.",
    // A game's own
    "Display" to "Fit keeps the game's shape with bars, Stretch fills the screen, and Fill lets a game that can draw this shape fill it.",
    "Controller layout" to "The touch layout of this game: the one for all games, your own, or one from its build kit. Editing a kit's makes it yours.",
    "Report how it runs\u2026" to "A report with your device, driver and versions, for the Peanuts build kits' page on GitHub. You see it first and send it yourself.",
)
