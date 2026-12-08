package com.plume.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.plume.app.R;
import com.plume.app.databinding.ActivityChatListBinding;
import com.plume.app.db.DBConnection;
import com.plume.app.model.Chat;

import java.util.ArrayList;
import java.util.List;

public class ChatListActivity extends AppCompatActivity {

    private ActivityChatListBinding binding;
    private DBConnection dbConnection;
    private final List<Chat> chatList = new ArrayList<>();
    private ChatListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbConnection = DBConnection.getInstance(this);

        setupToolbar();
        setupRecyclerView();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadChats();
    }

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new ChatListAdapter(chatList, this::openChat, this::confirmDeleteChat);
        binding.rvChats.setLayoutManager(new LinearLayoutManager(this));
        binding.rvChats.setAdapter(adapter);
    }

    private void loadChats() {
        chatList.clear();
        chatList.addAll(dbConnection.getAllChats());
        adapter.notifyDataSetChanged();

        if (chatList.isEmpty()) {
            binding.tvEmptyChats.setVisibility(View.VISIBLE);
            binding.rvChats.setVisibility(View.GONE);
        } else {
            binding.tvEmptyChats.setVisibility(View.GONE);
            binding.rvChats.setVisibility(View.VISIBLE);
        }
    }

    private void openChat(Chat chat) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_CHAT_ID, chat.getId());
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void confirmDeleteChat(Chat chat) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_chat)
                .setMessage(R.string.delete_chat_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    dbConnection.deleteChat(chat.getId());
                    loadChats();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}