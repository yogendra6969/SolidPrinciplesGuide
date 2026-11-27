// Pure Kotlin (JVM) module: SOLID is about design, so no Android classes are needed here.
plugins { id("org.jetbrains.kotlin.jvm") }

dependencies {
    // Shared SolidDemo model + log helper used by every demo.
    implementation(project(":common"))
}
