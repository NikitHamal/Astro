package com.jyotish.sakha.core.common

import com.jyotish.sakha.util.TimezoneSanitizer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@DisplayName(":core:common pure-JVM unit tests")
class CoreCommonTest {

    @Nested
    @DisplayName("TimezoneSanitizer")
    inner class TimezoneSanitizerTests {

        @ParameterizedTest
        @CsvSource(
            "Asia/Kathmandu, Asia/Kathmandu",
            "Asia/Katmandu, Asia/Kathmandu",
            "ASIA/CALCUTTA, Asia/Kolkata",
            "Asia/Saigon, Asia/Ho_Chi_Minh",
            "Europe/Kiev, Europe/Kyiv",
            "US/Eastern, America/New_York",
            "US/Pacific, America/Los_Angeles",
            "UTC, UTC",
            "'  Asia/Tokyo  ', Asia/Tokyo",
            "'Kathmandu (Asia/Kathmandu)', Asia/Kathmandu"
        )
        fun `resolves standard, legacy, and wrapped IANA zone IDs`(raw: String, expectedId: String) {
            assertEquals(expectedId, TimezoneSanitizer.normalizeTimezoneId(raw))
            assertEquals(ZoneId.of(expectedId), TimezoneSanitizer.resolveZoneId(raw))
        }

        @ParameterizedTest
        @CsvSource(
            "UTC+05:45, +05:45",
            "GMT+0530, +05:30",
            "+5:30, +05:30",
            "-0400, -04:00",
            "+5, +05:00",
            "-8, -08:00",
            "5.75, +05:45",
            "-5.5, -05:30",
            "'Nepal (UTC+05:45)', +05:45"
        )
        fun `resolves offset strings and decimal hour offsets`(raw: String, expectedOffset: String) {
            val resolved = TimezoneSanitizer.resolveZoneId(raw)
            assertEquals(
                ZoneOffset.of(expectedOffset),
                resolved.rules.getOffset(java.time.Instant.EPOCH)
            )
        }

        @ParameterizedTest
        @ValueSource(strings = ["", "   ", "Not/A_Zone", "INVALID_TZ", "+25:99"])
        fun `returns null and throws for invalid timezones`(invalid: String) {
            assertNull(TimezoneSanitizer.resolveZoneIdOrNull(invalid))
            assertThrows(IllegalArgumentException::class.java) {
                TimezoneSanitizer.resolveZoneId(invalid)
            }
        }

        @Test
        fun `null timezone returns null from resolveZoneIdOrNull`() {
            assertNull(TimezoneSanitizer.resolveZoneIdOrNull(null))
        }
    }

    @Nested
    @DisplayName("BikramSambatConverter")
    inner class BikramSambatConverterTests {

        @ParameterizedTest
        @CsvSource(
            "2000, 1, 1",
            "1990, 5, 15",
            "2024, 4, 13",
            "2024, 4, 14",
            "2025, 12, 31",
            "1950, 8, 20"
        )
        fun `round-trips Gregorian AD dates through BS and back losslessly`(year: Int, month: Int, day: Int) {
            val ad = LocalDate.of(year, month, day)
            val bs = BikramSambatConverter.toBS(ad)
            assertNotNull(bs, "Expected BS date for $ad")
            assertTrue(bs!!.isValid)
            val roundTripped = BikramSambatConverter.toAD(bs)
            assertEquals(ad, roundTripped)
        }

        @Test
        fun `property check - consecutive AD dates map to strictly increasing BS dates`() {
            var previousBs: BikramSambatConverter.BSDate? = null
            val start = LocalDate.of(2020, 1, 1)
            for (offset in 0L..730L) {
                val ad = start.plusDays(offset)
                val bs = BikramSambatConverter.toBS(ad)
                assertNotNull(bs)
                if (previousBs != null) {
                    assertTrue(bs!! > previousBs, "Expected $bs > $previousBs for $ad")
                    assertEquals(1L, BikramSambatConverter.daysBetween(previousBs, bs))
                }
                previousBs = bs
            }
        }

        @Test
        fun `formats BS dates in English and Nepali and supports calendar arithmetic`() {
            val bs = BikramSambatConverter.BSDate(2081, 1, 1)
            assertTrue(bs.isValid)
            assertEquals(BikramSambatConverter.BSMonth.BAISHAKH, bs.bsMonth)
            assertNotNull(bs.weekday)
            assertEquals("1 Baishakh, 2081", bs.format(Language.ENGLISH))
            assertTrue(bs.format(Language.NEPALI).contains("बैशाख"))
            assertTrue(bs.formatWithWeekday(Language.ENGLISH).contains("2081"))
            assertTrue(bs.formatWithWeekday(Language.NEPALI).contains("बैशाख"))
            assertEquals("2081-01-01", bs.formatShort(Language.ENGLISH))
            assertEquals("2081-01-01", bs.formatISO())
            assertEquals("2081-01-01 BS", bs.toString())
            assertEquals("Baishakh 2081", bs.formatMonthYear(Language.ENGLISH))
            assertTrue(bs.formatMonthYear(Language.NEPALI).contains("बैशाख"))

            assertEquals(bs, BikramSambatConverter.addDays(BikramSambatConverter.addDays(bs, 45)!!, -45))
            assertEquals(BikramSambatConverter.BSDate(2082, 1, 1), BikramSambatConverter.addMonths(bs, 12))
            assertEquals(BikramSambatConverter.BSDate(2081, 1, 1), BikramSambatConverter.addMonths(bs, 0))
            assertEquals(BikramSambatConverter.BSDate(2083, 1, 1), BikramSambatConverter.addYears(bs, 2))
            assertEquals(2081 to 2, BikramSambatConverter.getNextMonth(2081, 1))
            assertEquals(2082 to 1, BikramSambatConverter.getNextMonth(2081, 12))
            assertEquals(2080 to 12, BikramSambatConverter.getPreviousMonth(2081, 1))
            assertEquals(2081 to 11, BikramSambatConverter.getPreviousMonth(2081, 12))
            assertEquals(bs, BikramSambatConverter.getStartOfMonth(2081, 1))
            assertNotNull(BikramSambatConverter.getEndOfMonth(2081, 1))
            assertEquals(bs, BikramSambatConverter.getStartOfYear(2081))
            assertNotNull(BikramSambatConverter.getEndOfYear(2081))
            assertEquals(1, BikramSambatConverter.getDayOfYear(bs))
            assertEquals(bs, BikramSambatConverter.fromDayOfYear(2081, 1))
            assertEquals(20, BikramSambatConverter.calculateAge(
                BikramSambatConverter.BSDate(2060, 5, 10),
                BikramSambatConverter.BSDate(2081, 5, 9)
            ))
            assertEquals(21, BikramSambatConverter.calculateAge(
                BikramSambatConverter.BSDate(2060, 5, 10),
                BikramSambatConverter.BSDate(2081, 5, 10)
            ))
            assertTrue(BikramSambatConverter.getDaysForMonth(2081, 1).last in 28..32)
            assertFalse(BikramSambatConverter.isLeapYear(1000))
        }

        @ParameterizedTest
        @EnumSource(DayOfWeek::class)
        fun `maps every Java DayOfWeek to BSWeekday`(dow: DayOfWeek) {
            val weekday = BikramSambatConverter.BSWeekday.fromJavaDayOfWeek(dow)
            assertEquals(weekday, BikramSambatConverter.BSWeekday.fromIndex(weekday.dayIndex))
            assertTrue(weekday.getName(Language.ENGLISH).isNotBlank())
            assertTrue(weekday.getName(Language.ENGLISH, short = true).isNotBlank())
            assertTrue(weekday.getName(Language.NEPALI).isNotBlank())
            assertTrue(weekday.getName(Language.NEPALI, short = true).isNotBlank())
        }

        @ParameterizedTest
        @EnumSource(BikramSambatConverter.BSMonth::class)
        fun `maps every BSMonth by index and language`(month: BikramSambatConverter.BSMonth) {
            assertEquals(month, BikramSambatConverter.BSMonth.fromIndex(month.index))
            assertTrue(month.getName(Language.ENGLISH).isNotBlank())
            assertTrue(month.getName(Language.NEPALI).isNotBlank())
        }
    }

