package com.hoopsie.app.data.project

import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Project
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProjectRepository @Inject constructor(private val dao: ProjectDao) : ProjectRepository {
    override val projects: Flow<List<Project>> = dao.observeAll().map { rows -> rows.map(ProjectEntity::toDomain) }

    override suspend fun get(id: Long): Project? = dao.get(id)?.toDomain()

    override suspend fun save(project: Project): Long {
        val row = dao.upsert(project.toEntity())
        return if (row == -1L) project.id else row
    }

    override suspend fun setNote(id: Long, note: String) = dao.setNote(id, note)

    override suspend fun delete(id: Long) = dao.delete(id)
}
