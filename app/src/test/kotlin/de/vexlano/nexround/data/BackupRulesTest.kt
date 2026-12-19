package de.vexlano.nexround.data

import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals

class BackupRulesTest {

    private val snapshotPath = "datastore/$TIMER_SNAPSHOT_STORE_NAME.preferences_pb"

    private fun excludes(file: String, section: String? = null): List<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/xml/$file"))
        val root = section?.let { document.getElementsByTagName(it).item(0) as Element } ?: document.documentElement
        val nodes = root.getElementsByTagName("exclude")
        return (0 until nodes.length).map { (nodes.item(it) as Element).run { "${getAttribute("domain")}:${getAttribute("path")}" } }
    }

    @Test
    fun `cloud backup excludes only the timer snapshot store`() {
        assertEquals(listOf("file:$snapshotPath"), excludes("data_extraction_rules.xml", "cloud-backup"))
    }

    @Test
    fun `device transfer excludes only the timer snapshot store`() {
        assertEquals(listOf("file:$snapshotPath"), excludes("data_extraction_rules.xml", "device-transfer"))
    }

    @Test
    fun `legacy full backup excludes only the timer snapshot store`() {
        assertEquals(listOf("file:$snapshotPath"), excludes("backup_rules.xml"))
    }

    @Test
    fun `manifest points the application at both backup rule files`() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val document = factory.newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
        val application = document.getElementsByTagName("application").item(0) as Element
        val androidNamespace = "http://schemas.android.com/apk/res/android"

        assertEquals("@xml/data_extraction_rules", application.getAttributeNS(androidNamespace, "dataExtractionRules"))
        assertEquals("@xml/backup_rules", application.getAttributeNS(androidNamespace, "fullBackupContent"))
    }
}
