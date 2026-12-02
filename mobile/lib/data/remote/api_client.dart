import 'package:dio/dio.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../../core/constants.dart';

class ApiClient {
  final Dio dio;
  final FlutterSecureStorage storage;
  ApiClient(this.storage)
      : dio = Dio(BaseOptions(connectTimeout: const Duration(seconds: 10), receiveTimeout: const Duration(seconds: 15)));

  Future<void> init() async {
    final prefs = await SharedPreferences.getInstance();
    final base = prefs.getString(AppConstants.baseUrlKey) ?? AppConstants.defaultBaseUrl;
    dio.options.baseUrl = base;
    dio.interceptors.add(InterceptorsWrapper(onRequest: (o, h) async {
      final token = await storage.read(key: AppConstants.tokenKey);
      if (token != null && token.isNotEmpty) o.headers['Authorization'] = 'Bearer $token';
      o.headers['Content-Type'] = 'application/json';
      h.next(o);
    }));
  }

  Future<void> setBaseUrl(String url) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(AppConstants.baseUrlKey, url);
    dio.options.baseUrl = url;
  }

  Future<String> getBaseUrl() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(AppConstants.baseUrlKey) ?? AppConstants.defaultBaseUrl;
  }
}
