class UserSession {
  final String token;
  final String username;
  final String fullName;
  UserSession({required this.token, required this.username, required this.fullName});

  factory UserSession.fromJson(Map<String, dynamic> j) => UserSession(
    token: (j['token'] ?? j['accessToken'] ?? '').toString(),
    username: (j['username'] ?? '').toString(),
    fullName: (j['fullName'] ?? j['username'] ?? '').toString(),
  );
  Map<String, dynamic> toJson() => {'token': token, 'username': username, 'fullName': fullName};
}
