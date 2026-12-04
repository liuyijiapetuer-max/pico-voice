using UnityEditor;
using UnityEngine;

public static class SoundRoomRulesTest
{
    [MenuItem("声之建筑/检查关卡与瞄准")]
    public static void Run()
    {
        var story = StoryBoard.Check();
        var aim = AimResolver.Check();
        if (story != null || aim != null)
            throw new System.Exception((story ?? "") + (aim ?? ""));
        Debug.Log("声之建筑关卡与瞄准检查通过");
    }
}
