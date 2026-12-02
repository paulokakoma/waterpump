import 'package:flutter/foundation.dart';
import '../core/network_status.dart';
import '../data/local/notification_local_dao.dart';
import '../data/remote/notification_api.dart';
import '../models/notification.dart';

class NotificationProvider extends ChangeNotifier {
  final NotificationApi api;
  final NotificationLocalDao local;
  List<NotificationModel> items = [];
  bool loading = false;
  NotificationProvider(this.api, this.local);

  Future<void> load({required NetworkMode mode}) async {
    loading = true; notifyListeners();
    try {
      if (mode == NetworkMode.online) {
        items = await api.list();
        await local.upsertAll(items);
      } else {
        items = await local.listAll();
      }
    } catch (_) {
      items = await local.listAll();
    }
    loading = false; notifyListeners();
  }

  Future<void> markRead(String id, {required NetworkMode mode}) async {
    if (mode == NetworkMode.online) {
      try { await api.markRead(id); } catch (_) {}
    }
    await load(mode: mode);
  }
}
