package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupFilesTest {
  @Test
  fun exportNameIsLanguageNeutral() {
    assertEquals("evtf-backup-2026-11-20.evtfbackup", BackupFiles.exportName(LocalDate.of(2026, 11, 20)))
    assertEquals("evtf-backup-2027-01-05.evtfbackup", BackupFiles.exportName(LocalDate.of(2027, 1, 5)))
  }

  @Test
  fun pickerShowsTheTypesOldAndNewFilesAreReportedAs() {
    // Unknown extensions (.atabackup and .evtfbackup) arrive as octet-stream: old files stay pickable.
    assertTrue(BackupFiles.EXPORT_MIME in BackupFiles.IMPORT_MIME_TYPES)
    assertTrue("application/json" in BackupFiles.IMPORT_MIME_TYPES)
    assertFalse(BackupFiles.IMPORT_MIME_TYPES.any { it == "*/*" || it.startsWith("image/") || it.startsWith("video/") })
  }

  @Test
  fun importChecksTheContentNotTheName() {
    // A file exported by an old version (.atabackup) is the same JSON format: it imports unchanged.
    val legacy = SettingsBackup.export(EvtfSettings(tileColumns = 5), emptyList(), null, 0L, "2.0.0").toByteArray()
    val outcome = SettingsBackup.plan(legacy, EvtfSettings(), emptyList(), null, 34)
    assertTrue(outcome is SettingsBackup.Outcome.Ready)
    assertEquals(5, (outcome as SettingsBackup.Outcome.Ready).write.settings.tileColumns)
  }

}
