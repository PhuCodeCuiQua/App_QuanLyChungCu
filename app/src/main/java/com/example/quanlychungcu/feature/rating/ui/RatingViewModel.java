package com.example.quanlychungcu.feature.rating.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.rating.data.RatingRepository;
import com.example.quanlychungcu.feature.rating.model.Rating;
import java.time.YearMonth;
import java.util.List;

final class RatingViewModel extends ViewModel {
    final MutableLiveData<UiState<Rating>> own = new MutableLiveData<>();
    final MutableLiveData<UiState<List<Rating>>> reports = new MutableLiveData<>();
    final String uid, ticketId;
    YearMonth period = YearMonth.now(Rating.VN);
    int category;
    boolean saving;
    private final RatingRepository repo;

    RatingViewModel(RatingRepository repo, String uid, String ticketId) {
        this.repo = repo;
        this.uid = uid;
        this.ticketId = ticketId;
        if (!ticketId.isEmpty()) category = Rating.SERVICES.length - 1;
    }

    private <T> DataCallback<T> callback(MutableLiveData<UiState<T>> state) {
        state.setValue(UiState.loading());
        return new DataCallback<T>() {
            public void onSuccess(T data) { state.setValue(UiState.success(data)); }
            public void onError(String message) { state.setValue(UiState.error(message)); }
        };
    }

    private String key() {
        return Rating.key(uid, Rating.SERVICES[category], ticketId, period);
    }

    void load() {
        saving = false;
        period = YearMonth.now(Rating.VN);
        repo.get(key(), callback(own));
    }

    void submit(int stars, String comment) {
        if (stars < 1 || stars > 5 || comment.length() > 1000) return;
        Rating value = new Rating();
        value.category = Rating.SERVICES[category];
        value.uid = uid;
        value.ticketId = ticketId;
        value.stars = stars;
        value.comment = comment;
        saving = true;
        repo.save(key(), value, callback(own));
    }

    void report(int step) {
        period = period.plusMonths(step);
        repo.month(period, callback(reports));
    }
}
