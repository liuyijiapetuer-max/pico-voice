using System.Collections;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.EventSystems;
using UnityEngine.InputSystem;
using UnityEngine.InputSystem.Controls;
using UnityEngine.XR;

/// <summary>
/// 三关：立柱、砌墙、收口。收口同时修音量和音色，进度分成两条。
/// 显式 DemoRig 为真，或在编辑器里，才用脚本转头。不看设备型号。
/// </summary>
public sealed class StoryDirector : MonoBehaviour
{
    sealed class Round
    {
        public string Title;
        public MemberKind[] Faults;
        public string Ask;
    }

    [SerializeField] bool demoRig;

    readonly MemberView[] members = new MemberView[4];
    readonly List<MemberKind> openFaults = new List<MemberKind>(4);
    readonly float[] aimAngles = new float[4];
    readonly bool[] aimBlocked = new bool[4];

    Transform room;
    HudPresenter hud;
    AudioReverbFilter reverb;
    Round[] rounds;
    int round;
    int runId;
    int sounding = -1;
    int aimed = -1;
    float yaw;
    float pitchCam = 3f;
    bool ready;
    bool demo;
    bool pull;
    bool relisten;
    Coroutine flow;

    public bool DemoRig
    {
        get => demoRig;
        set => demoRig = value;
    }

    void Start()
    {
        Application.runInBackground = true;
        if (!XRSettings.isDeviceActive)
            Application.targetFrameRate = 60;
        StartCoroutine(BootAndRun());
    }

    IEnumerator BootAndRun()
    {
        var loading = HudPresenter.LoadingCard("声之建筑正在搭好");
        var waited = 0f;
        while (Camera.main == null && waited < 1.5f)
        {
            waited += Time.deltaTime;
            yield return null;
        }
        RunLog.Line("空间会话就绪", Camera.main != null ? "camera" : "timeout");
        Camera cam = null;
        string fail = null;
        try
        {
            AudioBank.Load();
            room = HouseBuilder.Build();
            cam = EnsureCamera();
            reverb = AudioBank.EnsureReverb(cam);
            rounds = new[]
            {
                new Round { Title = "立柱", Faults = new[] { MemberKind.Rhythm }, Ask = "这一拍晚了。看立柱，把它放回节拍上。" },
                new Round { Title = "砌墙", Faults = new[] { MemberKind.Pitch }, Ask = "这个音低了。看左墙，把那一层砌回去。" },
                new Round { Title = "收口", Faults = new[] { MemberKind.Volume, MemberKind.Timbre }, Ask = "一声轻了，一块音色亮了。地板和屋顶都要合上。" }
            };
            BuildMembers();
            hud = new HudPresenter();
            hud.Build(room, () => relisten = true, () => pull = true, () => demo = true, Begin);
            for (var i = 0; i < members.Length; i++)
                members[i].Label = hud.MakeTag(room, members[i].Name, HouseBuilder.VoiceColors[i]);
        }
        catch (System.Exception e)
        {
            fail = e.GetType().Name + " " + e.Message;
        }
        if (fail != null || cam == null)
        {
            if (fail != null) RunLog.Line("异常", fail);
            yield break;
        }
        RunLog.Line("场景构建完成", "members=4");
        yield return SeatPlayer(cam);
        ForceOpaqueOnce();
        ready = true;
        RunLog.Line("首帧渲染完成", "");
        yield return HudPresenter.FadeOut(loading, 0.3f);
        Begin();
    }

    IEnumerator SeatPlayer(Camera cam)
    {
        var origin = HouseBuilder.FindOrigin(cam);
        HouseBuilder.AttachToOrigin(room, origin);
        if (!XRSettings.isDeviceActive && cam != null)
        {
            cam.transform.position = new Vector3(0f, 1.6f, 0f);
            cam.transform.rotation = Quaternion.identity;
            yaw = 0f;
            pitchCam = 3f;
            HouseBuilder.AlignToEyes(room, cam);
            yield break;
        }
        var waited = 0f;
        while (waited < 1.5f)
        {
            waited += Time.deltaTime;
            yield return null;
        }
        HouseBuilder.AlignToEyes(room, Camera.main);
    }

