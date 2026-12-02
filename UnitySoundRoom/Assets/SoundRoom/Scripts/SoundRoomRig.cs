using System.Collections;
using UnityEngine;
using UnityEngine.InputSystem;
using UnityEngine.InputSystem.Controls;
using UnityEngine.XR;

/// <summary>
/// OpenXR 全沉浸房间。四个声源是房间里的物体，空间混合由头部相对位置决定。
/// 没有头显时按住鼠标右键转头。扳机或鼠标点中「再听自己」。
/// </summary>
public sealed class SoundRoomRig : MonoBehaviour
{
    static readonly string[] Names = { "音高", "节奏", "音量", "音色" };
    static readonly Vector3[] Homes =
    {
        new Vector3(-1.15f, 1.35f, 2.1f),
        new Vector3(1.15f, 1.2f, 2.1f),
        new Vector3(0f, 1.7f, 2.5f),
        new Vector3(0f, 0.95f, 1.55f)
    };

    readonly AudioSource[] voices = new AudioSource[4];
    readonly Transform[] markers = new Transform[4];
    int phrase;
    float yaw;
    Coroutine playing;

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void Boot()
    {
        if (FindAnyObjectByType<SoundRoomRig>() != null) return;
        new GameObject("声之建筑").AddComponent<SoundRoomRig>();
    }

    void Start()
    {
        var cam = Camera.main;
        if (cam == null)
        {
            var c = new GameObject("Main Camera");
            c.tag = "MainCamera";
            cam = c.AddComponent<Camera>();
            c.AddComponent<AudioListener>();
        }
        else if (cam.GetComponent<AudioListener>() == null)
        {
            cam.gameObject.AddComponent<AudioListener>();
        }

        if (!XRSettings.isDeviceActive)
        {
            cam.transform.position = new Vector3(0f, 1.5f, 0f);
            cam.transform.rotation = Quaternion.identity;
        }

        cam.clearFlags = CameraClearFlags.SolidColor;
        cam.backgroundColor = new Color(0.22f, 0.16f, 0.11f);

        var lampGo = new GameObject("WarmLamp");
        var lamp = lampGo.AddComponent<Light>();
        lamp.type = LightType.Point;
        lamp.color = new Color(1f, 0.82f, 0.55f);
        lamp.intensity = 2.2f;
        lamp.range = 8f;
        lampGo.transform.position = new Vector3(0f, 2.4f, 1.2f);

        Block("地板", new Vector3(0f, 0f, 2f), new Vector3(6f, 0.08f, 6f), new Color(0.45f, 0.32f, 0.2f), false);
        Block("左墙", new Vector3(-2.4f, 1.4f, 2f), new Vector3(0.08f, 2.8f, 4f), new Color(0.38f, 0.26f, 0.16f), false);
        Block("右墙", new Vector3(2.4f, 1.4f, 2f), new Vector3(0.08f, 2.8f, 4f), new Color(0.38f, 0.26f, 0.16f), false);

        var clips = new[]
        {
            Tone(440f, 0.7f, false),
            Clicks(0.9f),
            Tone(220f, 0.7f, false, 0.45f),
            Tone(330f, 0.7f, true)
        };

        for (var i = 0; i < 4; i++)
        {
            var go = GameObject.CreatePrimitive(PrimitiveType.Cube);
            go.name = Names[i];
            go.transform.position = Homes[i];
            go.transform.localScale = Vector3.one * 0.22f;
            go.GetComponent<Renderer>().material.color = new Color(0.93f, 0.84f, 0.62f);
            var source = go.AddComponent<AudioSource>();
            source.clip = clips[i];
            source.spatialBlend = 1f;
            source.minDistance = 0.35f;
            source.maxDistance = 8f;
            source.playOnAwake = false;
            voices[i] = source;
            markers[i] = go.transform;
            Label(go.transform, Names[i], new Vector3(0f, 0.9f, 0f));
        }

        Plaque("听参考", new Vector3(-0.55f, 1.05f, 1.15f));
        Plaque("再听自己", new Vector3(0f, 1.05f, 1.15f));
        Plaque("下一句", new Vector3(0.55f, 1.05f, 1.15f));
    }

    void Update()
    {
        var cam = Camera.main;
        if (cam == null) return;
        var mouse = Mouse.current;
        if (!XRSettings.isDeviceActive && mouse != null && mouse.rightButton.isPressed)
        {
            yaw += mouse.delta.ReadValue().x * 0.15f;
            cam.transform.rotation = Quaternion.Euler(0f, yaw, 0f);
        }

        if (MousePressed(out var ray) || (TriggerPressed() && CenterRay(out ray)))
            Hit(ray);

        for (var i = 0; i < markers.Length; i++)
        {
            var label = markers[i] == null ? null : markers[i].GetComponentInChildren<TextMesh>();
            if (label != null)
                label.transform.rotation = Quaternion.LookRotation(label.transform.position - cam.transform.position);
        }
    }

