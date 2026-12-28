package com.example.project_mqtt;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";

    private TextView totalDevices, onlineDevices, offlineDevices;

    private MainActivity mainActivity;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 1. 加载布局，返回根 View（仅做加载，不处理控件）
        View rootView = inflater.inflate(R.layout.fragment_profile, container, false);
        Log.d(TAG, "个人中心界面视图初始化完成");
        return rootView; // 必须返回加载好的根 View
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainActivity = (MainActivity) getActivity();
        // 查找控件（用 onViewCreated 的参数 view，而非 getView()）
        initViews(view);
        // 绑定事件
        setupListeners();
    }

    private void initViews(View view) {
        // 设备统计
        totalDevices = view.findViewById(R.id.total_devices);
        onlineDevices = view.findViewById(R.id.online_devices);
        offlineDevices = view.findViewById(R.id.offline_devices);

        // 初始化设备统计
        updateDeviceStats(15, 15, 0);

        Log.d(TAG, "个人中心界面视图初始化完成");
    }

    private void setupListeners() {
        // 系统设置
        View menuSettings = getView().findViewById(R.id.menu_settings);
        if (menuSettings != null) {
            menuSettings.setOnClickListener(v -> {
                Log.d(TAG, "点击系统设置");
                // TODO: 跳转到系统设置页面
            });
        }

        // 关于我们
        View menuAbout = getView().findViewById(R.id.menu_about);
        if (menuAbout != null) {
            menuAbout.setOnClickListener(v -> {
                Log.d(TAG, "点击关于我们");
                // TODO: 显示关于我们对话框
            });
        }

        // 退出登录
        View menuLogout = getView().findViewById(R.id.menu_logout);
        if (menuLogout != null) {
            menuLogout.setOnClickListener(v -> {
                Log.d(TAG, "点击退出登录");
                logout();
            });
        }
    }

    /**
     * 更新设备统计信息
     */
    private void updateDeviceStats(int total, int online, int offline) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                totalDevices.setText(String.valueOf(total));
                onlineDevices.setText(String.valueOf(online));
                offlineDevices.setText(String.valueOf(offline));
            });
        }
    }

    /**
     * 退出登录
     */
    private void logout() {
        // 停止MQTT服务
        if (mainActivity != null && mainActivity.getMqttService() != null) {
            try {
                mainActivity.getMqttService().stopServer();
            } catch (Exception e) {
                Log.e(TAG, "停止服务错误: " + e.getMessage());
            }
        }

        // 跳转到登录页面
        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);

        Log.d(TAG, "用户退出登录");
    }

    /**
     * 处理MQTT消息
     */
    public void handleMqttMessage(String topic, String message) {
        Log.d(TAG, "处理个人中心消息: " + topic);

        // 这里可以处理设备连接状态的变化
        // 例如：当设备连接状态改变时，更新设备统计
    }
}