package com.catatDuit.app.ui.categories;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.catatDuit.app.R;
import com.catatDuit.app.data.model.KategoriSummary;
import com.catatDuit.app.data.repository.KategoriRepository;
import com.catatDuit.app.utils.CurrencyUtils;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    private List<KategoriSummary> list = new ArrayList<>();
    private double grandTotal = 0.0;

    public void setData(List<KategoriSummary> list) {
        this.list = list != null ? list : new ArrayList<>();
        this.grandTotal = 0.0;
        for (KategoriSummary item : this.list) {
            this.grandTotal += item.getTotalAmount();
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category_summary, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(list.get(position), grandTotal);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardBadge;
        private final TextView tvCatIcon, tvCatName, tvCatCount, tvCatTotal;
        private final LinearProgressIndicator progressCat;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardBadge = itemView.findViewById(R.id.card_badge);
            tvCatIcon = itemView.findViewById(R.id.tv_cat_icon);
            tvCatName = itemView.findViewById(R.id.tv_cat_name);
            tvCatCount = itemView.findViewById(R.id.tv_cat_count);
            tvCatTotal = itemView.findViewById(R.id.tv_cat_total);
            progressCat = itemView.findViewById(R.id.progress_cat);
        }

        public void bind(KategoriSummary item, double grandTotal) {
            String categoryName = item.getKategori() != null ? item.getKategori() : "Lainnya";
            tvCatName.setText(categoryName);
            tvCatCount.setText(item.getItemCount() + " Transaksi");
            tvCatTotal.setText(CurrencyUtils.formatRupiah(item.getTotalAmount()));

            int color = KategoriRepository.getDefaultColorForCategory(categoryName);
            if (cardBadge != null) {
                cardBadge.setCardBackgroundColor(ColorStateList.valueOf(color));
            }

            if (tvCatIcon != null) {
                tvCatIcon.setText(KategoriRepository.getCategoryInitial(categoryName));
            }

            int percent = grandTotal > 0 ? (int) Math.round((item.getTotalAmount() / grandTotal) * 100) : 0;
            progressCat.setProgress(percent);
            progressCat.setIndicatorColor(color);
        }
    }
}
