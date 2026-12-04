using System.Collections;
using UnityEngine;
using UnityEngine.EventSystems;
using UnityEngine.InputSystem.UI;
using UnityEngine.UI;

/// <summary>讲台和构件名字。字体只从 Resources 读，不向操作系统要字体名。</summary>
public sealed class HudPresenter
{
    public Text Phase;
    public Text Status;
    public Text Progress;
    public Text Gaze;
    public Font Font;

    public void Build(Transform room, UnityEngine.Events.UnityAction relisten, UnityEngine.Events.UnityAction pull, UnityEngine.Events.UnityAction demo, UnityEngine.Events.UnityAction restart)
    {
        Font = Resources.Load<Font>("SoundRoomChinese");
        if (Font == null)
            Debug.LogWarning("声之建筑缺少 Resources/SoundRoomChinese，中文会缺字。");

        EnsureEventSystem();
        var canvasGo = new GameObject("说明");
        canvasGo.transform.SetParent(room, false);
        var panelPos = new Vector3(0f, 0.72f, 1.45f);
        canvasGo.transform.localPosition = panelPos;
        canvasGo.transform.localRotation = Quaternion.LookRotation(panelPos - new Vector3(0f, 1.55f, 0f));
        canvasGo.transform.localScale = Vector3.one * 0.0011f;
        var canvas = canvasGo.AddComponent<Canvas>();
        canvas.renderMode = RenderMode.WorldSpace;
        canvas.worldCamera = Camera.main;
        var crt = canvasGo.GetComponent<RectTransform>();
        crt.sizeDelta = new Vector2(1500f, 460f);
        canvasGo.AddComponent<GraphicRaycaster>();
        var bg = canvasGo.AddComponent<Image>();
        bg.color = new Color(0.04f, 0.05f, 0.08f, 0.92f);

        var title = UiText(canvasGo.transform, "声之建筑", 48, FontStyle.Bold, new Color(0.93f, 0.96f, 1f));
        title.rectTransform.anchoredPosition = new Vector2(0f, 160f);

        Progress = UiText(canvasGo.transform, "进门", 24, FontStyle.Bold, new Color(0.7f, 0.86f, 1f));
        Progress.rectTransform.anchoredPosition = new Vector2(0f, 100f);
        Progress.rectTransform.sizeDelta = new Vector2(1400f, 64f);

        Phase = UiText(canvasGo.transform, "", 34, FontStyle.Bold, Color.white);
        Phase.rectTransform.anchoredPosition = new Vector2(0f, 42f);

        Status = UiText(canvasGo.transform, "", 26, FontStyle.Normal, new Color(0.88f, 0.92f, 0.96f));
        Status.rectTransform.anchoredPosition = new Vector2(0f, -12f);
        Status.rectTransform.sizeDelta = new Vector2(1360f, 70f);

        Gaze = UiText(canvasGo.transform, "", 22, FontStyle.Bold, new Color(1f, 0.82f, 0.45f));
        Gaze.rectTransform.anchoredPosition = new Vector2(0f, -62f);

        var hint = UiText(canvasGo.transform, "右键转头    左键或回车放回    空格再听    D 演示    R 重来", 20, FontStyle.Normal, new Color(0.62f, 0.74f, 0.84f));
        hint.rectTransform.anchoredPosition = new Vector2(0f, -100f);

        var row = new GameObject("按钮", typeof(RectTransform));
        row.transform.SetParent(canvasGo.transform, false);
        var rowRt = row.GetComponent<RectTransform>();
        rowRt.anchoredPosition = new Vector2(0f, -168f);
        rowRt.sizeDelta = new Vector2(1320f, 78f);
        var layout = row.AddComponent<HorizontalLayoutGroup>();
        layout.spacing = 18f;
        layout.childAlignment = TextAnchor.MiddleCenter;
        layout.childControlWidth = true;
        layout.childControlHeight = true;
        layout.childForceExpandWidth = true;
        layout.childForceExpandHeight = true;
        MakeButton(row.transform, "再听", new Color(0.2f, 0.4f, 0.68f), relisten);
        MakeButton(row.transform, "放回这块", new Color(0.75f, 0.4f, 0.18f), pull);
        MakeButton(row.transform, "演示本关", new Color(0.18f, 0.48f, 0.36f), demo);
        MakeButton(row.transform, "从头", new Color(0.28f, 0.32f, 0.4f), restart);
    }

    public Transform MakeTag(Transform room, string text, Color color)
    {
        var go = new GameObject("标签");
        go.transform.SetParent(room, false);
        go.transform.localScale = Vector3.one * 0.0042f;
        var canvas = go.AddComponent<Canvas>();
        canvas.renderMode = RenderMode.WorldSpace;
        var rt = go.GetComponent<RectTransform>();
        rt.sizeDelta = new Vector2(260f, 72f);
        var bg = go.AddComponent<Image>();
        bg.color = new Color(0.04f, 0.05f, 0.08f, 0.88f);
        var tx = UiText(go.transform, text, 32, FontStyle.Bold, Color.Lerp(color, Color.white, 0.25f));
        tx.rectTransform.anchorMin = Vector2.zero;
        tx.rectTransform.anchorMax = Vector2.one;
        tx.rectTransform.offsetMin = Vector2.zero;
        tx.rectTransform.offsetMax = Vector2.zero;
        go.AddComponent<BillboardFace>();
        return go.transform;
    }

