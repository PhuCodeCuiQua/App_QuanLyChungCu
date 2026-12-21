package com.example.quanlychungcu.feature.members.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.members.model.Member;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

public final class MemberActivity extends AppCompatActivity {
    private MemberViewModel model;
    private boolean admin;
    private LinearLayout list;
    private final ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(zone);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        admin = Role.ADMIN.equals(session.getRole());
        if (!session.hasSession()
                || !session.isSignedIn()
                || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))) {
            finish();
            return;
        }
        initModel(app);
        initViews();
        if (!admin && (session.getApartmentId() == null || session.getApartmentId().isEmpty())) {
            addLabel(list, getString(R.string.members_noapt), false);
            findViewById(R.id.membersReload).setVisibility(View.GONE);
            return;
        }
        if (state == null || (!model.ready && !model.busy.getValue()))
            model.load(admin ? null : session.getApartmentId(), admin);
        model.busy.observe(this, this::render);
    }

    private void initViews() {
        setContentView(R.layout.activity_members);
        InsetsHelper.applySystemBarsPadding(this, findViewById(R.id.membersRoot));
        list = findViewById(R.id.membersList);
        findViewById(R.id.membersBack).setOnClickListener(v -> finish());
        findViewById(R.id.membersReload).setOnClickListener(v -> model.load(model.apt, admin));
    }

    private void initModel(AppContainer app) {
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new MemberViewModel(app.getMemberRepository()));
                                    }
                                })
                        .get(MemberViewModel.class);
    }

    private void addLabel(LinearLayout parent, String text, boolean bold) {
        int layout = bold ? R.layout.item_section_title : R.layout.item_section_detail;
        TextView view = (TextView) getLayoutInflater().inflate(layout, parent, false);
        view.setText(text);
        parent.addView(view);
    }

    private void addAction(LinearLayout parent, int text, Runnable click) {
        Button b = (Button) getLayoutInflater().inflate(R.layout.member_action, parent, false);
        b.setText(text);
        b.setOnClickListener(v -> click.run());
        parent.addView(b);
    }

    private void render(boolean loading) {
        list.removeAllViews();
        findViewById(R.id.membersReload).setEnabled(!loading);
        if (loading) {
            addLabel(list, getString(R.string.members_loading), false);
            return;
        }
        if (model.error != null) {
            addLabel(
                    list,
                    getString(
                            "FULL".equals(model.error)
                                    ? R.string.members_full
                                    : !admin && !model.ready
                                            ? R.string.members_denied
                                            : R.string.members_error),
                    true);
        }
        if (admin) addAction(list, R.string.members_select, () -> model.load(null, true));
        if (model.apt == null) {
            if (model.apartments.isEmpty())
                addLabel(list, getString(R.string.members_noapt), false);
            for (String apt : model.apartments) {
                Button b =
                        (Button) getLayoutInflater().inflate(R.layout.member_action, list, false);
                b.setText(getString(R.string.members_apt, apt));
                b.setOnClickListener(v -> model.load(apt, true));
                list.addView(b);
            }
            return;
        }
        if (!model.ready) return;
        addLabel(list, getString(R.string.members_apt, model.apt), true);
        if (admin) {
            String name = model.people.get(model.head);
            addLabel(
                    list,
                    getString(
                            R.string.members_owner,
                            name == null ? getString(R.string.members_none) : name),
                    false);
            addAction(list, R.string.members_assign, this::assign);
        } else addAction(list, R.string.members_add, () -> showMemberForm(null));
        addLabel(list, getString(R.string.members_review), true);
        if (model.members.isEmpty()) addLabel(list, getString(R.string.members_empty), false);
        for (Member m : model.members) if (!"LEFT".equals(m.state)) addMemberCard(m);
        boolean history = false;
        for (Member m : model.members)
            if ("LEFT".equals(m.state)) {
                if (!history) addLabel(list, getString(R.string.members_history), true);
                history = true;
                addMemberCard(m);
            }
    }

    private void assign() {
        if (model.people.isEmpty()) {
            Toast.makeText(this, R.string.members_nocandidate, Toast.LENGTH_LONG).show();
            return;
        }
        String[] ids = model.people.keySet().toArray(new String[0]);
        String[] names = model.people.values().toArray(new String[0]);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.members_assign)
                .setItems(
                        names,
                        (d, i) ->
                                new MaterialAlertDialogBuilder(this)
                                        .setMessage(
                                                getString(
                                                        R.string.members_confirm,
                                                        names[i],
                                                        model.apt))
                                        .setNegativeButton(R.string.members_dismiss, null)
                                        .setPositiveButton(
                                                R.string.members_ok,
                                                (a, b) ->
                                                        model.save(
                                                                model.repo.assign(
                                                                        model.apt, ids[i]),
                                                                true))
                                        .show())
                .show();
    }

    private String date(Date d) {
        return d == null ? getString(R.string.members_open) : fmt.format(d.toInstant());
    }

    private String summary(Member.Details p) {
        return getString(
                        R.string.members_detail,
                        p.name,
                        getString(
                                "FAMILY".equals(p.relation)
                                        ? R.string.members_family
                                        : R.string.members_tenant),
                        date(p.birth),
                        date(p.start),
                        date(p.end))
                + (p.phone.isEmpty() ? "" : "\n" + p.phone);
    }

    private void addMemberCard(Member m) {
        LinearLayout box =
                (LinearLayout) getLayoutInflater().inflate(R.layout.item_member, list, false);
        list.addView(box);
        boolean pending = "PENDING".equals(m.state), left = "LEFT".equals(m.state);
        String state =
                getString(
                        pending
                                ? R.string.members_pending
                                : left
                                        ? R.string.members_left
                                        : "APPROVED".equals(m.state)
                                                ? R.string.members_approved
                                                : R.string.members_rejected);
        addLabel(
                box,
                m.draft.leaving && !left ? getString(R.string.members_out, state) : state,
                true);
        addLabel(box, summary(m.draft), false);
        if (!m.reason.isEmpty()) addLabel(box, getString(R.string.members_why, m.reason), true);
        if (m.current != null && (pending || !m.reason.isEmpty())) {
            addLabel(box, getString(R.string.members_current), true);
            addLabel(box, summary(m.current), false);
        }
        if (admin && pending) {
            addAction(
                    box,
                    R.string.members_approve,
                    () -> model.save(model.repo.decide(model.apt, m, ""), true));
            addAction(box, R.string.members_reject, () -> showRejectionDialog(m));
        } else if (!admin && !left) {
            addAction(box, R.string.members_edit, () -> showMemberForm(m));
            if (m.current != null && !(pending && m.draft.leaving))
                addAction(
                        box,
                        R.string.members_leave,
                        () -> pick(today(), false, end -> leave(m, end)));
        }
    }

    private void leave(Member m, Date end) {
        Member.Details p = m.current;
        if (end.before(p.start)) {
            Toast.makeText(this, R.string.members_invalid, Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.members_leave)
                .setMessage(p.name + " · " + date(end))
                .setNegativeButton(R.string.members_dismiss, null)
                .setPositiveButton(
                        R.string.members_submit,
                        (a, b) -> {
                            Member.Details d = new Member.Details();
                            d.name = p.name;
                            d.phone = p.phone;
                            d.relation = p.relation;
                            d.birth = p.birth;
                            d.start = p.start;
                            d.end = end;
                            d.leaving = true;
                            model.save(model.repo.submit(model.apt, m, d), false);
                        })
                .show();
    }

    private void showRejectionDialog(Member m) {
        EditText input =
                (EditText) getLayoutInflater().inflate(R.layout.dialog_member_rejection, null);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.members_reason)
                        .setView(input)
                        .setNegativeButton(R.string.members_dismiss, null)
                        .setPositiveButton(R.string.members_reject, null)
                        .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                        v -> {
                            String reason = input.getText().toString().trim();
                            if (reason.isEmpty()) {
                                input.setError(getString(R.string.members_required));
                                return;
                            }
                            dialog.dismiss();
                            model.save(model.repo.decide(model.apt, m, reason), true);
                        });
    }

    private Date today() {
        return Date.from(LocalDate.now(zone).atStartOfDay(zone).toInstant());
    }

    private void pick(Date value, boolean future, Consumer<Date> save) {
        LocalDate day = value.toInstant().atZone(zone).toLocalDate();
        DatePickerDialog picker =
                new DatePickerDialog(
                        this,
                        (v, y, m, d) ->
                                save.accept(
                                        Date.from(
                                                LocalDate.of(y, m + 1, d)
                                                        .atStartOfDay(zone)
                                                        .toInstant())),
                        day.getYear(),
                        day.getMonthValue() - 1,
                        day.getDayOfMonth());
        if (!future) picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private void dateField(Button b, int title, Date value, Consumer<Date> save) {
        b.setText(getString(title) + (value == null ? "" : " · " + date(value)));
        b.setOnClickListener(
                v ->
                        pick(
                                value == null ? today() : value,
                                title == R.string.members_end,
                                d -> {
                                    save.accept(d);
                                    dateField(b, title, d, save);
                                }));
    }

    private void showMemberForm(Member old) {
        View panel = getLayoutInflater().inflate(R.layout.dialog_member, null);
        EditText name = panel.findViewById(R.id.memberName),
                phone = panel.findViewById(R.id.memberPhone);
        RadioGroup group = panel.findViewById(R.id.memberRelation);
        Member.Details d = new Member.Details();
        d.start = today();
        group.check(R.id.memberFamily);
        if (old != null) {
            Member.Details p = old.draft.leaving ? old.current : old.draft;
            name.setText(p.name);
            phone.setText(p.phone);
            if ("TENANT".equals(p.relation)) group.check(R.id.memberTenant);
            d.start = p.start;
            d.end = p.end;
            d.birth = p.birth;
        }
        setupResidenceDates(panel, d);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(old == null ? R.string.members_add : R.string.members_edit)
                        .setView(panel)
                        .setNegativeButton(R.string.members_dismiss, null)
                        .setPositiveButton(R.string.members_submit, null)
                        .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> submitMember(dialog, old, d));
    }

    private void submitMember(AlertDialog dialog, Member old, Member.Details d) {
        EditText name = dialog.findViewById(R.id.memberName);
        EditText phone = dialog.findViewById(R.id.memberPhone);
        RadioGroup group = dialog.findViewById(R.id.memberRelation);
        d.name = name.getText().toString().trim();
        d.phone = phone.getText().toString().trim().replace(" ", "").replaceFirst("^\\+84", "0");
        d.relation = group.getCheckedRadioButtonId() == R.id.memberTenant ? "TENANT" : "FAMILY";
        if (d.name.isEmpty()
                || !d.phone.matches("0[1-9][0-9]{8,9}|")
                || d.birth == null
                || d.birth.after(d.start)
                || d.start.after(today())
                || d.end != null && d.end.before(d.start)) {
            Toast.makeText(this, R.string.members_invalid, Toast.LENGTH_LONG).show();
            return;
        }
        dialog.dismiss();
        model.save(model.repo.submit(model.apt, old, d), false);
    }

    private void setupResidenceDates(View panel, Member.Details d) {
        dateField(
                panel.findViewById(R.id.memberBirth),
                R.string.members_birth,
                d.birth,
                v -> d.birth = v);
        dateField(
                panel.findViewById(R.id.memberStart),
                R.string.members_start,
                d.start,
                v -> d.start = v);
        Button end = panel.findViewById(R.id.memberEnd);
        dateField(end, R.string.members_end, d.end, v -> d.end = v);
        panel.findViewById(R.id.memberClear)
                .setOnClickListener(
                        v -> {
                            d.end = null;
                            dateField(end, R.string.members_end, null, x -> d.end = x);
                        });
    }
}
