package de.juliandigitalproducts.evtriggerflows

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import de.juliandigitalproducts.evtriggerflows.data.evtfCorruptionHandler

/** Code review 2026-11-17 (EVT-R2): a corrupt settings file is replaced instead of crashing every read. */
class StoreCorruptionTest {
  @get:Rule val tmp = TemporaryFolder()

  @Test fun corruptFileIsReplacedWithEmptyPreferencesAndStaysWritable() = runBlocking {
    val file = tmp.newFile("evtf.preferences_pb").apply { writeBytes(byteArrayOf(0x0a, 0x7f, 0x01, 0x02)) }
    val logged = mutableListOf<Throwable>()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    try {
      val store = PreferenceDataStoreFactory.create(
        corruptionHandler = evtfCorruptionHandler { logged += it },
        scope = scope,
        produceFile = { file },
      )
      val key = stringPreferencesKey("trigger_token")
      assertNull(store.data.first()[key])
      assertEquals(1, logged.size)
      store.edit { it[key] = "new" }
      assertEquals("new", store.data.first()[key])
      assertTrue(file.length() > 0)
    } finally {
      scope.cancel()
    }
  }
}
