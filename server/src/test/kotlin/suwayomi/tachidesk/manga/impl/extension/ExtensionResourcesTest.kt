package suwayomi.tachidesk.manga.impl.extension

import android.app.Application
import android.content.res.Configuration
import android.content.res.Resources
import org.junit.jupiter.api.Test
import suwayomi.tachidesk.test.ApplicationTest
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExtensionResourcesTest : ApplicationTest() {
    @Test
    fun `system resources have a configuration and display metrics`() {
        val resources = Resources.getSystem()
        assertNotNull(resources.configuration)
        assertTrue(resources.displayMetrics.widthPixels >= 0)
    }

    @Test
    fun `the application context answers the night mode question extensions ask`() {
        // keiyoushi's getTurnstileToken (AllManga 1.6.33) starts with this read on the application context.
        val resources = assertNotNull(Injekt.get<Application>().resources)
        val uiMode = assertNotNull(resources.configuration).uiMode
        val night = uiMode and Configuration.UI_MODE_NIGHT_MASK
        assertTrue(
            night in setOf(Configuration.UI_MODE_NIGHT_UNDEFINED, Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES),
        )
    }
}
