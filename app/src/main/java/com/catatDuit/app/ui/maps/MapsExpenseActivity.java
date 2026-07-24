package com.catatDuit.app.ui.maps;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Transaksi;
import com.catatDuit.app.data.repository.KategoriRepository;
import com.catatDuit.app.ui.transaksi.TransaksiViewModel;
import com.catatDuit.app.utils.CurrencyUtils;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mapbox.geojson.Point;
import com.mapbox.maps.CameraOptions;
import com.mapbox.maps.MapView;
import com.mapbox.maps.Style;
import com.mapbox.maps.plugin.Plugin;
import com.mapbox.maps.plugin.annotation.AnnotationConfig;
import com.mapbox.maps.plugin.annotation.AnnotationPlugin;
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationManager;
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationManagerKt;
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions;

import java.util.HashSet;
import java.util.Set;

public class MapsExpenseActivity extends AppCompatActivity {

    private MapView mapView;
    private TransaksiViewModel viewModel;
    private MaterialCardView cardMarkerDetail, cardMapBadge;
    private TextView tvMapKategori, tvMapJumlah, tvMapLokasi, tvMapCatatan, tvMapInitial;
    private ImageButton btnBackMap;
    private PointAnnotationManager pointAnnotationManager;
    private final Set<String> registeredPinImages = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps_expense);

        mapView = findViewById(R.id.map_view);
        cardMarkerDetail = findViewById(R.id.card_marker_detail);
        cardMapBadge = findViewById(R.id.card_map_badge);
        tvMapInitial = findViewById(R.id.tv_map_initial);
        tvMapKategori = findViewById(R.id.tv_map_kategori);
        tvMapJumlah = findViewById(R.id.tv_map_jumlah);
        tvMapLokasi = findViewById(R.id.tv_map_lokasi);
        tvMapCatatan = findViewById(R.id.tv_map_catatan);
        btnBackMap = findViewById(R.id.btn_back_map);

        btnBackMap.setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(TransaksiViewModel.class);

        mapView.getMapboxMap().loadStyleUri(Style.DARK, style -> {
            initAnnotationManager();
            observeTransactions();
        });
    }

    private void initAnnotationManager() {
        AnnotationPlugin annotationPlugin = (AnnotationPlugin) mapView.getPlugin(Plugin.MAPBOX_ANNOTATION_PLUGIN_ID);
        if (annotationPlugin != null) {
            pointAnnotationManager = PointAnnotationManagerKt.createPointAnnotationManager(annotationPlugin, (AnnotationConfig) null);
            pointAnnotationManager.addClickListener(annotation -> {
                JsonElement data = annotation.getData();
                if (data != null && data.isJsonObject()) {
                    showTransactionDetail(data.getAsJsonObject());
                }
                return true;
            });
        }
    }

    private Bitmap createCategoryPinBitmap(String kategori) {
        int color = KategoriRepository.getDefaultColorForCategory(kategori);

        int size = 96;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        paint.setAntiAlias(true);

        // Outer circle / Shadow border
        paint.setColor(Color.parseColor("#1C1C1C"));
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);

        // Inner circle (Category color)
        paint.setColor(color);
        canvas.drawCircle(size / 2f, size / 2f, size / 2.3f, paint);

        // Text Initial inside circle pin
        String initial = KategoriRepository.getCategoryInitial(kategori);
        paint.setColor(Color.WHITE);
        paint.setTextSize(32f);
        paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);

        // Center text vertically
        float yPos = (size / 2f) - ((paint.descent() + paint.ascent()) / 2f);
        canvas.drawText(initial, size / 2f, yPos, paint);

        return bitmap;
    }

    private void observeTransactions() {
        viewModel.getAllTransaksi().observe(this, list -> {
            if (list == null || pointAnnotationManager == null) return;

            pointAnnotationManager.deleteAll();

            Transaksi lastWithLocation = null;
            int countWithLocation = 0;

            for (Transaksi t : list) {
                if (t.getLatitude() != null && t.getLongitude() != null) {
                    Point point = Point.fromLngLat(t.getLongitude(), t.getLatitude());

                    String categoryName = t.getKategori() != null ? t.getKategori() : "Lainnya";
                    String pinImageKey = "pin_" + categoryName.replaceAll("[^a-zA-Z0-9_]", "_");

                    if (!registeredPinImages.contains(pinImageKey)) {
                        Bitmap pinBitmap = createCategoryPinBitmap(categoryName);
                        mapView.getMapboxMap().getStyle().addImage(pinImageKey, pinBitmap);
                        registeredPinImages.add(pinImageKey);
                    }

                    JsonObject json = new JsonObject();
                    json.addProperty("id", t.getId());
                    json.addProperty("kategori", categoryName);
                    json.addProperty("jumlah", t.getJumlah());
                    json.addProperty("tipe", t.getTipe());
                    json.addProperty("catatan", t.getCatatan());
                    json.addProperty("namaLokasi", t.getNamaLokasi());
                    json.addProperty("tanggal", t.getTanggal());

                    PointAnnotationOptions options = new PointAnnotationOptions()
                            .withPoint(point)
                            .withIconImage(pinImageKey)
                            .withData(json);

                    pointAnnotationManager.create(options);
                    lastWithLocation = t;
                    countWithLocation++;
                }
            }

            if (countWithLocation == 0) {
                com.catatDuit.app.utils.CustomToast.showInfo(this, "Belum ada transaksi dengan koordinat lokasi GPS");
            } else if (lastWithLocation != null) {
                CameraOptions cameraOptions = new CameraOptions.Builder()
                        .center(Point.fromLngLat(lastWithLocation.getLongitude(), lastWithLocation.getLatitude()))
                        .zoom(12.0)
                        .build();
                mapView.getMapboxMap().setCamera(cameraOptions);
            }
        });
    }

    private void showTransactionDetail(JsonObject json) {
        cardMarkerDetail.setVisibility(View.VISIBLE);

        String kategori = json.has("kategori") && !json.get("kategori").isJsonNull() ? json.get("kategori").getAsString() : "Lainnya";
        String namaLokasi = json.has("namaLokasi") && !json.get("namaLokasi").isJsonNull() ? json.get("namaLokasi").getAsString() : "Lokasi GPS";
        String tipe = json.has("tipe") && !json.get("tipe").isJsonNull() ? json.get("tipe").getAsString() : "pengeluaran";
        double jumlah = json.has("jumlah") && !json.get("jumlah").isJsonNull() ? json.get("jumlah").getAsDouble() : 0.0;
        long tanggal = json.has("tanggal") && !json.get("tanggal").isJsonNull() ? json.get("tanggal").getAsLong() : System.currentTimeMillis();
        String catatan = json.has("catatan") && !json.get("catatan").isJsonNull() ? json.get("catatan").getAsString() : "";

        tvMapKategori.setText(kategori);
        tvMapLokasi.setText(namaLokasi);

        int color = KategoriRepository.getDefaultColorForCategory(kategori);
        if (cardMapBadge != null) {
            cardMapBadge.setCardBackgroundColor(ColorStateList.valueOf(color));
        }
        if (tvMapInitial != null) {
            tvMapInitial.setText(KategoriRepository.getCategoryInitial(kategori));
        }

        boolean isIncome = "pemasukan".equalsIgnoreCase(tipe);
        String formatted = CurrencyUtils.formatRupiah(jumlah);
        if (isIncome) {
            tvMapJumlah.setText("+ " + formatted);
            tvMapJumlah.setTextColor(ContextCompat.getColor(this, R.color.income_green));
        } else {
            tvMapJumlah.setText("- " + formatted);
            tvMapJumlah.setTextColor(ContextCompat.getColor(this, R.color.expense_red));
        }

        String note = CurrencyUtils.formatDate(tanggal);
        if (!catatan.trim().isEmpty()) {
            note = catatan + " • " + note;
        }
        tvMapCatatan.setText(note);
    }
}
