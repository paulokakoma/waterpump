import 'dart:async';
import 'package:flutter/foundation.dart';
import '../core/network_status.dart';
import '../data/local/sync_queue_dao.dart';
import '../services/connectivity_service.dart';
import '../services/sync_service.dart';

class SyncProvider extends ChangeNotifier {
  final ConnectivityService connectivity;
  final SyncService syncService;
  final SyncQueueDao queueDao;
  NetworkMode mode = NetworkMode.offline;
  int pending = 0;
  bool syncing = false;
  String? lastSyncMessage;
  StreamSubscription? _sub;

  SyncProvider(this.connectivity, this.syncService, this.queueDao);

  Future<void> start() async {
    await connectivity.start();
    mode = connectivity.mode;
    pending = await queueDao.pendingCount();
    notifyListeners();
    _sub = connectivity.stream.listen((m) async {
      final wasOffline = mode == NetworkMode.offline;
      mode = m;
      notifyListeners();
      if (wasOffline && m == NetworkMode.online) {
        await syncNow(trigger: 'network-detected');
      }
    });
  }

  Future<void> syncNow({String trigger = 'manual'}) async {
    if (syncing || mode != NetworkMode.online) return;
    syncing = true; notifyListeners();
    try {
      final res = trigger == 'network-detected' ? await syncService.onNetworkConnected() : await syncService.syncPending();
      lastSyncMessage = 'Sync OK: $res';
    } catch (e) {
      lastSyncMessage = 'Sync falhou: $e';
    }
    pending = await queueDao.pendingCount();
    syncing = false; notifyListeners();
  }

  Future<void> refreshPending() async { pending = await queueDao.pendingCount(); notifyListeners(); }

  @override
  void dispose() { _sub?.cancel(); connectivity.dispose(); super.dispose(); }
}
