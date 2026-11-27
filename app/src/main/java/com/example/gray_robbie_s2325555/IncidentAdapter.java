package com.example.gray_robbie_s2325555;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.ViewHolder> {

    public interface OnItemClick {
        void onClick(Situation s);
    }

    private final List<Situation> items;
    private final OnItemClick listener;

    public IncidentAdapter(List<Situation> items, OnItemClick listener) {
        this.items = items;
        this.listener = listener;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView type, comment;
        ViewHolder(View v) {
            super(v);
            icon = v.findViewById(R.id.itemIcon);
            type = v.findViewById(R.id.itemType);
            comment = v.findViewById(R.id.itemComment);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_incident, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Situation s = items.get(position);
        long days = s.getDurationDays();

        h.icon.setImageResource(s.getIconResId());

        if (days >= 0) {
            h.type.setText(s.type + " \u2022 " + days + (days == 1 ? " day" : " days"));
            int colour = s.getDurationColour();
            h.itemView.setBackgroundColor(ColorUtils.setAlphaComponent(colour, 60));
            h.type.setTextColor(colour);
        } else {
            h.type.setText(s.type);
            h.itemView.setBackgroundColor(Color.TRANSPARENT);
            h.type.setTextColor(Color.DKGRAY);
        }

        h.comment.setText(s.comment);
        h.itemView.setOnClickListener(v -> listener.onClick(s));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}