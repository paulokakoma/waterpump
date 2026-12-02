import 'package:flutter/foundation.dart';
import '../core/network_status.dart';
import '../data/repositories/delivery_repository.dart';
import '../models/delivery.dart';

class DeliveryProvider extends ChangeNotifier {
  final DeliveryRepository repo;
  List<DeliveryModel> deliveries = [];
  bool loading = false;
  String? error;

  DeliveryProvider(this.repo);

  Future<void> load({required NetworkMode mode}) async {
    loading = true; error = null; notifyListeners();
    try {
      deliveries = await repo.getLocal();
      if (mode == NetworkMode.online) {
        deliveries = await repo.refreshOnline();
      }
    } catch (e) {
      error = e.toString();
      deliveries = await repo.getLocal();
    }
    loading = false; notifyListeners();
  }

  Future<void> markDelivered(DeliveryModel d, {required NetworkMode mode, String? notes, int returned = 0, int damaged = 0}) async {
    final updated = d.copyWith(status: 'DELIVERED', deliveredAt: DateTime.now().toUtc().toIso8601String(), notes: notes, returnedContainers: returned, damagedContainers: damaged);
    await repo.updateStatus(updated, online: mode == NetworkMode.online);
    await load(mode: mode);
  }

  Future<void> markInTransit(DeliveryModel d, {required NetworkMode mode}) async {
    final updated = d.copyWith(status: 'IN_TRANSIT');
    await repo.updateStatus(updated, online: mode == NetworkMode.online);
    await load(mode: mode);
  }
}
