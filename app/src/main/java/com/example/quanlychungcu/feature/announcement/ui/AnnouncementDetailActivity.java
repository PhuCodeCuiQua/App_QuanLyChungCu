package com.example.quanlychungcu.feature.announcement.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.core.common.IntentKeys;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.ImageLoader;
import com.example.quanlychungcu.core.model.Announcement;

import java.util.List;

public class AnnouncementDetailActivity extends AnnouncementReaderActivity {
    private static final ImageLoader IMAGE_LOADER = new ImageLoader();
    private static final int[] IMAGE_IDS = {
            R.id.ivAnnouncementReaderFirst, R.id.ivAnnouncementReaderSecond, R.id.ivAnnouncementReaderThird
    };
    private String id;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!hasResidentSession() || !readAnnouncementId()) {
            finish();
            return;
        }
        setupReader(R.layout.activity_announcement_reader_detail, this::load,
                R.string.announcement_reader_unavailable);
        observeDetail();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null) {
            load();
        }
    }

    private boolean readAnnouncementId() {
        id = getIntent().getStringExtra(IntentKeys.EXTRA_ANNOUNCEMENT_ID);
        return id != null && !id.trim().isEmpty();
    }

    private void observeDetail() {
        viewModel.getDetail().observe(this, state -> {
            if (state.getStatus() == UiState.Status.SUCCESS) {
                bind(state.getData());
            }
            renderStatus(state, R.id.announcementReaderDetailContent);
        });
    }

    private void load() {
        if (hasResidentSession()) {
            viewModel.loadDetail(id);
        }
    }

    private void bind(Announcement announcement) {
        ((TextView) findViewById(R.id.tvAnnouncementReaderTitle)).setText(announcement.getTitle());
        ((TextView) findViewById(R.id.tvAnnouncementReaderBody)).setText(announcement.getBody());
        AnnouncementReaderAdapter.showDate(findViewById(R.id.tvAnnouncementReaderDate), announcement.getCreatedAt());
        List<String> urls = announcement.getImageUrls();
        for (int index = 0; index < IMAGE_IDS.length; index++) {
            bindImage(findViewById(IMAGE_IDS[index]), urls != null && index < urls.size() ? urls.get(index) : null);
        }
    }

    private void bindImage(ImageView view, String url) {
        view.setTag(null);
        view.setImageDrawable(null);
        boolean available = url != null && !url.trim().isEmpty();
        view.setVisibility(available ? View.VISIBLE : View.GONE);
        if (available) {
            IMAGE_LOADER.load(view, url);
        }
    }
}
