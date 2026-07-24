package com.catatDuit.app.utils;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.catatDuit.app.R;

public class AvatarUtils {

    public static void bindAvatar(Context context, String name, String photoUriStr, ImageView imgAvatarPhoto, TextView tvAvatarInitials) {
        if (photoUriStr != null && !photoUriStr.isEmpty() && imgAvatarPhoto != null) {
            try {
                imgAvatarPhoto.setVisibility(View.VISIBLE);
                if (tvAvatarInitials != null) tvAvatarInitials.setVisibility(View.GONE);
                if (context != null) {
                    Glide.with(context)
                            .load(photoUriStr)
                            .placeholder(R.drawable.bg_circle_avatar)
                            .into(imgAvatarPhoto);
                }
                return;
            } catch (Exception ignored) {}
        }

        if (imgAvatarPhoto != null) imgAvatarPhoto.setVisibility(View.GONE);
        if (tvAvatarInitials != null) {
            tvAvatarInitials.setVisibility(View.VISIBLE);
            if (name != null && !name.trim().isEmpty()) {
                String[] parts = name.trim().split("\\s+");
                if (parts.length >= 2 && !parts[0].isEmpty() && !parts[1].isEmpty()) {
                    String initials = (parts[0].charAt(0) + "" + parts[1].charAt(0)).toUpperCase();
                    tvAvatarInitials.setText(initials);
                } else {
                    tvAvatarInitials.setText(String.valueOf(name.trim().charAt(0)).toUpperCase());
                }
            } else {
                tvAvatarInitials.setText("U");
            }
        }
    }
}
