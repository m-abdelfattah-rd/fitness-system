// Kotlin 2.2.21: litertlm-android 0.16.1 carries Kotlin 2.3 metadata and
// needs a 2.2+ compiler (0.18.0 would need 2.3+); KSP follows the Kotlin version.
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.21" apply false
    id("com.google.devtools.ksp") version "2.2.21-2.0.4" apply false
}
