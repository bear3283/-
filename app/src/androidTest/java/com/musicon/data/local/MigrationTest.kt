package com.musicon.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.musicon.data.local.MIGRATION_2_3
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Database migration tests
 *
 * Tests that migrations preserve data integrity and properly modify schema
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MusiconDatabase::class.java
    )

    @Test
    @Throws(IOException::class)
    fun migrate2To3_addsCompositeIndices() {
        // Create database at version 2
        val db: SupportSQLiteDatabase = helper.createDatabase(TEST_DB, 2).apply {
            // Insert test data to verify data preservation
            execSQL(
                """
                INSERT INTO songs (id, title, tempo, `key`, timeSignature, notes, createdAt, updatedAt)
                VALUES ('test-song-id', 'Test Song', 120, 'C', '4/4', NULL, 1234567890, 1234567890)
                """.trimIndent()
            )

            execSQL(
                """
                INSERT INTO song_sections (id, songId, typeCode, `order`, customLabel, customName)
                VALUES ('section-1', 'test-song-id', 'VERSE', 0, NULL, NULL)
                """.trimIndent()
            )

            execSQL(
                """
                INSERT INTO song_sections (id, songId, typeCode, `order`, customLabel, customName)
                VALUES ('section-2', 'test-song-id', 'CHORUS', 1, NULL, NULL)
                """.trimIndent()
            )

            close()
        }

        // Run migration from 2 to 3
        helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3).apply {
            // Verify data preservation
            query("SELECT * FROM songs WHERE id = 'test-song-id'").use { cursor ->
                assert(cursor.moveToFirst())
                val titleIndex = cursor.getColumnIndex("title")
                assert(cursor.getString(titleIndex) == "Test Song")
            }

            query("SELECT * FROM song_sections WHERE songId = 'test-song-id' ORDER BY `order`").use { cursor ->
                assert(cursor.count == 2)
                assert(cursor.moveToFirst())
                val typeIndex = cursor.getColumnIndex("typeCode")
                assert(cursor.getString(typeIndex) == "VERSE")
                assert(cursor.moveToNext())
                assert(cursor.getString(typeIndex) == "CHORUS")
            }

            // Verify composite indices exist
            query("SELECT * FROM sqlite_master WHERE type = 'index' AND name = 'index_song_sections_songId_order'").use { cursor ->
                assert(cursor.moveToFirst()) { "Composite index for song_sections not created" }
            }

            query("SELECT * FROM sqlite_master WHERE type = 'index' AND name = 'index_sheet_music_images_songId_order'").use { cursor ->
                assert(cursor.moveToFirst()) { "Composite index for sheet_music_images not created" }
            }

            query("SELECT * FROM sqlite_master WHERE type = 'index' AND name = 'index_setlist_items_setlistId_order'").use { cursor ->
                assert(cursor.moveToFirst()) { "Composite index for setlist_items not created" }
            }

            query("SELECT * FROM sqlite_master WHERE type = 'index' AND name = 'index_setlist_item_sections_setlistItemId_order'").use { cursor ->
                assert(cursor.moveToFirst()) { "Composite index for setlist_item_sections not created" }
            }

            close()
        }
    }

    @Test
    @Throws(IOException::class)
    fun migrateAll_preservesData() {
        // Create database at version 2 with comprehensive data
        val db: SupportSQLiteDatabase = helper.createDatabase(TEST_DB, 2).apply {
            // Insert song
            execSQL(
                """
                INSERT INTO songs (id, title, tempo, `key`, timeSignature, notes, createdAt, updatedAt)
                VALUES ('song-1', 'Migration Test Song', 140, 'G', '3/4', 'Test notes', 1234567890, 1234567890)
                """.trimIndent()
            )

            // Insert sections
            execSQL(
                """
                INSERT INTO song_sections (id, songId, typeCode, `order`, customLabel, customName)
                VALUES ('section-1', 'song-1', 'INTRO', 0, NULL, NULL)
                """.trimIndent()
            )

            // Insert setlist
            execSQL(
                """
                INSERT INTO setlists (id, name, description, createdAt, updatedAt)
                VALUES ('setlist-1', 'Test Setlist', 'Migration test', 1234567890, 1234567890)
                """.trimIndent()
            )

            close()
        }

        // Run all migrations
        helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3).apply {
            // Verify all data preserved
            query("SELECT COUNT(*) FROM songs").use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getInt(0) == 1)
            }

            query("SELECT COUNT(*) FROM song_sections").use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getInt(0) == 1)
            }

            query("SELECT COUNT(*) FROM setlists").use { cursor ->
                assert(cursor.moveToFirst())
                assert(cursor.getInt(0) == 1)
            }

            close()
        }
    }

    companion object {
        private const val TEST_DB = "migration-test"
    }
}
