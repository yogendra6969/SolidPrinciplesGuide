package com.example.solid.app

import com.example.solid.common.SolidDemo

/**
 * Describes one SOLID principle for the selector chips and the info banner.
 *
 * @property letter the S, O, L, I or D shown on the chip.
 * @property name full principle name.
 * @property rule the one-sentence rule.
 * @property trick a memory trick to recall it later.
 */
data class Principle(val letter: String, val name: String, val rule: String, val trick: String)

/** The five principles in S-O-L-I-D order. */
val principles = listOf(
    Principle("S", "Single Responsibility", "A class has ONE reason to change.", "One class = one job = one boss."),
    Principle("O", "Open/Closed", "Open for extension, closed for modification.", "Add new code, do not edit old code (power strip: plug in more)."),
    Principle("L", "Liskov Substitution", "A child must be usable wherever its parent is expected.", "If it quacks like a duck but needs batteries, wrong abstraction."),
    Principle("I", "Interface Segregation", "Do not force classes to implement methods they do not use.", "Small remote controls, not one giant remote."),
    Principle("D", "Dependency Inversion", "Depend on abstractions, not concrete details.", "Wall socket: devices depend on the socket shape, not on the power plant.")
)

/**
 * Finds the demos for one module level and one principle.
 *
 * @param advanced false = SIMPLE module, true = ADVANCED module.
 * @param index 0..4 for S, O, L, I, D.
 * @return the list of demos from the matching sub-module.
 */
fun demosFor(advanced: Boolean, index: Int): List<SolidDemo> = if (!advanced) when (index) {
    0 -> com.example.solid.simple.srp.SimpleSrpDemos.all()
    1 -> com.example.solid.simple.ocp.SimpleOcpDemos.all()
    2 -> com.example.solid.simple.lsp.SimpleLspDemos.all()
    3 -> com.example.solid.simple.isp.SimpleIspDemos.all()
    else -> com.example.solid.simple.dip.SimpleDipDemos.all()
} else when (index) {
    0 -> com.example.solid.advanced.srp.AdvancedSrpDemos.all()
    1 -> com.example.solid.advanced.ocp.AdvancedOcpDemos.all()
    2 -> com.example.solid.advanced.lsp.AdvancedLspDemos.all()
    3 -> com.example.solid.advanced.isp.AdvancedIspDemos.all()
    else -> com.example.solid.advanced.dip.AdvancedDipDemos.all()
}
