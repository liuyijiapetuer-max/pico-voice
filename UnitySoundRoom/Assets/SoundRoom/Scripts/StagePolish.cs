using System;
using UnityEngine;
using UnityEngine.UI;

/// <summary>
/// 演出修正器：把「戴上头显就露馅」的硬伤在运行时补掉，不依赖关卡脚本的调用顺序。
///
/// 1. 视野：60 度垂直 FOV 在 1:1 的头显里是明显 tunnel vision，房间会缩在屏幕中央一小块。
///    72 度接近 PICO 4 的原生视场，门框也才能进画。
/// 2. 说明面板：原来摆在视线下方 31 度，要低头才看得见。
///    HudPresenter 里面板和名牌的朝向都是反的 180 度（LookRotation 传了「物件减眼睛」），
///    UI 默认 Cull Off，从背后看字是镜像的，评委读到的每个字都是反的。
///    这里每帧把朝向改对，并关掉自带 billboard 的组件，避免两个 LateUpdate 抢同一个旋转。
/// 3. 构件名牌：原来一律浮在构件正上方 0.48 米。地板和屋顶那两块会飘到视野外，
///    评委根本看不到「音量」「音色」这两个名字。
/// 4. 全屋明暗：缺一块就暗，四块都归位就亮。整套材质共用一份资产，改一处全屋生效。
///
/// 这个类只读场景，不改关卡逻辑；关卡脚本若自己接管了这些对象，以关卡脚本为准。
/// 放在独立文件里，是为了不去改 HudPresenter.cs——那个文件工程线正在动。
/// </summary>
public sealed class StagePolish : MonoBehaviour
{
    const string RoomName = "房子";
    const string PanelName = "说明";
    const string TagName = "标签";

    /// <summary>四块都在原位时的环境光。</summary>
    const float AmbientWhole = 0.30f;
    /// <summary>缺一块时的环境光。房子暗下来，评委立刻知道它没合上。</summary>
    const float AmbientBroken = 0.20f;
    /// <summary>算不算离开原位的距离阈值。</summary>
    const float OutThreshold = 0.05f;

    static readonly int AmbientId = Shader.PropertyToID("_Ambient");

    bool panelPlaced;
    bool announced;
    bool driftChecked;
    int lastMissing = -1;

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void Boot()
    {
        var go = new GameObject("演出修正");
        go.AddComponent<StagePolish>();
    }

    void LateUpdate()
    {
        var cam = Camera.main;
        if (cam == null) return;

        if (Mathf.Abs(cam.fieldOfView - StageGeometry.FieldOfView) > 0.01f)
            cam.fieldOfView = StageGeometry.FieldOfView;

        var room = GameObject.Find(RoomName);
        if (room == null) return;
        var roomT = room.transform;
        var eye = cam.transform.position;

        PlacePanel(roomT, eye);
        PlaceTags(roomT, eye);
        UpdateRoomMood(roomT);

        if (!announced)
        {
            announced = true;
            Debug.Log("声之建筑 演出修正已接管：FOV " + StageGeometry.FieldOfView
                      + "，说明面板与构件名牌已正对眼睛；着色器=" + ShaderName()
                      + "；眼睛在房子坐标 " + roomT.InverseTransformPoint(eye).x.ToString("0.##")
                      + ", " + roomT.InverseTransformPoint(eye).y.ToString("0.##")
                      + ", " + roomT.InverseTransformPoint(eye).z.ToString("0.##"));
        }

        if (!driftChecked)
        {
            driftChecked = true;
            ReportDrift(roomT);
        }
    }

    /// <summary>说明面板：搬到眼前视线下方 11 度左右，正面对着眼睛。</summary>
    void PlacePanel(Transform room, Vector3 eye)
    {
        var panel = room.Find(PanelName);
        if (panel == null) return;
        if (!panelPlaced)
        {
            var eyeLocal = room.InverseTransformPoint(eye);
            panel.localPosition = eyeLocal
                                  + new Vector3(0f, -StageGeometry.PanelDrop, StageGeometry.PanelDistance);
            panelPlaced = true;
        }
        FaceEye(panel, eye);
    }

    /// <summary>构件名牌：按构件自身高度浮在它上方，正面对着眼睛。</summary>
    void PlaceTags(Transform room, Vector3 eye)
    {
        for (var i = 0; i < room.childCount; i++)
        {
            var tag = room.GetChild(i);
            if (tag.name != TagName) continue;
            var label = tag.GetComponentInChildren<Text>();
            if (label == null || string.IsNullOrEmpty(label.text)) continue;
            var member = FindMember(room, label.text);
            if (member == null) continue;
            var half = member.localScale.y * 0.5f;
            tag.position = member.position + Vector3.up * (half + StageGeometry.TagGap);
            FaceEye(tag, eye);
            SilenceBillboard(tag);
        }
    }

