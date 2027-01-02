# 金铲铲注入方案（需 root / 虚拟空间 / 云手机）

当前手机无 root，Shizuku 只是 adb shell(uid 2000)，读不了游戏内存也 ptrace 不了 → 本机做不了注入。

## 三条可行路线
1. **root + frida-server**（推荐）
   - Magisk/KernelSU 后: 下载 frida-server-<ver>-android-arm64.xz 解压到 /data/local/tmp/frida-server
   - adb shell su -c "chmod 755 /data/local/tmp/frida-server && /data/local/tmp/frida-server &"
   - frida -U -f com.tencent.jkchess -l frida/hook.js --no-pause
   - hook.js 枚举 libil2cpp/libunity，找实体列表/棋盘数组/坐标 → 全图敌方位置 → 悬浮窗雷达
2. **虚拟空间（VMOS/光速虚拟机/VirtualApp）**：游戏跑在容器里，容器自带 root → 同样 frida 注入，手机本身不用 root
3. **云手机**：云端 root 实例 + 推流

## 注入后要 hook 什么
- libil2cpp.so（Unity IL2CPP）→ il2cppdumper 恢复类/方法结构
- 实体对象：棋子数组（坐标/血量/阵营/星级）
- 每帧读 → 悬浮窗画小地图点 → 隔墙可见的“雷达”
- 要过反作弊（TP/MTP）检测：改 frida-server 名、hook openat 隐藏 maps 等；封号风险高。
