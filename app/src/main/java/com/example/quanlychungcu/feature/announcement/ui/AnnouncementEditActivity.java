package com.example.quanlychungcu.feature.announcement.ui;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.AppConfig;
import com.example.quanlychungcu.core.image.ImageAttachmentView;
import com.example.quanlychungcu.core.image.ImageCompressor;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.image.ImagePickerHelper;
import com.example.quanlychungcu.core.image.ImageUploader;
import com.example.quanlychungcu.core.model.Announcement;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class AnnouncementEditActivity extends AppCompatActivity {
    private static final int MAX_IMAGES = ImagePickerHelper.MAX_IMAGES;

    private final List<String> existingImageUrls = new ArrayList<>();
    private final ImageLoader imageLoader = new ImageLoader();
    private final ImageCompressor imageCompressor = new ImageCompressor();
    private final ImageUploader imageUploader = new ImageUploader();

    private Announcement announcement;
    private AnnouncementEditViewModel viewModel;
    private ImageAttachmentView imageAttachmentView;
    private ImagePickerHelper imagePickerHelper;
    private LinearLayout existingImagesContainer;
    private TextInputLayout titleLayout;
    private TextInputLayout bodyLayout;
    private TextInputEditText titleInput;
    private TextInputEditText bodyInput;
    private MaterialButton saveButton;
    private boolean isSubmitting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        setupToolbar();
        setupInputs();
        setupImages();
        setupPin(savedInstanceState);
        setupPdfActions();
        observeViewModel();
    }

    private void setupPdfActions() {
        findViewById(R.id.newsAttach)
                .setOnClickListener(
                        v -> {
                            if (!isSubmitting) pickPdf.launch(new String[] {"application/pdf"});
                        });
        findViewById(R.id.newsRemove)
                .setOnClickListener(
                        v -> {
                            if (isSubmitting) return;
                            viewModel.pdf = null;
                            viewModel.hasPdf = false;
                            renderPdf();
                        });
        renderPdf();
    }

    private void setupPin(Bundle savedInstanceState) {
        android.widget.CheckBox pin = findViewById(R.id.newsPinned);
        if (savedInstanceState == null && announcement != null) {
            viewModel.pinned = announcement.pinned;
            viewModel.hasPdf = announcement.hasPdf;
        }
        pin.setChecked(viewModel.pinned);
        pin.setOnCheckedChangeListener((button, checked) -> viewModel.pinned = checked);
    }

    private final androidx.activity.result.ActivityResultLauncher<String[]> pickPdf =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri == null) return;
                        saveButton.setEnabled(false);
                        new Thread(
                                        () -> {
                                            byte[] data = readPdf(uri);
                                            runOnUiThread(
                                                    () -> {
                                                        if (isDestroyed() || isFinishing()) return;
                                                        saveButton.setEnabled(true);
                                                        if (data == null) {
                                                            Toast.makeText(
                                                                            this,
                                                                            R.string.news_invalid,
                                                                            Toast.LENGTH_LONG)
                                                                    .show();
                                                            return;
                                                        }
                                                        viewModel.pdf = data;
                                                        viewModel.hasPdf = true;
                                                        renderPdf();
                                                    });
                                        })
                                .start();
                    });

    private byte[] readPdf(Uri uri) {
        try (java.io.InputStream in = getContentResolver().openInputStream(uri);
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) {
                if (out.size() + count > 900 * 1024) return null;
                out.write(buffer, 0, count);
            }
            byte[] data = out.toByteArray();
            if (data.length <= 5
                    || !new String(data, 0, 5, java.nio.charset.StandardCharsets.US_ASCII)
                            .equals("%PDF-")) return null;
            return data;
        } catch (java.io.IOException | RuntimeException error) {
            return null;
        }
    }

    private void renderPdf() {
        ((Button) findViewById(R.id.newsAttach))
                .setText(viewModel.hasPdf ? R.string.news_replace : R.string.news_attach);
        findViewById(R.id.newsRemove).setVisibility(viewModel.hasPdf ? View.VISIBLE : View.GONE);
    }

    private void initViews() {
        setContentView(R.layout.activity_announcement_edit);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.announcementEditRoot));

        AnnouncementEditViewModel.Factory factory =
                new AnnouncementEditViewModel.Factory(
                        ChungCuApp.from(this).getAnnouncementRepository(getApplicationContext()));
        viewModel = new ViewModelProvider(this, factory).get(AnnouncementEditViewModel.class);

        announcement = getAnnouncementExtra();
        titleLayout = findViewById(R.id.tilAnnouncementTitle);
        bodyLayout = findViewById(R.id.tilAnnouncementBody);
        titleInput = findViewById(R.id.etAnnouncementTitle);
        bodyInput = findViewById(R.id.etAnnouncementBody);
        saveButton = findViewById(R.id.btnAnnouncementSave);
        existingImagesContainer = findViewById(R.id.layoutAnnouncementExistingImages);
        imageAttachmentView = findViewById(R.id.imageAnnouncementAttachments);
    }

    private void setupToolbar() {
        findViewById(R.id.btnAnnouncementEditBack).setOnClickListener(view -> finish());
        TextView screenTitle = findViewById(R.id.tvAnnouncementEditScreenTitle);
        screenTitle.setText(
                announcement == null
                        ? R.string.announcement_create_title
                        : R.string.announcement_edit_title);
        findViewById(R.id.tvAnnouncementExistingImagesLabel)
                .setVisibility(announcement == null ? View.GONE : View.VISIBLE);
        saveButton.setText(
                announcement == null
                        ? R.string.announcement_button_publish
                        : R.string.announcement_button_save);
        saveButton.setOnClickListener(view -> saveAnnouncement());
    }

    private void setupInputs() {
        if (announcement != null) {
            titleInput.setText(announcement.getTitle());
            bodyInput.setText(announcement.getBody());
            if (announcement.getImageUrls() != null) {
                existingImageUrls.addAll(announcement.getImageUrls());
            }
        }
        TextWatcher clearTitleError = clearErrorWatcher(titleLayout);
        titleInput.addTextChangedListener(clearTitleError);
        bodyInput.addTextChangedListener(clearErrorWatcher(bodyLayout));
    }

    private void setupImages() {
        imagePickerHelper = new ImagePickerHelper(this, this::onImagesPicked);
        imageAttachmentView.setSelectedUris(new ArrayList<>());
        imageAttachmentView.setOnAddClickListener(
                () -> {
                    if (remainingImageSlots() <= 0) {
                        Toast.makeText(this, R.string.announcement_image_limit, Toast.LENGTH_SHORT)
                                .show();
                        return;
                    }
                    imagePickerHelper.launch();
                });
        renderExistingImages();
    }

    private void observeViewModel() {
        viewModel.getSaveState().observe(this, this::renderSaveState);
    }

    private TextWatcher clearErrorWatcher(TextInputLayout layout) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable value) {}
        };
    }

    private Announcement getAnnouncementExtra() {
        Object value = getIntent().getSerializableExtra(IntentKeys.EXTRA_ANNOUNCEMENT);
        return value instanceof Announcement ? (Announcement) value : null;
    }

    private void onImagesPicked(List<Uri> pickedUris) {
        List<Uri> selectedUris = imageAttachmentView.getSelectedUris();
        int remaining = remainingImageSlots();
        int acceptedCount = Math.min(remaining, pickedUris.size());
        for (int index = 0; index < acceptedCount; index++) {
            selectedUris.add(pickedUris.get(index));
        }
        imageAttachmentView.setSelectedUris(selectedUris);
        if (acceptedCount < pickedUris.size()) {
            Toast.makeText(this, R.string.announcement_image_limit, Toast.LENGTH_SHORT).show();
        }
    }

    private int remainingImageSlots() {
        return Math.max(
                0,
                MAX_IMAGES
                        - existingImageUrls.size()
                        - imageAttachmentView.getSelectedUris().size());
    }

    private void renderExistingImages() {
        existingImagesContainer.removeAllViews();
        existingImagesContainer.setVisibility(
                existingImageUrls.isEmpty() ? View.GONE : View.VISIBLE);
        for (int index = 0; index < existingImageUrls.size(); index++) {
            String imageUrl = existingImageUrls.get(index);
            int imageIndex = index;
            View imageItem =
                    LayoutInflater.from(this)
                            .inflate(
                                    R.layout.item_announcement_image,
                                    existingImagesContainer,
                                    false);
            ImageView imageView = imageItem.findViewById(R.id.ivAnnouncementExistingImage);
            Button removeButton = imageItem.findViewById(R.id.btnAnnouncementRemoveExistingImage);
            imageLoader.load(imageView, imageUrl);
            removeButton.setOnClickListener(
                    view -> {
                        existingImageUrls.remove(imageIndex);
                        renderExistingImages();
                    });
            existingImagesContainer.addView(imageItem);
        }
    }

    private void saveAnnouncement() {
        if (isSubmitting) {
            return;
        }

        String title = valueOf(titleInput);
        String body = valueOf(bodyInput);
        boolean valid = true;
        if (title.isEmpty()) {
            titleLayout.setError(getString(R.string.announcement_error_title_required));
            valid = false;
        }
        if (body.isEmpty()) {
            bodyLayout.setError(getString(R.string.announcement_error_body_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        SessionManager session = ChungCuApp.from(this).getSessionManager();
        if (session.getUid() == null
                || !session.isSignedIn()
                || !Role.ADMIN.equals(session.getRole())
                || !UserStatus.ACTIVE.equals(session.getStatus())) {
            Toast.makeText(this, R.string.announcement_error_session, Toast.LENGTH_SHORT).show();
            return;
        }

        isSubmitting = true;
        saveButton.setEnabled(false);
        saveButton.setText(
                imageAttachmentView.getSelectedUris().isEmpty()
                        ? R.string.announcement_saving
                        : R.string.announcement_uploading_images);
        List<Uri> newImages = imageAttachmentView.getSelectedUris();
        uploadNextImage(
                0,
                newImages,
                new ArrayList<>(),
                title,
                body,
                announcement == null ? session.getUid() : null);
    }

    private void uploadNextImage(
            int index,
            List<Uri> newImages,
            List<String> uploadedUrls,
            String title,
            String body,
            String createdBy) {
        if (index >= newImages.size()) {
            List<String> finalImageUrls = new ArrayList<>(existingImageUrls);
            finalImageUrls.addAll(uploadedUrls);
            if (announcement == null) {
                viewModel.create(title, body, finalImageUrls, createdBy);
            } else {
                viewModel.update(announcement.getId(), title, body, finalImageUrls);
            }
            return;
        }

        imageCompressor.compress(
                getApplicationContext(),
                newImages.get(index),
                new DataCallback<File>() {
                    @Override
                    public void onSuccess(File compressedFile) {
                        imageUploader.upload(
                                compressedFile,
                                AppConfig.FOLDER_ANNOUNCEMENTS,
                                new DataCallback<String>() {
                                    @Override
                                    public void onSuccess(String url) {
                                        uploadedUrls.add(url);
                                        uploadNextImage(
                                                index + 1,
                                                newImages,
                                                uploadedUrls,
                                                title,
                                                body,
                                                createdBy);
                                    }

                                    @Override
                                    public void onError(String message) {
                                        failImageUpload();
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        failImageUpload();
                    }
                });
    }

    private void failImageUpload() {
        isSubmitting = false;
        saveButton.setEnabled(true);
        saveButton.setText(
                announcement == null
                        ? R.string.announcement_button_publish
                        : R.string.announcement_button_save);
        Toast.makeText(this, R.string.announcement_error_upload_image, Toast.LENGTH_SHORT).show();
    }

    private void renderSaveState(UiState<Boolean> state) {
        if (state == null) {
            return;
        }
        if (state.getStatus() == UiState.Status.LOADING) {
            saveButton.setText(R.string.announcement_saving);
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            Toast.makeText(
                            this,
                            announcement == null
                                    ? R.string.announcement_create_success
                                    : R.string.announcement_update_success,
                            Toast.LENGTH_SHORT)
                    .show();
            setResult(RESULT_OK);
            viewModel.consumeSaveState();
            finish();
            return;
        }
        if (state.getStatus() == UiState.Status.ERROR) {
            isSubmitting = false;
            saveButton.setEnabled(true);
            saveButton.setText(
                    announcement == null
                            ? R.string.announcement_button_publish
                            : R.string.announcement_button_save);
            Toast.makeText(this, state.getMessage(), Toast.LENGTH_SHORT).show();
            viewModel.consumeSaveState();
        }
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
