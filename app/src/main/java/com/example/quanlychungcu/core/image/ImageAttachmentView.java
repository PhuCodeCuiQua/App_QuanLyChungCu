package com.example.quanlychungcu.core.image;

import android.content.Context;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.example.quanlychungcu.R;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public final class ImageAttachmentView extends LinearLayout {

    private final List<Uri> selectedUris = new ArrayList<>();
    private final LinearLayout thumbnails;
    private final MaterialButton addButton;
    private OnAddClickListener addClickListener;
    private OnRemoveClickListener removeClickListener;

    public ImageAttachmentView(Context context) {
        this(context, null);
    }

    public ImageAttachmentView(Context context, AttributeSet attrs) {
        super(context, attrs);
        LayoutInflater.from(context).inflate(R.layout.view_image_attachment, this, true);
        thumbnails = findViewById(R.id.attachmentThumbnails);
        addButton = findViewById(R.id.btnChooseAttachment);
        addButton.setOnClickListener(
                view -> {
                    if (addClickListener != null) {
                        addClickListener.onAddClick();
                    }
                });

        render();
    }

    public void setSelectedUris(List<Uri> uris) {
        selectedUris.clear();
        if (uris != null) {
            int count = Math.min(uris.size(), ImagePickerHelper.MAX_IMAGES);
            for (int index = 0; index < count; index++) {
                Uri uri = uris.get(index);
                if (uri != null) {
                    selectedUris.add(uri);
                }
            }
        }
        render();
    }

    public List<Uri> getSelectedUris() {
        return new ArrayList<>(selectedUris);
    }

    public void setOnAddClickListener(OnAddClickListener listener) {
        addClickListener = listener;
    }

    public void setOnRemoveClickListener(OnRemoveClickListener listener) {
        removeClickListener = listener;
    }

    private void render() {
        thumbnails.removeAllViews();
        for (int index = 0; index < selectedUris.size(); index++) {
            addThumbnail(index);
        }

        boolean limitReached = selectedUris.size() >= ImagePickerHelper.MAX_IMAGES;
        addButton.setEnabled(!limitReached);
        addButton.setText(
                limitReached
                        ? getResources().getString(R.string.image_limit_reached)
                        : getResources().getString(R.string.image_choose));
    }

    private void addThumbnail(int index) {
        FrameLayout item =
                (FrameLayout)
                        LayoutInflater.from(getContext())
                                .inflate(R.layout.item_image_attachment, thumbnails, false);
        ImageView thumbnail = item.findViewById(R.id.ivAttachmentThumbnail);
        thumbnail.setImageURI(selectedUris.get(index));
        item.findViewById(R.id.btnRemoveAttachment).setOnClickListener(v -> removeImage(index));
        thumbnails.addView(item);
    }

    private void removeImage(int index) {
        if (index >= selectedUris.size()) return;
        selectedUris.remove(index);
        render();
        if (removeClickListener != null) removeClickListener.onRemoveClick(index);
    }

    public interface OnAddClickListener {
        void onAddClick();
    }

    public interface OnRemoveClickListener {
        void onRemoveClick(int index);
    }
}
