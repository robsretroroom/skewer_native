package app.hearth.skewer.ui

/**
 * Skewer's words and order over Peanuts' rows (Paul's boards). Peanuts' hidden pages stay the ones that know every setting; this says what each of their rows is
 * called here, which line stands under it, what its value looks like and where it stands. A row this table does not know keeps Peanuts' words and stands after the
 * others of its group, so nothing Peanuts adds or moves is ever lost.
 */
internal class Line(
    val item: PageItem, val title: String = item.title, val sub: String? = null, val value: String = "", val about: String? = null, val name: String = title,
    val ember: Boolean? = null, val locked: Boolean = false,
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
    /** A page Peanuts draws with something of its own: shown larger. */
    val picture: PageItem? = null,
)

/** One row's words. [from]: Peanuts' title; one that ends in * matches what begins so. */
internal class R(
    val from: String, val title: String? = null, val sub: ((PageItem) -> String?)? = null, val value: ((PageItem) -> String?)? = null, val about: String? = null, val name: String? = null, val ember: ((PageItem) -> Boolean?)? = null,
) {
    fun fits(t: String) = if (from.endsWith("*")) t.startsWith(from.dropLast(1)) else t == from
}

internal class G(val name: String, vararg val rows: R)

internal class PageWords(
    val title: String? = null, val sub: ((List<PageItem>) -> String?)? = null, val groups: List<G> = emptyList(), val verb: String = "Select", val asideTitle: ((List<PageItem>) -> String?)? = null, val aside: String? = null,
    /** Peanuts' texts and buttons that Skewer says elsewhere or has as a button of the controller. */
    val drop: Set<String> = emptySet(),
    /** Buttons for the bar at the bottom left, by Peanuts' words, and what they say here. */
    val bar: List<Pair<String, String>> = emptyList(),
)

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
    Regex("\\bPhone's language\\b") to "The device's language", Regex("\\bThe phone's clock\\b") to "The device's own", Regex("\\b[Tt]his phone\\b") to "this device", Regex("\\bphone's\\b") to "device's", Regex("\\bphones\\b") to "devices", Regex("\\bPhone\\b") to "Device", Regex("\\bphone\\b") to "device",
    Regex("\\bBottom screen\\b") to "Second screen", Regex("\\bbottom screen\\b") to "second screen", Regex("\\bin-game menu\\b") to "quick menu", Regex("\\bIn-game menu\\b") to "Quick menu", Regex("\\bOn Home\\b") to "In the library", Regex("\\bon Home\\b") to "in the library", Regex("\\bHome shows\\b") to "the library shows",
    Regex("\\bTap to\\b") to "Press to", Regex("\\bTap the\\b") to "Press the", Regex("\\btap its tile\\b") to "open its page",
    Regex("([Cc])olour") to "$1olor", Regex("\\bUsers\\b") to "Players", Regex("\\busers\\b") to "players", Regex("\\bUser\\b") to "Player", Regex("\\buser\\b") to "player", Regex("\\bpop-ups\\b") to "messages", Regex("\\bPop-ups\\b") to "Messages", Regex("\\bpop-up\\b") to "message", Regex("\\bPop-up\\b") to "Message",
    Regex("a peanut\\b") to "a fire", Regex("Peanuts' stand") to "Skewer's stand", Regex("Peanuts' own stand") to "Skewer's own stand", Regex("Peanuts' own card") to "a plain card", Regex("\\bPeanuts Native's launcher\\b") to "Skewer", Regex("the Peanuts tab") to "the quick menu",
    Regex("Tap ") to "Press ",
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
private val SETTINGS: Map<String, List<G>> = mapOf(
    "library" to listOf(
        G("Folders",
            R("Game folder", sub = { place(it.line).ifEmpty { "Not chosen yet" } }, value = { Model.games.size.let { n -> if (n == 1) "1 game" else "$n games" } }, about = "Where Skewer looks for the games you dumped yourself. As many folders as you like, also on an SD card."),
            R("Add folder", "Add a folder", t("Games, updates, builds or saves")), R("Rescan", "Look for new games", t(null), t("")),
            R("Folders", "All folders", t("What each one is used for")), R("Update and DLC folder*", sub = { place(it.line) }, value = t(""))),
        G("Home",
            R("View", sub = t("Showcase, a grid or a list"), value = plain, about = "How the library shows your games. The button at the bottom left of the library switches it too."),
            R("Sort by", sub = t("Recent always goes by last played"), value = plain, about = "The order of your games in the library. What cannot be played yet stands at the end.")),
        G("Games", R("Open game page first", sub = t("A opens the page, not the game"), about = "On, A on a game opens its page. Off, the game starts at once, and its page is in its options."), R("Played", "Play time", value = plain, sub = t(null)), R("Load NSP / XCI directly", sub = t("Off: a copy is imported first"))),
        G("Pictures", R("Frontend pictures", "Pictures from Hearth", sub = { it.line.takeIf { l -> l.startsWith("/") }?.let(::place) ?: it.line })),
    ),
    "building" to listOf(
        G("Builds",
            R("Only while charging", sub = t("A new build waits for the charger"), about = "Building uses the whole chip. With this on, a build that is running goes on, but the next one waits until you plug in."),
            R("Overnight", sub = t("From 23:00 to 7:00"), about = "New builds start only at night. A build that runs at 7:00 goes on; the next one waits for the next night."),
            R("Build kits", sub = t("What builds your games"), value = { it.line.substringAfterLast(", ", "").replaceFirstChar { c -> c.uppercase() } }),
            R("Keep the screen on while preparing", "Keep the screen on", t("While the library shows a build"))),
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
            R("Games without a companion", value = { it.line.replace("Stats", "Frame rate") }, sub = t(null)), R("Swap screens", "Swap the screens", t(null)), R("Match main screen brightness", "Same brightness", t("Follows the main screen while a companion shows"))),
        G("Companion", R("Companions", sub = t("Pages for your games"), value = t("")), R("Companion beside the game", "Beside the game", t("On one wide screen")), R("Companion on a TV", "On a TV", t("While you play on this device"))),
        G("TV", R("TV and monitors", "TVs and monitors", t(null), { if (it.line.startsWith("System")) "As Android does it" else it.line.substringBefore(":") })),
        G("Display", R("Screen rotation", value = { it.line.substringBefore(":") }, sub = t(null)), R("Arrange screens", "Arrange the screens", t("Where the game sits on this screen"))),
    ),
    "mods" to listOf(
        G("In the game", R("Mods tab", "Mods and cheats in the quick menu", t(null), about = "Shows the tab Mods and cheats while you play. Cheats change at once, mods from the next start.", name = "In the quick menu")),
        G("Mod kits", R("Mod kits", "Look for new mod kits", t("They keep mods working after an update"), { it.line.substringBefore(",") })),
    ),
    "users" to listOf(
        G("Who plays", R("Add a user", "Add a player", t("Each has saves of their own")), R("Who's playing?", "Ask who plays", t("When there are two or more"), { if (it.line.startsWith("Asks")) "At the start" else it.line }),
            R("Saves folder", value = { place(it.line) }, sub = t(null))),
        G("amiibo", R("amiibo", sub = t("Games find yours, no figure needed"), about = "Files of figures you own. Skewer brings none. A game finds them from its next start."), R("amiibo pictures", sub = t("Loaded from the internet"))),
        G("Miis", R("Miis", sub = t("Shared by every player"), value = { Regex("^[0-9]+|^No").find(it.line)?.value?.let { n -> if (n == "No") "None yet" else n } ?: "" })),
    ),
    "hearth" to listOf(
        G("Together with Hearth",
            R("Match Hearth", sub = { it.line }, about = "Skewer looks and sounds like Hearth, and follows when you change something there. The look, the accent and the volume are then set in Hearth."),
            R("Hearth's game folder", sub = t("Use the same games"), value = { it.line.substringAfterLast(" \u00B7 ") }, about = "The folder Hearth keeps your games in. With the same one, each app shows what the other finds."),
            R("Frontend folder", "Show built games in Hearth", { if (it.line.startsWith("/")) place(it.line) else "Each built game gets a small file that starts it" }, t(""), "Each game that is ready gets a small file in a folder Hearth can read. Pressed there, it starts the game here."), R("Open Hearth")),
    ),
    "look" to listOf(
        G("Look", R("Look", value = { it.line.removePrefix("As in Hearth. ") }, sub = t(null)), R("Accent", value = { it.line.removePrefix("As in Hearth. ") }, sub = t(null)), R("Animations", sub = t("The splash and moving focus"))),
        G("Sound", R("Menu sounds", sub = t(null), about = "Small sounds for the controller, and the splash's."), R("Sound volume", value = { it.line.removePrefix("As in Hearth. ") }, sub = t(null)), R("Haptics", "Vibration of the menus", t(null), { if (it.line.startsWith("System")) "As Android" else it.line.substringBefore(":") })),
        G("Small messages", R("Pop-ups", "Show them", t("Over a game and in the app")), R("Place in games", value = plain, sub = t(null)), R("Pop-up time", "How long", t(null), plain), R("Pop-up size", "Size", t(null), plain), R("Pop-ups at once", "At once", t(null), plain), R("Pop-up sound", "A sound with them", t(null))),
    ),
    "controls" to listOf(
        G("Controllers",
            R("Controllers", sub = { if (it.line.startsWith("No controller")) "None connected" else it.line.substringAfter("connected: ", it.line) }, value = { if (it.line.startsWith("1 connected")) "Player 1" else "" }, about = "Buttons, sticks and rumble for each controller. Skewer remembers them for every kind."),
            R("Button mapping", value = plain, sub = t(null), about = "Which button of your controller presses which button of a game, for every game. A game can have its own, and so can a controller.")),
        G("Touch", R("On-screen controller", "On-screen controls", t("Layout, size and look"))),
        G("In a game", R("Quick menu button", "Button for the quick menu", t("For controllers without Back"), { it.line.substringBefore(". ") })),
    ),
    "app" to listOf(
        G("From your console",
            R("Keys", sub = { if (it.line.startsWith("Needed")) "From your own console" else "Set, from your own console" }, value = { if (it.line.startsWith("Needed")) "Not set" else "" }, about = "The prod.keys of your own console. Skewer needs them to read your games. They never leave this device."),
            R("Firmware", sub = { if (it.line.startsWith("Used by")) "From your own console" else it.line.substringBefore(". ") }, value = { if (it.line.startsWith("Used by")) "Not added" else "" })),
        G("Skewer",
            R("Tour of Skewer", sub = t("The cards from the first start"), value = t("See again")), R("App update", "Update"), R("Check for updates", sub = { it.line.substringBefore(" \u00B7 ") }, value = { it.line.substringAfter(" \u00B7 ", "").replaceFirstChar { c -> c.uppercase() } }), R("Beta updates", sub = t("Get new versions early")), R("Changelog", "What changed", { it.line.replace("What is new in ", "Skewer ") }, t("")),
            R("Readiness check", "Check this device", t("Can it run your games?"), t("")), R("About, licences and credits", "About and licences", t(null), t(""))),
        G("Help", R("Answers", "Questions and answers", { it.line }), R("Questions and answers", "Peanuts' answers online", t("Opens the browser")), R("Share log", "Share the log", t("Of the newest run"), t(""))),
        G("For finding faults", R("Graphics self-test", sub = t("About 20 seconds"), value = t("Start")), R("Tester settings", sub = t("More rows in a game's settings")), R("Developer view", sub = t("Messages for testers over the game")), R("ADB control (debug)", "Control over USB", t("For tools on a computer")), R("Advanced", sub = t("Every switch, with a search"), value = { if ("set" in it.line) it.line else "" })),
    ),
)

