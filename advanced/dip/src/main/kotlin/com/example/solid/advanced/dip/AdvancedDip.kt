package com.example.solid.advanced.dip

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * ADVANCED DIP: clean-architecture layers, a hand-written DI container (what Hilt/Koin automate),
 * and why a Service Locator hides dependencies.
 *
 * Direction of source-code dependencies (arrows point to the stable core):
 *     UI (ViewModel)  ->  Domain (UseCase + interfaces)  <-  Data (implementations)
 */

// =====================================================================================
// DOMAIN LAYER: owns the abstractions (the "what")
// =====================================================================================

/** A business object. @property id order id. @property title what was ordered. @property createdAt creation time. */
data class Order(val id: Int, val title: String, val createdAt: Long)

/** Abstraction of "somewhere orders come from". The DOMAIN defines it; the DATA layer implements it. */
interface OrderRepository {
    /** @return all known orders, newest first. */
    fun latestOrders(): List<Order>
}

/** Abstraction for time, so code never calls System.currentTimeMillis() directly (hard to test). */
interface Clock {
    /** @return current time in milliseconds. */
    fun now(): Long
}

/**
 * Business use case: "show orders from the last 24 hours".
 *
 * @property repository where orders come from (abstraction).
 * @property clock where "now" comes from (abstraction).
 */
class GetRecentOrdersUseCase(private val repository: OrderRepository, private val clock: Clock) {
    /** @return only orders created within the last 24 hours. */
    operator fun invoke(): List<Order> {
        val dayAgo = clock.now() - 24 * 60 * 60 * 1000
        return repository.latestOrders().filter { it.createdAt >= dayAgo }
    }
}

// =====================================================================================
// DATA LAYER: implementations (the "how")
// =====================================================================================

/** Production-like implementation: pretends to call a server. */
class RemoteOrderRepository : OrderRepository {
    override fun latestOrders(): List<Order> {
        val now = System.currentTimeMillis()
        return listOf(
            Order(1, "Laptop (remote, 1 hour ago)", now - 60 * 60 * 1000L),
            Order(2, "Mouse (remote, 3 days ago)", now - 3 * 24 * 60 * 60 * 1000L)
        )
    }
}

/**
 * Test implementation with data chosen by the test.
 *
 * @property orders the orders this fake returns.
 */
class FakeOrderRepository(private val orders: List<Order>) : OrderRepository {
    override fun latestOrders() = orders
}

/** Real clock for production. */
class SystemClock : Clock { override fun now() = System.currentTimeMillis() }

/**
 * Frozen clock for tests: time never changes.
 *
 * @property fixedNow the time it always reports.
 */
class FixedClock(private val fixedNow: Long) : Clock { override fun now() = fixedNow }

// =====================================================================================
// UI LAYER
// =====================================================================================

/**
 * ViewModel: asks the use case and prepares text. Knows NOTHING about servers or clocks.
 *
 * @property getRecentOrders the use case to call.
 */
class OrdersViewModel(private val getRecentOrders: GetRecentOrdersUseCase) {
    /** @return one display line per recent order. */
    fun screenLines(): List<String> = getRecentOrders().map { "#${it.id} ${it.title}" }
}

// =====================================================================================
// DI CONTAINER: the single place that decides which implementation is used
// =====================================================================================

/**
 * A hand-made "composition root". Hilt/Dagger/Koin automate exactly this job.
 *
 * @property useFakes true = build the test graph, false = build the production graph.
 */
class AppContainer(private val useFakes: Boolean) {
    private val clock: Clock = if (useFakes) FixedClock(1_000_060_000L) else SystemClock()
    private val repository: OrderRepository =
        if (useFakes) FakeOrderRepository(listOf(Order(9, "Fake order", 1_000_059_000L), Order(8, "Old fake", 5L)))
        else RemoteOrderRepository()

    /** @return a fully wired ViewModel. Callers never see which classes were chosen. */
    fun ordersViewModel() = OrdersViewModel(GetRecentOrdersUseCase(repository, clock))
}

// =====================================================================================
// DEMO 2 - Service Locator (hidden dependencies) vs constructor injection
// =====================================================================================

/** A global registry. BAD: any class can quietly reach into it. */
object ServiceLocator {
    private val services = mutableMapOf<String, Any>()

    /** @param name key. @param service object to register. */
    fun register(name: String, service: Any) { services[name] = service }

    /** @param name key. @return the registered object or throws if nothing is registered. */
    fun get(name: String): Any = services[name] ?: error("Nothing registered for '$name'")

    /** Removes everything (used by the demo to simulate a fresh process). */
    fun clear() = services.clear()
}

/**
 * BAD: its constructor looks empty, yet it secretly needs a Clock. You find out only at RUNTIME.
 */
class BadReportGenerator {
    /** @return report text; crashes if nobody registered a clock. */
    fun generate(): String = "Report at " + (ServiceLocator.get("clock") as Clock).now()
}

/**
 * GOOD: the constructor shouts what it needs. The compiler refuses to build it without a Clock.
 *
 * @property clock the required dependency.
 */
class ReportGenerator(private val clock: Clock) {
    /** @return report text. */
    fun generate(): String = "Report at " + clock.now()
}

/** All DIP demos of the ADVANCED module. */
object AdvancedDipDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Layers + DI container (prod graph vs test graph)",
            "Same ViewModel, different implementations chosen in ONE place.",
            "OrdersViewModel and the use case never change when you swap Remote for Fake."
        ) {
            log {
                line("PRODUCTION graph (RemoteOrderRepository + SystemClock):")
                AppContainer(useFakes = false).ordersViewModel().screenLines().forEach { line("  $it") }
                line("  (the 3-day-old order is filtered out by the use case)")
                line("TEST graph (FakeOrderRepository + FixedClock):")
                AppContainer(useFakes = true).ordersViewModel().screenLines().forEach { line("  $it") }
                line()
                line("Dependency direction: Data -> Domain <- UI. Domain owns OrderRepository/Clock (inverted).")
            }
        },
        SolidDemo(
            "2. Service Locator vs constructor injection",
            "Hidden dependency crashes at runtime; explicit dependency is checked at compile time.",
            "BadReportGenerator() compiles fine but throws. ReportGenerator() will not compile without a Clock."
        ) {
            log {
                ServiceLocator.clear()
                line("BAD : " + (try { BadReportGenerator().generate() } catch (e: IllegalStateException) { "CRASH: ${e.message}" }))
                ServiceLocator.register("clock", FixedClock(42))
                line("BAD (after someone registered a clock): " + BadReportGenerator().generate())
                line("GOOD: " + ReportGenerator(FixedClock(42)).generate())
            }
        }
    )
}
