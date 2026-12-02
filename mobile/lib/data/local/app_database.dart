import 'package:path/path.dart';
import 'package:sqflite/sqflite.dart';
import '../../core/constants.dart';

class AppDatabase {
  static final AppDatabase instance = AppDatabase._();
  AppDatabase._();
  Database? _db;

  Future<Database> get database async {
    _db ??= await _open();
    return _db!;
  }

  Future<Database> _open() async {
    final path = join(await getDatabasesPath(), AppConstants.dbName);
    return openDatabase(path, version: 2, onCreate: _create, onUpgrade: _upgrade, onConfigure: (db) async {
      await db.execute('PRAGMA foreign_keys = ON');
    });
  }

  Future<void> _create(Database db, int version) async {
    await db.execute('''
      CREATE TABLE deliveries (
        id TEXT PRIMARY KEY,
        order_id TEXT,
        customer_id TEXT,
        driver_id TEXT,
        driver_name TEXT,
        status TEXT NOT NULL,
        scheduled_at TEXT,
        delivered_at TEXT,
        notes TEXT,
        returned_containers INTEGER NOT NULL DEFAULT 0,
        damaged_containers INTEGER NOT NULL DEFAULT 0,
        customer_name TEXT,
        customer_phone TEXT,
        address TEXT,
        latitude REAL,
        longitude REAL,
        total_amount REAL,
        items_json TEXT,
        sync_status TEXT NOT NULL DEFAULT 'synced',
        local_updated_at TEXT,
        version INTEGER NOT NULL DEFAULT 0
      )
    ''');
    await db.execute('''
      CREATE TABLE sync_queue (
        id TEXT PRIMARY KEY,
        operation_id TEXT NOT NULL UNIQUE,
        operation_type TEXT NOT NULL,
        aggregate_type TEXT NOT NULL,
        aggregate_id TEXT NOT NULL,
        payload TEXT NOT NULL,
        occurred_at_local TEXT NOT NULL,
        status TEXT NOT NULL DEFAULT 'PENDING',
        error TEXT,
        version INTEGER NOT NULL DEFAULT 0
      )
    ''');
    await db.execute('CREATE INDEX idx_sync_queue_status ON sync_queue(status, occurred_at_local)');
    await db.execute('''
      CREATE TABLE notifications (
        id TEXT PRIMARY KEY,
        type TEXT NOT NULL,
        channel TEXT NOT NULL,
        title TEXT NOT NULL,
        body TEXT,
        status TEXT NOT NULL,
        reference_type TEXT,
        reference_id TEXT,
        created_at TEXT
      )
    ''');
    await db.execute('''
      CREATE TABLE kv_cache (
        key TEXT PRIMARY KEY,
        value TEXT NOT NULL,
        updated_at TEXT NOT NULL
      )
    ''');
  }

  Future<void> _upgrade(Database db, int oldVersion, int newVersion) async {
    if (oldVersion < 2) {
      await db.execute('ALTER TABLE deliveries ADD COLUMN customer_id TEXT');
      await db.execute('ALTER TABLE deliveries ADD COLUMN total_amount REAL');
      await db.execute('ALTER TABLE deliveries ADD COLUMN items_json TEXT');
    }
  }

  Future<void> close() async {
    final db = _db;
    _db = null;
    await db?.close();
  }
}
