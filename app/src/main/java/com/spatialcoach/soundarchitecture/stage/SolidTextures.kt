package com.spatialcoach.soundarchitecture.stage

import android.graphics.Bitmap
import com.pico.spatial.core.ecs.resource.TextureResource

/** 纯色贴图。Unlit 材质用，避免再乘一层环境光。 */
object SolidTextures {
    fun color(argb: Int, size: Int = 16): TextureResource {
        val pixels = IntArray(size * size) { argb }
        val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return TextureResource.create(bitmap)
    }

    /**
     * 在已有色值上叠加深色裂纹，用作缺陷墙破损外观。不引入新的主题色。
     */
    fun cracked(argb: Int, size: Int = 32): TextureResource {
        val pixels = IntArray(size * size) { argb }
        val a = (argb ushr 24) and 0xFF
        val r = ((argb shr 16) and 0xFF) / 3
        val g = ((argb shr 8) and 0xFF) / 3
        val b = (argb and 0xFF) / 3
        val crack = (a shl 24) or (r shl 16) or (g shl 8) or b
        fun plot(x: Int, y: Int) {
            if (x in 0 until size && y in 0 until size) {
                pixels[y * size + x] = crack
                if (x + 1 < size) pixels[y * size + x + 1] = crack
            }
        }
        var x = 2
        var y = 3
        while (x < size - 1) {
            plot(x, y)
            y += if ((x * 7 + y) % 3 == 0) 1 else -1
            y = y.coerceIn(1, size - 2)
            x += 1
        }
        x = 1
        y = size / 2
        while (y < size - 1) {
            plot(x, y)
            x += if ((y * 5 + x) % 3 == 0) 1 else -1
            x = x.coerceIn(1, size - 2)
            y += 1
        }
        val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return TextureResource.create(bitmap)
    }
}
