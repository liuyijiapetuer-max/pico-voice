using UnityEngine;

public enum MemberKind
{
    Pitch = 0,
    Rhythm = 1,
    Volume = 2,
    Timbre = 3
}

/// <summary>一块构件：原位、离位、声源和名字。关卡流程只改这些字段。</summary>
public sealed class MemberView
{
    public MemberKind Kind;
    public string Name;
    public string Fault;
    public Transform Root;
    public Vector3 Home;
    public Vector3 Away;
    public Quaternion HomeRot;
    public Quaternion AwayRot;
    public AudioSource Source;
    public Renderer Shell;
    public Light Lamp;
    public Transform Label;
    public bool Out;
    public MaterialPropertyBlock Block;
}
