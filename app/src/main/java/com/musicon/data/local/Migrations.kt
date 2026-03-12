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
 * Migration from version 1 to 2
 *
 * Changes:
 * - Added section_templates table for user-defined section templates
 * - Added template_section_items table for template section items
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Create section_templates table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `section_templates` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `order` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )

        // Create template_section_items table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `template_section_items` (
                `id` TEXT NOT NULL,
                `templateId` TEXT NOT NULL,
                `order` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `customLabel` TEXT,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`templateId`) REFERENCES `section_templates`(`id`)
                    ON DELETE CASCADE ON UPDATE NO ACTION
            )
            """.trimIndent()
        )

        // Create index for template_section_items foreign key
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_template_section_items_templateId` " +
            "ON `template_section_items` (`templateId`)"
        )
    }
}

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
    override fun migrate(db: SupportSQLiteDatabase) {
        // Add composite index for song_sections
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_song_sections_songId_order` " +
            "ON `song_sections` (`songId`, `order`)"
        )

        // Add composite index for sheet_music_images
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_sheet_music_images_songId_order` " +
            "ON `sheet_music_images` (`songId`, `order`)"
        )

        // Add composite index for setlist_items
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_setlist_items_setlistId_order` " +
            "ON `setlist_items` (`setlistId`, `order`)"
        )

        // Add composite index for setlist_item_sections
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_setlist_item_sections_setlistItemId_order` " +
            "ON `setlist_item_sections` (`setlistItemId`, `order`)"
        )
    }
}

/**
 * Migration from version 3 to 4
 *
 * Changes:
 * - Added youtubeLink column to songs table
 * - Added youtubeLink column to setlist_items table
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Add youtubeLink column to songs table
        db.execSQL("ALTER TABLE songs ADD COLUMN youtubeLink TEXT")

        // Add youtubeLink column to setlist_items table
        db.execSQL("ALTER TABLE setlist_items ADD COLUMN youtubeLink TEXT")
    }
}

/**
 * Migration from version 4 to 5
 *
 * Changes:
 * - Added tags table
 * - Added folders table
 * - Added song_tag_cross_ref table for song-tag relationships
 * - Added setlist_tag_cross_ref table for setlist-tag relationships
 * - Added folderId and isFavorite columns to songs table
 * - Added folderId and isFavorite columns to setlists table
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Create tags table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `tags` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `colorHex` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )

        // Create folders table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `folders` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `iconName` TEXT NOT NULL,
                `colorHex` TEXT NOT NULL,
                `parentId` TEXT,
                `sortOrder` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`parentId`) REFERENCES `folders`(`id`)
                    ON DELETE SET NULL ON UPDATE NO ACTION
            )
            """.trimIndent()
        )

        // Create index for folders parentId
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_folders_parentId` ON `folders` (`parentId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_folders_sortOrder` ON `folders` (`sortOrder`)"
        )

        // Create song_tag_cross_ref table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `song_tag_cross_ref` (
                `songId` TEXT NOT NULL,
                `tagId` TEXT NOT NULL,
                PRIMARY KEY(`songId`, `tagId`),
                FOREIGN KEY(`songId`) REFERENCES `songs`(`id`)
                    ON DELETE CASCADE ON UPDATE NO ACTION,
                FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`)
                    ON DELETE CASCADE ON UPDATE NO ACTION
            )
            """.trimIndent()
        )

        // Create indices for song_tag_cross_ref
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_song_tag_cross_ref_songId` ON `song_tag_cross_ref` (`songId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_song_tag_cross_ref_tagId` ON `song_tag_cross_ref` (`tagId`)"
        )

        // Create setlist_tag_cross_ref table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `setlist_tag_cross_ref` (
                `setlistId` TEXT NOT NULL,
                `tagId` TEXT NOT NULL,
                PRIMARY KEY(`setlistId`, `tagId`),
                FOREIGN KEY(`setlistId`) REFERENCES `setlists`(`id`)
                    ON DELETE CASCADE ON UPDATE NO ACTION,
                FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`)
                    ON DELETE CASCADE ON UPDATE NO ACTION
            )
            """.trimIndent()
        )

        // Create indices for setlist_tag_cross_ref
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_setlist_tag_cross_ref_setlistId` ON `setlist_tag_cross_ref` (`setlistId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_setlist_tag_cross_ref_tagId` ON `setlist_tag_cross_ref` (`tagId`)"
        )

        // Add folderId and isFavorite columns to songs table
        db.execSQL("ALTER TABLE songs ADD COLUMN folderId TEXT")
        db.execSQL("ALTER TABLE songs ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")

        // Add folderId and isFavorite columns to setlists table
        db.execSQL("ALTER TABLE setlists ADD COLUMN folderId TEXT")
        db.execSQL("ALTER TABLE setlists ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * All migrations in order
 * Add new migrations to this array as they are created
 */
val ALL_MIGRATIONS = arrayOf(
    MIGRATION_1_2,
    MIGRATION_2_3,
    MIGRATION_3_4,
    MIGRATION_4_5
)
