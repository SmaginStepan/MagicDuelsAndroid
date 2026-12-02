import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// The leaderboard server (github.com/SmaginStepan/ScoreServer): its address, this game's id, API key
// and signing secret come from local.properties (not in git), e.g.
//   score.url=https://example.com/lb
//   score.game=arcaneduel
//   score.apiKey=...
//   score.secret=...
// Without them the game still builds; the leaderboard then says it isn't available.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun scoreProp(key: String): String = "\"" + (localProps.getProperty(key) ?: "").replace("\"", "\\\"") + "\""

// The PvP duel server (server/, PVP.md): its address comes from local.properties too, e.g.
//   pvp.url=https://scores.preferansmaster.com/pvp
// Without it the PvP duel button says online duels are coming soon.

// AdMob (the interstitial after "Skip (watch ad)" on the victory card): the app and ad unit IDs come from
// local.properties too, e.g.
//   ads.appId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
//   ads.interstitial=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
// Without them Google's official test IDs are used, which only ever show test ads.
val adsAppId = localProps.getProperty("ads.appId") ?: "ca-app-pub-3940256099942544~3347511713"
val adsInterstitial = localProps.getProperty("ads.interstitial") ?: "ca-app-pub-3940256099942544/1033173712"

android {
    namespace = "com.an0obis.magicduel"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.an0obis.magicduel"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "SCORE_URL", scoreProp("score.url"))
        buildConfigField("String", "SCORE_GAME", scoreProp("score.game"))
        buildConfigField("String", "SCORE_API_KEY", scoreProp("score.apiKey"))
        buildConfigField("String", "SCORE_SECRET", scoreProp("score.secret"))
        buildConfigField("String", "PVP_URL", scoreProp("pvp.url"))
        buildConfigField("String", "ADS_INTERSTITIAL", "\"$adsInterstitial\"")
        manifestPlaceholders["admobAppId"] = adsAppId
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.play.services.ads)
    // The PvP duel server's WebSocket.
    implementation(libs.okhttp)
    testImplementation(libs.junit)
}
