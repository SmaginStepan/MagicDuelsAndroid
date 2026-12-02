// The PvP duel server (PVP.md): its own Gradle build, separate from the Android app. It compiles the
// app's duel rules (app/src/main/java/com/an0obis/magicduel/game) from where they are, so the rules
// exist once. Build from the repository root with the app's wrapper:
//   .\gradlew.bat -p server test installDist
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "pvp-server"
