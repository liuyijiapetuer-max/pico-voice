using System;
using UnityEngine;

/// <summary>
/// 房子的静态几何与站位。HouseBuilder 按这里的数造房子，StageGeometry.Check() 按同样的数自检。
///
/// 为什么要单独一份：门框能不能进画、四个构件够不够得着、名牌在不在视野里，
/// 这三件事以前只能靠戴上头显看。现在写成算式，改了参数就能在本机跑出结论。
///
/// 构件站位这份表是「期望值」。关卡脚本 BuildMembers() 里若改了站位，
/// 运行时自检会报漂移（见 StagePolish），以关卡脚本为准并回头改这里。
/// </summary>
public static class StageGeometry
{
    /// <summary>一个构件的期望站位。</summary>
    public struct Spot
    {
        public string Name;
        public Vector3 Home;
        public Vector3 Scale;
        public Vector3 Away;
    }

    // ── 站位 ────────────────────────────────────────────────
    /// <summary>眼睛在房子坐标里的位置：门槛外 0.8 米。</summary>
    public static readonly Vector3 Eye = new Vector3(0f, 1.6f, -0.8f);

    // ── 门 ──────────────────────────────────────────────────
    /// <summary>门框所在深度（门左框、门右框、门楣同一平面）。</summary>
    public const float DoorZ = 0.95f;
    /// <summary>门洞内缘半宽：门左框、门右框的内侧面。</summary>
    public const float DoorHalfWidth = 1.09f;
    /// <summary>门楣下沿高度。</summary>
    public const float DoorLintelY = 2.51f;

    // ── 地板 ────────────────────────────────────────────────
    /// <summary>房子内部地板的近边。</summary>
    public const float FloorNearZ = 0.9f;
    /// <summary>门前平台近边：玩家脚下这块。</summary>
    public const float ApronNearZ = -1.74f;

    // ── 视野 ────────────────────────────────────────────────
    /// <summary>垂直视场角。60 度在 1:1 的头显里是 tunnel vision。</summary>
    public const float FieldOfView = 72f;
    /// <summary>头显单眼宽高比约 1:1，水平视场按等于垂直算。</summary>
    public const float Aspect = 1f;

    // ── 说明面板 ────────────────────────────────────────────
    /// <summary>说明面板摆在眼前多远处。</summary>
    public const float PanelDistance = 2.3f;
    /// <summary>说明面板低于眼睛多少米。</summary>
    public const float PanelDrop = 0.45f;
    /// <summary>说明面板半宽（1500 像素 × 0.0011 缩放）。</summary>
    public const float PanelHalfWidth = 0.825f;

    // ── 名牌 ────────────────────────────────────────────────
    /// <summary>名牌浮在构件上方多少米。</summary>
    public const float TagGap = 0.28f;

    // ── 贴地构件 ────────────────────────────────────────────
    /// <summary>压边石顶面高度。</summary>
    public const float SillTopY = 0.14f;
    /// <summary>
    /// 贴地的构件名。这些不是挡路体：没有碰撞体，也不该被名字判定当成墙。
    /// 名字里一旦混进「墙、壁、门、柱」，瞄准会误判为被挡，声音也会被错误地闷掉。
    /// </summary>
    public static readonly string[] FlatNames =
    {
        "外平台", "压边石", "地面纵条", "地面横条", "接地暗斑", "基座",
        "空位-音高", "空位-节奏", "空位-音量", "空位-音色"
    };

    /// <summary>归位插槽相对构件的缩放比。小于 1 才被构件整个包住、平时看不见。</summary>
    public const float SocketRatio = 0.92f;

    /// <summary>一个轴对齐包围盒。</summary>
    public struct Box
    {
        public Vector3 Center;
        public Vector3 Size;

        public Box(Vector3 center, Vector3 size)
        {
            Center = center;
            Size = size;
        }
    }

