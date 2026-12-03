using System;
using System.IO;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.XR.OpenXR;
using UnityEngine.XR.OpenXR.Features;

public static class ContestBuild
{
    const string ApkPath = @"D:\pico\builds\soundroom.apk";
    const string ScenePath = "Assets/Scenes/SampleScene.unity";

    [MenuItem("声之建筑/打 Android APK")]
    public static void BuildApk()
    {
        if (EditorApplication.isPlaying || EditorApplication.isPlayingOrWillChangePlaymode)
        {
            EditorApplication.isPlaying = false;
            // Give the editor a tick to leave play mode before opening scenes.
            for (var i = 0; i < 50 && (EditorApplication.isPlaying || EditorApplication.isPlayingOrWillChangePlaymode); i++)
                System.Threading.Thread.Sleep(50);
        }

        Directory.CreateDirectory(Path.GetDirectoryName(ApkPath));
        EditorUserBuildSettings.SwitchActiveBuildTarget(BuildTargetGroup.Android, BuildTarget.Android);
        EditorUserBuildSettings.buildAppBundle = false;
        FixOpenXrForAndroid();
        // Validation reads selectedBuildTargetGroup (often Standalone); enable Composition Layers on both.
        EnableCompositionLayers(BuildTargetGroup.Android);
        EnableCompositionLayers(BuildTargetGroup.Standalone);
        FixSampleSceneCamera();

        var options = new BuildPlayerOptions
        {
            scenes = new[] { ScenePath },
            locationPathName = ApkPath,
            target = BuildTarget.Android,
            options = BuildOptions.None
        };
        var report = BuildPipeline.BuildPlayer(options);
        Debug.Log("ContestBuild result=" + report.summary.result + " size=" + report.summary.totalSize + " path=" + ApkPath);
        if (report.summary.result != BuildResult.Succeeded)
            throw new Exception("Android build failed: " + report.summary.result);
    }

    static void EnableCompositionLayers(BuildTargetGroup group)
    {
        var settings = OpenXRSettings.GetSettingsForBuildTargetGroup(group);
        if (settings == null) return;
        foreach (var feature in settings.GetFeatures<OpenXRFeature>())
        {
            if (feature == null) continue;
            var full = feature.GetType().FullName ?? feature.GetType().Name;
            if (full.IndexOf("CompositionLayers", StringComparison.OrdinalIgnoreCase) >= 0)
            {
                feature.enabled = true;
                EditorUtility.SetDirty(feature);
                Debug.Log("Enable Composition Layers on " + group + ": " + full);
            }
        }
        EditorUtility.SetDirty(settings);
        AssetDatabase.SaveAssets();
    }

    [MenuItem("声之建筑/修复 OpenXR 校验")]
    public static void FixOpenXrForAndroid()
    {
        var settings = OpenXRSettings.GetSettingsForBuildTargetGroup(BuildTargetGroup.Android);
        if (settings == null)
        {
            Debug.LogError("OpenXRSettings Android missing");
            return;
        }

        foreach (var feature in settings.GetFeatures<OpenXRFeature>())
        {
            if (feature == null) continue;
            var full = feature.GetType().FullName ?? feature.GetType().Name;

            // PICO loader only accepts PICO Touch profiles.
            if (full.IndexOf("Interactions.", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("InteractionProfile", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("ControllerProfile", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("DPadInteraction", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("PalmPose", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("EyeGaze", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("HandCommon", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("HandInteraction", StringComparison.OrdinalIgnoreCase) >= 0
                || full.IndexOf("MicrosoftHand", StringComparison.OrdinalIgnoreCase) >= 0)
            {
                var keep = full.IndexOf("PICO4UltraControllerProfile", StringComparison.OrdinalIgnoreCase) >= 0
                           || full.IndexOf("PICO4ControllerProfile", StringComparison.OrdinalIgnoreCase) >= 0;
                feature.enabled = keep;
                Debug.Log((keep ? "Keep " : "Off  ") + full);
                continue;
            }

            if (full.IndexOf("Passthrough", StringComparison.OrdinalIgnoreCase) >= 0)
            {
                feature.enabled = false;
                Debug.Log("Off  " + full);
            }

            if (full.IndexOf("CompositionLayers", StringComparison.OrdinalIgnoreCase) >= 0)
            {
                feature.enabled = true;
                Debug.Log("Keep " + full);
            }
        }

        EditorUtility.SetDirty(settings);
        AssetDatabase.SaveAssets();
    }

    static void FixSampleSceneCamera()
    {
        var scene = EditorSceneManager.OpenScene(ScenePath);
        var changed = false;
        foreach (var cam in UnityEngine.Object.FindObjectsByType<Camera>(FindObjectsSortMode.None))
        {
            // 未开透视时 alpha=0 会在真机/头显上直接黑屏
            cam.clearFlags = CameraClearFlags.SolidColor;
            cam.backgroundColor = new Color(0.015f, 0.02f, 0.035f, 1f);
            changed = true;
        }
        if (changed)
        {
            EditorSceneManager.MarkSceneDirty(scene);
            EditorSceneManager.SaveScene(scene);
            Debug.Log("SampleScene cameras set to solid color alpha 0");
        }
    }
}
