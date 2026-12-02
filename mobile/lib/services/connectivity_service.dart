import 'dart:async';
import 'package:connectivity_plus/connectivity_plus.dart';
import '../core/network_status.dart';

class ConnectivityService {
  final Connectivity _connectivity = Connectivity();
  final _controller = StreamController<NetworkMode>.broadcast();
  Stream<NetworkMode> get stream => _controller.stream;
  NetworkMode _mode = NetworkMode.offline;
  NetworkMode get mode => _mode;
  StreamSubscription? _sub;

  Future<void> start() async {
    final initial = await _connectivity.checkConnectivity();
    _set(_from(initial));
    _sub = _connectivity.onConnectivityChanged.listen((r) => _set(_from(r)));
  }

  NetworkMode _from(List<ConnectivityResult> results) {
    final hasNet = results.any((r) => r != ConnectivityResult.none);
    return hasNet ? NetworkMode.online : NetworkMode.offline;
  }

  void _set(NetworkMode m) {
    if (m == _mode) return;
    _mode = m;
    _controller.add(m);
  }

  Future<void> dispose() async { await _sub?.cancel(); await _controller.close(); }
}
