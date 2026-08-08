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
    /**
     * 목록용 곡 조회. **악보 이미지는 싣지 않는다.**
     *
     * 악보는 곡당 최대 2MB짜리 BLOB이라, 목록을 그릴 때마다 전부 읽으면
     * 곡이 수십 개만 돼도 수백 MB를 쓰고 CursorWindow 한계에 걸린다.
     * 악보가 필요한 화면은 [getSongById]/[observeSongById]로 한 곡씩 읽는다.
     *
     * 섹션은 곡별로 나눠 조회하지 않고 한 번에 읽어 곡 ID로 묶는다(쿼리 2번).
     */
    fun getAllSongs(): Flow<List<Song>> {
        return combine(
            songDao.getAllSongs(),
            songDao.observeAllSections()
        ) { songs, allSections ->
            val sectionsBySongId = allSections.groupBy { it.songId }
            songs.map { songEntity ->
                songEntity.toDomain(
                    sections = sectionsBySongId[songEntity.id].orEmpty(),
                    images = emptyList()
                )
            }
        }
    }

    /** 내보내기·백업처럼 악보 원본까지 필요한 경우에만 쓴다. */
    suspend fun getAllSongsWithImages(): List<Song> {
        return songDao.getAllSongsOnce().map { songEntity ->
            songEntity.toDomain(
                sections = songDao.getSectionsBySongId(songEntity.id),
                images = songDao.getImagesBySongId(songEntity.id).map { it.imageData }
            )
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
