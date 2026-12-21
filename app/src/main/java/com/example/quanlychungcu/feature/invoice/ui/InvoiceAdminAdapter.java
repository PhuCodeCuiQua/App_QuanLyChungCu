package com.example.quanlychungcu.feature.invoice.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.core.ui.ServiceRequestStatus;
import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class InvoiceAdminAdapter extends RecyclerView.Adapter<InvoiceAdminAdapter.InvoiceViewHolder> {

    private final List<Invoice> invoices = new ArrayList<>();
    private final OnMarkPaidListener markPaidListener;
    private final Locale vietnameseLocale = new Locale("vi", "VN");

    public InvoiceAdminAdapter(OnMarkPaidListener markPaidListener) {
        this.markPaidListener = markPaidListener;
    }

    public void submitList(List<Invoice> items) {
        invoices.clear();
        if (items != null) {
            invoices.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public InvoiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_invoice_admin, parent, false);
        return new InvoiceViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull InvoiceViewHolder holder, int position) {
        holder.bind(invoices.get(position), vietnameseLocale, markPaidListener);
    }

    @Override
    public int getItemCount() {
        return invoices.size();
    }

    static final class InvoiceViewHolder extends RecyclerView.ViewHolder {
        private final TextView apartment;
        private final TextView period;
        private final TextView status;
        private final TextView dueAt;
        private final TextView total;
        private final MaterialButton markPaidButton;

        InvoiceViewHolder(@NonNull View itemView) {
            super(itemView);
            apartment = itemView.findViewById(R.id.tvInvoiceAdminApartment);
            period = itemView.findViewById(R.id.tvInvoiceAdminPeriod);
            status = itemView.findViewById(R.id.tvInvoiceAdminStatus);
            dueAt = itemView.findViewById(R.id.tvInvoiceAdminDueAt);
            total = itemView.findViewById(R.id.tvInvoiceAdminTotal);
            markPaidButton = itemView.findViewById(R.id.btnInvoiceAdminMarkPaid);
        }

        void bind(Invoice invoice, Locale locale, OnMarkPaidListener listener) {
            apartment.setText(itemView.getContext().getString(
                    R.string.invoice_admin_apartment, invoice.getApartmentId()));
            period.setText(itemView.getContext().getString(
                    R.string.invoice_admin_period, invoice.getPeriod()));
            bindStatus(invoice);
            dueAt.setText(itemView.getContext().getString(
                    R.string.invoice_admin_due_at, formatDate(invoice.getDueAt(), locale)));
            NumberFormat numberFormat = NumberFormat.getNumberInstance(locale);
            total.setText(itemView.getContext().getString(
                    R.string.invoice_admin_total, numberFormat.format(invoice.getTotalVnd())));

            markPaidButton.setText(R.string.payment_title);
            markPaidButton.setOnClickListener(view -> listener.onMarkPaid(invoice));
        }

        private void bindStatus(Invoice invoice) {
            if (InvoiceStatus.PAID.equals(invoice.getStatus())) {
                ServiceRequestStatus.bind(status, R.string.invoice_admin_status_paid, InvoiceStatus.PAID);
                return;
            }
            Date dueDate = invoice.getDueAt();
            if (dueDate != null && dueDate.before(new Date())) {
                ServiceRequestStatus.bind(status, R.string.invoice_admin_status_overdue, "OVERDUE");
            } else {
                ServiceRequestStatus.bind(status, R.string.invoice_admin_status_unpaid, InvoiceStatus.UNPAID);
            }
        }

        private String formatDate(Date date, Locale locale) {
            return date == null
                    ? itemView.getContext().getString(R.string.invoice_admin_value_unavailable)
                    : DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(date);
        }
    }

    public interface OnMarkPaidListener {
        void onMarkPaid(Invoice invoice);
    }
}