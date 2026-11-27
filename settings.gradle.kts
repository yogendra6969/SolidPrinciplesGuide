pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "SolidPrinciplesGuide"

// 1) sample app with the selector UI
include(":app")
// 2) shared model
include(":common")
// 3) SIMPLE module: one sub-module per SOLID principle
include(":simple:srp", ":simple:ocp", ":simple:lsp", ":simple:isp", ":simple:dip")
// 4) ADVANCED module (medium/complex, Android-style code): one sub-module per principle
include(":advanced:srp", ":advanced:ocp", ":advanced:lsp", ":advanced:isp", ":advanced:dip")
