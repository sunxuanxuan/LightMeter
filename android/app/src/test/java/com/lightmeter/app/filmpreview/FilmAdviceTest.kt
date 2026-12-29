package com.lightmeter.app.filmpreview

import org.junit.Assert.*
import org.junit.Test

class FilmAdviceTest {
    private fun advice(id: String, delta: Double): FilmAdvice {
        val camera = requireNotNull(BuiltInDisposableCameraRepository.find(id))
        val scene = FilmPreviewEngine.presetEv100(camera) + delta
        return filmAdvice(FilmPreviewEngine.evaluate(scene, camera).adviceCode, camera.flash)
    }

    @Test
    fun flashRangeMatchesTheSelectedCamera() {
        assertTrue(advice("kodak-power-flash-800", -3.0).action.contains("1.2–3.5 米"))
        assertTrue(advice("fujifilm-quicksnap-flash-400", -3.0).action.contains("1–3 米"))
    }

    @Test
    fun cameraWithoutFlashSuggestsAddingLight() {
        val suggestion = advice("kodak-ec35-reusable", -3.0)
        assertFalse(suggestion.title.contains("闪光灯"))
        assertTrue(suggestion.action.contains("补点光"))
    }

    @Test
    fun distinguishesBrightNormalAndMissingReadings() {
        val camera = "kodak-power-flash-800"
        assertTrue(advice(camera, 3.0).action.contains("阴影"))
        assertTrue(advice(camera, 0.0).title.contains("直接拍"))
        assertEquals(filmAdvice(null, null), filmAdvice(PreviewAdviceCode.UNAVAILABLE, null))
        assertFalse(filmAdvice(null, null).title.contains("直接拍"))
    }
}
