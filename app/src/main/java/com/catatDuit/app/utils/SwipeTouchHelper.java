package com.catatDuit.app.utils;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

public class SwipeTouchHelper extends ItemTouchHelper.SimpleCallback {

    public interface SwipeListener {
        void onSwipeLeft(int position);  // Hapus
        void onSwipeRight(int position); // Edit
    }

    private final SwipeListener listener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SwipeTouchHelper(SwipeListener listener) {
        super(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT);
        this.listener = listener;
    }

    @Override
    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
        return false;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
        // FIX: getAdapterPosition() deprecated — gunakan getBindingAdapterPosition()
        int position = viewHolder.getAdapterPosition();
        if (position != RecyclerView.NO_POSITION && listener != null) {
            if (direction == ItemTouchHelper.LEFT) {
                listener.onSwipeLeft(position);
            } else if (direction == ItemTouchHelper.RIGHT) {
                listener.onSwipeRight(position);
            }
        }
    }

    @Override
    public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY,
                            int actionState, boolean isCurrentlyActive) {

        View itemView = viewHolder.itemView;
        float cornerRadius = 24f;

        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
            if (dX > 0) { // Swipe Right (Edit - Sleek Blue)
                paint.setColor(Color.parseColor("#1E88E5"));
                RectF background = new RectF(
                        itemView.getLeft(),
                        itemView.getTop() + 8,
                        itemView.getLeft() + dX,
                        itemView.getBottom() - 8
                );
                c.drawRoundRect(background, cornerRadius, cornerRadius, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(36f);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.LEFT);

                float yPos = itemView.getTop() + (itemView.getHeight() / 2f) - ((paint.descent() + paint.ascent()) / 2f);
                c.drawText("✏️ Edit", itemView.getLeft() + 40, yPos, paint);

            } else if (dX < 0) { // Swipe Left (Delete - Crimson Red)
                paint.setColor(Color.parseColor("#E53935"));
                RectF background = new RectF(
                        itemView.getRight() + dX,
                        itemView.getTop() + 8,
                        itemView.getRight(),
                        itemView.getBottom() - 8
                );
                c.drawRoundRect(background, cornerRadius, cornerRadius, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(36f);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.RIGHT);

                float yPos = itemView.getTop() + (itemView.getHeight() / 2f) - ((paint.descent() + paint.ascent()) / 2f);
                c.drawText("🗑️ Hapus", itemView.getRight() - 40, yPos, paint);
            }
        }

        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
    }
}
