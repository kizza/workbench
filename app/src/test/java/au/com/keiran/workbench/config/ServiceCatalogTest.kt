package au.com.keiran.workbench.config

import android.util.Xml
import au.com.keiran.workbench.model.ServiceDefinition
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parses inline catalogue XML, so the tests stay independent of whichever
 * services.xml variant the local build happens to merge in.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ServiceCatalogTest {
    private fun catalogueOf(xml: String): List<ServiceDefinition> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml.trimIndent()))
        // A string parser can't resolve @drawable references; that's the resource compiler's job.
        return ServiceCatalog.parse(parser) { 0 }
    }

    @Test
    fun `parses sections, order, and attributes from catalogue XML`() {
        val services = catalogueOf(
            """
            <services>
                <section name="Agents">
                    <service id="one" name="One" url="https://example.com/" icon="@drawable/one" color="#315C8F" />
                    <service id="two" name="Two" url="https://example.org/" icon="@drawable/two" desktopUserAgent="true" />
                </section>
                <section name="Context">
                    <service id="notes" name="Notes" url="https://example.net/" icon="@drawable/notes" />
                </section>
            </services>
            """,
        )

        // Section and XML order drive the drawer's grouping and order.
        assertEquals(listOf("Agents", "Agents", "Context"), services.map { it.section })
        assertEquals(listOf("one", "two", "notes"), services.map { it.id })
        assertEquals(
            listOf("https://example.com/", "https://example.org/", "https://example.net/"),
            services.map { it.url },
        )
        // Only "two" sets the desktop-user-agent flag.
        assertEquals(listOf(false, true, false), services.map { it.desktopUserAgent })
        // color is optional; every other service keeps null.
        assertEquals(listOf(0xFF315C8F.toInt(), null, null), services.map { it.color })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a catalogue with no services`() {
        catalogueOf("<services></services>")
    }
}
