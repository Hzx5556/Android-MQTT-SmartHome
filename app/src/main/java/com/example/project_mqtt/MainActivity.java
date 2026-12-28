package com.example.project_mqtt;

import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.project_mqtt.mqttService.MqttService;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // Fragment tags
    private static final String TAG_DATA_DISPLAY = "data_display";
    private static final String TAG_DEVICE_CONTROL = "device_control";
    private static final String TAG_PROFILE = "profile";

    // Fragments
    private DataDisplayFragment dataDisplayFragment;
    private DeviceControlFragment deviceControlFragment;
    private ProfileFragment profileFragment;

    // Service
    private MqttService mqttService;

    // Current fragment tag
    private String currentFragmentTag = TAG_DATA_DISPLAY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化服务
        initService();

        // 初始化Fragment
        initFragments();

        // 设置底部导航
        setupBottomNavigation();

    }

    /**
     * 初始化MQTT服务
     */
    private void initService() {
        try {
            AndroidApplication app = (AndroidApplication) getApplication();
            if (app.isServiceBound()) {
                mqttService = app.getMqttService();
                Log.d(TAG, "MQTT服务初始化成功");

                // 设置全局监听器，用于接收MQTT消息
                setupMqttListener();

            } else {
                Log.e(TAG, "MQTT服务未绑定");
                Toast.makeText(this, "服务连接异常，请重新登录", Toast.LENGTH_SHORT).show();
                finish();
            }
        } catch (Exception e) {
            Log.e(TAG, "初始化服务失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 设置MQTT消息监听器
     */
    private void setupMqttListener() {
        if (mqttService != null) {
            mqttService.setLisrener(new GlobalMqttListener());
            Log.d(TAG, "全局MQTT监听器设置成功");
        }
    }

    /**
     * 初始化Fragment
     */
    private void initFragments() {
        dataDisplayFragment = new DataDisplayFragment();
        deviceControlFragment = new DeviceControlFragment();
        profileFragment = new ProfileFragment();

        // 传递服务引用给Fragment（如果需要）
        Bundle serviceBundle = new Bundle();
        serviceBundle.putBoolean("service_available", mqttService != null);

        dataDisplayFragment.setArguments(serviceBundle);
        deviceControlFragment.setArguments(serviceBundle);
        profileFragment.setArguments(serviceBundle);
    }

    /**
     * 设置底部导航
     */
    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigation = findViewById(R.id.bottom_navigation);
        bottomNavigation.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();

                if (itemId == R.id.navigation_data) {
                    showFragment(TAG_DATA_DISPLAY);
                    return true;
                } else if (itemId == R.id.navigation_control) {
                    showFragment(TAG_DEVICE_CONTROL);
                    return true;
                } else if (itemId == R.id.navigation_profile) {
                    showFragment(TAG_PROFILE);
                    return true;
                }
                return false;
            }
        });

        // 设置默认选中项
        bottomNavigation.setSelectedItemId(R.id.navigation_data);
    }

    /**
     * 显示指定Fragment
     */
    private void showFragment(String fragmentTag) {
        Fragment fragment = getFragmentByTag(fragmentTag);
        if (fragment == null) {
            Log.e(TAG, "Fragment为null: " + fragmentTag);
            return;
        }

        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();

        // 隐藏当前Fragment
        Fragment currentFragment = getFragmentByTag(currentFragmentTag);
        if (currentFragment != null && currentFragment.isAdded()) {
            transaction.hide(currentFragment);
        }

        // 显示目标Fragment
        if (fragment.isAdded()) {
            transaction.show(fragment);
        } else {
            transaction.add(R.id.fragment_container, fragment, fragmentTag);
        }

        transaction.commit();
        currentFragmentTag = fragmentTag;

        Log.d(TAG, "切换到Fragment: " + fragmentTag);
    }

    /**
     * 根据tag获取Fragment
     */
    private Fragment getFragmentByTag(String tag) {
        switch (tag) {
            case TAG_DATA_DISPLAY:
                return dataDisplayFragment;
            case TAG_DEVICE_CONTROL:
                return deviceControlFragment;
            case TAG_PROFILE:
                return profileFragment;
            default:
                return null;
        }
    }

    /**
     * 获取MQTT服务实例
     */
    public MqttService getMqttService() {
        return mqttService;
    }

    /**
     * 全局MQTT监听器
     */
    private class GlobalMqttListener implements MqttService.onMqttStateLisrener {

        @Override
        public void onSuccess() {
            Log.d(TAG, "MQTT连接成功");
            runOnUiThread(() -> {
                Toast.makeText(MainActivity.this, "MQTT连接成功", Toast.LENGTH_SHORT).show();
            });
        }

        @Override
        public void onFail() {
            Log.e(TAG, "MQTT连接失败");
            runOnUiThread(() -> {
                Toast.makeText(MainActivity.this, "MQTT连接断开，正在重连...", Toast.LENGTH_SHORT).show();
            });
        }

        @Override
        public void onData(String topic, String msg) {
            Log.d(TAG, "收到消息 - Topic: " + topic + ", Message: " + msg);

            // 根据当前显示的Fragment分发消息
            switch (currentFragmentTag) {
                case TAG_DATA_DISPLAY:
                    if (dataDisplayFragment != null) {
                        dataDisplayFragment.handleMqttMessage(topic, msg);
                    }
                    break;
                case TAG_DEVICE_CONTROL:
                    if (deviceControlFragment != null) {
                        deviceControlFragment.handleMqttMessage(topic, msg);
                    }
                    break;
                case TAG_PROFILE:
                    if (profileFragment != null) {
                        profileFragment.handleMqttMessage(topic, msg);
                    }
                    break;
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理资源，但不停止服务
        if (mqttService != null) {
            mqttService.setLisrener(null);
        }
    }
}