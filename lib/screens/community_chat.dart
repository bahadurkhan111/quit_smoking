import 'package:flutter/material.dart';
import 'package:firebase_database/firebase_database.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:provider/provider.dart';

class CommunityChatScreen extends StatefulWidget {
  @override
  _CommunityChatScreenState createState() => _CommunityChatScreenState();
}

class _CommunityChatScreenState extends State<CommunityChatScreen> {
  final DatabaseReference _chatRef = FirebaseDatabase.instance.ref(
    'chats/public',
  );
  final TextEditingController _messageController = TextEditingController();

  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final userId = authService.currentUser!.uid;

    return Scaffold(
      appBar: AppBar(title: Text('Community Chat')),
      body: FutureBuilder<bool>(
        future: authService.isPremiumUser(userId),
        builder: (context, snapshot) {
          if (!snapshot.hasData)
            return Center(child: CircularProgressIndicator());
          final isPremium = snapshot.data!;
          return Column(
            children: [
              Expanded(
                child: StreamBuilder(
                  stream: _chatRef
                      .orderByChild('timestamp')
                      .limitToLast(50)
                      .onValue,
                  builder: (context, AsyncSnapshot<DatabaseEvent> snapshot) {
                    if (!snapshot.hasData)
                      return Center(child: CircularProgressIndicator());
                    final messages = snapshot.data!.snapshot.children;
                    return ListView.builder(
                      itemCount: messages.length,
                      itemBuilder: (context, index) {
                        final message = messages.elementAt(index).value as Map;
                        return ListTile(
                          title: Text(message['user']),
                          subtitle: Text(message['text']),
                        );
                      },
                    );
                  },
                ),
              ),
              Padding(
                padding: EdgeInsets.all(8.0),
                child: Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _messageController,
                        decoration: InputDecoration(
                          labelText: isPremium
                              ? 'Send a message'
                              : 'Upgrade to Premium to chat',
                          border: OutlineInputBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                          enabled: isPremium,
                        ),
                      ),
                    ),
                    IconButton(
                      icon: Icon(
                        Icons.send,
                        color: Theme.of(context).colorScheme.primary,
                      ),
                      onPressed: isPremium
                          ? () async {
                              if (_messageController.text.isNotEmpty) {
                                await _chatRef.push().set({
                                  'user':
                                      authService.currentUser?.email ??
                                      'Anonymous',
                                  'text': _messageController.text,
                                  'timestamp':
                                      DateTime.now().millisecondsSinceEpoch,
                                });
                                _messageController.clear();
                              }
                            }
                          : null,
                    ),
                  ],
                ),
              ),
            ],
          );
        },
      ),
    );
  }
}