    public static GameObject LoadingCard(string line)
    {
        var font = Resources.Load<Font>("SoundRoomChinese");
        var go = new GameObject("加载");
        var cam = Camera.main;
        if (cam != null)
        {
            go.transform.position = cam.transform.position + cam.transform.forward * 1.1f;
            go.transform.rotation = Quaternion.LookRotation(go.transform.position - cam.transform.position);
        }
        else
        {
            go.transform.position = new Vector3(0f, 1.6f, 1.1f);
        }
        go.transform.localScale = Vector3.one * 0.001f;
        var canvas = go.AddComponent<Canvas>();
        canvas.renderMode = RenderMode.WorldSpace;
        canvas.worldCamera = cam;
        var rt = go.GetComponent<RectTransform>();
        rt.sizeDelta = new Vector2(1400f, 240f);
        var bg = go.AddComponent<Image>();
        bg.color = new Color(0.04f, 0.05f, 0.08f, 0.94f);
        var textGo = new GameObject("字", typeof(RectTransform));
        textGo.transform.SetParent(go.transform, false);
        var tx = textGo.AddComponent<Text>();
        tx.font = font;
        tx.text = line;
        tx.fontSize = 80;
        tx.fontStyle = FontStyle.Bold;
        tx.alignment = TextAnchor.MiddleCenter;
        tx.color = Color.white;
        tx.rectTransform.sizeDelta = new Vector2(1320f, 180f);
        return go;
    }

    public static IEnumerator FadeOut(GameObject card, float seconds)
    {
        if (card == null) yield break;
        var graphics = card.GetComponentsInChildren<Graphic>(true);
        var bases = new Color[graphics.Length];
        for (var i = 0; i < graphics.Length; i++) bases[i] = graphics[i].color;
        var t = 0f;
        var span = Mathf.Max(0.05f, seconds);
        while (t < span)
        {
            t += Time.deltaTime;
            var a = 1f - Mathf.Clamp01(t / span);
            for (var i = 0; i < graphics.Length; i++)
            {
                var c = bases[i];
                c.a *= a;
                graphics[i].color = c;
            }
            yield return null;
        }
        Object.Destroy(card);
    }

    public void SetPhase(string value) { if (Phase != null) Phase.text = value; }
    public void SetStatus(string value) { if (Status != null) Status.text = value; }
    public void SetProgress(string value) { if (Progress != null) Progress.text = value; }
    public void SetGaze(string value) { if (Gaze != null) Gaze.text = value; }

    void MakeButton(Transform parent, string label, Color color, UnityEngine.Events.UnityAction onClick)
    {
        var go = new GameObject(label, typeof(RectTransform), typeof(Image), typeof(Button));
        go.transform.SetParent(parent, false);
        go.GetComponent<Image>().color = color;
        var btn = go.GetComponent<Button>();
        var colors = btn.colors;
        colors.highlightedColor = color * 1.12f;
        colors.pressedColor = color * 0.82f;
        btn.colors = colors;
        btn.onClick.AddListener(onClick);
        var tx = UiText(go.transform, label, 26, FontStyle.Bold, Color.white);
        tx.rectTransform.anchorMin = Vector2.zero;
        tx.rectTransform.anchorMax = Vector2.one;
        tx.rectTransform.offsetMin = Vector2.zero;
        tx.rectTransform.offsetMax = Vector2.zero;
        var le = go.AddComponent<LayoutElement>();
        le.preferredHeight = 70f;
        le.flexibleWidth = 1f;
    }

    Text UiText(Transform parent, string content, int size, FontStyle style, Color color)
    {
        var go = new GameObject("Text", typeof(RectTransform));
        go.transform.SetParent(parent, false);
        var tx = go.AddComponent<Text>();
        tx.font = Font;
        tx.text = content;
        tx.fontSize = size;
        tx.fontStyle = style;
        tx.color = color;
        tx.alignment = TextAnchor.MiddleCenter;
        tx.horizontalOverflow = HorizontalWrapMode.Wrap;
        tx.verticalOverflow = VerticalWrapMode.Overflow;
        tx.raycastTarget = false;
        tx.rectTransform.sizeDelta = new Vector2(1400f, 48f);
        return tx;
    }

    static void EnsureEventSystem()
    {
        if (Object.FindAnyObjectByType<EventSystem>() != null) return;
        var es = new GameObject("EventSystem");
        es.AddComponent<EventSystem>();
        es.AddComponent<InputSystemUIInputModule>();
    }
}

/// <summary>构件名字始终正对头。</summary>
public sealed class BillboardFace : MonoBehaviour
{
    void LateUpdate()
    {
        var cam = Camera.main;
        if (cam == null) return;
        var forward = transform.position - cam.transform.position;
        forward.y = 0f;
        if (forward.sqrMagnitude < 0.001f) return;
        transform.rotation = Quaternion.LookRotation(forward);
    }
}