    void BuildMembers()
    {
        members[0] = HouseBuilder.MakeMember(
            room, MemberKind.Pitch, "音高", "音低了，墙层滑出去",
            new Vector3(-1.55f, 1.38f, 3.15f), new Vector3(0.22f, 0.46f, 1.5f),
            // 离开原位后要看得见也瞄得到。原来落在 x=-2.45，躲在左壁后面，
            // 瞄准判定为被挡，这一关只能用演示按钮过；现在掉在原位附近的地上。
            new Vector3(-1.55f, 0.28f, 3.75f), Quaternion.identity, Quaternion.identity);
        members[1] = HouseBuilder.MakeMember(
            room, MemberKind.Rhythm, "节奏", "这一拍晚了，柱子迈出去",
            new Vector3(0.35f, 0.95f, 3.75f), new Vector3(0.2f, 1.9f, 0.2f),
            new Vector3(1.15f, 0.95f, 2.55f), Quaternion.identity, Quaternion.identity);
        members[2] = HouseBuilder.MakeMember(
            room, MemberKind.Volume, "音量", "这一声轻了，地板滑出去",
            new Vector3(0.15f, 0.1f, 2.05f), new Vector3(1.5f, 0.1f, 1.15f),
            new Vector3(0.95f, 0.1f, 2.05f), Quaternion.identity, Quaternion.identity);
        members[3] = HouseBuilder.MakeMember(
            room, MemberKind.Timbre, "音色", "音色亮了，屋顶掀开",
            new Vector3(0f, 2.72f, 3.05f), new Vector3(3.3f, 0.1f, 2.2f),
            new Vector3(0f, 3.05f, 2.7f), Quaternion.identity, Quaternion.Euler(-32f, 0f, 0f));
    }

    void Update()
    {
        if (!ready) return;
        Pulse();
        aimed = ResolveAim();
        ReadInput();
        if (room != null && Camera.main != null && reverb != null)
        {
            var ear = room.InverseTransformPoint(Camera.main.transform.position);
            AudioBank.DriveSend(ear);
            AudioBank.PlaceReverb(reverb, ear);
        }
    }

    void ReadInput()
    {
        var kb = Keyboard.current;
        if (kb != null)
        {
            if (kb.spaceKey.wasPressedThisFrame) relisten = true;
            if (kb.enterKey.wasPressedThisFrame || kb.eKey.wasPressedThisFrame) pull = true;
            if (kb.dKey.wasPressedThisFrame) demo = !demo;
            if (kb.rKey.wasPressedThisFrame) Begin();
            if (DigitsAllowed())
            {
                if (kb.digit1Key.wasPressedThisFrame) pull = PullKind(MemberKind.Pitch) || pull;
                if (kb.digit2Key.wasPressedThisFrame) pull = PullKind(MemberKind.Rhythm) || pull;
                if (kb.digit3Key.wasPressedThisFrame) pull = PullKind(MemberKind.Volume) || pull;
                if (kb.digit4Key.wasPressedThisFrame) pull = PullKind(MemberKind.Timbre) || pull;
            }
        }
        if (ScriptedTurn())
            LookMouse();
        var mouse = Mouse.current;
        if (mouse != null && mouse.leftButton.wasPressedThisFrame && !OverUi())
            pull = true;
        if (Pressed("trigger") || Pressed("primaryButton"))
            pull = true;
    }

    bool DigitsAllowed()
    {
#if UNITY_EDITOR
        return true;
#else
        return demo;
#endif
    }

    bool PullKind(MemberKind kind)
    {
        aimed = (int)kind;
        return true;
    }

    void LateUpdate()
    {
        if (!ready || room == null) return;
        if (!ScriptedTurn() || XRSettings.isDeviceActive)
            return;
        var cam = Camera.main;
        if (cam != null)
            cam.transform.rotation = Quaternion.Euler(pitchCam, yaw, 0f);
    }

    bool ScriptedTurn()
    {
#if UNITY_EDITOR
        return true;
#else
        return demoRig;
#endif
    }

    void Begin()
    {
        if (!ready) return;
        runId++;
        demo = false;
        pull = false;
        relisten = false;
        if (flow != null) StopCoroutine(flow);
        StopAll();
        flow = StartCoroutine(Story(runId));
    }

