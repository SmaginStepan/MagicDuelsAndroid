// The extraanims asset pack: the animations a new player doesn't need yet (about 55 MB), in src/main/assets/anim/
// as <name>.webp: the casts, idle loops, defeats, revives and fatality clips of the paid avatars, the casts, idle
// loops and fatality clips of bots 4 to 10, the casts and idle loops of the duel of the day's opponents (day_*), and
// the globes, shots and wall breaks of the element packs. Taking
// them out of the app cut its download from about 82 to 35 MB (2026-12-26).
// Fast-follow, like enemyanims (the big one, bots 11 and up): Google Play downloads it on its own right after the
// app is installed. Until it's there the game draws still pictures, which stay in the app (PackArt.kt, Art.kt).
// Debug builds carry these files in the APK instead.
plugins {
    alias(libs.plugins.android.asset.pack)
}

assetPack {
    packName.set("extraanims")
    dynamicDelivery {
        deliveryType.set("fast-follow")
    }
}
