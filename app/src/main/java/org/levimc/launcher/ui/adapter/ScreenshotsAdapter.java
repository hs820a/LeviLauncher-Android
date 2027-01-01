package org.levimc.launcher.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.levimc.launcher.R;
import org.levimc.launcher.core.content.ScreenshotItem;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ScreenshotsAdapter extends RecyclerView.Adapter<ScreenshotsAdapter.ViewHolder> {
    private List<ScreenshotItem> screenshots;
    private final OnScreenshotClickListener listener;
    private final SimpleDateFormat dateFormat;

    public interface OnScreenshotClickListener {
        void onDeleteClick(ScreenshotItem screenshot);
        void onSaveClick(ScreenshotItem screenshot);
    }

    public ScreenshotsAdapter(List<ScreenshotItem> screenshots, OnScreenshotClickListener listener) {
        this.screenshots = screenshots;
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    }

    public void updateData(List<ScreenshotItem> newScreenshots) {
        this.screenshots = newScreenshots;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_screenshot, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScreenshotItem screenshot = screenshots.get(position);
        holder.nameText.setText(screenshot.name);
        holder.dateText.setText(holder.itemView.getContext().getString(R.string.screenshot_date_format, dateFormat.format(new Date(screenshot.captureTime))));

        // Glide decodes off the main thread at view size, caches, and cancels recycled rows.
        Glide.with(holder.imageView).load(screenshot.file).into(holder.imageView);

        holder.deleteButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(screenshot);
            }
        });

        holder.saveButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSaveClick(screenshot);
            }
        });

        org.levimc.launcher.util.PersonalizationManager pm = new org.levimc.launcher.util.PersonalizationManager(holder.itemView.getContext());
        pm.applyGlassToView(holder.itemView);
        pm.applyAccentToView(holder.itemView, holder.itemView.getContext());
    }

    @Override
    public int getItemCount() {
        return screenshots == null ? 0 : screenshots.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView nameText;
        TextView dateText;
        Button deleteButton;
        Button saveButton;

        ViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.screenshot_image);
            nameText = view.findViewById(R.id.screenshot_name);
            dateText = view.findViewById(R.id.screenshot_date);
            deleteButton = view.findViewById(R.id.screenshot_delete_button);
            saveButton = view.findViewById(R.id.screenshot_save_button);
        }
    }
}
