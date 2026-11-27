package com.example.solid.simple.ocp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * O = OPEN/CLOSED PRINCIPLE (OCP)
 * "Open for extension, closed for modification."
 * Add NEW behaviour by adding NEW code, not by editing code that already works.
 */

// =====================================================================================
// DEMO 1 - discounts
// =====================================================================================

/**
 * BAD EXAMPLE (violates OCP): every new discount type forces you to EDIT this function.
 * Each edit can break the old discounts and needs re-testing of everything.
 */
class BadPriceCalculator {
    /**
     * @param price the original price.
     * @param type the discount type as text: "NONE", "STUDENT" or "FESTIVAL".
     * @return the price after discount.
     */
    fun finalPrice(price: Double, type: String): Double = when (type) {
        "STUDENT" -> price * 0.90
        "FESTIVAL" -> price * 0.80
        // To add "BLACK_FRIDAY" you MUST modify this class. That is the violation.
        else -> price
    }
}

/** The extension point: any discount is just something that can change a price. */
interface DiscountRule {
    /**
     * @param price price before this discount.
     * @return price after this discount.
     */
    fun apply(price: Double): Double
}

/** 10% off for students. */
class StudentDiscount : DiscountRule { override fun apply(price: Double) = price * 0.90 }

/** 20% off during festivals. */
class FestivalDiscount : DiscountRule { override fun apply(price: Double) = price * 0.80 }

/** Brand-new rule added LATER. Notice: [PriceCalculator] was NOT edited to support it. */
class BlackFridayDiscount : DiscountRule { override fun apply(price: Double) = price * 0.50 }

/**
 * GOOD EXAMPLE: closed for modification (never edited again), open for extension (accepts any rule).
 */
class PriceCalculator {
    /**
     * @param price the original price.
     * @param rule which discount to use.
     * @return the discounted price.
     */
    fun finalPrice(price: Double, rule: DiscountRule): Double = rule.apply(price)
}

// =====================================================================================
// DEMO 2 - shapes (the classic textbook example)
// =====================================================================================

/** Anything that can compute its own area. */
interface Shape {
    /** @return the area of this shape. */
    fun area(): Double
}

/**
 * @property w width.
 * @property h height.
 */
class Rect(private val w: Double, private val h: Double) : Shape { override fun area() = w * h }

/** @property r radius. */
class Circle(private val r: Double) : Shape { override fun area() = Math.PI * r * r }

/** Added later without touching [AreaSummer]. @property b base. @property h height. */
class Triangle(private val b: Double, private val h: Double) : Shape { override fun area() = 0.5 * b * h }

/** Adds up areas. Written ONCE and never changed, even when new shapes appear. */
class AreaSummer {
    /**
     * @param shapes any mix of shapes.
     * @return the sum of all areas.
     */
    fun total(shapes: List<Shape>): Double = shapes.sumOf { it.area() }
}

/** All OCP demos of the SIMPLE module. */
object SimpleOcpDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Discounts: when-chain vs DiscountRule",
            "Adding Black Friday: edit old code (bad) vs add a new class (good).",
            "PriceCalculator never changes. Only a new class BlackFridayDiscount appears."
        ) {
            log {
                val bad = BadPriceCalculator()
                line("BAD  student  : ${bad.finalPrice(100.0, "STUDENT")}")
                line("BAD  BLACK_FRI: ${bad.finalPrice(100.0, "BLACK_FRIDAY")}  <- not supported until you EDIT the class")
                val good = PriceCalculator()
                line("GOOD student  : ${good.finalPrice(100.0, StudentDiscount())}")
                line("GOOD festival : ${good.finalPrice(100.0, FestivalDiscount())}")
                line("GOOD black fri: ${good.finalPrice(100.0, BlackFridayDiscount())}  <- added without editing PriceCalculator")
            }
        },
        SolidDemo(
            "2. Shapes: new shape, zero edits",
            "Total area of mixed shapes. Add Triangle later.",
            "AreaSummer has no if/when on shape type."
        ) {
            log {
                val summer = AreaSummer()
                val shapes = listOf(Rect(2.0, 3.0), Circle(1.0), Triangle(4.0, 5.0))
                shapes.forEach { line("${it::class.simpleName} area = ${"%.2f".format(it.area())}") }
                line("Total = ${"%.2f".format(summer.total(shapes))}")
            }
        }
    )
}
