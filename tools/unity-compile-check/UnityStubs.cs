// ─────────────────────────────────────────────────────────────────────────────
// UnityStubs.cs — 只为「编译校验」存在的 Unity API 桩件。
//
// 用途：本机没有 Unity 编辑器时，用 dotnet 把 UnitySoundRoom/Assets 下的脚本
// 真编译一遍，提前抓出语法错误、方法名写错、参数个数不对、缺少 using 等问题。
// 它不是运行时替代品，也不能替代真机验收。
//
// 覆盖范围：声之建筑参赛面脚本实际用到的 API。新增脚本用到新 API 时，在这里补一条。
// ─────────────────────────────────────────────────────────────────────────────
using System;
using System.Collections;
using System.Collections.Generic;

namespace UnityEngine
{
    public struct Vector2
    {
        public float x, y;
        public Vector2(float x, float y) { this.x = x; this.y = y; }
        public static Vector2 zero => new Vector2(0, 0);
        public static Vector2 one => new Vector2(1, 1);
        public float magnitude => Mathf.Sqrt(x * x + y * y);
        public static Vector2 operator *(Vector2 a, float b) => new Vector2(a.x * b, a.y * b);
    }

    public struct Vector3
    {
        public float x, y, z;
        public Vector3(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
        public static Vector3 zero => new Vector3(0, 0, 0);
        public static Vector3 one => new Vector3(1, 1, 1);
        public static Vector3 up => new Vector3(0, 1, 0);
        public static Vector3 forward => new Vector3(0, 0, 1);
        public static Vector3 right => new Vector3(1, 0, 0);
        public float magnitude => Mathf.Sqrt(x * x + y * y + z * z);
        public float sqrMagnitude => x * x + y * y + z * z;
        public Vector3 normalized { get { var m = magnitude; return m < 1e-6f ? zero : new Vector3(x / m, y / m, z / m); } }
        public void Normalize() { var n = normalized; x = n.x; y = n.y; z = n.z; }
        public static Vector3 Normalize(Vector3 v) => v.normalized;
        public static float Distance(Vector3 a, Vector3 b) => (a - b).magnitude;
        public static float Angle(Vector3 from, Vector3 to)
        {
            var d = Mathf.Clamp(from.normalized.x * to.normalized.x + from.normalized.y * to.normalized.y + from.normalized.z * to.normalized.z, -1f, 1f);
            return Mathf.Acos(d) * Mathf.Rad2Deg;
        }
        public static Vector3 Cross(Vector3 a, Vector3 b) => zero;
        public static float Dot(Vector3 a, Vector3 b) => a.x * b.x + a.y * b.y + a.z * b.z;
        public static Vector3 Scale(Vector3 a, Vector3 b) => new Vector3(a.x * b.x, a.y * b.y, a.z * b.z);
        public static Vector3 LerpUnclamped(Vector3 a, Vector3 b, float t) => a + (b - a) * t;
        public static Vector3 Lerp(Vector3 a, Vector3 b, float t) => a + (b - a) * Mathf.Clamp01(t);
        public static Vector3 operator +(Vector3 a, Vector3 b) => new Vector3(a.x + b.x, a.y + b.y, a.z + b.z);
        public static Vector3 operator -(Vector3 a, Vector3 b) => new Vector3(a.x - b.x, a.y - b.y, a.z - b.z);
        public static Vector3 operator -(Vector3 a) => new Vector3(-a.x, -a.y, -a.z);
        public static Vector3 operator *(Vector3 a, float b) => new Vector3(a.x * b, a.y * b, a.z * b);
        public static Vector3 operator *(float b, Vector3 a) => a * b;
        public static Vector3 operator /(Vector3 a, float b) => new Vector3(a.x / b, a.y / b, a.z / b);
        public static bool operator ==(Vector3 a, Vector3 b) => a.x == b.x && a.y == b.y && a.z == b.z;
        public static bool operator !=(Vector3 a, Vector3 b) => !(a == b);
        public override bool Equals(object o) => o is Vector3 v && this == v;
        public override int GetHashCode() => x.GetHashCode() ^ y.GetHashCode() ^ z.GetHashCode();
        public override string ToString() => "(" + x + ", " + y + ", " + z + ")";
        public string ToString(string format) => ToString();
    }

