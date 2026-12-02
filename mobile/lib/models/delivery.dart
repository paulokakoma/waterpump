class DeliveryModel {
  final String id;
  final String? orderId;
  final String? driverId;
  final String? driverName;
  final String status;
  final String? scheduledAt;
  final String? deliveredAt;
  final String? notes;
  final int returnedContainers;
  final int damagedContainers;
  final String? customerName;
  final String? customerPhone;
  final String? address;
  final double? latitude;
  final double? longitude;
  final String syncStatus; // synced, pending, conflict
  final String? localUpdatedAt;
  final int version;

  DeliveryModel({
    required this.id,
    this.orderId,
    this.driverId,
    this.driverName,
    required this.status,
    this.scheduledAt,
    this.deliveredAt,
    this.notes,
    this.returnedContainers = 0,
    this.damagedContainers = 0,
    this.customerName,
    this.customerPhone,
    this.address,
    this.latitude,
    this.longitude,
    this.syncStatus = 'synced',
    this.localUpdatedAt,
    this.version = 0,
  });

  factory DeliveryModel.fromJson(Map<String, dynamic> j, {String syncStatus = 'synced'}) => DeliveryModel(
    id: j['id'].toString(),
    orderId: j['orderId']?.toString(),
    driverId: j['driverId']?.toString(),
    driverName: j['driverName']?.toString(),
    status: (j['status'] ?? 'PLANNED').toString(),
    scheduledAt: j['scheduledAt']?.toString(),
    deliveredAt: j['deliveredAt']?.toString(),
    notes: j['notes']?.toString(),
    returnedContainers: (j['returnedContainers'] ?? 0) is int ? j['returnedContainers'] : int.tryParse('${j['returnedContainers']}') ?? 0,
    damagedContainers: (j['damagedContainers'] ?? 0) is int ? j['damagedContainers'] : int.tryParse('${j['damagedContainers']}') ?? 0,
    customerName: j['customerName']?.toString(),
    customerPhone: j['customerPhone']?.toString(),
    address: j['address']?.toString(),
    latitude: j['latitude'] == null ? null : double.tryParse('${j['latitude']}'),
    longitude: j['longitude'] == null ? null : double.tryParse('${j['longitude']}'),
    syncStatus: syncStatus,
    localUpdatedAt: j['localUpdatedAt']?.toString(),
    version: (j['version'] ?? 0) is int ? j['version'] : int.tryParse('${j['version']}') ?? 0,
  );

  Map<String, dynamic> toMap() => {
    'id': id, 'order_id': orderId, 'driver_id': driverId, 'driver_name': driverName, 'status': status,
    'scheduled_at': scheduledAt, 'delivered_at': deliveredAt, 'notes': notes,
    'returned_containers': returnedContainers, 'damaged_containers': damagedContainers,
    'customer_name': customerName, 'customer_phone': customerPhone, 'address': address,
    'latitude': latitude, 'longitude': longitude, 'sync_status': syncStatus,
    'local_updated_at': localUpdatedAt, 'version': version,
  };

  factory DeliveryModel.fromMap(Map<String, dynamic> m) => DeliveryModel(
    id: m['id'].toString(),
    orderId: m['order_id']?.toString(),
    driverId: m['driver_id']?.toString(),
    driverName: m['driver_name']?.toString(),
    status: (m['status'] ?? 'PLANNED').toString(),
    scheduledAt: m['scheduled_at']?.toString(),
    deliveredAt: m['delivered_at']?.toString(),
    notes: m['notes']?.toString(),
    returnedContainers: (m['returned_containers'] ?? 0) as int,
    damagedContainers: (m['damaged_containers'] ?? 0) as int,
    customerName: m['customer_name']?.toString(),
    customerPhone: m['customer_phone']?.toString(),
    address: m['address']?.toString(),
    latitude: m['latitude'] == null ? null : (m['latitude'] as num).toDouble(),
    longitude: m['longitude'] == null ? null : (m['longitude'] as num).toDouble(),
    syncStatus: (m['sync_status'] ?? 'synced').toString(),
    localUpdatedAt: m['local_updated_at']?.toString(),
    version: (m['version'] ?? 0) as int,
  );

  DeliveryModel copyWith({String? status, String? deliveredAt, String? notes, int? returnedContainers, int? damagedContainers, String? syncStatus, String? localUpdatedAt, int? version}) => DeliveryModel(
    id: id, orderId: orderId, driverId: driverId, driverName: driverName, status: status ?? this.status,
    scheduledAt: scheduledAt, deliveredAt: deliveredAt ?? this.deliveredAt, notes: notes ?? this.notes,
    returnedContainers: returnedContainers ?? this.returnedContainers, damagedContainers: damagedContainers ?? this.damagedContainers,
    customerName: customerName, customerPhone: customerPhone, address: address, latitude: latitude, longitude: longitude,
    syncStatus: syncStatus ?? this.syncStatus, localUpdatedAt: localUpdatedAt ?? this.localUpdatedAt, version: version ?? this.version,
  );

  Map<String, dynamic> toApi() => {
    'orderId': orderId, 'driverId': driverId, 'status': status, 'scheduledAt': scheduledAt, 'deliveredAt': deliveredAt,
    'notes': notes, 'returnedContainers': returnedContainers, 'damagedContainers': damagedContainers,
  };
}
