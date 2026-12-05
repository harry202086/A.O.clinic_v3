package com.aoclinic.app.domain.model

import com.aoclinic.app.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PriceCatalogStringsTest {
    private fun ctx() = RuntimeEnvironment.getApplication()

    @Test
    fun englishLabelsComeFromResources() {
        assertEquals("Arch", ctx().getString(R.string.pc_dim_arch))
        assertEquals("Upper", ctx().getString(R.string.pc_val_arch_upper))
    }

    @Test
    @Config(qualifiers = "ar")
    fun arabicLabelsComeFromResources() {
        assertEquals("القوس", ctx().getString(R.string.pc_dim_arch))
        assertEquals("علوي", ctx().getString(R.string.pc_val_arch_upper))
    }
}