    @Nested
    @DisplayName("Language, DateSystem, StringResources, and CommonLocalizationHelpers")
    inner class LocalizationTests {

        @Test
        fun `Language and DateSystem resolve codes case-insensitively with defaults`() {
            assertEquals(Language.ENGLISH, Language.fromCode("en"))
            assertEquals(Language.NEPALI, Language.fromCode("NE"))
            assertEquals(Language.DEFAULT, Language.fromCode("unknown"))

            assertEquals(DateSystem.AD, DateSystem.fromCode("AD"))
            assertEquals(DateSystem.BS, DateSystem.fromCode("bs"))
            assertEquals(DateSystem.DEFAULT, DateSystem.fromCode("other"))
            assertTrue(DateSystem.AD.getDisplayName(Language.ENGLISH).contains("AD"))
            assertTrue(DateSystem.BS.getDisplayName(Language.NEPALI).isNotBlank())
        }

        @Test
        fun `StringResources resolves plain, positional, and format-specifier strings`() {
            val positionalKey = object : StringKeyInterface {
                override val en: String = "Planet {0} in house {1} (100%)"
                override val ne: String = "ग्रह {0} भाव {1} मा (100%)"
            }
            assertEquals(
                "Planet Sun in house 1 (100%)",
                StringResources.get(positionalKey, Language.ENGLISH, "Sun", 1)
            )
            assertEquals(
                "ग्रह सूर्य भाव 1 मा (100%)",
                StringResources.get(positionalKey, Language.NEPALI, "सूर्य", 1)
            )

            val printfKey = object : StringKeyInterface {
                override val en: String = "Score: %d/%d"
                override val ne: String = "अंक: %d/%d"
            }
            assertEquals("Score: 28/36", StringResources.get(printfKey, Language.ENGLISH, 28, 36))
            assertEquals("अंक: 28/36", StringResources.get(printfKey, Language.NEPALI, 28, 36))

            val brokenFormatKey = object : StringKeyInterface {
                override val en: String = "Bad %d"
                override val ne: String = "Bad %d"
            }
            assertEquals("Bad %d", StringResources.get(brokenFormatKey, Language.ENGLISH, "not-an-int"))
        }

        @ParameterizedTest
        @ValueSource(ints = [1, 2, 3, 4, 5, 6, 7, 0, 99])
        fun `getDayName returns non-blank localized names for all days and fallback`(dayOfWeek: Int) {
            assertTrue(getDayName(dayOfWeek, Language.ENGLISH).isNotBlank())
            assertTrue(getDayName(dayOfWeek, Language.NEPALI).isNotBlank())
        }
    }
}
