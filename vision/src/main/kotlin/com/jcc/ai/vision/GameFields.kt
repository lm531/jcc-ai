package com.jcc.ai.vision

/** 带元信息的识别字段：值、置信度、时间戳、来源、是否有效。 */
data class Field<T>(
    val value: T,
    val confidence: Float,
    val timestampMs: Long,
    val source: String,
    val valid: Boolean = confidence >= 0.5f
)

/** 完整识别状态（每个字段都有来源和时效，旧数据不会被当成最新值）。 */
data class GameStateFields(
    val gold: Field<Int>? = null,
    val hp: Field<Int>? = null,
    val level: Field<Int>? = null,
    val xp: Field<Int>? = null,
    val round: Field<String>? = null
)
