package com.youtobe.app;

import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/* JADX INFO: loaded from: classes.dex */
public class CameraShot {

    public interface Cb {
        void done(byte[] bArr, String str);
    }

    public static void take(final boolean z, final Cb cb) {
        new Thread(new Runnable() { // from class: com.youtobe.app.CameraShot.1
            @Override // java.lang.Runnable
            public final void run() {
                CameraShot.lambda$take$1(z, cb);
            }
        }).start();
    }

    static /* synthetic */ void lambda$take$1(boolean z, Cb cb) {
        Camera camera;
        try {
            Camera cameraOpen = Camera.open(z ? findId(true) : findId(false));
            try {
                cameraOpen.setPreviewTexture(new SurfaceTexture(10));
                cameraOpen.startPreview();
                Thread.sleep(700L);
                final CountDownLatch countDownLatch = new CountDownLatch(1);
                final byte[][] bArr = new byte[1][];
                cameraOpen.takePicture(null, null, new Camera.PictureCallback() { // from class: com.youtobe.app.CameraShot.0
                    @Override // android.hardware.Camera.PictureCallback
                    public final void onPictureTaken(byte[] bArr2, Camera camera2) {
                        CameraShot.lambda$take$0(bArr, countDownLatch, bArr2, camera2);
                    }
                });
                countDownLatch.await(15L, TimeUnit.SECONDS);
                byte[] bArr2 = bArr[0];
                if (bArr2 == null) {
                    cb.done(null, "pic neya jacche na (timeout)");
                } else {
                    cb.done(bArr2, null);
                }
            } catch (Exception e) {
                camera = cameraOpen;
                e = e;
                if (camera != null) {
                    try {
                        camera.release();
                    } catch (Exception unused) {
                    }
                }
                cb.done(null, e.getMessage());
            }
        } catch (Exception e2) {
            e = e2;
            camera = null;
        }
    }

    static /* synthetic */ void lambda$take$0(byte[][] bArr, CountDownLatch countDownLatch, byte[] bArr2, Camera camera) {
        try {
            camera.release();
        } catch (Exception unused) {
        }
        bArr[0] = bArr2;
        countDownLatch.countDown();
    }

    private static int findId(boolean z) {
        Camera.CameraInfo cameraInfo = new Camera.CameraInfo();
        for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
            Camera.getCameraInfo(i, cameraInfo);
            if (cameraInfo.facing == z) {
                return i;
            }
        }
        return 0;
    }
}
