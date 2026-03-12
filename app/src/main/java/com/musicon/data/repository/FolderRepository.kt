package com.musicon.data.repository

import com.musicon.data.local.dao.FolderDao
import com.musicon.data.local.entity.FolderEntity
import com.musicon.domain.model.Folder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FolderRepository @Inject constructor(
    private val folderDao: FolderDao
) {
    fun getAllFolders(): Flow<List<Folder>> {
        return folderDao.getAllFolders().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun getRootFolders(): Flow<List<Folder>> {
        return folderDao.getRootFolders().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun getChildFolders(parentId: UUID): Flow<List<Folder>> {
        return folderDao.getChildFolders(parentId.toString()).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getFolderById(id: UUID): Folder? {
        return folderDao.getFolderById(id.toString())?.toDomain()
    }

    suspend fun saveFolder(folder: Folder) {
        val sortOrder = if (folder.sortOrder == 0) {
            if (folder.parentId != null) {
                folderDao.getMaxChildSortOrder(folder.parentId.toString()) + 1
            } else {
                folderDao.getMaxRootSortOrder() + 1
            }
        } else {
            folder.sortOrder
        }

        folderDao.insertFolder(
            FolderEntity.fromDomain(folder.copy(sortOrder = sortOrder))
        )
    }

    suspend fun updateFolder(folder: Folder) {
        folderDao.updateFolder(FolderEntity.fromDomain(folder))
    }

    suspend fun deleteFolder(folder: Folder) {
        folderDao.deleteFolderById(folder.id.toString())
    }

    suspend fun updateSortOrder(folderId: UUID, sortOrder: Int) {
        folderDao.updateSortOrder(folderId.toString(), sortOrder)
    }
}
