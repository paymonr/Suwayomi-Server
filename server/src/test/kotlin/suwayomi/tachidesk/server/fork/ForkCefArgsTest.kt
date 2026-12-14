package suwayomi.tachidesk.server.fork

import kotlin.test.Test
import kotlin.test.assertEquals

class ForkCefArgsTest {
    private val defaults = listOf("--disable-gpu", "--off-screen-rendering-enabled", "--disable-dev-shm-usage")

    @Test
    fun `without settings the defaults are kept`() {
        assertEquals(defaults, ForkCefArgs.apply(defaults, remove = null, add = null))
        assertEquals(defaults, ForkCefArgs.apply(defaults, remove = " ", add = ""))
    }

    @Test
    fun `listed flags are removed`() {
        assertEquals(
            listOf("--off-screen-rendering-enabled", "--disable-dev-shm-usage"),
            ForkCefArgs.apply(defaults, remove = "--disable-gpu", add = null),
        )
    }

    @Test
    fun `listed flags are added after the defaults, comma separated and trimmed`() {
        assertEquals(
            defaults + listOf("--use-angle=swiftshader", "--enable-unsafe-swiftshader"),
            ForkCefArgs.apply(defaults, remove = null, add = "--use-angle=swiftshader, --enable-unsafe-swiftshader"),
        )
    }

    @Test
    fun `a removed flag matches by name, whatever its value`() {
        assertEquals(
            listOf("--disable-gpu"),
            ForkCefArgs.apply(listOf("--disable-gpu", "--use-gl=disabled"), remove = "--use-gl", add = null),
        )
    }
}
