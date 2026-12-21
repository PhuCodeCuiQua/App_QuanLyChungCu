package com.example.quanlychungcu.feature.invoice.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;
import com.example.quanlychungcu.feature.invoice.data.InvoiceRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class InvoiceAdminListActivity extends AppCompatActivity {

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> paymentLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> { if (result.getResultCode() == RESULT_OK) loadSelectedPeriod(); });
    private InvoiceAdminViewModel viewModel;
    private InvoiceAdminAdapter adapter;
    private final List<Apartment> activeApartments = new ArrayList<>();
    private String selectedPeriod;
    private long selectedDueAt;
    private View loadingState;
    private View emptyState;
    private View errorState;
    private View previousPageButton;
    private View nextPageButton;
    private RecyclerView invoiceList;
    private TextView errorMessage;
    private AlertDialogHolder createDialogHolder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasAdminSession()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_invoice_admin_list);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.invoiceAdminRoot));
        initViews();
        setupList();
        setupActions();
        setupViewModel();
        loadInitialData();
    }

    private boolean hasAdminSession() {
        SessionManager session = ChungCuApp.from(this).getSessionManager();
        return session.isSignedIn() && session.hasSession()
                && Role.ADMIN.equals(session.getRole())
                && UserStatus.ACTIVE.equals(session.getStatus());
    }

    private void initViews() {
        loadingState = findViewById(R.id.invoiceAdminLoading);
        emptyState = findViewById(R.id.invoiceAdminEmpty);
        errorState = findViewById(R.id.invoiceAdminError);
        previousPageButton = findViewById(R.id.btnInvoiceAdminPrevious);
        nextPageButton = findViewById(R.id.btnInvoiceAdminNext);
        invoiceList = findViewById(R.id.rvInvoiceAdmin);
        errorMessage = errorState.findViewById(R.id.tvErrorMessage);
        selectedPeriod = currentPeriod();
        ((TextInputEditText) findViewById(R.id.etInvoiceAdminPeriod)).setText(selectedPeriod);
    }

    private void setupList() {
        adapter = new InvoiceAdminAdapter(this::openReconciliation);
        invoiceList.setLayoutManager(new LinearLayoutManager(this));
        invoiceList.setAdapter(adapter);
    }

    private void setupActions() {
        findViewById(R.id.btnInvoiceAdminBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnInvoiceAdminSearch).setOnClickListener(view -> loadSelectedPeriod());
        findViewById(R.id.btnInvoiceMeterBilling).setOnClickListener(view ->
                startActivity(new android.content.Intent(this, MeterBillingActivity.class)));
        findViewById(R.id.btnInvoiceAdminCreate).setOnClickListener(view -> showCreateDialog());
        findViewById(R.id.btnInvoiceAdminDashboard).setOnClickListener(view ->
                Routes.open(this, Routes.DASHBOARD));
        previousPageButton.setOnClickListener(view -> viewModel.previousInvoicesPage());
        nextPageButton.setOnClickListener(view -> viewModel.nextInvoicesPage());
        findViewById(R.id.btnRetry).setOnClickListener(view -> loadSelectedPeriod());
    }

    private void setupViewModel() {
        InvoiceRepository invoiceRepository = ChungCuApp.from(this).getInvoiceRepository();
        ApartmentRepository apartmentRepository = ChungCuApp.from(this).getApartmentRepository();
        InvoiceAdminViewModel.Factory factory = new InvoiceAdminViewModel.Factory(
                invoiceRepository, apartmentRepository);
        viewModel = new ViewModelProvider(this, factory).get(InvoiceAdminViewModel.class);
        viewModel.getInvoicesState().observe(this, this::renderInvoices);
        viewModel.getApartmentsState().observe(this, this::renderApartments);
        viewModel.getActionState().observe(this, this::renderAction);
    }

    private void loadInitialData() {
        viewModel.loadApartments();
        viewModel.loadInvoices(selectedPeriod);
    }

    private void loadSelectedPeriod() {
        TextInputEditText periodInput = findViewById(R.id.etInvoiceAdminPeriod);
        selectedPeriod = periodInput.getText() == null ? "" : periodInput.getText().toString().trim();
        viewModel.loadInvoices(selectedPeriod);
    }

    private void renderInvoices(UiState<List<Invoice>> state) {
        hideListStates();
        previousPageButton.setVisibility(viewModel.hasPreviousPage() ? View.VISIBLE : View.GONE);
        nextPageButton.setVisibility(View.GONE);
        switch (state.getStatus()) {
            case LOADING:
                loadingState.setVisibility(View.VISIBLE);
                break;
            case EMPTY:
                ((TextView) emptyState.findViewById(R.id.tvEmptyMessage))
                        .setText(R.string.invoice_admin_empty);
                emptyState.setVisibility(View.VISIBLE);
                break;
            case SUCCESS:
                adapter.submitList(state.getData());
                invoiceList.setVisibility(View.VISIBLE);
                nextPageButton.setVisibility(viewModel.hasNextPage(state.getData())
                        ? View.VISIBLE : View.GONE);
                break;
            case ERROR:
                errorMessage.setText(InvoiceAdminViewModel.ERR_INVALID_PERIOD.equals(state.getMessage())
                        ? R.string.invoice_admin_error_period
                        : R.string.invoice_error_load);
                errorState.setVisibility(View.VISIBLE);
                break;
        }
    }

    private void hideListStates() {
        loadingState.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);
        errorState.setVisibility(View.GONE);
        invoiceList.setVisibility(View.GONE);
    }

    private void renderApartments(UiState<List<Apartment>> state) {
        if (state.getStatus() == UiState.Status.SUCCESS) {
            activeApartments.clear();
            activeApartments.addAll(state.getData());
        } else if (state.getStatus() == UiState.Status.EMPTY) {
            activeApartments.clear();
        }
    }

    private void showCreateDialog() {
        if (activeApartments.isEmpty()) {
            Toast.makeText(this, R.string.invoice_admin_no_apartments, Toast.LENGTH_SHORT).show();
            return;
        }
        selectedDueAt = 0;

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_invoice_create, null);
        MaterialAutoCompleteTextView apartmentInput = dialogView.findViewById(R.id.actInvoiceApartment);
        TextInputLayout apartmentLayout = dialogView.findViewById(R.id.tilInvoiceApartment);
        TextInputEditText periodInput = dialogView.findViewById(R.id.etInvoiceCreatePeriod);
        periodInput.setText(selectedPeriod);
        periodInput.setEnabled(false);

        List<String> apartmentCodes = new ArrayList<>();
        for (Apartment apartment : activeApartments) {
            apartmentCodes.add(apartment.getCode());
        }
        apartmentInput.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, apartmentCodes));

        TextInputEditText dueDateInput = dialogView.findViewById(R.id.etInvoiceDueDate);
        TextInputLayout dueDateLayout = dialogView.findViewById(R.id.tilInvoiceDueDate);
        MaterialButton chooseDateButton = dialogView.findViewById(R.id.btnInvoiceChooseDueDate);
        chooseDateButton.setOnClickListener(view -> showDueDatePicker(dueDateInput, dueDateLayout));
        dueDateInput.setOnClickListener(view -> showDueDatePicker(dueDateInput, dueDateLayout));

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.invoice_admin_create_title)
                .setView(dialogView)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.invoice_admin_create, null)
                .create();
        dialog.setOnShowListener(unused -> dialog.getButton(
                androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                    int apartmentIndex = apartmentCodes.indexOf(apartmentInput.getText().toString());
                    if (apartmentIndex < 0 || apartmentIndex >= activeApartments.size()) {
                        apartmentLayout.setError(getString(R.string.invoice_admin_error_apartment));
                        return;
                    }
                    Invoice invoice = readInvoiceForm(dialogView, activeApartments.get(apartmentIndex));
                    if (invoice == null) {
                        return;
                    }
                    createDialogHolder = new AlertDialogHolder(dialog);
                    viewModel.createInvoice(invoice);
                }));
        dialog.show();
    }

    private Invoice readInvoiceForm(View dialogView, Apartment apartment) {
        if (selectedDueAt <= 0) {
            ((TextInputLayout) dialogView.findViewById(R.id.tilInvoiceDueDate))
                    .setError(getString(R.string.invoice_admin_error_due_date));
            return null;
        }

        Long electricity = readAmount(dialogView, R.id.etInvoiceElectricity, R.id.tilInvoiceElectricity);
        Long water = readAmount(dialogView, R.id.etInvoiceWater, R.id.tilInvoiceWater);
        Long service = readAmount(dialogView, R.id.etInvoiceService, R.id.tilInvoiceService);
        Long parking = readAmount(dialogView, R.id.etInvoiceParking, R.id.tilInvoiceParking);
        if (electricity == null || water == null || service == null || parking == null) {
            return null;
        }

        Invoice invoice = new Invoice();
        invoice.setApartmentId(apartment.getId());
        TextInputEditText periodInput = dialogView.findViewById(R.id.etInvoiceCreatePeriod);
        invoice.setPeriod(periodInput.getText() == null ? "" : periodInput.getText().toString().trim());
        invoice.setElectricityVnd(electricity);
        invoice.setWaterVnd(water);
        invoice.setServiceVnd(service);
        invoice.setParkingVnd(parking);
        invoice.setTotalVnd(electricity + water + service + parking);
        invoice.setDueAt(new Date(selectedDueAt));
        return invoice;
    }

    private Long readAmount(View dialogView, int inputId, int layoutId) {
        TextInputEditText input = dialogView.findViewById(inputId);
        TextInputLayout layout = dialogView.findViewById(layoutId);
        String value = input.getText() == null ? "" : input.getText().toString().trim();
        try {
            long amount = Long.parseLong(value);
            if (amount < 0 || amount > 100000000L) {
                throw new NumberFormatException();
            }
            layout.setError(null);
            return amount;
        } catch (NumberFormatException exception) {
            layout.setError(getString(R.string.invoice_admin_error_amount));
            return null;
        }
    }

    private void showDueDatePicker(TextInputEditText dueDateInput, TextInputLayout dueDateLayout) {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.invoice_admin_due_date)
                .setSelection(selectedDueAt > 0 ? selectedDueAt : MaterialDatePicker.todayInUtcMilliseconds())
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            selectedDueAt = selection;
            dueDateInput.setText(new SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("vi-VN"))
                    .format(new Date(selection)));
            dueDateLayout.setError(null);
        });
        picker.show(getSupportFragmentManager(), "invoice_due_date");
    }

    private void renderAction(UiState<String> state) {
        if (state == null || state.getStatus() == UiState.Status.LOADING) {
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            if (createDialogHolder != null) {
                createDialogHolder.dialog.dismiss();
                createDialogHolder = null;
            }
            Toast.makeText(this, R.string.invoice_admin_action_success, Toast.LENGTH_SHORT).show();
            loadSelectedPeriod();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            Toast.makeText(this, errorMessageFor(state.getMessage()), Toast.LENGTH_LONG).show();
        }
        viewModel.consumeActionState();
    }

    private int errorMessageFor(String errorCode) {
        if (InvoiceRepository.ERR_DUPLICATE_PERIOD.equals(errorCode)) {
            return R.string.invoice_error_duplicate_period;
        }
        if (InvoiceRepository.ERR_ALREADY_PAID.equals(errorCode)) {
            return R.string.invoice_error_already_paid;
        }
        if (InvoiceRepository.ERR_INVALID_INVOICE.equals(errorCode)) {
            return R.string.invoice_error_invalid_invoice;
        }
        return R.string.invoice_error_update;
    }

    private void openReconciliation(Invoice invoice) {
        android.content.Intent intent = new android.content.Intent(this, PaymentReconciliationActivity.class);
        intent.putExtra(com.example.quanlychungcu.core.common.IntentKeys.EXTRA_INVOICE_ID, invoice.getId());
        paymentLauncher.launch(intent);
    }

    private String currentPeriod() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    private static final class AlertDialogHolder {
        private final androidx.appcompat.app.AlertDialog dialog;

        private AlertDialogHolder(androidx.appcompat.app.AlertDialog dialog) {
            this.dialog = dialog;
        }
    }
}