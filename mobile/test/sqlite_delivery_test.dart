import 'package:flutter_test/flutter_test.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';
import 'package:waterpump_driver/data/local/app_database.dart';
import 'package:waterpump_driver/data/local/delivery_local_dao.dart';
import 'package:waterpump_driver/data/local/sync_queue_dao.dart';
import 'package:waterpump_driver/models/delivery.dart';
import 'package:waterpump_driver/models/sync_event.dart';
import 'package:sqflite/sqflite.dart';
import 'package:path/path.dart' as p;

void main() {
  sqfliteFfiInit();
  databaseFactory = databaseFactoryFfi;

  setUp(() async {
    final dbPath = p.join(await getDatabasesPath(), 'waterpump_driver.db');
    await databaseFactory.deleteDatabase(dbPath);
    await AppDatabase.instance.close();
  });

  test('SQLite creates deliveries and sync_queue, supports offline pending flow', () async {
    final dao = DeliveryLocalDao();
    final sync = SyncQueueDao();

    final d = DeliveryModel(id: 'd1', orderId: 'o1', status: 'PLANNED', customerName: 'Cliente', syncStatus: 'synced');
    await dao.upsert(d);
    var all = await dao.listAll();
    expect(all.length, 1);
    expect(all.first.status, 'PLANNED');

    final pending = d.copyWith(status: 'DELIVERED', syncStatus: 'pending', deliveredAt: DateTime.now().toUtc().toIso8601String());
    await dao.upsert(pending);
    await sync.enqueue(SyncEventModel(id: 'e1', operationId: 'op1', operationType: 'DELIVERY_UPDATE', aggregateType: 'DELIVERY', aggregateId: 'd1', payload: '{"status":"DELIVERED"}', occurredAtLocal: DateTime.now().toUtc().toIso8601String()));
    expect(await sync.pendingCount(), 1);

    all = await dao.listAll();
    expect(all.first.syncStatus, 'pending');
    await sync.markStatus('op1', 'CONFIRMED');
    await sync.removeConfirmed();
    expect(await sync.pendingCount(), 0);
  });
}
