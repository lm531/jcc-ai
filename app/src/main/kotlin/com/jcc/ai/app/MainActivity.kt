package com.jcc.ai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*

/** 首页仪表盘骨架：授权、启动/停止、状态、决策显示。 */
class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContent {
            var running by remember { mutableStateOf(false) }
            Column {
                Text(if (running) "运行中" else "已停止")
                Button(onClick = { running = !running }) { Text(if (running) "停止" else "开始") }
            }
        }
    }
}
