package com.example.mycampuscompanion.ui.report;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.mycampuscompanion.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReportFragment extends Fragment {

    private static final int REQ_LOC = 3010;

    private FusedLocationProviderClient fused;
    private double lastLat = Double.NaN, lastLng = Double.NaN;

    private Uri currentPhotoUri = null;
    private Uri currentVideoUri = null;

    private android.widget.AutoCompleteTextView actCategory;

    private TextInputEditText etTitle, etDesc;
    private ImageView previewImage;
    private VideoView previewVideo;
    private Switch swAnonymous;

    private ActivityResultLauncher<String[]> permissionCamLauncher;
    private ActivityResultLauncher<String[]> permissionLocLauncher;

    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<Uri> takeVideoLauncher;
    private ActivityResultLauncher<String> pickImageLauncher;
    private ActivityResultLauncher<String> pickVideoLauncher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_report, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);

        v.findViewById(R.id.btn_history).setOnClickListener(x ->
                androidx.navigation.Navigation.findNavController(x)
                        .navigate(R.id.nav_report_history)
        );


        fused = LocationServices.getFusedLocationProviderClient(requireContext());

        actCategory = v.findViewById(R.id.act_category);
        etTitle = v.findViewById(R.id.et_title);
        etDesc = v.findViewById(R.id.et_desc);
        previewImage = v.findViewById(R.id.preview_image);
        previewVideo = v.findViewById(R.id.preview_video);
        swAnonymous = v.findViewById(R.id.sw_anonymous);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                requireContext(),
                R.array.report_categories,
                android.R.layout.simple_list_item_1   // mieux pour AutoComplete
        );
        actCategory.setAdapter(adapter);

        permissionCamLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            Boolean cam = result.getOrDefault(Manifest.permission.CAMERA, false);
            if (Boolean.TRUE.equals(cam)) {
                startCameraPhoto();
            } else {
                Toast.makeText(getContext(), "Permission caméra refusée.", Toast.LENGTH_SHORT).show();
            }
        });

        permissionLocLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
            Boolean coarse = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
            if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                grabLocation();
            } else {
                Toast.makeText(getContext(), "Permission localisation refusée.", Toast.LENGTH_SHORT).show();
            }
        });

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (Boolean.TRUE.equals(success)) {
                showImagePreview(currentPhotoUri);
            } else {
                currentPhotoUri = null;
            }
        });

        takeVideoLauncher = registerForActivityResult(new ActivityResultContracts.CaptureVideo(), success -> {
            if (Boolean.TRUE.equals(success)) {
                showVideoPreview(currentVideoUri);
            } else {
                currentVideoUri = null;
            }
        });

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) showImagePreview(uri);
        });

        pickVideoLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) showVideoPreview(uri);
        });

        v.findViewById(R.id.btn_locate).setOnClickListener(btn -> ensureLocationPermThenGrab());
        v.findViewById(R.id.btn_photo).setOnClickListener(btn -> ensureCameraThenPhoto());
        v.findViewById(R.id.btn_video).setOnClickListener(btn -> ensureCameraThenVideo());
        v.findViewById(R.id.btn_pick_image).setOnClickListener(btn -> pickImageLauncher.launch("image/*"));
        v.findViewById(R.id.btn_pick_video).setOnClickListener(btn -> pickVideoLauncher.launch("video/*"));
        v.findViewById(R.id.btn_send).setOnClickListener(btn -> sendReport());
    }

    private void clearForm() {
        if (actCategory != null) actCategory.setText("", false);
        if (etTitle != null) etTitle.setText("");
        if (etDesc != null) etDesc.setText("");

        currentPhotoUri = null;
        currentVideoUri = null;

        if (previewImage != null) {
            previewImage.setImageDrawable(null);
            previewImage.setVisibility(View.GONE);
        }
        if (previewVideo != null) {
            try { previewVideo.stopPlayback(); } catch (Exception ignore) {}
            previewVideo.setVisibility(View.GONE);
        }

        if (swAnonymous != null) swAnonymous.setChecked(false);

        // Optionnel : remettre le focus en haut
        // etCategory.requestFocus();
    }


    private void ensureLocationPermThenGrab() {
        boolean fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            grabLocation();
        } else {
            permissionLocLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }


    private void saveReportToDb(String category, String title, String desc,
                                @androidx.annotation.Nullable Double lat, @androidx.annotation.Nullable Double lng,
                                @androidx.annotation.Nullable String mediaUri, boolean isVideo, boolean anonymous) {
        java.util.concurrent.Executors.newSingleThreadExecutor().execute(() -> {
            com.example.mycampuscompanion.data.report.Report r =
                    new com.example.mycampuscompanion.data.report.Report(
                            category, title, desc, System.currentTimeMillis(),
                            lat, lng, mediaUri, isVideo, anonymous
                    );
            com.example.mycampuscompanion.data.local.AppDatabase
                    .get(requireContext()).reportDao().insert(r);
        });
    }

    private void grabLocation() {
        fused.getLastLocation().addOnSuccessListener(loc -> {
            if (loc != null) {
                lastLat = loc.getLatitude();
                lastLng = loc.getLongitude();
                Toast.makeText(getContext(), String.format(Locale.getDefault(), "Position: %.5f, %.5f", lastLat, lastLng), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "Position indisponible pour l'instant.", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> Toast.makeText(getContext(), "Erreur localisation: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void ensureCameraThenPhoto() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCameraPhoto();
        } else {
            permissionCamLauncher.launch(new String[]{ Manifest.permission.CAMERA });
        }
    }



    private void ensureCameraThenVideo() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCameraVideo();
        } else {
            permissionCamLauncher.launch(new String[]{ Manifest.permission.CAMERA });
        }
    }

    private Uri createImageUri(Context ctx) {
        String time = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "IMG_" + time + ".jpg";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MyCampusCompanion");
            return ctx.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
        } else {
            File dir = new File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "MyCampusCompanion");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, fileName);
            return FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
        }
    }

    private Uri createVideoUri(Context ctx) {
        String time = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "VID_" + time + ".mp4";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Video.Media.DISPLAY_NAME, fileName);
            cv.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            cv.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/MyCampusCompanion");
            return ctx.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv);
        } else {
            File dir = new File(ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "MyCampusCompanion");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, fileName);
            return FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
        }
    }

    private void startCameraPhoto() {
        Uri out = createImageUri(requireContext());
        if (out == null) {
            Toast.makeText(getContext(), "Impossible de créer le fichier image.", Toast.LENGTH_SHORT).show();
            return;
        }
        currentPhotoUri = out;
        takePictureLauncher.launch(out);
    }

    private void startCameraVideo() {
        Uri out = createVideoUri(requireContext());
        if (out == null) {
            Toast.makeText(getContext(), "Impossible de créer le fichier vidéo.", Toast.LENGTH_SHORT).show();
            return;
        }
        currentVideoUri = out;
        takeVideoLauncher.launch(out);
    }

    private void showImagePreview(Uri uri) {
        previewVideo.setVisibility(View.GONE);
        previewImage.setVisibility(View.VISIBLE);
        previewImage.setImageURI(uri);
        currentVideoUri = null;
        currentPhotoUri = uri;
    }

    private void showVideoPreview(Uri uri) {
        previewImage.setVisibility(View.GONE);
        previewVideo.setVisibility(View.VISIBLE);
        previewVideo.setVideoURI(uri);
        previewVideo.seekTo(300);
        currentPhotoUri = null;
        currentVideoUri = uri;
    }

    private void sendReport() {
        String category = actCategory.getText() != null ? actCategory.getText().toString().trim() : "";
        if (category.isEmpty()) {
            actCategory.setError("Choisis une catégorie");
            return;
        };
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String desc = etDesc.getText() != null ? etDesc.getText().toString().trim() : "";

        if (TextUtils.isEmpty(title)) { etTitle.setError("Titre requis"); return; }
        if (TextUtils.isEmpty(desc))  { etDesc.setError("Description requise"); return; }

        StringBuilder body = new StringBuilder();
        body.append("Catégorie: ").append(category).append('\n');
        body.append("Titre: ").append(title).append('\n');
        body.append("Description: ").append(desc).append('\n');
        if (!Double.isNaN(lastLat) && !Double.isNaN(lastLng)) {
            body.append(String.format(Locale.getDefault(), "Position: %.5f, %.5f\n", lastLat, lastLng));
            body.append("OpenStreetMap: https://www.openstreetmap.org/?mlat=").append(lastLat)
                    .append("&mlon=").append(lastLng).append('\n');
        }
        body.append("Anonyme: ").append(swAnonymous.isChecked() ? "Oui" : "Non").append('\n');

        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, "Signalement - " + category);
        share.putExtra(Intent.EXTRA_TEXT, body.toString());

        if (currentPhotoUri != null) {
            share.setType("image/jpeg");
            share.putExtra(Intent.EXTRA_STREAM, currentPhotoUri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else if (currentVideoUri != null) {
            share.setType("video/mp4");
            share.putExtra(Intent.EXTRA_STREAM, currentVideoUri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }

        Double latObj = Double.isNaN(lastLat) ? null : lastLat;
        Double lngObj = Double.isNaN(lastLng) ? null : lastLng;
        String media = (currentPhotoUri != null) ? currentPhotoUri.toString() :
                (currentVideoUri != null ? currentVideoUri.toString() : null);
        boolean isVid = (currentVideoUri != null);

        saveReportToDb(category, title, desc, latObj, lngObj, media, isVid, swAnonymous.isChecked());
        Navigation.findNavController(requireView()).navigate(R.id.nav_report_history);
        Toast.makeText(getContext(), "Brouillon prêt à être envoyé.", Toast.LENGTH_SHORT).show();
    }


}
