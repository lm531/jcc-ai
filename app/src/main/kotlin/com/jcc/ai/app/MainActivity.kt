package com.jcc.ai.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jcc.ai.vision.Sh
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        CrashDump.install(applicationContext)
        super.onCreate(b)
        val pipeline = PipelineHolder.get(applicationContext)
        val dm = resources.displayMetrics
        pipeline.setScreenSize(maxOf(dm.widthPixels, dm.heightPixels), minOf(dm.widthPixels, dm.heightPixels))
        setContent { MaterialTheme { Screen(pipeline) } }
    }
}

@Composable
fun Screen(p: Pipeline) {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { tick++; delay(400) } }
    val refreshTick = tick   // 读取 tick，订阅状态变化以驱动界面重组
    val ctx = LocalContext.current
    val overlay = remember { OverlayStatus(ctx) }
    LaunchedEffect(Unit) {
        while (true) {
            if (p.running) {
                overlay.show()
                val s = p.bridge.stable
                overlay.update("金币 ${s.gold} 等级 ${s.level} 回合 ${s.round} 商店 ${s.shop.joinToString("/")}")
            } else overlay.hide()
            delay(500)
        }
    }
    val granted = Sh.granted()
    val alive = Sh.alive()
    val st = p.bridge.stable
    val raw = p.lastResult
    val dec = p.lastDecision
    val err = p.lastError

    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
        Text("金铲铲 AI 分析（实时）", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text("Shizuku: ${if (alive) "已连接" else "未连接"} / ${if (granted) "已授权" else "未授权"}")
        Text("运行: ${if (p.running) p.lastStatus else "已停止"}")
        Row {
            Button(onClick = { if (alive && !granted) Sh.requestPermission(1001) else if (p.running) p.stop() else p.start() }) {
                Text(if (!alive) "Shizuku 未连接" else if (!granted) "授权 Shizuku" else if (p.running) "停止" else "开始")
            }
            Spacer(Modifier.height(0.dp))
        }
        Row { Text("自动操作(升级/买牌) "); Switch(checked = p.autoOps, onCheckedChange = { p.autoOps = it }) }
        Button(onClick = { ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName))) }) { Text("悬浮窗授权") }
        Spacer(Modifier.height(6.dp))
        Text("帧数: ${p.frames}  本轮耗时: ${p.ocrMs}ms")
        Text("游戏状态（稳定）: 金币=${st.gold} 等级=${st.level} 回合=${st.round} 血量=${st.hp}")
        Text("商店: ${st.shop.joinToString(" / ").ifEmpty { "—" }}")
        raw?.let {
            Text("OCR 原始: conf=${"%.2f".format(it.confidence)} gold=${it.gold} level=${it.level} round=${it.round}")
            Text("卡片: " + it.shop.joinToString(" ") { c -> (c.name ?: "?") + "@" + "%.2f".format(c.confidence) })
        }
        dec?.let {
            Text("推荐: ${it.recommended.action}（${"%.2f".format(it.recommended.score)}）")
            Text("理由: ${it.recommended.reason}")
            it.candidates.forEach { c -> Text(" - ${c.action} 分${"%.2f".format(c.score)} 风险:${c.risk}") }
        }
        err?.let { Text("错误: $it") }
    }
}
