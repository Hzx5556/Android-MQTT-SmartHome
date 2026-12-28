package com.example.project_mqtt.mqttService;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

import info.mqtt.android.service.Ack;
import info.mqtt.android.service.MqttAndroidClient;
import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import java.util.List;

/**
 * MQTT服务器
 */
public class MqttService extends Service {

    //当前的上下文Intent
    private Intent intent;
    //MQTT连接类
    private MqttAndroidClient client;
    private MqttConnectOptions conOpt;
    //链接监听状态
    private onMqttStateLisrener lisrener;

    //配置信息,该信息从MqttManage类导入
    protected String ip = "";
    protected String port = "";
    protected String userName = "";
    protected String passWord = "";
    protected String clientId = "";

    /**
     * 创建
     */
    @Override
    public void onCreate() {
        super.onCreate();
    }

    @Override
    public IBinder onBind(Intent intent) {
        this.intent = intent;
        Log.e(getClass().getName(), "服务开启绑定");
        return new CustomBinder();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        return super.onUnbind(intent);
    }

    /**
     * 销毁
     */
    @Override
    public void onDestroy() {
        stopSelf();
        try {
            if (client != null) {
                client.unregisterResources();
                Thread.sleep(300);
                client.disconnect();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        super.onDestroy();
        Log.e("MSG", "MQTT关闭服务");
    }

    /**
     * MQTT链接状态和数据监听器
     */
    public void setLisrener(onMqttStateLisrener lisrener) {
        this.lisrener = lisrener;
    }

    /**
     * MQTT获取监听器
     */
    public onMqttStateLisrener getLisrener() {
        return lisrener;
    }

    /**
     * 停止服务
     */
    public void stopServer() {
        stopService(intent);
    }

    /**
     * 设置链接信息
     */
    public void setConnectMsg(String ip, String port, String userName, String passWord, String clientId) {
        this.ip = ip;
        this.port = port;
        this.userName = userName;
        this.passWord = passWord;
        this.clientId = clientId;
    }

    /**
     * 获取MQTT链接对象
     */
    public MqttAndroidClient getClient() {
        return client;
    }

    /**
     * 执行MQTT配置和链接
     */
    public void connectMqtt() {
        // 服务器地址（协议+地址+端口号）
        String uri = "tcp://" + ip + ":" + port;
        client = new MqttAndroidClient(getApplicationContext(), uri, clientId, Ack.AUTO_ACK);
        // 设置MQTT监听并且接受消息
        client.setCallback(new MqttDataListener());
        conOpt = new MqttConnectOptions();
        // 清除缓存
        conOpt.setCleanSession(true);
        // 设置超时时间，单位：秒
        conOpt.setConnectionTimeout(2);
        // 心跳包发送间隔，单位：秒
        conOpt.setKeepAliveInterval(20);
        // 用户名
        conOpt.setUserName(userName);
        // 密码
        conOpt.setPassword(passWord.toCharArray());     //将字符串转换为字符串数组
        if (!client.isConnected() && isConnectIsNormal()) {
            //链接并设置监听器
            client.connect(conOpt, null, new MqttConnectListener());
        }

    }

    /**
     * 订阅多个主题
     *
     * @param topics 主题列表
     * @param qos    质量服务等级
     */
    public void subscribeMultipleTopics(List<String> topics, int qos) {
        if (topics == null || topics.isEmpty()) {
            Log.e("MSG", "订阅的信息为空");
            return;
        }
        for (String topic : topics) {
            client.subscribe(topic, qos, null, new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken asyncActionToken) {
                    Log.d("MSG", "订阅成功: " + asyncActionToken.getTopics()[0]);
                }

                @Override
                public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
                    Log.e("MSG", "订阅失败: " + asyncActionToken.getTopics()[0] + ", Error: " + exception.getMessage());
                }
            });
        }
    }

    /**
     * 推送信息
     */
    public void publish(String msg, String topic) {
        Log.d("MSG", "发送数据:" + msg + "  发到:" + topic);
        Integer qos = 0;
        Boolean retained = false;
        if (client != null) {
            client.publish(topic, msg.getBytes(), qos.intValue(), retained.booleanValue());
        }
    }

    /**
     * 推送信息
     */
    public void publish(byte[] bytes, String topic) {
        Integer qos = 0;
        Boolean retained = false;
        if (client != null) {
            client.publish(topic, bytes, qos.intValue(), retained.booleanValue());
        }
    }

    /**
     * 判断网络是否连接
     */
    private boolean isConnectIsNormal() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo info = connectivityManager.getActiveNetworkInfo();
        if (info != null && info.isAvailable()) {
            String name = info.getTypeName();
            Log.i("TAG", "MQTT-当前网络类型：" + name);
            return true;
        } else {
            Log.i("TAG", "MQTT-没有可用网络");
            return false;
        }
    }


    /**
     * Binder
     */
    public class CustomBinder extends Binder {
        public MqttService getService() {
            return MqttService.this;
        }
    }

    /**
     * MQTT链接状态监听
     */
    public class MqttConnectListener implements IMqttActionListener {

        @Override
        public void onSuccess(IMqttToken iMqttToken) {
            if (lisrener != null) {
                lisrener.onSuccess();
            }
        }

        @Override
        public void onFailure(IMqttToken iMqttToken, Throwable throwable) {
            if (lisrener != null) {
                lisrener.onFail();
                throwable.printStackTrace();
            }
        }
    }

    /**
     * MQTT数据返回监听器
     */
    public class MqttDataListener implements MqttCallback {

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            String data = new String(message.getPayload());
            if (lisrener != null) {
                lisrener.onData(topic, data);
            }
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken arg0) {

        }

        @Override
        public void connectionLost(Throwable arg0) {

        }
    }

    /**
     * Mqtt链接状态和数据返回监听
     */
    public interface onMqttStateLisrener {
        void onSuccess();

        void onFail();

        void onData(String topic, String data);
    }
}
