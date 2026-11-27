package com.example.solid.advanced.lsp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * ADVANCED LSP: repository contracts and "strengthened preconditions".
 * A subtype may accept MORE and promise MORE, but never accept LESS or promise LESS.
 */

// =====================================================================================
// DEMO 1 - repositories
// =====================================================================================

/** BAD base type: promises reading AND writing. */
open class BadRepository {
    /** Internal storage. */
    protected val data = linkedMapOf<String, String>()

    /** @param id key. @return value or null. */
    open fun get(id: String): String? = data[id]

    /** @param id key. @param value value to keep. Promise: afterwards get(id) returns [value]. */
    open fun save(id: String, value: String) { data[id] = value }
}

/** BAD child 1: read-only remote copy. It cannot save, so it throws -> breaks the parent's promise. */
class BadReadOnlyRemoteRepository : BadRepository() {
    override fun save(id: String, value: String) = throw UnsupportedOperationException("read-only!")
}

/** BAD child 2: silently ignores saves after 2 items. The promise "get returns it" is broken quietly. */
class BadCappedRepository : BadRepository() {
    override fun save(id: String, value: String) { if (data.size < 2) data[id] = value }
}

/** GOOD: read-only contract. Anyone who only reads depends on THIS. */
interface ReadableRepository {
    /** @param id key. @return value or null. */
    fun get(id: String): String?
}

/** GOOD: writing contract adds save/delete on top of reading. */
interface WritableRepository : ReadableRepository {
    /** @param id key. @param value value to keep (afterwards [get] returns it). */
    fun save(id: String, value: String)

    /** @param id key to remove (afterwards [get] returns null). */
    fun delete(id: String)
}

/** Fully writable in-memory implementation. */
class InMemoryRepository : WritableRepository {
    private val data = linkedMapOf<String, String>()
    override fun get(id: String) = data[id]
    override fun save(id: String, value: String) { data[id] = value }
    override fun delete(id: String) { data.remove(id) }
}

/** Read-only remote copy. It honestly implements only [ReadableRepository]. @property snapshot data it serves. */
class RemoteReadOnlyRepository(private val snapshot: Map<String, String>) : ReadableRepository {
    override fun get(id: String) = snapshot[id]
}

/**
 * A "contract test": the SAME checks run against every implementation of the contract.
 * If any subtype fails, it violates LSP. Great to mention in interviews.
 *
 * @param repo the BAD-style repository under test.
 * @return a text verdict.
 */
fun runBadContract(repo: BadRepository): String = try {
    repo.save("a", "1"); repo.save("b", "2"); repo.save("c", "3")
    if (repo.get("c") == "3") "PASS" else "FAIL: saved 'c' but get('c') returned ${repo.get("c")}"
} catch (e: UnsupportedOperationException) { "FAIL: crashed with ${e.message}" }

/**
 * Contract test for the good writable contract.
 *
 * @param repo any [WritableRepository].
 * @return a text verdict.
 */
fun runWritableContract(repo: WritableRepository): String {
    repo.save("a", "1"); repo.save("b", "2"); repo.save("c", "3")
    if (repo.get("c") != "3") return "FAIL: save then get"
    repo.delete("c")
    return if (repo.get("c") == null) "PASS" else "FAIL: delete"
}

// =====================================================================================
// DEMO 2 - strengthened preconditions
// =====================================================================================

/** Storage whose promise is: any non-empty text can be stored. */
open class BadStorage {
    /** @param key key. @param value any non-empty text. @return true when stored. */
    open fun put(key: String, value: String): Boolean = value.isNotEmpty()
}

/** BAD child: secretly demands value length <= 5 and THROWS otherwise -> stricter than the parent promised. */
class BadShortStorage : BadStorage() {
    override fun put(key: String, value: String): Boolean {
        require(value.length <= 5) { "value too long" }
        return super.put(key, value)
    }
}

/**
 * GOOD: the limit is written INTO the contract, so every implementation behaves the same way
 * and callers can see it ([maxValueLength]) before calling.
 */
interface Storage {
    /** Largest accepted value length; callers may read this first. */
    val maxValueLength: Int

    /** @param key key. @param value text. @return false if empty or longer than [maxValueLength]; never throws for that. */
    fun put(key: String, value: String): Boolean
}

/** Unlimited-ish storage. */
class FileStorage : Storage {
    override val maxValueLength = 1000
    override fun put(key: String, value: String) = value.isNotEmpty() && value.length <= maxValueLength
}

/** Tiny storage (e.g. a secure element). The limit is honest and declared. */
class TinyStorage : Storage {
    override val maxValueLength = 5
    override fun put(key: String, value: String) = value.isNotEmpty() && value.length <= maxValueLength
}

/**
 * Client code written against the contract only.
 *
 * @param storage any [Storage].
 * @param value text to save.
 * @return a message describing what happened.
 */
fun saveSafely(storage: Storage, value: String): String =
    if (value.length > storage.maxValueLength) "skipped (limit ${storage.maxValueLength})"
    else if (storage.put("k", value)) "stored" else "rejected"

/** All LSP demos of the ADVANCED module. */
object AdvancedLspDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Repository contract tests",
            "Read-only and capped repositories pretending to be full repositories.",
            "The same contract test PASSES for good types and FAILS for bad subtypes."
        ) {
            log {
                line("BAD  BadRepository          : " + runBadContract(BadRepository()))
                line("BAD  BadReadOnlyRemote      : " + runBadContract(BadReadOnlyRemoteRepository()))
                line("BAD  BadCapped (silent drop): " + runBadContract(BadCappedRepository()))
                line()
                line("GOOD InMemoryRepository     : " + runWritableContract(InMemoryRepository()))
                val remote: ReadableRepository = RemoteReadOnlyRepository(mapOf("x" to "10"))
                line("GOOD RemoteReadOnly get('x'): " + remote.get("x") + "   (it is not even a WritableRepository)")
            }
        },
        SolidDemo(
            "2. Strengthened precondition",
            "Child throws for inputs the parent accepted.",
            "Good: the limit is declared in the contract (maxValueLength)."
        ) {
            log {
                val parent: BadStorage = BadStorage()
                val child: BadStorage = BadShortStorage()
                line("BAD parent put('hello world') = " + parent.put("k", "hello world"))
                line("BAD child  put('hello world') = " + (try { child.put("k", "hello world") } catch (e: IllegalArgumentException) { "CRASH: ${e.message}" }))
                line()
                listOf<Storage>(FileStorage(), TinyStorage()).forEach {
                    line("GOOD ${it::class.simpleName}: " + saveSafely(it, "hello world"))
                }
            }
        }
    )
}
