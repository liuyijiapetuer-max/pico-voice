using System.Collections;
using UnityEngine;
using UnityEngine.EventSystems;
using UnityEngine.InputSystem;
using UnityEngine.InputSystem.Controls;
using UnityEngine.InputSystem.UI;
using UnityEngine.Rendering;
using UnityEngine.UI;
using UnityEngine.XR;

/// <summary>
/// 可用演示：听参考 → 再听自己（离位）→ 转头。屏幕 UI，避免世界 TextMesh 叠字。
/// </summary>
public sealed class SoundRoomRig : MonoBehaviour
{
    static readonly string[] Names = { "音高", "节奏", "音量", "音色" };
    static readonly Color[] VoiceColors =
    {
        new Color(0.35f, 0.78f, 1f),
        new Color(1f, 0.68f, 0.28f),
        new Color(0.4f, 0.95f, 0.65f),
        new Color(1f, 0.45f, 0.7f)
    };
    static readonly Vector3[] Homes =
    {
        new Vector3(-1.8f, 1.35f, 3.2f),
        new Vector3(1.8f, 1.35f, 3.2f),
        new Vector3(-0.7f, 1.85f, 4.0f),
        new Vector3(0.7f, 1.0f, 2.5f)
    };

    readonly AudioSource[] voices = new AudioSource[4];
    readonly Transform[] markers = new Transform[4];
    readonly Renderer[] cores = new Renderer[4];
    readonly Renderer[] halos = new Renderer[4];
    readonly Light[] lamps = new Light[4];
    readonly LineRenderer[] beams = new LineRenderer[4];

    Text statusText;
    Text hintText;
    Text phaseText;
    Transform displaceCue;
    Transform guide;
    Transform homeRing;
    int phrase = 1;
    float yaw;
    float pitch;
    float t;
    Coroutine playing;
    Coroutine demo;
    bool ready;
    Font uiFont;

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void Boot()
    {
        if (FindAnyObjectByType<SoundRoomRig>() != null) return;
        new GameObject("声之建筑").AddComponent<SoundRoomRig>();
    }

    void Start()
    {
        QualitySettings.antiAliasing = 4;
        // 设备上等 XR 相机就绪，避免首帧黑屏 / 绑错相机
        StartCoroutine(BootAndRun());
    }

    IEnumerator BootAndRun()
    {
        for (var i = 0; i < 8; i++)
        {
            if (Camera.main != null) break;
            yield return null;
        }
        uiFont = ResolveFont();
        BuildSpace();
        BuildVoices();
        BuildHud();
        ForceOpaqueCamera();
        SetStatus("点「听参考」开始，或按空格自动演示");
        ready = true;
        demo = StartCoroutine(AutoDemo());
    }

    static void ForceOpaqueCamera()
    {
        foreach (var cam in FindObjectsByType<Camera>(FindObjectsSortMode.None))
        {
            if (cam == null) continue;
            cam.clearFlags = CameraClearFlags.SolidColor;
            var c = cam.backgroundColor;
            if (c.a < 0.99f || (c.r + c.g + c.b) < 0.001f)
                cam.backgroundColor = new Color(0.015f, 0.02f, 0.035f, 1f);
            else
            {
                c.a = 1f;
                cam.backgroundColor = c;
            }
            cam.allowMSAA = true;
            cam.enabled = true;
        }
    }

    void Update()
    {
        if (!ready) return;
        t += Time.deltaTime;
        var cam = Camera.main;
        if (cam == null) return;
        if (!XRSettings.isDeviceActive) LookMouse(cam);
        PulseVoices();

        var kb = Keyboard.current;
        if (kb != null)
        {
            if (kb.spaceKey.wasPressedThisFrame) { StopDemo(); demo = StartCoroutine(AutoDemo()); }
            if (kb.digit1Key.wasPressedThisFrame) { StopDemo(); Hear(false); }
            if (kb.digit2Key.wasPressedThisFrame) { StopDemo(); Hear(true); }
            if (kb.digit3Key.wasPressedThisFrame) { StopDemo(); NextPhrase(); }
        }

        // 世界射线只用于头显扳机；屏幕按钮走 UI
        if (TriggerPressed() && CenterRay(out var ray))
        {
            // 头显下仍可对世界按钮兜底（若有）
        }
    }

    void StopDemo()
    {
        if (demo == null) return;
        StopCoroutine(demo);
        demo = null;
    }

