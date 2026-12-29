package com.lightmeter.app.filmpreview

import java.math.BigDecimal

internal data class FilmAdvice(val title: String, val action: String)

internal fun filmAdvice(code: PreviewAdviceCode?, flash: FlashProfile?): FilmAdvice {
    fun metres(value: Double) = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    return when (code) {
        PreviewAdviceCode.SUITABLE -> FilmAdvice("可以直接拍！", "现在的光线很适合这卷胶片")
        PreviewAdviceCode.USE_FLASH -> if (flash != null) {
            val min = metres(flash.effectiveDistanceMinMeters)
            val max = metres(flash.effectiveDistanceMaxMeters)
            FilmAdvice("记得开闪光灯！", "让主体离相机约 $min–$max 米")
        } else {
            FilmAdvice("光线不够哦", "找个更亮的位置再试拍")
        }
        PreviewAdviceCode.AMBIENT_TOO_DARK -> FilmAdvice("有点暗哦", "靠近窗边，或给主体补点光")
        PreviewAdviceCode.SEEK_SHADE -> FilmAdvice("阳光太强啦", "去阴影里试拍，保留亮部细节")
        PreviewAdviceCode.AMBIENT_TOO_BRIGHT -> FilmAdvice("有点亮哦", "避开直射光再试拍")
        PreviewAdviceCode.UNAVAILABLE, null -> FilmAdvice("还看不准光线", "稳住手机，换个角度再试试")
    }
}
