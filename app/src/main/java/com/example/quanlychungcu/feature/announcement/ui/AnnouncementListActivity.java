package com.example.quanlychungcu.feature.announcement.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Announcement;

public class AnnouncementListActivity extends AnnouncementReaderActivity {
    private AnnouncementReaderAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasResidentSession()) {
            return;
        }
        setupReader(R.layout.activity_announcement_reader_list, this::load, R.string.announcement_reader_empty);
        setupList();
        observeList();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null) {
            load();
        }
    }

    private NewsSearch search;

    private void setupList() {
        RecyclerView list = findViewById(R.id.rvAnnouncementReader);
        adapter = new AnnouncementReaderAdapter(this::openDetail);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        search = new NewsSearch(this, rows -> adapter.submitList(rows, () -> list.scrollToPosition(0)));
    }

    private void observeList() {
        viewModel.getList().observe(this, state -> {
            if (state.getStatus() == UiState.Status.SUCCESS) {
                search.submit(state.getData());
            }
            renderStatus(state, R.id.rvAnnouncementReader);
        });
    }

    private void load() {
        if (hasResidentSession()) {
            viewModel.loadList();
        }
    }

    private void openDetail(Announcement announcement) {
        Intent intent = new Intent(this, AnnouncementDetailActivity.class);
        intent.putExtra(IntentKeys.EXTRA_ANNOUNCEMENT_ID, announcement.getId());
        startActivity(intent);
    }
}
