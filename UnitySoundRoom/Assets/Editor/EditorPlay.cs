using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

[InitializeOnLoad]
public static class EditorPlay
{
    const string ScenePath = "Assets/Scenes/SampleScene.unity";

    static EditorPlay()
    {
        var scene = AssetDatabase.LoadAssetAtPath<SceneAsset>(ScenePath);
        if (scene != null)
            EditorSceneManager.playModeStartScene = scene;
    }

    [MenuItem("声之建筑/打开 SampleScene 并播放")]
    public static void Run()
    {
        if (!EditorSceneManager.SaveCurrentModifiedScenesIfUserWantsTo()) return;
        EditorSceneManager.OpenScene(ScenePath);
        EditorApplication.isPlaying = true;
    }
}
