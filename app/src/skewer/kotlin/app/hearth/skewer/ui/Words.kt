package app.hearth.skewer.ui

import app.hearth.skewer.firelight.FireIcons
import app.hearth.skewer.firelight.FireSettingWords
import app.hearth.skewer.firelight.FireTheme

/**
 * Skewer's words and order over Peanuts' rows (Paul's boards). Peanuts' hidden pages stay the ones that know every setting; this says what each of their rows is
 * called here, which line stands under it, what its value looks like and where it stands. A row this table does not know keeps Peanuts' words and stands after the
 * others of its group, so nothing Peanuts adds or moves is ever lost.
 */
internal class Line(
    val item: PageItem, val title: String = item.title, val sub: String? = null, val value: String = "", val about: String? = null, val name: String = title,
    val ember: Boolean? = null, val locked: Boolean = false,
    /** The buttons that belong to this row, in Skewer's words. */
    val acts: List<Line> = emptyList(),
    /** Drawn as a card in a row of cards: a player, a Mii. */
    val card: Boolean = false,
    /** The value as a button of the controller. */
    val cap: Boolean = false,
    /** An icon in front of it, in a menu of choices. */
    val icon: List<String>? = null,
) {
    val kind get() = item.kind
    /** Whether the controller stops here. */
    val stops get() = kind == PageItem.ROW || kind == PageItem.SLIDER || kind == PageItem.FIELD || kind == PageItem.BUTTON
}

/** A page as it is shown: its words, the buttons of its bar, and the panel beside the list. */
internal class Laid(
    val title: String, val sub: String?, val lines: List<Line>, val bar: List<Line> = emptyList(), val aside: List<Line> = emptyList(), val asideTitle: String? = null, val asideText: String? = null,
    /** The word of A on a row. */
    val verb: String = "Select",
    /** That word for a row that does something else, "" where A changes nothing; null: [verb]. */
    val verbs: ((PageItem) -> String?)? = null,
    /** A page Peanuts draws with something of its own: shown larger. */
    val picture: PageItem? = null,
    /** Large at the top of the panel beside the list: an icon, or a number or verdict ([asideTitle]). */
    val icon: List<String>? = null, val big: Boolean = false,
    /** The page's own tabs, and the word of L1 and R1; without [tabRow] they are only that. */
    val tabs: List<Line> = emptyList(), val tabWord: String = "Page", val tabRow: Boolean = true,
    /** Cards over the whole width instead of a list. */
    val grid: Boolean = false,
    /** Rows in the panel beside the list. */
    val sideRows: List<Line> = emptyList(),
    /** The buttons stand under the number beside the list, not in the bar. */
    val barBeside: Boolean = false,
    /** Colours to choose from. */
    val dots: List<Line> = emptyList(),
    /** What X and Y do on the page, whatever has the focus. */
    val x: Line? = null, val y: Line? = null, val all: Boolean = false,
    /** There is nothing to list: what the page says instead, and the button that helps. */
    val bare: Bare? = null,
)

/** The words of an empty page ([EmptyPage]). [help]: Peanuts' button that helps there, by its words; null where none does. */
internal class Bare(val title: String, val text: String, val help: String? = null)
/** Peanuts' words for a page with nothing in it, and Skewer's. */
private val BARE = mapOf(
    "No games yet" to Bare("No games yet", "Your games show up here once they are in the library."),
    "Everything is up to date" to Bare("Everything is up to date", "Skewer looks again tomorrow.", "Check now"),
    "Nothing waits" to Bare("Nothing waits", "Everything here works with this Skewer."),
    "Nothing from a file" to Bare("Nothing from a file", "What you import from a file shows up here."),
    "Nothing to show yet" to Bare("Nothing to show yet", "Skewer hasn\u2019t looked for anything yet.", "Check now"),
    "No game with that name" to Bare("No game with that name", "Try a part of it."),
    "Nothing to clean up." to Bare("Nothing to clean up", "Leftovers and old files show up here when there are any."),
)
private fun bare(p: RowsFacts, l: List<PageItem>): Bare? = if (p.key != "KitsPage" && p.key != "Storage") null else l.firstNotNullOfOrNull { BARE[it.title] }

/** Beside the list of the companions, where the build kits say what a kit is. */
private const val COMPANION = "Extra pages for one game, such as a map or your items, live while you play. They show on a second screen, on a TV or beside the game."

/** One row's words. [from]: Peanuts' title; one that ends in * matches what begins so. */
internal class R(
    val from: String, val title: String? = null, val sub: ((PageItem) -> String?)? = null, val value: ((PageItem) -> String?)? = null, val about: String? = null, val name: String? = null, val ember: ((PageItem) -> Boolean?)? = null,
) {
    fun fits(t: String) = if (from == "*") true else if (from.startsWith("*")) t.endsWith(from.drop(1)) else if (from.endsWith("*")) t.startsWith(from.dropLast(1)) else t == from
}

internal class G(val name: String, vararg val rows: R)

internal class PageWords(
    val title: String? = null, val sub: ((List<PageItem>) -> String?)? = null, val groups: List<G> = emptyList(), val verb: String = "Select", val asideTitle: ((List<PageItem>) -> String?)? = null, val aside: String? = null,
    /** Peanuts' texts and buttons that Skewer says elsewhere or has as a button of the controller. */
    val drop: Set<String> = emptySet(),
    /** Buttons for the bar at the bottom left, by Peanuts' words, and what they say here. */
    val bar: List<Pair<String, String>> = emptyList(),
    /** Beside the list, everything in its middle under an icon of the accent. */
    val icon: List<String>? = null,
    /** A verdict or a number that stands large beside the list, and the line under it. */
    val big: ((List<PageItem>) -> Pair<String, String>?)? = null,
    val tabs: ((PageItem) -> Boolean)? = null, val tabWord: String = "Page", val tabRow: Boolean = true,
    val grid: Boolean = false,
    /** Rows, by Peanuts' words, that stand beside the list. */
    val side: List<R> = emptyList(),
    val x: Pair<String, String>? = null, val y: Pair<String, String>? = null,
    /** Y ticks everything. */
    val all: Boolean = false,
    val barBeside: Boolean = false,
    /** Two texts after each other are a name and its line. */
    val couples: Boolean = false,
    /** The first row, in front of every heading, is the page's verdict. */
    val bigRow: Boolean = false,
    /** A button right after a row belongs to it. */
    val after: Boolean = false,
    /** A text, a line and a button after each other are one row ("Turnip 25.3", "9 MB", Install). */
    val pairs: Boolean = false,
    /** A name, its texts and a row of buttons of which one is on are one row with a choice ("Auto", "On", "Off"). */
    val chips: Boolean = false,
    /** Ticks are embers, and what stands after the last dot of a row is its value. */
    val ticks: Boolean = false,
    /** The page has other pages inside it, told apart by their heading: their words. */
    val home: String? = null, val inside: PageWords? = null,
    /** Rows gathered on a page of their own, opened by a row in front of the first of them. */
    val fold: Fold? = null,
    /** The page is called after what it shows. */
    val named: ((List<PageItem>) -> String?)? = null,
    /** What A does on a row, where it is not [verb]; "" for nothing. */
    val verbs: ((PageItem) -> String?)? = null,
)

/** Rows ([fits]) that get a page of their own ([words]) behind one row. */
internal class Fold(val group: String, val title: String, val sub: String, val fits: (PageItem) -> Boolean, val words: PageWords)

private fun t(s: String?): (PageItem) -> String? = { s }
private fun before(cut: String): (PageItem) -> String? = { it.line.substringBefore(cut) }
private val plain: (PageItem) -> String? = { it.line }

/** Peanuts' words as Skewer says them: a device, not a phone; the second screen; press, not tap. */
internal fun say(s: String): String {
    if (s.isEmpty()) return s
    var x = s
    for ((a, b) in SWAPS) x = a.replace(x, b)
    return x
}
private val SWAPS = listOf(
    // the one name for scanning; "Rescan" alone is the key of Peanuts' row
    Regex("\\bthen Rescan\\b") to "then look for new games", Regex("\\bRescan your games\\b") to "Look for new games", Regex("\\bRescan(?=[, ])") to "Look for new games",
    Regex(" Settings \u203A Library \u203A Add folder \u203A Frontend pictures takes them from ES-DE or Cocoon\\.") to "", Regex("\\bFrontend pictures\\b") to "Pictures from ES-DE or Cocoon",   // not in Add a folder any more
    Regex("Settings \u203A Console\\b") to "Settings \u203A Library",   // Skewer keeps the keys and the firmware there
    Regex("\\bPhone's language\\b") to "The device's language", Regex("\\bThe phone's clock\\b") to "The device's own", Regex("\\bThis phone\\b") to "This device", Regex("\\bthis phone\\b") to "this device", Regex("\\bphone's\\b") to "device's", Regex("\\bphones\\b") to "devices", Regex("\\bPhone\\b") to "Device", Regex("\\bphone\\b") to "device",
    Regex("\\bBottom screen\\b") to "Second screen", Regex("\\bbottom screen\\b") to "second screen", Regex("\\bin-game menu\\b") to "quick menu", Regex("\\bIn-game menu\\b") to "Quick menu", Regex("\\bOn Home\\b") to "In the library", Regex("\\bon Home\\b") to "in the library", Regex("\\bHome shows\\b") to "the library shows",
    Regex("\\bTap to\\b") to "Press to", Regex("\\bTap the\\b") to "Press the", Regex("\\btap its tile\\b") to "open its page",
    Regex("(?<![Aa]ccent )([Cc])olour") to "$1olor", Regex("\\bUsers\\b") to "Players", Regex("\\busers\\b") to "players", Regex("\\bUser\\b") to "Player", Regex("\\buser\\b") to "player", Regex("\\bpop-ups\\b") to "messages", Regex("\\bPop-ups\\b") to "Messages", Regex("\\bpop-up\\b") to "message", Regex("\\bPop-up\\b") to "Message",
    Regex("a peanut\\b") to "a fire", Regex("Peanuts' stand") to "Skewer's stand", Regex("Peanuts' own stand") to "Skewer's own stand", Regex("Peanuts' own card") to "a plain card", Regex("\\bPeanuts Native's launcher\\b") to "Skewer", Regex("the Peanuts tab") to "the quick menu",
    Regex("Tap ") to "Press ", Regex("\\bThe app\\b") to "Skewer", Regex("\\bthe app\\b") to "Skewer", Regex("\\bThis app\\b") to "Skewer", Regex("No games yet: \\+ Add game first\\.") to "No games yet.", Regex("\\bon GitHub\\b") to "on GitHub",
)

