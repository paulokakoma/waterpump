import '../../models/delivery.dart';
import 'api_client.dart';

class DeliveryApi {
  final ApiClient client;
  DeliveryApi(this.client);

  Future<List<DeliveryModel>> list() async {
    final res = await client.dio.get('/api/deliveries');
    final list = (res.data as List).cast<dynamic>();
    return list.map((e) => DeliveryModel.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  Future<DeliveryModel> update(String id, DeliveryModel d) async {
    final res = await client.dio.put('/api/deliveries/$id', data: d.toApi());
    return DeliveryModel.fromJson(Map<String, dynamic>.from(res.data as Map));
  }

  Future<DeliveryModel> create(DeliveryModel d) async {
    final res = await client.dio.post('/api/deliveries', data: d.toApi());
    return DeliveryModel.fromJson(Map<String, dynamic>.from(res.data as Map));
  }
}