/** A game's tabs, by the key of Peanuts' area. */
private val AREAS: Map<String, List<G>> = mapOf(
    "graphics" to listOf(
        G("Picture",
            R("Console mode", sub = t("Sharper on a TV, faster in the hand"), value = before(" ("), about = "Docked draws the picture larger, handheld runs lighter. From the next start."),
            R("Resolution scale", "Resolution", t("What the game draws"), before(" (")), R("Upscaler", sub = t("Brings it to your screen"), value = before(" (")), R("Display", "Shape", t("How it fills your screen"), before(" (")), R("CRT filter", "Screen filter", t(null), before(" ("))),
        G("Speed", R("Frame rate cap", "Frame rate limit", t(null), before(" (")), R("Frame generation", value = plain, sub = t(null)), R("Dynamic resolution", value = plain, sub = t(null))),
        G("Driver", R("GPU driver", value = { if (it.line == "System") "The system's" else it.line }, sub = t(null))),
    ),
    "options" to listOf(G("Game options", R("Game language", value = { it.line.substringAfter(" \u00B7 ").replace("Phone's language", "As the device") }, sub = t(null), about = "The game speaks this language from its next start. Not every game has every language."), R("amiibo", sub = t("The game finds yours")), R("Full vegetation", sub = t("Heavier in the forest")), R("Link Play", "Link play", t("With a game on the same Wi-Fi"), before(" (")))),
    "controls" to listOf(G("Controls", R("Button mapping", sub = t("For this game"), value = { it.line.replace("Default", "As in Settings") }, about = "Which button of your controller presses which button of the game. Default follows Settings, Controls."), R("Rumble", sub = t(null)),
        R("Motion sensitivity", sub = t("How strongly the game answers when you tilt"), value = before(" \u00B7 ")), R("On-screen controller", "On-screen controls", t("When they show, and where"), before(" \u00B7 ")))),
    "companion" to listOf(G("Companion", R("Companion", sub = t("A page that knows this game"), value = { it.line.takeIf { l -> l.length <= 24 } ?: "" }, about = "The companion follows you while you play."), R("Show the companion", "Where it shows", t(null), plain), R("Arrange screens", "Arrange the screens", t("Move the game and the companion")))),
    "saves" to listOf(
        G("The save timeline"),
        G("Your save", R("Back up saves", "Back up the save", { it.line }), R("Restore saves", "Bring one back", t("The save of now is backed up first")), R("Import save", "Import a save", t("From a folder or a zip")), R("Copy to another user", "Copy to another player", t(null)), R("Delete save data", "Delete the save\u2026", t("Backed up first"))),
    ),
    "build" to listOf(G("Build kit", R("Version*", sub = t("What builds this game")), R("What changed*")), G("Build", R("Prepare again", "Build again", t("Makes only what does not fit")))),
    "files" to listOf(
        G("On this device", R("Folders", "Move to another folder", t("The game, its build and its saves")), R("Add to home screen", "Add to the home screen", t("A shortcut that starts it")), R("Export pack\u2026", "Export the build\u2026", t("One zip, into a folder you pick")), R("Import pack\u2026", "Import a build\u2026", t("A zip or a folder"))),
    ),
    "help" to listOf(
        G("Help", R("Share log\u2026", "Share the log", t("Of the newest run"), about = "One file with what the game wrote while it ran. It holds no saves and no keys."), R("Share build log", "Share the build log", t(null)), R("Report how it runs\u2026", "Report how it runs", t("On the Peanuts build kits' GitHub page")), R("Played", "Play time", t(null), plain)),
    ),
    "advanced" to listOf(G("Advanced", R("Pause on return", "Pause when you come back", t(null)), R("RAM saver", "Save memory", t("For devices with little of it")), R("Advanced switches", "More switches\u2026", t("For testers"), t("")))),
)

