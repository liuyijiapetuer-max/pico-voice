using UnityEngine;

/// <summary>启动序列。设备上在 logcat 里过滤 SoundArchitecture。</summary>
public static class RunLog
{
    public const string Built = "2026-12-04";

    public static void Line(string eventName, string detail)
    {
        Debug.Log("SoundArchitecture event=" + eventName + " version=" + Application.version + " built=" + Built + " " + (detail ?? ""));
    }
}
