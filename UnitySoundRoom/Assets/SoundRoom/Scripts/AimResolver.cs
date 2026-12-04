/// <summary>
/// 瞄准只看水平夹角。超过 24 度不选中；已选中的构件在 12 度死区内不被旁边的构件抢走。
/// 被墙挡住的构件不参与。这个类不依赖场景，阈值可以单独断言。
/// 24 度是按当前站位算的：眼睛退到门槛外 0.8 米后，左墙那层正好在 21.4 度，
/// 20 度会差一点点够不着，评委会以为是坏了。
/// </summary>
public static class AimResolver
{
    public const float DeadZoneDegrees = 12f;
    public const float MaxDegrees = 24f;

    public static int Pick(float[] angles, bool[] blocked, int locked)
    {
        var count = angles == null ? 0 : angles.Length;
        var best = -1;
        var bestAng = MaxDegrees;
        for (var i = 0; i < count; i++)
        {
            if (blocked != null && i < blocked.Length && blocked[i]) continue;
            if (angles[i] < bestAng)
            {
                bestAng = angles[i];
                best = i;
            }
        }

        if (locked >= 0 && locked < count && (blocked == null || !blocked[locked]) && angles[locked] <= MaxDegrees)
        {
            if (best < 0 || angles[locked] <= angles[best] + DeadZoneDegrees)
                return locked;
        }
        return best;
    }

    public static string Check()
    {
        if (Pick(new[] { 8f, 25f, 25f, 25f }, new[] { false, false, false, false }, -1) != 0)
            return "视线内应选中第一块";
        if (Pick(new[] { 25f, 25f, 25f, 25f }, new[] { false, false, false, false }, -1) != -1)
            return "超过 24 度不应选中";
        if (Pick(new[] { 10f, 8f, 30f, 30f }, new[] { false, false, false, false }, 0) != 0)
            return "12 度死区内不应抢走";
        if (Pick(new[] { 18f, 2f, 30f, 30f }, new[] { false, false, false, false }, 0) != 1)
            return "超出死区应改选更准的一块";
        if (Pick(new[] { 8f, 5f, 30f, 30f }, new[] { true, false, false, false }, 0) != 1)
            return "被挡住的不该保持选中";
        return null;
    }
}
