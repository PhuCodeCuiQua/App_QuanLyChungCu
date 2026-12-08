package com.example.quanlychungcu.core.image;

import android.net.Uri;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.ArrayList;
import java.util.List;

public final class ImagePickerHelper {

    public static final int MAX_IMAGES = 3;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickerLauncher;

    public ImagePickerHelper(ActivityResultCaller caller) {
        this(caller, null);
    }

    public ImagePickerHelper(ActivityResultCaller caller, ActivityResultCallback<List<Uri>> callback) {
        pickerLauncher = caller.registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES),
                selectedUris -> {
                    if (callback != null) {
                        callback.onActivityResult(normalize(selectedUris));
                    }
                });
    }

    public void launch() {
        pickerLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
    }

    private List<Uri> normalize(List<Uri> selectedUris) {
        List<Uri> result = new ArrayList<>();
        if (selectedUris == null) {
            return result;
        }
        for (Uri uri : selectedUris) {
            if (uri != null && result.size() < MAX_IMAGES) {
                result.add(uri);
            }
        }
        return result;
    }
}
