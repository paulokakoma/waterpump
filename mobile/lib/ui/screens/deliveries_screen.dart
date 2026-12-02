import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../models/delivery.dart';
import '../../providers/delivery_provider.dart';
import '../../providers/sync_provider.dart';
import 'delivery_detail_screen.dart';

class DeliveriesScreen extends StatelessWidget {
  const DeliveriesScreen({super.key});

  Color _statusColor(String s) => switch (s) {
    'DELIVERED' => Colors.green,
    'IN_TRANSIT' => Colors.orange,
    'CANCELLED' => Colors.red,
    _ => Colors.blueGrey,
  };

  @override
  Widget build(BuildContext context) {
    final p = context.watch<DeliveryProvider>();
    final sync = context.watch<SyncProvider>();
    if (p.loading) return const Center(child: CircularProgressIndicator());
    if (p.error != null && p.deliveries.isEmpty) return Center(child: Text('Erro: ${p.error}'));
    if (p.deliveries.isEmpty) return const Center(child: Text('Sem entregas'));
    return ListView.builder(
      itemCount: p.deliveries.length,
      itemBuilder: (c, i) {
        final d = p.deliveries[i];
        return Card(
          margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
          child: ListTile(
            onTap: () => Navigator.push(c, MaterialPageRoute(builder: (_) => DeliveryDetailScreen(delivery: d))),
            leading: CircleAvatar(backgroundColor: _statusColor(d.status), child: const Icon(Icons.local_shipping, color: Colors.white)),
            title: Text(d.customerName ?? 'Pedido ${d.orderId ?? d.id.substring(0, 8)}'),
            subtitle: Text('${d.status} • ${d.address ?? d.customerPhone ?? ''}\nTotal: ${d.totalAmount?.toStringAsFixed(2) ?? '-'} • Sync: ${d.syncStatus}'),
            isThreeLine: true,
            trailing: PopupMenuButton<String>(
              onSelected: (v) async {
                final dp = context.read<DeliveryProvider>();
                final mode = sync.mode;
                if (v == 'transit') await dp.markInTransit(d, mode: mode);
                if (v == 'delivered') { if (context.mounted) await _complete(context, d); }
              },
              itemBuilder: (_) => const [
                PopupMenuItem(value: 'transit', child: Text('Em trânsito')),
                PopupMenuItem(value: 'delivered', child: Text('Marcar entregue')),
              ],
            ),
          ),
        );
      },
    );
  }

  Future<void> _complete(BuildContext context, DeliveryModel d) async {
    final notes = TextEditingController(text: d.notes ?? '');
    final ret = TextEditingController(text: '${d.returnedContainers}');
    final dam = TextEditingController(text: '${d.damagedContainers}');
    final ok = await showDialog<bool>(context: context, builder: (c) => AlertDialog(
      title: const Text('Concluir entrega'),
      content: Column(mainAxisSize: MainAxisSize.min, children: [
        TextField(controller: notes, decoration: const InputDecoration(labelText: 'Notas')),
        TextField(controller: ret, decoration: const InputDecoration(labelText: 'Garrafões retornados'), keyboardType: TextInputType.number),
        TextField(controller: dam, decoration: const InputDecoration(labelText: 'Garrafões danificados'), keyboardType: TextInputType.number),
      ]),
      actions: [TextButton(onPressed: () => Navigator.pop(c, false), child: const Text('Cancelar')), FilledButton(onPressed: () => Navigator.pop(c, true), child: const Text('Confirmar'))],
    ));
    if (ok == true && context.mounted) {
      final dp = context.read<DeliveryProvider>();
      final mode = context.read<SyncProvider>().mode;
      await dp.markDelivered(d, mode: mode, notes: notes.text, returned: int.tryParse(ret.text) ?? 0, damaged: int.tryParse(dam.text) ?? 0);
    }
  }
}
