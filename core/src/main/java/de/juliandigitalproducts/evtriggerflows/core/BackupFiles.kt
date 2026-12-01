package de.juliandigitalproducts.evtriggerflows.core

import java.time.LocalDate

/**
 * File name and types of [SettingsBackup] files. The name is the same in every app language, so a
 * backup made on a German phone is recognised on an English one.
 *
 * Old versions exported `evtf-einstellungen-….atabackup`. The import checks the content
 * ([SettingsBackup.FORMAT]), not the name, so those files keep working.
 */
object BackupFiles {
  const val EXTENSION = "evtfbackup"

  /** Type the export writes. Android has no type for our extension, so it is stored as plain bytes. */
  const val EXPORT_MIME = "application/octet-stream"

  /**
   * Types offered in the import picker. Files with an unknown extension (`.evtfbackup`, `.atabackup`)
   * are reported as octet-stream; some file managers call JSON content `application/json` or text.
   * Images, videos and the like are hidden.
   */
  val IMPORT_MIME_TYPES: Array<String> = arrayOf(EXPORT_MIME, "application/json", "text/plain")

  fun exportName(day: LocalDate): String = "evtf-backup-$day.$EXTENSION"
}
