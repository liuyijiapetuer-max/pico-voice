using UnityEngine;

/// <summary>
/// 房子挂在 XR Origin 下。地面 y = 0 是玩家脚下，不是世界原点。
/// 近侧留门洞和门框，人站在里面能看出自己在房间里。
/// 雾关掉：纵深由 SoundRoomSurface 着色器自己做空气透视。
/// </summary>
public static class HouseBuilder
{
    /// <summary>
    /// 眼睛在房子里的位置：门槛外 0.8 米。
    /// 放在门槛外是刻意的：门框内缘在 1.9 米以外才看得见，站在门槛上只能看到洞口，
    /// 路演第一句「眼前是门左框、门右框、门楣」才成立。
    /// </summary>
    public static readonly Vector3 EyeOffset = StageGeometry.Eye;

    public static readonly Color Stone = new Color(0.42f, 0.48f, 0.56f);
    public static readonly Color StoneDark = new Color(0.16f, 0.19f, 0.26f);

    /// <summary>墙面：比地面亮一档、比柱子暗一档。</summary>
    public static readonly Color Wall = new Color(0.19f, 0.22f, 0.28f);
    /// <summary>门框：暖铜色。全场唯一的暖色，专门做画面焦点。</summary>
    public static readonly Color Frame = new Color(0.40f, 0.31f, 0.20f);
    /// <summary>基座：房子下方那块深色底。</summary>
    public static readonly Color Base = new Color(0.06f, 0.07f, 0.10f);
    /// <summary>地面嵌条与门槛石。</summary>
    public static readonly Color Inlay = new Color(0.26f, 0.30f, 0.36f);
    /// <summary>门前平台。</summary>
    public static readonly Color Apron = new Color(0.11f, 0.13f, 0.18f);
    /// <summary>接地暗斑：假的接地阴影。</summary>
    public static readonly Color Contact = new Color(0.08f, 0.09f, 0.12f);
    /// <summary>归位插槽：构件离开后，原位露出来的那块暖色。</summary>
    public static readonly Color Socket = new Color(0.42f, 0.30f, 0.16f);

    public static readonly Color[] VoiceColors =
    {
        new Color(0.45f, 0.78f, 1f),
        new Color(1f, 0.68f, 0.32f),
        new Color(0.45f, 0.9f, 0.62f),
        new Color(1f, 0.5f, 0.74f)
    };

