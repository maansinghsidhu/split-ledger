# R8 keep rules for SplitLedger
-dontwarn kotlin.annotations.jvm.**
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
