plugins {
    id("com.android.application") version "9.1.1" apply false
    // Kadb 2.1.3 is published with Kotlin metadata 2.4.0. KGP 2.2 cannot read it.
    id("org.jetbrains.kotlin.android") version "2.4.20" apply false
}
