# SQLCipher native JNI bindings and classes
-keep class net.zetetic.database.sqlcipher.** { *; }
-keep class net.zetetic.database.CursorWindow { *; }
-dontwarn net.zetetic.database.sqlcipher.**

# Keep Room database implementations & migrations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