    /// <summary>
    /// 全屋明暗跟着完整度走：缺一块就暗一点，四块都归位就亮起来。
    /// 缺几块每次变化都报一行日志，装机后看日志就能确认进度，不用盯画面。
    /// </summary>
    void UpdateRoomMood(Transform room)
    {
        var missing = 0;
        for (var i = 0; i < StageGeometry.Spots.Length; i++)
        {
            var spot = StageGeometry.Spots[i];
            var member = FindMember(room, spot.Name);
            if (member == null) continue;
            var local = room.InverseTransformPoint(member.position);
            if (Vector3.Distance(local, spot.Home) > OutThreshold) missing++;
        }

        if (missing != lastMissing)
        {
            lastMissing = missing;
            Debug.Log("声之建筑 房子完整度：缺 " + missing + " 块");
        }

        var material = RoomMaterial.Shared();
        if (material == null) return;
        var target = missing > 0 ? AmbientBroken : AmbientWhole;
        var current = material.GetFloat(AmbientId);
        material.SetFloat(AmbientId, Mathf.Lerp(current, target, Time.deltaTime * 2f));
    }

    static Transform FindMember(Transform room, string memberName)
    {
        for (var i = 0; i < room.childCount; i++)
        {
            var child = room.GetChild(i);
            if (child.name != memberName) continue;
            if (child.GetComponent<AudioSource>() == null) continue;
            return child;
        }
        return null;
    }

    static void FaceEye(Transform target, Vector3 eye)
    {
        var forward = eye - target.position;
        forward.y = 0f;
        if (forward.sqrMagnitude < 0.001f) return;
        target.rotation = Quaternion.LookRotation(forward, Vector3.up);
    }

    /// <summary>
    /// 把自带 billboard 的组件关掉，避免两个 LateUpdate 抢同一个旋转。
    /// 按类型名匹配，不直接引用 HudPresenter 里的那个类，脚本改了也不会编译不过。
    /// </summary>
    static void SilenceBillboard(Transform target)
    {
        var behaviours = target.GetComponents<MonoBehaviour>();
        for (var i = 0; i < behaviours.Length; i++)
        {
            var behaviour = behaviours[i];
            if (behaviour == null) continue;
            var typeName = behaviour.GetType().Name;
            if (typeName.IndexOf("Billboard", StringComparison.OrdinalIgnoreCase) < 0) continue;
            behaviour.enabled = false;
        }
    }

    static string ShaderName()
    {
        var material = RoomMaterial.Shared();
        if (material == null) return "—";
        var shader = material.shader;
        if (shader == null) return "—";
        return shader.name;
    }

    /// <summary>
    /// 站位漂移自检：关卡脚本里的构件站位跟 StageGeometry 的期望值对不上就报出来。
    /// 漂移不一定是错，但几何自检的结论就不再作数，必须当场说清楚。
    /// </summary>
    void ReportDrift(Transform room)
    {
        var eye = Camera.main != null ? room.InverseTransformPoint(Camera.main.transform.position) : StageGeometry.Eye;
        var lines = new System.Text.StringBuilder();
        var drift = 0;
        for (var i = 0; i < StageGeometry.Spots.Length; i++)
        {
            var spot = StageGeometry.Spots[i];
            var member = FindMember(room, spot.Name);
            if (member == null) continue;
            var local = room.InverseTransformPoint(member.position);
            var offset = Vector3.Distance(local, spot.Home);
            if (offset > 0.02f)
            {
                drift++;
                lines.Append(" ").Append(spot.Name).Append(" 偏离 ")
                    .Append(offset.ToString("0.###")).Append(" 米");
            }
        }
        var angle = Mathf.Abs(eye.x - StageGeometry.Eye.x);
        if (drift > 0)
            Debug.LogWarning("声之建筑 站位漂移：" + lines + "；StageGeometry 的几何结论要重算");
        else
            Debug.Log("声之建筑 站位自检：四个构件与期望站位一致；眼睛在房子坐标 "
                      + eye.x.ToString("0.###") + ", " + eye.y.ToString("0.###") + ", " + eye.z.ToString("0.###")
                      + "，期望 " + StageGeometry.Eye.x.ToString("0.###") + ", "
                      + StageGeometry.Eye.y.ToString("0.###") + ", " + StageGeometry.Eye.z.ToString("0.###")
                      + "，横向偏 " + angle.ToString("0.0") + " 米");
    }
}