    public static Transform Build()
    {
        var room = new GameObject("房子").transform;
        RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Flat;
        RenderSettings.ambientLight = new Color(0.18f, 0.2f, 0.26f);
        RenderSettings.fog = false;

        // 基座：房子和门前平台下方一整块深色底，房子读成悬在暗处的建筑模型，而不是半截房间。
        Slab(room, "基座", new Vector3(0f, -0.16f, 1.4f), new Vector3(5.4f, 0.32f, 6.6f), Base, false);
        // 地板近边固定在 StageGeometry.FloorNearZ，门前平台接到那里。
        var floorDepth = 3.6f;
        var floorCenterZ = StageGeometry.FloorNearZ + floorDepth * 0.5f;
        Slab(room, "地面", new Vector3(0f, 0f, floorCenterZ), new Vector3(4.4f, 0.08f, floorDepth), StoneDark, false);
        // 门前平台：玩家站在门槛外，脚下要有地，不然人是浮在黑里。
        var apronDepth = StageGeometry.FloorNearZ - StageGeometry.ApronNearZ;
        var apronCenterZ = (StageGeometry.FloorNearZ + StageGeometry.ApronNearZ) * 0.5f;
        Slab(room, "外平台", new Vector3(0f, 0f, apronCenterZ), new Vector3(5.2f, 0.08f, apronDepth), Apron, false);
        // 地面嵌条：三纵三横。地面有了尺度，房子看起来像一张画出来的图纸。
        // 厚度 1 厘米，顶面刚好压在地板面上：滑动的地板件从上面过，不会穿模。
        for (var i = -1; i <= 1; i++)
        {
            Slab(room, "地面纵条" + i, new Vector3(i * 1.1f, 0.045f, floorCenterZ), new Vector3(0.06f, 0.01f, 3.4f), Inlay, false);
            Slab(room, "地面横条" + i, new Vector3(0f, 0.045f, floorCenterZ + i * 1.1f), new Vector3(4.2f, 0.01f, 0.06f), Inlay, false);
        }
        // 压边石：门口一道压边，给第一帧一条前景线。名字里不能带「门」，否则会被当成挡路构件。
        Slab(room, "压边石", new Vector3(0f, 0.09f, 0.92f), new Vector3(2.3f, 0.1f, 0.3f), Inlay, false);
        Slab(room, "后墙", new Vector3(0f, 1.45f, 4.35f), new Vector3(4.2f, 2.9f, 0.12f), Wall, true);
        Slab(room, "左壁", new Vector3(-2.05f, 1.45f, 2.8f), new Vector3(0.1f, 2.9f, 3.1f), Wall, true);
        Slab(room, "右壁", new Vector3(2.05f, 1.45f, 2.8f), new Vector3(0.1f, 2.9f, 3.1f), Wall, true);
        Slab(room, "门左框", new Vector3(-1.2f, 1.35f, StageGeometry.DoorZ), new Vector3(0.22f, 2.7f, 0.16f), Frame, true);
        Slab(room, "门右框", new Vector3(1.2f, 1.35f, StageGeometry.DoorZ), new Vector3(0.22f, 2.7f, 0.16f), Frame, true);
        Slab(room, "门楣", new Vector3(0f, 2.62f, StageGeometry.DoorZ), new Vector3(2.62f, 0.22f, 0.16f), Frame, true);
        Slab(room, "墙下层", new Vector3(-1.55f, 0.72f, 3.15f), new Vector3(0.18f, 0.42f, 1.5f), Stone, true);
        Slab(room, "墙上层", new Vector3(-1.55f, 2.05f, 3.15f), new Vector3(0.18f, 0.42f, 1.5f), Stone, true);
        for (var i = 0; i < 4; i++)
        {
            if (i == 1) continue;
            var x = -0.35f + i * 0.7f;
            Slab(room, "静柱" + i, new Vector3(x, 0.95f, 3.75f), new Vector3(0.16f, 1.9f, 0.16f), Stone, true);
            // 接地暗斑：假的接地阴影，柱子才不像浮在空中。
            Slab(room, "接地暗斑" + i, new Vector3(x, 0.045f, 3.75f), new Vector3(0.5f, 0.01f, 0.5f), Contact, false);
        }

        var sunGo = new GameObject("主光");
        sunGo.transform.SetParent(room, false);
        var sun = sunGo.AddComponent<Light>();
        sun.type = LightType.Directional;
        sun.color = new Color(0.9f, 0.94f, 1f);
        sun.intensity = 0.75f;
        sun.shadows = LightShadows.None;
        sunGo.transform.localRotation = Quaternion.Euler(50f, -24f, 0f);
        BuildSockets(room);
        return room;
    }

    /// <summary>
    /// 归位插槽：每个构件原位留一个略小的同形块。
    /// 构件在原位时它被整个包住看不见；构件一离开，原位就露出一块暖色空位，
    /// 评委一眼能看出「缺的是这一块」，不用靠声音猜。
    /// 插槽没有碰撞体，名字也不含挡路关键词，不会影响瞄准判定。
    /// </summary>
    static void BuildSockets(Transform room)
    {
        for (var i = 0; i < StageGeometry.Spots.Length; i++)
        {
            var spot = StageGeometry.Spots[i];
            Slab(room, "空位-" + spot.Name, spot.Home, spot.Scale * StageGeometry.SocketRatio, Socket, false);
        }
    }

