# 声之建筑 · 当前装进模拟器的包

这是 Android 空间舞台，包名 `com.spatialcoach.soundarchitecture`。不是参赛面 Unity 包。

- 文件：`app/build/outputs/apk/debug/app-debug.apk`
- 字节：32417534
- SHA256：`9F8876F4720EDDBCE2C5C76534C85904D790DA8C447C102A52A1946A316C9018`
- 构建时间：2026-12-04 15:18:45
- 日志里的构建戳：`2026-12-04T15:18:31+08:00`
- 版本：1.0
- 所在提交：`90007ef3eced25e3185fbc60976da63b4ff104d2`
- 工作区：这次安装包含尚未提交的必改改动，SHA256 对不上该提交的树

模拟器：`emulator-5554`，冷启动日志（pid 6218）：

```
15:18:55.941 event=进程启动 version=1.0 built=2026-12-04T15:18:31+08:00 pid=6218
15:18:58.520 event=空间会话就绪 stage=SOUNDARCHITECTURE
15:19:02.766 event=场景构建完成 bands=36
15:19:02.797 event=关卡开始 回放
15:19:03.695 event=首帧渲染完成 ms=5224
```

从进程启动到首帧约 7.8 秒。加载期间舞台上写着「声之建筑正在搭好」。关卡结束在离开回放时写。异常只在出错时写。
