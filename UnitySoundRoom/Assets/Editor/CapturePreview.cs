using System.IO;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

public static class CapturePreview
{
    const string ScenePath = "Assets/Scenes/SampleScene.unity";
    const string OutPath = "Build/soundroom-usable.png";
    const string Flag = "SoundRoom.CapturePreview";

    [MenuItem("声之建筑/截图预览")]
    public static void Run()
    {
        var full = Path.GetFullPath(Path.Combine(Application.dataPath, "..", OutPath));
        SessionState.SetString(Flag + ".path", full);
        SessionState.SetBool(Flag, true);
        if (EditorApplication.isPlaying)
            EditorApplication.isPlaying = false;
        EditorSceneManager.OpenScene(ScenePath);
        EditorApplication.isPlaying = true;
    }

    [InitializeOnLoadMethod]
    static void Hook()
    {
        EditorApplication.playModeStateChanged -= OnPlay;
        EditorApplication.playModeStateChanged += OnPlay;
    }

    static void OnPlay(PlayModeStateChange state)
    {
        if (state != PlayModeStateChange.EnteredPlayMode) return;
        if (!SessionState.GetBool(Flag, false)) return;
        SessionState.SetBool(Flag, false);
        var host = new GameObject("CapturePreviewHost");
        host.AddComponent<CapturePreviewRunner>().Begin(SessionState.GetString(Flag + ".path", ""));
    }
}

public sealed class CapturePreviewRunner : MonoBehaviour
{
    string path;

    public void Begin(string outPath)
    {
        path = outPath;
        StartCoroutine(Go());
    }

    System.Collections.IEnumerator Go()
    {
        yield return new WaitForSeconds(3.0f);
        var cam = Camera.main;
        if (cam == null)
        {
            Debug.LogError("CapturePreview: no Camera.main");
            Quit();
            yield break;
        }

        // 保证截图像素不透明、有 MSAA
        var bg = cam.backgroundColor;
        bg.a = 1f;
        cam.backgroundColor = bg;
        cam.allowMSAA = true;
        QualitySettings.antiAliasing = 4;

        const int w = 1920;
        const int h = 1080;
        var rt = new RenderTexture(w, h, 24, RenderTextureFormat.ARGB32)
        {
            antiAliasing = 4,
            filterMode = FilterMode.Bilinear
        };
        var prev = cam.targetTexture;
        cam.targetTexture = rt;
        for (var i = 0; i < 3; i++)
        {
            cam.Render();
            yield return null;
        }
        cam.targetTexture = prev;

        RenderTexture.active = rt;
        var tex = new Texture2D(w, h, TextureFormat.RGB24, false);
        tex.ReadPixels(new Rect(0, 0, w, h), 0, 0);
        tex.Apply();
        RenderTexture.active = null;
        rt.Release();
        Object.Destroy(rt);

        Directory.CreateDirectory(Path.GetDirectoryName(path));
        File.WriteAllBytes(path, tex.EncodeToPNG());
        Object.Destroy(tex);
        Debug.Log("CapturePreview wrote " + path + " size=" + new FileInfo(path).Length);
        Quit();
    }

    void Quit()
    {
        EditorApplication.isPlaying = false;
        EditorApplication.delayCall += () => EditorApplication.Exit(0);
    }
}
