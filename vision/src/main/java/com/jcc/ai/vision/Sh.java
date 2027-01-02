package com.jcc.ai.vision;

import android.util.Log;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.ParcelFileDescriptor;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;

/** Shizuku shell 通道：截屏 / 点击 / 滑动。 */
public class Sh {
    public static boolean alive() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean granted() {
        if (!alive()) return false;
        try {
            return Shizuku.isPreV11()
                    || Shizuku.checkSelfPermission()
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestPermission(int code) {
        try {
            Shizuku.requestPermission(code);
        } catch (Throwable ignored) {
        }
    }

    private static IShizukuService service() {
        return IShizukuService.Stub.asInterface(Shizuku.getBinder());
    }

    public static class R {
        public int code;
        public byte[] out;
        public byte[] err;
    }

    public static R run(String cmd, long timeoutMs) throws Exception {
        IShizukuService s = service();
        if (s == null) throw new IllegalStateException("Shizuku 服务不可用");
        final IRemoteProcess rp = s.newProcess(new String[]{"sh", "-c", cmd}, null, null);
        final InputStream in =
                new ParcelFileDescriptor.AutoCloseInputStream(rp.getInputStream());
        final InputStream er =
                new ParcelFileDescriptor.AutoCloseInputStream(rp.getErrorStream());
        final ByteArrayOutputStream bo = new ByteArrayOutputStream();
        final ByteArrayOutputStream be = new ByteArrayOutputStream();
        Thread t1 = new Thread(() -> pipe(in, bo));
        Thread t2 = new Thread(() -> pipe(er, be));
        t1.start();
        t2.start();
        int code = rp.waitFor();
        t1.join(timeoutMs);
        t2.join(200);
        R r = new R();
        r.code = code;
        r.out = bo.toByteArray();
        r.err = be.toByteArray();
        try {
            rp.destroy();
        } catch (Throwable ignored) {
        }
        return r;
    }

    private static void pipe(InputStream is, ByteArrayOutputStream bo) {
        byte[] buf = new byte[8192];
        try {
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
        } catch (Throwable ignored) {
        } finally {
            try {
                is.close();
            } catch (Throwable ignored) {
            }
        }
    }

    public static String sh(String cmd) {
        try {
            return new String(run(cmd, 15000).out, "UTF-8");
        } catch (Throwable t) {
            Log.w("Shizuku", "shell 失败: " + t.getMessage());
            return "";
        }
    }

    public static Bitmap capture() {
        try {
            R r = run("screencap", 15000);
            if (r.out != null && r.out.length >= 12) {
                java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(r.out).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                int w = bb.getInt(0), h = bb.getInt(4);
                if (w > 0 && h > 0 && w <= 20000 && h <= 20000) {
                    long need = (long) w * h * 4L;
                    int header = (int) (r.out.length - need);
                    if (header >= 12 && header <= 64) {
                        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        bmp.copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(r.out, header, (int) need));
                        return bmp;
                    }
                }
            }
            R r2 = run("screencap -p", 15000);
            if (r2.out == null || r2.out.length < 100) return null;
            return BitmapFactory.decodeByteArray(r2.out, 0, r2.out.length);
        } catch (Throwable t) {
            Log.w("Shizuku", "截屏失败: " + t.getMessage());
            return null;
        }
    }

    public static void tap(float x, float y) {
        sh("input tap " + (int) x + " " + (int) y);
    }

    public static void keyevent(int code) { sh("input keyevent " + code); }

    public static void swipe(float x1, float y1, float x2, float y2, int ms) {
        sh("input swipe " + (int) x1 + " " + (int) y1 + " " + (int) x2 + " " + (int) y2
                + " " + ms);
    }
}
