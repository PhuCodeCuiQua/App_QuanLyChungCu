package com.example.quanlychungcu.feature.home.ui;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.model.Role;

public class ResidentHomeActivity extends HomeActivity {
    @Override
    protected int getHomeLayout() {
        return R.layout.activity_home_resident;
    }

    @Override
    protected String getRequiredRole() {
        return Role.RESIDENT;
    }

    @Override
    protected void setupMenu() {
        bindRoute(R.id.btnHomeParking, Routes.PARKING);
        bindRoute(R.id.btnHomeMyApartment, Routes.MY_APARTMENT);
        bindRoute(R.id.btnHomeAnnouncementList, Routes.ANNOUNCEMENT_LIST);
        bindRoute(R.id.btnHomeInvoiceResident, Routes.INVOICE_RESIDENT);
        bindRoute(R.id.btnHomeTicketList, Routes.TICKET_LIST);
        bindRoute(R.id.btnHomeTicketCreate, Routes.TICKET_CREATE);
        bindRoute(R.id.btnHomeProfile, Routes.PROFILE);
    }
}
