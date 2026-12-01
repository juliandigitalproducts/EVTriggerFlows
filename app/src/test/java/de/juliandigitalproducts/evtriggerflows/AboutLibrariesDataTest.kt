package de.juliandigitalproducts.evtriggerflows

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The generated AboutLibraries metadata must list play-services-wearable as proprietary. */
class AboutLibrariesDataTest {
  @Test
  fun playServicesWearableIsProprietary() {
    val files = File("build").walkTopDown()
      .filter { it.isFile && it.name == "aboutlibraries.json" }
      .toList()
    assertTrue("aboutlibraries.json was not generated", files.isNotEmpty())
    val json = Json { ignoreUnknownKeys = true }
    val matched = files.any { file ->
      val root = json.parseToJsonElement(file.readText()).jsonObject
      val libraries = root.getValue("libraries").jsonArray
      val licenses = root.getValue("licenses").jsonObject
      val wearable = libraries.map { it.jsonObject }.find {
        it.getValue("uniqueId").jsonPrimitive.content == "com.google.android.gms:play-services-wearable"
      } ?: return@any false
      val names = wearable.getValue("licenses").jsonArray.map { hash ->
        licenses.getValue(hash.jsonPrimitive.content).jsonObject.getValue("name").jsonPrimitive.content
      }
      names.any { name ->
        name.contains("Proprietary", ignoreCase = true) &&
          name.contains("Android SDK", ignoreCase = true) &&
          name.contains("Play services", ignoreCase = true)
      }
    }
    assertTrue("play-services-wearable is missing or not marked proprietary", matched)
  }

  /** BSD-3-Clause needs the real copyright line (no SPDX template placeholder); Apache-2.0 §4(d) needs the coroutines NOTICE. */
  @Test
  fun requiredAttributionsArePresent() {
    val files = File("build").walkTopDown()
      .filter { it.isFile && it.name == "aboutlibraries.json" }
      .toList()
    assertTrue("aboutlibraries.json was not generated", files.isNotEmpty())
    val json = Json { ignoreUnknownKeys = true }
    files.forEach { file ->
      val root = json.parseToJsonElement(file.readText()).jsonObject
      val licenses = root.getValue("licenses").jsonObject
      val libraries = root.getValue("libraries").jsonArray.map { it.jsonObject }
      licenses.values.forEach { license ->
        val content = license.jsonObject["content"]?.jsonPrimitive?.content.orEmpty()
        assertTrue("license template placeholder left in ${file.path}", !content.contains("<<var;"))
      }
      val bsd = licenses["BSD-3-Clause"]?.jsonObject?.get("content")?.jsonPrimitive?.content
      if (bsd != null) assertTrue("protobuf copyright line missing", bsd.contains("Copyright 2008 Google Inc."))
      val ktx = libraries.find { it.getValue("uniqueId").jsonPrimitive.content == "androidx.concurrent:concurrent-futures-ktx" }
      if (ktx != null) {
        val hashes = ktx.getValue("licenses").jsonArray.map { it.jsonPrimitive.content }
        assertTrue("kotlinx.coroutines NOTICE missing for concurrent-futures-ktx", "kotlinx-coroutines-NOTICE" in hashes)
        val notice = licenses.getValue("kotlinx-coroutines-NOTICE").jsonObject.getValue("content").jsonPrimitive.content
        assertTrue(notice.contains("Copyright 2016-2024 JetBrains s.r.o and contributors"))
      }
    }
  }
}
