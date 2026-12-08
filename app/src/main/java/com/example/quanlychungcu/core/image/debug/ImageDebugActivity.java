package com.example.quanlychungcu.core.image.debug;

import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.image.AppConfig;
import com.example.quanlychungcu.core.image.ImageAttachmentView;
import com.example.quanlychungcu.core.image.ImageCompressor;
import com.example.quanlychungcu.core.image.ImagePickerHelper;
import com.example.quanlychungcu.core.image.ImageUploader;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class ImageDebugActivity extends AppCompatActivity {

    private ImageAttachmentView attachmentView;
    private TextView statusView;
    private ImagePickerHelper pickerHelper;
    private final ImageCompressor compressor = new ImageCompressor();
    private final ImageUploader uploader = new ImageUploader();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_debug);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.imageDebugRoot));

        attachmentView = findViewById(R.id.imageAttachmentView);
        statusView = findViewById(R.id.tvUploadDebugStatus);
        MaterialButton uploadButton = findViewById(R.id.btnUploadDebug);

        pickerHelper = new ImagePickerHelper(this, selectedUris -> {
            List<Uri> existing = attachmentView.getSelectedUris();
            List<Uri> combined = new ArrayList<>(existing);
            for (Uri uri : selectedUris) {
                if (combined.size() >= ImagePickerHelper.MAX_IMAGES) {
                    break;
                }
                if (!combined.contains(uri)) {
                    combined.add(uri);
                }
            }
            attachmentView.setSelectedUris(combined);
        });

        attachmentView.setOnAddClickListener(pickerHelper::launch);
        uploadButton.setOnClickListener(view -> uploadSelectedImages());
    }

    private void uploadSelectedImages() {
        List<Uri> selectedUris = attachmentView.getSelectedUris();
        if (selectedUris.isEmpty()) {
            statusView.setText(R.string.image_debug_empty);
            return;
        }

        uploadAt(0, selectedUris, new ArrayList<>());
    }

    private void uploadAt(int index, List<Uri> uris, List<String> secureUrls) {
        if (index >= uris.size()) {
            statusView.setText(getString(R.string.image_debug_success,
                    String.join("\n", secureUrls)));
            return;
        }

        statusView.setText(getString(R.string.image_debug_uploading,
                index + 1, uris.size()));
        compressor.compress(this, uris.get(index), new DataCallback<File>() {
            @Override
            public void onSuccess(File compressedFile) {
                uploader.upload(compressedFile, AppConfig.FOLDER_AVATARS,
                        new DataCallback<String>() {
                            @Override
                            public void onSuccess(String secureUrl) {
                                secureUrls.add(secureUrl);
                                uploadAt(index + 1, uris, secureUrls);
                            }

                            @Override
                            public void onError(String message) {
                                statusView.setText(message);
                            }
                        });
            }

            @Override
            public void onError(String message) {
                statusView.setText(message);
            }
        });
    }
}
