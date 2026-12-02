import 'dart:convert';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import '../../core/constants.dart';
import '../../models/user_session.dart';
import '../remote/auth_api.dart';

class AuthRepository {
  final AuthApi api;
  final FlutterSecureStorage storage;
  AuthRepository(this.api, this.storage);

  Future<UserSession> login(String username, String password) async {
    final s = await api.login(username, password);
    await storage.write(key: AppConstants.tokenKey, value: s.token);
    await storage.write(key: AppConstants.userKey, value: jsonEncode(s.toJson()));
    return s;
  }

  Future<UserSession?> session() async {
    final raw = await storage.read(key: AppConstants.userKey);
    if (raw == null) return null;
    return UserSession.fromJson(Map<String, dynamic>.from(jsonDecode(raw) as Map));
  }

  Future<void> logout() async {
    await storage.delete(key: AppConstants.tokenKey);
    await storage.delete(key: AppConstants.userKey);
  }
}
