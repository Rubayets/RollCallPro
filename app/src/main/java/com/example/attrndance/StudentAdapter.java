package com.example.attrndance;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {
    private ArrayList<StudentItem> studentItems;
    private Context context;
    private OnItemClickListener onItemClickListener;

    public interface OnItemClickListener {
        void onClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener onItemClickListener) {
        this.onItemClickListener = onItemClickListener;
    }

    public StudentAdapter(Context context, ArrayList<StudentItem> studentItems) {
        this.studentItems = studentItems;
        this.context = context;
    }

    public static class StudentViewHolder extends RecyclerView.ViewHolder implements View.OnCreateContextMenuListener {
        TextView roll;
        TextView name;
        TextView status;
        CardView cardView;

        public StudentViewHolder(@NonNull View itemView, OnItemClickListener onItemClickListener) {
            super(itemView);
            roll = itemView.findViewById(R.id.roll);
            name = itemView.findViewById(R.id.name);
            status = itemView.findViewById(R.id.status);
            cardView = itemView.findViewById(R.id.cardview);
            itemView.setOnClickListener(v -> onItemClickListener.onClick(getAdapterPosition()));
            itemView.setOnCreateContextMenuListener(this);
        }

        @Override
        public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
            menu.add(getAdapterPosition(), 0, 0, "Edit");
            menu.add(getAdapterPosition(), 1, 0, "Delete");
        }
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext()).inflate(R.layout.student_item, parent, false);
        return new StudentViewHolder(itemView, onItemClickListener);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        // Ensure position is valid and the list is not empty
        if (position >= 0 && position < studentItems.size()) {
            StudentItem studentItem = studentItems.get(position);

            holder.roll.setText(String.valueOf(studentItem.getRoll()));
            holder.name.setText(studentItem.getName());
            holder.status.setText(studentItem.getStatus());
            holder.cardView.setCardBackgroundColor(getColor(position));
        }
    }

    private int getColor(int position) {
        if (position >= 0 && position < studentItems.size()) {
            String status = studentItems.get(position).getStatus();
            if (status.equals("P")) {
                return Color.parseColor("#" + Integer.toHexString(ContextCompat.getColor(context, R.color.present)));
            } else if (status.equals("A")) {
                return Color.parseColor("#" + Integer.toHexString(ContextCompat.getColor(context, R.color.absent)));
            }
        }
        return Color.parseColor("#" + Integer.toHexString(ContextCompat.getColor(context, R.color.normal)));
    }

    @Override
    public int getItemCount() {
        return studentItems != null ? studentItems.size() : 0;
    }

    // Method to update the studentItems list and notify the adapter
    public void updateData(ArrayList<StudentItem> newStudentItems) {
        this.studentItems = newStudentItems;
        notifyDataSetChanged();
    }
}
