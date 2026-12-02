import 'package:sqflite/sqflite.dart';
import '../../models/sync_event.dart';
import 'app_database.dart';

class SyncQueueDao {
  Future<Database> get _db async => AppDatabase.instance.database;

  Future<void> enqueue(SyncEventModel e) async {
    await (await _db).insert('sync_queue', e.toMap(), conflictAlgorithm: ConflictAlgorithm.replace);
  }

  Future<List<SyncEventModel>> pending({int limit = 50}) async {
    final rows = await (await _db).query('sync_queue', where: "status = 'PENDING'", orderBy: 'occurred_at_local ASC', limit: limit);
    return rows.map(SyncEventModel.fromMap).toList();
  }

  Future<int> pendingCount() async {
    final rows = await (await _db).rawQuery("SELECT COUNT(*) c FROM sync_queue WHERE status='PENDING'");
    return (rows.first['c'] as int?) ?? 0;
  }

  Future<void> markStatus(String operationId, String status, {String? error}) async {
    await (await _db).update('sync_queue', {'status': status, 'error': error}, where: 'operation_id = ?', whereArgs: [operationId]);
  }

  Future<void> removeConfirmed() async {
    await (await _db).delete('sync_queue', where: "status = 'CONFIRMED'");
  }
}
