using UnityEngine;

/// <summary>
/// 全屋共用一份不透明材质资产。颜色走 MaterialPropertyBlock，不每帧改材质。
/// 优先用带光照的 SoundRoomSurface：Unlit 版本没有主光、没有边缘光、没有纵深，
/// 房子会塌成一堆彩色方块。找不到新材质时退回 Unlit，再用 URP Unlit 兜底。
/// 不用 Sprites/Default。
/// </summary>
public static class RoomMaterial
{
    static Material shared;
    static readonly int BaseColorId = Shader.PropertyToID("_BaseColor");

    public static void Paint(Renderer renderer, Color color)
    {
        if (renderer == null) return;
        renderer.sharedMaterial = Shared();
        var block = new MaterialPropertyBlock();
        renderer.GetPropertyBlock(block);
        block.SetColor(BaseColorId, color);
        renderer.SetPropertyBlock(block);
    }

    public static void Tint(Renderer renderer, MaterialPropertyBlock block, Color color)
    {
        if (renderer == null) return;
        if (renderer.sharedMaterial == null)
            renderer.sharedMaterial = Shared();
        if (block == null) block = new MaterialPropertyBlock();
        block.SetColor(BaseColorId, color);
        renderer.SetPropertyBlock(block);
    }

    /// <summary>全屋共用的那一份材质资产。演出修正器要改全屋明暗时用这个。</summary>
    public static Material Shared()
    {
        if (shared != null) return shared;

        var surface = Resources.Load<Material>("SoundRoomSurface");
        if (surface != null)
        {
            shared = surface;
            return shared;
        }

        var unlit = Resources.Load<Material>("SoundRoomUnlit");
        if (unlit != null)
        {
            shared = unlit;
            return shared;
        }

        var shader = Shader.Find("SoundRoom/Unlit")
                     ?? Shader.Find("Universal Render Pipeline/Unlit");
        if (shader == null) return null;
        shared = new Material(shader);
        shared.SetColor(BaseColorId, Color.white);
        return shared;
    }
}
