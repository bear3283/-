package com.musicon.di

import android.content.Context
import androidx.room.Room
import com.musicon.data.local.MusiconDatabase
import com.musicon.data.local.ALL_MIGRATIONS
import com.musicon.data.local.dao.CustomSectionTypeDao
import com.musicon.data.local.dao.FolderDao
import com.musicon.data.local.dao.SectionTemplateDao
import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.dao.SongDao
import com.musicon.data.local.dao.TagDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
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
}
