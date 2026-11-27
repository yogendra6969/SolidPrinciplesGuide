package com.example.solid.common

/**
 * One runnable lesson shown as a card in the sample app.
 *
 * Every SOLID module returns a list of these. The app does not know anything about the
 * lesson itself: it only shows the text fields and calls [run] when you tap "Run".
 *
 * @property title short name shown on the card, e.g. "1. God class vs focused classes".
 * @property summary one or two sentences: what the demo is about.
 * @property noticeThis what you should look for in the code and in the output.
 * @property run the lesson code. It returns a text log that the app prints on screen.
 */
class SolidDemo(
    val title: String,
    val summary: String,
    val noticeThis: String,
    val run: () -> String
)

/**
 * Small helper that builds a multi-line text log without manual StringBuilder code.
 *
 * Usage: `log { line("hello"); line("world") }` returns "hello\nworld\n".
 *
 * @param block code that receives a [LogBuilder] and calls [LogBuilder.line] to add text.
 * @return all lines joined into one String.
 */
fun log(block: LogBuilder.() -> Unit): String = LogBuilder().apply(block).text()

/** Collects lines of text. Created by [log]; you normally never create it yourself. */
class LogBuilder {
    private val sb = StringBuilder()

    /**
     * Adds one line of output.
     *
     * @param text the text to print (default empty = blank line).
     */
    fun line(text: String = "") { sb.appendLine(text) }

    /** @return everything added so far as one String. */
    fun text(): String = sb.toString()
}
