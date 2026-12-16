package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.color
import com.jyotish.sakha.core.model.icon
import com.jyotish.sakha.ephemeris.platform.DefaultEphemerisStringProvider
import com.jyotish.sakha.ephemeris.platform.InMemoryLruChartCache
import com.jyotish.sakha.ephemeris.synastry.CompatibilityCategory
import com.jyotish.sakha.ephemeris.synastry.SynastryCategoryIcon
import com.jyotish.sakha.ephemeris.synastry.icon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidEphemerisAdaptersTest {

    @Test
    fun lifeAreaUiExtensionsProvideIconAndColorForAllEntries() {
        LifeArea.entries.forEach { area ->
            assertNotNull("Expected icon for $area", area.icon)
            assertNotNull("Expected color for $area", area.color)
        }
    }

    @Test
    fun compatibilityCategoryUiExtensionsProvideIconForAllEntries() {
        SynastryCategoryIcon.entries.forEach { iconType ->
            val category = CompatibilityCategory(
                name = iconType.name,
                score = 80.0,
                maxScore = 100.0,
                description = "Test",
                iconType = iconType
            )
            assertNotNull("Expected icon for $iconType", category.icon)
        }
    }

    @Test
    fun coreEphemerisPlatformAdaptersAccessibleFromAppModule() {
        val cache = InMemoryLruChartCache<String, String>(4)
        cache.put("k1", "v1")
        assertEquals("v1", cache.get("k1"))
        val strings = DefaultEphemerisStringProvider()
        assertTrue(strings.getString(StringKey.PLANET_SUN).isNotBlank())
    }
}
