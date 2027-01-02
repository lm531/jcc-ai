// 金铲铲注入入门脚本：需 root + frida-server（或虚拟空间/云手机）
// 用法：frida -U -f com.tencent.jkchess -l frida/hook.js --no-pause
/* global Java, Interceptor, Process, Module, ptr */
Java.perform(function () {
    console.log('[+] frida attached, pid=' + Process.id);
    var mods = Process.enumerateModules();
    console.log('[+] modules: ' + mods.length);
    ['libil2cpp.so', 'libunity.so', 'libmain.so', 'libmono.so', 'libcocos2djs.so'].forEach(function (n) {
        mods.forEach(function (m) {
            if (m.name === n) {
                console.log('[+] found ' + n + ' base=' + m.base + ' size=' + m.size);
                if (n === 'libil2cpp.so') {
                    try {
                        var exps = Module.enumerateExports('libil2cpp.so');
                        console.log('[+] libil2cpp exports: ' + exps.length);
                        exps.slice(0, 30).forEach(function (e) { console.log('    ' + e.name + ' @ ' + e.address); });
                    } catch (e) { console.log('[-] enumerateExports err ' + e); }
                }
            }
        });
    });
    // 读取内存示例（先把地址换成实际找到的，如棋盘实体数组）
    // var p = ptr('0x12345678'); var v = p.readPointer(); console.log(v.readInt());
    // 监听触摸/注入示例：直接调 Java 层注入点击
    try {
        var Instrumentation = Java.use('android.app.Instrumentation');
        var inst = Instrumentation.$new();
        // inst.sendPointerSync(MotionEvent.obtain(...))  // 可构造 MotionEvent 注入触摸
        console.log('[+] Instrumentation ready (sendPointerSync available)');
    } catch (e) { console.log('[-] Instrumentation err ' + e); }
});