    IEnumerator Story(int id)
    {
        yield return SeatAll(0.2f);
        hud.SetProgress("进门");
        hud.SetPhase("声之建筑");
        hud.SetStatus("四个声部各管一块：墙、柱、地、顶。先听完整的一句。");
        yield return new WaitForSeconds(0.6f);
        if (id != runId) yield break;
        yield return PlayPhrase(false, id);
        if (id != runId) yield break;
        hud.SetStatus("这是合上的房子。下面每一关都有一块离开了。");
        yield return new WaitForSeconds(1.1f);

        for (round = 0; round < rounds.Length; round++)
        {
            if (id != runId) yield break;
            yield return PlayRound(rounds[round], id);
        }
        if (id != runId) yield break;
        yield return Finale(id);
    }

    IEnumerator PlayRound(Round current, int id)
    {
        RunLog.Line("关卡开始", current.Title);
        hud.SetPhase(current.Title);
        RefreshProgress(current);
        yield return SeatAll(0.35f);
        if (id != runId) yield break;
        openFaults.Clear();
        for (var i = 0; i < current.Faults.Length; i++)
        {
            var member = members[(int)current.Faults[i]];
            openFaults.Add(current.Faults[i]);
            yield return Glide(member, true, 0.8f);
        }
        if (id != runId) yield break;
        RefreshProgress(current);
        hud.SetStatus(current.Ask);
        yield return PlayPhrase(true, id);
        if (id != runId) yield break;

        while (openFaults.Count > 0 && id == runId)
        {
            RefreshProgress(current);
            if (relisten)
            {
                relisten = false;
                yield return PlayPhrase(true, id);
            }
            if (demo && openFaults.Count > 0)
            {
                var next = members[(int)openFaults[0]];
                hud.SetStatus("演示：看向「" + next.Name + "」，放回去。");
                yield return EaseYaw(YawToward(next.Away), 0.9f);
                if (id != runId) yield break;
                yield return new WaitForSeconds(0.35f);
                yield return Repair(next, id);
            }
            else if (pull)
            {
                pull = false;
                var index = aimed;
                if (index < 0)
                    hud.SetStatus("转过来一点。");
                else
                {
                    var member = members[index];
                    if (!member.Out)
                        hud.SetStatus("「" + member.Name + "」是好的，去找离开的那一块。");
                    else
                        yield return Repair(member, id);
                }
            }
            yield return null;
        }
        if (id != runId) yield break;
        hud.SetStatus(current.Title + "合上了。");
        RunLog.Line("关卡结束", current.Title);
        yield return new WaitForSeconds(0.7f);
    }

    void RefreshProgress(Round current)
    {
        var closing = current.Faults.Length >= 2;
        var volumeOut = members[2] != null && members[2].Out;
        var timbreOut = members[3] != null && members[3].Out;
        hud.SetProgress(StoryBoard.Progress(round, current.Title, closing, volumeOut, timbreOut));
    }

    IEnumerator Repair(MemberView member, int id)
    {
        hud.SetStatus("放回「" + member.Name + "」。");
        yield return Glide(member, false, 0.75f);
        if (id != runId) yield break;
        AudioBank.Play(member, false);
        sounding = (int)member.Kind;
        openFaults.Remove(member.Kind);
        yield return new WaitForSeconds(0.55f);
        sounding = -1;
        if (openFaults.Count > 0)
            hud.SetStatus("还差 " + openFaults.Count + " 块。对准下一块。");
    }

    IEnumerator Finale(int id)
    {
        RunLog.Line("关卡开始", "合龙");
        hud.SetProgress("合龙");
        hud.SetPhase("四声同时");
        hud.SetStatus("墙、柱、地、顶都在原位。听它们一起响。");
        yield return SeatAll(0.4f);
        if (id != runId) yield break;
        yield return PlayPhrase(false, id);
        if (id != runId) yield break;
        for (var i = 0; i < members.Length; i++)
            AudioBank.Play(members[i], false);
        sounding = -2;
        hud.SetStatus("房子合上了。这一句是你放回去的。按 R 再来一遍。");
        RunLog.Line("关卡结束", "合龙");
        yield return new WaitForSeconds(2.2f);
        sounding = -1;
        while (id == runId)
        {
            if (relisten)
            {
                relisten = false;
                yield return PlayPhrase(false, id);
            }
            yield return null;
        }
    }

