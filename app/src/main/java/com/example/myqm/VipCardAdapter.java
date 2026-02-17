package com.example.myqm;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * VIP卡片适配器
 */
public class VipCardAdapter extends RecyclerView.Adapter<VipCardAdapter.VipCardViewHolder> {
    private final List<VipMemberActivity.VipPrivilege> privileges;
    
    public VipCardAdapter(List<VipMemberActivity.VipPrivilege> privileges) {
        this.privileges = privileges;
    }
    
    @NonNull
    @Override
    public VipCardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_vip_card, parent, false);
        return new VipCardViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull VipCardViewHolder holder, int position) {
        VipMemberActivity.VipPrivilege privilege = privileges.get(position);
        holder.tvTitle.setText(privilege.title);
        holder.tvDescription.setText(privilege.description);
        
        // 设置图标（资源ID已在VipMemberActivity中验证，直接使用）
        holder.ivIcon.setImageResource(privilege.iconResId);
    }
    
    @Override
    public int getItemCount() {
        return privileges.size();
    }
    
    static class VipCardViewHolder extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvTitle;
        TextView tvDescription;
        
        VipCardViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_icon);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvDescription = itemView.findViewById(R.id.tv_description);
        }
    }
}
