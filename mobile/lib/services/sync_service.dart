import 'dart:convert';
import 'package:uuid/uuid.dart';
import '../data/local/delivery_local_dao.dart';
import '../data/local/sync_queue_dao.dart';
import '../data/remote/delivery_api.dart';
import '../data/remote/sync_api.dart';
import '../models/delivery.dart';
import '../models/sync_event.dart';

class SyncService {
  final DeliveryLocalDao deliveryDao;
  final SyncQueueDao queueDao;
  final DeliveryApi deliveryApi;
  final SyncApi syncApi;
  final String deviceId;
  final _uuid = const Uuid();

  SyncService({required this.deliveryDao, required this.queueDao, required this.deliveryApi, required this.syncApi, required this.deviceId});

  Future<void> enqueueDeliveryUpdate(DeliveryModel d) async {
    final opId = _uuid.v4();
    final event = SyncEventModel(
      id: opId,
      operationId: opId,
      operationType: 'DELIVERY_UPDATE',
      aggregateType: 'DELIVERY',
      aggregateId: d.id,
      payload: jsonEncode(d.toApi()),
      occurredAtLocal: DateTime.now().toUtc().toIso8601String(),
      status: 'PENDING',
      version: d.version,
    );
    await queueDao.enqueue(event);
  }

  Future<Map<String, dynamic>> syncPending() async {
    final pending = await queueDao.pending();
    if (pending.isEmpty) return {'pushed': 0, 'pulled': 0};
    final result = await syncApi.push(deviceId, pending);
    final results = (result['results'] as List? ?? []).cast<dynamic>();
    for (final r in results) {
      final m = Map<String, dynamic>.from(r as Map);
      final opId = m['operationId']?.toString();
      final status = (m['status'] ?? '').toString();
      if (opId == null) continue;
      if (status == 'CONFIRMED') {
        await queueDao.markStatus(opId, 'CONFIRMED');
      } else if (status == 'CONFLICT') {
        await queueDao.markStatus(opId, 'CONFLICT', error: m['conflictReason']?.toString());
      } else {
        await queueDao.markStatus(opId, 'FAILED', error: m['resultMessage']?.toString());
      }
    }
    await queueDao.removeConfirmed();
    await refreshFromServer();
    return {'pushed': pending.length, 'results': results.length};
  }

  Future<void> refreshFromServer() async {
    final remote = await deliveryApi.list();
    for (final d in remote) {
      final local = await deliveryDao.getById(d.id);
      if (local != null && local.syncStatus == 'pending') continue; // keep local pending
      await deliveryDao.upsert(d.copyWith(syncStatus: 'synced'));
    }
  }

  Future<Map<String, dynamic>> onNetworkConnected() async {
    final pending = await queueDao.pending();
    final res = await syncApi.networkDetected(deviceId, pending);
    // mark confirmed from syncResult if present
    final syncResult = res['syncResult'];
    if (syncResult is Map) {
      final results = (syncResult['results'] as List? ?? []);
      for (final r in results) {
        final m = Map<String, dynamic>.from(r as Map);
        final opId = m['operationId']?.toString();
        final status = (m['status'] ?? '').toString();
        if (opId == null) continue;
        if (status == 'CONFIRMED') {
          await queueDao.markStatus(opId, 'CONFIRMED');
        } else if (status == 'CONFLICT') {
          await queueDao.markStatus(opId, 'CONFLICT', error: m['conflictReason']?.toString());
        }
      }
      await queueDao.removeConfirmed();
    }
    await refreshFromServer();
    return res;
  }
}
