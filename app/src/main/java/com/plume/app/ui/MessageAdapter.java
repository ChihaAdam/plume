package com.plume.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.plume.app.databinding.ItemMessageAssistantBinding;
import com.plume.app.databinding.ItemMessageUserBinding;
import com.plume.app.databinding.ItemTypingIndicatorBinding;
import com.plume.app.model.Message;

import io.noties.markwon.Markwon;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_USER = 0;
    private static final int VIEW_TYPE_ASSISTANT = 1;
    private static final int VIEW_TYPE_TYPING = 2;

    private final List<Message> messageList;
    private boolean isTyping = false;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private Markwon markwon;

    public MessageAdapter(Context context, List<Message> messageList) {
        this.messageList = messageList;
        if (context != null) {
            this.markwon = Markwon.create(context);
        }
    }

    public void setTyping(boolean typing) {
        if (this.isTyping != typing) {
            this.isTyping = typing;
            if (typing) {
                notifyItemInserted(messageList.size());
            } else {
                notifyItemRemoved(messageList.size());
            }
        }
    }

    public boolean isTyping() {
        return isTyping;
    }

    public void updateAssistantMessage(RecyclerView recyclerView, int position, String content) {
        if (position >= 0 && position < messageList.size()) {
            messageList.get(position).setContent(content);
            RecyclerView.ViewHolder holder = recyclerView.findViewHolderForAdapterPosition(position);
            if (holder instanceof AssistantViewHolder) {
                ((AssistantViewHolder) holder).updateContent(content, markwon);
            } else {
                notifyItemChanged(position);
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (isTyping && position == messageList.size()) {
            return VIEW_TYPE_TYPING;
        }
        Message message = messageList.get(position);
        if ("user".equalsIgnoreCase(message.getRole())) {
            return VIEW_TYPE_USER;
        } else {
            return VIEW_TYPE_ASSISTANT;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (markwon == null) {
            markwon = Markwon.create(parent.getContext());
        }
        if (viewType == VIEW_TYPE_USER) {
            ItemMessageUserBinding binding = ItemMessageUserBinding.inflate(inflater, parent, false);
            return new UserViewHolder(binding);
        } else if (viewType == VIEW_TYPE_ASSISTANT) {
            ItemMessageAssistantBinding binding = ItemMessageAssistantBinding.inflate(inflater, parent, false);
            return new AssistantViewHolder(binding);
        } else {
            ItemTypingIndicatorBinding binding = ItemTypingIndicatorBinding.inflate(inflater, parent, false);
            return new TypingViewHolder(binding);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof UserViewHolder) {
            Message message = messageList.get(position);
            ((UserViewHolder) holder).bind(message, timeFormat, markwon);
        } else if (holder instanceof AssistantViewHolder) {
            Message message = messageList.get(position);
            ((AssistantViewHolder) holder).bind(message, timeFormat, markwon);
        }
    }

    @Override
    public int getItemCount() {
        return messageList.size() + (isTyping ? 1 : 0);
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        private final ItemMessageUserBinding binding;

        UserViewHolder(ItemMessageUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Message message, SimpleDateFormat timeFormat, Markwon markwon) {
            if (markwon != null) {
                markwon.setMarkdown(binding.tvMessageUser, message.getContent());
            } else {
                binding.tvMessageUser.setText(message.getContent());
            }
            if (message.getCreatedAt() > 0) {
                binding.tvTimeUser.setText(timeFormat.format(new Date(message.getCreatedAt())));
            } else {
                binding.tvTimeUser.setText("");
            }
        }
    }

    static class AssistantViewHolder extends RecyclerView.ViewHolder {
        private final ItemMessageAssistantBinding binding;

        AssistantViewHolder(ItemMessageAssistantBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Message message, SimpleDateFormat timeFormat, Markwon markwon) {
            if (markwon != null) {
                markwon.setMarkdown(binding.tvMessageAssistant, message.getContent());
            } else {
                binding.tvMessageAssistant.setText(message.getContent());
            }
            if (message.getCreatedAt() > 0) {
                binding.tvTimeAssistant.setText(timeFormat.format(new Date(message.getCreatedAt())));
            } else {
                binding.tvTimeAssistant.setText("");
            }
        }

        void updateContent(String content, Markwon markwon) {
            if (markwon != null) {
                markwon.setMarkdown(binding.tvMessageAssistant, content);
            } else {
                binding.tvMessageAssistant.setText(content);
            }
        }
    }

    static class TypingViewHolder extends RecyclerView.ViewHolder {
        TypingViewHolder(ItemTypingIndicatorBinding binding) {
            super(binding.getRoot());
        }
    }
}