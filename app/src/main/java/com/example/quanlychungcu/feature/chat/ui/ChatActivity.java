package com.example.quanlychungcu.feature.chat.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.app.SessionManager;
import com.example.quanlychungcu.core.common.DataCallback;
import com.example.quanlychungcu.core.common.UiState;
import com.example.quanlychungcu.core.image.ImageCompressor;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.core.model.UserStatus;
import com.example.quanlychungcu.core.ui.InsetsHelper;
import com.example.quanlychungcu.feature.chat.model.Chat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public final class ChatActivity extends AppCompatActivity {
    private ChatViewModel model;
    private LinearLayout rows;
    private EditText input;
    private ScrollView scroll;
    private TextView status;
    private String requestedRoom;
    private boolean paging;
    private static final ImageCompressor COMPRESSOR = new ImageCompressor();
    private final SimpleDateFormat date =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", new Locale("vi", "VN"));
    private final ActivityResultLauncher<String> permission =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(), granted -> updatePermission());
    private final ActivityResultLauncher<String> picker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::prepare);

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        AppContainer app = ChungCuApp.from(this);
        SessionManager session = app.getSessionManager();
        boolean admin = Role.ADMIN.equals(session.getRole());
        String account = getIntent().getStringExtra("account");
        if (!session.hasSession() && account != null) {
            startActivity(
                    new Intent(
                            this, com.example.quanlychungcu.feature.auth.ui.SplashActivity.class));
            finish();
            return;
        }
        if (!session.hasSession()
                || !session.isSignedIn()
                || !UserStatus.ACTIVE.equals(session.getStatus())
                || (!admin && !Role.RESIDENT.equals(session.getRole()))
                || (account != null && !account.equals(session.getUid()))) {
            finish();
            return;
        }
        initModel(app, session, admin);
        selectInitialRoom(session, admin, saved);
        initViews();
        observe();
    }

    private void selectInitialRoom(SessionManager session, boolean admin, Bundle saved) {
        if (!admin) {
            model.room = new Chat();
            model.room.id = session.getUid();
            model.room.name = session.getDisplayName();
            model.room.apartment = session.getApartmentId();
        } else if (saved == null) requestedRoom = getIntent().getStringExtra("room");
    }

    private void initModel(AppContainer app, SessionManager session, boolean admin) {
        model =
                new ViewModelProvider(
                                this,
                                new ViewModelProvider.Factory() {
                                    @Override
                                    public <T extends ViewModel> T create(Class<T> type) {
                                        return type.cast(
                                                new ChatViewModel(
                                                        app.getChatRepository(),
                                                        session.getUid(),
                                                        admin));
                                    }
                                })
                        .get(ChatViewModel.class);
    }

    private void initViews() {
        setContentView(R.layout.activity_chat);
        View root = findViewById(R.id.chatRoot);
        InsetsHelper.applySystemBarsPadding(this, root);
        rows = findViewById(R.id.chatRows);
        scroll = findViewById(R.id.chatScroll);
        status = findViewById(R.id.chatStatus);
        input = findViewById(R.id.chatText);
        View composer = findViewById(R.id.chatComposer);
        ViewCompat.setOnApplyWindowInsetsListener(
                composer,
                (view, insets) -> {
                    int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
                    int bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                    int gap = view.getPaddingLeft();
                    view.setPadding(gap, gap, gap, gap + Math.max(0, keyboard - bars));
                    return insets;
                });
        findViewById(R.id.chatBack).setOnClickListener(v -> finish());
        findViewById(R.id.chatEnable)
                .setOnClickListener(v -> permission.launch(Manifest.permission.POST_NOTIFICATIONS));
        findViewById(R.id.chatPhoto).setOnClickListener(v -> picker.launch("image/*"));
        findViewById(R.id.chatRemove).setOnClickListener(v -> setPhoto(null));
        findViewById(R.id.chatSend)
                .setOnClickListener(v -> model.send(input.getText().toString().trim()));
        findViewById(R.id.chatMore)
                .setOnClickListener(
                        v -> {
                            paging = true;
                            model.limit += 30;
                            model.listen();
                        });
        status.setOnClickListener(v -> model.listen());
        setPhoto(model.image);
        header();
    }

    private void header() {
        boolean inbox = model.room == null;
        findViewById(R.id.chatComposer).setVisibility(inbox ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.chatTitle))
                .setText(
                        inbox
                                ? getString(R.string.chat_inbox)
                                : model.admin
                                        ? title(model.room)
                                        : getString(R.string.chat_management));
    }

    private String title(Chat room) {
        return getString(
                R.string.chat_room,
                room.name == null ? getString(R.string.chat_resident) : room.name,
                room.apartment == null ? "—" : room.apartment);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (model == null) return;
        updatePermission();
        if (model.room != null) ChatAlerts.viewing(model.room.id);
        model.listen();
    }

    @Override
    protected void onStop() {
        if (model != null && model.room != null) ChatAlerts.leave(model.room.id);
        if (model != null) model.stop();
        super.onStop();
    }

    private void updatePermission() {
        boolean needed =
                Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                                != PackageManager.PERMISSION_GRANTED;
        findViewById(R.id.chatEnable).setVisibility(needed ? View.VISIBLE : View.GONE);
    }

    private void observe() {
        model.rooms.observe(
                this,
                state -> {
                    if (model.room != null || !ready(state)) return;
                    rows.removeAllViews();
                    if (state.getData().isEmpty()) show(R.string.chat_empty);
                    for (Chat room : state.getData()) {
                        if (room.id.equals(requestedRoom)) {
                            requestedRoom = null;
                            model.room = room;
                            ChatAlerts.viewing(room.id);
                            header();
                            model.listen();
                            return;
                        }
                        boolean unread = ChatAlerts.unread(this, model.uid, true, room);
                        View row =
                                bubble(
                                        title(room),
                                        (unread ? getString(R.string.chat_new) + " · " : "")
                                                + date.format(room.updatedAt),
                                        false);
                        row.getLayoutParams().width = LinearLayout.LayoutParams.MATCH_PARENT;
                        row.setOnClickListener(
                                v ->
                                        startActivity(
                                                new Intent(this, ChatActivity.class)
                                                        .putExtra("room", room.id)
                                                        .putExtra("account", model.uid)));
                    }
                });
        model.messages.observe(
                this,
                state -> {
                    if (ready(state)) render(state.getData());
                });
        model.sending.observe(
                this,
                state -> {
                    if (state == null) return;
                    boolean loading = state.getStatus() == UiState.Status.LOADING;
                    busy(loading);
                    if (loading) show(R.string.chat_sending);
                    else {
                        show(0);
                        if (state.getStatus() == UiState.Status.SUCCESS) {
                            input.setText("");
                            setPhoto(null);
                        } else toast(R.string.chat_failed);
                        model.sending.setValue(null);
                    }
                });
    }

    private boolean ready(UiState<?> state) {
        if (state.getStatus() == UiState.Status.ERROR) {
            rows.removeAllViews();
            show(R.string.chat_error);
            return false;
        }
        if (state.getStatus() == UiState.Status.LOADING) {
            show(R.string.chat_wait);
            return false;
        }
        show(0);
        return true;
    }

    private void render(List<Chat.Message> messages) {
        int oldHeight = rows.getHeight();
        int offset = scroll.getScrollY();
        rows.removeAllViews();
        findViewById(R.id.chatMore)
                .setVisibility(messages.size() == model.limit ? View.VISIBLE : View.GONE);
        if (messages.isEmpty()) {
            show(R.string.chat_start);
            return;
        }
        for (Chat.Message item : messages) {
            boolean mine =
                    model.admin
                            ? !item.sender.equals(model.room.id)
                            : item.sender.equals(model.uid);
            int author =
                    mine
                            ? R.string.chat_me
                            : model.admin ? R.string.chat_resident : R.string.chat_management;
            View row =
                    bubble(
                            getString(
                                    R.string.chat_stamp,
                                    getString(author),
                                    date.format(item.sentAt)),
                            item.text,
                            mine);
            if (item.photo) {
                TextView open = row.findViewById(R.id.chatView);
                open.setVisibility(View.VISIBLE);
                open.setOnClickListener(v -> openPhoto(item.id));
            }
        }
        ChatAlerts.seen(this, model.uid, model.room.id, messages.get(messages.size() - 1).id);
        boolean keep = paging;
        paging = false;
        scroll.post(
                () ->
                        scroll.scrollTo(
                                0,
                                keep ? offset + rows.getHeight() - oldHeight : rows.getHeight()));
    }

    private View bubble(String label, String text, boolean mine) {
        int layout = mine ? R.layout.item_chat_sent : R.layout.item_chat;
        View row = getLayoutInflater().inflate(layout, rows, false);
        TextView sender = row.findViewById(R.id.chatLabel);
        TextView body = row.findViewById(R.id.chatBody);
        sender.setText(label);
        body.setText(text);
        if (text.isEmpty()) body.setVisibility(View.GONE);
        if (!mine && model.room != null) {
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) row.getLayoutParams();
            params.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.chat_bubble_gap));
        }
        rows.addView(row);
        return row;
    }

    private void busy(boolean value) {
        input.setEnabled(!value);
        findViewById(R.id.chatPhoto).setEnabled(!value);
        findViewById(R.id.chatSend).setEnabled(!value);
        findViewById(R.id.chatRemove).setEnabled(!value);
    }

    private void prepare(Uri uri) {
        if (uri == null) return;
        busy(true);
        show(R.string.chat_preparing);
        COMPRESSOR.compress(
                getApplicationContext(),
                uri,
                new DataCallback<File>() {
                    public void onSuccess(File file) {
                        new Thread(
                                        () -> {
                                            byte[] data = null;
                                            try {
                                                if (file.length() <= 900 * 1024)
                                                    data = Files.readAllBytes(file.toPath());
                                            } catch (IOException ignored) {
                                                // A missing cache file is handled like an
                                                // unreadable image below.
                                            } finally {
                                                file.delete();
                                            }
                                            byte[] bytes = data;
                                            runOnUiThread(
                                                    () -> {
                                                        if (isDestroyed() || isFinishing()) return;
                                                        if (bytes == null)
                                                            toast(R.string.chat_photo_error);
                                                        else setPhoto(bytes);
                                                        busy(false);
                                                        show(0);
                                                    });
                                        })
                                .start();
                    }

                    public void onError(String message) {
                        busy(false);
                        show(0);
                        toast(R.string.chat_photo_error);
                    }
                });
    }

    private void setPhoto(byte[] bytes) {
        model.image = bytes;
        findViewById(R.id.chatAttachment).setVisibility(bytes == null ? View.GONE : View.VISIBLE);
        ImageView preview = findViewById(R.id.chatPreview);
        preview.setImageBitmap(bytes == null ? null : decode(bytes));
    }

    private Bitmap decode(byte[] bytes) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        if (options.outWidth <= 0
                || options.outHeight <= 0
                || Math.max(options.outWidth, options.outHeight) > 1280) return null;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
    }

    private void openPhoto(String id) {
        model.repo.photo(
                model.room.id,
                id,
                new DataCallback<byte[]>() {
                    public void onSuccess(byte[] data) {
                        if (isFinishing() || isDestroyed()) return;
                        Bitmap bitmap = decode(data);
                        if (bitmap == null) {
                            toast(R.string.chat_photo_error);
                            return;
                        }
                        ImageView image =
                                (ImageView)
                                        getLayoutInflater()
                                                .inflate(R.layout.dialog_image_preview, null);
                        image.setImageBitmap(bitmap);
                        new MaterialAlertDialogBuilder(ChatActivity.this)
                                .setView(image)
                                .setPositiveButton(R.string.chat_close, null)
                                .show();
                    }

                    public void onError(String message) {
                        toast(R.string.chat_photo_error);
                    }
                });
    }

    private void show(int text) {
        status.setVisibility(text == 0 ? View.GONE : View.VISIBLE);
        if (text != 0) status.setText(text);
    }

    private void toast(int id) {
        Toast.makeText(this, id, Toast.LENGTH_LONG).show();
    }
}
