using System.Collections;
using UnityEngine;

/// <summary>
/// 声之建筑的可玩切片。Unity OpenXR、Full Space。
/// 编辑器里按住鼠标右键转头，四个声部的左右声跟着变。
/// 真机头动要等 OpenXR 相机接上后再核，这里用的是当前相机朝向。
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
    string line = "单音。先听参考，再听自己。";
    Coroutine playing;

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void Boot()
    {
        if (FindObjectOfType<SoundRoomRig>() != null) return;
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

        cam.transform.position = new Vector3(0f, 1.5f, 0f);
        cam.clearFlags = CameraClearFlags.SolidColor;
        cam.backgroundColor = new Color(0.22f, 0.16f, 0.11f);

        var lampGo = new GameObject("WarmLamp");
        var lamp = lampGo.AddComponent<Light>();
        lamp.type = LightType.Point;
        lamp.color = new Color(1f, 0.82f, 0.55f);
        lamp.intensity = 2.2f;
        lamp.range = 8f;
        lampGo.transform.position = new Vector3(0f, 2.4f, 1.2f);

        var floor = GameObject.CreatePrimitive(PrimitiveType.Cube);
        floor.name = "地板";
        floor.transform.position = new Vector3(0f, 0f, 2f);
        floor.transform.localScale = new Vector3(6f, 0.08f, 6f);
        floor.GetComponent<Renderer>().material.color = new Color(0.45f, 0.32f, 0.2f);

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
            source.spatialBlend = 0f;
            source.playOnAwake = false;
            voices[i] = source;
            markers[i] = go.transform;

            var labelGo = new GameObject(Names[i] + "字");
            labelGo.transform.SetParent(go.transform, false);
            labelGo.transform.localPosition = new Vector3(0f, 0.9f, 0f);
            var mesh = labelGo.AddComponent<TextMesh>();
            mesh.text = Names[i];
            mesh.characterSize = 0.12f;
            mesh.anchor = TextAnchor.MiddleCenter;
            mesh.color = new Color(1f, 0.94f, 0.82f);
        }
    }

    void Update()
    {
        var cam = Camera.main;
        if (cam == null) return;
        if (Input.GetMouseButton(1))
            yaw += Input.GetAxis("Mouse X") * 3.2f;
        cam.transform.rotation = Quaternion.Euler(0f, yaw, 0f);
        UpdatePans(cam);
        for (var i = 0; i < markers.Length; i++)
        {
            if (markers[i] == null) continue;
            var label = markers[i].GetComponentInChildren<TextMesh>();
            if (label != null)
                label.transform.rotation = Quaternion.LookRotation(label.transform.position - cam.transform.position);
        }
    }

    void UpdatePans(Camera cam)
    {
        for (var i = 0; i < voices.Length; i++)
        {
            if (voices[i] == null) continue;
            var to = (voices[i].transform.position - cam.transform.position).normalized;
            voices[i].panStereo = Mathf.Clamp(Vector3.Dot(cam.transform.right, to), -1f, 1f);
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

        line = PhraseName(phrase) + (selfVersion ? "。偏的那个声部离位了。" : "。参考在原位。");
        var order = PhraseOrder(phrase);
        for (var step = 0; step < order.Length; step++)
        {
            voices[order[step]].Play();
            yield return new WaitForSeconds(0.32f);
        }
    }

    static int OffVoice(int index)
    {
        if (index == 0) return 0;
        if (index == 1) return 0;
        return 3;
    }

    static int[] PhraseOrder(int index)
    {
        if (index == 0) return new[] { 0 };
        if (index == 1) return new[] { 0, 1, 2, 3 };
        return new[] { 0, 2, 1, 3 };
    }

    static string PhraseName(int index)
    {
        if (index == 0) return "单音";
        if (index == 1) return "四音";
        return "短句";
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

    void OnGUI()
    {
        var title = new GUIStyle(GUI.skin.label) { fontSize = 22 };
        title.normal.textColor = new Color(1f, 0.93f, 0.8f);
        GUI.Label(new Rect(24, 16, 720, 36), "声之建筑", title);
        GUI.Label(new Rect(24, 52, 760, 28), line + "  按住右键转头。");
        if (GUI.Button(new Rect(24, 88, 140, 44), "听参考")) Hear(false);
        if (GUI.Button(new Rect(176, 88, 140, 44), "再听自己")) Hear(true);
        if (GUI.Button(new Rect(328, 88, 140, 44), "下一句"))
        {
            phrase = (phrase + 1) % 3;
            line = PhraseName(phrase) + "。";
        }
    }
}