    IEnumerator AutoDemo()
    {
        yield return new WaitForSeconds(0.7f);
        SetPhase("① 听参考");
        SetStatus("四个声部都在原位环上");
        yield return PlayPhrase(false);
        yield return new WaitForSeconds(0.45f);
        SetPhase("② 再听自己");
        SetStatus("一声部离位，请转头找它");
        yield return PlayPhrase(true);
        yield return new WaitForSeconds(0.25f);
        var off = OffVoice(phrase);
        if (!XRSettings.isDeviceActive)
        {
            var cam = Camera.main;
            var side = markers[off].position.x >= 0f ? 34f : -34f;
            var u = 0f;
            while (u < 1.05f)
            {
                u += Time.deltaTime;
                yaw = Mathf.Lerp(0f, side, Mathf.SmoothStep(0f, 1f, u / 1.05f));
                if (cam != null) cam.transform.rotation = Quaternion.Euler(pitch, yaw, 0f);
                yield return null;
            }
        }
        SetPhase("③ 转头确认");
        SetStatus("声音从「" + Names[off] + "」一侧进来。空格重播 · 1参考 2自己 3下一句");
    }

    void PulseVoices()
    {
        for (var i = 0; i < 4; i++)
        {
            if (markers[i] == null) continue;
            var on = voices[i] != null && voices[i].isPlaying;
            var g = on ? 1f : 0.25f + 0.08f * Mathf.Sin(t * 2f + i);
            if (lamps[i] != null)
                lamps[i].intensity = Mathf.Lerp(lamps[i].intensity, 0.8f + g * 4.2f, Time.deltaTime * 10f);
            if (cores[i] != null)
                cores[i].material.SetColor("_BaseColor", VoiceColors[i] * (0.6f + g * 0.65f));
            if (halos[i] != null)
            {
                var s = 0.75f + g * 0.5f + (on ? Mathf.PingPong(t * 2.2f, 0.22f) : 0f);
                halos[i].transform.localScale = Vector3.one * s;
                halos[i].material.SetColor("_BaseColor", VoiceColors[i] * (0.22f + g * 0.5f));
            }
            if (beams[i] != null)
            {
                var c = VoiceColors[i];
                beams[i].startColor = new Color(c.r, c.g, c.b, on ? 0.95f : 0.28f);
                beams[i].endColor = new Color(c.r, c.g, c.b, 0f);
                beams[i].startWidth = on ? 0.09f : 0.035f;
            }
        }
        if (homeRing != null) homeRing.Rotate(0f, 10f * Time.deltaTime, 0f, Space.World);
    }

