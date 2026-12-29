package dev.nitroos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NitroUpdatesTest {
    private val hashA = "a".repeat(64)
    private val hashB = "b".repeat(64)
    private val hashC = "c".repeat(64)

    private fun manifest(versionCode: Int = 6): String = """
        {
          "schema": 1,
          "android": {
            "mobile": {
              "versionCode": $versionCode,
              "versionName": "0.4.0-remaster",
              "apkUrl": "https://github.com/Augustine-Dabanka/Nitro-OS/releases/download/v0.4.0/NITRO-mobile-0.4.0.apk",
              "sha256": "$hashA",
              "sizeBytes": 1234567,
              "notes": "Glass remaster."
            },
            "tvlauncher": {
              "versionCode": $versionCode,
              "versionName": "0.4.0-remaster-tvlauncher",
              "apkUrl": "https://github.com/Augustine-Dabanka/Nitro-OS/releases/download/v0.4.0/NITRO-tvlauncher-0.4.0.apk",
              "sha256": "$hashB",
              "sizeBytes": 1234567,
              "notes": "TV launcher."
            },
            "tvos": {
              "versionCode": $versionCode,
              "versionName": "0.4.0-remaster-tv-os-preview",
              "apkUrl": "https://github.com/Augustine-Dabanka/Nitro-OS/releases/download/v0.4.0/NITRO-tvos-0.4.0.apk",
              "sha256": "$hashC",
              "sizeBytes": 1234567,
              "notes": "TV OS preview."
            }
          }
        }
    """.trimIndent()

    @Test
    fun manifestParsesEachEditionSeparately() {
        val mobile = NitroUpdates.parseManifest(manifest(), "mobile").update
        val tv = NitroUpdates.parseManifest(manifest(), "tvlauncher").update
        val tvos = NitroUpdates.parseManifest(manifest(), "tvos").update
        assertNotNull(mobile)
        assertNotNull(tv)
        assertNotNull(tvos)
        assertEquals("mobile", mobile!!.edition)
        assertEquals(hashA, mobile.sha256)
        assertEquals(hashB, tv!!.sha256)
        assertEquals(hashC, tvos!!.sha256)
        assertEquals("0.4.0-remaster", mobile.versionName)
        assertEquals(6, mobile.versionCode)
    }

    @Test(expected = IllegalArgumentException::class)
    fun manifestRejectsUnknownEdition() {
        NitroUpdates.parseManifest(manifest(), "ios")
    }

    @Test(expected = IllegalArgumentException::class)
    fun manifestRejectsPlainHttpDownload() {
        val insecure = manifest().replace("https://github.com", "http://github.com")
        NitroUpdates.parseManifest(insecure, "mobile")
    }

    @Test(expected = IllegalArgumentException::class)
    fun manifestRejectsInvalidHash() {
        val bad = manifest().replace(hashA, "not-a-hash")
        NitroUpdates.parseManifest(bad, "mobile")
    }

    @Test
    fun checkForUpdateOffersOnlyNewerBuilds() {
        val newer = NitroUpdates.checkForUpdate("mobile", 5, "https://example.test/manifest.json") { manifest(6) }
        assertNotNull(newer.update)
        assertEquals(6, newer.latestVersionCode)

        val same = NitroUpdates.checkForUpdate("mobile", 6, "https://example.test/manifest.json") { manifest(6) }
        assertNull("Same versionCode must not be offered as an update", same.update)

        val older = NitroUpdates.checkForUpdate("mobile", 7, "https://example.test/manifest.json") { manifest(6) }
        assertNull(older.update)
    }

    @Test
    fun hashVerificationDetectsTampering() {
        val dir = createTempDir(prefix = "nitro-update-test")
        try {
            val file = File(dir, "NITRO-mobile-6.apk")
            file.writeBytes("verified apk bytes".toByteArray())
            val digest = NitroUpdates.sha256(file)
            assertTrue(NitroUpdates.isHexSha256(digest))
            val info = NitroUpdateInfo("mobile", 6, "0.4.0-remaster", "https://example.test/a.apk", digest, file.length(), "")
            assertTrue(NitroUpdates.verifyDownloaded(file, info))
            file.writeBytes("tampered apk bytes".toByteArray())
            assertFalse(NitroUpdates.verifyDownloaded(file, info))
            assertFalse(NitroUpdates.isHexSha256("zzzz"))
            assertFalse(NitroUpdates.verifyDownloaded(File(dir, "missing.apk"), info))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun publishedManifestIsValidForEveryEdition() {
        val manifestFile = findRepoFile("update/manifest.json")
        if (manifestFile == null) {
            println("update/manifest.json not found from working directory; skipping published manifest check")
            return
        }
        val json = manifestFile.readText()
        listOf("mobile", "tvlauncher", "tvos").forEach { edition ->
            val info = NitroUpdates.parseManifest(json, edition).update
            assertNotNull("Manifest needs an entry for $edition", info)
            assertTrue("$edition versionCode must be at least 6", info!!.versionCode >= 6)
            assertTrue("$edition apkUrl should point at GitHub releases", info.apkUrl.startsWith("https://github.com/"))
            assertTrue("$edition APK size should be plausible", info.sizeBytes > 100_000)
        }
        // Linux stays an honest status block (no ISO link). The PC block may
        // advertise a download only when it describes a real, hashed installer.
        val root = org.json.JSONObject(json)
        val linux = root.optJSONObject("linux")
        assertNotNull("Manifest should describe the linux stream", linux)
        assertFalse("linux block must not advertise a download URL", linux!!.has("downloadUrl"))
        val pc = root.optJSONObject("pc")
        assertNotNull("Manifest should describe the pc stream", pc)
        if (pc!!.has("downloadUrl")) {
            assertEquals("available", pc.optString("status"))
            assertTrue(pc.getString("downloadUrl").startsWith("https://github.com/"))
            assertTrue("PC SHA-256 must be a hex digest", NitroUpdates.isHexSha256(pc.getString("sha256")))
            assertTrue("PC installer size should be plausible", pc.getLong("sizeBytes") > 100_000)
        }
    }

    private fun findRepoFile(relative: String): File? {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(5) {
            val candidate = File(dir, relative)
            if (candidate.isFile) return candidate
            dir = dir?.parentFile
        }
        return null
    }
}
