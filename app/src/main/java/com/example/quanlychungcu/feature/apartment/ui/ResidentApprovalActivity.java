package com.example.quanlychungcu.feature.apartment.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.User;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.ConfirmDialog;
import com.example.quanlychungcu.feature.apartment.data.ResidentApprovalRepository;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class ResidentApprovalActivity extends ApartmentActivity {
    private ResidentApprovalViewModel viewModel;
    private ResidentApprovalAdapter residentAdapter;
    private ApartmentAdapter apartmentAdapter;
    private RecyclerView residents;
    private RecyclerView apartments;
    private MaterialButtonToggleGroup filters;
    private TextView pickerTitle;
    private View loading;
    private View empty;
    private View error;
    private View previous;
    private View next;
    private View back;
    private final OnBackPressedCallback pickerBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            if (!viewModel.isSaving()) {
                viewModel.closePicker();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (hasAdminSession()) {
            initViews();
            setupScreen();
            setupActions();
            observeStates();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null && hasAdminSession() && viewModel.residents.state.getValue() == null) {
            viewModel.residents.load();
        }
    }

    private void initViews() {
        setContentView(R.layout.activity_resident_approval);
        AppContainer container = ChungCuApp.from(this);
        ResidentApprovalViewModel.Factory factory = new ResidentApprovalViewModel.Factory(
                container.getResidentApprovalRepository(), container.getApartmentRepository());
        viewModel = new ViewModelProvider(this, factory).get(ResidentApprovalViewModel.class);
        residents = findViewById(R.id.rvResidentApproval);
        residents.setLayoutManager(new LinearLayoutManager(this));
        residentAdapter = new ResidentApprovalAdapter(this::manageResident);
        residents.setAdapter(residentAdapter);
        apartments = findViewById(R.id.rvResidentApartments);
        apartments.setLayoutManager(new LinearLayoutManager(this));
        apartmentAdapter = new ApartmentAdapter(this::confirmAssignment);
        apartments.setAdapter(apartmentAdapter);
        filters = findViewById(R.id.residentApprovalFilters);
        pickerTitle = findViewById(R.id.tvResidentApprovalPicker);
        loading = findViewById(R.id.viewLoading);
        empty = findViewById(R.id.viewEmpty);
        error = findViewById(R.id.viewError);
        previous = findViewById(R.id.btnResidentApprovalPrevious);
        next = findViewById(R.id.btnResidentApprovalNext);
        back = findViewById(R.id.btnApartmentBack);
    }

    private void setupActions() {
        getOnBackPressedDispatcher().addCallback(this, pickerBack);
        back.setOnClickListener(view -> {
            if (viewModel.getSelection().getValue() == null) {
                finish();
            } else {
                viewModel.closePicker();
            }
        });
        String filter = viewModel.getFilter();
        filters.check(UserStatus.ACTIVE.equals(filter) ? R.id.btnResidentApprovalActive
                : UserStatus.LOCKED.equals(filter) ? R.id.btnResidentApprovalLocked : R.id.btnResidentApprovalPending);
        filters.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked && !viewModel.isSaving()) {
                viewModel.setFilter(id == R.id.btnResidentApprovalActive ? UserStatus.ACTIVE
                        : id == R.id.btnResidentApprovalLocked ? UserStatus.LOCKED : UserStatus.PENDING);
            }
        });
        previous.setOnClickListener(view -> currentPage().previous());
        next.setOnClickListener(view -> currentPage().next());
        findViewById(R.id.btnRetry).setOnClickListener(view -> currentPage().load());
    }

    private void observeStates() {
        viewModel.residents.state.observe(this, state -> {
            if (state.getStatus() == UiState.Status.SUCCESS) {
                residentAdapter.submitList(state.getData(), () -> residents.scrollToPosition(0));
            }
            render();
        });
        viewModel.apartments.state.observe(this, state -> {
            if (state.getStatus() == UiState.Status.SUCCESS) {
                apartmentAdapter.submitList(state.getData(), () -> apartments.scrollToPosition(0));
            }
            render();
        });
        viewModel.getSelection().observe(this, user -> render());
        viewModel.getOperation().observe(this, this::renderOperation);
    }

    private ResidentApprovalViewModel.Page<?> currentPage() {
        return viewModel.getSelection().getValue() == null ? viewModel.residents : viewModel.apartments;
    }

    private void render() {
        User user = viewModel.getSelection().getValue();
        boolean picking = user != null;
        boolean saving = viewModel.isSaving();
        ResidentApprovalViewModel.Page<?> page = currentPage();
        UiState<? extends List<?>> state = page.state.getValue();
        UiState.Status status = state == null ? UiState.Status.LOADING : state.getStatus();
        boolean loaded = !saving && status == UiState.Status.SUCCESS;
        show(filters, !picking && !saving);
        show(pickerTitle, picking);
        if (picking) {
            pickerTitle.setText(getString(R.string.resident_approval_picker, user.getDisplayName()));
        }
        show(residents, loaded && !picking);
        show(apartments, loaded && picking);
        show(loading, saving || status == UiState.Status.LOADING);
        show(empty, !saving && status == UiState.Status.EMPTY);
        show(error, !saving && status == UiState.Status.ERROR);
        ((TextView) findViewById(R.id.tvEmptyMessage)).setText(picking
                ? R.string.resident_approval_empty_apartments : R.string.resident_approval_empty_users);
        ((TextView) findViewById(R.id.tvErrorMessage)).setText(picking
                ? R.string.apartment_load_failed : R.string.resident_approval_load_failed);
        show(previous, !saving && status != UiState.Status.LOADING && page.hasPrevious());
        show(next, !saving && page.hasNext());
        back.setEnabled(!saving);
        pickerBack.setEnabled(picking || saving);
    }

    private void renderOperation(UiState<Integer> state) {
        render();
        if (state == null) {
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            viewModel.consumeOperation();
            Toast.makeText(this, state.getData(), Toast.LENGTH_SHORT).show();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            viewModel.consumeOperation();
            int message = R.string.resident_approval_save_failed;
            if (ResidentApprovalRepository.ERR_CHANGED.equals(state.getMessage())) {
                message = R.string.resident_approval_changed;
            } else if (ResidentApprovalRepository.ERR_APARTMENT.equals(state.getMessage())) {
                message = R.string.resident_approval_apartment_changed;
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    private void manageResident(User user) {
        if (UserStatus.PENDING.equals(user.getStatus())) {
            viewModel.pickApartment(user);
        } else if (UserStatus.ACTIVE.equals(user.getStatus())) {
            CharSequence[] actions = {
                    getText(R.string.resident_approval_assign), getText(R.string.resident_approval_lock)
            };
            new MaterialAlertDialogBuilder(this)
                    .setTitle(user.getDisplayName())
                    .setItems(actions, (dialog, index) -> {
                        if (index == 0) {
                            viewModel.pickApartment(user);
                        } else {
                            confirmLock(user);
                        }
                    }).show();
        }
    }

    private void confirmAssignment(Apartment apartment) {
        User user = viewModel.getSelection().getValue();
        if (user == null) {
            return;
        }
        boolean approving = UserStatus.PENDING.equals(user.getStatus());
        int title = approving ? R.string.resident_approval_approve : R.string.resident_approval_assign;
        int message = approving ? R.string.resident_approval_approve_message : R.string.resident_approval_assign_message;
        int success = approving ? R.string.resident_approval_approved : R.string.resident_approval_assigned;
        ConfirmDialog.show(this, getString(title), getString(message, user.getDisplayName(), apartment.getCode()),
                () -> viewModel.assign(apartment, success));
    }

    private void confirmLock(User user) {
        ConfirmDialog.show(this, getString(R.string.resident_approval_lock),
                getString(R.string.resident_approval_lock_message, user.getDisplayName()),
                () -> viewModel.lock(user, R.string.resident_approval_lock_done));
    }
}
