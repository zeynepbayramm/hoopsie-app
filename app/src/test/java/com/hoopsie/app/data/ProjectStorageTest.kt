package com.hoopsie.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hoopsie.app.data.project.HoopsieDatabase
import com.hoopsie.app.data.project.RoomProjectRepository
import com.hoopsie.app.data.project.StitchCodec
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectStorageTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HoopsieDatabase::class.java).build()
    private val repository = RoomProjectRepository(database.projects())
    private val project = Project(
        task = StitchTask("dugme", StitchMode.OopsHunt),
        stitches = listOf(Stitch(12, ThreadColor.Rose), Stitch(3, ThreadColor.Sky)),
        prefilled = 1,
        cloth = 4,
        updatedAt = 10,
        dailyDate = LocalDate.of(2027, 1, 2),
    )

    @After
    fun close() = database.close()

    @Test
    fun `stitches keep their order and colour as text`() {
        assertEquals("12p3m", StitchCodec.encode(project.stitches))
        assertEquals(project.stitches, StitchCodec.decode("12p3m"))
        assertEquals(emptyList<Stitch>(), StitchCodec.decode(""))
    }

    @Test
    fun `a project comes back exactly as it was saved`() = runTest {
        val id = repository.save(project)
        assertEquals(project.copy(id = id), repository.get(id))
    }

    @Test
    fun `saving again updates the same project`() = runTest {
        val id = repository.save(project)
        val later = project.copy(id = id, updatedAt = 20, finishedAt = 20)
        assertEquals(id, repository.save(later))
        repository.setNote(id, "for grandma")
        assertEquals(listOf(later.copy(note = "for grandma")), repository.projects.first())
    }

    @Test
    fun `a deleted project is gone`() = runTest {
        val id = repository.save(project)
        repository.delete(id)
        assertNull(repository.get(id))
    }
}