/** The groups of Peanuts whose name says it another way. */
private val HEADS = mapOf(
    "PC" to "Computer", "Updates" to "Skewer", "Testing" to "For finding faults", "Pop-ups" to "Small messages", "Users" to "Who plays", "Saves" to "Who plays", "Mods and cheats" to "In the game", "On this phone" to "On this device", "Add a driver" to "Add one", "From a file" to "Add one", "Pack" to "On this device", "Prepare" to "Build", "More" to "More",
)

/** The deeper pages, by the class of Peanuts' screen. */
private val PAGES: Map<String, PageWords> = mapOf(
    "DriverActivity" to PageWords(
        "GPU driver", { "For every game" }, listOf(
            G("On this device", R("System", "The system's own", t("Works with every game"), ember = { it.on })),
            G("Add one", R("Pick a zip file", "From a file", t("A driver zip"))),
        ), "Use", aside = "Another driver can fix a picture or run faster. If a game stops starting, come back to the system's own.",
        drop = setOf("System is the phone's own driver."),
    ),
    "KitsPage" to PageWords(verb = "Select", aside = "Kits hold what Skewer needs to build a game, never the game. Each one is signed.",
        groups = listOf(G("", R("Check now", "Look for new ones"), R("Download", "Look once a day"), R("Update all"), R("Import a file", "Import\u2026")))),
    "ControllersActivity" to PageWords("Controllers", { l -> l.firstOrNull { it.title.startsWith("Player ") }?.let { it.title + " of 8" } }, listOf(
        G("", R("Button mapping for every game", "Button mapping", t("For every controller"), { it.line.substringBefore(". ") }), R("Set up the buttons*", "Set up the buttons", t("Press the one that lights up")), R("Sticks*"), R("Rumble in games", "Rumble", t("For every controller")), R("Reset*"))),
        bar = listOf("Test every button" to "Test every button"), drop = setOf("1", "2", "3", "4", "5", "6", "7", "8")),
    "MiiActivity" to PageWords("Miis", { "Shared by every player" }, listOf(G("", R("New Mii", "New"), R("Import Miis", "Import\u2026"))), "Edit"),
    "PictureActivity" to PageWords("Picture", bar = listOf("Use this picture" to "Use this")),
    "TouchPage" to PageWords("On-screen controls", { "For every game" }),
    "TouchColors" to PageWords("Colors of the buttons", { "For all games" }, verb = "Use", aside = "A pressed button always lights up."),
    "TouchSkins" to PageWords("Skin of the buttons", { "For all games" }, verb = "Open", aside = "A skin only changes how the buttons look. Where they are, their size and what they press stay."),
    "ReadinessActivity" to PageWords("Check this device", verb = "Open"),
    "SelftestActivity" to PageWords("Graphics self-test", aside = "Skewer draws a small scene and checks the picture your chip makes. Afterwards you can share the log."),
    "GameCatalogPage" to PageWords("Games Skewer can build", verb = "What it needs"),
    "UpdatePage" to PageWords("Update"),
    "WhoPlaysActivity" to PageWords("Who is playing?", verb = "Play"),
)