    void BuildSpace()
    {
        var cam = EnsureCamera();
        if (!XRSettings.isDeviceActive)
        {
            cam.transform.position = new Vector3(0f, 1.58f, -2.5f);
            cam.transform.rotation = Quaternion.Euler(6f, 0f, 0f);
            yaw = 0f; pitch = 6f;
        }
        cam.clearFlags = CameraClearFlags.SolidColor;
        cam.backgroundColor = new Color(0.015f, 0.02f, 0.035f, 1f);
        cam.fieldOfView = 68f;
        cam.allowMSAA = true;
        cam.farClipPlane = 60f;
        cam.nearClipPlane = 0.05f;
        cam.enabled = true;

        RenderSettings.ambientMode = AmbientMode.Flat;
        RenderSettings.ambientLight = new Color(0.16f, 0.2f, 0.3f);
        RenderSettings.fog = true;
        RenderSettings.fogMode = FogMode.ExponentialSquared;
        RenderSettings.fogColor = new Color(0.03f, 0.045f, 0.07f);
        RenderSettings.fogDensity = 0.012f;

        var floor = GameObject.CreatePrimitive(PrimitiveType.Quad);
        floor.name = "地面";
        floor.transform.position = new Vector3(0f, 0f, 2.6f);
        floor.transform.rotation = Quaternion.Euler(90f, 0f, 0f);
        floor.transform.localScale = new Vector3(16f, 1f, 16f);
        Unlit(floor.GetComponent<Renderer>(), new Color(0.1f, 0.13f, 0.2f), GridTex(1024));
        Object.Destroy(floor.GetComponent<Collider>());

        var backdrop = GameObject.CreatePrimitive(PrimitiveType.Quad);
        backdrop.name = "天幕";
        backdrop.transform.position = new Vector3(0f, 2.4f, 9.2f);
        backdrop.transform.localScale = new Vector3(22f, 8f, 1f);
        Unlit(backdrop.GetComponent<Renderer>(), new Color(0.05f, 0.08f, 0.14f), BackdropTex(512));
        Object.Destroy(backdrop.GetComponent<Collider>());

        homeRing = new GameObject("原位环").transform;
        homeRing.position = new Vector3(0f, 0.02f, 3.15f);
        var ring = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
        ring.transform.SetParent(homeRing, false);
        ring.transform.localScale = new Vector3(4.4f, 0.012f, 4.4f);
        Unlit(ring.GetComponent<Renderer>(), new Color(0.3f, 0.48f, 0.72f), RingTex(512));
        Object.Destroy(ring.GetComponent<Collider>());

        for (var i = 0; i < 13; i++)
        {
            var a = -60f + i * 10f;
            var rad = a * Mathf.Deg2Rad;
            var p = new Vector3(Mathf.Sin(rad) * 6.3f, 1.7f, 3.15f + Mathf.Cos(rad) * 6.3f);
            var col = GameObject.CreatePrimitive(PrimitiveType.Cube);
            col.transform.position = p;
            col.transform.localScale = new Vector3(0.28f, 3.5f + (i % 3) * 0.25f, 0.28f);
            col.transform.rotation = Quaternion.Euler(0f, a, 0f);
            Unlit(col.GetComponent<Renderer>(), new Color(0.16f, 0.22f, 0.32f));
            Object.Destroy(col.GetComponent<Collider>());
            var beam = GameObject.CreatePrimitive(PrimitiveType.Cube);
            beam.transform.position = p + Vector3.up * 1.85f;
            beam.transform.localScale = new Vector3(1.15f, 0.1f, 0.16f);
            beam.transform.rotation = Quaternion.Euler(0f, a, 0f);
            Unlit(beam.GetComponent<Renderer>(), new Color(0.28f, 0.45f, 0.65f));
            Object.Destroy(beam.GetComponent<Collider>());
            var tip = new GameObject("柱灯");
            tip.transform.position = p + Vector3.up * 2.5f;
            var tipL = tip.AddComponent<Light>();
            tipL.type = LightType.Point;
            tipL.color = new Color(0.45f, 0.7f, 1f);
            tipL.intensity = 0.55f;
            tipL.range = 2.8f;
        }

        Spot("主光", new Vector3(0f, 4.3f, 1.0f), new Vector3(52f, 0f, 0f), new Color(0.85f, 0.94f, 1f), 8.5f, 82f, 18f);
        Spot("逆光", new Vector3(0f, 3.9f, 5.6f), new Vector3(38f, 180f, 0f), new Color(0.4f, 0.7f, 1f), 5.2f, 72f, 14f);
        Point("环境", new Vector3(0f, 2.3f, 2.4f), new Color(0.45f, 0.65f, 1f), 2.2f, 12f);
        Point("台前", new Vector3(0f, 1.5f, 0.1f), new Color(0.95f, 0.97f, 1f), 2.4f, 6f);
    }

