package com.example.quanlychungcu.feature.survey.ui;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.feature.survey.data.SurveyRepository;
import com.example.quanlychungcu.feature.survey.model.Survey;
import java.util.List;

final class SurveyViewModel extends ViewModel {
    private final SurveyRepository repo;
    final MutableLiveData<UiState<List<Survey>>> rows = new MutableLiveData<>();
    final MutableLiveData<UiState<Void>> write = new MutableLiveData<>();
    final MutableLiveData<UiState<Integer>> choice = new MutableLiveData<>();
    final MutableLiveData<UiState<int[]>> counts = new MutableLiveData<>();
    Survey selected;
    long deadline;

    SurveyViewModel(SurveyRepository repo) { this.repo = repo; }

    private <T> DataCallback<T> callback(MutableLiveData<UiState<T>> state) {
        state.setValue(UiState.loading());
        return new DataCallback<T>() {
            public void onSuccess(T data) { state.setValue(UiState.success(data)); }
            public void onError(String message) { state.setValue(UiState.error(message)); }
        };
    }

    void load() { repo.list(callback(rows)); }
    void create(Survey survey) { repo.create(survey, callback(write)); }
    void vote(String uid, int index) { repo.vote(selected, uid, index, callback(write)); }
    void open(Survey survey, boolean admin, String uid) {
        selected = survey;
        if (admin) repo.results(survey, callback(counts));
        else repo.ownChoice(survey, uid, callback(choice));
    }
}