/** "/storage/emulated/0/Games" is "Internal storage, Games". */
internal fun place(path: String): String {
    val first = path.substringBefore(" \u00B7 ").trim()
    val inner = "/storage/emulated/0"
    return when {
        first == inner -> "Internal storage"
        first.startsWith("$inner/") -> "Internal storage, " + first.removePrefix("$inner/").replace("/", ", ")
        first.startsWith("/storage/") -> "SD card" + first.removePrefix("/storage/").substringAfter('/', "").let { if (it.isEmpty()) "" else ", " + it.replace("/", ", ") }
        else -> first
    }
}

/** The words after a row's name: a short one is its value at the right, a longer one the line under it. */
internal fun splitLine(line: String): Pair<String?, String> {
    if (line.isBlank()) return null to ""
    if (line.length <= 24 && ". " !in line) return null to line
    val i = line.lastIndexOf(" \u00B7 ")
    if (i > 0 && line.length - i - 3 <= 18) return line.substring(0, i) to line.substring(i + 3)
    return line to ""
}

private const val IN_HEARTH = "Skewer matches Hearth, so this is set there. To choose it here, turn off Match Hearth on the Hearth page."

/** The settings pages, by the key of Peanuts' section. */
internal val SETTINGS: Map<String, List<G>> = mapOf(
    "library" to listOf(
        G("View",
            R("View", sub = t("How your games are shown"), value = plain, about = "A grid of covers, a list or the showcase. In the library, the menu has it too."),
            R("Open game page first", sub = { SkewerPages.letter() + " opens the page, not the game" }, about = "On, the button that confirms opens a game's page. Off, the game starts at once, and its page is in its options."),
            R("Sort by", sub = t("Recent always goes by last played"), value = plain, about = "The order of your games. What cannot be played yet stands at the end. In the library, the menu has it too.")),
        G("From your console",
            R("Keys", sub = { if (it.line.startsWith("Needed")) "From your own console" else "Set, from your own console" }, value = { if (it.line.startsWith("Needed")) "Not set" else "" }, about = "The prod.keys of your own console. Skewer needs them to read your games. They never leave this device."),
            R("Firmware", sub = { if (it.line.startsWith("Used by")) "From your own console" else it.line.substringBefore(". ") }, value = { if (it.line.startsWith("Used by")) "Not added" else "" })),
        G("Folders",
            // every game folder says the same of itself: where it is, and how many games are in it
            R("Game folder*", "Game folder", { place(it.line).ifEmpty { "Not chosen yet" } }, { x -> x.line.takeIf { it.startsWith("/") }?.let(dev.peanuts.ui.SkewerBridge::gamesOf) ?: "" }, "Where Skewer looks for the games you dumped yourself. As many folders as you like, also on an SD card."),
            R("Add folder", "Add a folder", t("Games, updates, builds or saves")), R("Rescan", "Look for new games", t(null), t("")),
            R("Folders", "All folders", t("What each one is used for")), R("Update and DLC folder*", sub = { place(it.line) }, value = t(""))),
        G("Games", R("Played", "Play time", value = plain, sub = t(null))),
        G("Pictures", R("Frontend pictures", "Pictures from ES-DE or Cocoon", sub = { it.line.takeIf { l -> l.startsWith("/") }?.let(::place) ?: it.line })),
    ),
    "building" to listOf(
        G("Builds",
            R("Only while charging", sub = t("A new build waits for the charger"), about = "Building uses the whole chip. With this on, a build that is running goes on, but the next one waits until you plug in."),
            R("Overnight", sub = t("From 23:00 to 7:00"), about = "New builds start only at night. A build that runs at 7:00 goes on; the next one waits for the next night."),
            R("Build kits", sub = t("What builds your games"), value = { it.line.substringAfterLast(", ", "").replaceFirstChar { c -> c.uppercase() } }),
            R("Keep the screen on while preparing", "Keep the screen on", t("While the library shows a build")), R("Load NSP / XCI directly", sub = t("Off: a copy is imported first"))),
        G("Space",
            R("Build folder", sub = t(null), value = { place(it.line) }), R("Free up space", sub = t("Copies of games already built"), value = { Regex("[0-9.,]+ [GM]B").find(it.line)?.value ?: "" }),
            R("Storage", "Leftovers and old files", t("Never your saves"))),
        G("Computer", R("Ignore PCs", "Ignore computers", sub = { say(it.line).replace("No PC", "No computer") })),
    ),
    "graphics" to listOf(
        G("Picture",
            R("Console mode", sub = t("Each game can have its own"), value = { it.line.substringBefore(" (").replace("Each game's own", "As the game") }, about = "For every game that has no choice of its own. Docked is sharper, handheld is lighter and saves battery."),
            R("Resolution scale", "Resolution", t(null), before(" ("), "How large the game's picture is drawn. Above 1x is sharper and needs more of the chip, below 1x is lighter. From the next start."),
            R("Resolution", "Drawn size", t(null), plain),
            R("Upscaler", sub = t(null), value = before(" (")), R("FSR sharpness", value = plain, sub = t(null)), R("Dynamic resolution", value = plain, sub = t(null)), R("CRT filter", "Screen filter", t(null), before(" (")), R("CRT filter on the bottom screen", "Filter on the companion", t("The same look on a game's companion"))),
        G("Speed",
            R("Frame rate cap", "Frame rate limit", t(null), plain), R("Learn shaders while playing", sub = t(null)), R("Frame generation", value = plain, sub = t(null)), R("Frame generation options", value = plain, sub = t(null)), R("Use fast cores", sub = t("Keeps busy work off the small cores"))),
        G("Driver", R("GPU driver", value = { if (it.line == "System") "The system's" else it.line }, sub = t(null))),
        G("While you play",
            R("Overlay", "Frame rate and more", { "Style: " + it.line }), R("Smooth Experience", "Calm start", t("No technical notices over the game")), R("Start screen", sub = t("The fire until the game shows")),
            R("Preparing graphics notice", "No notice about graphics", t("While the game makes them in the background")), R("Graphics driver notice", "No notice about the driver", t("When it left out parts of the picture")), R("Play with other apps' sound", "Other apps' sound goes on", t("Off: starting a game pauses music"))),
        G("Console", R("Console language", "Language of the games", { it.line.substringAfter(" \u00B7 ", "").ifEmpty { null } }, { it.line.substringBefore(" \u00B7 ").replace("Phone's language", "As the device") }), R("Time of day", value = { if (it.line == "The phone's clock") "The device's" else it.line }, sub = t(null), about = "What games think the time is.")),
    ),
    "screens" to listOf(
        G("Second screen",
            R("Bottom screen", "While you are in the app", t("The game you are on, with Play"), about = "The second screen shows the chosen game with Play and its page. Off leaves it to Android."),
            R("Games without a companion", value = { it.line.let { l -> if (l.startsWith("Stats")) "Frame rate" else if (l.startsWith("Android")) "Android's own" else if (l.startsWith("Needs")) "" else "The cover" } }, sub = { if (it.line.startsWith("Needs")) "Needs the row above" else null }, about = "In a game that has no companion: its frame rate and a few buttons, its cover, or Android's own screen."), R("Swap screens", "Swap the screens", t(null)), R("Match main screen brightness", "Same brightness", t("Follows the main screen while a companion shows"))),
        G("While you play",
            R("Second screen brightness", "Brightness", t(null), about = "How bright the page with the frame rate is. The main screen stays as it is. From the next game start."),
            R("Black background", sub = t("Spares an OLED screen"), about = "The page with the frame rate stands on pure black, whatever Skewer's look is. From the next game start."),
            R("Shift the picture", sub = t("A little every 30 seconds"), about = "The page moves by a few dots now and then, so nothing burns into the screen. From the next game start."),
            R("Dim after 10 minutes", sub = t("A touch wakes it"), about = "Without a touch on the second screen its page turns dark, but can still be read. From the next game start."),
            R("Frame time graph", value = plain, sub = t(null), about = "The last 30 seconds show where it stuttered. Live shows every frame as it comes. From the next game start.")),
        G("Companion", R("Companions", sub = t("Pages for your games"), value = t("")), R("Companion beside the game", "Beside the game", t("On one wide screen")), R("Companion on a TV", "On a TV", t("While you play on this device"))),
        G("TV", R("TV and monitors", "TVs and monitors", t(null), { if (it.line.startsWith("System")) "As Android does it" else it.line.substringBefore(":") })),
        G("Display", R("Screen rotation", value = { it.line.substringBefore(":") }, sub = t(null)), R("Arrange screens", "Arrange the screens", t("Where the game sits on this screen"))),
    ),
    "mods" to listOf(
        G("In the game", R("Mods tab", "Mods and cheats in the quick menu", t(null), about = "Shows the tab Mods and cheats while you play. Cheats change at once, mods from the next start.", name = "In the quick menu")),
        G("Mod kits", R("Mod kits", "Look for new mod kits", t("They keep mods working after an update"), { it.line.substringBefore(",") })),
    ),
    "users" to listOf(
        G("Who plays", R("Add a user", "Add a player", t("Each has saves of their own")), R("Who's playing?", "Ask who plays", t("When there are two or more"), { if (it.line.startsWith("Asks")) "At the start" else it.line })),
        G("Saves", R(SAVES_ROW, "Saves folder", { if (it.line.startsWith("/")) place(it.line) else "In Skewer\u2019s own storage" }, { if (it.line.startsWith("/")) SavesPlace.count(it.line) else "" },
            "In a folder of your own, your saves stay when Skewer is uninstalled, and other apps can reach them. Skewer copies them there; nothing is deleted."),
            R(BRING, sub = t("All games at once"), value = t(""), about = "Copies your games\u2019 saves from Peanuts\u2019 backups. Peanuts keeps its own; nothing there changes.")),
        G("amiibo", R("amiibo", sub = t("Games find yours, no figure needed"), about = "Files of figures you own. Skewer brings none. A game finds them from its next start."), R("amiibo pictures", sub = t("Loaded from the internet"))),
        G("Miis", R("Miis", sub = t("Shared by every player"), value = { Regex("^[0-9]+|^No").find(it.line)?.value?.let { n -> if (n == "No") "None yet" else n } ?: "" })),
    ),
    "hearth" to listOf(
        G("Hearth",
            R("Match Hearth", sub = { it.line }, about = "Skewer looks and sounds like Hearth, and follows when you change something there. Theme, accent colour, volume, blur and see-through menus are then set in Hearth."),
            R("Use Hearth's button layout", sub = t("The same button confirms in both apps"), about = "Which button confirms in Skewer's menus is then set in Hearth. What a game gets stays the layout of each controller."),
            R("Hearth's game folder", sub = t("Use the same games"), value = { it.line.substringAfterLast(" \u00B7 ") }, about = "The folder Hearth keeps your games in. With the same one, each app shows what the other finds. Press it again to turn it off; no file is deleted."),
            R("Frontend folder", "Show built games in Hearth", { if (it.line.startsWith("/")) place(it.line) else "Each built game gets a small file that starts it" }, t(""), "Each game that is ready gets a small file in a folder Hearth can read. Pressed there, it starts the game here."), R("Open Hearth")),
    ),
    "look" to listOf(
        G("Theme", R("Look", "Theme", t(null), { it.line.removePrefix("As in Hearth. ") }), *FireTheme.entries.map { x -> R(x.word, sub = t(x.sub)) }.toTypedArray(),
            R(GLASS_ROW, sub = { it.line.substringAfter(BY_HEARTH) }, value = { if (BY_HEARTH in it.line) it.line.substringBefore(BY_HEARTH) + " \u00B7 Set in Hearth" else "" }, about = FireSettingWords.SEE_THROUGH_ABOUT),
            R("Accent", "Accent colour", t(null), { it.line.removePrefix("As in Hearth. ") }, "Tints the glow of the focused item, the embers and the main buttons. The whole look follows it."),
            R(BLUR_ROW, sub = t("Behind Showcase and game pages"), value = { it.line.removePrefix("As in Hearth. ") }, about = "How soft the cover behind Showcase and behind a game's page held upright is. At 0 it is sharp.")),
        G("Small messages", R("Pop-ups", "Show them", t("Over a game and in the app")), R("Place in games", value = plain, sub = t(null)), R("Pop-up time", "How long", t(null), plain), R("Pop-up size", "Size", t(null), plain), R("Pop-ups at once", "At once", t(null), plain), R("Pop-up sound", "A sound with them", t(null))),
        G("Sound and feel", R(FireSettingWords.SOUNDS, sub = t(FireSettingWords.SOUNDS_SUB), about = "Small sounds for the controller, and the splash's."), R(FireSettingWords.VOLUME, value = { it.line.removePrefix("As in Hearth. ") }, sub = t(FireSettingWords.VOLUME_SUB)), R("Haptics", FireSettingWords.VIBRATION, t(FireSettingWords.VIBRATION_SUB_GAMES), { if (it.line.startsWith("System")) "As Android" else it.line.substringBefore(":").substringBefore(". ") }),
            R(FireSettingWords.ANIMATIONS, sub = t(FireSettingWords.ANIMATIONS_SUB))),
    ),
    "controls" to listOf(
        G("Buttons",
            R("Controller", sub = t("Shows button hints or touch buttons"), value = plain, about = "Shows button hints or touch buttons on a narrow screen. On a wide screen the hints always stay."),
            R(FireSettingWords.LAYOUT, sub = t(FireSettingWords.LAYOUT_SUB), value = plain, about = "For all of Skewer\u2019s own menus, also over a running game. Which button a game gets is set for each controller, under Connected controllers."),
            R(LEARN_ROW, sub = t(FireSettingWords.LEARN_SUB), value = { if (it.enabled) "Start" else "" }, about = "Press the button you use to confirm. Skewer then asks for its letter and its place, so hints and pictures match your device."),
            R(LETTER_ROW, sub = t(FireSettingWords.LETTER_SUB), value = plain, about = "Some controllers have other letters than Android reports. With the right one here, every hint shows what you see on your buttons."),
            R(PLACE_ROW, sub = t("Where the button is on your device"), value = plain, about = "Android doesn\u2019t say it. With the right place, the handheld in Button mapping lights the button you press.")),
        G("Controllers",
            R("Controllers", "Connected controllers", sub = { if (it.line.startsWith("No controller")) "None connected" else it.line.substringAfter("connected: ", it.line) }, value = { if (it.line.startsWith("1 connected")) "Player 1" else "" }, about = "Buttons, sticks and rumble for each controller. Skewer remembers them for every kind."),
            R("Button mapping", value = plain, sub = t(null), about = "Which button of your controller presses which button of a game, for every game. A game can have its own, and so can a controller.")),
        G("Touch", R("Touch controls", sub = t("Layout, size and look"))),
        G("In a game", R("Quick menu button", "Button for the quick menu", t("For controllers without Back"), { it.line.substringBefore(". ") })),
    ),
    "app" to listOf(
        G("Updates",
            R("Check for updates"), R("Check automatically", sub = t("At most once a day"), about = "Looks for a newer version once a day, when Skewer starts or comes back to the front. Nothing is downloaded or installed without asking."),
            R("Beta updates", "Include pre-releases", t("Test versions count too"), about = "A pre-release comes out before a version is done and may still have faults."), R("Changelog", FireSettingWords.CHANGED, t(FireSettingWords.CHANGED_SUB), t(""), "Every version of Skewer and what it brought. The notes come from its releases on GitHub.")),
        G("Backup",
            R("Back up now", sub = { it.line }, value = t(""), about = "Every setting, your players, Miis, amiibo and the pictures you chose. Not in it: games, saves, builds, keys, firmware, sign-ins, mods, cheat files and imported amiibo files."),
            R("Weekly backup", sub = t("Keeps the newest ten"), about = "Once a week, when Skewer starts and something changed. Without a Hearth folder there is none. Before an update a backup is always made."),
            R("Restore", sub = { it.line }, value = t(""), about = "Puts a backup\u2019s settings in place of yours. Games, builds and saves stay, and so does an amiibo a game wrote to since. Mods and cheats follow once installed.")),
        G("Access",
            *Access.Kind.entries.map { k -> R(k.row, k.row.substringAfter("to ").replaceFirstChar { it.uppercase() }, { it.line.substringBefore(" \u00B7 ") }, { it.line.substringAfter(" \u00B7 ", "") }, when (k) {
                Access.Kind.Files -> "Skewer reads your game folders with it, and keeps saves and builds where you want them."
                Access.Kind.Alarms -> "Overnight sets an alarm so builds start on time. Without it Android may stop the wait before the night."
                Access.Kind.Notifications -> "They show how far a build is, and say when it is done while you do something else."
            }, k.row, { it.line.endsWith(" Allowed") }) }.toTypedArray()),
        G("Help",
            R("Tour of Skewer", "Show the tour", t("The cards from the first start"), t("")), R("Setup again", FireSettingWords.SETUP, t(FireSettingWords.SETUP_SUB), t("")), R("Readiness check", "Check this device", t("Can it run your games?"), t("")),
            R("Answers", "Questions and answers", { it.line }, t("")), R("Questions and answers", "Peanuts' answers online", t("Opens the browser")), R("Share log", "Share the log", t("Of the newest run"), t(""))),
        G("For finding faults", R("Graphics self-test", sub = t("About 10 seconds"), value = t("Start")), R("Tester settings", sub = t("More rows in a game's settings")), R("Developer view", sub = t("Messages for testers over the game")), R("ADB control (debug)", "Control over USB", t("For tools on a computer")), R("Advanced", sub = t("Every switch, with a search"), value = { if ("set" in it.line) it.line else "" })),
        G("About", R(ABOUT_ROW, sub = { it.line }, value = t("")), R("Source code", sub = { it.line }, value = t("")), R("Licences", sub = { it.line }, value = t(""))),
    ),
)