    IEnumerator PlayPhrase(bool faulted, int id)
    {
        for (var i = 0; i < members.Length; i++)
        {
            if (id != runId) yield break;
            var member = members[i];
            AudioBank.Play(member, faulted && member.Out);
            sounding = i;
            var wait = 0.62f;
            var t = 0f;
            while (t < wait)
            {
                if (id != runId) yield break;
                t += Time.deltaTime;
                yield return null;
            }
        }
        sounding = -1;
        yield return new WaitForSeconds(0.2f);
    }

    IEnumerator SeatAll(float seconds)
    {
        var pending = new List<MemberView>(4);
        for (var i = 0; i < members.Length; i++)
        {
            if (members[i] != null && members[i].Root != null && members[i].Out)
                pending.Add(members[i]);
            else if (members[i] != null && members[i].Root != null)
            {
                members[i].Root.localPosition = members[i].Home;
                members[i].Root.localRotation = members[i].HomeRot;
            }
        }
        if (pending.Count == 0) yield break;
        var elapsed = 0f;
        var fromP = new Vector3[pending.Count];
        var fromR = new Quaternion[pending.Count];
        for (var i = 0; i < pending.Count; i++)
        {
            fromP[i] = pending[i].Root.localPosition;
            fromR[i] = pending[i].Root.localRotation;
        }
        var dur = Mathf.Max(0.05f, seconds);
        while (elapsed < dur)
        {
            elapsed += Time.deltaTime;
            var k = Mathf.SmoothStep(0f, 1f, Mathf.Clamp01(elapsed / dur));
            for (var i = 0; i < pending.Count; i++)
            {
                pending[i].Root.localPosition = Vector3.Lerp(fromP[i], pending[i].Home, k);
                pending[i].Root.localRotation = Quaternion.Slerp(fromR[i], pending[i].HomeRot, k);
            }
            yield return null;
        }
        for (var i = 0; i < pending.Count; i++)
        {
            pending[i].Root.localPosition = pending[i].Home;
            pending[i].Root.localRotation = pending[i].HomeRot;
            pending[i].Out = false;
        }
        openFaults.Clear();
    }

    IEnumerator Glide(MemberView member, bool toAway, float seconds)
    {
        var fromP = member.Root.localPosition;
        var toP = toAway ? member.Away : member.Home;
        var fromR = member.Root.localRotation;
        var toR = toAway ? member.AwayRot : member.HomeRot;
        var dur = Mathf.Max(0.05f, seconds);
        var u = 0f;
        while (u < dur)
        {
            u += Time.deltaTime;
            var k = Mathf.SmoothStep(0f, 1f, Mathf.Clamp01(u / dur));
            member.Root.localPosition = Vector3.Lerp(fromP, toP, k);
            member.Root.localRotation = Quaternion.Slerp(fromR, toR, k);
            yield return null;
        }
        member.Root.localPosition = toP;
        member.Root.localRotation = toR;
        member.Out = toAway;
    }

    IEnumerator EaseYaw(float target, float seconds)
    {
        if (!ScriptedTurn() || XRSettings.isDeviceActive)
        {
            yield return new WaitForSeconds(seconds);
            yield break;
        }
        var from = yaw;
        var dur = Mathf.Max(0.05f, seconds);
        var u = 0f;
        while (u < dur)
        {
            u += Time.deltaTime;
            yaw = Mathf.LerpAngle(from, target, Mathf.SmoothStep(0f, 1f, Mathf.Clamp01(u / dur)));
            pitchCam = Mathf.Lerp(pitchCam, 3f, Time.deltaTime * 2f);
            yield return null;
        }
        yaw = target;
    }

    void Pulse()
    {
        var gaze = aimed < 0 ? "转过来一点" : members[aimed].Name;
        if (openFaults.Count > 0)
            hud.SetGaze(gaze);
        for (var i = 0; i < members.Length; i++)
        {
            var member = members[i];
            if (member == null || member.Lamp == null) continue;
            var hot = sounding == i || sounding == -2 || i == aimed;
            var broken = member.Out;
            var g = hot ? 1f : (broken ? 0.55f : 0.18f);
            member.Lamp.intensity = Mathf.Lerp(member.Lamp.intensity, 0.25f + g * 2.2f, Time.deltaTime * 8f);
            var color = broken || hot ? HouseBuilder.VoiceColors[i] : HouseBuilder.Stone;
            RoomMaterial.Tint(member.Shell, member.Block, color);
            if (member.Label != null)
                member.Label.position = member.Root.position + Vector3.up * 0.48f;
            if (member.Root != null && Camera.main != null)
            {
                var blocked = HouseBuilder.Occluded(Camera.main.transform.position, member.Root.position);
                AudioBank.SetOccluded(member, blocked && member.Out);
            }
        }
    }

