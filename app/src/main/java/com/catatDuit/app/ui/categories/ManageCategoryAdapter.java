package com.catatDuit.app.ui.categories;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Kategori;
import com.catatDuit.app.data.repository.KategoriRepository;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class ManageCategoryAdapter extends RecyclerView.Adapter<ManageCategoryAdapter.ViewHolder> {

    public interface OnCategoryActionListener {
        void onEdit(Kategori kategori);
        void onDelete(Kategori kategori);
    }

    private List<Kategori> list = new ArrayList<>();
    private OnCategoryActionListener listener;

    public void setCategories(List<Kategori> list) {
        this.list = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    public Kategori getItemAt(int position) {
        if (position >= 0 && position < list.size()) {
            return list.get(position);
        }
        return null;
    }

    public void setOnCategoryActionListener(OnCategoryActionListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manage_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Kategori item = list.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardColorBadge;
        private final TextView tvCategoryInitial, tvCategoryName, tvCategoryType;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardColorBadge = itemView.findViewById(R.id.card_color_badge);
            tvCategoryInitial = itemView.findViewById(R.id.tv_category_initial);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            tvCategoryType = itemView.findViewById(R.id.tv_category_type);
        }

        public void bind(Kategori item, OnCategoryActionListener listener) {
            tvCategoryName.setText(item.getNama());

            int color = item.getWarna();
            cardColorBadge.setCardBackgroundColor(ColorStateList.valueOf(color));

            if (tvCategoryInitial != null) {
                tvCategoryInitial.setText(KategoriRepository.getCategoryInitial(item.getNama()));
            }

            String tipeText;
            if ("pemasukan".equalsIgnoreCase(item.getTipe())) {
                tipeText = "Pemasukan";
            } else if ("pengeluaran".equalsIgnoreCase(item.getTipe())) {
                tipeText = "Pengeluaran";
            } else {
                tipeText = "Keduanya";
            }

            if (item.isDefault()) {
                tipeText += " • Bawaan";
            }
            tvCategoryType.setText(tipeText);

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onEdit(item);
            });
        }
    }
}
