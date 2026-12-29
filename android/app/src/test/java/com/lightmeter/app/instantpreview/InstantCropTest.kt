package com.lightmeter.app.instantpreview

import org.junit.Assert.assertEquals
import org.junit.Test

class InstantCropTest {
    @Test
    fun centeredCropPreservesOpening() {
        assertEquals(InstantCrop(0, 0, 920, 1240), instantCrop(920, 1240))
        assertEquals(InstantCrop(40, 0, 960, 1240), instantCrop(1000, 1240))
        assertEquals(InstantCrop(0, 180, 920, 1420), instantCrop(920, 1600))
    }
}
