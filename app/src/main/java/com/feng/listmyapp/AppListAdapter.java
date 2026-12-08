package com.feng.listmyapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 应用列表适配器：图标 + 应用名 + 包名 + 勾选框，支持多选。 */
public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.AppViewHolder> {

    public interface OnSelectionChangedListener {
        void onSelectionChanged();
    }

    private final List<AppInfo> items = new ArrayList<>();
    private final Set<String> selectedPackages = new HashSet<>();
    private final OnSelectionChangedListener listener;

    public AppListAdapter(OnSelectionChangedListener listener) {
        this.listener = listener;
    }

    public void submit(List<AppInfo> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public Set<String> getSelectedPackages() {
        return selectedPackages;
    }

    public int getSelectedCount() {
        return selectedPackages.size();
    }

    /** 全选/取消全选当前可见列表（不影响被筛选隐藏但已勾选的应用）。 */
    public void setAllVisibleSelected(boolean select) {
        for (AppInfo app : items) {
            if (select) {
                selectedPackages.add(app.packageName);
            } else {
                selectedPackages.remove(app.packageName);
            }
        }
        notifyDataSetChanged();
    }

    public boolean areAllVisibleSelected() {
        if (items.isEmpty()) {
            return false;
        }
        for (AppInfo app : items) {
            if (!selectedPackages.contains(app.packageName)) {
                return false;
            }
        }
        return true;
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app, parent, false);
        return new AppViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        AppInfo app = items.get(position);
        holder.iconView.setImageDrawable(app.icon);
        holder.nameView.setText(app.label);
        holder.packageView.setText(app.packageName);

        // 先摘掉监听再恢复勾选状态，避免复用 ViewHolder 时误触发
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(selectedPackages.contains(app.packageName));
        holder.checkBox.setOnCheckedChangeListener((v, checked) -> toggle(app, checked));

        holder.itemView.setOnClickListener(v ->
                holder.checkBox.setChecked(!holder.checkBox.isChecked()));
    }

    private void toggle(AppInfo app, boolean checked) {
        if (checked) {
            selectedPackages.add(app.packageName);
        } else {
            selectedPackages.remove(app.packageName);
        }
        if (listener != null) {
            listener.onSelectionChanged();
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AppViewHolder extends RecyclerView.ViewHolder {
        final ImageView iconView;
        final TextView nameView;
        final TextView packageView;
        final CheckBox checkBox;

        AppViewHolder(@NonNull View itemView) {
            super(itemView);
            iconView = itemView.findViewById(R.id.app_icon);
            nameView = itemView.findViewById(R.id.app_name);
            packageView = itemView.findViewById(R.id.app_package);
            checkBox = itemView.findViewById(R.id.app_check);
        }
    }
}