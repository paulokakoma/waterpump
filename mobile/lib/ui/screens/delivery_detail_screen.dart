import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../models/delivery.dart';
import '../../providers/delivery_provider.dart';
import '../../providers/sync_provider.dart';

class DeliveryDetailScreen extends StatelessWidget {
  final DeliveryModel delivery;
  const DeliveryDetailScreen({super.key, required this.delivery});

  @override
  Widget build(BuildContext context) {
    final sync = context.watch<SyncProvider>();
    final d = context.watch<DeliveryProvider>().deliveries.firstWhere((x) => x.id == delivery.id, orElse: () => delivery);
    return Scaffold(
      appBar: AppBar(title: Text('Entrega ${d.id.substring(0, 8)}')),
      body: ListView(padding: const EdgeInsets.all(16), children: [
        _card('Estado', [
          _row('Status', d.status),
          _row('Sync', d.syncStatus),
          _row('Agendada', d.scheduledAt ?? '-'),
          _row('Entregue', d.deliveredAt ?? '-'),
        ]),
        _card('Cliente', [
          _row('Nome', d.customerName ?? '-'),
          _row('Telefone', d.customerPhone ?? '-'),
          _row('Endereço', d.address ?? '-'),
        ]),
        _card('Pedido', [
          _row('Pedido', d.orderId ?? '-'),
          _row('Total', d.totalAmount == null ? '-' : d.totalAmount!.toStringAsFixed(2)),
          ...d.items.map((i) => ListTile(dense: true, contentPadding: EdgeInsets.zero, title: Text(i.productName ?? 'Produto'), subtitle: Text('Qtd: ${i.quantity} x ${i.unitPrice.toStringAsFixed(2)}'), trailing: Text(i.lineTotal.toStringAsFixed(2)))),
        ]),
        _card('Garrafões / Notas', [
          _row('Retornados', '${d.returnedContainers}'),
          _row('Danificados', '${d.damagedContainers}'),
          _row('Notas', d.notes ?? '-'),
        ]),
        const SizedBox(height: 12),
        Wrap(spacing: 8, runSpacing: 8, children: [
          if (d.status != 'IN_TRANSIT' && d.status != 'DELIVERED')
            FilledButton.tonal(onPressed: () async { await context.read<DeliveryProvider>().markInTransit(d, mode: sync.mode); if (context.mounted) Navigator.pop(context); }, child: const Text('Em trânsito')),
          if (d.status != 'DELIVERED')
            FilledButton(onPressed: () => _complete(context, d), child: const Text('Marcar entregue')),
        ]),
      ]),
    );
  }

  Widget _card(String title, List<Widget> children) => Card(child: Padding(padding: const EdgeInsets.all(16), child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [Text(title, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16)), const SizedBox(height: 8), ...children])));
  Widget _row(String k, String v) => Padding(padding: const EdgeInsets.symmetric(vertical: 2), child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [SizedBox(width: 110, child: Text(k, style: const TextStyle(color: Colors.grey))), Expanded(child: Text(v))]));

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
      actions: [TextButton(onPressed: () => Navigator.pop(c, false), child: Text('Cancelar')), FilledButton(onPressed: () => Navigator.pop(c, true), child: Text('Confirmar'))],
    ));
    if (ok == true && context.mounted) {
      final dp = context.read<DeliveryProvider>();
      final mode = context.read<SyncProvider>().mode;
      await dp.markDelivered(d, mode: mode, notes: notes.text, returned: int.tryParse(ret.text) ?? 0, damaged: int.tryParse(dam.text) ?? 0);
      if (context.mounted) Navigator.pop(context);
    }
  }
}
