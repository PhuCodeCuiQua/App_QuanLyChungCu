package com.example.quanlychungcu.core.image;

import android.content.Context;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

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
        setOrientation(VERTICAL);

        thumbnails = new LinearLayout(context);
        thumbnails.setOrientation(HORIZONTAL);
        addView(thumbnails, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        addButton = new MaterialButton(context);
        addButton.setText(R.string.image_choose);
        addButton.setMinHeight((int) getResources().getDimension(R.dimen.min_touch_target));
        addButton.setOnClickListener(view -> {
            if (addClickListener != null) {
                addClickListener.onAddClick();
            }
        });

        LayoutParams buttonParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        buttonParams.topMargin = (int) getResources().getDimension(R.dimen.space_small);
        addView(addButton, buttonParams);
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
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (96 * density);

        for (int index = 0; index < selectedUris.size(); index++) {
            Uri uri = selectedUris.get(index);
            FrameLayout item = new FrameLayout(getContext());
            LayoutParams itemParams = new LayoutParams(size, size);
            itemParams.rightMargin = (int) getResources().getDimension(R.dimen.space_small);
            item.setLayoutParams(itemParams);

            ImageView thumbnail = new ImageView(getContext());
            thumbnail.setLayoutParams(new FrameLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            thumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumbnail.setImageURI(uri);
            item.addView(thumbnail);

            TextView remove = new TextView(getContext());
            FrameLayout.LayoutParams removeParams = new FrameLayout.LayoutParams(size / 3, size / 3);
            removeParams.gravity = Gravity.TOP | Gravity.END;
            remove.setLayoutParams(removeParams);
            remove.setGravity(Gravity.CENTER);
            remove.setText("X");
            remove.setContentDescription(getResources().getString(R.string.image_remove));
            int removeIndex = index;
            remove.setOnClickListener(view -> {
                if (removeIndex < selectedUris.size()) {
                    selectedUris.remove(removeIndex);
                    render();
                    if (removeClickListener != null) {
                        removeClickListener.onRemoveClick(removeIndex);
                    }
                }
            });
            item.addView(remove);

            thumbnails.addView(item);
        }

        boolean limitReached = selectedUris.size() >= ImagePickerHelper.MAX_IMAGES;
        addButton.setEnabled(!limitReached);
        addButton.setText(limitReached
                ? getResources().getString(R.string.image_limit_reached)
                : getResources().getString(R.string.image_choose));
    }

    public interface OnAddClickListener {
        void onAddClick();
    }

    public interface OnRemoveClickListener {
        void onRemoveClick(int index);
    }
}
