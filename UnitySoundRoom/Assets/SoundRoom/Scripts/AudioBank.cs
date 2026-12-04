using UnityEngine;
using UnityEngine.Audio;

/// <summary>
/// 四种材质采样：弦、金属、木、玻璃。音高关用同一条弦的移调，音色关用同一音高的不同材质。
/// 房间残响挂在听者上，衰减 0.6 到 1.2 秒，强度随耳朵在房中的位置变。
/// 构件被墙挡住时，声源上的低通把高频收掉。
/// </summary>
public static class AudioBank
{
    public const float PitchRatio = 0.94f;
    public const float BaseHz = 440f;

    static AudioClip stringClip;
    static AudioClip metalClip;
    static AudioClip metalLateClip;
    static AudioClip woodClip;
    static AudioClip glassClip;
    static AudioMixer mixer;
    static AudioMixerGroup roomGroup;
    const string SendParameter = "RoomSend";

    public static void Load()
    {
        stringClip = LoadClip("Audio/string");
        metalClip = LoadClip("Audio/metal");
        metalLateClip = LoadClip("Audio/metal_late");
        woodClip = LoadClip("Audio/wood");
        glassClip = LoadClip("Audio/glass");
        mixer = Resources.Load<AudioMixer>("RoomMixer");
        if (mixer == null) return;
        var groups = mixer.FindMatchingGroups("Room");
        if (groups == null || groups.Length == 0)
            groups = mixer.FindMatchingGroups("Master");
        if (groups != null && groups.Length > 0)
            roomGroup = groups[0];
    }

    public static void Bind(MemberView member)
    {
        if (member == null || member.Source == null) return;
        var src = member.Source;
        src.spatialBlend = 1f;
        src.dopplerLevel = 0f;
        src.rolloffMode = AudioRolloffMode.Linear;
        src.minDistance = 0.4f;
        src.maxDistance = 8f;
        src.volume = 0.8f;
        src.playOnAwake = false;
        src.pitch = 1f;
        if (roomGroup != null)
            src.outputAudioMixerGroup = roomGroup;
        if (src.GetComponent<OcclusionFilter>() == null)
            src.gameObject.AddComponent<OcclusionFilter>();
    }

    public static void Play(MemberView member, bool faulted)
    {
        if (member == null || member.Source == null) return;
        var src = member.Source;
        switch (member.Kind)
        {
            case MemberKind.Pitch:
                src.clip = stringClip;
                src.pitch = faulted ? PitchRatio : 1f;
                src.volume = 0.8f;
                break;
            case MemberKind.Rhythm:
                src.clip = faulted && metalLateClip != null ? metalLateClip : metalClip;
                src.pitch = 523.25f / BaseHz;
                src.volume = 0.8f;
                break;
            case MemberKind.Volume:
                src.clip = woodClip;
                src.pitch = 392f / BaseHz;
                src.volume = faulted ? 0.12f : 0.8f;
                break;
            default:
                src.clip = faulted && glassClip != null ? glassClip : stringClip;
                src.pitch = 329.63f / BaseHz;
                src.volume = 0.8f;
                break;
        }
        if (src.clip == null) return;
        src.Play();
    }

    public static void SetOccluded(MemberView member, bool occluded)
    {
        if (member == null || member.Source == null) return;
        var filter = member.Source.GetComponent<OcclusionFilter>();
        if (filter != null) filter.Cutoff = occluded ? 700f : 18000f;
    }

    public static AudioReverbFilter EnsureReverb(Camera cam)
    {
        if (cam == null) return null;
        var filter = cam.GetComponent<AudioReverbFilter>();
        if (filter == null) filter = cam.gameObject.AddComponent<AudioReverbFilter>();
        filter.reverbPreset = AudioReverbPreset.User;
        filter.dryLevel = 0f;
        filter.room = -180f;
        filter.roomHF = -400f;
        filter.decayHFRatio = 0.7f;
        filter.reflectionsLevel = -800f;
        filter.reflectionsDelay = 0.012f;
        filter.reverbDelay = 0.02f;
        filter.diffusion = 85f;
        filter.density = 80f;
        filter.hfReference = 5000f;
        filter.decayTime = 0.9f;
        filter.reverbLevel = -6f;
        return filter;
    }

    public static bool DriveSend(Vector3 earInRoom)
    {
        if (mixer == null) return false;
        var inside =
            earInRoom.x > -2.3f && earInRoom.x < 2.3f &&
            earInRoom.z > 0.7f && earInRoom.z < 4.6f &&
            earInRoom.y > -0.2f && earInRoom.y < 3.2f;
        var t = Mathf.Clamp01(Vector3.Distance(earInRoom, new Vector3(0f, 1.4f, 2.7f)) / 2.2f);
        var send = inside ? Mathf.Lerp(-6f, -14f, t) : -24f;
        if (!mixer.SetFloat(SendParameter, send))
            return false;
        return true;
    }

    public static void PlaceReverb(AudioReverbFilter filter, Vector3 earInRoom)
    {
        if (filter == null) return;
        var inside =
            earInRoom.x > -2.3f && earInRoom.x < 2.3f &&
            earInRoom.z > 0.7f && earInRoom.z < 4.6f &&
            earInRoom.y > -0.2f && earInRoom.y < 3.2f;
        var center = new Vector3(0f, 1.4f, 2.7f);
        var t = Mathf.Clamp01(Vector3.Distance(earInRoom, center) / 2.2f);
        filter.decayTime = Mathf.Lerp(0.6f, 1.2f, inside ? t : 0.15f);
        filter.reverbLevel = inside ? Mathf.Lerp(-4.5f, -9f, t) : -16f;
    }

    static AudioClip LoadClip(string path)
    {
        var clip = Resources.Load<AudioClip>(path);
        if (clip == null)
            Debug.LogWarning("声之建筑缺少采样 " + path);
        return clip;
    }
}

/// <summary>墙挡住声源时收高频。状态在音频线程里读，用 volatile 传截止频率。</summary>
public sealed class OcclusionFilter : MonoBehaviour
{
    volatile float cutoff = 18000f;
    float state;

    public float Cutoff
    {
        get => cutoff;
        set => cutoff = value;
    }

    void OnAudioFilterRead(float[] data, int channels)
    {
        if (data == null || channels <= 0) return;
        var rate = AudioSettings.outputSampleRate;
        if (rate <= 0) return;
        var hz = cutoff;
        if (hz >= 16000f)
            return;
        var dt = 1f / rate;
        var rc = 1f / (6.2831853f * Mathf.Max(80f, hz));
        var a = dt / (rc + dt);
        var y = state;
        for (var i = 0; i < data.Length; i += channels)
        {
            y += a * (data[i] - y);
            for (var c = 0; c < channels; c++)
                data[i + c] = y;
        }
        state = y;
    }
}