/** Popups by Peanuts' title: what they are called here, and the words of their choices. */
private val POPUPS = mapOf("Resolution scale" to "Resolution", "Frame rate cap" to "Frame rate limit", "CRT filter" to "Screen filter", "Console language" to "Language of the games", "Quick menu button" to "Button for the quick menu", "Delete the app's data?" to "Delete Skewer's data?", "Bottom screen" to "Second screen", "Open Peanuts" to "Open Skewer")

internal fun key(p: RowsFacts) = p.kind + "/" + p.key

private fun line(r: R?, x: PageItem): Line {
    if (x.kind == PageItem.HEAD || x.kind == PageItem.TEXT) return Line(x, say(x.title))
    val help = x.help?.let(::say)
    if (r == null) {
        val (sub, value) = if (x.on != null || x.picked != null) x.line.ifBlank { null } to "" else splitLine(x.line)
        val short = sub?.let(::say)
        return Line(x, say(x.title), short, say(value), help ?: short, ember = x.picked ?: if (x.lit) true else null)
    }
    val split = if (x.on != null) x.line.ifBlank { null } to "" else splitLine(x.line)
    val sub = if (r.sub != null) r.sub.invoke(x) else split.first
    val value = if (r.value != null) r.value.invoke(x) else if (x.on != null) "" else split.second
    val title = r.title ?: say(x.title)
    return Line(x, title, sub?.let(::say)?.ifBlank { null }, say(value.orEmpty()), r.about ?: help ?: sub?.let(::say) ?: x.line.takeIf { it.isNotBlank() }?.let(::say), r.name ?: title, r.ember?.invoke(x) ?: x.picked)
}

