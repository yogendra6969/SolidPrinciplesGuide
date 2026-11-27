package com.example.solid.advanced.ocp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * ADVANCED OCP: a payment registry (plug-in style) and an OkHttp-like interceptor chain.
 * Real Android example of OCP: you add an Interceptor to OkHttp WITHOUT editing OkHttp.
 */

// =====================================================================================
// DEMO 1 - payment methods
// =====================================================================================

/** Result of paying. @property success true if money moved. @property message text for the UI. */
data class PaymentResult(val success: Boolean, val message: String)

/** BAD: a `when` on an enum. Every new method means editing this class (and every other `when` like it). */
enum class BadPaymentType { CARD, UPI }

/** BAD EXAMPLE service that must be edited for every new payment method. */
class BadPaymentService {
    /**
     * @param type the chosen method.
     * @param amountCents amount to pay.
     * @return the result text.
     */
    fun pay(type: BadPaymentType, amountCents: Long): String = when (type) {
        BadPaymentType.CARD -> "card paid $amountCents"
        BadPaymentType.UPI -> "upi paid $amountCents"
        // Adding WALLET = edit the enum + this when + every other when in the app.
    }
}

/** The extension point. A payment method is anything that has an id and can pay. */
interface PaymentMethod {
    /** Unique key used by the UI, e.g. "card". */
    val id: String

    /**
     * @param amountCents how much to charge.
     * @return outcome of the payment.
     */
    fun pay(amountCents: Long): PaymentResult
}

/** Card payment. */
class CardPayment : PaymentMethod {
    override val id = "card"
    override fun pay(amountCents: Long) = PaymentResult(true, "Card charged $amountCents")
}

/** UPI payment. */
class UpiPayment : PaymentMethod {
    override val id = "upi"
    override fun pay(amountCents: Long) = PaymentResult(true, "UPI collected $amountCents")
}

/** Added in a later release; the registry code is untouched. */
class WalletPayment(private val balanceCents: Long) : PaymentMethod {
    override val id = "wallet"
    override fun pay(amountCents: Long) =
        if (amountCents <= balanceCents) PaymentResult(true, "Wallet paid $amountCents")
        else PaymentResult(false, "Wallet balance too low")
}

/** CLOSED for modification: contains no payment-specific code, only a lookup. */
class PaymentRegistry {
    private val methods = linkedMapOf<String, PaymentMethod>()

    /**
     * Adds a method (this is how you EXTEND).
     *
     * @param method the new method to make available.
     */
    fun register(method: PaymentMethod) { methods[method.id] = method }

    /** @return ids of all registered methods (what a "choose payment" screen lists). */
    fun available(): List<String> = methods.keys.toList()

    /**
     * @param id which method to use.
     * @param amountCents amount to pay.
     * @return the payment result, or a failure result if the id is unknown.
     */
    fun pay(id: String, amountCents: Long): PaymentResult =
        methods[id]?.pay(amountCents) ?: PaymentResult(false, "Unknown payment method '$id'")
}

// =====================================================================================
// DEMO 2 - interceptor chain (how OkHttp is open for extension)
// =====================================================================================

/** A request. @property url address. @property headers extra header lines. */
data class Request(val url: String, val headers: Map<String, String> = emptyMap())

/** A response. @property code HTTP-like status code. @property body text body. */
data class Response(val code: Int, val body: String)

/** Lets an interceptor pass the request on to the next step. */
interface Chain {
    /** The request currently travelling. */
    val request: Request

    /**
     * @param request the (possibly modified) request to forward.
     * @return the response coming back from the rest of the chain.
     */
    fun proceed(request: Request): Response
}

/** The extension point: a step that can inspect/modify the request and the response. */
fun interface Interceptor {
    /**
     * @param chain access to the request and to the next step.
     * @return the response.
     */
    fun intercept(chain: Chain): Response
}

/** Adds an auth header. @property token the token to attach. */
class AuthInterceptor(private val token: String) : Interceptor {
    override fun intercept(chain: Chain): Response =
        chain.proceed(chain.request.copy(headers = chain.request.headers + ("Authorization" to "Bearer $token")))
}

/** Records what happens. @property sink where log lines are written. */
class LoggingInterceptor(private val sink: MutableList<String>) : Interceptor {
    override fun intercept(chain: Chain): Response {
        sink += "-> ${chain.request.url} headers=${chain.request.headers}"
        val response = chain.proceed(chain.request)
        sink += "<- ${response.code}"
        return response
    }
}

/** Retries when the server answers 503. @property maxRetries how many extra tries are allowed. */
class RetryInterceptor(private val maxRetries: Int) : Interceptor {
    override fun intercept(chain: Chain): Response {
        var response = chain.proceed(chain.request)
        var attempts = 0
        while (response.code == 503 && attempts < maxRetries) { attempts++; response = chain.proceed(chain.request) }
        return response
    }
}

/** Internal chain node: calls interceptor number [index], or the network when none are left. */
private class RealChain(
    private val interceptors: List<Interceptor>,
    private val index: Int,
    override val request: Request,
    private val network: (Request) -> Response
) : Chain {
    override fun proceed(request: Request): Response =
        if (index >= interceptors.size) network(request)
        else interceptors[index].intercept(RealChain(interceptors, index + 1, request, network))
}

/**
 * A tiny HTTP client. It is CLOSED for modification but OPEN for extension through [interceptors].
 *
 * @property interceptors the steps to run, in order.
 * @property network the "real" network call at the end (faked in the demo).
 */
class MiniHttpClient(private val interceptors: List<Interceptor>, private val network: (Request) -> Response) {
    /**
     * @param request what to send.
     * @return the final response.
     */
    fun call(request: Request): Response = RealChain(interceptors, 0, request, network).proceed(request)
}

/** All OCP demos of the ADVANCED module. */
object AdvancedOcpDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Payment registry (plug-in style)",
            "Add Wallet later by registering a class. No `when` to edit.",
            "PaymentRegistry has zero knowledge of card, UPI or wallet."
        ) {
            log {
                line("BAD : " + BadPaymentService().pay(BadPaymentType.CARD, 500))
                val registry = PaymentRegistry().apply { register(CardPayment()); register(UpiPayment()) }
                line("GOOD available: ${registry.available()}")
                line("GOOD card  : " + registry.pay("card", 500))
                line("-- a later release registers Wallet --")
                registry.register(WalletPayment(balanceCents = 300))
                line("GOOD available: ${registry.available()}")
                line("GOOD wallet 200: " + registry.pay("wallet", 200))
                line("GOOD wallet 900: " + registry.pay("wallet", 900))
                line("GOOD crypto: " + registry.pay("crypto", 1))
            }
        },
        SolidDemo(
            "2. Interceptor chain (OkHttp idea)",
            "Add auth, logging and retry to a client without editing the client.",
            "Order matters: Auth runs first so Logging sees the header; Retry wraps Logging so every attempt is logged."
        ) {
            log {
                val sink = mutableListOf<String>()
                var calls = 0
                val fakeNetwork: (Request) -> Response = { req ->
                    calls++
                    if (calls == 1) Response(503, "busy") else Response(200, "hello from ${req.url}")
                }
                val client = MiniHttpClient(
                    listOf(AuthInterceptor("abc123"), RetryInterceptor(2), LoggingInterceptor(sink)), fakeNetwork)
                val response = client.call(Request("https://api.example.com/profile"))
                sink.forEach { line(it) }
                line("Final response: $response (network was called $calls times because of retry)")
            }
        }
    )
}
