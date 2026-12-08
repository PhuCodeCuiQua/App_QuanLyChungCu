package com.example.quanlychungcu.feature.apartment.ui;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Objects;

public class ApartmentFormActivity extends ApartmentActivity {
    private static final String STATE_FIELDS_LOADED = "fields_loaded";

    private String apartmentId;
    private boolean fieldsLoaded;
    private ApartmentViewModel viewModel;
    private View content;
    private View loading;
    private View error;
    private View save;
    private TextInputLayout code;
    private TextInputLayout floor;
    private TextInputLayout area;
    private TextInputLayout capacity;
    private MaterialSwitch active;
    private final OnBackPressedCallback savingBackCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            // Đợi thao tác lưu hoàn tất trước khi rời màn hình.
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAdminSession()) {
            return;
        }
        readArguments(savedInstanceState);
        initViews();
        setupScreen();
        setupActions();
        observeStates();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null && hasAdminSession()
                && apartmentId != null && viewModel.getDetailState().getValue() == null) {
            viewModel.loadDetail(apartmentId);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(STATE_FIELDS_LOADED, fieldsLoaded);
        super.onSaveInstanceState(outState);
    }

    private void readArguments(Bundle savedInstanceState) {
        apartmentId = getIntent().getStringExtra(IntentKeys.EXTRA_APARTMENT_ID);
        fieldsLoaded = savedInstanceState != null && savedInstanceState.getBoolean(STATE_FIELDS_LOADED);
    }

    private void initViews() {
        setContentView(R.layout.activity_apartment_form);
        viewModel = getApartmentViewModel();
        content = findViewById(R.id.apartmentFormContent);
        loading = findViewById(R.id.viewLoading);
        error = findViewById(R.id.viewError);
        save = findViewById(R.id.btnApartmentSave);
        code = findViewById(R.id.tilApartmentCode);
        floor = findViewById(R.id.tilApartmentFloor);
        area = findViewById(R.id.tilApartmentArea);
        capacity = findViewById(R.id.tilApartmentCapacity);
        active = findViewById(R.id.swApartmentActive);
        boolean editing = apartmentId != null;
        ((TextView) findViewById(R.id.tvApartmentTitle)).setText(editing
                ? R.string.apartment_edit : R.string.apartment_add);
        code.setEnabled(!editing);
        show(content, !editing);
    }

    private void setupActions() {
        getOnBackPressedDispatcher().addCallback(this, savingBackCallback);
        save.setOnClickListener(view -> saveApartment());
        findViewById(R.id.btnRetry).setOnClickListener(view -> viewModel.loadDetail(apartmentId));
    }

    private void observeStates() {
        if (apartmentId != null) {
            viewModel.getDetailState().observe(this, this::renderDetail);
        }
        viewModel.getSaveState().observe(this, this::renderSave);
    }

    private void renderDetail(UiState<Apartment> state) {
        UiState.Status status = state.getStatus();
        show(loading, status == UiState.Status.LOADING);
        show(error, status == UiState.Status.ERROR);
        show(content, status == UiState.Status.SUCCESS);
        if (status == UiState.Status.SUCCESS && !fieldsLoaded) {
            Apartment apartment = state.getData();
            Objects.requireNonNull(code.getEditText()).setText(apartment.getCode());
            Objects.requireNonNull(floor.getEditText()).setText(String.valueOf(apartment.getFloor()));
            Objects.requireNonNull(area.getEditText()).setText(formatArea(apartment.getAreaM2()));
            Objects.requireNonNull(capacity.getEditText()).setText(String.valueOf(apartment.getMaxResidents()));
            active.setChecked(apartment.isActive());
            fieldsLoaded = true;
        } else if (status == UiState.Status.ERROR) {
            ((TextView) findViewById(R.id.tvErrorMessage)).setText(
                    ApartmentRepository.ERR_NOT_FOUND.equals(state.getMessage())
                            ? R.string.apartment_not_found : R.string.apartment_load_failed);
        }
    }

    private void renderSave(UiState<String> state) {
        if (state == null) {
            return;
        }
        boolean saving = state.getStatus() == UiState.Status.LOADING;
        if (saving || state.getStatus() == UiState.Status.ERROR) {
            setSaving(saving);
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            viewModel.consumeSaveState();
            Toast.makeText(this, R.string.apartment_saved, Toast.LENGTH_SHORT).show();
            finish();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            viewModel.consumeSaveState();
            showSaveError(state.getMessage());
        }
    }

    private void setSaving(boolean saving) {
        show(loading, saving);
        code.setEnabled(!saving && apartmentId == null);
        floor.setEnabled(!saving);
        area.setEnabled(!saving);
        capacity.setEnabled(!saving);
        active.setEnabled(!saving);
        save.setEnabled(!saving);
        findViewById(R.id.btnApartmentBack).setEnabled(!saving);
        savingBackCallback.setEnabled(saving);
    }

    private void saveApartment() {
        String codeValue = valueOf(code);
        code.setError(null);
        boolean validCode = apartmentId != null || isValidCode(codeValue);
        if (!validCode) {
            code.setError(getString(R.string.apartment_invalid_code));
        }
        Integer floorValue = parseInteger(floor, 0, 200, R.string.apartment_invalid_floor);
        Double areaValue = parseArea();
        Integer capacityValue = parseInteger(capacity, 1, 20, R.string.apartment_invalid_capacity);
        if (!validCode || floorValue == null || areaValue == null || capacityValue == null) {
            return;
        }

        Apartment apartment = new Apartment();
        apartment.setCode(codeValue);
        apartment.setFloor(floorValue);
        apartment.setAreaM2(areaValue);
        apartment.setMaxResidents(capacityValue);
        apartment.setActive(active.isChecked());
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(save.getWindowToken(), 0);
        viewModel.save(apartmentId, apartment);
    }

    private boolean isValidCode(String value) {
        return !value.isEmpty() && value.length() <= 20 && !value.contains("/")
                && !value.equals(".") && !value.equals("..") && !value.matches("__[\\s\\S]*__");
    }

    private Integer parseInteger(TextInputLayout field, int min, int max, int errorMessage) {
        field.setError(null);
        try {
            int value = Integer.parseInt(valueOf(field));
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException exception) {
            field.setError(getString(errorMessage));
            return null;
        }
        field.setError(getString(errorMessage));
        return null;
    }

    private Double parseArea() {
        area.setError(null);
        try {
            double value = Double.parseDouble(valueOf(area).replace(',', '.'));
            if (value > 0 && value <= 1000) {
                return value;
            }
        } catch (NumberFormatException exception) {
            area.setError(getString(R.string.apartment_invalid_area));
            return null;
        }
        area.setError(getString(R.string.apartment_invalid_area));
        return null;
    }

    private String valueOf(TextInputLayout field) {
        return Objects.requireNonNull(field.getEditText()).getText() == null ? ""
                : field.getEditText().getText().toString().trim();
    }

    private void showSaveError(String errorCode) {
        if (ApartmentRepository.ERR_DUPLICATE.equals(errorCode)) {
            code.setError(getString(R.string.apartment_duplicate));
        } else {
            int message = ApartmentRepository.ERR_NOT_FOUND.equals(errorCode)
                    ? R.string.apartment_not_found : R.string.apartment_save_failed;
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }
}
