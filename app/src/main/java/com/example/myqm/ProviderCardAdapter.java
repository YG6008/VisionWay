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
 * 服务人员卡片适配器
 */
public class ProviderCardAdapter extends RecyclerView.Adapter<ProviderCardAdapter.ProviderCardViewHolder> {
    private final List<ServiceProviderManager.ServiceProvider> providers;
    private OnProviderClickListener listener;
    
    public interface OnProviderClickListener {
        void onProviderClick(ServiceProviderManager.ServiceProvider provider);
    }
    
    public ProviderCardAdapter(List<ServiceProviderManager.ServiceProvider> providers) {
        this.providers = providers;
    }
    
    public void setOnProviderClickListener(OnProviderClickListener listener) {
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public ProviderCardViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_provider_card, parent, false);
        ProviderCardViewHolder holder = new ProviderCardViewHolder(view);
        
        // 设置点击事件（只需要设置一次）
        view.setOnClickListener(v -> {
            ServiceProviderManager.ServiceProvider provider = (ServiceProviderManager.ServiceProvider) v.getTag();
            if (listener != null && provider != null) {
                listener.onProviderClick(provider);
            }
        });
        
        return holder;
    }
    
    @Override
    public void onBindViewHolder(@NonNull ProviderCardViewHolder holder, int position) {
        ServiceProviderManager.ServiceProvider provider = providers.get(position);
        
        // 快速设置文本（避免不必要的操作）
        holder.tvName.setText(provider.name);
        holder.tvServiceType.setText(provider.serviceType);
        
        // 格式化距离（简化逻辑，避免String.format）
        if (provider.distance < 1.0) {
            int meters = (int)(provider.distance * 1000);
            holder.tvDistance.setText("距离 " + meters + "米");
        } else {
            // 只保留一位小数
            int kmInt = (int)provider.distance;
            int kmDecimal = (int)((provider.distance - kmInt) * 10);
            holder.tvDistance.setText("距离 " + kmInt + "." + kmDecimal + "公里");
        }
        
        // 设置评分（简化格式化）
        int ratingInt = (int)provider.rating;
        int ratingDecimal = (int)((provider.rating - ratingInt) * 10);
        holder.tvRating.setText("评分 " + ratingInt + "." + ratingDecimal);
        
        // 设置价格（简化格式化）
        holder.tvPrice.setText("¥" + (int)provider.pricePerHour + "/小时");
        
        // 设置头像（根据服务人员姓名设置不同的头像）
        int avatarResId;
        String name = provider.name;
        if (name != null) {
            if (name.contains("小张")) {
                avatarResId = R.drawable.provider_avatar_1; // 程序员头像
            } else if (name.contains("小李")) {
                avatarResId = R.drawable.provider_avatar_2; // 超级英雄头像
            } else if (name.contains("小王")) {
                avatarResId = R.drawable.provider_avatar_3; // 黑猫头像
            } else {
                // 默认根据位置设置
                switch (position % 3) {
                    case 0:
                        avatarResId = R.drawable.provider_avatar_1;
                        break;
                    case 1:
                        avatarResId = R.drawable.provider_avatar_2;
                        break;
                    case 2:
                        avatarResId = R.drawable.provider_avatar_3;
                        break;
                    default:
                        avatarResId = R.drawable.ico;
                        break;
                }
            }
        } else {
            avatarResId = R.drawable.ico;
        }
        holder.ivAvatar.setImageResource(avatarResId);
        
        // 点击事件已在onCreateViewHolder中设置，这里只需要更新tag
        holder.itemView.setTag(provider);
    }
    
    @Override
    public void onViewRecycled(@NonNull ProviderCardViewHolder holder) {
        super.onViewRecycled(holder);
        // 清理tag，避免内存泄漏
        holder.itemView.setTag(null);
    }
    
    
    @Override
    public int getItemCount() {
        return providers != null ? providers.size() : 0;
    }
    
    static class ProviderCardViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar;
        TextView tvName;
        TextView tvServiceType;
        TextView tvDistance;
        TextView tvRating;
        TextView tvPrice;
        
        ProviderCardViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_avatar);
            tvName = itemView.findViewById(R.id.tv_name);
            tvServiceType = itemView.findViewById(R.id.tv_service_type);
            tvDistance = itemView.findViewById(R.id.tv_distance);
            tvRating = itemView.findViewById(R.id.tv_rating);
            tvPrice = itemView.findViewById(R.id.tv_price);
        }
    }
}
