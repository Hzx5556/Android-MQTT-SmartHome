package com.example.project_mqtt.mqttService.listener;

import android.app.Activity;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import java.util.Arrays;

import com.example.project_mqtt.mqttService.data.MsgData;
import com.example.project_mqtt.mqttService.MqttService;
import com.example.project_mqtt.AndroidApplication;
import com.example.project_mqtt.MainActivity;
public class MqttListener implements MqttService.onMqttStateLisrener {
    private Activity ac;

    public MqttListener(Activity ac) {
        this.ac = ac;
    }

    @Override
    public void onSuccess() {
        Log.e("MSG", "MQTT登录成功");
        ac.runOnUiThread(() -> {
            Toast.makeText(ac, "MQTT登录成功！", Toast.LENGTH_SHORT).show();

            // 订阅主题
            AndroidApplication app = (AndroidApplication) ac.getApplication();
            if (app.isServiceBound()) {
                MqttService service = app.getMqttService();
                service.subscribeMultipleTopics(Arrays.asList(MsgData.t1, MsgData.t2), 1);
            }

            // 跳转到主界面
            Intent intent = new Intent(ac, MainActivity.class);
            ac.startActivity(intent);
            ac.finish();
        });
    }

    @Override
    public void onFail() {
        Log.e("MSG", "MQTT链接失败");
        ac.runOnUiThread(() -> {
            Toast.makeText(ac, "MQTT链接失败！", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onData(String topic, String msg) {
        Log.e("MSG", "MQTT-订阅信息:" + topic);
        Log.e("MSG", "MQTT-收到数据:" + msg);

        // 处理接收到的数据
//        handleIncomingMessage(topic, msg);
    }

//    private void handleIncomingMessage(String topic, String msg) {
//        // 根据不同的主题处理消息
//        try {
//            JSONObject json = new JSONObject(msg);
//            // 解析和处理消息逻辑
//        } catch (JSONException e) {
//            Log.e("MSG", "JSON解析错误: " + e.getMessage());
//        }
//    }
}

