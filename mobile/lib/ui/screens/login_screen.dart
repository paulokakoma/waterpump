import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../data/remote/api_client.dart';
import '../../providers/auth_provider.dart';

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key});
  @override State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _user = TextEditingController();
  final _pass = TextEditingController();
  final _baseUrl = TextEditingController();
  bool loadedUrl = false;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (!loadedUrl) {
      loadedUrl = true;
      context.read<ApiClient>().getBaseUrl().then((v) { if (mounted) setState(() => _baseUrl.text = v); });
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    return Scaffold(
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 420),
          child: Card(
            margin: const EdgeInsets.all(24),
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Column(mainAxisSize: MainAxisSize.min, children: [
                const Icon(Icons.local_shipping, size: 56, color: Colors.blue),
                const SizedBox(height: 12),
                Text('Waterpump Entregador', style: Theme.of(context).textTheme.headlineSmall),
                const SizedBox(height: 24),
                TextField(controller: _baseUrl, decoration: const InputDecoration(labelText: 'URL da API', border: OutlineInputBorder())),
                const SizedBox(height: 12),
                TextField(controller: _user, decoration: const InputDecoration(labelText: 'Usuário', border: OutlineInputBorder())),
                const SizedBox(height: 12),
                TextField(controller: _pass, obscureText: true, decoration: const InputDecoration(labelText: 'Senha', border: OutlineInputBorder())),
                const SizedBox(height: 16),
                if (auth.error != null) Padding(padding: const EdgeInsets.only(bottom: 8), child: Text(auth.error!, style: const TextStyle(color: Colors.red))),
                SizedBox(width: double.infinity, child: FilledButton(
                  onPressed: auth.loading ? null : () async {
                    final api = context.read<ApiClient>();
                    final authP = context.read<AuthProvider>();
                    final messenger = ScaffoldMessenger.of(context);
                    await api.setBaseUrl(_baseUrl.text.trim());
                    final ok = await authP.login(_user.text.trim(), _pass.text);
                    if (!ok) messenger.showSnackBar(const SnackBar(content: Text('Falha no login')));
                  },
                  child: auth.loading ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2)) : const Text('Entrar'),
                )),
              ]),
            ),
          ),
        ),
      ),
    );
  }
}
