using System;
using System.Reflection;
using UnityEditor;
using UnityEngine;
using UnityEngine.Audio;

/// <summary>
/// 打开工程时补齐房间混音器：主组下的 Room 组、通往主组的 Send，以及 0.9 秒混响。
/// 暴露参数名 RoomSend，运行时按耳朵在房中的位置改发送量。
/// </summary>
public static class RoomMixerSetup
{
    const string MixerPath = "Assets/Resources/RoomMixer.mixer";

    [MenuItem("声之建筑/生成房间混音器")]
    public static void CreateOrRepair()
    {
        var controllerType = Type.GetType("UnityEditor.Audio.AudioMixerController, UnityEditor.CoreModule")
                             ?? Type.GetType("UnityEditor.Audio.AudioMixerController, UnityEditor");
        if (controllerType == null)
        {
            Debug.LogError("找不到 AudioMixerController，房间混音器保持现有资产。");
            return;
        }

        var mixer = AssetDatabase.LoadAssetAtPath<AudioMixer>(MixerPath);
        if (mixer == null || mixer.FindMatchingGroups("Master").Length == 0)
        {
            if (mixer != null) AssetDatabase.DeleteAsset(MixerPath);
            var create = controllerType.GetMethod(
                "CreateMixerControllerAtPath",
                BindingFlags.Static | BindingFlags.Public | BindingFlags.NonPublic);
            if (create == null)
            {
                Debug.LogError("CreateMixerControllerAtPath 不存在。");
                return;
            }
            mixer = create.Invoke(null, new object[] { MixerPath }) as AudioMixer;
        }

        if (mixer == null)
        {
            Debug.LogError("房间混音器没有生成。");
            return;
        }

        try
        {
            EnsureRoomSend(controllerType, mixer);
        }
        catch (Exception ex)
        {
            Debug.LogWarning("房间混响 Send 未改成编辑器效果，仍使用听者上的残响。" + ex.Message);
        }

        EditorUtility.SetDirty(mixer);
        AssetDatabase.SaveAssets();
        Debug.Log("房间混音器已核对 " + MixerPath);
    }

    [InitializeOnLoadMethod]
    static void Ensure()
    {
        EditorApplication.delayCall += () =>
        {
            var mixer = AssetDatabase.LoadAssetAtPath<AudioMixer>(MixerPath);
            float send;
            if (mixer != null && mixer.FindMatchingGroups("Room").Length > 0 && mixer.GetFloat("RoomSend", out send))
                return;
            CreateOrRepair();
        };
    }

    static void EnsureRoomSend(Type controllerType, AudioMixer mixer)
    {
        var controller = mixer;
        if (mixer.FindMatchingGroups("Room").Length == 0)
        {
            var createGroup = controllerType.GetMethod("CreateNewGroup", BindingFlags.Instance | BindingFlags.Public | BindingFlags.NonPublic);
            var room = createGroup.Invoke(controller, new object[] { "Room", false });
            var master = mixer.FindMatchingGroups("Master")[0];
            var addChild = master.GetType().GetMethod("AddChild", BindingFlags.Instance | BindingFlags.Public | BindingFlags.NonPublic);
            if (addChild != null) addChild.Invoke(master, new[] { room });
        }

        float existing;
        if (mixer.GetFloat("RoomSend", out existing))
            return;

        var roomGroup = mixer.FindMatchingGroups("Room")[0];
        var effectType = Type.GetType("UnityEditor.Audio.AudioMixerEffectController, UnityEditor.CoreModule")
                         ?? Type.GetType("UnityEditor.Audio.AudioMixerEffectController, UnityEditor");
        if (effectType == null) return;
        var reverb = Activator.CreateInstance(effectType, "SFX Reverb");
        var send = Activator.CreateInstance(effectType, "Send");
        var insert = roomGroup.GetType().GetMethod("InsertEffect", BindingFlags.Instance | BindingFlags.Public | BindingFlags.NonPublic);
        insert.Invoke(roomGroup, new[] { reverb, 0 });
        insert.Invoke(roomGroup, new[] { send, 1 });
        var sendTarget = effectType.GetProperty("sendTarget", BindingFlags.Instance | BindingFlags.Public | BindingFlags.NonPublic);
        if (sendTarget != null) sendTarget.SetValue(send, mixer.FindMatchingGroups("Master")[0]);

        var expose = controllerType.GetMethod("AddExposedParameter", BindingFlags.Instance | BindingFlags.Public | BindingFlags.NonPublic);
        var paramGuid = effectType.GetMethod("GetGUIDForMixLevel", BindingFlags.Instance | BindingFlags.Public | BindingFlags.NonPublic);
        if (expose != null && paramGuid != null)
            expose.Invoke(controller, new[] { paramGuid.Invoke(send, null), "RoomSend" });
    }
}
