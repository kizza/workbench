package au.com.keiran.workbench.config

import android.content.Context
import android.graphics.Color
import au.com.keiran.workbench.R
import au.com.keiran.workbench.model.ServiceDefinition
import org.xmlpull.v1.XmlPullParser

object ServiceCatalog {
    /** Reads the app's services.xml resource; the real catalogue for this build. */
    fun load(context: Context): List<ServiceDefinition> =
        context.resources.getXml(R.xml.services).use { resourceParser ->
            // Only a compiled resource parser can resolve @drawable references.
            parse(resourceParser) { resourceParser.getAttributeResourceValue(null, "icon", 0) }
        }

    /** Parses any <services> document; separated so tests need no build-specific resource. */
    internal fun parse(parser: XmlPullParser, resolveIcon: (XmlPullParser) -> Int): List<ServiceDefinition> {
        val services = mutableListOf<ServiceDefinition>()
        var section = ""
        while (parser.next() != XmlPullParser.START_TAG && parser.eventType != XmlPullParser.END_DOCUMENT) Unit
        require(parser.name == "services") { "services.xml must start with <services>" }
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.END_TAG && parser.name == "section") {
                section = ""
                continue
            }
            if (parser.eventType != XmlPullParser.START_TAG) continue
            if (parser.name == "section") {
                section = parser.getAttributeValue(null, "name").orEmpty()
                continue
            }
            require(parser.name == "service") { "Unexpected <${parser.name}> in services.xml" }
            val id = parser.getAttributeValue(null, "id")?.trim().orEmpty()
            val name = parser.getAttributeValue(null, "name")?.trim().orEmpty()
            val url = parser.getAttributeValue(null, "url")?.trim().orEmpty()
            val icon = resolveIcon(parser)
            val color = parser.getAttributeValue(null, "color")?.let(Color::parseColor)
            val desktop = parser.getAttributeValue(null, "desktopUserAgent") == "true"
            services += ServiceDefinition(section, id, name, url, icon, color, desktop)
        }
        require(services.isNotEmpty()) { "services.xml contains no services" }
        return services
    }
}
