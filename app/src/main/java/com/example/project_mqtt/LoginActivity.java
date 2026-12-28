package com.example.project_mqtt;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.view.View;
import android.content.DialogInterface;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.project_mqtt.mqttService.MqttService;
import com.example.project_mqtt.mqttService.data.MsgData;
import com.example.project_mqtt.mqttService.listener.MqttListener;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {
    private EditText etAccount;
    private EditText etPassword;
    private Button btLogin,btConfig;
    private boolean isConnecting = false;
    private DialogInterface dialogInterface;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);

        btLogin = findViewById(R.id.btn_login);

        btConfig = findViewById(R.id.btn_config);
        btLogin.setOnClickListener(v -> login());
        btConfig.setOnClickListener(v -> showConfigDialog());
    }

    private void login() {
        if (isConnecting) {
            Toast.makeText(this, "正在连接中，请稍候...", Toast.LENGTH_SHORT).show();
            return;
        }

        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (account.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "请输入账号和密码", Toast.LENGTH_SHORT).show();
            return;
        }

        MsgData.cloudUserName = account;
        MsgData.cloudPass = password;

        isConnecting = true;
        btLogin.setEnabled(false);
        btLogin.setText("连接中...");

        // 使用回调方式确保服务已就绪
        AndroidApplication app = (AndroidApplication) getApplication();
        app.addServiceConnectionCallback(new AndroidApplication.ServiceConnectionCallback() {
            @Override
            public void onServiceConnected(MqttService service) {
                runOnUiThread(() -> {
                    Log.d("MSG", "LoginActivity: 获取到MQTT服务实例");
                    service.setLisrener(new MqttListener(LoginActivity.this));
                    service.setConnectMsg(MsgData.cloudIp, MsgData.cloudPort,
                            MsgData.cloudUserName, MsgData.cloudPass, MsgData.clientId);
                    service.connectMqtt();

                    isConnecting = false;
                    btLogin.setEnabled(true);
                    btLogin.setText("登录");
                });
            }

            @Override
            public void onServiceDisconnected() {
                runOnUiThread(() -> {
                    Log.e("MSG", "LoginActivity: 服务连接断开");
                    Toast.makeText(LoginActivity.this, "服务连接失败", Toast.LENGTH_SHORT).show();

                    isConnecting = false;
                    btLogin.setEnabled(true);
                    btLogin.setText("登录");
                });
            }
        });

        // addServiceConnectionCallback 在服务已绑定时会立即触发上面的回调，无需重复处理
    }
    private void showConfigDialog(){
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_config,null);
        TextInputEditText etServerIP = dialogView.findViewById(R.id.et_server_ip);
        TextInputEditText etCloudPort = dialogView.findViewById(R.id.et_cloud_port);
        TextInputEditText etClientId = dialogView.findViewById(R.id.et_client_id);
        TextInputEditText etTbAccount = dialogView.findViewById(R.id.et_tb_account);
        TextInputEditText etTbPassword = dialogView.findViewById(R.id.et_tb_password);

        // 预填当前配置
        etServerIP.setText(MsgData.cloudIp);
        etCloudPort.setText(MsgData.cloudPort);
        etClientId.setText(MsgData.clientId);
        etTbAccount.setText(MsgData.tbUserName);
        etTbPassword.setText(MsgData.tbPass);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("MQTT配置")
                .setView(dialogView)
                .setPositiveButton("保存",(dialogInterface,with)->{
                    saveConfig(
                        etServerIP.getText().toString(),
                        etCloudPort.getText().toString(),
                        etClientId.getText().toString(),
                        etTbAccount.getText().toString(),
                        etTbPassword.getText().toString()
                    );
                })
                .setNegativeButton("取消",null)
                .create();
        dialog.show();
    }

    private void saveConfig(String cloudIp,String cloudport ,String ClientId, String tbAccount, String tbPassword){
        MsgData.cloudIp = cloudIp ;
        MsgData.cloudPort = cloudport;
        MsgData.clientId = ClientId;
        MsgData.tbUserName = tbAccount;
        MsgData.tbPass = tbPassword;

        Toast.makeText(this,"配置信息已保存",Toast.LENGTH_SHORT).show();
    }
}