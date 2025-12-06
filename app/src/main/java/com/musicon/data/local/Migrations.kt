package com.musicon.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Database migrations for MusiconDatabase
 *
 * IMPORTANT: Never delete migrations that have been released to production.
 * Always add new migrations sequentially.
 */

/**
 * Migration from version 2 to 3
 *
 * Changes:
 * - Added composite indices for performance optimization
 *   - song_sections: (songId, order)
 *   - sheet_music_images: (songId, order)
 *   - setlist_items: (setlistId, order)
 *   - setlist_item_sections: (setlistItemId, order)
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Add composite index for song_sections
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_song_sections_songId_order` " +
            "ON `song_sections` (`songId`, `order`)"
        )

        // Add composite index for sheet_music_images
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_sheet_music_images_songId_order` " +
            "ON `sheet_music_images` (`songId`, `order`)"
        )

        // Add composite index for setlist_items
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_setlist_items_setlistId_order` " +
            "ON `setlist_items` (`setlistId`, `order`)"
        )

        // Add composite index for setlist_item_sections
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_setlist_item_sections_setlistItemId_order` " +
            "ON `setlist_item_sections` (`setlistItemId`, `order`)"
        )
    }
}

/**
 * All migrations in order
 * Add new migrations to this array as they are created
 */
val ALL_MIGRATIONS = arrayOf(
    MIGRATION_2_3
)
