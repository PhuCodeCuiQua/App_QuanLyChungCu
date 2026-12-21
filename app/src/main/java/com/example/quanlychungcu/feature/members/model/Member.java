package com.example.quanlychungcu.feature.members.model;

import com.google.firebase.firestore.DocumentId;
import java.util.Date;

public class Member {
    @DocumentId public String id;
    public String state, reason;
    public Date updatedAt;
    public Details current, draft;

    public static class Details {
        public String name, phone, relation;
        public Date birth, start, end;
        public boolean leaving;
    }
}
