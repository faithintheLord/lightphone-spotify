package com.lightphone.spotify

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class NoArtworkScanTest {
  private val root = File("src/main")

  @Test
  fun mainSourcesContainNoImageUi() {
    val banned = listOf("Image(", "AsyncImage", "painterResource", "ImageBitmap", "BitmapFactory")
    val files = root.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
    val hits = files.flatMap { file ->
      val text = file.readText()
      banned.filter { text.contains(it) }.map { rule -> "${file.path}: $rule" }
    }.toList()
    assertTrue(hits.isEmpty(), hits.joinToString("\n"))
  }

  @Test
  fun hasNoDrawableResources() {
    val drawable = File("src/main/res/drawable")
    val mipmap = File("src/main/res/mipmap")
    val drawableEmpty = !drawable.exists() || drawable.listFiles()?.isEmpty() != false
    val mipmapEmpty = !mipmap.exists() || mipmap.listFiles()?.isEmpty() != false
    assertTrue(drawableEmpty)
    assertTrue(mipmapEmpty)
  }
}