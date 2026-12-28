package com.example.project_mqtt;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import org.json.JSONException;
import org.json.JSONObject;
import com.example.project_mqtt.utils.OkHttpManager;
import com.example.project_mqtt.mqttService.data.MsgData;

import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DeviceControlFragment extends Fragment {

    private static final String TAG = "DeviceControlFragment";
    // -------------------------- HTTP RPC 配置 --------------------------

    private static final String GATEWAY_DEVICE_ID = "YOUR_GATEWAY_DEVICE_ID"; // 网关设备 ID，运行时按实际 ThingsBoard 设备填写
    private static String JWT_TOKEN = "";
    // ------------------------------------------------------------------

    /**
     * 动态获取 ThingsBoard 服务器地址（每次调用读最新配置）
     */
    private String getTbUrl() {
        return "http://" + MsgData.cloudIp + ":" + MsgData.tbHttpPort;
    }

    // 灯光开关
    private SwitchMaterial light1Switch, light2Switch, light3Switch;
    // 风扇开关
    //private SwitchMaterial fan1Switch, fan2Switch, fan3Switch;

    private Button shan1Switch,shan2Switch,shan3Switch,shan4Switch;
    // 控制按钮
    private MaterialButton btnAllOn, btnAllOff;

    private MainActivity mainActivity;
    private OkHttpManager okHttpManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_device_control, container, false);
        initViews(view);
        setupListeners();
        setupOkHttp();
        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mainActivity = (MainActivity) getActivity();
    }

    private void initViews(View view) {
        // 灯光开关
        light1Switch = view.findViewById(R.id.light_1_switch);
        light2Switch = view.findViewById(R.id.light_2_switch);
        light3Switch = view.findViewById(R.id.light_3_switch);

        shan1Switch = view.findViewById(R.id.shan_1_switch_button);
        shan2Switch = view.findViewById(R.id.shan_2_switch_button);
        shan3Switch = view.findViewById(R.id.shan_3_switch_button);
        shan4Switch = view.findViewById(R.id.shan_4_switch_button);

        // 控制按钮
        btnAllOn = view.findViewById(R.id.btn_all_on);
        btnAllOff = view.findViewById(R.id.btn_all_off);

        Log.d(TAG, "设备控制界面视图初始化完成");
    }

    private void setupOkHttp(){
        okHttpManager = OkHttpManager.getInstance();
        Log.d(TAG,"OkHttp管理器初始化完成");

        // 先做网络自检，再获取Token
        checkServerAndLogin();
    }

    /**
     * 网络自检 + 登录
     */
    private void checkServerAndLogin() {
        final String host = MsgData.cloudIp;
        final int port;
        try {
            port = Integer.parseInt(MsgData.tbHttpPort);
        } catch (NumberFormatException e) {
            showErrorDialog("配置错误", "HTTP端口配置无效: " + MsgData.tbHttpPort);
            return;
        }

        // 后台线程做连通性检测，避免阻塞 UI
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            final String reachableError = okHttpManager.checkServerReachable(host, port, 5000);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (reachableError != null) {
                    // 网络不通
                    showErrorDialog(
                        "网络连接失败",
                        "无法连接到服务器：\nhttp://" + host + ":" + port + "\n\n" + reachableError +
                        "\n\n可能原因：\n1. 手机和服务器不在同一WiFi\n2. 服务器IP/端口填错\n3. WiFi开启了AP隔离\n4. 服务器没开机或防火墙拦截"
                    );
                } else {
                    // 网络通，尝试登录获取Token
                    Log.d(TAG, "服务器可达，开始获取Token");
                    getNewToken(MsgData.tbUserName, MsgData.tbPass);
                }
            });
        });
        executor.shutdown();
    }

    /**
     * 弹出错误详情对话框
     */
    private void showErrorDialog(String title, String message) {
        if (getContext() == null) return;
        try {
            new AlertDialog.Builder(getContext())
                    .setTitle(title)
                    .setMessage(message)
                    .setPositiveButton("知道了", null)
                    .setCancelable(false)
                    .show();
        } catch (Exception e) {
            Log.e(TAG, "弹窗失败: " + e.getMessage());
        }
    }

    /**
     * 判断Token是否可用，为空则重新获取一次
     */
    private boolean isTokenReady() {
        if (JWT_TOKEN == null || JWT_TOKEN.isEmpty()) {
            Log.w(TAG, "Token为空，尝试重新获取");
            getNewToken(MsgData.tbUserName, MsgData.tbPass);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(), "正在登录服务器，请稍后重试", Toast.LENGTH_SHORT).show()
                );
            }
            return false;
        }
        return true;
    }

    private void setupListeners() {
        // 灯光开关监听 - 使用HTTP RPC发送，但保留MQTT监听
        setupSwitchListener(light1Switch, "deng_1");
        setupSwitchListener(light2Switch, "deng_2");
        setupSwitchListener(light3Switch, "deng_3");

        // 风扇按钮监听 - 只需要发送命令，不需要状态管理
        setupFanButtonListener(shan1Switch, "shan_1", true);
        setupFanButtonListener(shan2Switch, "shan_2", true);
        setupFanButtonListener(shan3Switch, "shan_3", true);
        setupFanButtonListener(shan4Switch, "shan_4", false);

        // 批量控制按钮
        btnAllOn.setOnClickListener(v -> controlAllDevices(true));
        btnAllOff.setOnClickListener(v -> controlAllDevices(false));
    }

    /**
     * 设置风扇按钮监听器 - 只需要在按下时发送命令
     */
    private void setupFanButtonListener(Button button, String deviceId, boolean state) {
        button.setOnClickListener(v -> {
            sendFanControlCommand(deviceId, state);
        });
    }

    /**
     * 发送风扇控制命令 - 简化的版本，只发送命令不处理状态
     */
    private void sendFanControlCommand(String deviceId, boolean state) {
        if (!isTokenReady()) {
            return;
        }
        try {
            JSONObject params = new JSONObject();
            params.put("tag", deviceId);
            params.put("value", state);

            okHttpManager.sendOneWayRpcCommand(
                    getTbUrl(),
                    GATEWAY_DEVICE_ID,
                    JWT_TOKEN,
                    "setValue",
                    params,
                    new OkHttpManager.HttpCallback() {
                        @Override
                        public void onSuccess(String response) {
                            Log.d(TAG, "风扇控制命令发送成功: " + deviceId + " -> " + state);
                        }

                        @Override
                        public void onError(String errorMessage) {
                            Log.e(TAG, "风扇控制命令发送失败: " + deviceId + ", 错误: " + errorMessage);
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() ->
                                        Toast.makeText(getContext(), "控制失败: " + errorMessage, Toast.LENGTH_SHORT).show()
                                );
                            }
                        }
                    });

            Log.d(TAG, "发送风扇控制命令: " + deviceId + " -> " + state);

        } catch (JSONException e) {
            Log.e(TAG, "构建风扇控制命令JSON错误: " + e.getMessage());
        }
    }
    /**
     * 设置开关监听器 - 使用HTTP发送但保留MQTT监听功能
     */
    private void setupSwitchListener(SwitchMaterial switchView, String deviceId) {
        switchView.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                sendHttpControlCommand(deviceId, isChecked, switchView);
            }
        });
    }

    /**
     * 发送HTTP控制命令到Thingsboard
     */
    private void sendHttpControlCommand(String deviceId, boolean state, SwitchMaterial switchView) {
        if (!isTokenReady()) {
            return;
        }
        try {
            JSONObject params = new JSONObject();
            params.put("tag", deviceId);
            params.put("value", state);
            //params.put("timestamp", System.currentTimeMillis());

            okHttpManager.sendOneWayRpcCommand(
                    getTbUrl(),
                    GATEWAY_DEVICE_ID,
                    JWT_TOKEN,
                    "setValue",
                    params,
                    new OkHttpManager.HttpCallback() {
                        @Override
                        public void onSuccess(String response) {
                            Log.d(TAG, "HTTP控制命令发送成功: " + deviceId + " -> " + state);
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    if (mainActivity != null) {
                                       //mainActivity.showToast(deviceId + " " + (state ? "开启" : "关闭"));
                                    }
                                });
                            }
                        }

                        @Override
                        public void onError(String errorMessage) {
                            Log.e(TAG, "HTTP控制命令发送失败: " + deviceId + ", 错误: " + errorMessage);
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    // 恢复开关到之前的状态（因为控制失败）
                                    switchView.setOnCheckedChangeListener(null);
                                    switchView.setChecked(!state); // 恢复到之前的状态
                                    setupSwitchListener(switchView, deviceId);

                                    if (mainActivity != null) {
                                        //mainActivity.showToast("控制失败: " + errorMessage);
                                    }
                                });
                            }
                        }
                    });

            Log.d(TAG, "发送HTTP控制命令: " + deviceId + " -> " + state);

        } catch (JSONException e) {
            Log.e(TAG, "构建控制命令JSON错误: " + e.getMessage());
        }
    }

    /**
     * 获取新的JWT Token
     */
    private void getNewToken(String username, String password) {
        okHttpManager.getJwtToken(
                getTbUrl(),
                username,
                password,
                new OkHttpManager.HttpCallback() {
                    @Override
                    public void onSuccess(String token) {
                        Log.d(TAG, "获取Token成功");
                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), "Token获取成功", Toast.LENGTH_SHORT).show()
                            );
                        }
                        JWT_TOKEN = token; // 更新Token
                        // 可以保存到SharedPreferences
                    }

                    @Override
                    public void onError(String errorMessage) {
                        Log.e(TAG, "获取Token失败: " + errorMessage);
                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                String advice;
                                if (errorMessage.contains("401") || errorMessage.contains("Unauthorized")) {
                                    advice = "\n\n原因：账号或密码错误。\n请在「信息配置」里核对 ThingsBoard 账号密码。";
                                } else if (errorMessage.contains("404")) {
                                    advice = "\n\n原因：接口路径错误(404)。\n请确认服务器端口是否为 8080。";
                                } else if (errorMessage.contains("网络") || errorMessage.contains("timeout") || errorMessage.contains("connect")) {
                                    advice = "\n\n原因：网络连接失败。\n请确认手机与服务器在同一WiFi，且服务器已开机。";
                                } else {
                                    advice = "";
                                }
                                showErrorDialog("Token 获取失败",
                                        "错误信息：" + errorMessage + advice +
                                        "\n\n服务器地址：http://" + MsgData.cloudIp + ":" + MsgData.tbHttpPort +
                                        "\n账号：" + MsgData.tbUserName);
                            });
                        }
                    }
                });
    }

    /**
     * 批量控制设备
     */
    private void controlAllDevices(boolean turnOn) {
        // 批量发送所有设备的控制命令
        String[] lightDevices = {"deng_4"};


        // 控制所有灯光
        for (String device : lightDevices) {
            sendBatchControlCommand(device, turnOn);
        }



        // 更新UI状态
        updateAllSwitchesState(turnOn);

        Log.d(TAG, "批量控制设备: " + (turnOn ? "全部开启" : "全部关闭"));
    }

    /**
     * 批量控制命令（不处理UI状态恢复）
     */
    private void sendBatchControlCommand(String deviceId, boolean state) {
        if (!isTokenReady()) {
            return;
        }
        try {
            JSONObject params = new JSONObject();
            params.put("tag", deviceId);
            params.put("value", state);
            //params.put("timestamp", System.currentTimeMillis());

            okHttpManager.sendOneWayRpcCommand(
                    getTbUrl(),
                    GATEWAY_DEVICE_ID,
                    JWT_TOKEN,
                    "setValue",
                    params,
                    new OkHttpManager.HttpCallback() {
                        @Override
                        public void onSuccess(String response) {
                            Log.d(TAG, "批量控制命令发送成功: " + deviceId + " -> " + state);
                        }

                        @Override
                        public void onError(String errorMessage) {
                            Log.e(TAG, "批量控制命令发送失败: " + deviceId + ", 错误: " + errorMessage);
                        }
                    });

        } catch (JSONException e) {
            Log.e(TAG, "构建批量控制命令JSON错误: " + e.getMessage());
        }
    }

    /**
     * 更新所有开关状态（不触发RPC调用）
     */
    private void updateAllSwitchesState(boolean state) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                // 移除所有监听器
                removeAllSwitchListeners();

                // 设置所有开关状态
                light1Switch.setChecked(state);
                light2Switch.setChecked(state);
                light3Switch.setChecked(state);


                // 重新设置监听器
                setupAllSwitchListeners();
            });
        }
    }

    /**
     * 移除所有开关监听器
     */
    private void removeAllSwitchListeners() {
        light1Switch.setOnCheckedChangeListener(null);
        light2Switch.setOnCheckedChangeListener(null);
        light3Switch.setOnCheckedChangeListener(null);

    }

    /**
     * 设置所有开关监听器
     */
    private void setupAllSwitchListeners() {
        setupSwitchListener(light1Switch, "deng_1");
        setupSwitchListener(light2Switch, "deng_2");
        setupSwitchListener(light3Switch, "deng_3");

    }

    /**
     * 处理MQTT消息 - 保留此功能用于接收设备状态更新
     */
    public void handleMqttMessage(String topic, String message) {
        //Log.d(TAG, "处理设备控制消息: " + topic);
        Log.d(TAG,"设备信息"+message);
        //设备信息{"deng_1":"true","deng_2":"true","deng_3":"true","shan_1":"true","shan_2":"true","shan_3":"true"}
        // 这里可以处理设备状态的反馈消息
        // 例如：当设备状态改变时，更新开关状态
        try {
            JSONObject json = new JSONObject(message);
            get_device_json(json);
        } catch (JSONException e) {
            Log.e(TAG, "解析设备状态消息错误: " + e.getMessage());
        }
    }

    //当你需要表示 “一个未知类型的对象” 时，永远用 Object，而不是 Objects
    private void get_device_json(JSONObject data) throws JSONException {
        Iterator<String> keys = data.keys();
        while(keys.hasNext()){
            String deviceId = keys.next();
            Object value = data.get(deviceId);
            boolean state = false;
            if(value instanceof Boolean){
                state = (Boolean)value;
            }else if(value instanceof String){
                String strValue = (String) value;
                state = "true".equalsIgnoreCase(strValue) || "1".equals(strValue);
            }else if (value instanceof Number) {
                state = ((Number) value).intValue() == 1;
            }
            Log.d(TAG, "设备 " + deviceId + " 状态: " + state);
            updateDeviceStatus(deviceId,state);
        }

    }
    /**
     * 更新设备状态 - 保留此功能用于MQTT消息更新UI
     */
    private void updateDeviceStatus(String deviceId, boolean state) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                SwitchMaterial targetSwitch = getSwitchByDeviceId(deviceId);
                if (targetSwitch != null) {
                    // 移除监听器避免循环触发
                    targetSwitch.setOnCheckedChangeListener(null);
                    targetSwitch.setChecked(state);
                    // 重新设置监听器
                    setupSwitchListener(targetSwitch, deviceId);

                    Log.d(TAG, "更新设备状态: " + deviceId + " -> " + state);
                }
            });
        }
    }

    /**
     * 根据设备ID获取对应的Switch
     */
    private SwitchMaterial getSwitchByDeviceId(String deviceId) {
        switch (deviceId) {
            case "deng_1":
                return light1Switch;
            case "deng_2":
                return light2Switch;
            case "deng_3":
                return light3Switch;

            default:
                return null;
        }
    }
}