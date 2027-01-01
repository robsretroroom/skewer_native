package app.hearth.skewer.ui

/** A test that never ends holds its whole run for twenty minutes and says nothing: this one says where it stands, and ends. */
class Hang(private val seconds: Long = 240) : org.junit.rules.TestWatcher() {
    private var over: Thread? = null
    override fun starting(d: org.junit.runner.Description) {
        over = Thread {
            try { Thread.sleep(seconds * 1000) } catch (e: InterruptedException) { return@Thread }
            val all = Thread.getAllStackTraces().filterKeys { "Main" in it.name || "Test worker" in it.name }.map { (t, s) -> t.name + ": " + s.take(60).joinToString(" ") { it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber } }
            java.io.File("build/test-results/testReleaseUnitTest").apply { mkdirs() }.resolve("hang-${d.testClass.simpleName}.txt").writeText("STATE hang ${d.displayName} " + all.joinToString(" // ").replace('<', '(').replace('&', '+') + "\n")
            Runtime.getRuntime().halt(1)
        }.apply { isDaemon = true; start() }
    }
    override fun finished(d: org.junit.runner.Description) { over?.interrupt() }
}