/** A game's tabs, by the key of Peanuts' area. */
internal val AREAS: Map<String, List<G>> = mapOf(
    "graphics" to listOf(
        G("Picture",
            R("Console mode", sub = t("Sharper on a TV, faster in the hand"), value = before(" ("), about = "Docked draws the picture larger, handheld runs lighter. From the next start."),
            R("Resolution scale", "Resolution", t("What the game draws"), before(" (")), R("Upscaler", sub = t("Brings it to your screen"), value = before(" (")), R("Display", "Shape", t("How it fills your screen"), before(" (")), R("CRT filter", "Screen filter", t(null), before(" ("))),
        G("Speed", R("Frame rate cap", "Frame rate limit", t(null), before(" (")), R("Frame generation", value = plain, sub = t(null)), R("Dynamic resolution", value = plain, sub = t(null))),
        G("Driver", R("GPU driver", value = { if (it.line == "System") "The system's" else it.line }, sub = t(null))),
    ),
    "options" to listOf(G("Game options", R("Game language", value = { it.line.substringAfter(" \u00B7 ").replace("Phone's language", "As the device") }, sub = t(null), about = "The game speaks this language from its next start. Not every game has every language."), R("amiibo", sub = t("The game finds yours")), R("Full vegetation", sub = t("Heavier in the forest")), R("Link Play", "Link play", t("With a game on the same Wi-Fi"), before(" (")))),
    "controls" to listOf(G("Controls", R("Button mapping", sub = t("For this game"), value = { it.line.replace("Default", "As in Settings") }, about = "Which button of your controller presses which button of the game. Default follows Settings, Controls."), R("Rumble", sub = t(null)),
        R("Motion sensitivity", sub = t("How strongly the game answers when you tilt"), value = before(" \u00B7 ")), R("Touch controls", sub = t("When they show, and where"), value = before(" \u00B7 ")))),
    "companion" to listOf(G("Companion", R("Companion", sub = t("A page that knows this game"), value = { it.line.takeIf { l -> l.length <= 24 } ?: "" }, about = "The companion follows you while you play."), R("Show the companion", "Where it shows", t(null), plain), R("Arrange screens", "Arrange the screens", t("Move the game and the companion")))),
    "saves" to listOf(
        G("The save timeline"),
        G("Your save", R("Back up saves", "Back up the save", { it.line }), R("Restore saves", "Bring one back", t("The save of now is backed up first")), R("Import save", "Import a save", t("From a folder or a zip")), R("Copy to another user", "Copy to another player", t(null)), R("Delete save data", "Delete the save\u2026", t("Backed up first"))),
    ),
    "build" to listOf(
        G(NOW, R("*found"), R("Building"), R("Queued*"), R("The last build*"), R("The companion did not*"), R("Keys *", "Keys and firmware first", { it.line }, about = "They never leave this device."), R("Firmware *", "Firmware first", { it.line })),
        G("Goes into the build",
            R("Update", sub = { it.parts().drop(1).joinToString(" \u00B7 ").replace("The newest found", "The newest one found").ifEmpty { if (it.parts().firstOrNull() == "None found") "Or pick a file" else null } }, value = { it.parts().firstOrNull() }, about = "The newest one found goes in by itself. Choose another one, or none. In a built game it changes when you build again."),
            R("DLC", sub = { it.parts().drop(1).joinToString(" \u00B7 ").ifEmpty { if (it.parts().firstOrNull() == "None found") "Or pick a file" else null } }, value = { it.parts().firstOrNull() }, about = "Which of the DLC found go in. In a built game they change when you build again."),
            R("Build kit", sub = { x -> x.parts().filter { !it.first().isDigit() }.take(2).joinToString(" \u00B7 ").ifEmpty { null } }, value = { x -> x.parts().lastOrNull { it.first().isDigit() }?.removePrefix("Version ") }, about = "What Skewer needs to know of this game to build it, never the game. A newer kit can fix a game without an update of Skewer."),
            R("Install the companion too", "Companion", { if (it.on == true) "Installs after the build" else "Not installed" }, about = "A page made for this game, on the second screen or beside the game. It comes after the build.")),
        G("Build", R("Rebuild", "Build again", t("Makes only what does not fit"), t("")), R("Destination", "Where it goes", { place(it.line.removePrefix("Default: ")) }, t("")), R("Time", sub = { it.line }, value = t("")), R("Space", sub = { it.line }, value = t("")), R("Prepare again", "Build again from the dump", t("Makes only what does not fit"))),
    ),
    "files" to listOf(
        G("On this device", R("Folders", "Folders of this game", t("Its files, its build and its saves")), R("Add to home screen", "Add to the home screen", t("A shortcut that starts it")), R("Export pack\u2026", "Export the build\u2026", t("One zip, into a folder you pick")), R("Import pack\u2026", "Import a build\u2026", t("A zip or a folder"))),
    ),
    "help" to listOf(
        G("Help", R("Share log\u2026", "Share the log", t("Of the newest run"), about = "One file with what the game wrote while it ran. It holds no saves and no keys."), R("Share build log", "Share the build log", t(null)), R("Report how it runs\u2026", "Report how it runs", t("On the Peanuts build kits' GitHub page")), R("Played", "Play time", t(null), plain)),
    ),
    "advanced" to listOf(G("Advanced", R("Pause on return", "Pause when you come back", t(null)), R("RAM saver", "Save memory", t("For devices with little of it")), R("Advanced switches", "More switches\u2026", t("For testers"), t("")))),
)

