package com.example.quanlychungcu.feature.apartment.ui;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;

import java.math.BigDecimal;

abstract class ApartmentActivity extends AppCompatActivity {
    protected final boolean hasAdminSession() {
        SessionManager session = ChungCuApp.from(this).getSessionManager();
        if (session.isSignedIn() && session.hasSession()
                && Role.ADMIN.equals(session.getRole())
                && UserStatus.ACTIVE.equals(session.getStatus())) {
            return true;
        }
        finish();
        return false;
    }

    protected final void setupScreen() {
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.apartmentRoot));
        findViewById(R.id.btnApartmentBack).setOnClickListener(view -> finish());
    }

    protected final ApartmentViewModel getApartmentViewModel() {
        ApartmentViewModel.Factory factory = new ApartmentViewModel.Factory(
                ChungCuApp.from(this).getApartmentRepository());
        return new ViewModelProvider(this, factory).get(ApartmentViewModel.class);
    }

    protected final void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    static String formatArea(double areaM2) {
        return BigDecimal.valueOf(areaM2).stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
