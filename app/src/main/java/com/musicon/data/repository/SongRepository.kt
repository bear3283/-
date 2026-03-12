package com.musicon.data.repository

import com.musicon.data.local.dao.SongDao
import com.musicon.data.local.entity.SheetMusicImageEntity
import com.musicon.data.local.entity.SongEntity
import com.musicon.data.local.entity.SongSectionEntity
import com.musicon.domain.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SongRepository @Inject constructor(
    private val songDao: SongDao
) {
    fun getAllSongs(): Flow<List<Song>> {
        // ✅ Fixed: Remove duplicate flow combine
        return songDao.getAllSongs().map { songs ->
            songs.map { songEntity ->
                // Note: These are suspend functions called in map {}
                // Consider moving to separate flows for full reactivity
                val sections = songDao.getSectionsBySongId(songEntity.id)
                val images = songDao.getImagesBySongId(songEntity.id)
                songEntity.toDomain(
                    sections = sections,
                    images = images.map { it.imageData }
                )
            }
        }
    }

    suspend fun getSongById(id: UUID): Song? {
        val songEntity = songDao.getSongById(id.toString()) ?: return null
        val sections = songDao.getSectionsBySongId(songEntity.id)
        val images = songDao.getImagesBySongId(songEntity.id)
        return songEntity.toDomain(
            sections = sections,
            images = images.map { it.imageData }
        )
    }

    fun observeSongById(id: UUID): Flow<Song?> {
        return combine(
            songDao.observeSongById(id.toString()),
            songDao.observeSectionsBySongId(id.toString()),
            songDao.observeImagesBySongId(id.toString())
        ) { songEntity, sections, images ->
            songEntity?.toDomain(
                sections = sections,
                images = images.map { it.imageData }
            )
        }
    }

    suspend fun insertSong(song: Song) {
        val songEntity = SongEntity.fromDomain(song)
        val sectionEntities = song.sections.map { SongSectionEntity.fromDomain(it) }
        val imageEntities = song.sheetMusicImages.mapIndexed { index, data ->
            SheetMusicImageEntity(
                id = UUID.randomUUID().toString(),
                songId = song.id.toString(),
                imageData = data,
                order = index
            )
        }
        songDao.insertSongWithRelations(songEntity, sectionEntities, imageEntities)
    }

    suspend fun updateSong(song: Song) {
        val songEntity = SongEntity.fromDomain(song)
        val sectionEntities = song.sections.map { SongSectionEntity.fromDomain(it) }
        val imageEntities = song.sheetMusicImages.mapIndexed { index, data ->
            SheetMusicImageEntity(
                id = UUID.randomUUID().toString(),
                songId = song.id.toString(),
                imageData = data,
                order = index
            )
        }
        songDao.updateSongWithRelations(songEntity, sectionEntities, imageEntities)
    }

    suspend fun deleteSong(song: Song) {
        val songEntity = SongEntity.fromDomain(song)
        songDao.deleteSongWithRelations(songEntity)
    }

    suspend fun toggleFavorite(songId: UUID) {
        songDao.toggleFavorite(songId.toString())
    }

    suspend fun setFavorite(songId: UUID, isFavorite: Boolean) {
        songDao.setFavorite(songId.toString(), isFavorite)
    }
}
