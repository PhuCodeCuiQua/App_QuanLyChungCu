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

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class InvoiceResidentAdapter extends RecyclerView.Adapter<InvoiceResidentAdapter.InvoiceViewHolder> {

    private final List<Invoice> invoices = new ArrayList<>();
    private final Locale vietnameseLocale = new Locale("vi", "VN");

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
                .inflate(R.layout.item_invoice_resident, parent, false);
        return new InvoiceViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull InvoiceViewHolder holder, int position) {
        Invoice invoice = invoices.get(position);
        holder.bind(invoice, vietnameseLocale);
    }

    @Override
    public int getItemCount() {
        return invoices.size();
    }

    static final class InvoiceViewHolder extends RecyclerView.ViewHolder {
        private final TextView period;
        private final TextView status;
        private final TextView dueAt;
        private final TextView electricity;
        private final TextView water;
        private final TextView service;
        private final TextView parking;
        private final TextView total;

        InvoiceViewHolder(@NonNull View itemView) {
            super(itemView);
            period = itemView.findViewById(R.id.tvInvoiceResidentPeriod);
            status = itemView.findViewById(R.id.tvInvoiceResidentStatus);
            dueAt = itemView.findViewById(R.id.tvInvoiceResidentDueAt);
            electricity = itemView.findViewById(R.id.tvInvoiceResidentElectricity);
            water = itemView.findViewById(R.id.tvInvoiceResidentWater);
            service = itemView.findViewById(R.id.tvInvoiceResidentService);
            parking = itemView.findViewById(R.id.tvInvoiceResidentParking);
            total = itemView.findViewById(R.id.tvInvoiceResidentTotal);
        }

        void bind(Invoice invoice, Locale locale) {
            period.setText(itemView.getContext().getString(
                    R.string.invoice_resident_period, invoice.getPeriod()));
            bindStatus(invoice);
            dueAt.setText(itemView.getContext().getString(
                    R.string.invoice_resident_due_at, formatDate(invoice.getDueAt(), locale)));
                electricity.setText(formatFee(R.string.invoice_resident_electricity,
                    invoice.getElectricityVnd(), locale));
                water.setText(formatFee(R.string.invoice_resident_water, invoice.getWaterVnd(), locale));
                service.setText(formatFee(R.string.invoice_resident_service, invoice.getServiceVnd(), locale));
                parking.setText(formatFee(R.string.invoice_resident_parking, invoice.getParkingVnd(), locale));
            total.setText(formatMoney(invoice.getTotalVnd(), locale));
            View pay = itemView.findViewById(R.id.btnInvoicePay);
            boolean available = InvoicePayment.canPay(invoice.getStatus(), invoice.getTotalVnd());
            pay.setVisibility(available ? View.VISIBLE : View.GONE);
            pay.setOnClickListener(available
                    ? v -> InvoicePayment.show(v.getContext(), invoice, total.getText()) : null);
        }

        private void bindStatus(Invoice invoice) {
            if (InvoiceStatus.PAID.equals(invoice.getStatus())) {
                ServiceRequestStatus.bind(status, R.string.invoice_status_paid, InvoiceStatus.PAID);
                return;
            }
            Date dueDate = invoice.getDueAt();
            if (dueDate != null && dueDate.before(new Date())) {
                ServiceRequestStatus.bind(status, R.string.invoice_status_overdue, "OVERDUE");
            } else {
                ServiceRequestStatus.bind(status, R.string.invoice_status_unpaid, InvoiceStatus.UNPAID);
            }
        }

        private String formatDate(Date date, Locale locale) {
            if (date == null) {
                return itemView.getContext().getString(R.string.invoice_value_unavailable);
            }
            return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(date);
        }

        private String formatMoney(long amount, Locale locale) {
            NumberFormat numberFormat = NumberFormat.getNumberInstance(locale);
            return itemView.getContext().getString(
                    R.string.invoice_resident_amount, numberFormat.format(amount));
        }

        private String formatFee(int labelResource, long amount, Locale locale) {
            return itemView.getContext().getString(R.string.invoice_resident_fee_value,
                    itemView.getContext().getString(labelResource), formatMoney(amount, locale));
        }
    }
}