/** What a game's build has to say first: an update that was found, a build that stopped, the keys it needs. */
private const val NOW = "Right now"

/** A file card of Peanuts' says its value, its line and its mark, and the word of its button, which the row itself is here. */
private fun PageItem.parts(): List<String> = line.split(" \u00B7 ").filter { it.isNotBlank() && !it.startsWith("Choose") && it != "Add" && it != "Change" }

/** The groups of Peanuts whose name says it another way. */
private val HEADS = mapOf(
    "PC" to "Computer", "Testing" to "For finding faults", "Pop-ups" to "Small messages", "Sound" to "Sound and feel", "Users" to "Who plays", "Mods and cheats" to "In the game", "On this phone" to "On this device", "Add a driver" to "Add one", "From a file" to "Add one", "Pack" to "On this device", "Prepare" to "Build", "More" to "More", "Game files" to "More", "Kit and companion" to "More", "Where and how" to "Build", "More ways" to "More",
)

/** The deeper pages, by the class of Peanuts' screen. */
private val PAGES: Map<String, PageWords> = mapOf(
    "DriverActivity" to PageWords(
        "GPU driver", { "For every game" }, listOf(
            G("On this device", R("System", "The system's own", t("Works with every game"), t(""), ember = { it.on })),
            G("Add one", R("From the internet", sub = { it.line }, value = t("")), R("Pick a zip file", "From a file", t("A driver zip"))),
        ), "Use", icon = FireIcons.chip, aside = "Another driver can fix a picture or run faster. If a game stops starting, come back to the system's own.",
        drop = setOf("System is the phone's own driver.", "This phone's GPU is"), home = "GPU driver", ticks = true,
        verbs = { x -> if (x.on == true || x.picked == true) "" else when (x.title) { "From the internet" -> "Open"; "Pick a zip file" -> "Choose"; else -> null } },
        fold = Fold("Add a driver", "From the internet", "Lists of known drivers", { it.kind == PageItem.ROW && "github.com" in it.line }, PageWords(
            "Get a GPU driver", { "From GitHub" }, listOf(G("", R("*", sub = { it.line.substringBefore(" github.com").removeSuffix(".") }, value = t("See")))), "See", icon = FireIcons.chip,
            aside = "Skewer loads a driver from its maker's own page on GitHub, never from anywhere else.")),
        inside = PageWords(sub = { "Its releases on GitHub" }, verb = "Get it", pairs = true, icon = FireIcons.chip, aside = "The newest stands first. After it is here, choose it on the page before this one."),
    ),
    "KitsPage" to PageWords(verb = "Versions", after = true, groups = listOf(G("", R("*", sub = { it.line.substringBefore(" \u00B7 ").replace(", adds", " \u00B7 adds") }, value = { x -> x.acts.firstOrNull()?.title ?: x.line.substringAfterLast(" \u00B7 ", "") }, about = null))), aside = "Kits hold what Skewer needs to build a game, never the game. Each one is signed.",
        tabs = { t -> listOf("My games", "Updates", "Waiting", "From a file", "All").any { t.title.startsWith(it) } }, x = "Remove" to "Remove", y = "Search" to "Search",
        side = listOf(R("Check now", "Look for new ones", t(null), plain), R("Download", "Look once a day", t(null), plain)),
        bar = listOf("Update all" to "Update all", "Import a file" to "Import\u2026")),
    "ControllersActivity" to PageWords("Controllers", { l -> l.firstOrNull { it.title.startsWith("Player ") }?.let { it.title + " of 8" } }, listOf(
        G("", R("Controller type", "Kind", value = plain, sub = t(null)), R("Buttons", "Its buttons", { it.line }, t("")), R("Set up*", "Set up the buttons", t("Press the one that lights up"), t("")), R("Sticks", sub = { it.line }), R("Rumble", value = plain, sub = t(null)), R("Motion", value = plain, sub = t(null))),
        G("Every controller", R("Button mapping for every game", "Button mapping", t(null), { it.line.substringBefore(". ") }), R("Rumble in games", "Rumble", t("A game can turn it off for itself")))),
        bar = listOf("Test every button" to "Test every button"), tabs = { it.title.length == 1 && it.title[0].isDigit() }, tabWord = "Player", tabRow = false,
        drop = setOf("Press anything to test it.")),
    "MiiActivity" to PageWords("Miis", { l -> l.firstOrNull { it.title.endsWith(" of 100") }?.let { "Shared by every player \u00B7 " + it.title } ?: "Shared by every player" }, emptyList(), "Edit", bar = listOf("Import Miis" to "Import\u2026"), grid = true),
    "PictureActivity" to PageWords("Picture", verb = "Choose", bar = listOf("Use this picture" to "Use this"), tabs = { it.title == "Miis" || it.title == "Firmware" || it.title == "Your pictures" }, grid = true, groups = listOf(G("", R("New Mii", "New")))),
    "TouchPage" to PageWords("Touch controls", { "For every game" }, listOf(
        G("", R("Show", sub = { x -> x.line.substringAfter(": ", "").replaceFirstChar { it.uppercase() }.ifEmpty { null } }, value = before(":")), R("Edit layout", "Edit the layout", t("Move and resize each button"), t("")), R("Size", sub = t(null), value = plain), R("Opacity", "Strength", t(null), plain), R("Vibrate on press", sub = t(null)))),
        bar = listOf("Import layout" to "Import\u2026", "Export layout" to "Export\u2026"), drop = setOf("Tap the preview")),
    "TouchColors" to PageWords("Colors of the buttons", { "For all games" }, verb = "Use",
        verbs = { x -> if (x.title == "Save these colors") "Save" else if (x.opens) (if (x.line.isBlank()) "Open" else "Change") else if (x.line.startsWith("In use")) "" else null }, groups = listOf(G("", R("*", sub = { it.line.removePrefix("In use").trim(' ', '\u00B7').ifEmpty { null } }, value = { if (it.line.startsWith("In use")) "In use" else "" }, ember = { if (it.title == "Save these colors" || it.opens && it.line.isNotBlank()) null else it.line.startsWith("In use") }))), aside = "A pressed button always lights up."),
    "TouchSkins" to PageWords("Skin of the buttons", { "For all games" }, verb = "Open", groups = listOf(G("", R("*", sub = { it.line.removePrefix("In use").trim(' ', '\u00B7').ifEmpty { null } }, value = { if (it.line.startsWith("In use")) "In use" else "" }, ember = { if (it.title.startsWith("Import")) null else it.line.startsWith("In use") }))), aside = "A skin only changes how the buttons look. Where they are, their size and what they press stay."),
    "ReadinessActivity" to PageWords("Check this device", verb = "Open", bigRow = true, groups = listOf(G("", R("*", sub = { it.line }, value = { it.acts.firstOrNull()?.title.orEmpty() }, ember = { it.lit }))), bar = listOf("Run again" to "Check again", "Share" to "Share it"), drop = setOf("Copy report", "\u2713", "!", "\u2715", "\u2026")),
    "GameCatalogPage" to PageWords(verb = "Open", couples = true),
    "UpdatePage" to PageWords("Update"),
    "WhoPlaysActivity" to PageWords("Who is playing?", verb = "Play"),
    "Advanced" to PageWords("Advanced", { "For every game" }, listOf(G("", R("*", sub = { it.line }, value = { it.value.ifEmpty { splitLine(it.line).second } }))), "Change", chips = true, y = "Search a name" to "Search", bar = listOf("Reset all" to "Reset all"),
        side = listOf(R("Experimental", sub = t(null)), R("Developer", sub = t(null))), aside = "Each starts at Auto: Skewer decides. A change applies from the next start.", drop = setOf("Every switch starts", "Search finds more")),
    // popups that are pages here, by Peanuts' titles
    "Storage" to PageWords("Leftovers and old files", { l -> Regex("Found ([^;]+) that can go").find(l.firstOrNull()?.title.orEmpty())?.groupValues?.get(1)?.let { "$it can go" } }, verb = "Choose", ticks = true, all = true, barBeside = true,
        big = { l -> Regex("; (.+) ticked").find(l.firstOrNull()?.title.orEmpty())?.groupValues?.get(1)?.let { it to "chosen\nYour saves are never listed and never removed." } }, bar = listOf("Remove ticked" to "Delete\u2026"), drop = setOf("Found ")),
    SPACE to PageWords(SPACE, { l -> l.firstOrNull { it.title.startsWith("all:") }?.title?.substring(4)?.ifEmpty { null } }, listOf(G("", R("*", sub = { it.line }, value = { it.value }))), verb = "Choose", ticks = true, all = true, barBeside = true,
        big = { l -> l.firstOrNull { it.title.startsWith("now:") }?.title?.substring(4)?.let { it to "chosen\nThe built games keep working. To add a later update you need your copy." } }, bar = listOf("Delete\u2026" to "Delete\u2026"), drop = setOf("all:", "now:")),
    VERSIONS to PageWords("Build kits", { l -> l.firstOrNull { it.title.startsWith("version:") }?.title?.substring(8)?.let { "Version $it" } }, listOf(G("", R("*", sub = { it.line }, value = { it.value }))), icon = SkewerIcons.kit,
        aside = "Kits hold what Skewer needs to build a game, never the game. Each one is signed.", bar = listOf("From a file" to "From a file"), drop = setOf("game:", "part:", "version:"),
        named = { l -> (if (l.any { it.title == "part:companion" }) "Companion of " else "Build kits of ") + l.firstOrNull { it.title.startsWith("game:") }?.title?.substring(5).orEmpty() }),
    TVS to PageWords(TVS, { "For every game" }, verb = "Choose", icon = FireIcons.display, aside = "Play on the TV draws up to 1080 lines and asks the TV for its game mode.", drop = setOf("Close", "TV connected", "No TV connected")),
    FOLDERS to PageWords(FOLDERS, { l -> l.count { it.kind == PageItem.ROW }.let { "$it in use" } }, verb = "Open", groups = listOf(G("", R("/storage*", sub = { it.line }, value = t(""), ember = { it.lit }))), aside = "Removing a folder only takes it off this list. Its files stay.", bar = listOf("Add a folder" to "Add a folder"), drop = setOf("Close")),
    REPORT to PageWords(REPORT, { l -> l.firstOrNull { it.title.startsWith("game:") }?.title?.substring(5) }, verb = "Choose", icon = FireIcons.globe, asideTitle = { "This goes to GitHub" },
        aside = "To the public page of the Peanuts build kits, not to Skewer. It says how your last run went, on which chip and driver. You see it all there before you send it. If something goes wrong in the game, write it under the notes.",
        bar = listOf(SEND to SEND, "Share the log" to "Share the log"), drop = setOf("game:")),
    FIGURE to PageWords(FIGURE, { l -> l.firstOrNull { it.title.startsWith("kind:") }?.title?.substring(5) }, icon = FireIcons.star, aside = "Each game keeps its own data on an amiibo. Nothing is written to a figure.",
        bar = listOf("Reset game data" to "Reset game data"), x = "Remove from yours" to "Remove", drop = setOf("name:", "kind:", "figure:"), named = { l -> l.firstOrNull { it.title.startsWith("name:") }?.title?.substring(5) }),
    PLAYED to PageWords(PLAYED, { "All your games" }, verb = "Game page", big = { l -> l.firstOrNull { it.kind == PageItem.TEXT }?.let { it.title to it.line } }, drop = setOf("Close")),
)
/** Peanuts' editor of the buttons ([MappingPage]). */
internal const val MAPPING = "Button mapping"
internal const val TVS = "TVs and monitors"
internal const val FOLDERS = "Folders"
internal const val PLAYED = "Play time"
internal const val SPACE = "Free up space"
/** The page that brings the saves of all games over from Peanuts ([BringPage]), and its row. */
const val BRING = "Bring saves from Peanuts"
internal const val CHANGES = "What changed"
/** Every version of one game's build kit, or of its companion (dev.peanuts.ui.SkewerKitVersions). */
const val VERSIONS = "Kit versions"
internal const val REPORT = "Report how it runs"
internal const val SEND = "Open GitHub"
/** One amiibo: what it does in the game, the game's data on it. */
internal const val FIGURE = "amiibo of yours"

