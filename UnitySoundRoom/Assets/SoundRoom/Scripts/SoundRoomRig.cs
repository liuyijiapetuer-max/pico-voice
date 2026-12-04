using UnityEngine;

/// <summary>场景加载后挂上关卡导演。房子、声音、瞄准和界面都在各自的类里。</summary>
public sealed class SoundRoomRig : MonoBehaviour
{
    [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
    static void Boot()
    {
        RunLog.Line("进程启动", "after-scene");
        if (Object.FindAnyObjectByType<StoryDirector>() != null) return;
        if (Object.FindAnyObjectByType<SoundRoomRig>() != null) return;
        var go = new GameObject("声之建筑");
        go.AddComponent<SoundRoomRig>();
        go.AddComponent<StoryDirector>();
    }
}