    int ResolveAim()
    {
        var cam = Camera.main;
        if (cam == null) return -1;
        var forward = cam.transform.forward;
        forward.y = 0f;
        if (forward.sqrMagnitude < 0.001f) return -1;
        forward.Normalize();
        var origin = cam.transform.position;
        for (var i = 0; i < members.Length; i++)
        {
            aimAngles[i] = 180f;
            aimBlocked[i] = false;
            if (members[i] == null || members[i].Root == null) continue;
            var to = members[i].Root.position - origin;
            var flat = to;
            flat.y = 0f;
            if (flat.sqrMagnitude < 0.04f) continue;
            aimAngles[i] = Vector3.Angle(forward, flat.normalized);
            aimBlocked[i] = HouseBuilder.Occluded(origin, members[i].Root.position);
        }
        return AimResolver.Pick(aimAngles, aimBlocked, aimed);
    }

    static float YawToward(Vector3 local)
    {
        if (local.sqrMagnitude < 0.01f) return 0f;
        return Mathf.Clamp(Mathf.Atan2(local.x, local.z) * Mathf.Rad2Deg, -36f, 36f);
    }

    void LookMouse()
    {
        var mouse = Mouse.current;
        if (mouse == null || !mouse.rightButton.isPressed) return;
        var d = mouse.delta.ReadValue();
        yaw = Mathf.Clamp(yaw + d.x * 0.12f, -80f, 80f);
        pitchCam = Mathf.Clamp(pitchCam - d.y * 0.08f, -8f, 16f);
    }

    void StopAll()
    {
        for (var i = 0; i < members.Length; i++)
            if (members[i] != null && members[i].Source != null)
                members[i].Source.Stop();
        sounding = -1;
    }

    static bool OverUi()
    {
        return EventSystem.current != null && EventSystem.current.IsPointerOverGameObject();
    }

    static bool Pressed(string control)
    {
        var devices = InputSystem.devices;
        for (var i = 0; i < devices.Count; i++)
        {
            var d = devices[i];
            if (d is Mouse or Keyboard) continue;
            var button = d.TryGetChildControl<ButtonControl>(control);
            if (button != null && button.wasPressedThisFrame) return true;
        }
        return false;
    }

    static Camera EnsureCamera()
    {
        var cam = Camera.main;
        if (cam == null)
        {
            if (XRSettings.isDeviceActive) return null;
            var go = new GameObject("Main Camera");
            go.tag = "MainCamera";
            cam = go.AddComponent<Camera>();
            go.AddComponent<AudioListener>();
        }
        else if (cam.GetComponent<AudioListener>() == null && Object.FindAnyObjectByType<AudioListener>() == null)
            cam.gameObject.AddComponent<AudioListener>();
        cam.clearFlags = CameraClearFlags.SolidColor;
        cam.backgroundColor = new Color(0.03f, 0.035f, 0.05f, 1f);
        cam.fieldOfView = 60f;
        cam.nearClipPlane = 0.06f;
        cam.farClipPlane = 40f;
        if (!XRSettings.isDeviceActive)
        {
            cam.stereoTargetEye = StereoTargetEyeMask.None;
            cam.targetDisplay = 0;
        }
        return cam;
    }

    static void ForceOpaqueOnce()
    {
        var cams = Object.FindObjectsByType<Camera>(FindObjectsSortMode.None);
        for (var i = 0; i < cams.Length; i++)
        {
            var cam = cams[i];
            if (cam == null) continue;
            cam.clearFlags = CameraClearFlags.SolidColor;
            var c = cam.backgroundColor;
            c.a = 1f;
            if (c.r + c.g + c.b < 0.02f)
                c = new Color(0.03f, 0.035f, 0.05f, 1f);
            cam.backgroundColor = c;
            cam.enabled = true;
        }
    }

    void OnDestroy()
    {
        StopAll();
    }
}