/** Popups by Peanuts' title: what they are called here, and the words of their choices. */
private val POPUPS = mapOf("Resolution scale" to "Resolution", "Frame rate cap" to "Frame rate limit", "CRT filter" to "Screen filter", "Console language" to "Language of the games", "Quick menu button" to "Button for the quick menu", "Delete the app's data?" to "Delete Skewer's data?", "Bottom screen" to "Second screen", "Open Peanuts" to "Open Skewer")

internal fun key(p: RowsFacts) = p.kind + "/" + p.key

private fun line(r: R?, x: PageItem): Line {
    if (x.kind == PageItem.HEAD || x.kind == PageItem.TEXT) return Line(x, say(x.title))
    val help = x.help?.let { ABOUTS[x.title]?.takeIf { _ -> say(it).length > ABOUT_MOST } ?: say(it) }
    if (x.title == "Check for updates") SkewerPages.activity()?.let { a -> val u = SkewerUpdate.now(a); return Line(x, u.title, u.sub, "", u.about) }
    val acts = x.acts.map { b -> Line(b, ACTS[b.title] ?: say(b.title)) }
    if (r == null) {
        val (sub, value) = if (x.on != null || x.picked != null) x.line.ifBlank { null } to "" else splitLine(x.line)
        val short = sub?.let(::say)
        return Line(x, if (x.title.startsWith("/storage/")) place(x.title) else say(x.title), short, say(value), help ?: short, ember = x.picked ?: if (x.lit && x.kind != PageItem.BUTTON) true else null, acts = acts)
    }
    val split = if (x.on != null) x.line.ifBlank { null } to "" else splitLine(x.line)
    val sub = if (r.sub != null) r.sub.invoke(x) else split.first
    val value = if (r.value != null) r.value.invoke(x) else if (x.on != null) "" else split.second
    val title = r.title ?: if (x.title.startsWith("/storage/")) place(x.title) else say(x.title)
    return Line(x, title, sub?.let(::say)?.ifBlank { null }, say(value.orEmpty()), r.about ?: help ?: sub?.let(::say) ?: x.line.takeIf { it.isNotBlank() }?.let(::say), r.name ?: title, r.ember?.invoke(x) ?: x.picked, acts = acts)
}

