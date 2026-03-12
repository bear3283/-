package com.musicon.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.musicon.data.local.entity.SetlistTagCrossRef
import com.musicon.data.local.entity.SongTagCrossRef
import com.musicon.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    // Tag CRUD
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity)

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTagById(id: String)

    // Song-Tag relationships
    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN song_tag_cross_ref stc ON t.id = stc.tagId
        WHERE stc.songId = :songId
        ORDER BY t.name ASC
    """)
    fun getTagsForSong(songId: String): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTagToSong(crossRef: SongTagCrossRef)

    @Delete
    suspend fun removeTagFromSong(crossRef: SongTagCrossRef)

    @Query("DELETE FROM song_tag_cross_ref WHERE songId = :songId")
    suspend fun removeAllTagsFromSong(songId: String)

    @Transaction
    suspend fun updateTagsForSong(songId: String, tagIds: List<String>) {
        removeAllTagsFromSong(songId)
        tagIds.forEach { tagId ->
            addTagToSong(SongTagCrossRef(songId, tagId))
        }
    }

    // Setlist-Tag relationships
    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN setlist_tag_cross_ref stc ON t.id = stc.tagId
        WHERE stc.setlistId = :setlistId
        ORDER BY t.name ASC
    """)
    fun getTagsForSetlist(setlistId: String): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTagToSetlist(crossRef: SetlistTagCrossRef)

    @Delete
    suspend fun removeTagFromSetlist(crossRef: SetlistTagCrossRef)

    @Query("DELETE FROM setlist_tag_cross_ref WHERE setlistId = :setlistId")
    suspend fun removeAllTagsFromSetlist(setlistId: String)

    @Transaction
    suspend fun updateTagsForSetlist(setlistId: String, tagIds: List<String>) {
        removeAllTagsFromSetlist(setlistId)
        tagIds.forEach { tagId ->
            addTagToSetlist(SetlistTagCrossRef(setlistId, tagId))
        }
    }

    // Query songs by tags
    @Query("""
        SELECT DISTINCT songId FROM song_tag_cross_ref
        WHERE tagId IN (:tagIds)
    """)
    fun getSongIdsWithAnyTag(tagIds: List<String>): Flow<List<String>>

    @Query("""
        SELECT songId FROM song_tag_cross_ref
        WHERE tagId IN (:tagIds)
        GROUP BY songId
        HAVING COUNT(DISTINCT tagId) = :tagCount
    """)
    fun getSongIdsWithAllTags(tagIds: List<String>, tagCount: Int): Flow<List<String>>

    // Query setlists by tags
    @Query("""
        SELECT DISTINCT setlistId FROM setlist_tag_cross_ref
        WHERE tagId IN (:tagIds)
    """)
    fun getSetlistIdsWithAnyTag(tagIds: List<String>): Flow<List<String>>

    @Query("""
        SELECT setlistId FROM setlist_tag_cross_ref
        WHERE tagId IN (:tagIds)
        GROUP BY setlistId
        HAVING COUNT(DISTINCT tagId) = :tagCount
    """)
    fun getSetlistIdsWithAllTags(tagIds: List<String>, tagCount: Int): Flow<List<String>>

    // Statistics queries
    @Query("SELECT COUNT(*) FROM tags")
    fun getTagCount(): Flow<Int>
}
