import 'package:sqflite/sqflite.dart';
import '../../models/delivery.dart';
import 'app_database.dart';

class DeliveryLocalDao {
  Future<Database> get _db async => AppDatabase.instance.database;

  Future<List<DeliveryModel>> listAll() async {
    final rows = await (await _db).query('deliveries', orderBy: "CASE status WHEN 'IN_TRANSIT' THEN 0 WHEN 'PLANNED' THEN 1 WHEN 'DELIVERED' THEN 2 ELSE 3 END, scheduled_at ASC");
    return rows.map(DeliveryModel.fromMap).toList();
  }

  Future<DeliveryModel?> getById(String id) async {
    final rows = await (await _db).query('deliveries', where: 'id = ?', whereArgs: [id], limit: 1);
    if (rows.isEmpty) return null;
    return DeliveryModel.fromMap(rows.first);
  }

  Future<void> upsert(DeliveryModel d) async {
    await (await _db).insert('deliveries', d.toMap(), conflictAlgorithm: ConflictAlgorithm.replace);
  }

  Future<void> upsertAll(List<DeliveryModel> items) async {
    final db = await _db;
    final batch = db.batch();
    for (final d in items) {
      batch.insert('deliveries', d.toMap(), conflictAlgorithm: ConflictAlgorithm.replace);
    }
    await batch.commit(noResult: true);
  }

  Future<void> clearSynced() async {
    await (await _db).delete('deliveries', where: "sync_status = 'synced'");
  }
}