    void BuildVoices()
    {
        var clips = new[]
        {
            Tone(440f, 0.9f, false, 0.34f),
            Clicks(1.05f),
            Tone(220f, 0.9f, false, 0.55f),
            Tone(330f, 0.9f, true, 0.28f)
        };

        for (var i = 0; i < 4; i++)
        {
            var root = new GameObject(Names[i]);
            root.transform.position = Homes[i];
            markers[i] = root.transform;

            var pillar = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            pillar.transform.SetParent(root.transform, false);
            pillar.transform.localPosition = new Vector3(0f, -0.55f, 0f);
            pillar.transform.localScale = new Vector3(0.11f, 0.55f, 0.11f);
            Unlit(pillar.GetComponent<Renderer>(), new Color(0.16f, 0.22f, 0.3f));
            Object.Destroy(pillar.GetComponent<Collider>());

            var core = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            core.transform.SetParent(root.transform, false);
            core.transform.localPosition = new Vector3(0f, 0.22f, 0f);
            core.transform.localScale = Vector3.one * 0.46f;
            cores[i] = core.GetComponent<Renderer>();
            Unlit(cores[i], VoiceColors[i]);

            var halo = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            halo.transform.SetParent(root.transform, false);
            halo.transform.localPosition = new Vector3(0f, 0.22f, 0f);
            halo.transform.localScale = Vector3.one * 0.8f;
            Object.Destroy(halo.GetComponent<Collider>());
            halos[i] = halo.GetComponent<Renderer>();
            Unlit(halos[i], VoiceColors[i] * 0.35f);

            var beamGo = new GameObject("束");
            beamGo.transform.SetParent(root.transform, false);
            var lr = beamGo.AddComponent<LineRenderer>();
            lr.positionCount = 2;
            lr.SetPosition(0, new Vector3(0f, 0.22f, 0f));
            lr.SetPosition(1, new Vector3(0f, 2.5f, 0f));
            lr.material = LineMat(VoiceColors[i]);
            lr.startWidth = 0.04f;
            lr.endWidth = 0.012f;
            lr.useWorldSpace = false;
            beams[i] = lr;

            var src = root.AddComponent<AudioSource>();
            src.clip = clips[i];
            src.spatialBlend = 1f;
            src.dopplerLevel = 0f;
            src.rolloffMode = AudioRolloffMode.Linear;
            src.minDistance = 0.35f;
            src.maxDistance = 12f;
            src.playOnAwake = false;
            voices[i] = src;

            var lampGo = new GameObject("灯");
            lampGo.transform.SetParent(root.transform, false);
            lampGo.transform.localPosition = new Vector3(0f, 0.4f, 0f);
            var lamp = lampGo.AddComponent<Light>();
            lamp.type = LightType.Point;
            lamp.color = VoiceColors[i];
            lamp.intensity = 1.4f;
            lamp.range = 3.4f;
            lamps[i] = lamp;
        }

        displaceCue = new GameObject("离位提示").transform;
        displaceCue.gameObject.SetActive(false);
        var bar = GameObject.CreatePrimitive(PrimitiveType.Cube);
        bar.transform.SetParent(displaceCue, false);
        bar.transform.localScale = new Vector3(1.6f, 0.045f, 0.045f);
        Unlit(bar.GetComponent<Renderer>(), new Color(1f, 0.5f, 0.25f));
        Object.Destroy(bar.GetComponent<Collider>());

        guide = new GameObject("地面引导").transform;
        guide.gameObject.SetActive(false);
        var path = GameObject.CreatePrimitive(PrimitiveType.Cube);
        path.transform.SetParent(guide, false);
        path.transform.localScale = new Vector3(2.0f, 0.02f, 0.12f);
        Unlit(path.GetComponent<Renderer>(), new Color(1f, 0.55f, 0.28f));
        Object.Destroy(path.GetComponent<Collider>());
    }

    GameObject CreateWorldTag(string text, Color color)
    {
        var go = new GameObject("标签_" + text);
        var canvas = go.AddComponent<Canvas>();
        canvas.renderMode = RenderMode.WorldSpace;
        canvas.worldCamera = Camera.main;
        var rt = go.GetComponent<RectTransform>();
        rt.sizeDelta = new Vector2(280, 72);
        go.transform.localScale = Vector3.one * 0.0062f;
        var img = go.AddComponent<Image>();
        img.color = new Color(0.04f, 0.06f, 0.1f, 0.9f);
        var label = new GameObject("Text");
        label.transform.SetParent(go.transform, false);
        var lrt = label.AddComponent<RectTransform>();
        lrt.anchorMin = Vector2.zero; lrt.anchorMax = Vector2.one;
        lrt.offsetMin = new Vector2(8, 4); lrt.offsetMax = new Vector2(-8, -4);
        var tx = label.AddComponent<Text>();
        tx.font = uiFont;
        tx.text = text;
        tx.alignment = TextAnchor.MiddleCenter;
        tx.fontSize = 48;
        tx.fontStyle = FontStyle.Bold;
        tx.color = Color.Lerp(color, Color.white, 0.35f);
        tx.horizontalOverflow = HorizontalWrapMode.Overflow;
        tx.verticalOverflow = VerticalWrapMode.Overflow;
        tx.resizeTextForBestFit = false;
        go.AddComponent<BillboardFace>();
        return go;
    }

