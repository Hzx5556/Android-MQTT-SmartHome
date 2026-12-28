package com.example.project_mqtt.mqttService.data;


import com.example.project_mqtt.mqttService.MqttService;
public class MsgData {
    //链接MQTT的服务工具
    public static MqttService service;

    //你们的的MQTT地址
    public static String cloudIp = "YOUR_SERVER_IP";
    //你们的MQTT端口
    public static String cloudPort = "1883";

    //链接到云端的账号密码（MQTT连接参数）
    public static String cloudUserName = "YOUR_MQTT_USERNAME";
    public static String cloudPass = "YOUR_MQTT_PASSWORD";
    //ThingsBoard HTTP RPC 控制用的账号密码（在"MQTT配置"弹窗里填写）
    public static String tbUserName = "YOUR_THINGSBOARD_EMAIL";
    public static String tbPass = "YOUR_THINGSBOARD_PASSWORD";
    //ThingsBoard HTTP 服务端口
    public static String tbHttpPort = "8080";
    //云端识别ID
    public static String clientId = "android_01";

    //云端项目名
    public static String prjectName = "hbdemo";

    //订阅主题
    public static String t1 = "v1/devices/me/attributes";
    public static String t2 = "/" + MsgData.prjectName + "/" + MsgData.clientId + "/properties/write";
    //发送主题
    public static String s1 = "/" + MsgData.prjectName + "/" + MsgData.clientId + "/properties/report";

}
