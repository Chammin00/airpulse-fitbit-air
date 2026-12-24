plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

// Keep Gradle build intermediates on local NTFS so Google Drive virtual FS never blocks D8 dexing
val localBuildRoot = File(
    System.getenv("LOCALAPPDATA") ?: System.getProperty("java.io.tmpdir"),
    "AirPulseGradleBuild"
)

subprojects {
    layout.buildDirectory.set(File(localBuildRoot, name))
}
