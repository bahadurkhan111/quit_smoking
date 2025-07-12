import 'package:flutter/material.dart';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:lottie/lottie.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:provider/provider.dart';

class AchievementsScreen extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final userId = authService.currentUser!.uid;

    return Scaffold(
      appBar: AppBar(title: Text('Achievements')),
      body: StreamBuilder(
        stream: FirebaseFirestore.instance
            .collection('users')
            .doc(userId)
            .collection('achievements')
            .snapshots(),
        builder: (context, AsyncSnapshot<QuerySnapshot> snapshot) {
          if (!snapshot.hasData)
            return Center(child: CircularProgressIndicator());
          final achievements = snapshot.data!.docs;
          return ListView.builder(
            padding: EdgeInsets.all(16),
            itemCount: achievements.length,
            itemBuilder: (context, index) {
              final achievement = achievements[index].data() as Map;
              return Card(
                child: ListTile(
                  leading: Lottie.asset(
                    'assets/badge_animation.json',
                    width: 50,
                  ),
                  title: Text(achievement['name']),
                  subtitle: Text(achievement['description']),
                ),
              );
            },
          );
        },
      ),
    );
  }
}
