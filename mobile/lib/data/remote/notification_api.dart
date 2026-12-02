import '../../models/notification.dart';
import 'api_client.dart';

class NotificationApi {
  final ApiClient client;
  NotificationApi(this.client);
  Future<List<NotificationModel>> list() async {
    final res = await client.dio.get('/api/notifications');
    return (res.data as List).map((e) => NotificationModel.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }
  Future<void> markRead(String id) async { await client.dio.post('/api/notifications/$id/read'); }
}
