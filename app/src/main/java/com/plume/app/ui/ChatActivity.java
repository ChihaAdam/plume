package com.plume.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.plume.app.R;
import com.plume.app.databinding.ActivityChatBinding;
import com.plume.app.db.DBConnection;
import com.plume.app.model.Chat;
import com.plume.app.model.Message;
import com.plume.app.network.GroqApiHelper;

import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {

    public static final String EXTRA_CHAT_ID = "chat_id";

    private ActivityChatBinding binding;
    private DBConnection dbConnection;
    private GroqApiHelper groqApiHelper;

    private long currentChatId = -1;
    private final List<Message> messageList = new ArrayList<>();
    private MessageAdapter adapter;
    private boolean isStreaming = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        dbConnection = DBConnection.getInstance(this);
        groqApiHelper = new GroqApiHelper();

        setupToolbar();
        setupRecyclerView();

        binding.btnSend.setOnClickListener(v -> sendMessage());

        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_chat);
        binding.toolbar.setOnMenuItemClickListener(this::onMenuItemClick);
        updateNewChatButtonState();
    }

    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_new_chat) {
            startNewChat();
            return true;
        } else if (id == R.id.action_chat_list) {
            openChatList();
            return true;
        } else if (id == R.id.action_contact_dev) {
            contactDeveloper();
            return true;
        }
        return false;
    }

    private void setupRecyclerView() {
        adapter = new MessageAdapter(this, messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        binding.rvMessages.setLayoutManager(layoutManager);
        binding.rvMessages.setAdapter(adapter);
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.hasExtra(EXTRA_CHAT_ID)) {
            long chatId = intent.getLongExtra(EXTRA_CHAT_ID, -1);
            if (chatId != -1) {
                loadChat(chatId);
                return;
            }
        }
        startNewChat();
    }

    private void loadChat(long chatId) {
        currentChatId = chatId;
        Chat chat = dbConnection.getChatById(chatId);
        if (chat != null) {
            binding.toolbar.setTitle(chat.getTitle());
        } else {
            binding.toolbar.setTitle(getString(R.string.app_name));
        }

        messageList.clear();
        messageList.addAll(dbConnection.getMessagesForChat(chatId));
        adapter.notifyDataSetChanged();

        updateUIState();
        scrollToBottomImmediate();
    }

    private void startNewChat() {
        if (isStreaming) {
            return;
        }
        currentChatId = -1;
        binding.toolbar.setTitle(getString(R.string.app_name));
        messageList.clear();
        adapter.setTyping(false);
        adapter.notifyDataSetChanged();

        updateUIState();
    }

    private void sendMessage() {
        String text = binding.etInput.getText().toString().trim();
        if (text.isEmpty() || isStreaming) {
            return;
        }

        binding.etInput.setText("");

        if (currentChatId == -1) {
            currentChatId = dbConnection.createChat("New Chat");
        }

        long now = System.currentTimeMillis();
        Message userMessage = new Message(currentChatId, "user", text, now);
        long msgId = dbConnection.insertMessage(currentChatId, "user", text, now);
        userMessage.setId(msgId);

        messageList.add(userMessage);
        adapter.notifyItemInserted(messageList.size() - 1);
        updateUIState();
        scrollToBottomImmediate();

        startStreamingResponse();
    }

    private void startStreamingResponse() {
        isStreaming = true;
        updateNewChatButtonState();

        adapter.setTyping(true);
        scrollToBottomImmediate();

        List<Message> historyCopy = new ArrayList<>(messageList);

        final Message[] assistantMessageHolder = new Message[1];

        groqApiHelper.sendStreamRequest(historyCopy, new GroqApiHelper.StreamCallback() {
            @Override
            public void onStart() {
                adapter.setTyping(false);
                Message assistantMsg = new Message(currentChatId, "assistant", "", System.currentTimeMillis());
                assistantMessageHolder[0] = assistantMsg;
                messageList.add(assistantMsg);
                adapter.notifyItemInserted(messageList.size() - 1);
                scrollToBottomImmediate();
            }

            @Override
            public void onToken(String token) {
                if (assistantMessageHolder[0] != null) {
                    boolean isNearBottom = isNearBottom();
                    String newContent = assistantMessageHolder[0].getContent() + token;
                    int targetPosition = messageList.size() - 1;
                    adapter.updateAssistantMessage(binding.rvMessages, targetPosition, newContent);
                    if (isNearBottom) {
                        scrollToBottomImmediate();
                    }
                }
            }

            @Override
            public void onError(String error) {
                isStreaming = false;
                adapter.setTyping(false);
                Toast.makeText(ChatActivity.this, error, Toast.LENGTH_LONG).show();
                updateUIState();
            }

            @Override
            public void onComplete(String fullText) {
                isStreaming = false;
                adapter.setTyping(false);

                if (assistantMessageHolder[0] != null) {
                    assistantMessageHolder[0].setContent(fullText);
                    long id = dbConnection.insertMessage(currentChatId, "assistant", fullText, assistantMessageHolder[0].getCreatedAt());
                    assistantMessageHolder[0].setId(id);
                    adapter.notifyItemChanged(messageList.size() - 1);
                }

                updateUIState();
                checkAndGenerateTitle();
            }
        });
    }

    private void checkAndGenerateTitle() {
        if (currentChatId == -1) {
            return;
        }
        Chat chat = dbConnection.getChatById(currentChatId);
        if (chat != null && "New Chat".equals(chat.getTitle())) {
            groqApiHelper.generateChatTitle(new ArrayList<>(messageList), new GroqApiHelper.TitleCallback() {
                @Override
                public void onSuccess(String generatedTitle) {
                    if (generatedTitle != null && !generatedTitle.trim().isEmpty()) {
                        dbConnection.updateChatTitle(currentChatId, generatedTitle);
                        binding.toolbar.setTitle(generatedTitle);
                    }
                }

                @Override
                public void onError(String error) {
                }
            });
        }
    }

    private void updateUIState() {
        if (messageList.isEmpty() && !adapter.isTyping()) {
            binding.layoutEmptyState.setVisibility(View.VISIBLE);
            binding.rvMessages.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyState.setVisibility(View.GONE);
            binding.rvMessages.setVisibility(View.VISIBLE);
        }
        updateNewChatButtonState();
    }

    private void updateNewChatButtonState() {
        MenuItem newChatItem = binding.toolbar.getMenu().findItem(R.id.action_new_chat);
        if (newChatItem != null) {
            boolean hasUserMsg = false;
            boolean hasAssistantMsg = false;
            for (Message msg : messageList) {
                if ("user".equalsIgnoreCase(msg.getRole())) {
                    hasUserMsg = true;
                } else if ("assistant".equalsIgnoreCase(msg.getRole())) {
                    hasAssistantMsg = true;
                }
            }
            boolean canStartNew = hasUserMsg && hasAssistantMsg && !isStreaming;
            newChatItem.setEnabled(canStartNew);
        }
    }

    private boolean isNearBottom() {
        LinearLayoutManager layoutManager = (LinearLayoutManager) binding.rvMessages.getLayoutManager();
        if (layoutManager == null || adapter == null) {
            return true;
        }
        int lastVisible = layoutManager.findLastVisibleItemPosition();
        return lastVisible >= adapter.getItemCount() - 3;
    }

    private void scrollToBottomImmediate() {
        int totalItems = adapter.getItemCount();
        if (totalItems > 0) {
            binding.rvMessages.scrollToPosition(totalItems - 1);
        }
    }

    private void openChatList() {
        Intent intent = new Intent(this, ChatListActivity.class);
        startActivity(intent);
    }

    private void contactDeveloper() {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:chihaadam137@gmail.com"));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Plume feedback");
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_email_app, Toast.LENGTH_SHORT).show();
        }
    }
}