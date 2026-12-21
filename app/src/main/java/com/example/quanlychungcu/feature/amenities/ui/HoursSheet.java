package com.example.quanlychungcu.feature.amenities.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlychungcu.R;
import com.example.quanlychungcu.app.AppContainer;
import com.example.quanlychungcu.app.ChungCuApp;
import com.example.quanlychungcu.core.model.Role;
import com.example.quanlychungcu.feature.amenities.data.AmenityRepository;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.firestore.ListenerRegistration;

public final class HoursSheet extends BottomSheetDialogFragment {
    private ListenerRegistration listener;

    public static HoursSheet create(boolean pool) {
        HoursSheet sheet = new HoursSheet();
        Bundle args = new Bundle();
        args.putBoolean("pool", pool);
        sheet.setArguments(args);
        return sheet;
    }

    static boolean valid(String open, String close) {
        String time = "([01][0-9]|2[0-3]):[0-5][0-9]";
        return open.matches(time) && close.matches(time) && open.compareTo(close) < 0;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        View root = inflater.inflate(R.layout.sheet_home_walk_in, parent, false);
        new HoursUi(root, state);
        return root;
    }

    private final class HoursUi {
        private final View root, panel;
        private final TextView status, action, open, close;
        private final EditText start, end;
        private final AmenityRepository repository;
        private final boolean admin, pool;

        HoursUi(View root, Bundle state) {
            this.root = root;
            AppContainer app = ChungCuApp.from(requireContext());
            repository = new AmenityRepository(app.getFirestore());
            admin = Role.ADMIN.equals(app.getSessionManager().getRole());
            pool = requireArguments().getBoolean("pool");
            ((TextView) root.findViewById(R.id.tvHomeWalkInTitle))
                    .setText(pool ? R.string.amenity_pool : R.string.amenity_gym);
            status = root.findViewById(R.id.hoursStatus);
            action = root.findViewById(R.id.btnHomeWalkInClose);
            panel = root.findViewById(R.id.hoursPanel);
            open = root.findViewById(R.id.tvWalkInOpen);
            close = root.findViewById(R.id.tvWalkInClose);
            start = root.findViewById(R.id.editHoursOpen);
            end = root.findViewById(R.id.editHoursClose);
            if (admin) setupEditor();
            else action.setOnClickListener(v -> dismiss());
            observeHours(state);
        }

        private void setupEditor() {
            ((TextView) root.findViewById(R.id.hoursNote)).setText(R.string.hours_help);
            open.setVisibility(View.GONE);
            close.setVisibility(View.GONE);
            start.setVisibility(View.VISIBLE);
            end.setVisibility(View.VISIBLE);
            action.setText(R.string.hours_save);
            action.setEnabled(false);
            action.setOnClickListener(v -> saveHours());
        }

        private void saveHours() {
            String from = start.getText().toString();
            String to = end.getText().toString();
            if (!valid(from, to)) {
                status.setVisibility(View.VISIBLE);
                status.setText(R.string.hours_invalid);
                return;
            }
            action.setEnabled(false);
            start.setEnabled(false);
            end.setEnabled(false);
            status.setVisibility(View.VISIBLE);
            status.setText(R.string.hours_saving);
            repository
                    .saveHours(pool, from, to)
                    .addOnCompleteListener(
                            task -> {
                                if (getView() != root) return;
                                if (task.isSuccessful()) {
                                    Toast.makeText(
                                                    root.getContext(),
                                                    R.string.hours_saved,
                                                    Toast.LENGTH_SHORT)
                                            .show();
                                    dismissAllowingStateLoss();
                                } else {
                                    status.setText(R.string.hours_retry);
                                    action.setEnabled(true);
                                    start.setEnabled(true);
                                    end.setEnabled(true);
                                }
                            });
        }

        private void observeHours(Bundle state) {
            listener =
                    repository.watchHours(
                            pool,
                            (doc, error) -> {
                                if (error != null || doc == null) {
                                    panel.setVisibility(View.GONE);
                                    status.setVisibility(View.VISIBLE);
                                    status.setText(R.string.hours_failed);
                                    if (admin) action.setEnabled(false);
                                    return;
                                }
                                if (doc.getMetadata().isFromCache()) {
                                    status.setVisibility(View.VISIBLE);
                                    status.setText(R.string.hours_loading);
                                    return;
                                }
                                String from =
                                        doc.exists()
                                                ? doc.getString("open")
                                                : getString(
                                                        pool
                                                                ? R.string.walk_in_pool_open
                                                                : R.string.walk_in_gym_open);
                                String to =
                                        doc.exists()
                                                ? doc.getString("close")
                                                : getString(
                                                        pool
                                                                ? R.string.walk_in_pool_close
                                                                : R.string.walk_in_gym_close);
                                showHours(from, to, state);
                            });
        }

        private void showHours(String from, String to, Bundle state) {
            status.setVisibility(View.GONE);
            panel.setVisibility(View.VISIBLE);
            if (admin) {
                if (state == null) {
                    start.setText(from);
                    end.setText(to);
                }
                action.setEnabled(true);
                listener.remove();
            } else {
                open.setText(from);
                close.setText(to);
            }
        }
    }

    @Override
    public void onDestroyView() {
        listener.remove();
        super.onDestroyView();
    }
}
