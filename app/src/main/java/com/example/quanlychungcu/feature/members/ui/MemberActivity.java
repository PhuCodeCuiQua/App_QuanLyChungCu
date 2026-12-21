package com.example.quanlychungcu.feature.members.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import android.app.DatePickerDialog;
import android.widget.RadioGroup;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;
import com.example.quanlychungcu.feature.members.model.Member;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class MemberActivity extends AppCompatActivity {
    private MemberViewModel model;
    private boolean admin;
    private LinearLayout list;
    private final ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(zone);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        admin = Role.ADMIN.equals(session.getRole());
        if (!session.hasSession() || !session.isSignedIn() || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))) {
            finish();
            return;
        }
        model = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @Override public <T extends ViewModel> T create(Class<T> type) {
                return type.cast(new MemberViewModel(app.getMemberRepository()));
            }
        }).get(MemberViewModel.class);
        setContentView(R.layout.activity_members);
        InsetsHelper.applySystemBarsPadding(this,findViewById(R.id.membersRoot));
        list = findViewById(R.id.membersList);
        findViewById(R.id.membersBack).setOnClickListener(v -> finish());
        findViewById(R.id.membersReload).setOnClickListener(v -> model.load(model.apt,admin));
        if (!admin && (session.getApartmentId() == null || session.getApartmentId().isEmpty())) {
            label(list,getString(R.string.members_noapt),false);
            findViewById(R.id.membersReload).setVisibility(View.GONE);
            return;
        }
        if (state == null || (!model.ready && !model.busy.getValue()))
            model.load(admin ? null : session.getApartmentId(),admin);
        model.busy.observe(this,this::render);
    }

    private void label(LinearLayout parent, String text, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(bold ? 18 : 16);
        if (bold) view.setTypeface(null,android.graphics.Typeface.BOLD);
        if (parent == list) view.setTextColor(getColor(R.color.portal_ink));
        view.setPadding(0,18,0,12);
        parent.addView(view);
    }

    private void action(LinearLayout parent, int text, Runnable click) {
        Button b = (Button) getLayoutInflater().inflate(R.layout.member_action,parent,false);
        b.setText(text);
        b.setOnClickListener(v -> click.run());
        parent.addView(b);
    }

    private void render(boolean loading) {
        list.removeAllViews();
        findViewById(R.id.membersReload).setEnabled(!loading);
        if (loading) {
            label(list,getString(R.string.members_loading),false);
            return;
        }
        if (model.error != null) {
            label(list,getString("FULL".equals(model.error) ? R.string.members_full
                    : !admin && !model.ready ? R.string.members_denied : R.string.members_error),true);
        }
        if (admin) action(list,R.string.members_select,() -> model.load(null,true));
        if (model.apt == null) {
            if (model.apartments.isEmpty()) label(list,getString(R.string.members_noapt),false);
            for (String apt : model.apartments) {
                Button b = (Button) getLayoutInflater().inflate(R.layout.member_action,list,false);
                b.setText(getString(R.string.members_apt,apt));
                b.setOnClickListener(v -> model.load(apt,true));
                list.addView(b);
            }
            return;
        }
        if (!model.ready) return;
        label(list,getString(R.string.members_apt,model.apt),true);
        if (admin) {
            String name = model.people.get(model.head);
            label(list,getString(R.string.members_owner,name == null ? getString(R.string.members_none) : name),false);
            action(list,R.string.members_assign,this::assign);
        } else action(list,R.string.members_add,() -> form(null));
        label(list,getString(R.string.members_review),true);
        if (model.members.isEmpty()) label(list,getString(R.string.members_empty),false);
        for (Member m : model.members) if (!"LEFT".equals(m.state)) card(m);
        boolean history = false;
        for (Member m : model.members) if ("LEFT".equals(m.state)) {
            if (!history) label(list,getString(R.string.members_history),true);
            history = true;
            card(m);
        }
    }

    private void assign() {
        if (model.people.isEmpty()) {
            Toast.makeText(this,R.string.members_nocandidate,Toast.LENGTH_LONG).show();
            return;
        }
        String[] ids = model.people.keySet().toArray(new String[0]);
        String[] names = model.people.values().toArray(new String[0]);
        new MaterialAlertDialogBuilder(this).setTitle(R.string.members_assign).setItems(names,(d,i) ->
            new MaterialAlertDialogBuilder(this).setMessage(getString(R.string.members_confirm,names[i],model.apt))
                .setNegativeButton(R.string.members_dismiss,null)
                .setPositiveButton(R.string.members_ok,(a,b) -> model.save(model.repo.assign(model.apt,ids[i]),true))
                .show()).show();
    }

    private String date(Date d) { return d == null ? getString(R.string.members_open) : fmt.format(d.toInstant()); }

    private String summary(Member.Details p) {
        return getString(R.string.members_detail,p.name,getString("FAMILY".equals(p.relation)
                ? R.string.members_family : R.string.members_tenant),date(p.birth),date(p.start),date(p.end))
                + (p.phone.isEmpty() ? "" : "\n" + p.phone);
    }

    private void card(Member m) {
        LinearLayout box = (LinearLayout) getLayoutInflater().inflate(R.layout.item_member,list,false);
        list.addView(box);
        boolean pending = "PENDING".equals(m.state), left = "LEFT".equals(m.state);
        String state = getString(pending ? R.string.members_pending : left ? R.string.members_left
                : "APPROVED".equals(m.state) ? R.string.members_approved : R.string.members_rejected);
        label(box,m.draft.leaving && !left ? getString(R.string.members_out,state) : state,true);
        label(box,summary(m.draft),false);
        if (!m.reason.isEmpty()) label(box,getString(R.string.members_why,m.reason),true);
        if (m.current != null && (pending || !m.reason.isEmpty())) {
            label(box,getString(R.string.members_current),true);
            label(box,summary(m.current),false);
        }
        if (admin && pending) {
            action(box,R.string.members_approve,() -> model.save(model.repo.decide(model.apt,m,""),true));
            action(box,R.string.members_reject,() -> reject(m));
        } else if (!admin && !left) {
            action(box,R.string.members_edit,() -> form(m));
            if (m.current != null && !(pending && m.draft.leaving))
                action(box,R.string.members_leave,() -> pick(today(),false,end -> leave(m,end)));
        }
    }

    private void leave(Member m,Date end) {
        Member.Details p = m.current;
        if (end.before(p.start)) {
            Toast.makeText(this,R.string.members_invalid,Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.members_leave)
            .setMessage(p.name + " · " + date(end)).setNegativeButton(R.string.members_dismiss,null)
            .setPositiveButton(R.string.members_submit,(a,b) -> {
                Member.Details d = new Member.Details();
                d.name=p.name; d.phone=p.phone; d.relation=p.relation; d.birth=p.birth;
                d.start=p.start; d.end=end; d.leaving=true;
                model.save(model.repo.submit(model.apt,m,d),false);
            }).show();
    }

    private void reject(Member m) {
        EditText input = new EditText(this);
        input.setHint(R.string.members_reason);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(300)});
        AlertDialog dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.members_reason)
                .setView(input).setNegativeButton(R.string.members_dismiss,null)
                .setPositiveButton(R.string.members_reject,null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String reason = input.getText().toString().trim();
            if (reason.isEmpty()) { input.setError(getString(R.string.members_required)); return; }
            dialog.dismiss();
            model.save(model.repo.decide(model.apt,m,reason),true);
        });
    }

    private Date today() { return Date.from(LocalDate.now(zone).atStartOfDay(zone).toInstant()); }

    private void pick(Date value, boolean future, Consumer<Date> save) {
        LocalDate day = value.toInstant().atZone(zone).toLocalDate();
        DatePickerDialog picker = new DatePickerDialog(this,(v,y,m,d) ->
                save.accept(Date.from(LocalDate.of(y,m+1,d).atStartOfDay(zone).toInstant())),
                day.getYear(),day.getMonthValue()-1,day.getDayOfMonth());
        if (!future) picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private void dateField(Button b,int title,Date value,Consumer<Date> save) {
        b.setText(getString(title) + (value == null ? "" : " · " + date(value)));
        b.setOnClickListener(v -> pick(value == null ? today() : value,title == R.string.members_end,d -> {
            save.accept(d);
            dateField(b,title,d,save);
        }));
    }

    private void form(Member old) {
        View panel = getLayoutInflater().inflate(R.layout.dialog_member,null);
        EditText name = panel.findViewById(R.id.memberName), phone = panel.findViewById(R.id.memberPhone);
        RadioGroup group = panel.findViewById(R.id.memberRelation);
        Member.Details d = new Member.Details();
        d.start = today();
        group.check(R.id.memberFamily);
        if (old != null) {
            Member.Details p = old.draft.leaving ? old.current : old.draft;
            name.setText(p.name);
            phone.setText(p.phone);
            if ("TENANT".equals(p.relation)) group.check(R.id.memberTenant);
            d.start=p.start; d.end=p.end; d.birth=p.birth;
        }
        dateField(panel.findViewById(R.id.memberBirth),R.string.members_birth,d.birth,v -> d.birth=v);
        dateField(panel.findViewById(R.id.memberStart),R.string.members_start,d.start,v -> d.start=v);
        Button end = panel.findViewById(R.id.memberEnd);
        dateField(end,R.string.members_end,d.end,v -> d.end=v);
        panel.findViewById(R.id.memberClear).setOnClickListener(v -> {
            d.end=null;
            dateField(end,R.string.members_end,null,x -> d.end=x);
        });
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(old == null ? R.string.members_add : R.string.members_edit)
                .setView(panel).setNegativeButton(R.string.members_dismiss,null)
                .setPositiveButton(R.string.members_submit,null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            d.name = name.getText().toString().trim();
            d.phone = phone.getText().toString().trim().replace(" ","").replaceFirst("^\\+84","0");
            d.relation = group.getCheckedRadioButtonId() == R.id.memberTenant ? "TENANT" : "FAMILY";
            if (d.name.isEmpty() || !d.phone.matches("0[1-9][0-9]{8,9}|") || d.birth == null
                    || d.birth.after(d.start) || d.start.after(today()) || d.end != null && d.end.before(d.start)) {
                Toast.makeText(this,R.string.members_invalid,Toast.LENGTH_LONG).show();
                return;
            }
            dialog.dismiss();
            model.save(model.repo.submit(model.apt,old,d),false);
        });
    }
}