    public static void AttachToOrigin(Transform room, Transform origin)
    {
        if (room == null || origin == null || room.parent == origin) return;
        room.SetParent(origin, true);
    }

    public static Transform FindOrigin(Camera cam)
    {
        if (cam == null) return null;
        var t = cam.transform;
        while (t != null)
        {
            var n = t.name;
            if (n.Contains("XR Origin") || n.Contains("XROrigin"))
                return t;
            t = t.parent;
        }
        return cam.transform.root;
    }

    /// <summary>眼睛在房子坐标 EyeOffset，地面在脚下 y = 0，视线朝房子的 +Z。</summary>
    public static void AlignToEyes(Transform room, Camera cam)
    {
        if (room == null || cam == null) return;
        var flat = cam.transform.forward;
        flat.y = 0f;
        if (flat.sqrMagnitude < 0.001f) flat = Vector3.forward;
        flat.Normalize();
        var worldRot = Quaternion.LookRotation(flat, Vector3.up);
        var worldPos = cam.transform.position - worldRot * EyeOffset;
        var parent = room.parent;
        room.SetParent(null, true);
        room.SetPositionAndRotation(worldPos, worldRot);
        if (parent != null) room.SetParent(parent, true);
    }

    public static MemberView MakeMember(
        Transform room,
        MemberKind kind,
        string name,
        string fault,
        Vector3 home,
        Vector3 scale,
        Vector3 away,
        Quaternion homeRot,
        Quaternion awayRot)
    {
        var go = GameObject.CreatePrimitive(PrimitiveType.Cube);
        go.name = name;
        go.transform.SetParent(room, false);
        go.transform.localPosition = home;
        go.transform.localRotation = homeRot;
        go.transform.localScale = scale;
        var shell = go.GetComponent<Renderer>();
        RoomMaterial.Paint(shell, Stone);
        var collider = go.GetComponent<Collider>();
        if (collider != null) Object.Destroy(collider);

        var src = go.AddComponent<AudioSource>();
        var lampGo = new GameObject("灯");
        lampGo.transform.SetParent(go.transform, false);
        var lamp = lampGo.AddComponent<Light>();
        lamp.type = LightType.Point;
        lamp.color = VoiceColors[(int)kind];
        lamp.range = 2.8f;
        lamp.intensity = 0.3f;
        lamp.shadows = LightShadows.None;

        var member = new MemberView
        {
            Kind = kind,
            Name = name,
            Fault = fault,
            Root = go.transform,
            Home = home,
            Away = away,
            HomeRot = homeRot,
            AwayRot = awayRot,
            Source = src,
            Shell = shell,
            Lamp = lamp,
            Label = null,
            Out = false,
            Block = new MaterialPropertyBlock()
        };
        AudioBank.Bind(member);
        return member;
    }

    public static bool Occluded(Vector3 from, Vector3 to)
    {
        var delta = to - from;
        var dist = delta.magnitude;
        if (dist < 0.2f) return false;
        var hits = Physics.RaycastAll(from, delta / dist, dist - 0.12f);
        for (var i = 0; i < hits.Length; i++)
        {
            var n = hits[i].collider != null ? hits[i].collider.name : "";
            if (n.Contains("墙") || n.Contains("壁") || n.Contains("门") || n.Contains("柱"))
                return true;
        }
        return false;
    }

    static void Slab(Transform room, string name, Vector3 local, Vector3 scale, Color color, bool occluder)
    {
        var go = GameObject.CreatePrimitive(PrimitiveType.Cube);
        go.name = name;
        go.transform.SetParent(room, false);
        go.transform.localPosition = local;
        go.transform.localScale = scale;
        RoomMaterial.Paint(go.GetComponent<Renderer>(), color);
        if (!occluder)
        {
            var collider = go.GetComponent<Collider>();
            if (collider != null) Object.Destroy(collider);
        }
    }
}
