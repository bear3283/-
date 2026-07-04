package com.musicon.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.musicon.data.local.MusiconDatabase
import com.musicon.data.local.ALL_MIGRATIONS
import com.musicon.data.local.dao.CustomSectionTypeDao
import com.musicon.data.local.dao.FolderDao
import com.musicon.data.local.dao.SectionTemplateDao
import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.dao.SongDao
import com.musicon.data.local.dao.TagDao
import com.musicon.data.local.entity.*
import com.musicon.domain.model.SectionType
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MusiconDatabase {
        return Room.databaseBuilder(
            context,
            MusiconDatabase::class.java,
            "musicon_database"
        )
            .addMigrations(*ALL_MIGRATIONS)
            // 데이터 보존을 위해 마이그레이션 사용
            // 개발 중 데이터베이스 초기화가 필요한 경우에만
            // 아래 주석을 해제하세요: .fallbackToDestructiveMigration()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                    scope.launch {
                        try {
                            populateDummyData(context)
                        } catch (e: Exception) {
                            // Database population error - silent in production
                        }
                    }
                }
            })
            .build()
    }

    @Provides
    fun provideSongDao(database: MusiconDatabase): SongDao {
        return database.songDao()
    }

    @Provides
    fun provideSetlistDao(database: MusiconDatabase): SetlistDao {
        return database.setlistDao()
    }

    @Provides
    fun provideCustomSectionTypeDao(database: MusiconDatabase): CustomSectionTypeDao {
        return database.customSectionTypeDao()
    }

    @Provides
    fun provideSectionTemplateDao(database: MusiconDatabase): SectionTemplateDao {
        return database.sectionTemplateDao()
    }

    @Provides
    fun provideTagDao(database: MusiconDatabase): TagDao {
        return database.tagDao()
    }

    @Provides
    fun provideFolderDao(database: MusiconDatabase): FolderDao {
        return database.folderDao()
    }

    private suspend fun populateDummyData(context: Context) {
        val database = Room.databaseBuilder(
            context,
            MusiconDatabase::class.java,
            "musicon_database"
        ).build()

        val songDao = database.songDao()
        val setlistDao = database.setlistDao()

        val now = Date()
        val nowMillis = now.time

        // Create dummy songs
        val song1Id = UUID.randomUUID().toString()
        val song1 = SongEntity(
            id = song1Id,
            title = "Amazing Grace",
            tempo = 80,
            key = "C",
            timeSignature = "4/4",
            notes = "Classic hymn, gentle tempo",
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val song1Sections = listOf(
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song1Id,
                typeCode = SectionType.VERSE.code,
                order = 0,
                customLabel = "1",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song1Id,
                typeCode = SectionType.VERSE.code,
                order = 1,
                customLabel = "2",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song1Id,
                typeCode = SectionType.CHORUS.code,
                order = 2,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song1Id,
                typeCode = SectionType.VERSE.code,
                order = 3,
                customLabel = "3",
                customName = null
            )
        )

        val song2Id = UUID.randomUUID().toString()
        val song2 = SongEntity(
            id = song2Id,
            title = "Hallelujah",
            tempo = 70,
            key = "G",
            timeSignature = "6/8",
            notes = "Leonard Cohen version, emotional dynamics",
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val song2Sections = listOf(
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.INTRO.code,
                order = 0,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.VERSE.code,
                order = 1,
                customLabel = "1",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.CHORUS.code,
                order = 2,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.VERSE.code,
                order = 3,
                customLabel = "2",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.CHORUS.code,
                order = 4,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.BRIDGE.code,
                order = 5,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song2Id,
                typeCode = SectionType.CHORUS.code,
                order = 6,
                customLabel = null,
                customName = null
            )
        )

        val song3Id = UUID.randomUUID().toString()
        val song3 = SongEntity(
            id = song3Id,
            title = "Bohemian Rhapsody",
            tempo = 145,
            key = "Bb",
            timeSignature = "4/4",
            notes = "Multiple sections, tempo changes throughout",
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val song3Sections = listOf(
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song3Id,
                typeCode = SectionType.INTRO.code,
                order = 0,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song3Id,
                typeCode = SectionType.VERSE.code,
                order = 1,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song3Id,
                typeCode = SectionType.INSTRUMENTAL.code,
                order = 2,
                customLabel = "Opera",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song3Id,
                typeCode = SectionType.INSTRUMENTAL.code,
                order = 3,
                customLabel = "Rock",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song3Id,
                typeCode = SectionType.OUTRO.code,
                order = 4,
                customLabel = null,
                customName = null
            )
        )

        val song4Id = UUID.randomUUID().toString()
        val song4 = SongEntity(
            id = song4Id,
            title = "Let It Be",
            tempo = 76,
            key = "C",
            timeSignature = "4/4",
            notes = "Beatles classic, simple chord progression",
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val song4Sections = listOf(
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song4Id,
                typeCode = SectionType.VERSE.code,
                order = 0,
                customLabel = "1",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song4Id,
                typeCode = SectionType.CHORUS.code,
                order = 1,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song4Id,
                typeCode = SectionType.VERSE.code,
                order = 2,
                customLabel = "2",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song4Id,
                typeCode = SectionType.CHORUS.code,
                order = 3,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song4Id,
                typeCode = SectionType.INSTRUMENTAL.code,
                order = 4,
                customLabel = "Solo",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song4Id,
                typeCode = SectionType.CHORUS.code,
                order = 5,
                customLabel = null,
                customName = null
            )
        )

        val song5Id = UUID.randomUUID().toString()
        val song5 = SongEntity(
            id = song5Id,
            title = "Canon in D",
            tempo = 60,
            key = "D",
            timeSignature = "4/4",
            notes = "Pachelbel's Canon, popular wedding piece",
            youtubeLink = null,
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val song5Sections = listOf(
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song5Id,
                typeCode = SectionType.INTRO.code,
                order = 0,
                customLabel = null,
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song5Id,
                typeCode = SectionType.VERSE.code,
                order = 1,
                customLabel = "A",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song5Id,
                typeCode = SectionType.VERSE.code,
                order = 2,
                customLabel = "B",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song5Id,
                typeCode = SectionType.VERSE.code,
                order = 3,
                customLabel = "C",
                customName = null
            ),
            SongSectionEntity(
                id = UUID.randomUUID().toString(),
                songId = song5Id,
                typeCode = SectionType.OUTRO.code,
                order = 4,
                customLabel = null,
                customName = null
            )
        )

        // Insert songs with sections
        songDao.insertSongWithSections(song1, song1Sections, emptyList())
        songDao.insertSongWithSections(song2, song2Sections, emptyList())
        songDao.insertSongWithSections(song3, song3Sections, emptyList())
        songDao.insertSongWithSections(song4, song4Sections, emptyList())
        songDao.insertSongWithSections(song5, song5Sections, emptyList())

        // 콘티 항목에 원곡 구조 복사(iOS와 동일) — 콘티에 담은 곡의 구조를 함께 보관해 상세·PDF에 순서가 표시됨
        val songSectionsById = mapOf(
            song1Id to song1Sections,
            song2Id to song2Sections,
            song3Id to song3Sections,
            song4Id to song4Sections,
            song5Id to song5Sections
        )
        fun sectionsForItems(items: List<SetlistItemEntity>): List<SetlistItemSectionEntity> =
            items.flatMap { item ->
                (songSectionsById[item.originalSongId] ?: emptyList()).map { ss ->
                    SetlistItemSectionEntity(
                        id = UUID.randomUUID().toString(),
                        setlistItemId = item.id,
                        typeCode = ss.typeCode,
                        order = ss.order,
                        customLabel = ss.customLabel,
                        customName = ss.customName
                    )
                }
            }

        // Create dummy setlists
        val setlist1Id = UUID.randomUUID().toString()
        val setlist1 = SetlistEntity(
            id = setlist1Id,
            title = "Sunday Morning Service",
            performanceDate = nowMillis,
            notes = "Regular Sunday worship set",
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val setlist1Items = listOf(
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist1Id,
                originalSongId = song1Id,
                order = 0,
                title = "Amazing Grace",
                tempo = 80,
                key = "C",
                timeSignature = "4/4",
                notes = "Start slow and gentle",
                youtubeLink = null
            ),
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist1Id,
                originalSongId = song4Id,
                order = 1,
                title = "Let It Be",
                tempo = 76,
                key = "C",
                timeSignature = "4/4",
                notes = "Build energy",
                youtubeLink = null
            ),
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist1Id,
                originalSongId = song2Id,
                order = 2,
                title = "Hallelujah",
                tempo = 70,
                key = "G",
                timeSignature = "6/8",
                notes = "Closing song",
                youtubeLink = null
            )
        )

        val setlist2Id = UUID.randomUUID().toString()
        val setlist2 = SetlistEntity(
            id = setlist2Id,
            title = "Wedding Ceremony",
            performanceDate = nowMillis,
            notes = "Johnson-Smith wedding",
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val setlist2Items = listOf(
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist2Id,
                originalSongId = song5Id,
                order = 0,
                title = "Canon in D",
                tempo = 60,
                key = "D",
                timeSignature = "4/4",
                notes = "Processional",
                youtubeLink = null
            ),
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist2Id,
                originalSongId = song1Id,
                order = 1,
                title = "Amazing Grace",
                tempo = 80,
                key = "C",
                timeSignature = "4/4",
                notes = "During ceremony",
                youtubeLink = null
            ),
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist2Id,
                originalSongId = song2Id,
                order = 2,
                title = "Hallelujah",
                tempo = 70,
                key = "G",
                timeSignature = "6/8",
                notes = "Recessional",
                youtubeLink = null
            )
        )

        val setlist3Id = UUID.randomUUID().toString()
        val setlist3 = SetlistEntity(
            id = setlist3Id,
            title = "Classic Rock Night",
            performanceDate = nowMillis,
            notes = "Special performance set",
            folderId = null,
            isFavorite = false,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val setlist3Items = listOf(
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist3Id,
                originalSongId = song3Id,
                order = 0,
                title = "Bohemian Rhapsody",
                tempo = 145,
                key = "Bb",
                timeSignature = "4/4",
                notes = "Opening showstopper",
                youtubeLink = null
            ),
            SetlistItemEntity(
                id = UUID.randomUUID().toString(),
                setlistId = setlist3Id,
                originalSongId = song4Id,
                order = 1,
                title = "Let It Be",
                tempo = 76,
                key = "C",
                timeSignature = "4/4",
                notes = "Crowd favorite",
                youtubeLink = null
            )
        )

        // Insert setlists with items
        setlistDao.insertSetlistWithItems(setlist1, setlist1Items, sectionsForItems(setlist1Items))
        setlistDao.insertSetlistWithItems(setlist2, setlist2Items, sectionsForItems(setlist2Items))
        setlistDao.insertSetlistWithItems(setlist3, setlist3Items, sectionsForItems(setlist3Items))

        database.close()
    }
}
