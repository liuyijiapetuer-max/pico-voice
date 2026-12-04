/// <summary>三关进度文案。不依赖场景，给收口拆成两条。</summary>
public static class StoryBoard
{
    public static string Progress(int roundIndex, string title, bool closing, bool volumeOut, bool timbreOut)
    {
        if (!closing)
            return "第 " + (roundIndex + 1) + " 关  /  3    " + title;
        var volume = volumeOut ? "音量未合" : "音量已合";
        var timbre = timbreOut ? "音色未合" : "音色已合";
        return "第 3 关  /  3    收口\n" + volume + "    " + timbre;
    }

    public static string Check()
    {
        var pillar = Progress(0, "立柱", false, false, false);
        if (pillar != "第 1 关  /  3    立柱") return "立柱进度不对: " + pillar;
        var wall = Progress(1, "砌墙", false, false, false);
        if (wall != "第 2 关  /  3    砌墙") return "砌墙进度不对: " + wall;
        var both = Progress(2, "收口", true, true, true);
        if (!both.Contains("音量未合") || !both.Contains("音色未合")) return "收口两条都未合: " + both;
        var one = Progress(2, "收口", true, false, true);
        if (!one.Contains("音量已合") || !one.Contains("音色未合")) return "收口只剩音色: " + one;
        return null;
    }
}
