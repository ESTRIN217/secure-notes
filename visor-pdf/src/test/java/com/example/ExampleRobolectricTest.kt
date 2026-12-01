package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.estrin217.pdfviewer.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.junit.jupiter.RobolectricExtension
import org.robolectric.annotation.Config

@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Visor PDF", appName)
  }

  @Test
  fun `verify theme resolves Material3 attributes for PdfViewerFragment`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.setTheme(R.style.Theme_MyApplication)
    val typedArray = context.obtainStyledAttributes(
      intArrayOf(
        com.google.android.material.R.attr.colorOnSurface,
        com.google.android.material.R.attr.textAppearanceLabelMedium
      )
    )
    val hasColorOnSurface = typedArray.hasValue(0)
    val hasTextAppearance = typedArray.hasValue(1)
    typedArray.recycle()
    org.junit.jupiter.api.Assertions.assertTrue(hasColorOnSurface)
    org.junit.jupiter.api.Assertions.assertTrue(hasTextAppearance)
  }
}
