import 'package:flutter/foundation.dart';
import '../data/repositories/auth_repository.dart';
import '../models/user_session.dart';

class AuthProvider extends ChangeNotifier {
  final AuthRepository repo;
  UserSession? session;
  bool loading = false;
  String? error;
  AuthProvider(this.repo);

  Future<void> bootstrap() async {
    session = await repo.session();
    notifyListeners();
  }

  Future<bool> login(String username, String password) async {
    loading = true; error = null; notifyListeners();
    try {
      session = await repo.login(username, password);
      loading = false; notifyListeners();
      return true;
    } catch (e) {
      error = e.toString();
      loading = false; notifyListeners();
      return false;
    }
  }

  Future<void> logout() async { await repo.logout(); session = null; notifyListeners(); }
}
