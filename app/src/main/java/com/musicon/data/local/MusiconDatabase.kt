package com.musicon.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.musicon.data.local.dao.CustomSectionTypeDao
import com.musicon.data.local.dao.SetlistDao
import com.musicon.data.local.dao.SongDao
import com.musicon.data.local.entity.*

@Database(
    entities = [
        SongEntity::class,
        SongSectionEntity::class,
        SheetMusicImageEntity::class,
        SetlistEntity::class,
        SetlistItemEntity::class,
        SetlistItemSectionEntity::class,
        CustomSectionTypeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MusiconDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun setlistDao(): SetlistDao
    abstract fun customSectionTypeDao(): CustomSectionTypeDao
}
