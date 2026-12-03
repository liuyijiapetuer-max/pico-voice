using System.Collections;
using UnityEngine;
using UnityEngine.XR.Management;

/// <summary>
/// 手机无 PICO OpenXR 运行时时不要自动拉 XR（否则黑屏）。
/// 检测到 PICO runtime 再手动 Initialize。
/// </summary>
public static class XrPhoneFallback
{
    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.BeforeSceneLoad)]
    static void Boot()
    {
        // 场景加载前尽量关掉失败的 XR 残留
        try
        {
            if (!HasPicoOpenXrRuntime())
            {
                var mgr = XRGeneralSettings.Instance != null ? XRGeneralSettings.Instance.Manager : null;
                if (mgr != null)
                {
                    if (mgr.isInitializationComplete)
                    {
                        mgr.StopSubsystems();
                        mgr.DeinitializeLoader();
                    }
                }
                Debug.Log("XrPhoneFallback: no PICO runtime → flat phone mode");
            }
        }
        catch (System.Exception e)
        {
            Debug.LogWarning("XrPhoneFallback: " + e.Message);
        }
    }

    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void AfterScene()
    {
        var go = new GameObject("XrPhoneFallback");
        Object.DontDestroyOnLoad(go);
        go.AddComponent<XrPhoneFallbackRunner>();
    }

    public static bool HasPicoOpenXrRuntime()
    {
#if UNITY_ANDROID && !UNITY_EDITOR
        try
        {
            using var unityPlayer = new AndroidJavaClass("com.unity3d.player.UnityPlayer");
            using var activity = unityPlayer.GetStatic<AndroidJavaObject>("currentActivity");
            using var pm = activity.Call<AndroidJavaObject>("getPackageManager");
            // 存在则不会抛
            pm.Call<AndroidJavaObject>("getPackageInfo", "com.pico.xr.openxr_runtime", 0);
            return true;
        }
        catch
        {
            return false;
        }
#else
        return false;
#endif
    }
}

public sealed class XrPhoneFallbackRunner : MonoBehaviour
{
    void Start()
    {
        StartCoroutine(MaybeStartXr());
    }

    IEnumerator MaybeStartXr()
    {
        if (!XrPhoneFallback.HasPicoOpenXrRuntime())
        {
            ForceFlatCameras();
            yield break;
        }

        var settings = XRGeneralSettings.Instance;
        if (settings == null || settings.Manager == null) yield break;
        var mgr = settings.Manager;
        if (!mgr.isInitializationComplete)
        {
            yield return mgr.InitializeLoader();
        }
        if (mgr.activeLoader != null)
            mgr.StartSubsystems();
        else
            ForceFlatCameras();
    }

    static void ForceFlatCameras()
    {
        foreach (var cam in Object.FindObjectsByType<Camera>(FindObjectsSortMode.None))
        {
            cam.stereoTargetEye = StereoTargetEyeMask.None;
            cam.targetDisplay = 0;
            cam.clearFlags = CameraClearFlags.SolidColor;
            var c = cam.backgroundColor;
            c.a = 1f;
            if (c.r + c.g + c.b < 0.001f)
                c = new Color(0.015f, 0.02f, 0.035f, 1f);
            cam.backgroundColor = c;
            cam.enabled = true;
        }
    }
}
