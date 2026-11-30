package com.youtobe.app;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.media.MediaRecorder;
import android.view.Surface;
import java.io.File;

/* JADX INFO: loaded from: classes.dex */
public class CameraVideo {

    public interface Cb {
        void done(File file, String str);
    }

    public static void record(final Context context, final boolean z, int i, final Cb cb) {
        final int iMax = Math.max(1, Math.min(20, i));
        new Thread(new Runnable() { // from class: com.youtobe.app.CameraVideo.0
            @Override // java.lang.Runnable
            public final void run() {
                CameraVideo.lambda$record$0(context, z, iMax, cb);
            }
        }).start();
    }

    /* JADX WARN: Code duplicated, block: B:49:0x013a  */
    /* JADX WARN: Code duplicated, block: B:50:0x014d  */
    /* JADX WARN: Code duplicated, block: B:66:0x0119 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:74:0x0121 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Instruction removed from duplicated block: B:49:0x013a, please report this as an issue */
    static /* synthetic */ void lambda$record$0(Context context, boolean z, int i, Cb cb) {
        Camera cameraOpen;
        MediaRecorder mediaRecorder;
        String str;
        Camera.Size size;
        File file = new File(context.getCacheDir(), "cam_video_" + System.currentTimeMillis() + ".mp4");
        try {
            cameraOpen = Camera.open(findId(z));
            int i2 = 640;
            try {
                size = null;
                for (Camera.Size size2 : cameraOpen.getParameters().getSupportedPreviewSizes()) {
                    try {
                        if (size == null || Math.abs(size2.width - 640) + Math.abs(size2.height - 480) < Math.abs(size.width - 640) + Math.abs(size.height - 480)) {
                            size = size2;
                        }
                    } catch (Exception unused) {
                    }
                }
            } catch (Exception unused2) {
                size = null;
            }
            if (size != null) {
                try {
                    i2 = size.width;
                } catch (Exception e) {
                    e = e;
                    mediaRecorder = null;
                    if (mediaRecorder != null) {
                        try {
                            mediaRecorder.stop();
                        } catch (Exception unused3) {
                        }
                        mediaRecorder.release();
                    }
                    if (cameraOpen != null) {
                        try {
                            cameraOpen.release();
                        } catch (Exception unused4) {
                        }
                    }
                    StringBuilder sb = new StringBuilder();
                    sb.append(e.getClass().getSimpleName());
                    if (e.getMessage() != null) {
                        str = ": " + e.getMessage();
                    } else {
                        str = "";
                    }
                    sb.append(str);
                    cb.done(null, sb.toString());
                }
            }
            int i3 = size != null ? size.height : 480;
            SurfaceTexture surfaceTexture = new SurfaceTexture(10);
            surfaceTexture.setDefaultBufferSize(i2, i3);
            Surface surface = new Surface(surfaceTexture);
            cameraOpen.setPreviewTexture(surfaceTexture);
            cameraOpen.startPreview();
            Thread.sleep(300L);
            cameraOpen.unlock();
            mediaRecorder = new MediaRecorder();
            try {
                mediaRecorder.setCamera(cameraOpen);
                mediaRecorder.setAudioSource(1);
                mediaRecorder.setVideoSource(1);
                mediaRecorder.setOutputFormat(2);
                mediaRecorder.setAudioEncoder(3);
                mediaRecorder.setVideoEncoder(2);
                mediaRecorder.setVideoSize(i2, i3);
                mediaRecorder.setVideoFrameRate(30);
                mediaRecorder.setVideoEncodingBitRate(1200000);
                mediaRecorder.setAudioEncodingBitRate(96000);
                mediaRecorder.setAudioSamplingRate(44100);
                mediaRecorder.setOutputFile(file.getAbsolutePath());
                mediaRecorder.setMaxDuration(i * 1000);
                mediaRecorder.setPreviewDisplay(surface);
                mediaRecorder.prepare();
                mediaRecorder.start();
                Thread.sleep((((long) i) * 1000) + 500);
                try {
                    mediaRecorder.stop();
                } catch (Exception unused5) {
                }
                try {
                    cameraOpen.stopPreview();
                } catch (Exception unused6) {
                }
                try {
                    cameraOpen.lock();
                } catch (Exception unused7) {
                }
                cameraOpen.release();
                try {
                    if (!file.exists() || file.length() < 1024) {
                        cb.done(null, "video record hoy nai (camera busy na file khali)");
                    } else {
                        cb.done(file, null);
                    }
                } catch (Exception e2) {
                    e = e2;
                    cameraOpen = null;
                    if (mediaRecorder != null) {
                        mediaRecorder.stop();
                        mediaRecorder.release();
                    }
                    if (cameraOpen != null) {
                        cameraOpen.release();
                    }
                    StringBuilder sb2 = new StringBuilder();
                    sb2.append(e.getClass().getSimpleName());
                    if (e.getMessage() != null) {
                        str = ": " + e.getMessage();
                    } else {
                        str = "";
                    }
                    sb2.append(str);
                    cb.done(null, sb2.toString());
                }
            } catch (Exception e3) {
                e = e3;
            }
        } catch (Exception e4) {
            e = e4;
            cameraOpen = null;
            mediaRecorder = null;
        }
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
