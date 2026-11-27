package com.example.solid.simple.lsp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * L = LISKOV SUBSTITUTION PRINCIPLE (LSP)
 * "Anywhere you use a parent type, you must be able to use any child type
 *  WITHOUT surprises (no crashes, no broken promises)."
 */

// =====================================================================================
// DEMO 1 - Rectangle / Square (the famous violation)
// =====================================================================================

/**
 * A rectangle whose width and height can be set independently.
 * Promise (contract): setting width does NOT change height.
 */
open class MutableRectangle {
    /** Width of the rectangle. `open` so a child may override it. */
    open var width: Int = 0
    /** Height of the rectangle. */
    open var height: Int = 0
    /** @return width * height. */
    fun area(): Int = width * height
}

/**
 * BAD EXAMPLE (violates LSP): a Square "is a" rectangle in maths, but it BREAKS the parent's promise
 * because changing width also changes height.
 */
class BadSquare : MutableRectangle() {
    /** One shared side: width and height are glued together (this is what breaks the promise). */
    private var side: Int = 0

    override var width: Int
        get() = side
        set(value) { side = value }

    override var height: Int
        get() = side
        set(value) { side = value }
}

/**
 * Code written against the PARENT type. It trusts the parent's promise.
 *
 * @param rect any [MutableRectangle] (or child).
 * @return the area after width=5 and height=4, which a rectangle promises to be 20.
 */
fun resizeAndMeasure(rect: MutableRectangle): Int {
    rect.width = 5
    rect.height = 4
    return rect.area()
}

/** FIX: do not force "is-a". Share only the promise both really keep: "has an area". */
interface Shape { /** @return the area. */ fun area(): Int }

/**
 * Immutable rectangle. @property width side one. @property height side two.
 */
data class Rectangle(val width: Int, val height: Int) : Shape { override fun area() = width * height }

/** Immutable square. @property side the length of all sides. */
data class Square(val side: Int) : Shape { override fun area() = side * side }

// =====================================================================================
// DEMO 2 - Birds that cannot fly
// =====================================================================================

/** BAD base type: promises EVERY bird can fly. */
open class BadBird {
    /** @return a text describing the flight. */
    open fun fly(): String = "flap flap, flying"
}

/** BAD child: penguins cannot fly, so the only option is to crash -> breaks the promise. */
class BadPenguin : BadBird() {
    override fun fly(): String = throw UnsupportedOperationException("Penguins can't fly!")
}

/** FIX: the base type promises only what ALL birds can do. */
open class Bird(val name: String) {
    /** @return what every bird can do. */
    open fun eat(): String = "$name eats"
}

/** Capability interface: only birds that really fly implement it. */
interface Flyer { /** @return flight description. */ fun fly(): String }

/** A flying bird. @param name its name. */
class Sparrow(name: String) : Bird(name), Flyer { override fun fly() = "$name flies"; }

/** A non-flying bird. It does not promise [Flyer], so nobody can ask it to fly. */
class Penguin(name: String) : Bird(name) { /** @return swim text */ fun swim() = "$name swims" }

/** All LSP demos of the SIMPLE module. */
object SimpleLspDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Square is-a Rectangle? (violation)",
            "Parent promise: width and height are independent. Child breaks it.",
            "resizeAndMeasure should return 20. With BadSquare it returns 16."
        ) {
            log {
                line("Rectangle -> ${resizeAndMeasure(MutableRectangle())}   (expected 20)")
                line("BadSquare -> ${resizeAndMeasure(BadSquare())}   (expected 20, got surprise!)")
                line()
                line("FIX: immutable types sharing only the 'area' promise:")
                val shapes: List<Shape> = listOf(Rectangle(5, 4), Square(4))
                shapes.forEach { line("  ${it::class.simpleName} area=${it.area()}") }
            }
        },
        SolidDemo(
            "2. Penguin cannot fly",
            "A child that throws where the parent promised success.",
            "Good version: fly() lives in a Flyer interface; penguins simply are not Flyers."
        ) {
            log {
                val birds: List<BadBird> = listOf(BadBird(), BadPenguin())
                birds.forEach {
                    val result = try { it.fly() } catch (e: UnsupportedOperationException) { "CRASH: ${e.message}" }
                    line("BAD  ${it::class.simpleName}: $result")
                }
                line()
                val flyers: List<Flyer> = listOf(Sparrow("Sparrow"))   // Penguin cannot even be put here
                flyers.forEach { line("GOOD ${it.fly()}") }
                line("GOOD ${Penguin("Penguin").swim()}  (no fly() to call by mistake)")
            }
        }
    )
}
