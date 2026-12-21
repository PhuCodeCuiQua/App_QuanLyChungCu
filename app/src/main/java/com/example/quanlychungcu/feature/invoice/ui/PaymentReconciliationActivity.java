package com.example.quanlychungcu.feature.invoice.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.image.ImageCompressor;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.invoice.data.PaymentReconciliationRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.Blob;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public final class PaymentReconciliationActivity extends AppCompatActivity {
    private final Locale locale = new Locale("vi", "VN");
    private final ImageCompressor compressor = new ImageCompressor();
    private final ActivityResultLauncher<PickVisualMediaRequest> picker =
            registerForActivityResult(
                    new ActivityResultContracts.PickVisualMedia(), this::attachProof);
    private PaymentReconciliationViewModel model;
    private TextInputLayout entryLayout;
    private TextInputEditText entry;
    private MaterialButton submit;
    private MaterialButton attach;
    private MaterialButton remove;
    private TextView message;
    private LinearLayout history;
    private boolean preparingProof;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        String id = getIntent().getStringExtra(IntentKeys.EXTRA_INVOICE_ID);
        if (id == null
                || id.isEmpty()
                || !session.isSignedIn()
                || !session.hasSession()
                || !Role.ADMIN.equals(session.getRole())
                || !UserStatus.ACTIVE.equals(session.getStatus())) {
            finish();
            return;
        }

        setContentView(R.layout.activity_payment_reconciliation);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.paymentRoot));
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new PaymentReconciliationViewModel(
                                                        new PaymentReconciliationRepository(
                                                                app.getFirestore(), app.getAuth()),
                                                        id));
                                    }
                                })
                        .get(PaymentReconciliationViewModel.class);
        setup();
        if (model.invoice.getValue() == null) model.load();
    }

    private void setup() {
        entryLayout = findViewById(R.id.tilPaymentEntry);
        entry = findViewById(R.id.etPaymentEntry);
        submit = findViewById(R.id.btnPaymentSubmit);
        attach = findViewById(R.id.btnPaymentAttach);
        remove = findViewById(R.id.btnPaymentRemove);
        message = findViewById(R.id.tvPaymentMessage);
        history = findViewById(R.id.paymentHistory);
        findViewById(R.id.btnPaymentBack).setOnClickListener(view -> finish());
        findViewById(R.id.btnPaymentReload).setOnClickListener(view -> model.load());
        attach.setOnClickListener(
                view ->
                        picker.launch(
                                new PickVisualMediaRequest.Builder()
                                        .setMediaType(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                                        .INSTANCE)
                                        .build()));
        remove.setOnClickListener(view -> model.attachment.setValue(null));
        submit.setOnClickListener(view -> submit());
        model.invoice.observe(this, this::renderInvoice);
        model.events.observe(this, this::renderHistory);
        model.loading.observe(this, ignored -> renderControls());
        model.error.observe(this, ignored -> renderControls());
        model.attachment.observe(this, ignored -> renderControls());
        model.saved.observe(
                this,
                saved -> {
                    if (!Boolean.TRUE.equals(saved)) return;
                    entry.setText("");
                    setResult(RESULT_OK);
                    Toast.makeText(this, R.string.payment_saved, Toast.LENGTH_SHORT).show();
                    model.saved.setValue(false);
                });
    }

    private void renderInvoice(PaymentReconciliationRepository.Snapshot snapshot) {
        TextView heading = findViewById(R.id.tvPaymentInvoice);
        if (snapshot != null) {
            Invoice invoice = snapshot.invoice;
            heading.setText(
                    getString(
                            R.string.payment_invoice,
                            invoice.getApartmentId(),
                            invoice.getPeriod(),
                            NumberFormat.getIntegerInstance(locale).format(invoice.getTotalVnd()),
                            getString(
                                    isPaid()
                                            ? R.string.invoice_admin_status_paid
                                            : R.string.invoice_admin_status_unpaid)));
        }
        renderControls();
    }

    private boolean isPaid() {
        var current = model.invoice.getValue();
        return current != null && InvoiceStatus.PAID.equals(current.invoice.getStatus());
    }

    private void renderControls() {
        boolean loaded = model.invoice.getValue() != null;
        boolean busy = preparingProof || Boolean.TRUE.equals(model.loading.getValue());
        boolean reverse = isPaid();
        boolean attached = model.attachment.getValue() != null;
        entryLayout.setVisibility(loaded ? View.VISIBLE : View.GONE);
        entryLayout.setHint(
                getString(reverse ? R.string.payment_reason : R.string.payment_reference));
        entry.setFilters(new InputFilter[] {new InputFilter.LengthFilter(reverse ? 250 : 100)});
        entry.setEnabled(!busy);
        submit.setVisibility(loaded ? View.VISIBLE : View.GONE);
        submit.setEnabled(loaded && !busy);
        submit.setText(reverse ? R.string.payment_reverse : R.string.invoice_admin_confirm_paid);
        attach.setVisibility(loaded && !reverse ? View.VISIBLE : View.GONE);
        attach.setText(attached ? R.string.payment_replace_proof : R.string.payment_attach);
        attach.setEnabled(!busy);
        remove.setVisibility(loaded && !reverse && attached ? View.VISIBLE : View.GONE);
        remove.setEnabled(!busy);
        findViewById(R.id.btnPaymentReload).setEnabled(!busy);
        message.setText(
                busy
                        ? R.string.payment_loading
                        : Boolean.TRUE.equals(model.error.getValue())
                                ? R.string.payment_error
                                : attached && !reverse
                                        ? R.string.payment_proof_ready
                                        : R.string.payment_empty_message);
    }

    private void submit() {
        String text = entry.getText().toString().trim();
        boolean reverse = isPaid();
        entryLayout.setError(null);
        if (reverse
                ? text.isEmpty() || text.length() > 250
                : !text.matches("[A-Za-z0-9._/-]{1,100}")) {
            entryLayout.setError(
                    getString(
                            reverse
                                    ? R.string.payment_reason_error
                                    : R.string.payment_reference_error));
            return;
        }
        if (!reverse) {
            model.save(false, text);
        } else {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.payment_reverse)
                    .setMessage(R.string.payment_reverse_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(
                            R.string.payment_reverse, (dialog, which) -> model.save(true, text))
                    .show();
        }
    }

    private void attachProof(Uri uri) {
        if (uri == null) return;
        preparingProof = true;
        renderControls();
        compressor.compress(
                this,
                uri,
                new DataCallback<File>() {
                    @Override
                    public void onSuccess(File file) {
                        java.util.concurrent.CompletableFuture.supplyAsync(() -> toBlob(file))
                                .thenAccept(blob -> runOnUiThread(() -> finishProof(blob)));
                    }

                    @Override
                    public void onError(String ignored) {
                        finishProof(null);
                    }
                });
    }

    private Blob toBlob(File file) {
        try {
            if (file.length() <= 0
                    || file.length() > PaymentReconciliationRepository.MAX_PROOF_BYTES) return null;
            return Blob.fromBytes(Files.readAllBytes(file.toPath()));
        } catch (IOException error) {
            return null;
        } finally {
            file.delete();
        }
    }

    private void finishProof(Blob blob) {
        if (isFinishing() || isDestroyed()) return;
        preparingProof = false;
        if (blob == null)
            Toast.makeText(this, R.string.payment_proof_error, Toast.LENGTH_LONG).show();
        else model.attachment.setValue(blob);
        renderControls();
    }

    private void renderHistory(List<PaymentReconciliationRepository.Event> items) {
        history.removeAllViews();
        if (items == null || items.isEmpty()) {
            TextView empty =
                    (TextView)
                            getLayoutInflater()
                                    .inflate(R.layout.item_section_detail, history, false);
            empty.setText(items == null ? R.string.payment_error : R.string.payment_no_history);
            history.addView(empty);
            return;
        }
        DateFormat format =
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale);
        for (var event : items) {
            View row = getLayoutInflater().inflate(R.layout.item_payment_event, history, false);
            TextView summary = row.findViewById(R.id.tvPaymentEvent);
            boolean reverse = "REVERSED".equals(event.kind);
            String body =
                    getString(
                            reverse
                                    ? R.string.payment_event_reversed
                                    : R.string.payment_event_confirmed,
                            reverse ? event.reason : event.reference);
            String when = event.createdAt == null ? "" : format.format(event.createdAt);
            summary.setText(getString(R.string.payment_event_details, body, when, event.actor));
            View proof = row.findViewById(R.id.btnPaymentViewProof);
            proof.setVisibility(event.hasProof ? View.VISIBLE : View.GONE);
            proof.setOnClickListener(view -> viewProof(event.id));
            history.addView(row);
        }
    }

    private void viewProof(String eventId) {
        model.loadProof(eventId)
                .addOnCompleteListener(
                        this,
                        task -> {
                            Blob blob = task.isSuccessful() ? task.getResult() : null;
                            byte[] bytes = blob == null ? null : blob.toBytes();
                            Bitmap bitmap =
                                    bytes == null
                                            ? null
                                            : BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            if (bitmap == null) {
                                Toast.makeText(
                                                this,
                                                R.string.payment_proof_error,
                                                Toast.LENGTH_LONG)
                                        .show();
                                return;
                            }
                            ImageView image =
                                    (ImageView)
                                            getLayoutInflater()
                                                    .inflate(R.layout.dialog_image_preview, null);
                            image.setMaxHeight(
                                    getResources().getDisplayMetrics().heightPixels * 2 / 3);
                            image.setImageBitmap(bitmap);
                            new MaterialAlertDialogBuilder(this)
                                    .setTitle(R.string.payment_view_proof)
                                    .setView(image)
                                    .setPositiveButton(android.R.string.ok, null)
                                    .show();
                        });
    }
}
