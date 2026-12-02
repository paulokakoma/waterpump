import '../local/delivery_local_dao.dart';
import '../remote/delivery_api.dart';
import '../../models/delivery.dart';
import '../../services/sync_service.dart';

class DeliveryRepository {
  final DeliveryLocalDao local;
  final DeliveryApi api;
  final SyncService sync;
  DeliveryRepository(this.local, this.api, this.sync);

  Future<List<DeliveryModel>> getLocal() => local.listAll();

  Future<List<DeliveryModel>> refreshOnline() async {
    final remote = await api.list();
    for (final d in remote) {
      final existing = await local.getById(d.id);
      if (existing != null && existing.syncStatus == 'pending') continue;
      await local.upsert(d.copyWith(syncStatus: 'synced'));
    }
    return local.listAll();
  }

  Future<DeliveryModel> updateStatus(DeliveryModel d, {required bool online}) async {
    final updated = d.copyWith(
      status: d.status,
      deliveredAt: d.deliveredAt,
      notes: d.notes,
      returnedContainers: d.returnedContainers,
      damagedContainers: d.damagedContainers,
      syncStatus: online ? 'synced' : 'pending',
      localUpdatedAt: DateTime.now().toUtc().toIso8601String(),
      version: d.version + 1,
    );
    await local.upsert(updated);
    if (online) {
      try {
        final saved = await api.update(updated.id, updated);
        await local.upsert(saved.copyWith(syncStatus: 'synced', version: updated.version));
        return saved.copyWith(syncStatus: 'synced');
      } catch (_) {
        final pending = updated.copyWith(syncStatus: 'pending');
        await local.upsert(pending);
        await sync.enqueueDeliveryUpdate(pending);
        return pending;
      }
    } else {
      await sync.enqueueDeliveryUpdate(updated);
      return updated;
    }
  }
}
