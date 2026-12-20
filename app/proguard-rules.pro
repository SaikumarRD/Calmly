# Keep Room generated classes and Glance widget receivers
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keepclassmembers class app.calmly.study.data.db.** { *; }