    void BuildHud()
    {
        EnsureEventSystem();

        var cam = Camera.main;
        var canvasGo = new GameObject("HUD");
        var canvas = canvasGo.AddComponent<Canvas>();
        canvas.sortingOrder = 100;
        var crt = canvasGo.GetComponent<RectTransform>();
        crt.sizeDelta = new Vector2(1920, 1080);
        // 手机/平板：Overlay 才能稳定显示；头显：头锁定 WorldSpace
        if (XRSettings.isDeviceActive && cam != null)
        {
            canvas.renderMode = RenderMode.WorldSpace;
            canvas.worldCamera = cam;
            canvasGo.transform.SetParent(cam.transform, false);
            canvasGo.transform.localPosition = new Vector3(0f, 0f, 1.15f);
            canvasGo.transform.localRotation = Quaternion.identity;
            canvasGo.transform.localScale = Vector3.one * 0.00105f;
            var scalerXr = canvasGo.AddComponent<CanvasScaler>();
            scalerXr.dynamicPixelsPerUnit = 2f;
        }
        else
        {
            canvas.renderMode = RenderMode.ScreenSpaceOverlay;
            var scaler = canvasGo.AddComponent<CanvasScaler>();
            scaler.uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize;
            scaler.referenceResolution = new Vector2(1920, 1080);
            scaler.matchWidthOrHeight = 0.5f;
        }
        canvasGo.AddComponent<GraphicRaycaster>();

        // 顶栏
        var top = Panel(canvasGo.transform, "顶栏", new Vector2(0.5f, 1f), new Vector2(0.5f, 1f),
            new Vector2(0f, -70f), new Vector2(900, 110), new Color(0.02f, 0.04f, 0.08f, 0.72f));
        var title = UiText(top, "声之建筑", 52, FontStyle.Bold, new Color(0.9f, 0.96f, 1f));
        title.rectTransform.anchoredPosition = new Vector2(0f, 18f);
        var sub = UiText(top, "转头 · 找到离位的那一声", 24, FontStyle.Normal, new Color(0.65f, 0.8f, 0.95f));
        sub.rectTransform.anchoredPosition = new Vector2(0f, -22f);

        phaseText = UiText(canvasGo.transform, "准备", 26, FontStyle.Bold, new Color(0.7f, 0.9f, 1f));
        var prt = phaseText.rectTransform;
        prt.anchorMin = prt.anchorMax = new Vector2(0.5f, 1f);
        prt.anchoredPosition = new Vector2(0f, -150f);
        prt.sizeDelta = new Vector2(800, 40);

        // 底栏状态
        var bottom = Panel(canvasGo.transform, "底栏", new Vector2(0.5f, 0f), new Vector2(0.5f, 0f),
            new Vector2(0f, 70f), new Vector2(1100, 70), new Color(0.02f, 0.04f, 0.08f, 0.85f));
        statusText = UiText(bottom, "", 28, FontStyle.Normal, new Color(0.9f, 0.95f, 1f));
        statusText.rectTransform.sizeDelta = new Vector2(1040, 60);

        hintText = UiText(canvasGo.transform, "右键拖拽转头 · 空格演示 · 快捷键 1参考 / 2自己 / 3下一句", 20, FontStyle.Normal, new Color(0.55f, 0.7f, 0.85f));
        var hrt = hintText.rectTransform;
        hrt.anchorMin = hrt.anchorMax = new Vector2(0.5f, 0f);
        hrt.anchoredPosition = new Vector2(0f, 130f);
        hrt.sizeDelta = new Vector2(1100, 36);

        // 按钮行
        var row = new GameObject("按钮行", typeof(RectTransform));
        row.transform.SetParent(canvasGo.transform, false);
        var rowRt = row.GetComponent<RectTransform>();
        rowRt.anchorMin = rowRt.anchorMax = new Vector2(0.5f, 0f);
        rowRt.anchoredPosition = new Vector2(0f, 200f);
        rowRt.sizeDelta = new Vector2(980, 84);
        var layout = row.AddComponent<HorizontalLayoutGroup>();
        layout.spacing = 28;
        layout.childAlignment = TextAnchor.MiddleCenter;
        layout.childControlWidth = true;
        layout.childControlHeight = true;
        layout.childForceExpandWidth = true;
        layout.childForceExpandHeight = true;

        MakeButton(row.transform, "听参考", new Color(0.18f, 0.42f, 0.75f), () => { StopDemo(); Hear(false); });
        MakeButton(row.transform, "再听自己", new Color(0.85f, 0.38f, 0.18f), () => { StopDemo(); Hear(true); });
        MakeButton(row.transform, "下一句", new Color(0.2f, 0.55f, 0.38f), () => { StopDemo(); NextPhrase(); });
    }

