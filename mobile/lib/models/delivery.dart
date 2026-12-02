import 'dart:convert';

class DeliveryItemModel {
  final String? productId;
  final String? productName;
  final int quantity;
  final double unitPrice;
  final double lineTotal;
  DeliveryItemModel({this.productId, this.productName, required this.quantity, required this.unitPrice, required this.lineTotal});
  factory DeliveryItemModel.fromJson(Map<String, dynamic> j) => DeliveryItemModel(
    productId: j['productId']?.toString(), productName: j['productName']?.toString(),
    quantity: (j['quantity'] ?? 0) is int ? j['quantity'] : int.tryParse('${j['quantity']}') ?? 0,
    unitPrice: (j['unitPrice'] ?? 0) is num ? (j['unitPrice'] as num).toDouble() : double.tryParse('${j['unitPrice']}') ?? 0,
    lineTotal: (j['lineTotal'] ?? 0) is num ? (j['lineTotal'] as num).toDouble() : double.tryParse('${j['lineTotal']}') ?? 0,
  );
  Map<String, dynamic> toJson() => {'productId': productId, 'productName': productName, 'quantity': quantity, 'unitPrice': unitPrice, 'lineTotal': lineTotal};
}

class DeliveryModel {
  final String id;
  final String? orderId;
  final String? customerId;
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
  final double? totalAmount;
  final List<DeliveryItemModel> items;
  final String syncStatus; // synced, pending, conflict
  final String? localUpdatedAt;
  final int version;

  DeliveryModel({
    required this.id,
    this.orderId,
    this.customerId,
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
    this.totalAmount,
    this.items = const [],
    this.syncStatus = 'synced',
    this.localUpdatedAt,
    this.version = 0,
  });

  static List<DeliveryItemModel> _items(dynamic raw) {
    if (raw is List) return raw.map((e) => DeliveryItemModel.fromJson(Map<String, dynamic>.from(e as Map))).toList();
    if (raw is String && raw.isNotEmpty) { try { final l = jsonDecode(raw) as List; return l.map((e) => DeliveryItemModel.fromJson(Map<String, dynamic>.from(e as Map))).toList(); } catch (_) {} }
    return const [];
  }

  factory DeliveryModel.fromJson(Map<String, dynamic> j, {String syncStatus = 'synced'}) => DeliveryModel(
    id: j['id'].toString(),
    orderId: j['orderId']?.toString(),
    customerId: j['customerId']?.toString(),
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
    totalAmount: j['totalAmount'] == null ? null : double.tryParse('${j['totalAmount']}'),
    items: _items(j['items']),
    syncStatus: syncStatus,
    localUpdatedAt: j['localUpdatedAt']?.toString(),
    version: (j['version'] ?? 0) is int ? j['version'] : int.tryParse('${j['version']}') ?? 0,
  );

  Map<String, dynamic> toMap() => {
    'id': id, 'order_id': orderId, 'customer_id': customerId, 'driver_id': driverId, 'driver_name': driverName, 'status': status,
    'scheduled_at': scheduledAt, 'delivered_at': deliveredAt, 'notes': notes,
    'returned_containers': returnedContainers, 'damaged_containers': damagedContainers,
    'customer_name': customerName, 'customer_phone': customerPhone, 'address': address,
    'latitude': latitude, 'longitude': longitude, 'total_amount': totalAmount,
    'items_json': jsonEncode(items.map((e) => e.toJson()).toList()),
    'sync_status': syncStatus, 'local_updated_at': localUpdatedAt, 'version': version,
  };

  factory DeliveryModel.fromMap(Map<String, dynamic> m) => DeliveryModel(
    id: m['id'].toString(),
    orderId: m['order_id']?.toString(),
    customerId: m['customer_id']?.toString(),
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
    totalAmount: m['total_amount'] == null ? null : (m['total_amount'] as num).toDouble(),
    items: _items(m['items_json']),
    syncStatus: (m['sync_status'] ?? 'synced').toString(),
    localUpdatedAt: m['local_updated_at']?.toString(),
    version: (m['version'] ?? 0) as int,
  );

  DeliveryModel copyWith({String? status, String? deliveredAt, String? notes, int? returnedContainers, int? damagedContainers, String? syncStatus, String? localUpdatedAt, int? version, List<DeliveryItemModel>? items, String? customerName, String? customerPhone, String? address, double? totalAmount}) => DeliveryModel(
    id: id, orderId: orderId, customerId: customerId, driverId: driverId, driverName: driverName, status: status ?? this.status,
    scheduledAt: scheduledAt, deliveredAt: deliveredAt ?? this.deliveredAt, notes: notes ?? this.notes,
    returnedContainers: returnedContainers ?? this.returnedContainers, damagedContainers: damagedContainers ?? this.damagedContainers,
    customerName: customerName ?? this.customerName, customerPhone: customerPhone ?? this.customerPhone, address: address ?? this.address,
    latitude: latitude, longitude: longitude, totalAmount: totalAmount ?? this.totalAmount, items: items ?? this.items,
    syncStatus: syncStatus ?? this.syncStatus, localUpdatedAt: localUpdatedAt ?? this.localUpdatedAt, version: version ?? this.version,
  );

  Map<String, dynamic> toApi() => {
    'orderId': orderId, 'driverId': driverId, 'status': status, 'scheduledAt': scheduledAt, 'deliveredAt': deliveredAt,
    'notes': notes, 'returnedContainers': returnedContainers, 'damagedContainers': damagedContainers,
  };
}
