package com.jcc.ai.exec
/** 仅用于自研/明确授权测试环境的执行器。 */
interface AuthorizedExecutor {
    fun execute(action: ExecAction): ExecResult
}
data class ExecAction(val type: String, val x: Float, val y: Float, val meta: Map<String, Any> = emptyMap())
data class ExecResult(val ok: Boolean, val detail: String)