    void MakeButton(Transform parent, string label, Color color, UnityEngine.Events.UnityAction onClick)
    {
        var go = new GameObject(label, typeof(RectTransform), typeof(Image), typeof(Button));
        go.transform.SetParent(parent, false);
        var img = go.GetComponent<Image>();
        img.color = color;
        var btn = go.GetComponent<Button>();
        var colors = btn.colors;
        colors.highlightedColor = color * 1.15f;
        colors.pressedColor = color * 0.85f;
        colors.selectedColor = color;
        btn.colors = colors;
        btn.onClick.AddListener(onClick);
        var tx = UiText(go.transform, label, 30, FontStyle.Bold, Color.white);
        tx.rectTransform.anchorMin = Vector2.zero;
        tx.rectTransform.anchorMax = Vector2.one;
        tx.rectTransform.offsetMin = Vector2.zero;
        tx.rectTransform.offsetMax = Vector2.zero;
        var le = go.AddComponent<LayoutElement>();
        le.preferredHeight = 78;
        le.flexibleWidth = 1;
    }

    Text UiText(Transform parent, string content, int size, FontStyle style, Color color)
    {
        var go = new GameObject("Text", typeof(RectTransform));
        go.transform.SetParent(parent, false);
        var tx = go.AddComponent<Text>();
        tx.font = uiFont;
        tx.text = content;
        tx.fontSize = size;
        tx.fontStyle = style;
        tx.color = color;
        tx.alignment = TextAnchor.MiddleCenter;
        tx.horizontalOverflow = HorizontalWrapMode.Overflow;
        tx.verticalOverflow = VerticalWrapMode.Overflow;
        tx.raycastTarget = false;
        var rt = tx.rectTransform;
        rt.anchorMin = new Vector2(0.5f, 0.5f);
        rt.anchorMax = new Vector2(0.5f, 0.5f);
        rt.sizeDelta = new Vector2(860, 48);
        return tx;
    }

    static RectTransform Panel(Transform parent, string name, Vector2 amin, Vector2 amax, Vector2 pos, Vector2 size, Color color)
    {
        var go = new GameObject(name, typeof(RectTransform), typeof(Image));
        go.transform.SetParent(parent, false);
        var rt = go.GetComponent<RectTransform>();
        rt.anchorMin = amin; rt.anchorMax = amax;
        rt.anchoredPosition = pos;
        rt.sizeDelta = size;
        go.GetComponent<Image>().color = color;
        return rt;
    }

    static void EnsureEventSystem()
    {
        if (FindAnyObjectByType<EventSystem>() != null) return;
        var es = new GameObject("EventSystem");
        es.AddComponent<EventSystem>();
        es.AddComponent<InputSystemUIInputModule>();
    }

    static Font ResolveFont()
    {
        try
        {
            var f = Font.CreateDynamicFontFromOSFont(new[] { "Microsoft YaHei UI", "Microsoft YaHei", "SimHei", "Arial Unicode MS", "Arial" }, 40);
            if (f != null) return f;
        }
        catch { /* ignore */ }
        return Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf")
               ?? Resources.GetBuiltinResource<Font>("Arial.ttf");
    }

    void LookMouse(Camera cam)
    {
        var mouse = Mouse.current;
        if (mouse == null || !mouse.rightButton.isPressed) return;
        var d = mouse.delta.ReadValue();
        yaw += d.x * 0.14f;
        pitch = Mathf.Clamp(pitch - d.y * 0.1f, -22f, 25f);
        cam.transform.rotation = Quaternion.Euler(pitch, yaw, 0f);
    }

    void NextPhrase()
    {
        phrase = phrase % 2 + 1;
        SetPhase(PhraseCaption(phrase));
        SetStatus("先听参考，再听自己");
    }

    void Hear(bool self)
    {
        if (playing != null) StopCoroutine(playing);
        playing = StartCoroutine(PlayPhrase(self));
    }

