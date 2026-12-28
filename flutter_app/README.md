# project_mqtt_flutter

A minimal Flutter template replicating the Android MQTT app core features.

Quick start:

```bash
cd flutter_app
flutter pub get
flutter run
```

Notes:
- Example uses `mqtt_client` in Dart for connect/subscribe/publish.
- For persistent background services or original Android Service reuse, integrate via Platform Channels or keep native Service in `android/` and communicate with Flutter.
