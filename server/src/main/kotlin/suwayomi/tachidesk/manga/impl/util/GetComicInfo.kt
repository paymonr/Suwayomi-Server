package suwayomi.tachidesk.manga.impl.util

import eu.kanade.tachiyomi.source.local.metadata.COMIC_INFO_FILE
import eu.kanade.tachiyomi.source.local.metadata.ComicInfo
import eu.kanade.tachiyomi.source.local.metadata.ComicInfoPublishingStatus
import nl.adaptivity.xmlutil.serialization.XML
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import suwayomi.tachidesk.manga.model.table.CategoryMangaTable
import suwayomi.tachidesk.manga.model.table.CategoryTable
import suwayomi.tachidesk.manga.model.table.ChapterTable
import suwayomi.tachidesk.manga.model.table.MangaTable
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.nio.file.Path
import java.time.Instant
import java.time.ZoneId
import kotlin.io.path.deleteIfExists
import kotlin.io.path.div
import kotlin.io.path.outputStream

fun getComicInfo(
    manga: ResultRow,
    chapter: ResultRow,
    chapterUrl: String,
    categories: List<String>?,
): ComicInfo {
    val dateUpload = chapter[ChapterTable.date_upload]
    val localDate =
        Instant.ofEpochMilli(dateUpload).atZone(ZoneId.systemDefault()).toLocalDate()

    return ComicInfo(
        title = ComicInfo.Title(chapter[ChapterTable.name].xmlSafe()),
        series = ComicInfo.Series(manga[MangaTable.title].xmlSafe()),
        number =
            chapter[ChapterTable.chapter_number].takeIf { it >= 0 }?.let {
                if ((it.rem(1) == 0.0f)) {
                    ComicInfo.Number(it.toInt().toString())
                } else {
                    ComicInfo.Number(it.toString())
                }
            },
        web = ComicInfo.Web(chapterUrl.xmlSafe()),
        summary = manga[MangaTable.description]?.let { ComicInfo.Summary(it.xmlSafe()) },
        writer = manga[MangaTable.author]?.let { ComicInfo.Writer(it.xmlSafe()) },
        penciller = manga[MangaTable.artist]?.let { ComicInfo.Penciller(it.xmlSafe()) },
        translator = chapter[ChapterTable.scanlator]?.let { ComicInfo.Translator(it.xmlSafe()) },
        genre = manga[MangaTable.genre]?.let { ComicInfo.Genre(it.xmlSafe()) },
        publishingStatus =
            ComicInfo.PublishingStatusTachiyomi(
                ComicInfoPublishingStatus.toComicInfoValue(manga[MangaTable.status].toLong()),
            ),
        categories = categories?.let { ComicInfo.CategoriesTachiyomi(it.joinToString().xmlSafe()) },
        inker = null,
        colorist = null,
        letterer = null,
        coverArtist = null,
        tags = null,
        day = localDate?.dayOfMonth?.let { ComicInfo.Day(it) },
        month = localDate?.monthValue?.let { ComicInfo.Month(it) },
        year = localDate?.year?.let { ComicInfo.Year(it) },
    )
}

/**
 * Creates a ComicInfo.xml file inside the given directory.
 */
fun createComicInfoFile(
    dir: Path,
    manga: ResultRow,
    chapter: ResultRow,
) {
    val chapterUrl = chapter[ChapterTable.realUrl].orEmpty()
    val categories =
        transaction {
            CategoryMangaTable
                .innerJoin(CategoryTable)
                .selectAll()
                .where {
                    CategoryMangaTable.manga eq manga[MangaTable.id]
                }.orderBy(CategoryTable.order to SortOrder.ASC)
                .map {
                    it[CategoryTable.name]
                }
        }.takeUnless { it.isEmpty() }
    val comicInfo = getComicInfo(manga, chapter, chapterUrl, categories)
    // Remove the old file
    (dir / COMIC_INFO_FILE).deleteIfExists()
    (dir / COMIC_INFO_FILE).outputStream().use {
        val comicInfoString = Injekt.get<XML>().encodeToString(ComicInfo.serializer(), comicInfo)
        it.write(comicInfoString.toByteArray())
    }
}

/**
 * Drops the characters XML 1.0 has no way to write (most control characters, half surrogate pairs, U+FFFE and
 * U+FFFF). Sources send them now and then, and one in a chapter name failed the whole download.
 */
internal fun String.xmlSafe(): String {
    val out = StringBuilder(length)
    var i = 0
    while (i < length) {
        val codePoint = codePointAt(i)
        val writable =
            codePoint == 0x9 ||
                codePoint == 0xA ||
                codePoint == 0xD ||
                codePoint in 0x20..0xD7FF ||
                codePoint in 0xE000..0xFFFD ||
                codePoint in 0x10000..0x10FFFF
        if (writable) out.appendCodePoint(codePoint)
        i += Character.charCount(codePoint)
    }
    return out.toString()
}
