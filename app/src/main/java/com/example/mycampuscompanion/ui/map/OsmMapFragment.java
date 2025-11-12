package com.example.mycampuscompanion.ui.map;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.mycampuscompanion.BuildConfig;
import com.example.mycampuscompanion.R;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import android.os.AsyncTask;
import org.osmdroid.views.overlay.Polyline;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.List;


public class OsmMapFragment extends Fragment {

    private static final int REQ_LOCATION = 2222;
    private MapView map;
    private MyLocationNewOverlay myLocation;
    private GeoPoint firstPoi;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map_osm, container, false);
    }

    @Override public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        // Obligatoire pour osmdroid : User-Agent (sinon certaines tuiles peuvent refuser)
        Configuration.getInstance().setUserAgentValue(BuildConfig.APPLICATION_ID);

        map = v.findViewById(R.id.osmMap);
        map.setMultiTouchControls(true);

        // Source des tuiles : MapTiler si clé présente, sinon OSM public (Mapnik)
        String mapTilerKey = getString(R.string.maptiler_key); // peut rester vide
        if (mapTilerKey != null && !mapTilerKey.trim().isEmpty()) {
            map.setTileSource(new XYTileSource(
                    "MapTiler-Streets",
                    0, 20, 256,
                    ".png?key=" + mapTilerKey,
                    new String[]{"https://api.maptiler.com/maps/streets-v2"}
            ));
        } else {
            map.setTileSource(TileSourceFactory.MAPNIK); // pas de clé, parfait pour le rendu
        }

        // POI depuis assets/pois.json
        firstPoi = addPoisFromAssets();

        // Point bleu + centrage auto au premier fix
        ensureLocation();

        // Bouton "ma position"
        v.findViewById(R.id.fab_my_location).setOnClickListener(btn -> recenterOnUserOrFirstPoi());

        // Centre initial sur le premier POI (au cas où pas encore de fix)
        if (firstPoi != null) {
            map.getController().setZoom(17.0);
            map.getController().setCenter(firstPoi);
        }
    }
    private void drawRoute(GeoPoint start, GeoPoint end) {
        new AsyncTask<Void, Void, List<GeoPoint>>() {
            @Override
            protected List<GeoPoint> doInBackground(Void... voids) {
                List<GeoPoint> routePoints = new ArrayList<>();
                try {
                    String urlStr = String.format(
                            "https://router.project-osrm.org/route/v1/driving/%f,%f;%f,%f?overview=full&geometries=geojson",
                            start.getLongitude(), start.getLatitude(),
                            end.getLongitude(), end.getLatitude()
                    );

                    URL url = new URL(urlStr);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");

                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                    reader.close();

                    JSONObject json = new JSONObject(response.toString());
                    JSONArray coords = json
                            .getJSONArray("routes")
                            .getJSONObject(0)
                            .getJSONObject("geometry")
                            .getJSONArray("coordinates");

                    for (int i = 0; i < coords.length(); i++) {
                        JSONArray c = coords.getJSONArray(i);
                        double lon = c.getDouble(0);
                        double lat = c.getDouble(1);
                        routePoints.add(new GeoPoint(lat, lon));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return routePoints;
            }

            @Override
            protected void onPostExecute(List<GeoPoint> geoPoints) {
                if (geoPoints != null && !geoPoints.isEmpty()) {
                    Polyline line = new Polyline();
                    line.setPoints(geoPoints);
                    line.setColor(0x800000FF); // bleu semi-transparent
                    line.setWidth(8f);
                    map.getOverlays().add(line);
                    map.invalidate();
                } else {
                    Toast.makeText(getContext(), "Échec du calcul d’itinéraire.", Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }


    private GeoPoint addPoisFromAssets() {
        GeoPoint first = null;
        try {
            InputStream is = requireContext().getAssets().open("pois.json");
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(); String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            JSONArray arr = new JSONArray(sb.toString());

            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                double lat = o.optDouble("lat");
                double lng = o.optDouble("lng");
                String title = o.optString("title");
                String snippet = o.optString("snippet");

                GeoPoint p = new GeoPoint(lat, lng);
                if (first == null) first = p;

                Marker m = new Marker(map);
                m.setPosition(p);
                m.setTitle(title);
                m.setSubDescription(snippet);
                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                m.setIcon(ContextCompat.getDrawable(requireContext(), R.drawable.office_icon));
                map.getOverlays().add(m);
            }
        } catch (Exception e) {
            Toast.makeText(getContext(), "Erreur POI: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
        return first;
    }

    /** Active le point bleu, suit la position et centre dès le premier fix. */
    // In OsmMapFragment.java

    private void ensureLocation() {
        // On demande FINe + COARSE (selon appareils, COARSE peut donner un fix plus vite)
        boolean hasFine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (hasFine || hasCoarse) {
            // Overlay de localisation
            myLocation = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), map);
            myLocation.enableMyLocation();        // active le point bleu
            myLocation.enableFollowLocation();    // suit automatiquement la position
            map.getOverlays().add(myLocation);

            // Centrage automatique dès le premier fix
            myLocation.runOnFirstFix(() -> requireActivity().runOnUiThread(() -> {
                GeoPoint userLocation = myLocation.getMyLocation(); // <-- 1. Get the user's location here
                if (userLocation != null) {
                    map.getController().setZoom(17.0);
                    map.getController().animateTo(userLocation);
                    try {
                        InputStream is = requireContext().getAssets().open("pois.json");
                        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) sb.append(line);
                        br.close();
                        JSONArray arr = new JSONArray(sb.toString());

                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.getJSONObject(i);
                            double lat = o.optDouble("lat");
                            double lng = o.optDouble("lng");

                            // ✅ 2. Use the new 'userLocation' variable
                            drawRoute(userLocation, new GeoPoint(lat, lng));
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }));
        } else {
            requestPermissions(
                    new String[]{ Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION },
                    REQ_LOCATION
            );
        }
    }


    /** Recentrer sur l'utilisateur si possible, sinon sur le premier POI. */
    private void recenterOnUserOrFirstPoi() {
        if (myLocation != null && myLocation.getMyLocation() != null) {
            map.getController().animateTo(myLocation.getMyLocation());
            map.getController().setZoom(17.0);
        } else if (firstPoi != null) {
            map.getController().animateTo(firstPoi);
            map.getController().setZoom(17.0);
        } else {
            Toast.makeText(getContext(), "Position indisponible.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onResume() { super.onResume(); map.onResume(); }
    @Override public void onPause() { map.onPause(); super.onPause(); }

    @Override
    public void onRequestPermissionsResult(int rc, @NonNull String[] perms, @NonNull int[] res) {
        super.onRequestPermissionsResult(rc, perms, res);
        if (rc == REQ_LOCATION) {
            // Si l’utilisateur vient d’accorder, on (re)active la localisation
            ensureLocation();
        }
    }
}
