import 'package:sqflite/sqflite.dart';
import '../../models/notification.dart';
import 'app_database.dart';

class NotificationLocalDao {
  Future<Database> get _db async => AppDatabase.instance.database;
  Future<void> upsertAll(List<NotificationModel> items) async {
    final db = await _db;
    final batch = db.batch();
    for (final n in items) { batch.insert('notifications', n.toMap(), conflictAlgorithm: ConflictAlgorithm.replace); }
    await batch.commit(noResult: true);
  }
  Future<List<NotificationModel>> listAll() async {
    final rows = await (await _db).query('notifications', orderBy: 'created_at DESC');
    return rows.map(NotificationModel.fromMap).toList();
  }
}
