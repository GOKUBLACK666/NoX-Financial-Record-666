# Add project specific ProGuard rules here.
# Keep Room entities and DAOs if minification is enabled later
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