    static bool MousePressed(out Ray ray)
    {
        ray = default;
        var mouse = Mouse.current;
        var cam = Camera.main;
        if (mouse == null || cam == null || !mouse.leftButton.wasPressedThisFrame) return false;
        ray = cam.ScreenPointToRay(mouse.position.ReadValue());
        return true;
    }

    static bool TriggerPressed()
    {
        foreach (var device in InputSystem.devices)
        {
            if (device is Mouse or Keyboard) continue;
            var trigger = device.TryGetChildControl<ButtonControl>("trigger");
            if (trigger != null && trigger.wasPressedThisFrame) return true;
        }
        return false;
    }

    static bool CenterRay(out Ray ray)
    {
        var cam = Camera.main;
        if (cam == null)
        {
            ray = default;
            return false;
        }
        ray = cam.ViewportPointToRay(new Vector3(0.5f, 0.5f, 0f));
        return true;
    }

    void Hit(Ray ray)
    {
        if (!Physics.Raycast(ray, out var hit, 8f)) return;
        switch (hit.transform.name)
        {
            case "听参考":
                Hear(false);
                break;
            case "再听自己":
                Hear(true);
                break;
            case "下一句":
                phrase = (phrase + 1) % 3;
                break;
        }
    }

    void Hear(bool selfVersion)
    {
        if (playing != null) StopCoroutine(playing);
        playing = StartCoroutine(PlayPhrase(selfVersion));
    }

    IEnumerator PlayPhrase(bool selfVersion)
    {
        for (var i = 0; i < markers.Length; i++)
            markers[i].position = Homes[i];
        var off = selfVersion ? OffVoice(phrase) : -1;
        if (off >= 0)
            markers[off].position = Homes[off] + new Vector3(off < 2 ? 1.35f : -1.35f, 0f, 0f);
        foreach (var step in PhraseOrder(phrase))
        {
            voices[step].Play();
            yield return new WaitForSeconds(0.32f);
        }
    }

    static int OffVoice(int index) => index == 2 ? 3 : 0;

    static int[] PhraseOrder(int index)
    {
        if (index == 0) return new[] { 0 };
        if (index == 1) return new[] { 0, 1, 2, 3 };
        return new[] { 0, 2, 1, 3 };
    }

    static void Block(string name, Vector3 position, Vector3 scale, Color color, bool solid)
    {
        var go = GameObject.CreatePrimitive(solid ? PrimitiveType.Cube : PrimitiveType.Cube);
        go.name = name;
        go.transform.position = position;
        go.transform.localScale = scale;
        go.GetComponent<Renderer>().material.color = color;
        if (!solid)
        {
            var col = go.GetComponent<Collider>();
            if (col != null) Destroy(col);
        }
    }

    static void Plaque(string name, Vector3 position)
    {
        var go = GameObject.CreatePrimitive(PrimitiveType.Cube);
        go.name = name;
        go.transform.position = position;
        go.transform.localScale = new Vector3(0.42f, 0.12f, 0.04f);
        go.GetComponent<Renderer>().material.color = new Color(0.62f, 0.45f, 0.28f);
        Label(go.transform, name + "字", new Vector3(0f, 0.7f, 0f), name);
    }

    static void Label(Transform parent, string name, Vector3 localPos, string text = null)
    {
        var go = new GameObject(name);
        go.transform.SetParent(parent, false);
        go.transform.localPosition = localPos;
        var mesh = go.AddComponent<TextMesh>();
        mesh.text = text ?? parent.name;
        mesh.characterSize = 0.08f;
        mesh.anchor = TextAnchor.MiddleCenter;
        mesh.color = new Color(1f, 0.94f, 0.82f);
    }

    static AudioClip Tone(float freq, float seconds, bool square, float gain = 0.22f)
    {
        const int rate = 44100;
        var n = Mathf.CeilToInt(rate * seconds);
        var data = new float[n];
        for (var i = 0; i < n; i++)
        {
            var t = i / (float)rate;
            var s = Mathf.Sin(2f * Mathf.PI * freq * t);
            if (square) s = s >= 0f ? 1f : -1f;
            var env = Mathf.Clamp01(t * 20f) * Mathf.Clamp01((seconds - t) * 12f);
            data[i] = s * gain * env;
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
            if (k < rate / 80)
                data[i] = Mathf.Sin(2f * Mathf.PI * 180f * k / rate) * (1f - k / (rate / 80f)) * 0.4f;
        }
        var clip = AudioClip.Create("clicks", n, 1, rate, false);
        clip.SetData(data, 0);
        return clip;
    }
}
