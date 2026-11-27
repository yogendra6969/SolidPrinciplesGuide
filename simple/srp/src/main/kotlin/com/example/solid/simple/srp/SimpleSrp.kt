package com.example.solid.simple.srp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * S = SINGLE RESPONSIBILITY PRINCIPLE (SRP)
 * "A class should have ONE reason to change."
 * Think: one class = one job = one boss who can ask you to change it.
 */

/** A plain data holder. It only carries values, it has no behaviour (one job: hold data). */
data class User(val name: String, val email: String)

// =====================================================================================
// DEMO 1 - VIOLATION: one class that does validation + saving + message building
// =====================================================================================

/**
 * BAD EXAMPLE (violates SRP).
 *
 * This ONE class has THREE reasons to change:
 *  1. the validation rules change (e.g. email must end with .com),
 *  2. the storage changes (list -> database),
 *  3. the welcome text changes (marketing wants new wording).
 * Three different people could ask for edits, and every edit risks breaking the other two jobs.
 */
class BadUserManager {
    /** Storage job: where users are kept (in memory here, a database in a real app). */
    private val saved = mutableListOf<User>()

    /**
     * Registers a user. Does EVERYTHING in one function (that is the problem).
     *
     * @param name the user's display name. Must not be blank.
     * @param email the user's email. Must contain an "@".
     * @return a text result: either an error message or the welcome message.
     */
    fun register(name: String, email: String): String {
        if (name.isBlank()) return "ERROR: name is empty"          // job 1: validation
        if (!email.contains("@")) return "ERROR: email is invalid" // job 1: validation
        saved.add(User(name, email))                               // job 2: storage
        return "Welcome, $name! We sent a mail to $email"          // job 3: message building
    }
}

// =====================================================================================
// DEMO 1 - FIX: each class has exactly one job
// =====================================================================================

/** Job: decide if user input is acceptable. Changes ONLY when validation rules change. */
class UserValidator {
    /**
     * Checks the input.
     *
     * @param name the name typed by the user.
     * @param email the email typed by the user.
     * @return an error message, or null when everything is valid.
     */
    fun validate(name: String, email: String): String? = when {
        name.isBlank() -> "name is empty"
        !email.contains("@") -> "email is invalid"
        else -> null
    }
}

/** Job: keep users. Changes ONLY when the storage technology changes. */
class UserStore {
    private val users = mutableListOf<User>()

    /**
     * Saves one user.
     *
     * @param user the user to keep.
     */
    fun save(user: User) { users.add(user) }

    /** @return how many users are stored. */
    fun count(): Int = users.size
}

/** Job: write the welcome text. Changes ONLY when marketing changes the wording. */
class WelcomeMessageBuilder {
    /**
     * Builds the welcome text.
     *
     * @param user the person to greet.
     * @return the final message.
     */
    fun build(user: User): String = "Welcome, ${user.name}! We sent a mail to ${user.email}"
}

/**
 * Job: COORDINATE the other three (a "use case"). It contains no rules itself,
 * it only calls the specialists in the right order.
 *
 * @property validator checks the input.
 * @property store saves the user.
 * @property messages builds the welcome text.
 */
class RegisterUser(
    private val validator: UserValidator,
    private val store: UserStore,
    private val messages: WelcomeMessageBuilder
) {
    /**
     * Runs the registration steps.
     *
     * @param name typed name.
     * @param email typed email.
     * @return error text or the welcome message.
     */
    operator fun invoke(name: String, email: String): String {
        validator.validate(name, email)?.let { return "ERROR: $it" }
        val user = User(name, email)
        store.save(user)
        return messages.build(user)
    }
}

// =====================================================================================
// DEMO 2 - Android flavour: a "screen" that fetches, parses and formats vs split roles
// =====================================================================================

/**
 * BAD EXAMPLE: mimics an Activity/Fragment that downloads, parses AND formats data itself.
 * Typical symptom: a 1000-line Activity nobody dares to touch.
 */
class BadProfileScreen {
    /**
     * Pretends to load a profile and show it.
     *
     * @param userId which user to load.
     * @return the text that the screen would display.
     */
    fun onLoadClicked(userId: Int): String {
        val json = "{\"first\":\"Asha\",\"last\":\"Rao\",\"age\":30}"            // networking job
        val first = json.substringAfter("\"first\":\"").substringBefore("\"")   // parsing job
        val last = json.substringAfter("\"last\":\"").substringBefore("\"")
        val age = json.substringAfter("\"age\":").substringBefore("}").toInt()
        return "#$userId $first $last ($age years)"                              // formatting job
    }
}

/** Job: get raw data (network or database). Changes when the API or storage changes. */
class ProfileRepository {
    /**
     * @param userId which profile to fetch.
     * @return raw JSON text (faked here; a real app would call Retrofit).
     */
    fun fetchProfileJson(userId: Int): String = "{\"first\":\"Asha\",\"last\":\"Rao\",\"age\":30}"
}

/** The parsed profile as a clean object. */
data class Profile(val first: String, val last: String, val age: Int)

/** Job: turn raw JSON into a [Profile]. Changes when the JSON format changes. */
class ProfileParser {
    /**
     * @param json the raw text from the repository.
     * @return the parsed [Profile].
     */
    fun parse(json: String): Profile = Profile(
        first = json.substringAfter("\"first\":\"").substringBefore("\""),
        last = json.substringAfter("\"last\":\"").substringBefore("\""),
        age = json.substringAfter("\"age\":").substringBefore("}").toInt()
    )
}

/**
 * Job: hold what the screen shows (like a ViewModel). It coordinates, it does not parse or fetch.
 *
 * @property repository source of raw data.
 * @property parser converts raw data to objects.
 */
class ProfileViewModel(
    private val repository: ProfileRepository,
    private val parser: ProfileParser
) {
    /**
     * @param userId which user to show.
     * @return the text the screen displays.
     */
    fun load(userId: Int): String {
        val p = parser.parse(repository.fetchProfileJson(userId))
        return "#$userId ${p.first} ${p.last} (${p.age} years)"
    }
}

/** All SRP demos of the SIMPLE module, in the order the app shows them. */
object SimpleSrpDemos {
    /** @return the list of runnable lessons for the app. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. God class vs focused classes",
            "Registering a user: validation, storage and message in ONE class vs four small classes.",
            "Count the reasons to change: BadUserManager has 3, each new class has 1."
        ) {
            log {
                line("--- BAD: BadUserManager (3 jobs in one class) ---")
                val bad = BadUserManager()
                line(bad.register("", "a@b.com"))
                line(bad.register("Asha", "asha@mail.com"))
                line()
                line("--- GOOD: RegisterUser + Validator + Store + MessageBuilder ---")
                val store = UserStore()
                val good = RegisterUser(UserValidator(), store, WelcomeMessageBuilder())
                line(good("", "a@b.com"))
                line(good("Asha", "asha@mail.com"))
                line("Users stored: ${store.count()}")
                line()
                line("Same behaviour. But now a new email rule touches ONLY UserValidator.")
            }
        },
        SolidDemo(
            "2. Fat screen vs ViewModel + Repository + Parser",
            "A screen that fetches, parses and formats vs separate roles.",
            "In the good version you can test the parser without any screen or network."
        ) {
            log {
                line("BAD  : " + BadProfileScreen().onLoadClicked(7))
                line("GOOD : " + ProfileViewModel(ProfileRepository(), ProfileParser()).load(7))
                line()
                line("Roles: Repository = fetch, Parser = convert, ViewModel = coordinate/show.")
            }
        }
    )
}
