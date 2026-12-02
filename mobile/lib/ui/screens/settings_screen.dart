import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../data/remote/api_client.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key});
  @override State<SettingsScreen> createState() => _SettingsScreenState();
}
class _SettingsScreenState extends State<SettingsScreen> {
  final _url = TextEditingController();
  @override void initState() { super.initState(); context.read<ApiClient>().getBaseUrl().then((v){ if(mounted) _url.text=v; }); }
  @override Widget build(BuildContext context) {
    return Padding(padding: const EdgeInsets.all(16), child: Column(children: [
      TextField(controller: _url, decoration: const InputDecoration(labelText: 'URL base da API', border: OutlineInputBorder())),
      const SizedBox(height: 12),
      FilledButton(onPressed: () async { final api = context.read<ApiClient>(); final messenger = ScaffoldMessenger.of(context); await api.setBaseUrl(_url.text.trim()); messenger.showSnackBar(const SnackBar(content: Text('Salvo'))); }, child: const Text('Salvar')),
      const SizedBox(height: 24),
      const ListTile(title: Text('Modo offline/online'), subtitle: Text('O app guarda dados no SQLite local e enfileira operações quando offline. Ao detectar rede, sincroniza automaticamente.')),
    ]));
  }
}
