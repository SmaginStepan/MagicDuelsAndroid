// The enemyanims asset pack: the casts, idle loops and fatality clips of bots 11 and up (about 165 MB), in
// src/main/assets/anim/ as <name>.webp, named as their sheets were in the app's res/drawable-nodpi.
// Fast-follow: Google Play downloads it on its own right after the app is installed, and it doesn't count
// towards the app's listed size. Until it's there, those bots stand still in their still poses and their
// fatality endings are drawn in code (PackArt.kt). Debug builds carry these files in the APK instead.
plugins {
    alias(libs.plugins.android.asset.pack)
}

assetPack {
    packName.set("enemyanims")
    dynamicDelivery {
        deliveryType.set("fast-follow")
    }
}
