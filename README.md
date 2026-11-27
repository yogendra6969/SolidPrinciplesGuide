# SOLID Principles Guide (companion project)

Structure
- app                 : sample app. Tabs choose SIMPLE or ADVANCED module, chips choose S / O / L / I / D,
                        cards list the demos, Run prints the output.
- common              : tiny shared class `SolidDemo` + `log {}` helper.
- simple/{srp,ocp,lsp,isp,dip}   : beginner examples, 2 demos per principle (violation vs fix).
- advanced/{srp,ocp,lsp,isp,dip} : Android-style medium/complex examples, 2 demos per principle.

All principle modules are pure Kotlin (JVM). SOLID is a design topic, so no Android classes are needed.
Every class and function has KDoc comments explaining purpose and each parameter.

Open the folder in Android Studio (Koala or newer, JDK 17+) and run the `app` configuration.
Tip: also read each file top to bottom. Every demo shows BAD code first, then the FIX.