    public struct Vector4
    {
        public float x, y, z, w;
        public Vector4(float x, float y, float z, float w) { this.x = x; this.y = y; this.z = z; this.w = w; }
    }

    public struct Quaternion
    {
        public float x, y, z, w;
        public Quaternion(float x, float y, float z, float w) { this.x = x; this.y = y; this.z = z; this.w = w; }
        public static Quaternion identity => new Quaternion(0, 0, 0, 1);
        public static Quaternion Euler(float x, float y, float z) => identity;
        public static Quaternion LookRotation(Vector3 forward) => identity;
        public static Quaternion LookRotation(Vector3 forward, Vector3 up) => identity;
        public static Quaternion Slerp(Quaternion a, Quaternion b, float t) => t < 0.5f ? a : b;
        public static Quaternion Lerp(Quaternion a, Quaternion b, float t) => t < 0.5f ? a : b;
        public static Quaternion Inverse(Quaternion q) => q;
        public static Quaternion Euler(float x, float y, float z, float w) => identity;
        public static Vector3 operator *(Quaternion q, Vector3 v) => v;
        public static Vector3 eulerAngles { get => Vector3.zero; set { } }
    }

    public struct Color
    {
        public float r, g, b, a;
        public Color(float r, float g, float b, float a) { this.r = r; this.g = g; this.b = b; this.a = a; }
        public Color(float r, float g, float b) : this(r, g, b, 1f) { }
        public static Color white => new Color(1, 1, 1, 1);
        public static Color black => new Color(0, 0, 0, 1);
        public static Color clear => new Color(0, 0, 0, 0);
        public static Color red => new Color(1, 0, 0, 1);
        public static Color green => new Color(0, 1, 0, 1);
        public static Color blue => new Color(0, 0, 1, 1);
        public static Color Lerp(Color a, Color b, float t) => a + (b - a) * Mathf.Clamp01(t);
        public static Color operator +(Color a, Color b) => new Color(a.r + b.r, a.g + b.g, a.b + b.b, a.a + b.a);
        public static Color operator -(Color a, Color b) => new Color(a.r - b.r, a.g - b.g, a.b - b.b, a.a - b.a);
        public static Color operator *(Color a, float b) => new Color(a.r * b, a.g * b, a.b * b, a.a * b);
        public static Color operator *(float b, Color a) => a * b;
    }

    public struct Color32
    {
        public byte r, g, b, a;
        public Color32(byte r, byte g, byte b, byte a) { this.r = r; this.g = g; this.b = b; this.a = a; }
        public static implicit operator Color(Color32 c) => new Color(c.r / 255f, c.g / 255f, c.b / 255f, c.a / 255f);
        public static implicit operator Color32(Color c) => new Color32(
            (byte)Mathf.Clamp(Mathf.RoundToInt(c.r * 255f), 0, 255),
            (byte)Mathf.Clamp(Mathf.RoundToInt(c.g * 255f), 0, 255),
            (byte)Mathf.Clamp(Mathf.RoundToInt(c.b * 255f), 0, 255),
            (byte)Mathf.Clamp(Mathf.RoundToInt(c.a * 255f), 0, 255));
    }

