package io.github.silviodidonna.unswipe.ui.keepalive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandTest {
  @Test fun manufacturerMapsCaseInsensitively() {
    val expected = mapOf(
      "HUAWEI" to Brand.Huawei, "Honor" to Brand.Huawei,
      "Xiaomi" to Brand.Xiaomi, "redmi" to Brand.Xiaomi, "POCO" to Brand.Xiaomi,
      "OPPO" to Brand.Oppo, "realme" to Brand.Oppo, "OnePlus" to Brand.Oppo,
      "samsung" to Brand.Samsung, "vivo" to Brand.Vivo, "iQOO" to Brand.Vivo,
      "Google" to Brand.Other, "" to Brand.Other,
    )
    expected.forEach { (manufacturer, brand) -> assertEquals(manufacturer, brand, brandOf(manufacturer)) }
    assertEquals(Brand.Other, brandOf(null))
  }

  @Test fun brandsWithAutostartScreensListThemWithoutDuplicates() {
    for (brand in listOf(Brand.Huawei, Brand.Xiaomi, Brand.Oppo, Brand.Vivo)) {
      val list = brand.settingsComponents()
      assertTrue("$brand", list.isNotEmpty())
      assertEquals("$brand", list.size, list.toSet().size)
      assertTrue(list.all { it.packageName.isNotBlank() && it.className.isNotBlank() })
    }
  }

  @Test fun samsungAndUnknownBrandsOnlyGetWrittenSteps() {
    assertTrue(Brand.Samsung.settingsComponents().isEmpty())
    assertTrue(Brand.Other.settingsComponents().isEmpty())
  }
}
