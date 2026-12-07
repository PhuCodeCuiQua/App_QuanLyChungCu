package com.example.quanlychungcu.core.image;

import android.os.Handler;
import android.os.Looper;

import com.example.quanlychungcu.core.common.DataCallback;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ImageUploader {

    private final ExecutorService executor;
    private final Handler mainHandler;

    public ImageUploader() {
        this(Executors.newFixedThreadPool(2), new Handler(Looper.getMainLooper()));
    }

    ImageUploader(ExecutorService executor, Handler mainHandler) {
        this.executor = executor;
        this.mainHandler = mainHandler;
    }

    public void upload(File file, String folder, DataCallback<String> callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String boundary = "----QuanLyChungCu" + System.currentTimeMillis();
                URL url = new URL(AppConfig.UPLOAD_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                try (OutputStream output = connection.getOutputStream()) {
                    writeField(output, boundary, "upload_preset", AppConfig.UPLOAD_PRESET);
                    writeField(output, boundary, "folder", folder);
                    writeFile(output, boundary, file);

                    String closingBoundary = "--" + boundary + "--\r\n";
                    output.write(closingBoundary.getBytes(StandardCharsets.UTF_8));
                }

                int statusCode = connection.getResponseCode();
                InputStream responseStream = statusCode >= 400
                        ? connection.getErrorStream()
                        : connection.getInputStream();
                String response = readResponse(responseStream);

                if (statusCode < 200 || statusCode >= 300) {
                    error(callback, readServerError(response));
                    return;
                }

                JSONObject json = new JSONObject(response);
                String secureUrl = json.optString("secure_url", "");
                if (secureUrl.isEmpty()) {
                    error(callback, "Cloudinary không trả về đường dẫn ảnh");
                    return;
                }

                mainHandler.post(() -> callback.onSuccess(secureUrl));
            } catch (Exception exception) {
                error(callback, "Không thể tải ảnh lên");
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private void writeField(OutputStream output, String boundary, String name, String value) throws Exception {
        String part = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                + value + "\r\n";
        output.write(part.getBytes(StandardCharsets.UTF_8));
    }

    private void writeFile(OutputStream output, String boundary, File file) throws Exception {
        String header = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n";
        output.write(header.getBytes(StandardCharsets.UTF_8));

        try (FileInputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
        }
        output.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private String readResponse(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }
        return response.toString();
    }

    private String readServerError(String response) {
        try {
            JSONObject json = new JSONObject(response);
            JSONObject error = json.optJSONObject("error");
            if (error != null) {
                String message = error.optString("message", "");
                if (!message.isEmpty()) {
                    return message;
                }
            }
        } catch (Exception ignored) {
        }
        return "Không thể tải ảnh lên";
    }

    private void error(DataCallback<String> callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
