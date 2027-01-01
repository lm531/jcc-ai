package com.jcc.ai.state
import com.jcc.ai.vision.VisionResult
/** 连续帧状态跟踪、置信度融合与错误纠正。 */
interface StateManager { fun update(v: VisionResult): TrackedState }
data class TrackedState(val stable: Boolean, val current: Map<String, Any>)
