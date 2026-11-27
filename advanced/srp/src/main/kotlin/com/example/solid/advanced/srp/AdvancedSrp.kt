package com.example.solid.advanced.srp

import com.example.solid.common.SolidDemo
import com.example.solid.common.log

/*
 * ADVANCED SRP: real Android shapes - a checkout screen and the data-model layers.
 * Rule of thumb: ask "who would ask me to change this class?". If the answer is two
 * different people (designer AND backend engineer), the class has two responsibilities.
 */

/**
 * One line in the shopping cart.
 *
 * @property name product name.
 * @property priceCents price of ONE unit in cents (money is stored as whole numbers, never Double).
 * @property qty how many units.
 */
data class CartItem(val name: String, val priceCents: Long, val qty: Int)

// =====================================================================================
// DEMO 1 - the "God ViewModel" for checkout
// =====================================================================================

/**
 * BAD EXAMPLE: validation, pricing, tax, coupons, payment and receipt text in ONE class.
 * Seven reasons to change; a tax law change can accidentally break the receipt.
 */
class BadCheckoutViewModel {
    /**
     * @param items the cart lines.
     * @param coupon optional coupon code ("SAVE10" = 10% off).
     * @param card the card number typed by the user (must be 16 digits).
     * @return the receipt text or an error.
     */
    fun placeOrder(items: List<CartItem>, coupon: String?, card: String): String {
        if (items.isEmpty()) return "ERROR: cart is empty"                           // validation
        if (card.length != 16) return "ERROR: card must have 16 digits"              // validation
        var total = items.sumOf { it.priceCents * it.qty }                           // pricing
        if (coupon == "SAVE10") total -= total / 10                                  // coupon rule
        total += total * 18 / 100                                                    // tax rule
        val masked = "**** **** **** " + card.takeLast(4)                            // payment detail
        return "PAID ${total / 100}.${"%02d".format(total % 100)} with $masked"      // receipt text
    }
}

/** Job: check cart and card input. Changes when validation rules change. */
class CheckoutValidator {
    /**
     * @param items cart lines.
     * @param card typed card number.
     * @return error text or null if all is fine.
     */
    fun validate(items: List<CartItem>, card: String): String? = when {
        items.isEmpty() -> "cart is empty"
        card.length != 16 -> "card must have 16 digits"
        else -> null
    }
}

/** Job: apply coupon rules. Changes when marketing invents a coupon. */
class CouponService {
    /**
     * @param subtotalCents price before coupon.
     * @param code the typed coupon (may be null).
     * @return the discount amount in cents (0 if the code is unknown).
     */
    fun discountFor(subtotalCents: Long, code: String?): Long = if (code == "SAVE10") subtotalCents / 10 else 0L
}

/**
 * Job: compute tax. Changes ONLY when tax law changes.
 *
 * @property percent tax percentage (18 means 18%).
 */
class TaxCalculator(private val percent: Int) {
    /**
     * @param amountCents taxable amount in cents.
     * @return tax in cents.
     */
    fun taxOn(amountCents: Long): Long = amountCents * percent / 100
}

/** Result of charging the card. @property masked safe-to-show card text. */
data class PaymentReceipt(val masked: String)

/** Job: talk to the payment provider (faked). Changes when the provider/API changes. */
class PaymentProcessor {
    /**
     * @param card full card number.
     * @param amountCents amount to charge.
     * @return a receipt that never contains the full card number.
     */
    fun charge(card: String, amountCents: Long): PaymentReceipt = PaymentReceipt("**** **** **** " + card.takeLast(4))
}

/** Job: format money and receipt text. Changes when the design/copy changes. */
class ReceiptFormatter {
    /**
     * @param totalCents final amount.
     * @param receipt payment result.
     * @return the text shown to the user.
     */
    fun format(totalCents: Long, receipt: PaymentReceipt): String =
        "PAID ${totalCents / 100}.${"%02d".format(totalCents % 100)} with ${receipt.masked}"
}

/**
 * Job: the business flow "place an order" (a UseCase). It only ORCHESTRATES the specialists.
 *
 * @property validator input rules.
 * @property coupons coupon rules.
 * @property tax tax rules.
 * @property payments payment provider wrapper.
 * @property formatter receipt text.
 */
class PlaceOrderUseCase(
    private val validator: CheckoutValidator,
    private val coupons: CouponService,
    private val tax: TaxCalculator,
    private val payments: PaymentProcessor,
    private val formatter: ReceiptFormatter
) {
    /**
     * @param items cart lines.
     * @param coupon optional coupon.
     * @param card typed card.
     * @return receipt text or an error text starting with "ERROR".
     */
    operator fun invoke(items: List<CartItem>, coupon: String?, card: String): String {
        validator.validate(items, card)?.let { return "ERROR: $it" }
        val subtotal = items.sumOf { it.priceCents * it.qty }
        val afterCoupon = subtotal - coupons.discountFor(subtotal, coupon)
        val total = afterCoupon + tax.taxOn(afterCoupon)
        return formatter.format(total, payments.charge(card, total))
    }
}

