package com.example.solid.advanced.isp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * ADVANCED ISP: analytics SDK wrappers and Retrofit-style API interfaces.
 * Goal: each CLIENT depends only on the methods IT uses ("role interfaces").
 */

// =====================================================================================
// DEMO 1 - analytics
// =====================================================================================

/** BAD fat interface: every consumer must depend on all eight methods. */
interface BadAnalytics {
    fun logEvent(name: String)
    fun trackScreen(name: String)
    fun setUserId(id: String)
    fun setUserProperty(key: String, value: String)
    fun logRevenue(cents: Long)
    fun logCrash(message: String)
    fun flush()
    fun enableDebug(on: Boolean)
}

/**
 * Screen that only logs events but must be given the WHOLE fat interface.
 * In a unit test you must fake all eight methods just to test one.
 *
 * @property analytics the fat dependency.
 */
class BadLoginScreen(private val analytics: BadAnalytics) {
    /** Called when the user taps login. */
    fun onLoginClicked() = analytics.logEvent("login_clicked")
}

/** Role 1: record a named event. `fun interface` so a test can pass a lambda. */
fun interface EventLogger { /** @param name the event name. */ fun logEvent(name: String) }

/** Role 2: record screen views. */
fun interface ScreenTracker { /** @param name the screen name. */ fun trackScreen(name: String) }

/** Role 3: identify the user. */
interface UserIdentity {
    /** @param id user id. */ fun setUserId(id: String)
    /** @param key property name. @param value property value. */ fun setUserProperty(key: String, value: String)
}

/** Role 4: report errors. */
fun interface CrashLogger { /** @param message what went wrong. */ fun logCrash(message: String) }

/**
 * One real SDK wrapper can implement ALL roles. Consumers still see only the role they ask for.
 *
 * @property sink where recorded lines are stored (stands in for Firebase etc.).
 */
class FirebaseLikeAnalytics(private val sink: MutableList<String>) :
    EventLogger, ScreenTracker, UserIdentity, CrashLogger {
    override fun logEvent(name: String) { sink += "event:$name" }
    override fun trackScreen(name: String) { sink += "screen:$name" }
    override fun setUserId(id: String) { sink += "user:$id" }
    override fun setUserProperty(key: String, value: String) { sink += "prop:$key=$value" }
    override fun logCrash(message: String) { sink += "crash:$message" }
}

/**
 * Good login screen: depends on [EventLogger] only.
 *
 * @property events the one role it needs.
 */
class LoginScreen(private val events: EventLogger) {
    /** Called when the user taps login. */
    fun onLoginClicked() = events.logEvent("login_clicked")
}

// =====================================================================================
// DEMO 2 - API interfaces
// =====================================================================================

/** BAD: one giant API interface (imagine 30 methods). */
interface BadGodApi {
    fun login(user: String, pass: String): String
    fun logout(): Boolean
    fun getProfile(id: Int): String
    fun updateProfile(id: Int, name: String): Boolean
    fun getOrders(userId: Int): List<String>
    fun cancelOrder(orderId: Int): Boolean
}

/** Authentication calls only. */
interface AuthApi {
    /** @param user name. @param pass password. @return a token. */
    fun login(user: String, pass: String): String
    /** @return true when the session ended. */
    fun logout(): Boolean
}

/** Profile calls only. */
interface ProfileApi {
    /** @param id user id. @return profile text. */ fun getProfile(id: Int): String
    /** @param id user id. @param name new name. @return true if saved. */ fun updateProfile(id: Int, name: String): Boolean
}

/** Order calls only. */
interface OrdersApi {
    /** @param userId whose orders. @return order names. */ fun getOrders(userId: Int): List<String>
    /** @param orderId which order. @return true if cancelled. */ fun cancelOrder(orderId: Int): Boolean
}

/**
 * Needs ONLY [AuthApi]. In a test you fake 2 methods, not 6.
 *
 * @property api the narrow dependency.
 */
class LoginRepository(private val api: AuthApi) {
    /** @param user name. @param pass password. @return "Logged in with token ..." text. */
    fun signIn(user: String, pass: String): String = "Logged in with token " + api.login(user, pass)
}

/** All ISP demos of the ADVANCED module. */
object AdvancedIspDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Fat analytics vs role interfaces",
            "A login screen that only logs events.",
            "The test passes a ONE-LINE lambda instead of faking eight methods."
        ) {
            log {
                val sink = mutableListOf<String>()
                val sdk = FirebaseLikeAnalytics(sink)
                LoginScreen(sdk).onLoginClicked()
                sdk.trackScreen("Home"); sdk.setUserId("u1"); sdk.logCrash("oops")
                line("Real wrapper recorded: $sink")
                val captured = mutableListOf<String>()
                LoginScreen { name -> captured += name }.onLoginClicked()    // test double = a lambda
                line("Test double (lambda) captured: $captured")
                line()
                line("BAD version needs a fake implementing 8 methods: BadLoginScreen(analytics: BadAnalytics)")
            }
        },
        SolidDemo(
            "2. God API vs AuthApi / ProfileApi / OrdersApi",
            "Retrofit-style interfaces split by feature.",
            "LoginRepository's fake has 2 methods; with BadGodApi it would need 6."
        ) {
            log {
                val fakeAuth = object : AuthApi {
                    override fun login(user: String, pass: String) = "T-$user"
                    override fun logout() = true
                }
                line(LoginRepository(fakeAuth).signIn("asha", "pw"))
                line("Fake needed only: login(), logout().")
                line("Each feature module (auth, profile, orders) can now own its API file and change independently.")
            }
        }
    )
}