    public static class Mathf
    {
        public const float PI = 3.14159265f;
        public const float Infinity = float.PositiveInfinity;
        public static float Clamp(float v, float lo, float hi) => v < lo ? lo : (v > hi ? hi : v);
        public static int Clamp(int v, int lo, int hi) => v < lo ? lo : (v > hi ? hi : v);
        public static float Clamp01(float v) => v < 0f ? 0f : (v > 1f ? 1f : v);
        public static float Lerp(float a, float b, float t) => a + (b - a) * Clamp01(t);
        public static float LerpAngle(float a, float b, float t) => Lerp(a, b, t);
        public static float MoveTowards(float a, float b, float d) => a + (b - a) * Clamp01(d);
        public static float Max(float a, float b) => a > b ? a : b;
        public static int Max(int a, int b) => a > b ? a : b;
        public static float Min(float a, float b) => a < b ? a : b;
        public static int Min(int a, int b) => a < b ? a : b;
        public static float Abs(float v) => v < 0f ? -v : v;
        public static int Abs(int v) => v < 0 ? -v : v;
        public static float Sqrt(float v) => (float)Math.Sqrt(v);
        public static float Sin(float v) => (float)Math.Sin(v);
        public static float Cos(float v) => (float)Math.Cos(v);
        public static float Atan2(float y, float x) => (float)Math.Atan2(y, x);
        public static float Acos(float v) => (float)Math.Acos(v);
        public static float Asin(float v) => (float)Math.Asin(v);
        public static float Tan(float v) => (float)Math.Tan(v);
        public static float Pow(float a, float b) => (float)Math.Pow(a, b);
        public static float SmoothStep(float from, float to, float t)
        {
            var u = Clamp01(t);
            u = u * u * (3f - 2f * u);
            return Lerp(from, to, u);
        }
        public static int RoundToInt(float v) => (int)Math.Round(v);
        public static int FloorToInt(float v) => (int)Math.Floor(v);
        public static int CeilToInt(float v) => (int)Math.Ceiling(v);
        public const float Deg2Rad = 0.0174532924f;
        public const float Rad2Deg = 57.29578f;
    }

    public static class Debug
    {
        public static void Log(object message) { }
        public static void LogWarning(object message) { }
        public static void LogError(object message) { }
        public static void LogException(Exception e) { }
    }

    public static class Application
    {
        public static string version => "0.0";
        public static bool runInBackground { get; set; }
        public static int targetFrameRate { get; set; }
        public static bool isEditor => true;
        public static bool isPlaying => true;
    }

    public static class SystemInfo
    {
        public static string deviceModel => "stub";
        public static string deviceName => "stub";
    }

    public static class Screen
    {
        public static int width => 1920;
        public static int height => 1080;
    }

    public static class QualitySettings
    {
        public static int antiAliasing { get; set; }
    }

    public static class Time
    {
        public static float deltaTime => 1f / 60f;
        public static float time => 0f;
        public static float unscaledDeltaTime => 1f / 60f;
    }

    public static class Resources
    {
        public static T Load<T>(string path) where T : Object => null;
        public static T[] LoadAll<T>(string path) where T : Object => new T[0];
    }

    public class Object
    {
        public string name { get; set; }
        public static void Destroy(Object obj) { }
        public static void DontDestroyOnLoad(Object target) { }
        public static void DestroyImmediate(Object obj) { }
        public static T FindAnyObjectByType<T>() where T : Object => null;
        public static T FindObjectOfType<T>() where T : Object => null;
        public static T[] FindObjectsByType<T>(FindObjectsSortMode mode) where T : Object => new T[0];
        public static T[] FindObjectsByType<T>() where T : Object => new T[0];
    }

    public enum FindObjectsSortMode { None, InstanceID, Name }

    public class Component : Object
    {
        public Transform transform => null;
        public GameObject gameObject => null;
        public T GetComponent<T>() where T : Component => null;
        public T GetComponentInChildren<T>() where T : Component => null;
        public T[] GetComponentsInChildren<T>(bool includeInactive) where T : Component => new T[0];
        public T[] GetComponents<T>() where T : Component => new T[0];
        public bool TryGetComponent<T>(out T c) where T : Component { c = null; return false; }
    }

    public class Behaviour : Component { public bool enabled { get; set; } = true; }
    public class MonoBehaviour : Behaviour
    {
        public Coroutine StartCoroutine(IEnumerator routine) => null;
        public void StopCoroutine(IEnumerator routine) { }
        public void StopCoroutine(Coroutine c) { }
        public void StopAllCoroutines() { }
        public void Invoke(string method, float time) { }
        public void CancelInvoke() { }
    }

    public class Coroutine { }

    public class WaitForSeconds { public WaitForSeconds(float seconds) { } }
    public class WaitForSecondsRealtime { public WaitForSecondsRealtime(float t) { } }
    public class WaitForEndOfFrame { }

