package com.spatialcoach.soundarchitecture.stage

import android.graphics.Bitmap
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.math.Color4

/**
 * 舞台贴图。
 *
 * 贴图上传会阻塞调用线程：SDK 在等运行时把纹理传上去，native 侧是等条件变量。
 * 叠合轨道有 28 个槽、每槽 7 个实体，逐个建材质会触发上百次上传，
 * 连续堵在主线程上会顶到 5 秒输入超时，冷启动直接被判 ANR 杀掉。
 *
 * 所以全场只上传一张白色贴图，颜色一律走材质基色；
 * 缺陷墙的裂纹不是纯色，单独一张。颜色清单见 [StagePalette]。
 */
object SolidTextures {

    /** 唯一的白贴图。颜色靠材质基色给。 */
    private val whiteTexture: TextureResource by lazy { createColor(0xFFFFFFFF.toInt(), 4) }

    /** 缺陷墙裂纹贴图，一张就够（裂纹色只跟给定色值有关）。 */
    val crackedTexture: TextureResource by lazy { createCracked(StagePalette.CRACKED, 32) }

    fun white(): TextureResource = whiteTexture

    /** 把 ARGB 拆成材质基色。 */
    fun color4(argb: Int): Color4 = Color4(
        ((argb shr 16) and 0xFF) / 255f,
        ((argb shr 8) and 0xFF) / 255f,
        (argb and 0xFF) / 255f,
        ((argb ushr 24) and 0xFF) / 255f,
    )

    private fun createColor(argb: Int, size: Int): TextureResource {
        val pixels = IntArray(size * size) { argb }
        val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        return TextureResource.create(bitmap)
    }

    /**
     * 在已有色值上叠加深色裂纹，用作缺陷墙破损外观。不引入新的主题色。
     */
    private fun createCracked(argb: Int, size: Int): TextureResource {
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

/**
 * 舞台用色。集中在这里，建场与运行时切换共用同一份清单，避免两边漂移。
 */
object StagePalette {
    val PICK_FOUNDATION: Int = 0xFFFFB15A.toInt()
    val PICK_WALL: Int = 0xFF7EC8FF.toInt()
    val PICK_ROOF: Int = 0xFFFF8FB8.toInt()

    val SOLID_FOUNDATION: Int = 0xE6C48A7A.toInt()
    val SOLID_WALL: Int = 0x99D4B483.toInt()
    val SOLID_ROOF: Int = 0xFF8A97AD.toInt()
    val ROD: Int = 0xFF8A97AD.toInt()

    val TARGET: Int = 0xFF7DCEA0.toInt()
    val CURRENT: Int = 0xFFE8C48A.toInt()
    val ERROR_STEM: Int = 0xCCE07A5F.toInt()
    val FLOOR: Int = 0xFF0B0E14.toInt()
    val BACKDROP: Int = 0xFF141A24.toInt()

    val PLATE_LIT_FOUNDATION: Int = 0xFFFFE2B8.toInt()
    val PLATE_LIT_WALL: Int = 0xFFE7F6FF.toInt()
    val PLATE_LIT_ROOF: Int = 0xFFFFD6E8.toInt()

    val PROBE: Int = 0xCCF3D5A0.toInt()
    val FAN: Int = 0xCC68C5D0.toInt()
    val RULER_HIT: Int = 0x11E8C48A.toInt()
    val CORRECTION_BEFORE: Int = 0x99D4B483.toInt()
    val CORRECTION_AFTER: Int = 0x997BA8B5.toInt()

    val OVERLAY_GLASS: Int = 0x9968C5D0.toInt()
    val OVERLAY_WIRE: Int = 0x66E8EEF4.toInt()
    val OVERLAY_DASH: Int = 0x5568C5D0.toInt()
    val OVERLAY_CHAMPAGNE: Int = 0xE6D4B483.toInt()
    val OVERLAY_GRID: Int = 0x332A3344.toInt()

    val CRACKED: Int = 0xCCE07A5F.toInt()
}
