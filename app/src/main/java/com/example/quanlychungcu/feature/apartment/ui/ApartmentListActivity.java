package com.example.quanlychungcu.feature.apartment.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Apartment;
import com.example.quanlychungcu.feature.apartment.data.ApartmentRepository;

import java.util.List;

public class ApartmentListActivity extends ApartmentActivity {
    private ApartmentViewModel viewModel;
    private ApartmentAdapter adapter;
    private RecyclerView list;
    private View loading;
    private View empty;
    private View error;
    private View previous;
    private View next;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (hasAdminSession()) {
            initViews();
            setupScreen();
            setupNavigation();
            viewModel.getListState().observe(this, this::render);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null && hasAdminSession()) {
            viewModel.loadList();
        }
    }

    private void initViews() {
        setContentView(R.layout.activity_apartment_list);
        viewModel = getApartmentViewModel();
        list = findViewById(R.id.rvApartments);
        loading = findViewById(R.id.viewLoading);
        empty = findViewById(R.id.viewEmpty);
        error = findViewById(R.id.viewError);
        previous = findViewById(R.id.btnApartmentPrevious);
        next = findViewById(R.id.btnApartmentNext);
        ((TextView) findViewById(R.id.tvEmptyMessage)).setText(R.string.apartment_empty);
        ((TextView) findViewById(R.id.tvErrorMessage)).setText(R.string.apartment_load_failed);
        adapter = new ApartmentAdapter(this::openDetail);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
    }

    private void setupNavigation() {
        findViewById(R.id.btnApartmentAdd).setOnClickListener(view ->
                startActivity(new Intent(this, ApartmentFormActivity.class)));
        findViewById(R.id.btnRetry).setOnClickListener(view -> viewModel.loadList());
        previous.setOnClickListener(view -> viewModel.previousPage());
        next.setOnClickListener(view -> viewModel.nextPage());
    }

    private void openDetail(Apartment apartment) {
        Intent intent = new Intent(this, ApartmentDetailActivity.class);
        intent.putExtra(IntentKeys.EXTRA_APARTMENT_ID, apartment.getId());
        startActivity(intent);
    }

    private void render(UiState<List<Apartment>> state) {
        UiState.Status status = state.getStatus();
        boolean loaded = status == UiState.Status.SUCCESS;
        show(list, loaded);
        show(loading, status == UiState.Status.LOADING);
        show(empty, status == UiState.Status.EMPTY);
        show(error, status == UiState.Status.ERROR);
        show(previous, status != UiState.Status.LOADING && viewModel.hasPreviousPage());
        show(next, loaded && state.getData().size() == ApartmentRepository.PAGE_SIZE);
        if (loaded) {
            adapter.submitList(state.getData(), () -> list.scrollToPosition(0));
        }
    }
}
