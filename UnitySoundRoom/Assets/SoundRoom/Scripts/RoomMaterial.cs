using UnityEngine;

/// <summary>
/// 全屋共用一份不透明材质资产。颜色走 MaterialPropertyBlock，不每帧改材质。
/// 找不到资产时只回退到本着色器或 URP Unlit，不用 Sprites/Default。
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

    static Material Shared()
    {
        if (shared != null) return shared;
        shared = Resources.Load<Material>("SoundRoomUnlit");
        if (shared != null) return shared;
        var shader = Shader.Find("SoundRoom/Unlit")
                     ?? Shader.Find("Universal Render Pipeline/Unlit");
        if (shader == null) return null;
        shared = new Material(shader);
        shared.SetColor(BaseColorId, Color.white);
        return shared;
    }
}
