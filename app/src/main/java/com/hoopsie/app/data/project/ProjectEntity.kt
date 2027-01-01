package com.hoopsie.app.data.project

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hoopsie.app.domain.model.Project
import com.hoopsie.app.domain.model.Stitch
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import com.hoopsie.app.domain.model.ThreadColor
import java.time.LocalDate

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val patternId: String,
    val mode: String,
    /** Stitches in the order they were made, see [StitchCodec]. */
    val stitches: String,
    val prefilled: Int,
    val cloth: Int,
    val updatedAt: Long,
    val finishedAt: Long?,
    val dailyDate: String?,
    val note: String,
)

fun ProjectEntity.toDomain() = Project(
    id = id,
    task = StitchTask(patternId, StitchMode.valueOf(mode)),
    stitches = StitchCodec.decode(stitches),
    prefilled = prefilled,
    cloth = cloth,
    updatedAt = updatedAt,
    finishedAt = finishedAt,
    dailyDate = dailyDate?.let(LocalDate::parse),
    note = note,
)

fun Project.toEntity() = ProjectEntity(
    id = id,
    patternId = task.patternId,
    mode = task.mode.name,
    stitches = StitchCodec.encode(stitches),
    prefilled = prefilled,
    cloth = cloth,
    updatedAt = updatedAt,
    finishedAt = finishedAt,
    dailyDate = dailyDate?.toString(),
    note = note,
)

/** Writes stitches as "12r13r40p": cell number, then thread code. A full pattern stays under 20 KB. */
object StitchCodec {
    fun encode(stitches: List<Stitch>): String =
        buildString { stitches.forEach { append(it.cell).append(it.thread.code) } }

    fun decode(text: String): List<Stitch> = buildList {
        var cell = 0
        for (char in text) {
            if (char.isDigit()) {
                cell = cell * 10 + (char - '0')
            } else {
                ThreadColor.fromCode(char)?.let { add(Stitch(cell, it)) }
                cell = 0
            }
        }
    }
}
