import 'package:flutter/material.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:uuid/uuid.dart';

import 'core/constants.dart';
import 'data/local/delivery_local_dao.dart';
import 'data/local/notification_local_dao.dart';
import 'data/local/sync_queue_dao.dart';
import 'data/remote/api_client.dart';
import 'data/remote/auth_api.dart';
import 'data/remote/delivery_api.dart';
import 'data/remote/notification_api.dart';
import 'data/remote/sync_api.dart';
import 'data/repositories/auth_repository.dart';
import 'data/repositories/delivery_repository.dart';
import 'providers/auth_provider.dart';
import 'providers/delivery_provider.dart';
import 'providers/notification_provider.dart';
import 'providers/sync_provider.dart';
import 'services/connectivity_service.dart';
import 'services/sync_service.dart';
import 'ui/screens/home_screen.dart';
import 'ui/screens/login_screen.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  const storage = FlutterSecureStorage();
  final prefs = await SharedPreferences.getInstance();
  var deviceId = prefs.getString(AppConstants.deviceCodeKey);
  deviceId ??= const Uuid().v4();
  await prefs.setString(AppConstants.deviceCodeKey, deviceId);

  final apiClient = ApiClient(storage);
  await apiClient.init();
  final deliveryDao = DeliveryLocalDao();
  final syncDao = SyncQueueDao();
  final notifDao = NotificationLocalDao();

  final authRepo = AuthRepository(AuthApi(apiClient), storage);
  final syncService = SyncService(deliveryDao: deliveryDao, queueDao: syncDao, deliveryApi: DeliveryApi(apiClient), syncApi: SyncApi(apiClient), deviceId: deviceId);
  final deliveryRepo = DeliveryRepository(deliveryDao, DeliveryApi(apiClient), syncService);

  runApp(MultiProvider(
    providers: [
      Provider.value(value: apiClient),
      ChangeNotifierProvider(create: (_) => AuthProvider(authRepo)..bootstrap()),
      ChangeNotifierProvider(create: (_) => SyncProvider(ConnectivityService(), syncService, syncDao)..start()),
      ChangeNotifierProvider(create: (_) => DeliveryProvider(deliveryRepo)),
      ChangeNotifierProvider(create: (_) => NotificationProvider(NotificationApi(apiClient), notifDao)),
    ],
    child: const WaterpumpDriverApp(),
  ));
}

class WaterpumpDriverApp extends StatelessWidget {
  const WaterpumpDriverApp({super.key});
  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    return MaterialApp(
      title: AppConstants.appName,
      theme: ThemeData(colorSchemeSeed: Colors.blue, useMaterial3: true),
      home: auth.session == null ? const LoginScreen() : const HomeScreen(),
    );
  }
}