    public class GameObject : Object
    {
        public GameObject() { }
        public GameObject(string name) { }
        public GameObject(string name, params Type[] components) { }
        public string tag { get; set; } = "Untagged";
        public Transform transform => null;
        public bool activeSelf => true;
        public bool activeInHierarchy => true;
        public void SetActive(bool value) { }
        public T AddComponent<T>() where T : Component => null;
        public Component AddComponent(Type t) => null;
        public T GetComponent<T>() where T : Component => null;
        public T[] GetComponents<T>() where T : Component => new T[0];
        public T[] GetComponentsInChildren<T>(bool includeInactive) where T : Component => new T[0];
        public T[] GetComponentsInChildren<T>() where T : Component => new T[0];
        public static GameObject Find(string name) => null;
        public static GameObject CreatePrimitive(PrimitiveType type) => null;
    }

    public class Transform : Component
    {
        public Vector3 position { get; set; }
        public Vector3 localPosition { get; set; }
        public Quaternion rotation { get; set; }
        public Quaternion localRotation { get; set; }
        public Vector3 localScale { get; set; }
        public Vector3 lossyScale => Vector3.one;
        public Vector3 forward => Vector3.forward;
        public Vector3 right => Vector3.right;
        public Vector3 up => Vector3.up;
        public Transform parent { get; set; }
        public Transform root { get; set; }
        public int childCount => 0;
        public void SetParent(Transform p) { }
        public void SetParent(Transform p, bool worldPositionStays) { }
        public void SetPositionAndRotation(Vector3 p, Quaternion r) { }
        public Transform Find(string n) => null;
        public Vector3 InverseTransformPoint(Vector3 p) => p;
        public Vector3 TransformPoint(Vector3 p) => p;
        public Transform GetChild(int i) => null;
    }

    public class RectTransform : Transform
    {
        public Vector2 sizeDelta { get; set; }
        public Vector2 anchorMin { get; set; }
        public Vector2 anchorMax { get; set; }
        public Vector2 offsetMin { get; set; }
        public Vector2 offsetMax { get; set; }
        public Vector2 anchoredPosition { get; set; }
    }

    public enum PrimitiveType { Sphere, Capsule, Cylinder, Cube, Plane, Quad }

    public class Renderer : Component
    {
        public Material sharedMaterial { get; set; }
        public Material material { get; set; }
        public bool enabled { get; set; } = true;
        public void GetPropertyBlock(MaterialPropertyBlock block) { }
        public void SetPropertyBlock(MaterialPropertyBlock block) { }
        public void SetPropertyBlock(MaterialPropertyBlock block, int materialIndex) { }
    }

    public class Material : Object
    {
        public Material(Shader shader) { }
        public Shader shader { get; set; }
        public Color color { get; set; }
        public bool HasProperty(string name) => false;
        public bool HasProperty(int id) => false;
        public void SetColor(string name, Color value) { }
        public void SetColor(int id, Color value) { }
        public void SetFloat(string name, float value) { }
        public void SetFloat(int id, float value) { }
        public float GetFloat(string name) => 0f;
        public float GetFloat(int id) => 0f;
        public void SetVector(string name, Vector3 value) { }
        public void SetVector(int id, Vector3 value) { }
        public Color GetColor(string name) => Color.white;
        public Color GetColor(int id) => Color.white;
    }

    public class Shader : Object
    {
        public static Shader Find(string name) => null;
        public static int PropertyToID(string name) => name.GetHashCode();
    }

    public class MaterialPropertyBlock
    {
        public void SetColor(int id, Color value) { }
        public void SetColor(string name, Color value) { }
        public Color GetColor(int id) => Color.white;
        public void SetFloat(int id, float value) { }
        public void Clear() { }
    }

    public enum LightType { Spot, Directional, Point, Area }
    public enum LightShadows { None, Hard, Soft }
    public enum LightShadowResolution { FromQualitySettings, Low, Medium, High, VeryHigh }

    public class Light : Behaviour
    {
        public LightType type { get; set; }
        public Color color { get; set; }
        public float intensity { get; set; }
        public float range { get; set; }
        public float spotAngle { get; set; }
        public LightShadows shadows { get; set; }
        public bool shadowSoftness { get; set; }
        public Vector3 forward => Vector3.forward;
    }

