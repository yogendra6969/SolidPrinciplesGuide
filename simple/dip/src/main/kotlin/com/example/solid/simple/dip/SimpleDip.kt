package com.example.solid.simple.dip

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * D = DEPENDENCY INVERSION PRINCIPLE (DIP)
 * "High-level code (what to do) should depend on ABSTRACTIONS (interfaces),
 *  not on low-level details (how it is done)."
 * Also called "program to an interface". Dependency INJECTION is the technique that supplies the detail.
 */

// =====================================================================================
// DEMO 1 - ViewModel creates its own API (violation) vs receives an interface
// =====================================================================================

/** A concrete low-level detail: pretends to call a real server. */
class RealWeatherApi {
    /** @return temperature text from the "server". */
    fun fetchTemperature(city: String): String = "28C in $city (from real server)"
}

/**
 * BAD EXAMPLE: the high-level ViewModel creates the low-level API itself with `RealWeatherApi()`.
 * Problems: cannot be tested without a server, cannot swap the API, tightly glued.
 */
class BadWeatherViewModel {
    private val api = RealWeatherApi()     // hard-wired dependency (the violation)

    /** @param city city name. @return text to show. */
    fun show(city: String): String = api.fetchTemperature(city)
}

/** The abstraction: "something that can give me a temperature". The ViewModel knows only this. */
interface WeatherSource {
    /** @param city the city to ask about. @return temperature text. */
    fun temperature(city: String): String
}

/** Production detail implementing the abstraction. */
class ServerWeatherSource : WeatherSource {
    override fun temperature(city: String) = "28C in $city (from real server)"
}

/** Test detail implementing the same abstraction. Instant, no network, predictable. */
class FakeWeatherSource : WeatherSource {
    override fun temperature(city: String) = "20C in $city (fake for tests)"
}

/**
 * GOOD EXAMPLE: receives its dependency through the constructor (constructor injection).
 *
 * @property source any [WeatherSource]: real, fake, cached...
 */
class WeatherViewModel(private val source: WeatherSource) {
    /** @param city city name. @return text to show. */
    fun show(city: String): String = source.temperature(city)
}

// =====================================================================================
// DEMO 2 - Logger abstraction
// =====================================================================================

/** Abstraction for "write a log message". */
interface Logger { /** @param message text to record. */ fun log(message: String) }

/** Keeps messages in a list so a test can check them. */
class MemoryLogger : Logger {
    /** Everything logged so far. */
    val messages = mutableListOf<String>()
    override fun log(message: String) { messages += message }
}

/** Ignores everything (useful in production when logging is off). */
class SilentLogger : Logger { override fun log(message: String) {} }

/**
 * High-level business class. Depends on [Logger] (abstraction) only.
 *
 * @property logger where to write messages.
 */
class OrderService(private val logger: Logger) {
    /**
     * @param item what was ordered.
     * @param quantity how many.
     * @return confirmation text.
     */
    fun placeOrder(item: String, quantity: Int): String {
        logger.log("placing order: $quantity x $item")
        return "ordered $quantity x $item"
    }
}

/** All DIP demos of the SIMPLE module. */
object SimpleDipDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Hard-wired API vs injected interface",
            "ViewModel that builds RealWeatherApi() itself vs one that receives WeatherSource.",
            "Only the good ViewModel can be tested with FakeWeatherSource."
        ) {
            log {
                line("BAD  : " + BadWeatherViewModel().show("Pune") + "   <- always the real thing")
                line("GOOD (real): " + WeatherViewModel(ServerWeatherSource()).show("Pune"))
                line("GOOD (fake): " + WeatherViewModel(FakeWeatherSource()).show("Pune"))
            }
        },
        SolidDemo(
            "2. Swapping a Logger",
            "OrderService works with any Logger.",
            "The test logger lets you assert what was logged without printing."
        ) {
            log {
                val memory = MemoryLogger()
                line(OrderService(memory).placeOrder("book", 2))
                line("MemoryLogger captured: ${memory.messages}")
                line(OrderService(SilentLogger()).placeOrder("pen", 5) + "  (SilentLogger: nothing recorded)")
            }
        }
    )
}