private val ACTS = mapOf("Change picture" to "Change the picture", "Show saves" to "Saves", "Remove user" to "Remove\u2026", "Remove" to "Remove", "Install" to "Get it", "Install again" to "Get it again")

private val OWN = setOf("Get", "Update", "Remove", "Retry", "Cancel", "Get it", "Build")

/** Buttons join the row they belong to. */
private fun join(items: List<PageItem>, pairs: Boolean, after: Boolean = false, most: Int = 2): List<PageItem> {
    val out = ArrayList<PageItem>()
    for (x in items) {
        val last = out.lastOrNull()
        // a name with its value and the bar under it are one row
        if (x.kind == PageItem.SLIDER && last?.kind == PageItem.ROW && !last.does && last.title == x.title) { out[out.size - 1] = PageItem(PageItem.SLIDER, x.title, last.line.replace(" %", "%"), x.view).also { it.at = x.at; it.enabled = x.enabled }; continue }
        if (x.kind == PageItem.BUTTON && last?.kind == PageItem.ROW && (after && x.title in OWN || x.line.isNotEmpty() && x.line == last.title)) { val with = last.copy(); with.acts = last.acts + x; out[out.size - 1] = with; continue }
        if (pairs && x.kind == PageItem.BUTTON) {
            if (last?.kind == PageItem.ROW && last.act == null && !last.does) { val with = last.copy(); with.acts = last.acts + x; out[out.size - 1] = with; continue }
            var from = out.size
            while (from > 0 && out.size - from < most && out[from - 1].kind == PageItem.TEXT) from--
            if (from < out.size) {
                val texts = out.subList(from, out.size).toList()
                while (out.size > from) out.removeAt(out.size - 1)
                out += PageItem(PageItem.ROW, texts[0].title, texts.drop(1).joinToString(" ") { it.title }, x.view).also { it.does = false; it.acts = listOf(x) }
                continue
            }
        }
        out += x
    }
    return out
}

/** Texts and the buttons after them as one row with a choice. */
private fun chips(items: List<PageItem>): List<PageItem> {
    val out = ArrayList<PageItem>()
    var i = 0
    while (i < items.size) {
        var t = i; while (t < items.size && items[t].kind == PageItem.TEXT) t++
        var b = t; while (b < items.size && items[b].kind == PageItem.BUTTON) b++
        if (t > i && b > t + 1) {
            val texts = items.subList(i, t).map { it.title }
            val trying = texts.firstOrNull { it.startsWith("Try this") }
            val on = items.subList(t, b).firstOrNull { it.lit }
            out += PageItem(PageItem.ROW, texts[0], (trying ?: if ("Experimental" in texts) "Experimental" else "") + "", items[t].view).also { r ->
                r.does = false; r.pick = true; r.acts = items.subList(t, b).toList(); r.value = on?.title ?: "Auto"
                r.help = texts.drop(1).filter { it != "Experimental" }.joinToString("\n")
            }
            i = b
        } else { out += items[i]; i++ }
    }
    return out
}

/** What a game needs: "The base game" with its title ID under it. Short facts at the top stay texts. */
private fun couples(items: List<PageItem>): List<PageItem> {
    val out = ArrayList<PageItem>()
    // the versions, the ID and whether it is here stand in one line, in the player's words
    val top = items.takeWhile { it.kind == PageItem.TEXT }
    val id = top.indexOfFirst { Regex("[0-9A-Fa-f]{16}").matches(it.title) }
    var i = 0
    if (id >= 0) {
        val v = top.take(id).map { it.title }
        val says = top.drop(id + 1).map { it.title } + listOfNotNull(if (v.isEmpty()) null else (if (v.size > 1) "Versions " else "Version ") + v.joinToString(", "), "Title ID " + top[id].title)
        out += PageItem(PageItem.TEXT, says.joinToString(" \u00B7 "), "", top[id].view)
        i = top.size
    }
    while (i < items.size) {
        val a = items[i]; val b = items.getOrNull(i + 1)
        if (a.kind == PageItem.TEXT && b?.kind == PageItem.TEXT && (b.title.startsWith("Title ID") || b.title.startsWith("Optional"))) { out += PageItem(PageItem.ROW, a.title, b.title, a.view).also { it.does = false }; i += 2 } else { out += a; i++ }
    }
    return out
}

/** The players are cards, and the buttons under them belong to the one that is chosen. */
private fun players(items: List<PageItem>, chosen: String?): List<PageItem> {
    val add = items.indexOfFirst { it.title == "Add a user" }
    val end = if (add >= 0) add else items.indexOfFirst { it.title == "Who's playing?" }
    if (end <= 0) return items
    val who = items.subList(0, end).filter { it.kind == PageItem.ROW }
    val buttons = items.drop(end).takeWhile { it.title != "Who's playing?" }.filter { it.kind == PageItem.BUTTON && it.title != "Add a user" }
    val own = items.subList(0, end).filter { it.kind == PageItem.BUTTON } + buttons
    val at = who.firstOrNull { it.title == chosen } ?: who.firstOrNull { it.lit } ?: who.firstOrNull() ?: return items
    return items.filter { it !in own }.map { x -> if (x === at) x.copy().also { it.acts = own } else x }
}

/** Puts [items] in the order of [groups]; what they do not name follows under its own heading, or in the group of the same name. */
private fun order(groups: List<G>, items: List<PageItem>): List<Line> {
    val out = LinkedHashMap<String, MutableList<Line>>()
    val used = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<PageItem, Boolean>())
    val every = groups.singleOrNull()?.rows?.singleOrNull()?.takeIf { groups[0].name.isEmpty() && (it.from == "*" || it.from == "/storage*") }
    if (every != null) return items.mapNotNull { x -> if (x.kind == PageItem.ROW && every.fits(x.title)) line(every, x) else line(null, x) }.let { l -> l.filterIndexed { i, x -> x.kind != PageItem.HEAD || i < l.lastIndex && l[i + 1].kind != PageItem.HEAD } }
    val can = items.filter { it.kind != PageItem.HEAD && it.kind != PageItem.TEXT }
    for (g in groups) for (r in g.rows) for (x in can) if (x !in used && r.fits(x.title)) { used += x; out.getOrPut(g.name) { ArrayList() } += line(r, x); if ('*' !in r.from) break }
    var head = ""
    val heads = HashMap<String, PageItem>()
    for (x in items) {
        if (x.kind == PageItem.HEAD) { head = HEADS[x.title] ?: say(x.title); heads[head] = x; continue }
        if (x in used) continue
        val at = if (head.isEmpty() && out.isNotEmpty()) out.keys.first() else head
        out.getOrPut(at) { ArrayList() } += line(null, x)
    }
    val any = items.firstOrNull() ?: return emptyList()
    return out.flatMap { (name, rows) -> if (rows.isEmpty()) emptyList() else (if (name.isEmpty()) emptyList() else listOf(Line(heads[name] ?: PageItem(PageItem.HEAD, name, "", any.view), name))) + rows }
}

/** The locked rows while Skewer follows Hearth: their value is set there. */
private val FOLLOWED = setOf("Look", "Accent", "Sound volume")
/** The softness of the picture behind Showcase and the upright game page. */
const val BLUR_ROW = "Background blur"
/** The kit's switch for the blurred glass of the menus, in every theme right below it; Hearth's while Skewer matches it. */
const val GLASS_ROW = FireSettingWords.SEE_THROUGH
/** Between Hearth's value and the line under the name. */
private const val BY_HEARTH = ", as in Hearth. "
fun glassLine(c: android.content.Context): String = (if (app.hearth.skewer.SkewerLook.hearthSees(c)) (if (app.hearth.skewer.SkewerLook.seeThrough(c)) "On" else "Off") + BY_HEARTH else "") + if (app.hearth.skewer.SkewerLook.mode(c) == app.hearth.skewer.firelight.FireMode.Amoled) FireSettingWords.SEE_THROUGH_AMOLED else FireSettingWords.SEE_THROUGH_SUB
/** Skewer's own row for the saves folder: always there, also while the saves are in its own storage. */
const val SAVES_ROW = "Saves place"
/** What a tap on a row says that Hearth sets. */
internal const val HEARTH_SETS = "Hearth sets this. See Settings, Hearth"
/** The rows of the group About, as they are called here and in the bridge. */
const val ABOUT_ROW = "About Skewer"
internal val THEMES = FireTheme.entries.map { it.word }
/** Locked while Skewer uses Hearth's button layout; the letter only once Hearth sends it. */
private val BY_BUTTONS = setOf("Button layout", LEARN_ROW, LETTER_ROW)
internal val MODES = mapOf("Light" to "light", "Dark" to "dark", "AMOLED" to "amoled", "Follow system" to "system")

