package com.example.quanlychungcu.feature.ticket.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.AppConfig;
import com.example.quanlychungcu.core.image.ImageAttachmentView;
import com.example.quanlychungcu.core.image.ImageCompressor;
import com.example.quanlychungcu.core.image.ImagePickerHelper;
import com.example.quanlychungcu.core.image.ImageUploader;
import com.example.quanlychungcu.core.model.TicketCategory;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TicketCreateActivity extends AppCompatActivity {
    private static final int MAX_IMAGES = ImagePickerHelper.MAX_IMAGES;

    private final ImageCompressor imageCompressor = new ImageCompressor();
    private final ImageUploader imageUploader = new ImageUploader();
    private final Map<String, String> uploadedUrlsByUri = new HashMap<>();
    private final String[] categoryValues = {
            TicketCategory.ELECTRIC,
            TicketCategory.WATER,
            TicketCategory.ELEVATOR,
            TicketCategory.SECURITY,
            TicketCategory.CLEANING,
            TicketCategory.OTHER
    };

    private TicketCreateViewModel viewModel;
    private TextInputLayout titleLayout;
    private TextInputLayout descriptionLayout;
    private TextInputLayout categoryLayout;
    private TextInputEditText titleInput;
    private TextInputEditText descriptionInput;
    private MaterialAutoCompleteTextView categoryInput;
    private ImageAttachmentView imageAttachmentView;
    private MaterialButton submitButton;
    private ImagePickerHelper imagePickerHelper;
    private String selectedCategory;
    private boolean isSubmitting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initViews();
        setupToolbar();
        setupCategory();
        setupImages();
        observeViewModel();
    }

    private void initViews() {
        setContentView(R.layout.activity_ticket_create);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.layoutTicketCreateRoot));

        SessionManager sessionManager = ChungCuApp.from(this).getSessionManager();
        TicketCreateViewModel.Factory factory = new TicketCreateViewModel.Factory(
                ChungCuApp.from(this).getTicketRepository(),
                sessionManager.getUid(),
                sessionManager.getApartmentId());
        viewModel = new ViewModelProvider(this, factory).get(TicketCreateViewModel.class);

        titleLayout = findViewById(R.id.tilTicketTitle);
        descriptionLayout = findViewById(R.id.tilTicketDescription);
        categoryLayout = findViewById(R.id.tilTicketCategory);
        titleInput = findViewById(R.id.etTicketTitle);
        descriptionInput = findViewById(R.id.etTicketDescription);
        categoryInput = findViewById(R.id.actvTicketCategory);
        imageAttachmentView = findViewById(R.id.imageTicketAttachments);
        submitButton = findViewById(R.id.btnTicketSubmit);
    }

    private void setupToolbar() {
        findViewById(R.id.btnTicketCreateBack).setOnClickListener(view -> finish());
        TextView screenTitle = findViewById(R.id.tvTicketCreateScreenTitle);
        screenTitle.setText(R.string.ticket_create_title);
        submitButton.setText(R.string.ticket_button_submit);
        submitButton.setOnClickListener(view -> submitTicket());
        titleInput.addTextChangedListener(clearErrorWatcher(titleLayout));
        descriptionInput.addTextChangedListener(clearErrorWatcher(descriptionLayout));
    }

    private void setupCategory() {
        String[] categoryLabels = {
                getString(R.string.ticket_category_electric),
                getString(R.string.ticket_category_water),
                getString(R.string.ticket_category_elevator),
                getString(R.string.ticket_category_security),
                getString(R.string.ticket_category_cleaning),
                getString(R.string.ticket_category_other)
        };
        categoryInput.setKeyListener(null);
        View.OnClickListener chooseCategory = view -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ticket_label_category)
                .setItems(categoryLabels, (dialog, position) -> {
                    categoryInput.setText(categoryLabels[position], false);
                    selectedCategory = categoryValues[position];
                    categoryLayout.setError(null);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        categoryInput.setOnClickListener(chooseCategory);
        categoryLayout.setEndIconOnClickListener(chooseCategory);
    }

    private void setupImages() {
        imagePickerHelper = new ImagePickerHelper(this, this::onImagesPicked);
        imageAttachmentView.setSelectedUris(new ArrayList<>());
        imageAttachmentView.setOnAddClickListener(() -> {
            if (imageAttachmentView.getSelectedUris().size() >= MAX_IMAGES) {
                Toast.makeText(this, R.string.ticket_error_image_limit, Toast.LENGTH_SHORT).show();
                return;
            }
            imagePickerHelper.launch();
        });
    }

    private void observeViewModel() {
        viewModel.getCreateState().observe(this, this::renderCreateState);
    }

    private TextWatcher clearErrorWatcher(TextInputLayout layout) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable value) {
            }
        };
    }

    private void onImagesPicked(List<Uri> pickedUris) {
        List<Uri> selectedUris = imageAttachmentView.getSelectedUris();
        int remaining = Math.max(0, MAX_IMAGES - selectedUris.size());
        int acceptedCount = Math.min(remaining, pickedUris.size());
        for (int index = 0; index < acceptedCount; index++) {
            selectedUris.add(pickedUris.get(index));
        }
        imageAttachmentView.setSelectedUris(selectedUris);
        if (acceptedCount < pickedUris.size()) {
            Toast.makeText(this, R.string.ticket_error_image_limit, Toast.LENGTH_SHORT).show();
        }
    }

    private void submitTicket() {
        if (isSubmitting) {
            return;
        }

        String title = valueOf(titleInput);
        String description = valueOf(descriptionInput);
        boolean valid = true;
        if (title.isEmpty()) {
            titleLayout.setError(getString(R.string.ticket_error_title_required));
            valid = false;
        }
        if (description.isEmpty()) {
            descriptionLayout.setError(getString(R.string.ticket_error_description_required));
            valid = false;
        }
        if (selectedCategory == null) {
            categoryLayout.setError(getString(R.string.ticket_error_category_required));
            valid = false;
        }
        if (!valid) {
            return;
        }
        if (!viewModel.hasApartment()) {
            Toast.makeText(this, R.string.ticket_error_unassigned_apartment, Toast.LENGTH_SHORT).show();
            return;
        }

        isSubmitting = true;
        submitButton.setEnabled(false);
        submitButton.setText(R.string.ticket_submitting);
        uploadNextImage(0, imageAttachmentView.getSelectedUris(), new ArrayList<>(),
                title, description, selectedCategory);
    }

    private void uploadNextImage(int index, List<Uri> selectedUris, List<String> uploadedUrls,
                                 String title, String description, String category) {
        if (index >= selectedUris.size()) {
            viewModel.create(title, description, category, uploadedUrls);
            return;
        }

        Uri uri = selectedUris.get(index);
        String uriKey = uri.toString();
        String cachedUrl = uploadedUrlsByUri.get(uriKey);
        if (cachedUrl != null) {
            uploadedUrls.add(cachedUrl);
            uploadNextImage(index + 1, selectedUris, uploadedUrls, title, description, category);
            return;
        }

        imageCompressor.compress(getApplicationContext(), uri, new DataCallback<File>() {
            @Override
            public void onSuccess(File compressedFile) {
                imageUploader.upload(compressedFile, AppConfig.FOLDER_TICKETS,
                        new DataCallback<String>() {
                            @Override
                            public void onSuccess(String url) {
                                uploadedUrlsByUri.put(uriKey, url);
                                uploadedUrls.add(url);
                                uploadNextImage(index + 1, selectedUris, uploadedUrls,
                                        title, description, category);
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
        submitButton.setEnabled(true);
        submitButton.setText(R.string.ticket_button_submit);
        Toast.makeText(this, R.string.ticket_error_upload_image, Toast.LENGTH_SHORT).show();
    }

    private void renderCreateState(UiState<Boolean> state) {
        if (state == null) {
            return;
        }
        if (state.getStatus() == UiState.Status.LOADING) {
            submitButton.setEnabled(false);
            submitButton.setText(R.string.ticket_submitting);
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            Toast.makeText(this, R.string.ticket_create_success, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            viewModel.consumeCreateState();
            finish();
            return;
        }
        if (state.getStatus() == UiState.Status.ERROR) {
            isSubmitting = false;
            submitButton.setEnabled(true);
            submitButton.setText(R.string.ticket_button_submit);
            Toast.makeText(this, state.getMessage(), Toast.LENGTH_SHORT).show();
            viewModel.consumeCreateState();
        }
    }

    private String valueOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
