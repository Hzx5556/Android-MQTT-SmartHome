package com.example.project_mqtt.utils;

import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;

public class OkHttpManager {
    private static final String TAG = "OkHttpManager";

    private static OkHttpManager instance;
    private OkHttpClient okHttpClient;

    public static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public interface HttpCallback {
        void onSuccess(String response);
        void onError(String errorMessage);
    }

    private OkHttpManager() {
        setupOkHttpClient();
    }

    public static synchronized OkHttpManager getInstance() {
        if (instance == null) {
            instance = new OkHttpManager();
        }
        return instance;
    }

    private void setupOkHttpClient() {
        // 创建日志拦截器
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

        // 创建OkHttpClient
        okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(loggingInterceptor)
                .build();
    }

    /**
     * 发送单向RPC命令（不需要响应）
     */
    public void sendOneWayRpcCommand(String baseUrl, String deviceId, String token,
                                     String method, JSONObject params, HttpCallback callback) {
        String url = baseUrl + "/api/plugins/rpc/oneway/" + deviceId;

        try {
            JSONObject rpcRequest = new JSONObject();
            rpcRequest.put("method", method);
            rpcRequest.put("params", params);

            RequestBody body = RequestBody.create(rpcRequest.toString(), JSON);

            Request request = new Request.Builder()
                    .url(url)
                    .header("X-Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json")
                    .post(body)
                    .build();

            okHttpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    String errorMsg = "单向RPC命令发送失败: " + e.getMessage();
                    Log.e(TAG, errorMsg);
                    if (callback != null) {
                        callback.onError(errorMsg);
                    }
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        Log.d(TAG, "单向RPC命令发送成功");
                        if (callback != null) {
                            callback.onSuccess("success");
                        }
                    } else {
                        String errorMsg = "单向RPC命令发送失败: " + response.code() + " - " + response.message();
                        Log.e(TAG, errorMsg);
                        if (callback != null) {
                            callback.onError(errorMsg);
                        }
                    }
                }
            });

        } catch (JSONException e) {
            String errorMsg = "构建单向RPC请求JSON错误: " + e.getMessage();
            Log.e(TAG, errorMsg);
            if (callback != null) {
                callback.onError(errorMsg);
            }
        }
    }

    /**
     * 获取JWT Token
     */
    public void getJwtToken(String baseUrl, String username, String password, HttpCallback callback) {
        String url = baseUrl + "/api/auth/login";

        try {
            JSONObject loginData = new JSONObject();
            loginData.put("username", username);
            loginData.put("password", password);

            RequestBody body = RequestBody.create(loginData.toString(), JSON);

            Request request = new Request.Builder()
                    .url(url)
                    .header("Content-Type", "application/json")
                    .post(body)
                    .build();

            okHttpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    String errorMsg = "获取Token失败(网络): " + e.getMessage() + " | URL: " + call.request().url();
                    Log.e(TAG, errorMsg);
                    if (callback != null) {
                        callback.onError(errorMsg);
                    }
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful() && response.body() != null) {
                        try {
                            String responseBody = response.body().string();
                            JSONObject jsonResponse = new JSONObject(responseBody);
                            String token = jsonResponse.getString("token");

                            Log.d(TAG, "获取Token成功");
                            if (callback != null) {
                                callback.onSuccess(token);
                            }
                        } catch (JSONException e) {
                            String errorMsg = "解析Token响应失败: " + e.getMessage();
                            Log.e(TAG, errorMsg);
                            if (callback != null) {
                                callback.onError(errorMsg);
                            }
                        }
                    } else {
                        String responseDetail = "";
                        try {
                            if (response.body() != null) {
                                responseDetail = response.body().string();
                            }
                        } catch (IOException ignored) {}
                        String errorMsg = "获取Token失败: " + response.code() + " - " + response.message()
                                + (responseDetail.isEmpty() ? "" : " [" + responseDetail + "]");
                        Log.e(TAG, errorMsg);
                        if (callback != null) {
                            callback.onError(errorMsg);
                        }
                    }
                }
            });

        } catch (JSONException e) {
            String errorMsg = "构建登录请求JSON错误: " + e.getMessage();
            Log.e(TAG, errorMsg);
            if (callback != null) {
                callback.onError(errorMsg);
            }
        }
    }

    public OkHttpClient getOkHttpClient() {
        return okHttpClient;
    }

    /**
     * 检测服务器 IP 和端口是否可达（TCP 连接测试）
     * 在后台线程调用
     * @return 可达返回 null，不可达返回错误描述
     */
    public String checkServerReachable(String host, int port, int timeoutMs) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            socket.close();
            return null; // 可达，无错误
        } catch (IOException e) {
            return "无法连接到服务器 " + host + ":" + port + "（" + e.getMessage() + "）";
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }
}