class SyncEventModel {
  final String id;
  final String operationId;
  final String operationType;
  final String aggregateType;
  final String aggregateId;
  final String payload;
  final String occurredAtLocal;
  final String status; // PENDING, SENT, CONFIRMED, CONFLICT, FAILED
  final String? error;
  final int version;

  SyncEventModel({
    required this.id,
    required this.operationId,
    required this.operationType,
    required this.aggregateType,
    required this.aggregateId,
    required this.payload,
    required this.occurredAtLocal,
    this.status = 'PENDING',
    this.error,
    this.version = 0,
  });

  Map<String, dynamic> toMap() => {
    'id': id, 'operation_id': operationId, 'operation_type': operationType, 'aggregate_type': aggregateType,
    'aggregate_id': aggregateId, 'payload': payload, 'occurred_at_local': occurredAtLocal,
    'status': status, 'error': error, 'version': version,
  };

  factory SyncEventModel.fromMap(Map<String, dynamic> m) => SyncEventModel(
    id: m['id'].toString(),
    operationId: m['operation_id'].toString(),
    operationType: m['operation_type'].toString(),
    aggregateType: m['aggregate_type'].toString(),
    aggregateId: m['aggregate_id'].toString(),
    payload: (m['payload'] ?? '{}').toString(),
    occurredAtLocal: m['occurred_at_local'].toString(),
    status: (m['status'] ?? 'PENDING').toString(),
    error: m['error']?.toString(),
    version: (m['version'] ?? 0) as int,
  );

  Map<String, dynamic> toApi(String deviceId) => {
    'deviceId': deviceId,
    'operationId': operationId,
    'operationType': operationType,
    'aggregateType': aggregateType,
    'aggregateId': aggregateId,
    'occurredAtLocal': occurredAtLocal,
    'payload': payload,
    'version': version,
  };
}
