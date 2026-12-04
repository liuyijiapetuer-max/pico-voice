package com.spatialcoach.soundarchitecture.platform

import com.pico.spatial.ui.platform.stub.SpatialStubActivity

/** 频谱窗宿主。内容由 mainApp 里同 id 的 WindowContainer 提供。 */
class SpectrumWindowActivity : SpatialStubActivity()

/** 动态窗宿主。 */
class DynamicsWindowActivity : SpatialStubActivity()

/** 练习提示窗宿主。 */
class CoachWindowActivity : SpatialStubActivity()

/** 一句话提示窗宿主。名字由这个窗口排版。 */
class CueWindowActivity : SpatialStubActivity()
