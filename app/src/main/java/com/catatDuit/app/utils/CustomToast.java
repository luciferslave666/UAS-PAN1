package com.catatDuit.app.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.catatDuit.app.R;

public class CustomToast {

    public enum Type {
        SUCCESS, ERROR, INFO
    }

    public static void showSuccess(Context context, String message) {
        show(context, message, Type.SUCCESS);
    }

    public static void showError(Context context, String message) {
        show(context, message, Type.ERROR);
    }

    public static void showInfo(Context context, String message) {
        show(context, message, Type.INFO);
    }

    public static void show(Context context, String message, Type type) {
        if (context == null || message == null) return;

        try {
            Toast toast = new Toast(context.getApplicationContext());
            View customView = LayoutInflater.from(context).inflate(R.layout.layout_custom_toast, null);

            View container = customView.findViewById(R.id.toast_container);
            ImageView imgIcon = customView.findViewById(R.id.toast_icon);
            TextView tvMessage = customView.findViewById(R.id.toast_message);

            tvMessage.setText(message);

            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(60f);
            background.setColor(Color.parseColor("#121212"));
            background.setStroke(3, Color.parseColor("#333333"));

            if (type == Type.SUCCESS) {
                imgIcon.setImageResource(R.drawable.ic_check);
                imgIcon.setColorFilter(Color.parseColor("#00FF66")); // Neon Green
            } else if (type == Type.ERROR) {
                imgIcon.setImageResource(R.drawable.ic_delete);
                imgIcon.setColorFilter(Color.parseColor("#FF0033")); // Nothing Red
            } else {
                imgIcon.setImageResource(R.drawable.ic_cloud_upload);
                imgIcon.setColorFilter(Color.parseColor("#FFFFFF")); // Solid White
            }

            container.setBackground(background);

            toast.setView(customView);
            toast.setDuration(Toast.LENGTH_SHORT);
            toast.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 180);
            toast.show();
        } catch (Exception e) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        }
    }
}