    public enum CameraClearFlags { Skybox, SolidColor, Depth, Nothing }
    public enum StereoTargetEyeMask { None, Left, Right, Both }

    public class Camera : Behaviour
    {
        public static Camera main => null;
        public float fieldOfView { get; set; }
        public float nearClipPlane { get; set; }
        public float farClipPlane { get; set; }
        public CameraClearFlags clearFlags { get; set; }
        public Color backgroundColor { get; set; }
        public StereoTargetEyeMask stereoTargetEye { get; set; }
        public int targetDisplay { get; set; }
        public int depth { get; set; }
        public bool allowMSAA { get; set; }
        public RenderTexture targetTexture { get; set; }
        public AudioListener audioListener => null;
        public void Render() { }
        public Ray ScreenPointToRay(Vector3 pos) => default;
    }

    public class RenderTexture : Object { }

    public class AudioClip : Object
    {
        public static AudioClip Create(string name, int lengthSamples, int channels, int frequency, bool stream) => null;
        public bool SetData(float[] data, int offsetSamples) => true;
    }

    public enum AudioRolloffMode { Logarithmic, Linear, Custom }

    public class AudioSource : Behaviour
    {
        public AudioClip clip { get; set; }
        public float pitch { get; set; } = 1f;
        public float volume { get; set; } = 1f;
        public float spatialBlend { get; set; }
        public float dopplerLevel { get; set; }
        public AudioRolloffMode rolloffMode { get; set; }
        public float minDistance { get; set; }
        public float maxDistance { get; set; }
        public bool playOnAwake { get; set; }
        public bool loop { get; set; }
        public bool isPlaying => false;
        public Audio.AudioMixerGroup outputAudioMixerGroup { get; set; }
        public void Play() { }
        public void Stop() { }
        public void PlayOneShot(AudioClip clip) { }
    }

    public class AudioListener : Behaviour { }

    public enum AudioReverbPreset { Off, Generic, SmallRoom, MediumRoom, LargeRoom, Hall, User }

    public class AudioReverbFilter : Behaviour
    {
        public AudioReverbPreset reverbPreset { get; set; }
        public float dryLevel { get; set; }
        public float room { get; set; }
        public float roomHF { get; set; }
        public float decayHFRatio { get; set; }
        public float reflectionsLevel { get; set; }
        public float reflectionsDelay { get; set; }
        public float reverbLevel { get; set; }
        public float reverbDelay { get; set; }
        public float diffusion { get; set; }
        public float density { get; set; }
        public float hfReference { get; set; }
        public float decayTime { get; set; }
    }

    public class AudioReverbZone : Behaviour
    {
        public Vector3 center { get; set; }
        public Vector3 size { get; set; }
        public float reverbSize { get; set; }
        public float reverbDensity { get; set; }
        public float reverbDryLevel { get; set; }
        public float reverbRoom { get; set; }
        public float reverbRoomHF { get; set; }
    }

    public static class AudioSettings { public static int outputSampleRate => 48000; }

    public class Collider : Component { public bool enabled { get; set; } = true; }
    public class BoxCollider : Collider { }
    public class MeshCollider : Collider { }

    public struct RaycastHit { public Collider collider; public Vector3 point; public float distance; }

    public static class Physics
    {
        public static RaycastHit[] RaycastAll(Vector3 origin, Vector3 direction) => new RaycastHit[0];
        public static RaycastHit[] RaycastAll(Vector3 origin, Vector3 direction, float maxDistance) => new RaycastHit[0];
        public static RaycastHit[] RaycastAll(Vector3 origin, Vector3 direction, float maxDistance, int layerMask) => new RaycastHit[0];
        public static bool Raycast(Vector3 origin, Vector3 direction, out RaycastHit hitInfo) { hitInfo = default; return false; }
        public static bool Raycast(Vector3 origin, Vector3 direction, out RaycastHit hitInfo, float maxDistance) { hitInfo = default; return false; }
    }

    public static class RenderSettings
    {
        public static Rendering.AmbientMode ambientMode { get; set; }
        public static Color ambientLight { get; set; }
        public static bool fog { get; set; }
        public static FogMode fogMode { get; set; }
        public static Color fogColor { get; set; }
        public static float fogDensity { get; set; }
    }

