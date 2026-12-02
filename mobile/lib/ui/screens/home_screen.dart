import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../core/network_status.dart';
import '../../providers/auth_provider.dart';
import '../../providers/delivery_provider.dart';
import '../../providers/notification_provider.dart';
import '../../providers/sync_provider.dart';
import 'deliveries_screen.dart';
import 'notifications_screen.dart';
import 'settings_screen.dart';
import 'sync_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int idx = 0;
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _reload());
  }

  Future<void> _reload() async {
    final sync = context.read<SyncProvider>();
    final dp = context.read<DeliveryProvider>();
    final np = context.read<NotificationProvider>();
    final mode = sync.mode;
    await dp.load(mode: mode);
    await np.load(mode: mode);
  }

  @override
  Widget build(BuildContext context) {
    final sync = context.watch<SyncProvider>();
    final pages = const [DeliveriesScreen(), NotificationsScreen(), SyncScreen(), SettingsScreen()];
    return Scaffold(
      appBar: AppBar(
        title: const Text('Waterpump Entregador'),
        actions: [
          Padding(padding: const EdgeInsets.symmetric(horizontal: 8), child: Chip(
            label: Text(sync.mode == NetworkMode.online ? 'Online' : 'Offline'),
            avatar: Icon(sync.mode == NetworkMode.online ? Icons.wifi : Icons.wifi_off, size: 18),
          )),
          IconButton(onPressed: _reload, icon: const Icon(Icons.refresh)),
          IconButton(onPressed: () => context.read<AuthProvider>().logout(), icon: const Icon(Icons.logout)),
        ],
      ),
      body: pages[idx],
      bottomNavigationBar: NavigationBar(
        selectedIndex: idx,
        onDestinationSelected: (i) { setState(() => idx = i); _reload(); },
        destinations: const [
          NavigationDestination(icon: Icon(Icons.local_shipping_outlined), selectedIcon: Icon(Icons.local_shipping), label: 'Entregas'),
          NavigationDestination(icon: Icon(Icons.notifications_outlined), selectedIcon: Icon(Icons.notifications), label: 'Notificações'),
          NavigationDestination(icon: Icon(Icons.sync), label: 'Sync'),
          NavigationDestination(icon: Icon(Icons.settings_outlined), selectedIcon: Icon(Icons.settings), label: 'Definições'),
        ],
      ),
    );
  }
}
