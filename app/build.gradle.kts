import groovy.json.JsonSlurper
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
// Without them Google's official test IDs are used, which only ever show test ads. Debug builds always
// use the test ad unit (live ads on your own phone risk the AdMob account), but the real app ID, so the
// consent form is the one set up in the AdMob console.
// ads.consentTestEea=true makes debug builds act as if in the EEA, to see the consent form (Ads.kt).
val adsAppId = localProps.getProperty("ads.appId") ?: "ca-app-pub-3940256099942544~3347511713"
val adsTestInterstitial = "ca-app-pub-3940256099942544/1033173712"
val adsInterstitial = localProps.getProperty("ads.interstitial") ?: adsTestInterstitial
val adsConsentTestEea = localProps.getProperty("ads.consentTestEea") == "true"

// Firebase Analytics (Analytics.kt): its settings come from app/google-services.json, downloaded from the
// Firebase console (Project settings, Your apps) and not in git. They become the string resources Firebase
// reads; the google-services plugin would do the same, but it fails without the file and for builds with
// another application id (packTest). Without the file the game builds and sends nothing. Debug builds
// send nothing either, so tests don't mix with players, unless local.properties has analytics.debug=true.
val firebaseStrings: Map<String, String> = file("google-services.json").takeIf { it.exists() }?.let { f ->
    val json = JsonSlurper().parse(f) as Map<*, *>
    val project = json["project_info"] as Map<*, *>
    val client = (json["client"] as List<*>).map { it as Map<*, *> }.first { c ->
        val info = c["client_info"] as Map<*, *>
        (info["android_client_info"] as Map<*, *>)["package_name"] == "com.an0obis.magicduel"
    }
    mapOf(
        "google_app_id" to (client["client_info"] as Map<*, *>)["mobilesdk_app_id"],
        "google_api_key" to ((client["api_key"] as List<*>).first() as Map<*, *>)["current_key"],
        "gcm_defaultSenderId" to project["project_number"],
        "project_id" to project["project_id"],
    ).mapValues { it.value as String }
} ?: emptyMap()
val analyticsInDebug = localProps.getProperty("analytics.debug") == "true"

// Release signing with the Play upload key: keystore.properties in the project root (not in git), e.g.
//   storeFile=C:/Users/you/keys/arcane-duel-upload.jks
//   storePassword=...
//   keyAlias=upload
//   keyPassword=...
// Without it the release build is unsigned (fine for checks, but Play Console won't accept it).
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.an0obis.magicduel"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.an0obis.magicduel"
        minSdk = 26
        targetSdk = 36
        versionCode = 13
        versionName = "0.2.10"

        buildConfigField("String", "SCORE_URL", scoreProp("score.url"))
        buildConfigField("String", "SCORE_GAME", scoreProp("score.game"))
        buildConfigField("String", "SCORE_API_KEY", scoreProp("score.apiKey"))
        buildConfigField("String", "SCORE_SECRET", scoreProp("score.secret"))
        buildConfigField("String", "PVP_URL", scoreProp("pvp.url"))
        buildConfigField("String", "ADS_INTERSTITIAL", "\"$adsInterstitial\"")
        buildConfigField("boolean", "ADS_CONSENT_TEST_EEA", "$adsConsentTestEea")
        buildConfigField("boolean", "TRY_OUT", "${project.hasProperty("tryOut")}")
        manifestPlaceholders["admobAppId"] = adsAppId
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    // Options switches the game's language itself, so every phone needs every language's texts. By
    // default Play installs only the languages the phone is set to, and Русский or Español then fell
    // back to English (PrimeTestLab report M-01).
    bundle {
        language {
            enableSplit = false
        }
    }

    // The animations a new player doesn't need yet ship in two asset packs, which Play downloads right after
    // install, so the app's own download stays small (PackArt.kt): enemyanims (bots 11 and up) and extraanims
    // (the paid avatars, bots 4 to 10, the element packs); see their build.gradle.kts files. Debug builds
    // carry the packs' files in the APK itself, so a build installed
    // with adb has every animation. -PpackTest leaves them out, to test the packs' download with a debug
    // bundle and bundletool --local-testing (enemyanims/build.gradle.kts); that build is
    // com.an0obis.magicduel.packtest, so it installs next to any other build of the game.
    assetPacks += listOf(":extraanims", ":enemyanims")
    if (project.hasProperty("packTest")) {
        buildTypes.getByName("debug").applicationIdSuffix = ".packtest"
    } else {
        sourceSets {
            getByName("debug") {
                assets.directories.add("../enemyanims/src/main/assets")
                assets.directories.add("../extraanims/src/main/assets")
            }
        }
    }

    // -PtryOut: a debug build to try something new on a phone, "Arcane TEST" (com.an0obis.magicduel.tryout), next to the
    // real game: its leaderboards are test ones, the duel of the day's card has arrows to the other days, and
    // the reminder also comes a minute after leaving (BuildConfig.TRY_OUT).
    if (project.hasProperty("tryOut")) {
        buildTypes.getByName("debug").applicationIdSuffix = ".tryout"
        sourceSets.getByName("debug").res.directories.add("src/tryout/res")
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile") != null) {
            create("upload") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "ADS_INTERSTITIAL", "\"$adsTestInterstitial\"")
            if (analyticsInDebug) firebaseStrings.forEach { (name, value) -> resValue("string", name, value) }
        }
        release {
            firebaseStrings.forEach { (name, value) -> resValue("string", name, value) }
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("upload")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.play.services.ads)
    // Google's consent form for ads (the EEA, the UK and Switzerland), the version play-services-ads uses.
    implementation(libs.user.messaging.platform)
    // The PvP duel server's WebSocket.
    implementation(libs.okhttp)
    // Google Play Billing: the essence packs in the shop (Billing.kt).
    implementation(libs.billing)
    // Play Asset Delivery: fetching the asset packs and finding their files (PackArt.kt).
    implementation(libs.play.asset.delivery)
    // Firebase Analytics: how far new players get (Analytics.kt).
    implementation(libs.firebase.analytics)
    // Google Play In-App Review: the stars card after a win that matters (MainActivity, RatingPrompt.kt).
    implementation(libs.play.review)
    testImplementation(libs.junit)
}
