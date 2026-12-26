package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("The Archivers Library", appName)
    }

    @Test
    fun `date utils formats and parses DD MM YYYY accurately`() {
        val day = DateUtils.toEpochDay(2026, 11, 17)
        assertEquals("17/11/2026", DateUtils.formatDdMmYyyy(day))
        assertEquals(day, DateUtils.parseDdMmYyyy("17/11/2026"))

        val leapDay = DateUtils.toEpochDay(2024, 2, 29)
        assertEquals("29/02/2024", DateUtils.formatDdMmYyyy(leapDay))
        assertNull(DateUtils.parseDdMmYyyy("29/02/2025"))

        val jan31 = DateUtils.toEpochDay(2026, 1, 31)
        val nextMonth = DateUtils.addMonths(jan31, 1)
        assertEquals("28/02/2026", DateUtils.formatDdMmYyyy(nextMonth))
    }

    @Test
    fun `currency utils formats Indian Rupees`() {
        assertEquals("₹1,500", CurrencyUtils.formatInr(1500.0))
        assertEquals("₹1,25,000", CurrencyUtils.formatInr(125000.0))
        assertEquals("₹0", CurrencyUtils.formatInr(0.0))
    }
}
