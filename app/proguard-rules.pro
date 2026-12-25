# Navigation 3's NavKeySerializer saves Class.getName() and restores via Class.forName().
# kotlinx.serialization's consumer rules keep Companion/INSTANCE and serializer() methods.
-keep,allowoptimization class com.hanhanawa.walnxdo.ui.navigation.** implements com.hanhanawa.walnxdo.ui.navigation.AppRoute

# Keep calls to the platform API intact: Wear OS supplies this class, cnwear supplies the fallback.
-keep class com.google.wear.input.WearHapticFeedbackConstants {
    public static int getScrollItemFocus();
    public static int getScrollTick();
    public static int getScrollLimit();
}
