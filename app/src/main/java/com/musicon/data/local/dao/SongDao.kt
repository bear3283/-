package com.musicon.data.local.dao

import androidx.room.*
import com.musicon.data.local.entity.SheetMusicImageEntity
import com.musicon.data.local.entity.SongEntity
import com.musicon.data.local.entity.SongSectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY updatedAt DESC")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY updatedAt DESC")
    suspend fun getAllSongsOnce(): List<SongEntity>

    /**
     * 모든 곡의 섹션을 한 번에 읽는다.
     * 곡마다 따로 조회하면 목록 한 번 그릴 때 곡 수만큼 쿼리가 나간다.
     */
    @Query("SELECT * FROM song_sections ORDER BY songId, `order`")
    fun observeAllSections(): Flow<List<SongSectionEntity>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getSongById(id: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id = :id")
    fun observeSongById(id: String): Flow<SongEntity?>

    @Query("SELECT * FROM song_sections WHERE songId = :songId ORDER BY `order`")
    suspend fun getSectionsBySongId(songId: String): List<SongSectionEntity>

    @Query("SELECT * FROM song_sections WHERE songId = :songId ORDER BY `order`")
    fun observeSectionsBySongId(songId: String): Flow<List<SongSectionEntity>>

    @Query("SELECT * FROM sheet_music_images WHERE songId = :songId ORDER BY `order`")
    suspend fun getImagesBySongId(songId: String): List<SheetMusicImageEntity>

    @Query("SELECT * FROM sheet_music_images WHERE songId = :songId ORDER BY `order`")
    fun observeImagesBySongId(songId: String): Flow<List<SheetMusicImageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<SongSectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<SheetMusicImageEntity>)

    @Update
    suspend fun updateSong(song: SongEntity)

    @Delete
    suspend fun deleteSong(song: SongEntity)

    @Query("DELETE FROM song_sections WHERE songId = :songId")
    suspend fun deleteSectionsBySongId(songId: String)

    @Query("DELETE FROM sheet_music_images WHERE songId = :songId")
    suspend fun deleteImagesBySongId(songId: String)

    @Query("UPDATE songs SET isFavorite = NOT isFavorite WHERE id = :songId")
    suspend fun toggleFavorite(songId: String)

    @Query("UPDATE songs SET isFavorite = :isFavorite WHERE id = :songId")
    suspend fun setFavorite(songId: String, isFavorite: Boolean)

    @Transaction
    suspend fun insertSongWithRelations(
        song: SongEntity,
        sections: List<SongSectionEntity>,
        images: List<SheetMusicImageEntity>
    ) {
        insertSong(song)
        if (sections.isNotEmpty()) insertSections(sections)
        if (images.isNotEmpty()) insertImages(images)
    }

    @Transaction
    suspend fun updateSongWithRelations(
        song: SongEntity,
        sections: List<SongSectionEntity>,
        images: List<SheetMusicImageEntity>
    ) {
        updateSong(song)
        deleteSectionsBySongId(song.id)
        deleteImagesBySongId(song.id)
        if (sections.isNotEmpty()) insertSections(sections)
        if (images.isNotEmpty()) insertImages(images)
    }

    @Transaction
    suspend fun deleteSongWithRelations(song: SongEntity) {
        deleteSectionsBySongId(song.id)
        deleteImagesBySongId(song.id)
        deleteSong(song)
    }

    @Transaction
    suspend fun insertSongWithSections(
        song: SongEntity,
        sections: List<SongSectionEntity>,
        images: List<SheetMusicImageEntity>
    ) {
        insertSong(song)
        if (sections.isNotEmpty()) insertSections(sections)
        if (images.isNotEmpty()) insertImages(images)
    }

    // Statistics queries
    @Query("SELECT COUNT(*) FROM songs")
    fun getSongCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM song_sections")
    fun getSectionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sheet_music_images")
    fun getSheetMusicCount(): Flow<Int>
}
