package com.spatialcoach.soundarchitecture.audio

/**
 * 应用的三个阶段。
 *
 * WELCOME：先说清这间房子能替用户做什么，再让用户选身份。
 * PRACTICE：学音乐的人。跟一句练习，房间当仪表，再录一遍看差别。
 * PROFESSIONAL：专业音乐人。导入录音，走进频谱找问题段，修前后对照。
 */
enum class AppPhase {
    WELCOME,
    PRACTICE,
    PROFESSIONAL,
}