/**
 * Job: screen state only (what the UI shows). Calls the use case, stores the text.
 *
 * @property placeOrder the business flow to run.
 */
class CheckoutViewModel(private val placeOrder: PlaceOrderUseCase) {
    /** The text the UI currently displays. In a real app this is a StateFlow. */
    var uiText: String = "Ready"
        private set

    /**
     * Called when the user taps "Pay".
     *
     * @param items cart lines.
     * @param coupon optional coupon.
     * @param card typed card.
     */
    fun onPayClicked(items: List<CartItem>, coupon: String?, card: String) {
        uiText = placeOrder(items, coupon, card)
    }
}

// =====================================================================================
// DEMO 2 - data model layers: DTO -> Entity -> Domain -> UI
// =====================================================================================

/** Shape of the JSON from the server. @property firstName JSON first name. @property lastName JSON last name. */
data class UserDto(val firstName: String, val lastName: String, val joinedEpochDay: Long)

/** Shape of the database row. @property id row id. @property fullName stored name. @property joinedDay stored day. */
data class UserEntity(val id: Long, val fullName: String, val joinedDay: Long)

/** Shape the business code uses. @property id identity. @property name full name. @property joinedDay day number. */
data class User(val id: Long, val name: String, val joinedDay: Long)

/** Shape the screen shows. @property title display title. @property initials avatar text. */
data class UserUi(val title: String, val initials: String)

/** Job: convert server JSON model to a database row. Changes when the API OR the table changes. */
class UserDtoToEntityMapper {
    /**
     * @param dto the server model.
     * @param id the local row id to use.
     * @return the database row.
     */
    fun map(dto: UserDto, id: Long) = UserEntity(id, "${dto.firstName} ${dto.lastName}", dto.joinedEpochDay)
}

/** Job: convert database row to domain object. */
class UserEntityToDomainMapper {
    /** @param e the database row. @return the domain user. */
    fun map(e: UserEntity) = User(e.id, e.fullName, e.joinedDay)
}

/** Job: convert domain object to what the screen needs. Changes when the DESIGN changes. */
class UserDomainToUiMapper {
    /** @param u domain user. @return UI model with title and initials. */
    fun map(u: User) = UserUi(
        title = u.name.uppercase(),
        initials = u.name.split(" ").mapNotNull { it.firstOrNull() }.joinToString("")
    )
}

/** All SRP demos of the ADVANCED module. */
object AdvancedSrpDemos {
    /** @return runnable lessons. */
    fun all(): List<SolidDemo> = listOf(
        SolidDemo(
            "1. Checkout: God ViewModel vs 6 specialists",
            "Same behaviour, split by reason-to-change.",
            "Change the tax percent: only TaxCalculator is touched."
        ) {
            log {
                val items = listOf(CartItem("Book", 25000, 2), CartItem("Pen", 5000, 1))
                line("BAD : " + BadCheckoutViewModel().placeOrder(items, "SAVE10", "1234567812345678"))
                val useCase = PlaceOrderUseCase(CheckoutValidator(), CouponService(), TaxCalculator(18),
                    PaymentProcessor(), ReceiptFormatter())
                val vm = CheckoutViewModel(useCase)
                vm.onPayClicked(items, "SAVE10", "1234567812345678")
                line("GOOD: " + vm.uiText)
                vm.onPayClicked(emptyList(), null, "1234567812345678")
                line("GOOD (empty cart): " + vm.uiText)
                val vm2 = CheckoutViewModel(PlaceOrderUseCase(CheckoutValidator(), CouponService(), TaxCalculator(5),
                    PaymentProcessor(), ReceiptFormatter()))
                vm2.onPayClicked(items, "SAVE10", "1234567812345678")
                line("GOOD with 5% tax (only TaxCalculator(5) changed): " + vm2.uiText)
            }
        },
        SolidDemo(
            "2. Model layers: DTO, Entity, Domain, UI",
            "Each model has ONE consumer and ONE reason to change.",
            "If the API renames a field, only the DTO mapper changes - not the UI."
        ) {
            log {
                val dto = UserDto("Asha", "Rao", 20000)
                val entity = UserDtoToEntityMapper().map(dto, 1)
                val domain = UserEntityToDomainMapper().map(entity)
                val ui = UserDomainToUiMapper().map(domain)
                line("DTO    : $dto   (server shape)")
                line("Entity : $entity   (database shape)")
                line("Domain : $domain   (business shape)")
                line("UI     : $ui   (screen shape)")
                line()
                line("Who changes what: backend -> DTO mapper, DB migration -> Entity mapper, designer -> UI mapper.")
            }
        }
    )
}
