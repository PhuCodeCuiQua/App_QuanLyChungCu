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
    private final androidx.activity.result.ActivityResultLauncher<String> savePdf =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf"), uri -> {
                if (uri == null || !hasResidentSession()) return;
                com.example.quanlychungcu.app.ChungCuApp.from(this).getAnnouncementRepository(this)
                        .getPdf(id).addOnCompleteListener(task -> new Thread(() -> {
                            int message = R.string.news_failed;
                            if (task.isSuccessful() && task.getResult().getBlob("data") != null) {
                                try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                                    out.write(task.getResult().getBlob("data").toBytes());
                                    message = R.string.news_saved;
                                } catch (java.io.IOException | RuntimeException error) {
                                    message = R.string.news_failed;
                                }
                            }
                            int result = message;
                            runOnUiThread(() -> android.widget.Toast.makeText(getApplicationContext(), result,
                                    android.widget.Toast.LENGTH_LONG).show());
                        }).start());
            });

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
        ((TextView) findViewById(R.id.tvAnnouncementReaderTitle)).setText(NewsSearch.heading(announcement));
        View download = findViewById(R.id.newsDownload);
        download.setVisibility(announcement.hasPdf ? View.VISIBLE : View.GONE);
        download.setOnClickListener(v -> savePdf.launch("ban-tin-" + id + ".pdf"));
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
