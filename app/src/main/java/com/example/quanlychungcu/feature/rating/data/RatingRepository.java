package com.example.quanlychungcu.feature.rating.data;

import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.feature.rating.model.Rating;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;
import java.time.YearMonth;
import java.util.List;

public final class RatingRepository {
    private final CollectionReference ratings;

    public RatingRepository(FirebaseFirestore db) { ratings = db.collection("ratings"); }

    public void get(String key, DataCallback<Rating> cb) {
        ratings.document(key).get(Source.SERVER)
                .addOnSuccessListener(doc -> cb.onSuccess(doc.toObject(Rating.class)))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void save(String key, Rating rating, DataCallback<Rating> cb) {
        ratings.document(key).set(rating).addOnSuccessListener(v -> cb.onSuccess(rating))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }

    public void month(YearMonth period, DataCallback<List<Rating>> cb) {
        ratings.whereGreaterThanOrEqualTo("createdAt", Rating.start(period))
                .whereLessThan("createdAt", Rating.start(period.plusMonths(1)))
                .orderBy("createdAt", Query.Direction.DESCENDING).get(Source.SERVER)
                .addOnSuccessListener(rows -> cb.onSuccess(rows.toObjects(Rating.class)))
                .addOnFailureListener(e -> cb.onError(e.getMessage()));
    }
}
