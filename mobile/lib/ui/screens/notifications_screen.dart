import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/notification_provider.dart';
import '../../providers/sync_provider.dart';

class NotificationsScreen extends StatelessWidget {
  const NotificationsScreen({super.key});
  @override
  Widget build(BuildContext context) {
    final p = context.watch<NotificationProvider>();
    final sync = context.watch<SyncProvider>();
    if (p.loading) return const Center(child: CircularProgressIndicator());
    if (p.items.isEmpty) return const Center(child: Text('Sem notificações'));
    return ListView.builder(
      itemCount: p.items.length,
      itemBuilder: (c, i) {
        final n = p.items[i];
        final unread = n.status == 'UNREAD';
        return ListTile(
          leading: Icon(unread ? Icons.mark_email_unread : Icons.mark_email_read, color: unread ? Colors.blue : null),
          title: Text(n.title),
          subtitle: Text('${n.body ?? ''}\n${n.type} • ${n.createdAt ?? ''}'),
          isThreeLine: true,
          onTap: () => context.read<NotificationProvider>().markRead(n.id, mode: sync.mode),
        );
      },
    );
  }
}
