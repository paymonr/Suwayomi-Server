package suwayomi.tachidesk.manga.impl.util

import eu.kanade.tachiyomi.source.local.metadata.COMIC_INFO_FILE
import eu.kanade.tachiyomi.source.local.metadata.ComicInfo
import nl.adaptivity.xmlutil.serialization.XML
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.junit.jupiter.api.Test
import suwayomi.tachidesk.manga.model.table.ChapterTable
import suwayomi.tachidesk.manga.model.table.MangaTable
import suwayomi.tachidesk.test.ApplicationTest
import suwayomi.tachidesk.test.createChapters
import suwayomi.tachidesk.test.createLibraryManga
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.nio.file.Files
import kotlin.io.path.div
import kotlin.io.path.readText
import kotlin.test.assertEquals

/** A source's chapter name can carry characters XML 1.0 has no way to write; one used to fail the whole download. */
class ComicInfoControlCharactersTest : ApplicationTest() {
    @Test
    fun `xmlSafe drops what XML cannot carry and keeps the rest`() {
        assertEquals("Chapter 13: The End", "Chapter 13\u0003\u0003: The End".xmlSafe())
        assertEquals("ab", "a\u0000b".xmlSafe())
        assertEquals("line one\n\tline two\r", "line one\n\tline two\r".xmlSafe())
        assertEquals("第13話 😀 é", "第13話 😀 é".xmlSafe())
        assertEquals("x", "\uD83Dx".xmlSafe()) // half of a surrogate pair
        assertEquals("ends", "ends￾￿".xmlSafe())
        assertEquals("", "".xmlSafe())
    }

    @Test
    fun `a chapter whose name has control characters still gets its ComicInfo file`() {
        val mangaId = createLibraryManga("Blood \u0008Demon ${System.nanoTime()}")
        createChapters(mangaId, amount = 1, read = false)
        val (manga, chapter) =
            transaction {
                MangaTable.update({ MangaTable.id eq mangaId }) {
                    it[description] = "A story\u000B.\nSecond line"
                    it[author] = "Some\u0001one"
                    it[artist] = "An\u0002other"
                    it[genre] = "Action,\u0004 Drama"
                }
                ChapterTable.update({ ChapterTable.manga eq mangaId }) {
                    it[name] = "Chapter 13\u0003\u0003: The End"
                    it[scanlator] = "Gr\u0005oup"
                    it[realUrl] = "https://example.org/c/13\u0006"
                }
                MangaTable.selectAll().where { MangaTable.id eq mangaId }.first() to
                    ChapterTable.selectAll().where { ChapterTable.manga eq mangaId }.first()
            }
        val dir = Files.createTempDirectory("comicinfo-control-characters")

        createComicInfoFile(dir, manga, chapter)

        val written = Injekt.get<XML>().decodeFromString(ComicInfo.serializer(), (dir / COMIC_INFO_FILE).readText())
        assertEquals("Chapter 13: The End", written.title?.value)
        assertEquals(true, written.series?.value?.startsWith("Blood Demon "))
        assertEquals("A story.\nSecond line", written.summary?.value)
        assertEquals("Someone", written.writer?.value)
        assertEquals("Another", written.penciller?.value)
        assertEquals("Action, Drama", written.genre?.value)
        assertEquals("Group", written.translator?.value)
        assertEquals("https://example.org/c/13", written.web?.value)
    }
}
