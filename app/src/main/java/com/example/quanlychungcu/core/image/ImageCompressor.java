package com.example.quanlychungcu.core.image;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.example.quanlychungcu.core.common.DataCallback;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageCompressor {

    private static final int MAX_EDGE = 1280;
    private static final int JPEG_QUALITY = 80;

    private final ExecutorService executor;
    private final Handler mainHandler;

    public ImageCompressor() {
        this(Executors.newSingleThreadExecutor(), new Handler(Looper.getMainLooper()));
    }

    ImageCompressor(ExecutorService executor, Handler mainHandler) {
        this.executor = executor;
        this.mainHandler = mainHandler;
    }

    public void compress(Context context, Uri uri, DataCallback<File> callback) {
        executor.execute(() -> {
            try {
                Bitmap original = decode(context, uri);
                if (original == null) {
                    error(callback, "Không thể đọc ảnh đã chọn");
                    return;
                }

                Bitmap scaled = scale(original);
                File output = new File(context.getCacheDir(), "compressed_" + System.currentTimeMillis() + ".jpg");

                try (FileOutputStream stream = new FileOutputStream(output)) {
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)) {
                        throw new IOException("Không thể nén ảnh");
                    }
                }

                if (scaled != original) {
                    scaled.recycle();
                }
                original.recycle();

                mainHandler.post(() -> callback.onSuccess(output));
            } catch (Exception exception) {
                error(callback, "Không thể nén ảnh");
            }
        });
    }

    private Bitmap decode(Context context, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            if (stream == null) {
                return null;
            }
            BitmapFactory.decodeStream(stream, null, bounds);
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight);
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            if (stream == null) {
                return null;
            }
            return BitmapFactory.decodeStream(stream, null, options);
        }
    }

    private int calculateInSampleSize(int width, int height) {
        int sampleSize = 1;
        int largestEdge = Math.max(width, height);
        while (largestEdge / sampleSize > MAX_EDGE) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private Bitmap scale(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int largestEdge = Math.max(width, height);
        if (largestEdge <= MAX_EDGE) {
            return bitmap;
        }

        float scale = (float) MAX_EDGE / (float) largestEdge;
        int scaledWidth = Math.round(width * scale);
        int scaledHeight = Math.round(height * scale);
        return Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true);
    }

    private void error(DataCallback<File> callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
