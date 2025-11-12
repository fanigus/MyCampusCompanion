package com.example.mycampuscompanion.ui.directory;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mycampuscompanion.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textview.MaterialTextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DirectoryFragment extends Fragment {

    private RecyclerView recycler;
    private EditText search;
    private ContactAdapter adapter;
    private final List<Contact> master = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_directory, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        recycler = view.findViewById(R.id.recycler_contacts);
        search = view.findViewById(R.id.search);
        RecyclerView rv = view.findViewById(R.id.recycler_contacts);
        rv.setClipToPadding(false);

        ViewCompat.setOnApplyWindowInsetsListener(rv, (v, insets) -> {
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            int bottomPadding = dp(imeVisible ? 16 : 88); // 16dp avec clavier, 88dp sinon
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bottomPadding);
            return insets;
        });



        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ContactAdapter();
        recycler.setAdapter(adapter);

        loadContactsFromAssets();
        adapter.submitList(new ArrayList<>(master));

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                filter(s != null ? s.toString() : "");
            }
        });
    }

    private void loadContactsFromAssets() {
        master.clear();
        try {
            InputStream is = requireContext().getAssets().open("contacts.json");
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                master.add(new Contact(
                        o.optString("name"),
                        o.optString("role"),
                        o.optString("phone"),
                        o.optString("email")
                ));
            }
        } catch (Exception e) {
            Toast.makeText(getContext(), "Erreur chargement annuaire: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void filter(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            adapter.submitList(new ArrayList<>(master));
            return;
        }
        List<Contact> out = new ArrayList<>();
        for (Contact c : master) {
            if ((c.name != null && c.name.toLowerCase(Locale.ROOT).contains(q)) ||
                    (c.role != null && c.role.toLowerCase(Locale.ROOT).contains(q)) ||
                    (c.phone != null && c.phone.toLowerCase(Locale.ROOT).contains(q)) ||
                    (c.email != null && c.email.toLowerCase(Locale.ROOT).contains(q))) {
                out.add(c);
            }
        }
        adapter.submitList(out);
    }

    static class ContactAdapter extends ListAdapter<Contact, ContactVH> {
        ContactAdapter() { super(DIFF); }
        static final DiffUtil.ItemCallback<Contact> DIFF = new DiffUtil.ItemCallback<Contact>() {
            @Override public boolean areItemsTheSame(@NonNull Contact a, @NonNull Contact b) {
                return a.phone != null && a.phone.equals(b.phone);
            }
            @Override public boolean areContentsTheSame(@NonNull Contact a, @NonNull Contact b) {
                return (safe(a.name).equals(safe(b.name)) &&
                        safe(a.role).equals(safe(b.role)) &&
                        safe(a.email).equals(safe(b.email)));
            }
            private String safe(String s) { return s == null ? "" : s; }
        };
        @NonNull @Override public ContactVH onCreateViewHolder(@NonNull ViewGroup p, int v) {
            View item = LayoutInflater.from(p.getContext()).inflate(R.layout.item_contact, p, false);
            return new ContactVH(item);
        }
        @Override public void onBindViewHolder(@NonNull ContactVH h, int pos) { h.bind(getItem(pos)); }
    }

    static class ContactVH extends RecyclerView.ViewHolder {
        MaterialTextView name, role, phone;
        MaterialButton callBtn, smsBtn;
        MaterialCardView card;
        public ContactVH(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.contact_name);
            role = v.findViewById(R.id.contact_role);
            phone = v.findViewById(R.id.contact_phone);
            callBtn = v.findViewById(R.id.btn_call);
            smsBtn = v.findViewById(R.id.btn_sms);
            card = (MaterialCardView) v;
        }
        void bind(Contact c) {
            name.setText(c.name != null ? c.name : "");
            role.setText(c.role != null ? c.role : "");
            phone.setText(c.phone != null ? c.phone : "");

            callBtn.setOnClickListener(v -> {
                String tel = normalizePhone(c.phone);
                if (tel == null) return;
                if (ContextCompat.checkSelfPermission(v.getContext(), Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                    Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + tel));
                    v.getContext().startActivity(i);
                } else {
                    Intent i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + tel));
                    v.getContext().startActivity(i);
                }
            });

            smsBtn.setOnClickListener(v -> {
                String tel = normalizePhone(c.phone);
                if (tel == null) return;
                Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + tel));
                v.getContext().startActivity(i);
            });
        }

        private String normalizePhone(String p) {
            if (p == null) return null;
            String tel = p.replaceAll("[^0-9+]", "");
            if (tel.isEmpty()) return null;
            return tel;
        }

    }
    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
