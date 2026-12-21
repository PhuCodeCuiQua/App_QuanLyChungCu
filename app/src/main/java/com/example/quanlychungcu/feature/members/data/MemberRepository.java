package com.example.quanlychungcu.feature.members.data;

import com.example.quanlychungcu.feature.members.model.Member;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.*;

import java.util.*;

public final class MemberRepository {
    private final FirebaseFirestore db;

    public MemberRepository(FirebaseFirestore db) {
        this.db = db;
    }

    private DocumentReference home(String apt) {
        return db.collection("households").document(apt);
    }

    public Task<List<String>> apartments() {
        return db.collection("apartments")
                .get(Source.SERVER)
                .continueWith(
                        task -> {
                            List<String> ids = new ArrayList<>();
                            for (DocumentSnapshot doc : task.getResult()) ids.add(doc.getId());
                            return ids;
                        });
    }

    public Task<Map<String, String>> candidates(String apt) {
        return db.collection("users")
                .whereEqualTo("apartmentId", apt)
                .get(Source.SERVER)
                .continueWith(
                        task -> {
                            Map<String, String> people = new LinkedHashMap<>();
                            for (DocumentSnapshot doc : task.getResult()) {
                                if ("ACTIVE".equals(doc.getString("status"))
                                        && "RESIDENT".equals(doc.getString("role"))) {
                                    String name = doc.getString("displayName"),
                                            email = doc.getString("email");
                                    people.put(
                                            doc.getId(),
                                            name == null && email == null
                                                    ? doc.getId()
                                                    : (name == null ? "" : name)
                                                            + (email == null ? "" : " · " + email));
                                }
                            }
                            return people;
                        });
    }

    public Task<String> head(String apt) {
        return home(apt).get(Source.SERVER).continueWith(t -> t.getResult().getString("head"));
    }

    public Task<Void> assign(String apt, String uid) {
        DocumentReference ref = home(apt);
        return db.runTransaction(
                tx -> {
                    if (tx.get(ref).exists()) tx.update(ref, "head", uid);
                    else {
                        Map<String, Object> data = new HashMap<>();
                        data.put("head", uid);
                        data.put("active", Collections.emptyList());
                        tx.set(ref, data);
                    }
                    return null;
                });
    }

    public Task<List<Member>> members(String apt) {
        return home(apt)
                .collection("members")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get(Source.SERVER)
                .continueWith(t -> t.getResult().toObjects(Member.class));
    }

    public Task<Void> submit(String apt, Member old, Member.Details draft) {
        CollectionReference list = home(apt).collection("members");
        DocumentReference ref = old == null ? list.document() : list.document(old.id);
        return db.runTransaction(
                tx -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("draft", draft);
                    data.put("state", "PENDING");
                    data.put("reason", "");
                    data.put("updatedAt", FieldValue.serverTimestamp());
                    if (old == null) {
                        data.put("current", null);
                        tx.set(ref, data);
                    } else {
                        checkVersion(tx.get(ref), old);
                        tx.update(ref, data);
                    }
                    return null;
                });
    }

    private static void checkVersion(DocumentSnapshot doc, Member old) {
        if (!old.updatedAt.equals(doc.getDate("updatedAt"))
                || !old.state.equals(doc.getString("state")))
            throw new IllegalStateException("STALE");
    }

    public Task<Void> decide(String apt, Member m, String reason) {
        DocumentReference h = home(apt), ref = h.collection("members").document(m.id);
        return db.runTransaction(
                tx -> {
                    DocumentSnapshot snap = tx.get(ref);
                    checkVersion(snap, m);
                    if (!"PENDING".equals(m.state)) throw new IllegalStateException("STALE");
                    if (!reason.isEmpty()) {
                        tx.update(
                                ref,
                                "state",
                                "REJECTED",
                                "reason",
                                reason,
                                "updatedAt",
                                FieldValue.serverTimestamp());
                        return null;
                    }
                    List<?> active = (List<?>) tx.get(h).get("active");
                    long limit =
                            tx.get(db.collection("apartments").document(apt))
                                    .getLong("maxResidents");
                    if (!m.draft.leaving && !active.contains(m.id) && active.size() + 1 >= limit)
                        throw new IllegalStateException("FULL");
                    tx.update(
                            h,
                            "active",
                            m.draft.leaving
                                    ? FieldValue.arrayRemove(m.id)
                                    : FieldValue.arrayUnion(m.id));
                    tx.update(
                            ref,
                            "state",
                            m.draft.leaving ? "LEFT" : "APPROVED",
                            "current",
                            snap.get("draft"),
                            "updatedAt",
                            FieldValue.serverTimestamp());
                    return null;
                });
    }
}
