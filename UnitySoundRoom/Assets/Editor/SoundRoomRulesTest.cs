using UnityEditor;
using UnityEngine;

public static class SoundRoomRulesTest
{
    [MenuItem("声之建筑/检查关卡与瞄准")]
    public static void Run()
    {
        var story = StoryBoard.Check();
        var aim = AimResolver.Check();
        var stage = StageGeometry.Check();
        if (story != null || aim != null || stage != null)
            throw new System.Exception((story ?? "") + (aim ?? "") + (stage ?? ""));
        Debug.Log("声之建筑关卡与瞄准检查通过");
        Debug.Log(StageGeometry.Report());
    }
}
