import 'package:flutter/material.dart';
import 'package:quit_smoking_app/lib/screens/dashboard.dart';
import 'package:quit_smoking_app/lib/screens/craving_diary.dart';
import 'package:quit_smoking_app/lib/screens/community_chat.dart';
import 'package:quit_smoking_app/lib/screens/achievements.dart';
import 'package:quit_smoking_app/lib/screens/premium_features.dart';

class HomeScreen extends StatefulWidget {
  @override
  _HomeScreenState createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _currentIndex = 0;

  final List<Widget> _screens = [
    DashboardScreen(),
    CravingDiaryScreen(),
    CommunityChatScreen(),
    AchievementsScreen(),
    PremiumFeaturesScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: _screens[_currentIndex],
      bottomNavigationBar: BottomNavigationBar(
        currentIndex: _currentIndex,
        onTap: (index) => setState(() => _currentIndex = index),
        items: [
          BottomNavigationBarItem(
            icon: Icon(Icons.dashboard),
            label: 'Dashboard',
          ),
          BottomNavigationBarItem(icon: Icon(Icons.book), label: 'Diary'),
          BottomNavigationBarItem(icon: Icon(Icons.group), label: 'Community'),
          BottomNavigationBarItem(
            icon: Icon(Icons.star),
            label: 'Achievements',
          ),
          BottomNavigationBarItem(icon: Icon(Icons.lock), label: 'Premium'),
        ],
        selectedItemColor: Theme.of(context).colorScheme.primary,
        unselectedItemColor: Colors.grey,
        showUnselectedLabels: true,
      ),
    );
  }
}
