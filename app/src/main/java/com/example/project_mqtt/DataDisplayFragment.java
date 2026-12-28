package com.example.project_mqtt;

import android.content.pm.FeatureGroupInfo;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONException;
import org.json.JSONObject;

public class DataDisplayFragment extends Fragment {

    private static final String TAG = "DataDisplayFragment";

    //环境数据视图
    private TextView tempValue, humidityValue, lightValue;

    //照明系统视图
    private TextView Light_System_Volt, Light_System_Cur, Light_System_Power,Light_System_Energy;

    //风机系统视图
    private TextView Fan_System_Volt, Fan_System_Cur, Fan_System_Power,Fan_System_Energy;
    //宿舍用电系统视图
    private TextView dormitory_Volt, dormitory_Cur, dormitory_Power,dormitory_Energy;    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_data_display, container, false);
        initViews(view);
        return view;
    }

    private void initViews(View view) {
        //环境数据系统
        tempValue = view.findViewById(R.id.temp_value);
        humidityValue= view.findViewById(R.id.hum_value);
        lightValue = view.findViewById(R.id.light_value);
        //照明系统
        Light_System_Volt = view.findViewById(R.id.light_system_volt);
        Light_System_Cur=view.findViewById(R.id.light_system_cur);
        Light_System_Power =view.findViewById(R.id.light_system_pow);
        Light_System_Energy=view.findViewById(R.id.light_system_energy);
        //风机系统
        Fan_System_Volt = view.findViewById(R.id.fan_system_volt);
        Fan_System_Cur = view.findViewById(R.id.fan_system_cur);
        Fan_System_Power = view.findViewById(R.id.fan_system_power);
        Fan_System_Energy = view.findViewById(R.id.fan_system_energy);
        //宿舍用电
        dormitory_Volt = view.findViewById(R.id.dormitory_volt);
        dormitory_Cur = view.findViewById(R.id.dormitory_cur);
        dormitory_Power = view.findViewById(R.id.dormitory_power);
        dormitory_Energy = view.findViewById(R.id.dormitory_energy);


        Log.d(TAG, "数据展示界面视图初始化完成");
    }

    /**
     * 处理MQTT消息
     */
    public void handleMqttMessage(String topic, String message) {
        //Log.d(TAG, "处理数据展示消息  display: " + topic);
        Log.d(TAG,"收到的数据："+message);
        try{
            JSONObject jsonData = new JSONObject(message);
            requireActivity().runOnUiThread(()->{
                try {
                    updateUIWithData(jsonData);
                }catch ( JSONException e){
                    Log.e(TAG,"JSON解析失败: " + e.getMessage());
                }
            });
        }catch (JSONException e){
            Log.e(TAG,"JSON解析失败" + e.getMessage());
        }
    }
    private void updateUIWithData(JSONObject data) throws JSONException {
        // 环境数据系统
        if (data.has("temp")) {
            tempValue.setText(String.format("%.1f℃", data.getDouble("temp")));
        }
        if (data.has("humi")) {
            humidityValue.setText(String.format("%.1f%%", data.getDouble("humi")));
        }
        if (data.has("light")) {
            lightValue.setText(String.valueOf(data.getInt("light")));
        }

        // 照明系统 - 假设对应 volt_1, cur_1, pow_1, energy_1
        if (data.has("volt_1")) {
            Light_System_Volt.setText(String.format("%.1fV", data.getDouble("volt_1")));
        }
        if (data.has("cur_1")) {
            Light_System_Cur.setText(String.format("%.3fA", data.getDouble("cur_1")));
        }
        if (data.has("pow_1")) {
            Light_System_Power.setText(String.format("%.1fW", data.getDouble("pow_1")));
        }
        if (data.has("energy_1")) {
            Light_System_Energy.setText(String.format("%.1fkWh", data.getDouble("energy_1")));
        }

        // 风机系统 - 假设对应 volt_2, cur_2, pow_2, energy_2
        if (data.has("volt_2")) {
            Fan_System_Volt.setText(String.format("%.1fV", data.getDouble("volt_2")));
        }
        if (data.has("cur_2")) {
            Fan_System_Cur.setText(String.format("%.3fA", data.getDouble("cur_2")));
        }
        if (data.has("pow_2")) {
            Fan_System_Power.setText(String.format("%.1fW", data.getDouble("pow_2")));
        }
        if (data.has("energy_2")) {
            Fan_System_Energy.setText(String.format("%.1fkWh", data.getDouble("energy_2")));
        }

        // 宿舍用电 - 假设对应 volt_3, cur_3, pow_3, energy_3
        if (data.has("volt_3")) {
            dormitory_Volt.setText(String.format("%.1fV", data.getDouble("volt_3")));
        }
        if (data.has("cur_3")) {
            dormitory_Cur.setText(String.format("%.3fA", data.getDouble("cur_3")));
        }
        if (data.has("pow_3")) {
            dormitory_Power.setText(String.format("%.1fW", data.getDouble("pow_3")));
        }
        if (data.has("energy_3")) {
            dormitory_Energy.setText(String.format("%.1fkWh", data.getDouble("energy_3")));
        }

        Log.d(TAG, "UI更新完成");
    }

}