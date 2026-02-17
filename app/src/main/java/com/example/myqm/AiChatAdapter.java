package com.example.myqm;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * AI对话消息列表适配器
 */
public class AiChatAdapter extends RecyclerView.Adapter<AiChatAdapter.MessageViewHolder> {
    private List<AiChatMessage> messages;
    
    public AiChatAdapter(List<AiChatMessage> messages) {
        this.messages = messages;
    }
    
    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new MessageViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        AiChatMessage message = messages.get(position);
        
        if (message.getType() == AiChatMessage.TYPE_USER) {
            // 显示用户消息
            holder.layoutUserMessage.setVisibility(View.VISIBLE);
            holder.layoutAiMessage.setVisibility(View.GONE);
            holder.tvUserText.setText(message.getContent());
            holder.tvUserText.setContentDescription("用户说：" + message.getContent());
        } else {
            // 显示AI消息
            holder.layoutUserMessage.setVisibility(View.GONE);
            holder.layoutAiMessage.setVisibility(View.VISIBLE);
            holder.tvAiText.setText(message.getContent());
            holder.tvAiText.setContentDescription("AI回复：" + message.getContent());
        }
    }
    
    @Override
    public int getItemCount() {
        return messages != null ? messages.size() : 0;
    }
    
    public void addMessage(AiChatMessage message) {
        if (messages != null) {
            messages.add(message);
            notifyItemInserted(messages.size() - 1);
        }
    }
    
    public void clearMessages() {
        if (messages != null) {
            int size = messages.size();
            messages.clear();
            notifyItemRangeRemoved(0, size);
        }
    }
    
    static class MessageViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutUserMessage;
        LinearLayout layoutAiMessage;
        TextView tvUserText;
        TextView tvAiText;
        
        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutUserMessage = itemView.findViewById(R.id.layout_user_message);
            layoutAiMessage = itemView.findViewById(R.id.layout_ai_message);
            tvUserText = itemView.findViewById(R.id.tv_user_text);
            tvAiText = itemView.findViewById(R.id.tv_ai_text);
        }
    }
}
