package com.freelauncher.app.data.db

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class ColorListConverter {
    @TypeConverter
    fun fromList(list: List<Long>): String = list.joinToString(",")

    @TypeConverter
    fun toList(data: String): List<Long> = if (data.isEmpty()) emptyList() else data.split(",").map { it.toLong() }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `custom_wallpapers` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`colors` TEXT NOT NULL, " +
                "`isDark` INTEGER NOT NULL DEFAULT 1, " +
                "`createdAt` INTEGER NOT NULL)"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Safe migration step for version 3
    }
}

@Database(
    entities = [
        NoteEntity::class,
        CalendarEventEntity::class,
        RssFeedEntity::class,
        RssArticleEntity::class,
        FocusSessionEntity::class,
        LauncherSettingEntity::class,
        CustomWallpaperEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(ColorListConverter::class)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun calendarDao(): CalendarDao
    abstract fun rssDao(): RssDao
    abstract fun focusDao(): FocusDao
    abstract fun settingDao(): SettingDao
    abstract fun customWallpaperDao(): CustomWallpaperDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        private fun seedDefaults(db: SupportSQLiteDatabase) {
            val defaultFeeds = listOf(
                "Android Authority" to "https://www.androidauthority.com/feed/",
                "Ars Technica" to "https://feeds.arstechnica.com/arstechnica/index",
                "Hacker News" to "https://news.ycombinator.com/rss",
                "The Verge" to "https://www.theverge.com/rss/index.xml",
                "9to5Google" to "https://9to5google.com/feed/"
            )
            defaultFeeds.forEach { (title, url) ->
                db.insert(
                    "rss_feeds",
                    SQLiteDatabase.CONFLICT_IGNORE,
                    ContentValues().apply {
                        put("title", title)
                        put("url", url)
                        put("isEnabled", 1)
                        put("category", "News")
                    }
                )
            }

            db.insert(
                "notes",
                SQLiteDatabase.CONFLICT_IGNORE,
                ContentValues().apply {
                    put("content", "Focus on what matters most today. Less screen time, more presence.")
                    put("createdAt", System.currentTimeMillis())
                    put("isPinned", 1)
                }
            )

            val defaults = listOf(
                "clock_style" to "large_digital",
                "time_card_v_align" to "center",
                "time_card_h_align" to "center",
                "time_card_scale" to "1.0",
                "font_family" to "monospace",
                "theme_style" to "oled_black",
                "wallpaper_id" to "paper_craft_sunset",
                "show_monograms" to "true"
            )
            defaults.forEach { (key, value) ->
                db.insert(
                    "launcher_settings",
                    SQLiteDatabase.CONFLICT_IGNORE,
                    ContentValues().apply {
                        put("key", key)
                        put("value", value)
                    }
                )
            }
        }

        fun getDatabase(context: Context): LauncherDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "free_launcher_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedDefaults(db)
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
