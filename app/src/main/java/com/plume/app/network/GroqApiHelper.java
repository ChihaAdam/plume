package com.plume.app.network;

import android.os.Handler;
import android.os.Looper;

import com.plume.app.BuildConfig;
import com.plume.app.model.Message;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class GroqApiHelper {

    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final Handler mainHandler;

    public interface StreamCallback {
        void onStart();
        void onToken(String token);
        void onError(String error);
        void onComplete(String fullText);
    }

    public interface TitleCallback {
        void onSuccess(String title);
        void onError(String error);
    }

    public GroqApiHelper() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void sendStreamRequest(List<Message> history, StreamCallback callback) {
        try {
            JSONObject jsonPayload = new JSONObject();
            jsonPayload.put("model", BuildConfig.GROQ_MODEL);
            jsonPayload.put("stream", true);

            JSONArray messagesArray = new JSONArray();
            for (Message msg : history) {
                JSONObject msgObj = new JSONObject();
                msgObj.put("role", msg.getRole());
                msgObj.put("content", msg.getContent());
                messagesArray.put(msgObj);
            }
            jsonPayload.put("messages", messagesArray);

            RequestBody body = RequestBody.create(jsonPayload.toString(), JSON_MEDIA_TYPE);
            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + BuildConfig.GROQ_API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    mainHandler.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Network error"));
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        String errBody = "";
                        if (response.body() != null) {
                            errBody = response.body().string();
                        }
                        String finalErr = "API Error " + response.code() + ": " + errBody;
                        mainHandler.post(() -> callback.onError(finalErr));
                        return;
                    }

                    ResponseBody responseBody = response.body();
                    if (responseBody == null) {
                        mainHandler.post(() -> callback.onError("Empty response body"));
                        return;
                    }

                    BufferedReader reader = new BufferedReader(new InputStreamReader(responseBody.byteStream()));
                    StringBuilder fullTextBuilder = new StringBuilder();
                    boolean hasStarted = false;
                    String line;

                    try {
                        while ((line = reader.readLine()) != null) {
                            line = line.trim();
                            if (line.isEmpty() || line.startsWith(":")) {
                                continue;
                            }
                            if (line.startsWith("data: ")) {
                                String dataStr = line.substring(6).trim();
                                if ("[DONE]".equals(dataStr)) {
                                    break;
                                }
                                try {
                                    JSONObject json = new JSONObject(dataStr);
                                    JSONArray choices = json.optJSONArray("choices");
                                    if (choices != null && choices.length() > 0) {
                                        JSONObject choice = choices.getJSONObject(0);
                                        JSONObject delta = choice.optJSONObject("delta");
                                        if (delta != null && delta.has("content")) {
                                            String content = delta.getString("content");
                                            if (!hasStarted) {
                                                hasStarted = true;
                                                mainHandler.post(callback::onStart);
                                            }
                                            fullTextBuilder.append(content);
                                            mainHandler.post(() -> callback.onToken(content));
                                        }
                                    }
                                } catch (Exception e) {
                                }
                            }
                        }
                        String result = fullTextBuilder.toString();
                        mainHandler.post(() -> callback.onComplete(result));
                    } catch (IOException e) {
                        mainHandler.post(() -> callback.onError(e.getMessage()));
                    } finally {
                        reader.close();
                    }
                }
            });
        } catch (Exception e) {
            mainHandler.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Request setup error"));
        }
    }

    public void generateChatTitle(List<Message> history, TitleCallback callback) {
        try {
            JSONObject jsonPayload = new JSONObject();
            jsonPayload.put("model", BuildConfig.GROQ_MODEL);
            jsonPayload.put("stream", false);

            JSONArray messagesArray = new JSONArray();
            for (Message msg : history) {
                JSONObject msgObj = new JSONObject();
                msgObj.put("role", msg.getRole());
                msgObj.put("content", msg.getContent());
                messagesArray.put(msgObj);
            }

            JSONObject systemPrompt = new JSONObject();
            systemPrompt.put("role", "user");
            systemPrompt.put("content", "Generate a concise title for this conversation in 5 words or less. Do not use quotes, punctuation, or markdown. Output only the title.");
            messagesArray.put(systemPrompt);

            jsonPayload.put("messages", messagesArray);

            RequestBody body = RequestBody.create(jsonPayload.toString(), JSON_MEDIA_TYPE);
            Request request = new Request.Builder()
                    .url(API_URL)
                    .addHeader("Authorization", "Bearer " + BuildConfig.GROQ_API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    mainHandler.post(() -> callback.onError(e.getMessage()));
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        mainHandler.post(() -> callback.onError("Title generation failed: " + response.code()));
                        return;
                    }
                    ResponseBody responseBody = response.body();
                    if (responseBody == null) {
                        mainHandler.post(() -> callback.onError("Empty title response"));
                        return;
                    }

                    try {
                        String respString = responseBody.string();
                        JSONObject json = new JSONObject(respString);
                        JSONArray choices = json.getJSONArray("choices");
                        if (choices.length() > 0) {
                            JSONObject messageObj = choices.getJSONObject(0).getJSONObject("message");
                            String rawTitle = messageObj.getString("content").trim();
                            String cleanTitle = rawTitle.replaceAll("^[\"']|[\"']$", "").replaceAll("[.\\!\\?]+$", "").trim();
                            if (cleanTitle.length() > 30) {
                                cleanTitle = cleanTitle.substring(0, 30).trim();
                            }
                            String finalTitle = cleanTitle;
                            mainHandler.post(() -> callback.onSuccess(finalTitle));
                        } else {
                            mainHandler.post(() -> callback.onError("No title generated"));
                        }
                    } catch (Exception e) {
                        mainHandler.post(() -> callback.onError(e.getMessage()));
                    }
                }
            });
        } catch (Exception e) {
            mainHandler.post(() -> callback.onError(e.getMessage()));
        }
    }
}