internal fun lay(p: RowsFacts, items: List<PageItem>, follows: Boolean, inside: Boolean = false, chosen: String? = null): Laid = when (p.kind) {
    "settings" -> Laid(p.title, "Settings", cardsFirst(order(SETTINGS[p.key].orEmpty(), own(p, if (p.key == "users") players(join(items, false), chosen) else join(items, false), follows)).map { l ->
        val x = l.item
        if (p.key == "users") card(l, items)
        else if (follows && p.key == "look" && x.title == "Accent") Line(x, l.title, null, l.value, "Hearth\u2019s accent colour is ${l.value}. $IN_HEARTH", locked = true)   // its heading says "Set in Hearth"
        else if (follows && p.key == "look" && (x.title in FOLLOWED || x.title == BLUR_ROW && x.line.startsWith("As in Hearth. "))) Line(x, l.title, "Set in Hearth", l.value, IN_HEARTH, locked = true)
        else if (p.key == "look" && x.title == GLASS_ROW && BY_HEARTH in x.line) Line(x, l.title, l.sub, l.value, IN_HEARTH, locked = true)
        else if (p.key == "controls" && x.title in BY_BUTTONS && x.idle) Line(x, l.title, "Set in Hearth", l.value, "Skewer uses Hearth\u2019s button layout, so this is set there. To choose it here, turn that off on the Hearth page.", locked = true)
        else l
    }), verbs = { x -> if (x.title == SAVES_ROW) (if (x.line.startsWith("/")) "Open" else "Choose") else null })
    "area" -> Laid(p.title, null, order(AREAS[p.key].orEmpty(), if (p.key == "build") join(items, true, true, 4) else join(items, false)))
    else -> page(p, items, inside)
}

/** Skewer's own rows of a card: the themes stand on the page itself, one row does the update, and one the saves folder. */
private fun own(p: RowsFacts, items: List<PageItem>, follows: Boolean): List<PageItem> = when (p.key) {
    "look" -> if (follows) items else items.flatMap { x ->
        if (x.title != "Look" || x.kind == PageItem.HEAD) listOf(x)
        else THEMES.map { n -> PageItem(PageItem.ROW, n, "", x.view).also { r -> r.picked = x.line == n; r.act = Runnable { SkewerPages.activity()?.let { a -> app.hearth.skewer.SkewerLook.choose(a, "mode", MODES.getValue(n)) } } } }
    }
    "app" -> items.filter { it.title != "App update" }
    "users" -> items.filter { it.title != "Saves folder" }
    else -> items
}

/** What a row of Settings is called here. */
internal fun named(title: String): String = SETTINGS.values.firstNotNullOfOrNull { g -> g.firstNotNullOfOrNull { x -> x.rows.firstOrNull { it.from == title && it.title != null }?.title } } ?: say(title)
/** The settings that every Firelight app has, by Peanuts' names of their rows: the search shows the same line under them as their page, and the value at the right. */
private val SHARED = setOf(FireSettingWords.SOUNDS, FireSettingWords.VOLUME, "Haptics", FireSettingWords.ANIMATIONS, FireSettingWords.LAYOUT, LEARN_ROW, LETTER_ROW, GLASS_ROW, "Changelog", "Setup again")
internal fun shared(x: PageItem): Line? = if (x.title !in SHARED) null else SETTINGS.values.firstNotNullOfOrNull { g -> g.firstNotNullOfOrNull { l -> l.rows.firstOrNull { it.from == x.title } } }?.let { line(it, x) }
/** Peanuts' names of the rows whose own name here has these words. */
internal fun namedBy(words: String): List<String> = SETTINGS.values.flatMap { g -> g.flatMap { it.rows.toList() } }.filter { it.title?.contains(words.trim(), true) == true }.map { it.from.removeSuffix("*") }.distinct()

/** The players stand in front, the card that adds one after them. */
private fun cardsFirst(l: List<Line>): List<Line> { val c = l.filter { it.card }; if (c.isEmpty()) return l; val at = l.indexOfFirst { it.kind == PageItem.HEAD } + 1; val rest = l.filter { !it.card }; return rest.take(at) + c.filter { it.title != "Add" } + c.filter { it.title == "Add" } + rest.drop(at) }

private fun card(l: Line, items: List<PageItem>): Line {
    val add = items.indexOfFirst { it.title == "Add a user" }
    val at = items.indexOfFirst { it.title == l.item.title }
    if (l.kind != PageItem.ROW || add < 0 || at < 0 || at > add) return l
    return Line(l.item, if (at == add) "Add" else l.title, if (at == add) null else l.sub ?: l.value.ifEmpty { null }, "", if (at == add) "Every player has saves of their own. Up to eight." else "Has saves of their own.", l.name, null, false, l.acts, card = true)
}

/** One of the deeper pages: Peanuts' header (Back, the name) is Skewer's own; drawings and longer texts go beside the list, loose buttons into the bar. */
private fun page(p: RowsFacts, all: List<PageItem>, inside: Boolean): Laid {
    var w = PAGES[p.key] ?: PageWords()
    val head = if (p.kind == "popup") null else all.firstOrNull { it.kind == PageItem.HEAD }
    if (w.home != null && head != null && head.title != w.home) w = w.inside ?: w
    val raw = join(all.filter { x -> x !== head && !(x.kind == PageItem.BUTTON && x.title == "Back") && !(p.key == "DriverActivity" && x.kind == PageItem.TEXT && x.title == p.line) && w.drop.none { d -> x.title == d || d.length > 3 && x.title.startsWith(d) } }.let { if (w.chips) chips(it) else if (w.couples) couples(it) else it }, w.pairs, w.after)
    val tabs = w.tabs?.let { f -> raw.filter { it.kind == PageItem.BUTTON && f(it) } }.orEmpty()
    val x = w.x?.let { k -> raw.firstOrNull { it.kind == PageItem.BUTTON && it.title == k.first } }
    val y = w.y?.let { k -> raw.firstOrNull { (it.kind == PageItem.BUTTON || it.kind == PageItem.FIELD) && it.title.startsWith(k.first) } }
    var items = raw.filter { it !in tabs && it !== x && it !== y }
    val fold = w.fold
    val folded = if (fold == null) emptyList() else items.filter(fold.fits)
    if (fold != null && folded.isNotEmpty()) {
        if (inside) { items = folded; w = fold.words }
        else {
            val door = PageItem(PageItem.ROW, fold.title, fold.sub, folded[0].view).also { it.opens = true; it.act = Runnable { }; it.help = null }
            items = items.flatMap { if (it === folded[0]) listOf(PageItem(PageItem.HEAD, fold.group, "", it.view), door) else if (it in folded) emptyList() else listOf(it) }
        }
    }
    val heading = w.named?.invoke(all) ?: say(w.title ?: head?.title ?: p.title)
    val verdict = if (w.bigRow) items.takeWhile { it.kind != PageItem.HEAD }.firstOrNull { it.kind == PageItem.ROW } else null
    if (verdict != null) items = items.filter { it !== verdict }
    val side = w.side.mapNotNull { r -> items.firstOrNull { it.kind == PageItem.ROW && r.fits(it.title) }?.let { r to it } }
    val barred = w.bar.mapNotNull { k -> items.firstOrNull { it.title == k.first && it.kind != PageItem.TEXT && it.kind != PageItem.HEAD }?.let { Line(it, k.second) } }
    val gone = side.map { it.second } + barred.map { it.item }
    val buttons = items.filter { it.kind == PageItem.BUTTON && it !in gone && it.tint == 0 }
    // a few loose buttons are the page's own; many are a choice and stay with the list
    val loose = if (buttons.size <= 2 - barred.size.coerceAtMost(2)) buttons else emptyList()
    val picture = items.firstOrNull { it.kind == PageItem.PICTURE }
    val dots = items.filter { it.tint != 0 && it.kind == PageItem.BUTTON }
    if (dots.isNotEmpty()) items = items.filter { it !in dots }
    val rows = items.filter { !(w.grid && it.kind != PageItem.ROW && (it.kind != PageItem.HEAD || dots.isNotEmpty())) && it !in gone && it !in loose && it.kind != PageItem.PICTURE }
    val has = rows.any { it.kind == PageItem.ROW || it.kind == PageItem.SLIDER }
    val beside = if (has) rows.filter { it.kind == PageItem.TEXT && (it.title.length > 60 || picture != null) } else emptyList()
    val big = (w.big?.invoke(all) ?: verdict?.let { say(it.title) to say(it.line) })
    fun tick(l: Line): Line {
        if (!w.ticks || l.kind != PageItem.ROW) return l
        val i = l.title.lastIndexOf(" \u00B7 ")
        return Line(l.item, if (i > 0) l.title.substring(0, i) else l.title, l.sub, if (i > 0) l.title.substring(i + 3) else l.value, l.about, if (i > 0) l.title.substring(0, i) else l.name, l.item.on ?: l.ember, false, l.acts)
    }
    return Laid(
        heading, (if (p.line.isNotEmpty() && (p.key == "Advanced" || p.key == "DriverActivity" && w === PAGES[p.key])) "For ${p.line}" else w.sub?.invoke(all))?.let(::say), order(w.groups, rows.filter { it !in beside && !(big != null && it.kind == PageItem.TEXT && (it.title == big.first || it.title == big.second)) }).map(::tick).let { l -> if (p.key == "MiiActivity") l.map { if (it.title == "New Mii") Line(it.item, "New") else it }.sortedBy { it.title == "New" } else l }, barred + loose.map { Line(it, say(it.title)) },
        if (big != null || w.aside != null && w.icon != null) emptyList() else beside.map { Line(it, say(it.title)) }, big?.first ?: w.asideTitle?.invoke(items), big?.second ?: if (w.aside != null && (heading == "Companions" || heading.startsWith("Companion of "))) COMPANION else w.aside, w.verb, w.verbs, picture,
        w.icon, big != null, tabs.map { Line(it, say(it.title)) }, w.tabWord, w.tabRow, w.grid, side.map { (r, i) -> line(r, i) }, w.barBeside, dots.map { Line(it, say(it.title)) }, x?.let { Line(it, w.x!!.second) }, y?.let { Line(it, w.y!!.second) }, w.all && rows.any { it.on != null }, bare(p, rows),
    )
}

