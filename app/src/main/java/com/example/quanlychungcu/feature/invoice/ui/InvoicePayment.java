package com.example.quanlychungcu.feature.invoice.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.model.Invoice;
import com.example.quanlychungcu.core.model.InvoiceStatus;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.journeyapps.barcodescanner.BarcodeEncoder;

final class InvoicePayment {
    static boolean canPay(String status, long amount) {
        return InvoiceStatus.UNPAID.equals(status) && amount > 0;
    }

    static void show(Context context, Invoice invoice, CharSequence amount) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_invoice_payment, null);
        String info = context.getString(R.string.invoice_pay_info, amount,
                invoice.getApartmentId(), invoice.getPeriod());
        TextView details = view.findViewById(R.id.paymentDetails);
        details.setText(info);
        String sample = context.getString(R.string.invoice_pay_note) + "\n" + info;
        bindQr(view.findViewById(R.id.paymentQr), sample);
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.invoice_pay_title)
                .setView(view)
                .setNegativeButton(R.string.invoice_pay_close, null)
                .setPositiveButton(R.string.invoice_pay_copy, (dialog, which) ->
                        context.getSystemService(ClipboardManager.class).setPrimaryClip(
                                ClipData.newPlainText(context.getString(R.string.invoice_pay_title), sample)))
                .show();
    }

    private static void bindQr(ImageView image, String sample) {
        try {
            com.google.zxing.common.BitMatrix matrix = new com.google.zxing.qrcode.QRCodeWriter()
                    .encode(sample, BarcodeFormat.QR_CODE, 640, 640,
                            java.util.Collections.singletonMap(com.google.zxing.EncodeHintType.CHARACTER_SET, "UTF-8"));
            image.setImageBitmap(new BarcodeEncoder().createBitmap(matrix));
        } catch (WriterException e) {
            image.setVisibility(View.GONE);
        }
    }
}
