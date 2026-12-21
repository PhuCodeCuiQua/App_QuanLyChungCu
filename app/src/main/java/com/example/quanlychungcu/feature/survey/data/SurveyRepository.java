package com.example.quanlychungcu.feature.survey.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.feature.survey.model.Survey;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;
import java.util.Collections;
import java.util.List;

public final class SurveyRepository {
    private final CollectionReference surveys;

    public SurveyRepository(FirebaseFirestore db) {
        surveys = db.collection("surveys");
    }

    public void list(DataCallback<List<Survey>> cb) {
        surveys.orderBy("deadline", Query.Direction.DESCENDING).get(Source.SERVER)
                .addOnSuccessListener(rows -> cb.onSuccess(rows.toObjects(Survey.class)))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void create(Survey survey, DataCallback<Void> cb) {
        surveys.add(survey).addOnSuccessListener(ref -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    private CollectionReference votes(Survey survey) {
        return surveys.document(survey.id).collection("votes");
    }

    public void vote(Survey survey, String uid, int choice, DataCallback<Void> cb) {
        votes(survey).document(uid).set(Collections.singletonMap("choice", choice))
                .addOnSuccessListener(cb::onSuccess).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void ownChoice(Survey survey, String uid, DataCallback<Integer> cb) {
        votes(survey).document(uid).get(Source.SERVER)
                .addOnSuccessListener(doc -> cb.onSuccess(doc.exists() ? doc.getLong("choice").intValue() : -1))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void results(Survey survey, DataCallback<int[]> cb) {
        votes(survey).get(Source.SERVER).addOnSuccessListener(rows -> {
            int[] counts = new int[survey.options.size()];
            for (DocumentSnapshot row : rows) counts[row.getLong("choice").intValue()]++;
            cb.onSuccess(counts);
        }).addOnFailureListener(e -> cb.onError(e.getMessage()));
    }
}