    public enum FogMode { Linear, Exponential, ExponentialSquared }

    public class Font : Object
    {
        public static Font CreateDynamicFontFromOSFont(string[] names, int size) => null;
        public static Font CreateDynamicFontFromOSFont(string name, int size) => null;
        public bool HasCharacter(char c) => true;
    }

    public enum FontStyle { Normal, Bold, Italic, BoldAndItalic }
    public enum TextAnchor { UpperLeft, UpperCenter, UpperRight, MiddleLeft, MiddleCenter, MiddleRight, LowerLeft, LowerCenter, LowerRight }
    public enum HorizontalWrapMode { Wrap, Overflow }
    public enum VerticalWrapMode { Truncate, Overflow }
    public enum RenderMode { ScreenSpaceOverlay, ScreenSpaceCamera, WorldSpace }

    public class Canvas : Behaviour
    {
        public RenderMode renderMode { get; set; }
        public Camera worldCamera { get; set; }
        public int sortingOrder { get; set; }
        public float planeDistance { get; set; }
    }

    public struct ColorBlock
    {
        public Color normalColor { get; set; }
        public Color highlightedColor { get; set; }
        public Color pressedColor { get; set; }
        public Color selectedColor { get; set; }
        public Color disabledColor { get; set; }
        public float colorMultiplier { get; set; }
        public float fadeDuration { get; set; }
    }

    public class Sprite : Object { }

    public class Texture2D : Object
    {
        public Texture2D(int width, int height) { }
        public int width { get; }
        public int height { get; }
        public void SetPixel(int x, int y, Color color) { }
        public Color GetPixel(int x, int y) => Color.white;
        public void Apply() { }
    }

    public class ScriptableObject : Object
    {
        public static T CreateInstance<T>() where T : ScriptableObject => null;
    }

    public enum RuntimeInitializeLoadType { AfterSceneLoad, BeforeSceneLoad, AfterAssembliesLoaded, BeforeSplashScreen, SubsystemRegistration }

    [AttributeUsage(AttributeTargets.Method)]
    public sealed class RuntimeInitializeOnLoadMethodAttribute : Attribute
    {
        public RuntimeInitializeOnLoadMethodAttribute() { }
        public RuntimeInitializeOnLoadMethodAttribute(RuntimeInitializeLoadType loadType) { }
    }

    [AttributeUsage(AttributeTargets.Field)]
    public sealed class SerializeFieldAttribute : Attribute { }

    public struct Ray
    {
        public Vector3 origin;
        public Vector3 direction;
        public Ray(Vector3 origin, Vector3 direction) { this.origin = origin; this.direction = direction; }
        public Vector3 GetPoint(float distance) => origin + direction * distance;
    }
}

namespace UnityEngine.Rendering
{
    public enum AmbientMode { Skybox = 1, Trilight = 2, Flat = 3, Custom = 4 }
}

namespace UnityEngine.Events
{
    public delegate void UnityAction();
    public delegate void UnityAction<T>(T arg);
}

namespace UnityEngine.Audio
{
    public class AudioMixer : Object
    {
        public AudioMixerGroup[] FindMatchingGroups(string name) => new AudioMixerGroup[0];
        public bool SetFloat(string name, float value) => false;
        public float GetFloat(string name) => 0f;
        public void ClearFloat(string name) { }
    }

    public class AudioMixerGroup : Object { public AudioMixerGroup[] children => new AudioMixerGroup[0]; }
}

namespace UnityEngine.EventSystems
{
    public class UIBehaviour : MonoBehaviour { }
    public class BaseInputModule : UIBehaviour { }
    public class EventSystem : UIBehaviour
    {
        public static EventSystem current => null;
        public bool IsPointerOverGameObject() => false;
        public bool IsPointerOverGameObject(int pointerId) => false;
    }
}

namespace UnityEngine.InputSystem
{
    public class InputDevice
    {
        public string name { get; set; } = "stub";
        public bool added { get; set; }
        public T TryGetChildControl<T>(string path) where T : class => null;
    }