    /// <summary>
    /// 挡路构件的包围盒。名字里带「墙、壁、门、柱」的都有碰撞体，
    /// 瞄准与闷声都按它们判定，所以「视线被它们挡住」必须在几何上算出来。
    /// </summary>
    public static readonly Box[] Occluders =
    {
        new Box(new Vector3(0f, 1.45f, 4.35f), new Vector3(4.2f, 2.9f, 0.12f)),      // 后墙
        new Box(new Vector3(-2.05f, 1.45f, 2.8f), new Vector3(0.1f, 2.9f, 3.1f)),      // 左壁
        new Box(new Vector3(2.05f, 1.45f, 2.8f), new Vector3(0.1f, 2.9f, 3.1f)),        // 右壁
        new Box(new Vector3(-1.2f, 1.35f, 0.95f), new Vector3(0.22f, 2.7f, 0.16f)),     // 门左框
        new Box(new Vector3(1.2f, 1.35f, 0.95f), new Vector3(0.22f, 2.7f, 0.16f)),      // 门右框
        new Box(new Vector3(0f, 2.62f, 0.95f), new Vector3(2.62f, 0.22f, 0.16f)),       // 门楣
        new Box(new Vector3(-1.55f, 0.72f, 3.15f), new Vector3(0.18f, 0.42f, 1.5f)),   // 墙下层
        new Box(new Vector3(-1.55f, 2.05f, 3.15f), new Vector3(0.18f, 0.42f, 1.5f)),   // 墙上层
        new Box(new Vector3(-0.35f, 0.95f, 3.75f), new Vector3(0.16f, 1.9f, 0.16f)),   // 静柱0
        new Box(new Vector3(1.05f, 0.95f, 3.75f), new Vector3(0.16f, 1.9f, 0.16f)),     // 静柱2
        new Box(new Vector3(1.75f, 0.95f, 3.75f), new Vector3(0.16f, 1.9f, 0.16f))     // 静柱3
    };

    /// <summary>遮挡体判定用的关键词，和 HouseBuilder.Occluded 保持一致。</summary>
    public static readonly string[] OccluderKeys = { "墙", "壁", "门", "柱" };

    /// <summary>四个构件的期望站位。</summary>
    public static readonly Spot[] Spots =
    {
        new Spot { Name = "音高", Home = new Vector3(-1.55f, 1.38f, 3.15f), Scale = new Vector3(0.22f, 0.46f, 1.5f), Away = new Vector3(-1.55f, 0.28f, 3.75f) },
        new Spot { Name = "节奏", Home = new Vector3(0.35f, 0.95f, 3.75f), Scale = new Vector3(0.2f, 1.9f, 0.2f), Away = new Vector3(1.15f, 0.95f, 2.55f) },
        new Spot { Name = "音量", Home = new Vector3(0.15f, 0.1f, 2.05f), Scale = new Vector3(1.5f, 0.1f, 1.15f), Away = new Vector3(0.95f, 0.1f, 2.05f) },
        new Spot { Name = "音色", Home = new Vector3(0f, 2.72f, 3.05f), Scale = new Vector3(3.3f, 0.1f, 2.2f), Away = new Vector3(0f, 3.05f, 2.7f) }
    };

    /// <summary>视锥在某个深度上的半宽（米）。</summary>
    public static float HalfWidthAt(float distance)
    {
        return distance * Tan(FieldOfView * 0.5f);
    }

    /// <summary>从眼睛看某个点的水平夹角（度）。</summary>
    public static float HorizontalAngle(Vector3 target)
    {
        var dx = target.x - Eye.x;
        var dz = target.z - Eye.z;
        if (Mathf.Abs(dz) < 1e-4f) return 90f;
        return Mathf.Abs(Mathf.Atan2(dx, dz) * Mathf.Rad2Deg);
    }

    /// <summary>从眼睛看某个点的俯仰角（度，正为高、负为低）。</summary>
    public static float PitchAngle(Vector3 target)
    {
        var dy = target.y - Eye.y;
        var flat = new Vector2(target.x - Eye.x, target.z - Eye.z).magnitude;
        if (flat < 1e-4f) return dy >= 0f ? 90f : -90f;
        return Mathf.Atan2(dy, flat) * Mathf.Rad2Deg;
    }

    /// <summary>视线穿过门平面时落在门洞内缘之内就通视。</summary>
    public static bool SightClearsDoor(Vector3 target)
    {
        var dz = target.z - Eye.z;
        if (dz <= 0f) return true;
        var t = (DoorZ - Eye.z) / dz;
        if (t < 0f || t > 1f) return true;
        var x = Eye.x + (target.x - Eye.x) * t;
        return Mathf.Abs(x) <= DoorHalfWidth;
    }

    /// <summary>视线是否被某个挡路构件挡住。判据与 HouseBuilder.Occluded 一致。</summary>
    public static bool SightBlocked(Vector3 target)
    {
        for (var i = 0; i < Occluders.Length; i++)
        {
            var o = Occluders[i];
            var min = o.Center - o.Size * 0.5f;
            var max = o.Center + o.Size * 0.5f;
            if (SegmentHitsBox(Eye, target, min, max)) return true;
        }
        return false;
    }

