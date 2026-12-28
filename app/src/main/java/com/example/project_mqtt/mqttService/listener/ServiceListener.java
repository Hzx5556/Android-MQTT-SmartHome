package com.example.project_mqtt.mqttService.listener;

import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.util.Log;

import com.example.project_mqtt.mqttService.MqttService;
import com.example.project_mqtt.mqttService.data.MsgData;

/*监听事件 */
public class ServiceListener implements ServiceConnection {
    @Override
    public void onServiceConnected(ComponentName name, IBinder iBinder) {
        MsgData.service = ((MqttService.CustomBinder) iBinder).getService();
        Log.d("MSG", "MQTT-Android服务建立完成");
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        MsgData.service.unbindService(this);
    }
}
