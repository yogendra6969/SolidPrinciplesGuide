package com.example.solid.simple.isp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * I = INTERFACE SEGREGATION PRINCIPLE (ISP)
 * "No class should be forced to implement methods it does not use."
 * Prefer MANY SMALL interfaces over ONE FAT interface.
 */

// =====================================================================================
// DEMO 1 - Worker / Robot
// =====================================================================================

/** BAD fat interface: assumes every worker also eats. */
interface BadWorker {
    /** Do the job. */ fun work(): String
    /** Eat lunch. */ fun eat(): String
}

/** A human implements both methods naturally. */
class BadHuman : BadWorker {
    override fun work() = "human works"
    override fun eat() = "human eats"
}

/** A robot is FORCED to implement eat() although it never eats -> awkward fake method. */
class BadRobot : BadWorker {
    override fun work() = "robot works"
    override fun eat(): String = throw UnsupportedOperationException("Robots do not eat")
}

/** FIX: small interfaces, one capability each. */
interface Workable { /** @return work text */ fun work(): String }

/** Capability: can eat. */
interface Eatable { /** @return eat text */ fun eat(): String }

/** Human = Workable + Eatable (implements what it truly does). */
class Human : Workable, Eatable { override fun work() = "human works"; override fun eat() = "human eats" }

/** Robot = Workable only. No fake methods. */
class Robot : Workable { override fun work() = "robot works" }

// =====================================================================================
// DEMO 2 - Android style callbacks
// =====================================================================================

/** BAD: one callback interface with five methods. */
interface BadAuthCallbacks {
    fun onLoginSuccess(user: String)
    fun onLoginFailed(reason: String)
    fun onLogout()
    fun onTokenExpired()
    fun onBiometricPrompt()
}

/**
 * A simple login button only cares about success, but must implement all five methods
 * (empty bodies = noise and a place for bugs).
 */
class BadLoginButton : BadAuthCallbacks {
    override fun onLoginSuccess(user: String) { println("button: hello $user") }
    override fun onLoginFailed(reason: String) {}      // useless
    override fun onLogout() {}                         // useless
    override fun onTokenExpired() {}                   // useless
    override fun onBiometricPrompt() {}                // useless
}

/** FIX: three tiny listeners. Implement only what you need. */
fun interface LoginSuccessListener { /** @param user who logged in. */ fun onLoginSuccess(user: String) }

/** Listener for failures. */
fun interface LoginFailureListener { /** @param reason why it failed. */ fun onLoginFailed(reason: String) }

/** Listener for session end. */
fun interface SessionListener { /** Called when the session ends. */ fun onSessionEnded() }

/**
 * Pretend login service. It accepts small listeners separately.
 *
 * @param onSuccess called on success.
 * @param onFailure called on failure.
 * @return nothing; results are delivered through the listeners.
 */
fun fakeLogin(user: String, password: String, onSuccess: LoginSuccessListener, onFailure: LoginFailureListener) {
    if (password == "secret") onSuccess.onLoginSuccess(user) else onFailure.onLoginFailed("wrong password")
}

/** All ISP demos of the SIMPLE module. */
object SimpleIspDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Fat Worker interface",
            "Robots forced to implement eat().",
            "Good version: Robot implements only Workable."
        ) {
            log {
                val badWorkers: List<BadWorker> = listOf(BadHuman(), BadRobot())
                badWorkers.forEach {
                    val eat = try { it.eat() } catch (e: UnsupportedOperationException) { "CRASH: ${e.message}" }
                    line("BAD  ${it::class.simpleName}: ${it.work()} / $eat")
                }
                line("GOOD Human: ${Human().work()} / ${Human().eat()}")
                line("GOOD Robot: ${Robot().work()} (no eat() exists)")
            }
        },
        SolidDemo(
            "2. Five-method callback vs small listeners",
            "Login button that needs only onLoginSuccess.",
            "Kotlin `fun interface` lets you pass a lambda for each small listener."
        ) {
            log {
                val messages = mutableListOf<String>()
                fakeLogin("asha", "secret",
                    onSuccess = { u -> messages += "success for $u" },
                    onFailure = { r -> messages += "failure: $r" })
                fakeLogin("asha", "oops",
                    onSuccess = { u -> messages += "success for $u" },
                    onFailure = { r -> messages += "failure: $r" })
                messages.forEach { line(it) }
                line()
                line("BadLoginButton had 4 empty methods. The small listeners have none.")
            }
        }
    )
}
