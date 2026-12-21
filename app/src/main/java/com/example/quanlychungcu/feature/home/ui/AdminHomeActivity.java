package com.example.quanlychungcu.feature.home.ui;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.Routes;
import com.example.quanlychungcu.core.model.Role;

public class AdminHomeActivity extends HomeActivity {
    @Override
    protected int getHomeLayout() {
        return R.layout.activity_home_admin;
    }

    @Override
    protected String getRequiredRole() {
        return Role.ADMIN;
    }

    @Override
    protected void setupMenu() {
        bindRoute(R.id.btnHomeFeaturedRoom, Routes.AMENITIES);
        bindRoute(R.id.btnHomeFeaturedMove, Routes.MOVING);
        bindRoute(R.id.btnHomeAmenity, Routes.AMENITIES);
        bindWalkIn(R.id.btnHomePoolInfo, R.string.amenity_pool);
        bindWalkIn(R.id.btnHomeGymInfo, R.string.amenity_gym);
        bindRoute(R.id.btnHomeCardRequest, Routes.RESIDENT_CARDS);
        bindRoute(R.id.btnHomeMove, Routes.MOVING);
        bindRoute(R.id.btnHomeParking, Routes.PARKING);
        bindRoute(R.id.btnHomeApartments, Routes.APARTMENTS);
        bindRoute(R.id.btnHomeResidentApproval, Routes.RESIDENT_APPROVAL);
        bindRoute(R.id.btnHomeAnnouncementManage, Routes.ANNOUNCEMENT_MANAGE);
        bindRoute(R.id.btnHomeInvoiceAdmin, Routes.INVOICE_ADMIN);
        bindRoute(R.id.btnHomeTicketAdmin, Routes.TICKET_ADMIN);
    }
}