/** The row that opens a page's inner page. */
internal fun door(p: RowsFacts, x: PageItem) = PAGES[p.key]?.fold?.title == x.title && x.opens

/** Peanuts' popups that are whole pages here, by their titles (PAGES has their words). */
internal fun isPage(title: String) = title in PAGES || title == MAPPING || title == CHANGES || title == BRING

internal class PopupWords(val title: String, val rows: List<Line>, val chosen: Line?)

/** A popup in Skewer's words. */
/** The end of the question a second game asks (SkewerSwitch): its yes is the main button, though the focus starts on Cancel. */
internal const val RUNS = " is still running"

internal fun sayPopup(f: PopupFacts): PopupWords {
    if (f.title == "Delete the app's data?") clearing(f)?.let { return it }
    if (f.items.any { it.title == "What is in the folder?" }) return folders(f)
    if (f.title == "Add a folder") return another(f)
    if (f.title == SavesPlace.ASK) return PopupWords(f.title, f.items.map { Line(it, it.title, it.line.ifBlank { null }) }, null)   // its lines are whole sentences, none is a value
    if (f.title.isBlank()) untitled(f)?.let { return sayPopup(it) }
    val rows = downloads(sized(f.items)).filter { !(it.kind == PageItem.TEXT && Regex("[0-9]+%").matches(it.title)) }.map { x -> choice(line(null, x), f.title) }
    return PopupWords(POPUPS[f.title] ?: say(f.title), rows, f.chosen.takeIf { it >= 0 }?.let { c -> rows.firstOrNull { it.item === f.items.getOrNull(c) } })
}

/** A text that ends in a bar's value and the bar under it (the frame rate overlay's "Size 125%") are one value. */
private fun sized(l: List<PageItem>): List<PageItem> {
    val out = ArrayList<PageItem>()
    for (x in l) {
        val m = out.lastOrNull()?.takeIf { x.kind == PageItem.SLIDER && x.title == "Value" && it.kind == PageItem.TEXT }?.let { Regex("^(.+?) ?([0-9]+ ?%)$").find(it.title) }
        if (m != null) out[out.size - 1] = x.named(m.groupValues[1], m.groupValues[2].replace(" ", "")).also { it.at = x.at } else out += x
    }
    return out
}

/** Peanuts' windows without a title get one that says what happened: a short first sentence is it, else what the sentence is about. */
internal fun untitled(f: PopupFacts): PopupFacts? {
    val at = f.items.indexOfFirst { it.kind == PageItem.TEXT }
    if (at < 0) return if (f.items.isEmpty() && f.buttons.isEmpty()) null else titled(f, "Choose", f.items)
    val s = f.items[at].title.trim()
    val (title, text) = when {
        s == "No log yet." -> "No log yet" to "Skewer writes one each time a game runs."
        s == "No log of this game yet." -> "No log yet" to "Skewer writes one each time this game runs."
        Regex("[^.:\u2026]{1,44}\u2026").matches(s) -> s.dropLast(1) to ""   // what it does now
        s.endsWith("\u2026") && "\n" in s -> s.substringAfterLast("\n").trim().dropLast(1) to s.substringBeforeLast("\n").trim()
        s.endsWith(" freed.") -> "Removed" to s
        "is running" in s || "still working" in s || "already running" in s -> "Not right now" to s
        Regex("^Not (copied|restored): .*", RegexOption.DOT_MATCHES_ALL).matches(s) -> s.substringBefore(":") to s.substringAfter(": ").replaceFirstChar { it.uppercase() }
        Regex("^[^.:/]{3,44}\\.( .*)?$", RegexOption.DOT_MATCHES_ALL).matches(s) -> s.substringBefore(".") to s.substringAfter(".").trim()
        else -> "That didn\u2019t work" to s
    }
    return titled(f, title, f.items.toMutableList().also { l -> if (text.isEmpty()) l.removeAt(at) else l[at] = f.items[at].named(text, "") })
}
private fun titled(f: PopupFacts, title: String, items: List<PageItem>) = PopupFacts(title, items, f.buttons, if (items.size == f.items.size) f.chosen else -1).also { it.several = f.several }

/** Add a folder: what can be in it, the four kinds the player has first. */
private fun folders(f: PopupFacts): PopupWords {
    val saves = if (f.items.any { it.title == "Saves" }) null else SkewerPages.activity()?.let { dev.peanuts.ui.SkewerBridge.savesFolder(it) }?.also { x -> val go = x.act; x.act = Runnable { SkewerPages.activity()?.let { a -> Popups.top(a)?.let(Popups::back) }; go?.run() } }
    val items = f.items.filter { it.kind == PageItem.ROW && it.title != NO_FOLDER }.map { x ->
        // no saves folder yet: the question where they go, with the Hearth folder in it, in place of Android's choice of a folder
        if (x.title != "Saves") x else x.copy().also { it.act = Runnable { SkewerPages.activity()?.let { a -> Popups.top(a)?.let(Popups::back); dev.peanuts.ui.SkewerBridge.savesPlace(a) } } }
    } + listOfNotNull(saves)
    val rows = items.map { x ->
        val k = KINDS.firstOrNull { it.first == x.title }
        Line(x, k?.second ?: say(x.title), if (x === saves) place(x.line) else if (k == null) say(x.line).ifBlank { null } else k.third, icon = FOLDER_ICONS[x.title] ?: FireIcons.folder)
    }.sortedBy { l -> KINDS.indexOfFirst { it.first == l.item.title }.let { if (it < 0) 99 else it } }
    return PopupWords("What is in the folder?", rows, null)
}
/** The same once a folder was added: what was, and what else can be, in the words of the first question. */
private fun another(f: PopupFacts): PopupWords = PopupWords("Add a folder", f.items.filter { it.title != NO_FOLDER }.map { x ->
    val l = line(null, x)
    val name = KINDS.firstOrNull { it.first == x.title }?.second ?: l.title
    val kind = KINDS.firstOrNull { it.first == l.value }?.second ?: l.value
    Line(x, name, l.sub, kind, l.about, name, l.ember, l.locked, l.acts)
}, null)
/** Peanuts' folder for the covers of two other frontends. Hearth keeps its own to itself, so Skewer does not ask for one; a folder set before stays in Settings. */
private const val NO_FOLDER = "Frontend pictures"
private val KINDS = listOf(Triple("Games", "Games", "NSP, XCI and dump folders"), Triple("Updates and DLC", "Updates and DLC", null), Triple("Builds", "Builds", "Where built games go"), Triple("Saves", "Saves", null), Triple("Frontend", "Show built games in Hearth", "A small file for each"))
private val FOLDER_ICONS = mapOf("Games" to FireIcons.pad, "Updates and DLC" to FireIcons.plus, "Builds" to FireIcons.layers, "Saves" to FireIcons.save, "Frontend" to FireIcons.page, "Allow file access" to FireIcons.lock)

/** What goes when Skewer's data is deleted: a row for each, with its size; all of it is named, the keys and settings too. */
private fun clearing(f: PopupFacts): PopupWords? {
    val all = f.items.filter { it.kind == PageItem.TEXT }
    fun size(vararg starts: String) = all.firstOrNull { x -> starts.any { x.title.startsWith(it) } }?.title?.let { Regex(", ([^,.]*(?:[.,][0-9][^,.]*)?)\\.").find(it)?.groupValues?.get(1) }
    val saves = size("Your saves,", "The saves in"); val backups = size("Their backups,"); val builds = size("The builds in")
    if (saves == null || backups == null || builds == null) return null   // still counting, or Peanuts says it in other words: then as it stands
    val own = all.firstOrNull { "Your saves folder" in it.title }
    fun row(name: String, line: String, on: Boolean) = Line(PageItem(PageItem.ROW, name, line, all[0].view).also { it.does = false }, name, line, "", null, name, on)
    fun much(s: String) = if (s == "none") "None" else s
    val text = "This can't be undone. Keys, firmware and settings go too. Your game files and the folders you picked stay" + (if (own != null) ", your saves folder too." else ".")
    return PopupWords("Delete Skewer's data?", listOf(
        Line(PageItem(PageItem.TEXT, text, "", all[0].view), text), row(if (own != null) "Saves in Skewer" else "Your saves", much(saves), saves != "none"), row("Backups of saves", much(backups), backups != "none"),
        row("Built games in Skewer", much(builds) + if (builds == "none") "" else ", to be built again", builds != "none")), null)
}

/** A choice that explains itself in brackets or after a colon says that in its second line; the slider of a popup has the popup's name. */
private fun choice(l: Line, title: String): Line {
    if (l.kind == PageItem.SLIDER && l.title == "Value") return Line(l.item, "How loud".takeIf { title == "Sound volume" } ?: say(title), l.sub, l.value, l.about)
    if (l.item.picked == null || l.sub != null) return l
    val m = Regex("^([^(:]+?)(?: \\((.+)\\)|: (.+))$").find(l.title) ?: return l
    val rest = m.groupValues[2].ifEmpty { m.groupValues[3] }
    if (rest.length < 6 || title.contains("language", true)) return l
    return Line(l.item, m.groupValues[1], rest.replaceFirstChar { it.uppercase() }, l.value, l.about, m.groupValues[1], l.ember, l.locked, l.acts)
}
