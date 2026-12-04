package com.spatialcoach.soundarchitecture.stage

import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import java.util.concurrent.ConcurrentHashMap

/**
 * 舞台材质缓存。
 *
 * 同一份配置只建一次材质，实体再多也不会成倍增加上传。
 * 需要在运行时改颜色的材质（层牌、频带）不共享，各自一份。
 */
object StageMaterials {
    private val cache = ConcurrentHashMap<String, UnlitMaterial>()

    /** 不透明纯色。culling 传 null 表示沿用 SDK 默认。 */
    fun opaque(
        argb: Int,
        culling: MaterialCullingMode? = null,
    ): UnlitMaterial = cached("o${argb}_${culling?.name ?: "default"}") {
        UnlitMaterial.create().apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(argb))
            if (culling != null) setCullingMode(culling)
        }
    }

    /** 半透明纯色。 */
    fun glass(
        argb: Int,
        opacity: Float,
        culling: MaterialCullingMode = MaterialCullingMode.NONE,
    ): UnlitMaterial = cached("g${argb}_${opacity}_${culling.name}") {
        UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(argb))
            setCullingMode(culling)
            setOpacity(opacity)
        }
    }

    private inline fun cached(key: String, create: () -> UnlitMaterial): UnlitMaterial {
        cache[key]?.let { return it }
        val created = create()
        return cache.putIfAbsent(key, created) ?: created
    }
}