    public class InputDeviceCollection : IEnumerable<InputDevice>
    {
        public int Count => 0;
        public InputDevice this[int index] => null;
        public IEnumerator<InputDevice> GetEnumerator() => new List<InputDevice>().GetEnumerator();
        System.Collections.IEnumerator System.Collections.IEnumerable.GetEnumerator() => GetEnumerator();
    }

    public static class InputSystem
    {
        public static InputDeviceCollection devices => new InputDeviceCollection();
    }

    public class Keyboard : InputDevice
    {
        public static Keyboard current => null;
        public Controls.KeyControl spaceKey { get; }
        public Controls.KeyControl enterKey { get; }
        public Controls.KeyControl eKey { get; }
        public Controls.KeyControl dKey { get; }
        public Controls.KeyControl rKey { get; }
        public Controls.KeyControl digit1Key { get; }
        public Controls.KeyControl digit2Key { get; }
        public Controls.KeyControl digit3Key { get; }
        public Controls.KeyControl digit4Key { get; }
        public Controls.KeyControl leftShiftKey { get; }
    }

    public class Mouse : InputDevice
    {
        public static Mouse current => null;
        public Controls.ButtonControl leftButton { get; }
        public Controls.ButtonControl rightButton { get; }
        public Controls.ButtonControl middleButton { get; }
        public Controls.Vector2Control delta { get; }
        public Vector2 position { get; set; }
    }
}

namespace UnityEngine.InputSystem.Controls
{
    public class ButtonControl
    {
        public bool wasPressedThisFrame { get; }
        public bool isPressed { get; }
        public bool wasReleasedThisFrame { get; }
        public float ReadValue() => 0f;
    }

    public class KeyControl : ButtonControl { }
    public class Vector2Control { public Vector2 ReadValue() => Vector2.zero; }
}

namespace UnityEngine.InputSystem.UI
{
    public class InputSystemUIInputModule : EventSystems.BaseInputModule { }
}

namespace UnityEngine.XR
{
    public static class XRSettings
    {
        public static bool isDeviceActive => false;
        public static bool enabled => false;
    }
}

namespace UnityEngine.XR.Management
{
    public class XRManager
    {
        public bool isInitializationComplete { get; }
        public XRLoader activeLoader { get; }
        public IEnumerator InitializeLoader() => null;
        public void StartSubsystems() { }
        public void StopSubsystems() { }
        public void DeinitializeLoader() { }
    }

    public class XRLoader { }

    public class XRGeneralSettings
    {
        public static XRGeneralSettings Instance => null;
        public XRManager Manager { get; }
    }
}

namespace UnityEngine.UI
{
    public class Text : Graphic
    {
        public string text { get; set; } = string.Empty;
        public Font font { get; set; }
        public int fontSize { get; set; }
        public FontStyle fontStyle { get; set; }
        public TextAnchor alignment { get; set; }
        public HorizontalWrapMode horizontalOverflow { get; set; }
        public VerticalWrapMode verticalOverflow { get; set; }
        public bool resizeTextForBestFit { get; set; }
    }

    public class Image : Graphic { }
    public class RawImage : Graphic { }
    public class Graphic : Behaviour
    {
        public Color color { get; set; } = Color.white;
        public bool raycastTarget { get; set; }
        public RectTransform rectTransform => null;
    }
    public class Selectable : Graphic { public ColorBlock colors { get; set; } }
    public class Button : Selectable { public ButtonClickedEvent onClick { get; set; } = new ButtonClickedEvent(); }
    public class ButtonClickedEvent { public void AddListener(UnityEngine.Events.UnityAction call) { } }
    public class LayoutElement : Behaviour { public float preferredHeight { get; set; } public float flexibleWidth { get; set; } }
    public class HorizontalLayoutGroup : Behaviour
    {
        public float spacing { get; set; }
        public TextAnchor childAlignment { get; set; }
        public bool childControlWidth { get; set; }
        public bool childControlHeight { get; set; }
        public bool childForceExpandWidth { get; set; }
        public bool childForceExpandHeight { get; set; }
    }
    public class GraphicRaycaster : Behaviour { }
}
