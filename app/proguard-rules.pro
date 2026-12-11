# Overdramatic Phone ProGuard / R8 rules.
# The app is pure Kotlin + Compose and needs no custom keep rules.
# Keep line numbers so crash stack traces (and the phone's meltdown reports) stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
