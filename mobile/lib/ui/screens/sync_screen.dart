import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../core/network_status.dart';
import '../../providers/sync_provider.dart';

class SyncScreen extends StatelessWidget {
  const SyncScreen({super.key});
  @override
  Widget build(BuildContext context) {
    final sync = context.watch<SyncProvider>();
    return Padding(
      padding: const EdgeInsets.all(16),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Card(child: ListTile(
          leading: Icon(sync.mode == NetworkMode.online ? Icons.cloud_done : Icons.cloud_off),
          title: Text(sync.mode == NetworkMode.online ? 'Online' : 'Offline'),
          subtitle: const Text('Alternância automática ao detectar rede/falta de rede.'),
        )),
        Card(child: ListTile(leading: const Icon(Icons.pending_actions), title: Text('Eventos pendentes: ${sync.pending}'))),
        Card(child: ListTile(leading: const Icon(Icons.sync), title: Text(sync.syncing ? 'Sincronizando...' : 'Sincronização'), subtitle: Text(sync.lastSyncMessage ?? 'Sem sincronizações ainda.'))),
        const SizedBox(height: 12),
        FilledButton.icon(
          onPressed: sync.mode == NetworkMode.online && !sync.syncing ? () => context.read<SyncProvider>().syncNow() : null,
          icon: const Icon(Icons.sync),
          label: const Text('Sincronizar agora'),
        ),
        const SizedBox(height: 8),
        const Text('Quando a rede volta, o app sincroniza automaticamente e envia eventos pendentes ao endpoint /api/settings/network-detected.'),
      ]),
    );
  }
}
