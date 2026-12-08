package com.plume.app.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.plume.app.databinding.ItemChatBinding;
import com.plume.app.model.Chat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ChatViewHolder> {

    public interface OnChatClickListener {
        void onChatClick(Chat chat);
    }

    public interface OnChatDeleteListener {
        void onDeleteClick(Chat chat);
    }

    private final List<Chat> chatList;
    private final OnChatClickListener clickListener;
    private final OnChatDeleteListener deleteListener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault());

    public ChatListAdapter(List<Chat> chatList, OnChatClickListener clickListener, OnChatDeleteListener deleteListener) {
        this.chatList = chatList;
        this.clickListener = clickListener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChatBinding binding = ItemChatBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ChatViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        Chat chat = chatList.get(position);
        holder.bind(chat, dateFormat, clickListener, deleteListener);
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        private final ItemChatBinding binding;

        ChatViewHolder(ItemChatBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Chat chat, SimpleDateFormat dateFormat, OnChatClickListener clickListener, OnChatDeleteListener deleteListener) {
            binding.tvChatTitle.setText(chat.getTitle());
            binding.tvChatDate.setText(dateFormat.format(new Date(chat.getCreatedAt())));

            binding.getRoot().setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onChatClick(chat);
                }
            });

            binding.getRoot().setOnLongClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDeleteClick(chat);
                }
                return true;
            });

            binding.btnDeleteChat.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDeleteClick(chat);
                }
            });
        }
    }
}