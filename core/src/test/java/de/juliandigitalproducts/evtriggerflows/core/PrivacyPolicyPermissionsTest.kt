package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every permission EV Trigger Flows declares in its own manifests must be explained in the privacy policy, in the
 * English and the German part and in the right device section (review 20.11.2026: ACCESS_BACKGROUND_LOCATION was
 * declared but the policy said it was never requested). Library-merged entries are checked in [LegalDocsTest]
 * for the ones the policy once denied; the rest by hand against processReleaseMainManifest.
 */
class PrivacyPolicyPermissionsTest {
  private val policy by lazy { RepoFiles.read("docs/privacy-policy.md") }

  @Test
  fun phonePermissionsAreListedInBothLanguages() {
    assertListed(declared("app/src/main/AndroidManifest.xml"), "phone", "### Phone" to "### Watch", "### Handy" to "### Uhr")
  }

  @Test
  fun watchPermissionsAreListedInBothLanguages() {
    assertListed(declared("wear/src/main/AndroidManifest.xml"), "watch", "### Watch" to "## Data shared", "### Uhr" to "## Weitergabe")
  }

  @Test
  fun policyDoesNotDenyTheBackgroundLocationPermission() {
    assertFalse(policy.contains("does not request the background-location permission"))
    assertFalse(policy.contains("fragt keine Hintergrund-Standortberechtigung an"))
  }

  private fun assertListed(permissions: List<String>, device: String, vararg sections: Pair<String, String>) {
    assertTrue("no permissions parsed", permissions.isNotEmpty())
    for ((start, end) in sections) {
      val table = RepoFiles.section(policy, start, end)
      for (p in permissions) assertTrue("$p missing in the $device table ($start)", table.contains("`$p`"))
    }
  }

  private fun declared(manifest: String): List<String> =
    Regex("""<uses-permission\s+android:name="([^"]+)"""").findAll(RepoFiles.read(manifest)).map { it.groupValues[1] }.toList()
}
