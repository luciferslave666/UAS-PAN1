package com.catatDuit.app.ui.transaksi;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.catatDuit.app.R;
import com.catatDuit.app.data.local.entity.Transaksi;
import com.catatDuit.app.data.repository.KategoriRepository;
import com.catatDuit.app.utils.CurrencyUtils;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class TransaksiAdapter extends RecyclerView.Adapter<TransaksiAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Transaksi transaksi);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Transaksi transaksi);
    }

    private List<Transaksi> list = new ArrayList<>();
    private OnItemClickListener clickListener;
    private OnItemLongClickListener longClickListener;

    public void setTransactions(List<Transaksi> list) {
        this.list = list != null ? list : new ArrayList<>();
        notifyDataSetChanged();
    }

    public Transaksi getItemAt(int position) {
        if (position >= 0 && position < list.size()) {
            return list.get(position);
        }
        return null;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.clickListener = listener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaksi item = list.get(position);
        holder.bind(item, clickListener, longClickListener);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardBadge;
        private final TextView tvCategoryIcon, tvKategori, tvCatatanOrDate, tvJumlah;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardBadge = itemView.findViewById(R.id.card_badge);
            tvCategoryIcon = itemView.findViewById(R.id.tv_category_icon);
            tvKategori = itemView.findViewById(R.id.tv_kategori);
            tvCatatanOrDate = itemView.findViewById(R.id.tv_catatan_or_date);
            tvJumlah = itemView.findViewById(R.id.tv_jumlah);
        }

        public void bind(Transaksi item, OnItemClickListener clickListener, OnItemLongClickListener longClickListener) {
            String categoryName = item.getKategori() != null ? item.getKategori() : "Lainnya";
            tvKategori.setText(categoryName);

            String subtitle = CurrencyUtils.formatDate(item.getTanggal());
            if (item.getCatatan() != null && !item.getCatatan().trim().isEmpty()) {
                subtitle = item.getCatatan().trim() + " • " + subtitle;
            }
            if (item.getNamaLokasi() != null && !item.getNamaLokasi().trim().isEmpty()) {
                subtitle = subtitle + " • " + item.getNamaLokasi().trim();
            }
            tvCatatanOrDate.setText(subtitle);

            int color = KategoriRepository.getDefaultColorForCategory(categoryName);
            if (cardBadge != null) {
                cardBadge.setCardBackgroundColor(ColorStateList.valueOf(color));
            }
            if (tvCategoryIcon != null) {
                tvCategoryIcon.setText(KategoriRepository.getCategoryInitial(categoryName));
            }

            boolean isIncome = "pemasukan".equalsIgnoreCase(item.getTipe());
            String formattedAmount = CurrencyUtils.formatRupiah(item.getJumlah());
            if (isIncome) {
                tvJumlah.setText("+ " + formattedAmount);
                tvJumlah.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.income_green));
            } else {
                tvJumlah.setText("- " + formattedAmount);
                tvJumlah.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.expense_red));
            }

            itemView.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onItemClick(item);
            });

            itemView.setOnLongClickListener(v -> {
                if (longClickListener != null) {
                    longClickListener.onItemLongClick(item);
                    return true;
                }
                return false;
            });
        }
    }
}
