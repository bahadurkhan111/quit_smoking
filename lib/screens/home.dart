import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:google_mobile_ads/google_mobile_ads.dart';
import 'package:quit_smoking_app/lib/screens/dashboard.dart';
import 'package:quit_smoking_app/lib/screens/craving_diary.dart';
import 'package:quit_smoking_app/lib/screens/community_chat.dart';
import 'package:quit_smoking_app/lib/screens/achievements.dart';
import 'package:quit_smoking_app/lib/screens/premium_features.dart';
import 'package:quit_smoking_app/lib/screens/daily_challenges.dart';
import 'package:quit_smoking_app/lib/screens/leaderboard.dart';
import 'package:quit_smoking_app/lib/screens/reward_store.dart';
import 'package:quit_smoking_app/lib/screens/wellness_shop.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/ad_service.dart';
import 'package:quit_smoking_app/lib/services/payment_service.dart';
import 'package:quit_smoking_app/lib/services/coins_service.dart';

class HomeScreen extends StatefulWidget {
  @override
  _HomeScreenState createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  int _currentIndex = 0;
  final AdService _adService = AdService();
  bool _isPremium = false;
  int _coinBalance = 0;
  String? _userId;

  final List<Widget> _screens = [
    DashboardScreen(),
    DailyChallengesScreen(),
    CommunityChatScreen(),
    AchievementsScreen(),
    PremiumFeaturesScreen(),
  ];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _initAdAndStatus());
  }

  Future<void> _initAdAndStatus() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    _userId = auth.currentUser?.uid;
    if (_userId == null) return;

    final paymentService = PaymentService();
    final coinsService = CoinsService();

    final results = await Future.wait([
      paymentService.isPremiumUser(_userId!),
      coinsService.getBalance(_userId!),
    ]);

    _isPremium = results[0] as bool;
    _coinBalance = results[1] as int;

    if (!_isPremium) {
      await _adService.loadBannerAd();
    }

    // Claim daily check-in coins
    final claimed = await coinsService.claimDailyCheckIn(_userId!);
    if (claimed && mounted) {
      final newBalance = await coinsService.getBalance(_userId!);
      setState(() => _coinBalance = newBalance);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Row(
            children: const [
              Icon(Icons.monetization_on, color: Colors.amber),
              SizedBox(width: 8),
              Text('+10 QuitCoins for today\'s check-in!'),
            ],
          ),
          backgroundColor: const Color(0xFF1A1F2E),
          behavior: SnackBarBehavior.floating,
          duration: const Duration(seconds: 3),
        ),
      );
    }

    if (mounted) setState(() {});
  }

  @override
  void dispose() {
    _adService.disposeBanner();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Column(
        children: [
          Expanded(child: _screens[_currentIndex]),
          // Show banner ad for free users
          if (!_isPremium && _adService.isBannerLoaded)
            SizedBox(
              height: 50,
              child: AdWidget(ad: _adService.bannerAd!),
            ),
        ],
      ),
      drawer: _buildDrawer(context),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _currentIndex,
        onDestinationSelected: (index) =>
            setState(() => _currentIndex = index),
        backgroundColor: Theme.of(context).colorScheme.surface,
        indicatorColor:
            Theme.of(context).colorScheme.primaryContainer,
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.dashboard_outlined),
            selectedIcon: Icon(Icons.dashboard),
            label: 'Home',
          ),
          NavigationDestination(
            icon: Icon(Icons.flag_outlined),
            selectedIcon: Icon(Icons.flag),
            label: 'Challenges',
          ),
          NavigationDestination(
            icon: Icon(Icons.group_outlined),
            selectedIcon: Icon(Icons.group),
            label: 'Community',
          ),
          NavigationDestination(
            icon: Icon(Icons.star_outline),
            selectedIcon: Icon(Icons.star),
            label: 'Achievements',
          ),
          NavigationDestination(
            icon: Icon(Icons.workspace_premium_outlined),
            selectedIcon: Icon(Icons.workspace_premium),
            label: 'Premium',
          ),
        ],
      ),
    );
  }

  Widget _buildDrawer(BuildContext context) {
    return Drawer(
      backgroundColor: const Color(0xFF161B22),
      child: ListView(
        padding: EdgeInsets.zero,
        children: [
          DrawerHeader(
            decoration: const BoxDecoration(
              gradient: LinearGradient(
                colors: [Color(0xFF6C63FF), Color(0xFF3A86FF)],
              ),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                const CircleAvatar(
                  radius: 28,
                  backgroundColor: Colors.white24,
                  child: Icon(Icons.person, color: Colors.white, size: 32),
                ),
                const SizedBox(height: 8),
                const Text('QuitNow',
                    style: TextStyle(
                        color: Colors.white,
                        fontSize: 20,
                        fontWeight: FontWeight.bold)),
                Row(
                  children: [
                    const Icon(Icons.monetization_on,
                        color: Colors.amber, size: 16),
                    const SizedBox(width: 4),
                    Text('$_coinBalance QuitCoins',
                        style: const TextStyle(
                            color: Colors.amber, fontSize: 13)),
                  ],
                ),
              ],
            ),
          ),
          _drawerItem(
            icon: Icons.store,
            label: 'Reward Store',
            onTap: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/reward_store');
            },
          ),
          _drawerItem(
            icon: Icons.emoji_events,
            label: 'Leaderboard',
            onTap: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/leaderboard');
            },
          ),
          _drawerItem(
            icon: Icons.spa,
            label: 'Wellness Shop',
            onTap: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/wellness_shop');
            },
          ),
          _drawerItem(
            icon: Icons.subscriptions,
            label: 'Subscription Plans',
            onTap: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/subscription_plans');
            },
          ),
          const Divider(color: Color(0xFF2D3561)),
          _drawerItem(
            icon: Icons.air,
            label: 'Breathing Exercises',
            onTap: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/breathing');
            },
          ),
          _drawerItem(
            icon: Icons.bar_chart,
            label: 'Advanced Analytics',
            onTap: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/analytics');
            },
          ),
          const Divider(color: Color(0xFF2D3561)),
          _drawerItem(
            icon: Icons.logout,
            label: 'Sign Out',
            iconColor: Colors.redAccent,
            onTap: () async {
              final auth =
                  Provider.of<AuthService>(context, listen: false);
              await auth.signOut();
              Navigator.pushNamedAndRemoveUntil(
                  context, '/login', (_) => false);
            },
          ),
        ],
      ),
    );
  }

  ListTile _drawerItem({
    required IconData icon,
    required String label,
    required VoidCallback onTap,
    Color iconColor = Colors.white70,
  }) {
    return ListTile(
      leading: Icon(icon, color: iconColor),
      title:
          Text(label, style: const TextStyle(color: Colors.white70)),
      onTap: onTap,
    );
  }
}
