using System;

/// <summary>
/// 参赛面纯逻辑自检的宿主。
///
/// 本机没有 Unity 编辑器，但「关卡文案」「瞄准选择」「舞台几何」这三组规则
/// 不依赖场景，可以在这里真的跑一遍，把结论变成可复核的输出而不是口头保证。
///
/// 用法：dotnet run --project tools/unity-compile-check/UnityCompileCheck.csproj
/// </summary>
public static class Program
{
    public static int Main()
    {
        var failures = 0;
        failures += Run("关卡文案", StoryBoard.Check);
        failures += Run("瞄准选择", AimResolver.Check);
        failures += Run("舞台几何", StageGeometry.Check);

        Console.WriteLine();
        Console.WriteLine("── 舞台几何明细 ──");
        Console.Write(StageGeometry.Report());

        Console.WriteLine();
        if (failures == 0)
        {
            Console.WriteLine("结果：全部通过");
            return 0;
        }
        Console.WriteLine("结果：" + failures + " 项未通过");
        return 1;
    }

    static int Run(string name, Func<string> check)
    {
        string result;
        try
        {
            result = check();
        }
        catch (Exception e)
        {
            Console.WriteLine("FAIL " + name + "：检查本身抛异常 " + e.GetType().Name + " " + e.Message);
            return 1;
        }

        if (string.IsNullOrEmpty(result))
        {
            Console.WriteLine("PASS " + name);
            return 0;
        }
        Console.WriteLine("FAIL " + name + "：" + result);
        return 1;
    }
}
