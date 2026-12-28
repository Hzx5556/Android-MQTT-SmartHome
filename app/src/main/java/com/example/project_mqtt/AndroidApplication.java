package com.example.project_mqtt;

import android.app.Application;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.util.Log;
import java.util.List;
import java.util.ArrayList;
import com.example.project_mqtt.mqttService.MqttService;
import com.example.project_mqtt.mqttService.listener.MqttListener;

public class AndroidApplication extends Application {
    private static AndroidApplication instance;
    private MqttService mqttService;
    private boolean isServiceBound = false;
    private List<ServiceConnectionCallback> connectionCallbacks = new ArrayList<>();

    public interface ServiceConnectionCallback {
        void onServiceConnected(MqttService service);
        void onServiceDisconnected();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        startMqttService();
    }

    public static AndroidApplication getInstance() {
        return instance;
    }

    private void startMqttService() {
        Intent serviceIntent = new Intent(this, MqttService.class);
        startService(serviceIntent);
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE);
        Log.d("MSG", "Application: 开始绑定MQTT服务");
    }

    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d("MSG", "Application: MQTT服务连接成功");
            MqttService.CustomBinder binder = (MqttService.CustomBinder) service;
            mqttService = binder.getService();
            isServiceBound = true;

            // 通知所有等待的服务连接回调
            for (ServiceConnectionCallback callback : connectionCallbacks) {
                callback.onServiceConnected(mqttService);
            }
            connectionCallbacks.clear();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.d("MSG", "Application: MQTT服务断开");
            isServiceBound = false;
            mqttService = null;

            // 通知所有回调服务已断开
            for (ServiceConnectionCallback callback : connectionCallbacks) {
                callback.onServiceDisconnected();
            }
        }
    };

    public MqttService getMqttService() {
        return mqttService;
    }

    public boolean isServiceBound() {
        return isServiceBound;
    }

    // 添加连接回调（用于处理异步绑定）
    public void addServiceConnectionCallback(ServiceConnectionCallback callback) {
        if (isServiceBound && mqttService != null) {
            callback.onServiceConnected(mqttService);
        } else {
            connectionCallbacks.add(callback);
        }
    }
}