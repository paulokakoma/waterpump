import '../../models/sync_event.dart';
import 'api_client.dart';

class SyncApi {
  final ApiClient client;
  SyncApi(this.client);

  Future<Map<String, dynamic>> push(String deviceId, List<SyncEventModel> events) async {
    final res = await client.dio.post('/api/sync/push', data: {'events': events.map((e) => e.toApi(deviceId)).toList()});
    return Map<String, dynamic>.from(res.data as Map);
  }

  Future<List<dynamic>> pull() async {
    final res = await client.dio.get('/api/sync/events');
    return (res.data as List).cast<dynamic>();
  }

  Future<Map<String, dynamic>> networkDetected(String deviceId, List<SyncEventModel> pending) async {
    final res = await client.dio.post('/api/settings/network-detected', data: {
      'eventType': 'CONNECTED',
      'deviceId': deviceId,
      'networkType': 'MOBILE',
      'pendingSyncEvents': pending.map((e) => e.toApi(deviceId)).toList(),
    });
    return Map<String, dynamic>.from(res.data as Map);
  }
}
