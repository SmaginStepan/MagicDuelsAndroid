import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    application
}

group = "com.an0obis.magicduel"

val ktor = "3.6.2"

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    // The duel rules, shared with the app (pure Kotlin, no Android code).
    sourceSets["main"].kotlin.srcDir("../app/src/main/java/com/an0obis/magicduel/game")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

dependencies {
    implementation("io.ktor:ktor-server-core:$ktor")
    implementation("io.ktor:ktor-server-cio:$ktor")
    implementation("io.ktor:ktor-server-websockets:$ktor")
    // For TestBot, the test opponent.
    implementation("io.ktor:ktor-client-cio:$ktor")
    implementation("io.ktor:ktor-client-websockets:$ktor")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.xerial:sqlite-jdbc:3.54.1.0")
    implementation("ch.qos.logback:logback-classic:1.6.8")
    testImplementation(kotlin("test-junit"))
    testImplementation("io.ktor:ktor-server-test-host:$ktor")
}

application {
    mainClass.set("com.an0obis.magicduel.server.MainKt")
}

// bin/pvp-server-bot: the test opponent (TestBot.kt), installed next to the server.
val botScripts by tasks.registering(CreateStartScripts::class) {
    mainClass.set("com.an0obis.magicduel.server.TestBotKt")
    applicationName = "pvp-server-bot"
    outputDir = layout.buildDirectory.dir("botScripts").get().asFile
    classpath = files(tasks.jar) + configurations.runtimeClasspath.get()
}

distributions {
    main {
        contents {
            from(botScripts) { into("bin") }
        }
    }
}

// testdata/pvp: golden random numbers and duels for the iOS app's Swift duel engine (GoldenData.kt).
val goldenData by tasks.registering(JavaExec::class) {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.an0obis.magicduel.server.GoldenDataKt")
    args(rootDir.resolve("../testdata/pvp").canonicalPath)
}

// The app's duels of the day, a year of them (DailyMaker.kt), and the casts that win each: -Pweeks=2 makes a few to try,
// -Pkeep only searches the casts again and leaves the duels as they are.
val dailyDuels by tasks.registering(JavaExec::class) {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.an0obis.magicduel.server.DailyMakerKt")
    // It plays thousands of duels at once: leave the computer a few cores.
    systemProperty("java.util.concurrent.ForkJoinPool.common.parallelism", maxOf(1, Runtime.getRuntime().availableProcessors() - 3))
    args(
        rootDir.resolve("../app/src/main/assets/daily/duels.txt").canonicalPath,
        rootDir.resolve("../testdata/daily/wins.txt").canonicalPath,
        if (providers.gradleProperty("keep").isPresent) "keep" else providers.gradleProperty("weeks").getOrElse("52"),
    )
}