    IEnumerator PlayPhrase(bool self)
    {
        for (var i = 0; i < 4; i++) markers[i].position = Homes[i];
        var off = self ? OffVoice(phrase) : -1;
        if (off >= 0)
        {
            var side = (off == 1 || off == 3) ? -2.1f : 2.1f;
            var target = Homes[off] + new Vector3(side, 0.15f, 0.2f);
            markers[off].position = target;
            displaceCue.position = Vector3.Lerp(Homes[off], target, 0.5f) + Vector3.up * 0.7f;
            displaceCue.gameObject.SetActive(true);
            guide.position = new Vector3((Homes[off].x + target.x) * 0.5f, 0.05f, Homes[off].z);
            guide.rotation = Quaternion.LookRotation(new Vector3(side, 0f, 0f));
            guide.gameObject.SetActive(true);
            SetStatus("「" + Names[off] + "」离位了，把头转向它");
        }
        else
        {
            displaceCue.gameObject.SetActive(false);
            guide.gameObject.SetActive(false);
            SetStatus("参考：四个声部都在原位");
        }
        foreach (var step in PhraseOrder(phrase))
        {
            voices[step].Play();
            yield return new WaitForSeconds(0.45f);
        }
    }

    void SetStatus(string s) { if (statusText != null) statusText.text = s; }
    void SetPhase(string s) { if (phaseText != null) phaseText.text = s; }
    static string PhraseCaption(int index) => index == 1 ? "四声部短句" : "交叉短句";
    static int OffVoice(int index) => index == 2 ? 3 : 0;
    static int[] PhraseOrder(int index) => index == 1 ? new[] { 0, 1, 2, 3 } : new[] { 0, 2, 1, 3 };

    static Camera EnsureCamera()
    {
        var cam = Camera.main;
        if (cam == null)
        {
            var go = new GameObject("Main Camera");
            go.tag = "MainCamera";
            cam = go.AddComponent<Camera>();
            go.AddComponent<AudioListener>();
        }
        else if (cam.GetComponent<AudioListener>() == null)
            cam.gameObject.AddComponent<AudioListener>();

        // 普通手机无 XR 时必须关掉双眼渲染，否则 Surface 一直黑
        if (!XRSettings.isDeviceActive)
        {
            cam.stereoTargetEye = StereoTargetEyeMask.None;
            cam.targetDisplay = 0;
        }
        return cam;
    }

    static bool TriggerPressed()
    {
        foreach (var d in InputSystem.devices)
        {
            if (d is Mouse or Keyboard) continue;
            var tr = d.TryGetChildControl<ButtonControl>("trigger");
            if (tr != null && tr.wasPressedThisFrame) return true;
            var pr = d.TryGetChildControl<ButtonControl>("primaryButton");
            if (pr != null && pr.wasPressedThisFrame) return true;
        }
        return false;
    }

    static bool CenterRay(out Ray ray)
    {
        var cam = Camera.main;
        if (cam == null) { ray = default; return false; }
        ray = cam.ViewportPointToRay(new Vector3(0.5f, 0.5f, 0f));
        return true;
    }

    static void Spot(string name, Vector3 pos, Vector3 euler, Color c, float i, float a, float r)
    {
        var go = new GameObject(name);
        var l = go.AddComponent<Light>();
        l.type = LightType.Spot; l.color = c; l.intensity = i; l.spotAngle = a; l.range = r;
        go.transform.SetPositionAndRotation(pos, Quaternion.Euler(euler));
    }

    static void Point(string name, Vector3 pos, Color c, float i, float r)
    {
        var go = new GameObject(name);
        var l = go.AddComponent<Light>();
        l.type = LightType.Point; l.color = c; l.intensity = i; l.range = r;
        go.transform.position = pos;
    }

    static Shader ResolveUnlitShader()
    {
        // 工程内自带 shader 不会被裁掉；其余作兜底（Sprites/Default 在 Always Included）
        return Shader.Find("SoundRoom/Unlit")
               ?? Shader.Find("Universal Render Pipeline/Unlit")
               ?? Shader.Find("Sprites/Default")
               ?? Shader.Find("UI/Default")
               ?? Shader.Find("Unlit/Color");
    }

    static void Unlit(Renderer r, Color color, Texture tex = null)
    {
        var s = ResolveUnlitShader();
        if (s == null)
        {
            Debug.LogError("SoundRoom: no shader, meshes will be invisible");
            return;
        }
        var m = new Material(s);
        if (m.HasProperty("_BaseColor")) m.SetColor("_BaseColor", color);
        if (m.HasProperty("_Color")) m.SetColor("_Color", color);
        m.color = color;
        if (tex != null)
        {
            if (m.HasProperty("_BaseMap")) m.SetTexture("_BaseMap", tex);
            if (m.HasProperty("_MainTex")) m.SetTexture("_MainTex", tex);
        }
        r.sharedMaterial = m;
    }