    /// <summary>线段是否穿过轴对齐盒子（slab 法）。</summary>
    static bool SegmentHitsBox(Vector3 from, Vector3 to, Vector3 min, Vector3 max)
    {
        var d = to - from;
        var tMin = 0f;
        var tMax = 1f;
        return Clip(d.x, from.x, min.x, max.x, ref tMin, ref tMax)
               && Clip(d.y, from.y, min.y, max.y, ref tMin, ref tMax)
               && Clip(d.z, from.z, min.z, max.z, ref tMin, ref tMax);
    }

    static bool Clip(float delta, float origin, float low, float high, ref float tMin, ref float tMax)
    {
        if (Mathf.Abs(delta) < 1e-6f) return origin >= low && origin <= high;
        var t1 = (low - origin) / delta;
        var t2 = (high - origin) / delta;
        if (t1 > t2)
        {
            var swap = t1;
            t1 = t2;
            t2 = swap;
        }
        if (t1 > tMin) tMin = t1;
        if (t2 < tMax) tMax = t2;
        return tMin <= tMax;
    }

    /// <summary>视线在门平面那个高度上的高度，用来确认不会被压边石挡。</summary>
    public static float SightHeightAtDoor(Vector3 target)
    {
        var dz = target.z - Eye.z;
        if (dz <= 0f) return Eye.y;
        var t = (DoorZ - Eye.z) / dz;
        return Eye.y + (target.y - Eye.y) * t;
    }

    /// <summary>说明面板在门洞视线锥内，不会被门框切掉。</summary>
    public static bool PanelInsideDoorCone()
    {
        var panelAngle = Mathf.Atan2(PanelHalfWidth, PanelDistance) * Mathf.Rad2Deg;
        var doorAngle = Mathf.Atan2(DoorHalfWidth, DoorZ - Eye.z) * Mathf.Rad2Deg;
        return panelAngle <= doorAngle;
    }

    /// <summary>自检。返回 null 表示通过，否则返回人话原因。</summary>
    public static string Check()
    {
        var doorDistance = DoorZ - Eye.z;
        if (doorDistance <= 0f) return "眼睛在门平面之后，门框不可能在眼前";

        var halfAtDoor = HalfWidthAt(doorDistance);
        if (DoorHalfWidth > halfAtDoor)
            return "门框内缘在视锥外：门在 " + Fmt(doorDistance) + " 米，半宽 " + Fmt(halfAtDoor)
                   + " 米 < 门洞半宽 " + Fmt(DoorHalfWidth) + " 米，路演第一句不成立";

        var lintelRise = DoorLintelY - Eye.y;
        if (lintelRise > halfAtDoor)
            return "门楣在视锥外：高出 " + Fmt(lintelRise) + " 米，视锥半高只有 " + Fmt(halfAtDoor) + " 米";

        var panelDropAngle = Mathf.Atan2(PanelDrop, PanelDistance) * Mathf.Rad2Deg;
        if (panelDropAngle > FieldOfView * 0.5f)
            return "说明面板低于视线 " + Fmt(panelDropAngle) + " 度，超出视锥";
        if (!PanelInsideDoorCone())
            return "说明面板比门洞宽，会被门框切掉";

        for (var i = 0; i < Spots.Length; i++)
        {
            var spot = Spots[i];
            var angle = HorizontalAngle(spot.Home);
            if (angle > AimResolver.MaxDegrees)
                return "「" + spot.Name + "」在 " + Fmt(angle) + " 度，超出瞄准阈值 "
                       + Fmt(AimResolver.MaxDegrees) + " 度，评委选不中";
            if (!SightClearsDoor(spot.Home))
                return "「" + spot.Name + "」的视线被门框挡住";

            var tag = spot.Home + Vector3.up * (spot.Scale.y * 0.5f + TagGap);
            var pitch = Mathf.Abs(PitchAngle(tag));
            if (pitch > FieldOfView * 0.5f)
                return "「" + spot.Name + "」的名牌俯仰 " + Fmt(pitch) + " 度，在视锥外看不到名字";
        }

        if (ApronNearZ > Eye.z) return "外平台没有延伸到眼睛脚下，人会浮在黑里";
        if (FloorNearZ <= Eye.z) return "地板没有延伸到眼睛位置，房间内部起点不对";

        var lowest = float.MaxValue;
        for (var i = 0; i < Spots.Length; i++)
        {
            var height = SightHeightAtDoor(Spots[i].Home);
            if (height < lowest) lowest = height;
        }
        if (lowest <= SillTopY)
            return "压边石挡视线：最低的一条视线在门平面只有 " + Fmt(lowest)
                   + " 米，压边石顶面 " + Fmt(SillTopY) + " 米";

        for (var i = 0; i < FlatNames.Length; i++)
        {
            var name = FlatNames[i];
            for (var k = 0; k < OccluderKeys.Length; k++)
            {
                if (name.IndexOf(OccluderKeys[k], StringComparison.Ordinal) < 0) continue;
                return "贴地构件「" + name + "」名字里带「" + OccluderKeys[k]
                       + "」，会被当成挡路构件，瞄准会误判为被挡";
            }
        }

        for (var i = 0; i < Spots.Length; i++)
        {
            var spot = Spots[i];
            var socket = spot.Scale * SocketRatio;
            if (socket.x >= spot.Scale.x || socket.y >= spot.Scale.y || socket.z >= spot.Scale.z)
                return "「" + spot.Name + "」的归位插槽不比构件小，构件在原位时插槽会露在外面";
        }

        for (var i = 0; i < Spots.Length; i++)
        {
            var spot = Spots[i];
            if (SightBlocked(spot.Home))
                return "「" + spot.Name + "」在原位就被挡路构件挡住了，玩家看不见它";
            if (SightBlocked(spot.Away))
                return "「" + spot.Name + "」离开原位后被挡住了：玩家看不见也瞄不到，这一关过不去";
            var awayAngle = HorizontalAngle(spot.Away);
            if (awayAngle > AimResolver.MaxDegrees)
                return "「" + spot.Name + "」离开原位后在 " + Fmt(awayAngle) + " 度，超出瞄准阈值 "
                       + Fmt(AimResolver.MaxDegrees) + " 度，玩家瞄不到";
        }

        return null;
    }

