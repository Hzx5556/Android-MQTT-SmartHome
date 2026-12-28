import 'package:flutter/material.dart';
import 'package:mqtt_client/mqtt_client.dart';
import 'package:mqtt_client/mqtt_server_client.dart';
void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'MQTT Demo',
      theme: ThemeData(primarySwatch: Colors.blue),
      home: const MqttDemoPage(),
    );
  }
}

class MqttDemoPage extends StatefulWidget {
  const MqttDemoPage({super.key});

  @override
  State<MqttDemoPage> createState() => _MqttDemoPageState();
}

class _MqttDemoPageState extends State<MqttDemoPage> {
  final _hostController = TextEditingController(text: 'test.mosquitto.org');
  final _portController = TextEditingController(text: '1883');
  final _topicController = TextEditingController(text: 'test/topic');
  final _messageController = TextEditingController(text: 'hello');

  MqttServerClient? _client;
  List<String> _logs = [];

  void _log(String s) {
    setState(() => _logs.insert(0, '${DateTime.now()}: $s'));
  }

  Future<void> _connect() async {
    final host = _hostController.text;
    final port = int.tryParse(_portController.text) ?? 1883;
    final client = MqttServerClient(host, 'flutter_client_${DateTime.now().millisecondsSinceEpoch}');
    client.port = port;
    client.logging(on: false);
    client.onConnected = () => _log('Connected');
    client.onDisconnected = () => _log('Disconnected');
    client.onSubscribed = (topic) => _log('Subscribed: $topic');
    client.onUnsubscribed = (topic) => _log('Unsubscribed: $topic');

    try {
      _log('Connecting to $host:$port ...');
      final connMess = MqttConnectMessage().withClientIdentifier(client.clientIdentifier).startClean();
      client.connectionMessage = connMess;
      await client.connect();
      setState(() => _client = client);
      client.updates?.listen((List<MqttReceivedMessage<MqttMessage>> c) {
        final MqttPublishMessage recMess = c[0].payload as MqttPublishMessage;
        final payload = MqttPublishPayload.bytesToStringAsString(recMess.payload.message);
        _log('Received: ${c[0].topic} -> $payload');
      });
    } catch (e) {
      _log('Connection failed: $e');
      client.disconnect();
    }
  }

  void _disconnect() {
    _client?.disconnect();
    setState(() => _client = null);
  }

  void _subscribe() {
    final topic = _topicController.text;
    _client?.subscribe(topic, MqttQos.atMostOnce);
    _log('Subscribe requested: $topic');
  }

  void _publish() {
    final msg = _messageController.text;
    final topic = _topicController.text;
    final builder = MqttClientPayloadBuilder();
    builder.addString(msg);
    _client?.publishMessage(topic, MqttQos.atMostOnce, builder.payload!);
    _log('Published to $topic: $msg');
  }

  @override
  void dispose() {
    _hostController.dispose();
    _portController.dispose();
    _topicController.dispose();
    _messageController.dispose();
    _client?.disconnect();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final connected = _client != null && _client!.connectionStatus?.state == MqttConnectionState.connected;
    return Scaffold(
      appBar: AppBar(title: const Text('MQTT Demo')),
      body: Padding(
        padding: const EdgeInsets.all(12.0),
        child: Column(
          children: [
            Row(children: [
              Expanded(child: TextField(controller: _hostController, decoration: const InputDecoration(labelText: 'Host'))),
              const SizedBox(width: 8),
              SizedBox(width: 80, child: TextField(controller: _portController, decoration: const InputDecoration(labelText: 'Port'))),
            ]),
            TextField(controller: _topicController, decoration: const InputDecoration(labelText: 'Topic')),
            Row(children: [
              Expanded(child: TextField(controller: _messageController, decoration: const InputDecoration(labelText: 'Message'))),
              const SizedBox(width: 8),
              ElevatedButton(onPressed: connected ? _publish : null, child: const Text('Publish')),
            ]),
            const SizedBox(height: 8),
            Row(children: [
              ElevatedButton(onPressed: connected ? null : _connect, child: const Text('Connect')),
              const SizedBox(width: 8),
              ElevatedButton(onPressed: connected ? _disconnect : null, child: const Text('Disconnect')),
              const SizedBox(width: 8),
              ElevatedButton(onPressed: connected ? _subscribe : null, child: const Text('Subscribe')),
            ]),
            const SizedBox(height: 12),
            const Text('Logs', style: TextStyle(fontWeight: FontWeight.bold)),
            const SizedBox(height: 8),
            Expanded(child: Container(color: Colors.black12, child: ListView.builder(itemCount: _logs.length, reverse: false, itemBuilder: (_, i) => Padding(padding: const EdgeInsets.all(6.0), child: Text(_logs[i]))))),
          ],
        ),
      ),
    );
  }
}
