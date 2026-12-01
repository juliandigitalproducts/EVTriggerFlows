package de.juliandigitalproducts.evtriggerflows.core

import java.io.File

/** Reads files of the repository from a module's unit test (Gradle runs them with the module as working dir). */
object RepoFiles {
  fun read(relative: String): String {
    val file = listOf(File(relative), File("../$relative"), File("../../$relative")).firstOrNull { it.isFile }
      ?: error("Missing $relative from ${File(".").absolutePath}")
    return file.readText()
  }

  /** The part of [text] from the first [start] to the next [end] after it. */
  fun section(text: String, start: String, end: String): String {
    val from = text.indexOf(start)
    val to = text.indexOf(end, from + 1)
    check(from >= 0 && to > from) { "section \"$start\" … \"$end\" not found" }
    return text.substring(from, to)
  }
}
