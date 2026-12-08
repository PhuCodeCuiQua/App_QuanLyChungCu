package com.example.quanlychungcu.feature.apartment.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;

public class ApartmentDetailActivity extends ApartmentActivity {
    private String apartmentId;
    private ApartmentViewModel viewModel;
    private View content;
    private View loading;
    private View error;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        apartmentId = getIntent().getStringExtra(IntentKeys.EXTRA_APARTMENT_ID);
        if (!hasAdminSession() || apartmentId == null) {
            finish();
            return;
        }
        initViews();
        setupScreen();
        setupActions();
        viewModel.getDetailState().observe(this, this::render);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null && hasAdminSession()) {
            viewModel.loadDetail(apartmentId);
        }
    }

    private void initViews() {
        setContentView(R.layout.activity_apartment_detail);
        viewModel = getApartmentViewModel();
        content = findViewById(R.id.apartmentDetailContent);
        loading = findViewById(R.id.viewLoading);
        error = findViewById(R.id.viewError);
    }

    private void setupActions() {
        findViewById(R.id.btnRetry).setOnClickListener(view -> viewModel.loadDetail(apartmentId));
        findViewById(R.id.btnApartmentEdit).setOnClickListener(view -> {
            Intent intent = new Intent(this, ApartmentFormActivity.class);
            intent.putExtra(IntentKeys.EXTRA_APARTMENT_ID, apartmentId);
            startActivity(intent);
        });
    }

    private void render(UiState<Apartment> state) {
        UiState.Status status = state.getStatus();
        show(content, status == UiState.Status.SUCCESS);
        show(loading, status == UiState.Status.LOADING);
        show(error, status == UiState.Status.ERROR);
        if (status == UiState.Status.SUCCESS) {
            renderApartment(state.getData());
        } else if (status == UiState.Status.ERROR) {
            TextView errorMessage = findViewById(R.id.tvErrorMessage);
            errorMessage.setText(ApartmentRepository.ERR_NOT_FOUND.equals(state.getMessage())
                    ? R.string.apartment_not_found : R.string.apartment_load_failed);
        }
    }

    private void renderApartment(Apartment apartment) {
        setText(R.id.tvApartmentDetailCode, apartment.getCode());
        setText(R.id.tvApartmentDetailFloor,
                getString(R.string.apartment_detail_floor, apartment.getFloor()));
        setText(R.id.tvApartmentDetailArea,
                getString(R.string.apartment_detail_area, formatArea(apartment.getAreaM2())));
        setText(R.id.tvApartmentDetailCapacity,
                getString(R.string.apartment_detail_capacity, apartment.getMaxResidents()));
        setText(R.id.tvApartmentDetailStatus, getString(apartment.isActive()
                ? R.string.apartment_active : R.string.apartment_inactive));
    }

    private void setText(int viewId, String text) {
        ((TextView) findViewById(viewId)).setText(text);
    }
}
