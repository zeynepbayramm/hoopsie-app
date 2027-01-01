package com.hoopsie.app.data.pattern

import com.hoopsie.app.domain.model.Catalog
import com.hoopsie.app.domain.model.Chapter
import com.hoopsie.app.domain.model.Level
import com.hoopsie.app.domain.model.Pattern
import com.hoopsie.app.domain.model.StitchMode
import com.hoopsie.app.domain.model.StitchTask
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object CatalogParser {
    fun parse(json: String): Catalog {
        val dto = Json.decodeFromString<CatalogDto>(json)
        var number = 0
        return Catalog(
            patterns = dto.patterns.map { Pattern.fromRows(it.id, it.nameEn, it.nameTr, it.cloth, it.rows) },
            chapters = dto.chapters.map { chapter ->
                Chapter(
                    id = chapter.id,
                    nameEn = chapter.nameEn,
                    nameTr = chapter.nameTr,
                    rewardCloth = chapter.rewardCloth,
                    levels = chapter.levels.map { Level(++number, StitchTask(it.pattern, it.mode.toDomain())) },
                )
            },
        )
    }

    private fun ModeDto.toDomain() = when (this) {
        ModeDto.Classic -> StitchMode.Classic
        ModeDto.Secret -> StitchMode.Secret
        ModeDto.OtherHalf -> StitchMode.OtherHalf
        ModeDto.OopsHunt -> StitchMode.OopsHunt
    }
}

@Serializable
private data class CatalogDto(val chapters: List<ChapterDto>, val patterns: List<PatternDto>)

@Serializable
private data class ChapterDto(
    val id: String,
    val nameEn: String,
    val nameTr: String,
    val rewardCloth: Int,
    val levels: List<LevelDto>,
)

@Serializable
private data class LevelDto(val pattern: String, val mode: ModeDto = ModeDto.Classic)

@Serializable
private enum class ModeDto {
    @SerialName("CLASSIC") Classic,
    @SerialName("SECRET") Secret,
    @SerialName("OTHER_HALF") OtherHalf,
    @SerialName("OOPS_HUNT") OopsHunt,
}

@Serializable
private data class PatternDto(
    val id: String,
    val nameEn: String,
    val nameTr: String,
    val cloth: Int,
    val rows: List<String>,
)