    /// <summary>把关键几何算一遍，输出人能读的数。验收和评审都用这一份。</summary>
    public static string Report()
    {
        var sb = new System.Text.StringBuilder();
        var doorDistance = DoorZ - Eye.z;
        var halfAtDoor = HalfWidthAt(doorDistance);
        sb.Append("站位：眼睛 (").Append(Fmt(Eye.x)).Append(", ").Append(Fmt(Eye.y)).Append(", ")
            .Append(Fmt(Eye.z)).Append(")，门框在 z=").Append(Fmt(DoorZ))
            .Append("，距眼 ").Append(Fmt(doorDistance)).Append(" 米\n");
        sb.Append("视野：垂直 FOV ").Append(Fmt(FieldOfView)).Append(" 度；门平面视锥半宽 ")
            .Append(Fmt(halfAtDoor)).Append(" 米，门洞半宽 ").Append(Fmt(DoorHalfWidth))
            .Append(" 米 → 门框内缘").Append(DoorHalfWidth <= halfAtDoor ? "在视野内" : "在视野外").Append("\n");
        sb.Append("门楣：高出视线 ").Append(Fmt(DoorLintelY - Eye.y)).Append(" 米，视锥半高 ")
            .Append(Fmt(halfAtDoor)).Append(" 米\n");
        sb.Append("说明面板：眼前 ").Append(Fmt(PanelDistance)).Append(" 米、低 ")
            .Append(Fmt(PanelDrop)).Append(" 米（").Append(Fmt(Mathf.Atan2(PanelDrop, PanelDistance) * Mathf.Rad2Deg))
            .Append(" 度）").Append(PanelInsideDoorCone() ? "，在门洞锥内" : "，会被门框切掉").Append("\n");
        for (var i = 0; i < Spots.Length; i++)
        {
            var spot = Spots[i];
            var tag = spot.Home + Vector3.up * (spot.Scale.y * 0.5f + TagGap);
            sb.Append("构件 ").Append(spot.Name).Append("：水平 ").Append(Fmt(HorizontalAngle(spot.Home)))
                .Append(" 度（阈值 ").Append(Fmt(AimResolver.MaxDegrees)).Append("），名牌俯仰 ")
                .Append(Fmt(PitchAngle(tag))).Append(" 度，视线")
                .Append(SightClearsDoor(spot.Home) ? "穿过门洞" : "被门框挡住").Append("\n");
        }
        return sb.ToString();
    }

    static float Tan(float degrees)
    {
        return (float)Math.Tan(degrees * Mathf.Deg2Rad);
    }

    static string Fmt(float value)
    {
        return value.ToString("0.##");
    }
}
