class NotificationModel {
  final String id;
  final String type;
  final String channel;
  final String title;
  final String? body;
  final String status;
  final String? referenceType;
  final String? referenceId;
  final String? createdAt;

  NotificationModel({required this.id, required this.type, required this.channel, required this.title, this.body, required this.status, this.referenceType, this.referenceId, this.createdAt});

  factory NotificationModel.fromJson(Map<String, dynamic> j) => NotificationModel(
    id: j['id'].toString(), type: (j['type'] ?? '').toString(), channel: (j['channel'] ?? '').toString(),
    title: (j['title'] ?? '').toString(), body: j['body']?.toString(), status: (j['status'] ?? '').toString(),
    referenceType: j['referenceType']?.toString(), referenceId: j['referenceId']?.toString(), createdAt: j['createdAt']?.toString(),
  );

  Map<String, dynamic> toMap() => {
    'id': id, 'type': type, 'channel': channel, 'title': title, 'body': body, 'status': status,
    'reference_type': referenceType, 'reference_id': referenceId, 'created_at': createdAt,
  };
  factory NotificationModel.fromMap(Map<String, dynamic> m) => NotificationModel(
    id: m['id'].toString(), type: m['type'].toString(), channel: m['channel'].toString(), title: m['title'].toString(),
    body: m['body']?.toString(), status: m['status'].toString(), referenceType: m['reference_type']?.toString(),
    referenceId: m['reference_id']?.toString(), createdAt: m['created_at']?.toString(),
  );
}