/** Puts [items] in the order of [groups]; what they do not name follows under its own heading, or in the group of the same name. */
private fun order(groups: List<G>, items: List<PageItem>): List<Line> {
    val out = LinkedHashMap<String, MutableList<Line>>()
    val used = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<PageItem, Boolean>())
    val can = items.filter { it.kind != PageItem.HEAD && it.kind != PageItem.TEXT }
    for (g in groups) for (r in g.rows) for (x in can) if (x !in used && r.fits(x.title)) { used += x; out.getOrPut(g.name) { ArrayList() } += line(r, x); if (!r.from.endsWith("*")) break }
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

internal fun lay(p: RowsFacts, items: List<PageItem>, follows: Boolean): Laid = when (p.kind) {
    "settings" -> Laid(p.title, "Settings", order(SETTINGS[p.key].orEmpty(), items).map { if (follows && p.key == "look" && it.item.title in FOLLOWED) Line(it.item, it.title, "Set in Hearth", it.value, IN_HEARTH, locked = true) else it })
    "area" -> Laid(p.title, null, order(AREAS[p.key].orEmpty(), items))
    else -> page(p, items)
}

/** One of the deeper pages: Peanuts' header (Back, the name) is Skewer's own; drawings and longer texts go beside the list, loose buttons into the bar. */
private fun page(p: RowsFacts, all: List<PageItem>): Laid {
    val w = PAGES[p.key] ?: PageWords()
    val head = all.firstOrNull { it.kind == PageItem.HEAD }
    val items = all.filter { x -> x !== head && !(x.kind == PageItem.BUTTON && x.title == "Back") && w.drop.none { d -> x.title == d || d.length > 3 && x.title.startsWith(d) } }
    val heading = say(w.title ?: head?.title ?: p.title)
    val barred = items.filter { x -> w.bar.any { it.first == x.title } }
    val buttons = items.filter { it.kind == PageItem.BUTTON && it !in barred }
    // a few loose buttons are the page's own; many are a choice (tabs, pages) and stay with the list
    val loose = if (buttons.size <= 2 - barred.size.coerceAtMost(2)) buttons else emptyList()
    val picture = items.firstOrNull { it.kind == PageItem.PICTURE }
    val rows = items.filter { it !in barred && it !in loose && it.kind != PageItem.PICTURE }
    val has = rows.any { it.kind == PageItem.ROW || it.kind == PageItem.SLIDER }
    val side = if (has) rows.filter { it.kind == PageItem.TEXT && (it.title.length > 60 || picture != null) } else emptyList()
    return Laid(
        heading, w.sub?.invoke(items)?.let(::say), order(w.groups, rows.filter { it !in side }), barred.map { b -> Line(b, w.bar.first { it.first == b.title }.second) } + loose.map { Line(it, say(it.title)) },
        side.map { Line(it, say(it.title)) }, w.asideTitle?.invoke(items), w.aside, w.verb, picture,
    )
}

internal class PopupWords(val title: String, val rows: List<Line>, val chosen: Line?)

/** A popup in Skewer's words. */
internal fun sayPopup(f: PopupFacts): PopupWords {
    val rows = f.items.map { line(null, it) }
    return PopupWords(POPUPS[f.title] ?: say(f.title), rows, f.chosen.takeIf { it >= 0 }?.let { rows.getOrNull(it) })
}
