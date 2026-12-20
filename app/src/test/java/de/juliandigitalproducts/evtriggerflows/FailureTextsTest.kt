package de.juliandigitalproducts.evtriggerflows

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** UX U7: a missing vehicle gets its own clear text in every language, not "Unexpected error (no vehicle)". */
class FailureTextsTest {
  @Test
  fun missingVehicleTextsExistInEveryLanguage() {
    val languages = File("src/main/res").listFiles { f -> f.name.startsWith("values") }!!
      .map { File(it, "strings.xml") }.filter { it.isFile && it.readText().contains("name=\"fail_other\"") }
    assertTrue("no strings.xml found", languages.size >= 2)
    for (file in languages) for (key in listOf("fail_vehicle_not_found", "fail_no_vehicle")) {
      assertTrue("$key missing in ${requireNotNull(file.parentFile).name}", file.readText().contains("name=\"$key\""))
    }
  }
}