    static Material LineMat(Color c)
    {
        var s = ResolveUnlitShader();
        if (s == null) return null;
        var m = new Material(s);
        m.color = c;
        if (m.HasProperty("_BaseColor")) m.SetColor("_BaseColor", c);
        if (m.HasProperty("_Color")) m.SetColor("_Color", c);
        return m;
    }

    static Texture2D BackdropTex(int size)
    {
        var tex = new Texture2D(size, size, TextureFormat.RGB24, false);
        var px = new Color[size * size];
        var top = new Color(0.04f, 0.07f, 0.12f);
        var mid = new Color(0.08f, 0.12f, 0.2f);
        var bot = new Color(0.02f, 0.03f, 0.06f);
        for (var y = 0; y < size; y++)
        {
            var v = y / (float)(size - 1);
            var band = v < 0.55f ? Color.Lerp(bot, mid, v / 0.55f) : Color.Lerp(mid, top, (v - 0.55f) / 0.45f);
            for (var x = 0; x < size; x++)
            {
                var n = 0.04f * Mathf.PerlinNoise(x * 0.03f, y * 0.03f);
                px[y * size + x] = band + new Color(n, n * 1.1f, n * 1.3f);
            }
        }
        tex.SetPixels(px); tex.Apply(false, false);
        return tex;
    }

    static Texture2D GridTex(int size)
    {
        var tex = new Texture2D(size, size, TextureFormat.RGB24, false) { wrapMode = TextureWrapMode.Repeat };
        var px = new Color[size * size];
        var a = new Color(0.06f, 0.08f, 0.12f);
        var b = new Color(0.14f, 0.2f, 0.3f);
        for (var y = 0; y < size; y++)
        for (var x = 0; x < size; x++)
            px[y * size + x] = Color.Lerp(a, b, (x % 32 < 1 || y % 32 < 1) ? 1f : 0f);
        tex.SetPixels(px); tex.Apply(false, false);
        return tex;
    }

    static Texture2D RingTex(int size)
    {
        var tex = new Texture2D(size, size, TextureFormat.RGBA32, false);
        var px = new Color[size * size];
        var c = size * 0.5f;
        for (var y = 0; y < size; y++)
        for (var x = 0; x < size; x++)
        {
            var d = Vector2.Distance(new Vector2(x, y), new Vector2(c, c)) / c;
            var ring = Mathf.Abs(d - 0.72f) < 0.04f || Mathf.Abs(d - 0.45f) < 0.025f ? 1f : 0f;
            px[y * size + x] = new Color(0.35f, 0.6f, 0.95f, ring);
        }
        tex.SetPixels(px); tex.Apply(false, false);
        return tex;
    }

    static AudioClip Tone(float freq, float seconds, bool square, float gain)
    {
        const int rate = 44100;
        var n = Mathf.CeilToInt(rate * seconds);
        var data = new float[n];
        for (var i = 0; i < n; i++)
        {
            var u = i / (float)rate;
            var s = Mathf.Sin(2f * Mathf.PI * freq * u);
            if (square) s = s >= 0f ? 1f : -1f;
            var harm = 0.16f * Mathf.Sin(4f * Mathf.PI * freq * u);
            var env = Mathf.Clamp01(u * 18f) * Mathf.Clamp01((seconds - u) * 10f);
            data[i] = (s + harm) * gain * env;
        }
        var clip = AudioClip.Create("tone", n, 1, rate, false);
        clip.SetData(data, 0);
        return clip;
    }

    static AudioClip Clicks(float seconds)
    {
        const int rate = 44100;
        var n = Mathf.CeilToInt(rate * seconds);
        var data = new float[n];
        var gap = rate / 4;
        for (var i = 0; i < n; i++)
        {
            var k = i % gap;
            if (k < rate / 70)
                data[i] = Mathf.Sin(2f * Mathf.PI * 190f * k / rate) * (1f - k / (rate / 70f)) * 0.45f;
        }
        var clip = AudioClip.Create("clicks", n, 1, rate, false);
        clip.SetData(data, 0);
        return clip;
    }
}

/// <summary>世界标签始终朝向主相机。</summary>
public sealed class BillboardFace : MonoBehaviour
{
    void LateUpdate()
    {
        var cam = Camera.main;
        if (cam == null) return;
        var f = cam.transform.forward;
        f.y = 0f;
        if (f.sqrMagnitude < 0.001f) return;
        transform.rotation = Quaternion.LookRotation(f);
    }
}
