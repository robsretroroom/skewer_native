package dev.peanuts.ui;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.peanuts.ui.SettingsSections.Group;
import dev.peanuts.ui.SettingsSections.Section;

/**
 * Skewer's ten settings cards (Paul's choice) in the form of Peanuts' own table (SettingsSections.ALL reads this one): which row of Settings goes to which card.
 * Rows are found by their title, so a row Peanuts adds later lands under "More" of the card its heading belongs to and is never lost. Some cards keep the
 * key of Peanuts' section whose page has parts of its own: "screens" (the picture of the screens), "users" (the players' cards), "graphics", "controls".
 */
final class SkewerSections {
    private SkewerSections() {}

    private static SettingsSections.Row r(String title, String icon) { return new SettingsSections.Row(title, icon); }

    static final List<Section> ALL = Collections.unmodifiableList(Arrays.asList(
            new Section("library", "Library", "library", "How your games are shown, your console's keys and firmware, where Skewer finds your games, and the time you played.",
                    new Group("View", r("View", "library"), r("Open game page first", "game"), r("Sort by", "library")),
                    new Group("From your console", r("Keys", "key"), r("Firmware", "firmware")),
                    new Group("Folders", r("Game folder", "folder-games"), r("Add folder", "add"), r("Update and DLC folder", "addons"), r("Folders", "folder"), r("Rescan", "search")),
                    new Group("Pictures", r("Frontend pictures", "picture")),
                    new Group("Play time", r("Played", "clock"))),
            new Section("building", "Building", "build", "How games are built, where they go and the space they take.",
                    new Group("Builds", r("Only while charging", "battery"), r("Overnight", "sleep"), r("Keep the screen on while preparing", "awake"), r("Build kits", "kit"), r("Load NSP / XCI directly", "storage")),
                    new Group("Space", r("Build folder", "folder-build"), r("Free up space", "trash"), r("Storage", "storage")),
                    new Group("PC", r("Ignore PCs", "link"))),
            new Section("graphics", "Playing", "driver", "For every game. A game's own page changes them for that game only.",
                    new Group("Picture", r("Console mode", "docked"), r("Resolution", "resolution"), r("Resolution scale", "scale"), r("Upscaler", "upscale"), r("FSR sharpness", "sharpness"),
                            r("Dynamic resolution", "dynamic"), r("CRT filter", "crt"), r("CRT filter on the bottom screen", "crt")),
                    new Group("Speed", r("Frame rate cap", "gauge"), r("Frame generation", "frame-gen"), r("Frame generation options", "frame-gen"), r("Use fast cores", "cores"), r("Learn shaders while playing", "shader-learn")),
                    new Group("Driver", r("GPU driver", "driver")),
                    new Group("While you play", r("Overlay", "overlay"), r("Start screen", "play"), r("Smooth Experience", "gauge"), r("Preparing graphics notice", "hourglass"), r("Graphics driver notice", "driver"), r("Play with other apps' sound", "audio")),
                    new Group("Console", r("Console language", "language"), r("Time of day", "clock"))),
            new Section("screens", "Second screen", "companion", "What each screen shows and where the companion goes.",
                    new Group("Second screen", r("Bottom screen", "companion"), r("Games without a companion", "screens-cover"), r("Swap screens", "swap-off"), r("Match main screen brightness", "sun")),
                    new Group("While you play", r("Second screen brightness", "sun"), r("Black background", "contrast"), r("Shift the picture", "motion"), r("Dim after 10 minutes", "sleep"), r("Frame time graph", "gauge")),
                    new Group("Companion", r("Companions", "companion"), r("Companion beside the game", "beside"), r("Companion on a TV", "tv-companion")),
                    new Group("TV", r("TV and monitors", "tv")),
                    new Group("Display", r("Screen rotation", "screen-landscape"), r("Arrange screens", "picture"))),
            new Section("mods", "Mods and cheats", "mods", "Mods and cheats of a game are on its page. Here is what holds for all of them.",
                    new Group("Mods and cheats", r("Mods tab", "mods"), r("Mod kits", "kit"))),
            new Section("users", "Saves", "saves", "Who plays, where the saves are kept, and Miis and amiibo.",
                    new Group("Users", r("Users", "user")), new Group("Miis", r("Miis", "mii")),
                    new Group("Saves", r("Saves folder", "folder-saves"), r("Saves place", "folder-saves"), r("Bring saves from Peanuts", "folder-saves")),
                    new Group("amiibo", r("amiibo", "amiibo"), r("amiibo pictures", "amiibo"))),
            new Section("hearth", "Hearth", "external", "What Skewer shares with Hearth while Hearth is installed.",
                    new Group("Hearth", r("Match Hearth", "contrast"), r("Use Hearth's button layout", "buttons"), r("Hearth's game folder", "folder-games"), r("Frontend folder", "external"), r("Open Hearth", "external"))),
            new Section("look", "Look and sound", "contrast", "Colors, animations, sounds and vibration.",
                    new Group("Look", r("Look", "contrast"), r("Accent", "picture"), r("Background blur", "picture")),
                    new Group("Sound", r("Interface sounds", "sound"), r("Sound volume", "audio"), r("Haptics", "haptics"), r("Animations", "motion")),
                    new Group("Pop-ups", r("Pop-ups", "info"), r("Place in games", "aim"), r("Pop-up time", "clock"), r("Pop-up size", "resize"), r("Pop-ups at once", "layers"), r("Pop-up sound", "sound"))),
            new Section("controls", "Controls", "controller", "Buttons, touch controls and controllers, for every game.",
                    new Group("Controllers", r("Controller", "controller"), r("Button layout", "buttons"), r("Learn the confirm button", "buttons"), r("Letter on the button", "buttons"), r("Controllers", "controller"), r("Button mapping", "buttons")),
                    new Group("Touch", r("Touch controls", "touch-controls")),
                    new Group("In a game", r("Quick menu button", "menu"))),
            new Section("app", "System", "settings", "Updates, help and testing.",
                    new Group("Updates", r("App update", "download"), r("Check for updates", "update"), r("Check automatically", "update"), r("Beta updates", "update"), r("Changelog", "log")),
                    new Group("Backup", r("Back up now", "folder-saves"), r("Weekly backup", "folder-saves"), r("Restore", "folder-saves")),
                    new Group("Access", r("Access to files", "folder-games"), r("Access to alarms", "clock"), r("Access to notifications", "info")),
                    new Group("Help", r("Tour of Skewer", "question"), r("Setup again", "question"), r("Readiness check", "check"), r("Graphics self-test", "self-test"), r("Answers", "question"), r("Questions and answers", "question"), r("Share log", "share"), r("Send log", "share"), r("About, licences and credits", "info"), r("Licences", "info")),
                    new Group("About", r("About Skewer", "info"), r("Source code", "external"), r("Licences", "info"), r("The people behind Peanuts Native", "user"), r("Games Skewer can build", "game")),
                    new Group("Testing", r("Advanced", "settings"), r("Tester settings", "flask"), r("ADB control (debug)", "usb"), r("Developer view", "terminal"))),
            new Section("about", "About", "info", "Skewer, the games it supports and the people who made it.")));

    /** The cards' second lines (the board's words) */
    static final String[][] CARDS = {
            {"library", "Game folders, pictures"}, {"building", "Queue, charging"}, {"graphics", "Resolution, driver"},
            {"screens", "Companions, stats"}, {"mods", "Import, order"}, {"users", "Players, amiibo"}, {"hearth", "Folder, Match Hearth"},
            {"look", "Theme, accent, keys"}, {"controls", "Buttons, touch"}, {"app", "Updates, help, about"}};

    /** Rows of Peanuts' own looks and views, which Skewer does not have */
    static final Set<String> HIDDEN = new HashSet<>(Arrays.asList("Home view", "Theme", "Sounds", "Controller: in-game panel"));
}
