package com.example.quanlychungcu.core.image;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageLoader {

    private static final int DEFAULT_MAX_WIDTH = 1280;

    private final LruCache<String, Bitmap> memoryCache;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public ImageLoader() {
        int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
        int cacheSize = maxMemory / 8;
        this.memoryCache = new LruCache<String, Bitmap>(cacheSize) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };
        this.executor = Executors.newFixedThreadPool(3);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void load(ImageView imageView, String sourceUrl) {
        load(imageView, sourceUrl, DEFAULT_MAX_WIDTH);
    }

    public void load(ImageView imageView, String sourceUrl, int requestedWidth) {
        if (sourceUrl == null || sourceUrl.isEmpty()) {
            imageView.setImageDrawable(null);
            return;
        }

        int viewWidth = imageView.getWidth();
        int resolvedWidth = viewWidth > 0 ? viewWidth : requestedWidth;
        if (resolvedWidth <= 0) {
            resolvedWidth = DEFAULT_MAX_WIDTH;
        }
        final int targetWidth = resolvedWidth;

        String cacheKey = sourceUrl + "|" + targetWidth;
        Bitmap cached = memoryCache.get(cacheKey);
        if (cached != null) {
            imageView.setImageBitmap(cached);
            return;
        }

        imageView.setTag(cacheKey);
        String transformedUrl = addTransform(sourceUrl, targetWidth);

        executor.execute(() -> {
            Bitmap bitmap = downloadAndDecode(transformedUrl, targetWidth);
            if (bitmap != null) {
                memoryCache.put(cacheKey, bitmap);
            }

            mainHandler.post(() -> {
                Object tag = imageView.getTag();
                if (bitmap != null && tag instanceof String && tag.equals(cacheKey)) {
                    imageView.setImageBitmap(bitmap);
                }
            });
        });
    }

    private Bitmap downloadAndDecode(String urlString, int targetWidth) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);

            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }

            byte[] bytes;
            try (InputStream input = connection.getInputStream();
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
                bytes = output.toByteArray();
            }

            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(new ByteArrayInputStream(bytes), null, bounds);

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = calculateInSampleSize(bounds.outWidth, targetWidth);
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeStream(new ByteArrayInputStream(bytes), null, options);
        } catch (Exception exception) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private int calculateInSampleSize(int width, int targetWidth) {
        int sampleSize = 1;
        while (width / (sampleSize * 2) >= targetWidth && sampleSize < 16) {
            sampleSize *= 2;
        }
        return sampleSize;
    }

    private String addTransform(String sourceUrl, int targetWidth) {
        if (!sourceUrl.contains("/image/upload/")) {
            return sourceUrl;
        }
        return sourceUrl.replace("/image/upload/",
                "/image/upload/c_limit,w_" + targetWidth + ",q_auto,f_auto/");
    }
}
