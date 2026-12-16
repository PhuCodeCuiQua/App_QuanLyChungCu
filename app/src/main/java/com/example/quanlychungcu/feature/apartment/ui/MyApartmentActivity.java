package com.example.quanlychungcu.feature.apartment.ui;

import android.os.Bundle;
import android.widget.TextView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;

public class MyApartmentActivity extends ApartmentActivity {
    private SessionManager session;
    private ApartmentViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!setupSession()) {
            finish();
            return;
        }
        initViews();
        setupScreen();
        viewModel.getDetailState().observe(this, this::render);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null) {
            loadApartment();
        }
    }

    private boolean setupSession() {
        session = ChungCuApp.from(this).getSessionManager();
        return hasResidentSession();
    }

    private boolean hasResidentSession() {
        return session.isSignedIn() && session.hasSession()
                && Role.RESIDENT.equals(session.getRole())
                && UserStatus.ACTIVE.equals(session.getStatus());
    }

    private void initViews() {
        setContentView(R.layout.activity_apartment_detail);
        text(R.id.tvApartmentTitle).setText(R.string.apartment_mine_title);
        show(findViewById(R.id.btnApartmentEdit), false);
        show(findViewById(R.id.btnApartmentParking), true);
        findViewById(R.id.btnApartmentParking).setOnClickListener(
                view -> Routes.open(this, Routes.PARKING));
        viewModel = getApartmentViewModel();
        findViewById(R.id.btnRetry).setOnClickListener(view -> loadApartment());
    }

    private void loadApartment() {
        if (hasResidentSession()) {
            viewModel.loadMyApartment(session.getUid());
        } else {
            finish();
        }
    }

    private void render(UiState<Apartment> state) {
        UiState.Status status = state.getStatus();
        show(findViewById(R.id.apartmentDetailContent), status == UiState.Status.SUCCESS);
        show(findViewById(R.id.viewLoading), status == UiState.Status.LOADING);
        show(findViewById(R.id.viewError), status == UiState.Status.EMPTY || status == UiState.Status.ERROR);
        if (status == UiState.Status.SUCCESS) {
            bindApartment(state.getData());
        } else if (status == UiState.Status.EMPTY) {
            text(R.id.tvErrorMessage).setText(R.string.apartment_mine_unassigned);
        } else if (status == UiState.Status.ERROR) {
            text(R.id.tvErrorMessage).setText(ApartmentRepository.ERR_NOT_FOUND.equals(state.getMessage())
                    ? R.string.apartment_not_found : R.string.apartment_load_failed);
        }
    }

    private void bindApartment(Apartment apartment) {
        text(R.id.tvApartmentDetailCode).setText(apartment.getCode());
        text(R.id.tvApartmentDetailFloor).setText(getString(R.string.apartment_detail_floor, apartment.getFloor()));
        text(R.id.tvApartmentDetailArea).setText(
                getString(R.string.apartment_detail_area, formatArea(apartment.getAreaM2())));
        text(R.id.tvApartmentDetailCapacity).setText(
                getString(R.string.apartment_detail_capacity, apartment.getMaxResidents()));
        text(R.id.tvApartmentDetailStatus).setText(
                apartment.isActive() ? R.string.apartment_active : R.string.apartment_inactive);
    }

    private TextView text(int id) {
        return findViewById(id);
    }
}
