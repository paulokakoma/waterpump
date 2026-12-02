import '../../models/user_session.dart';
import 'api_client.dart';

class AuthApi {
  final ApiClient client;
  AuthApi(this.client);
  Future<UserSession> login(String username, String password) async {
    final res = await client.dio.post('/api/auth/login', data: {'username': username, 'password': password});
    return UserSession.fromJson(Map<String, dynamic>.from(res.data as Map));
  }
}
