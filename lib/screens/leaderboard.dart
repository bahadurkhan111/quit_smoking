import 'package:flutter/material.dart';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/payment_service.dart';

class LeaderboardScreen extends StatefulWidget {
  @override
  _LeaderboardScreenState createState() => _LeaderboardScreenState();
}

class _LeaderboardScreenState extends State<LeaderboardScreen>
    with SingleTickerProviderStateMixin {
  late TabController _tabController;
  final PaymentService _paymentService = PaymentService();
  bool _isPremium = false;
  String? _userId;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 3, vsync: this);
    WidgetsBinding.instance.addPostFrameCallback((_) => _checkPremium());
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  Future<void> _checkPremium() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    _userId = auth.currentUser!.uid;
    final premium = await _paymentService.isPremiumUser(_userId!);
    if (mounted) setState(() => _isPremium = premium);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0D1117),
      appBar: AppBar(
        backgroundColor: const Color(0xFF161B22),
        title: const Text('Leaderboard',
            style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
        bottom: TabBar(
          controller: _tabController,
          indicatorColor: Colors.amber,
          labelColor: Colors.white,
          unselectedLabelColor: Colors.white54,
          tabs: const [
            Tab(text: 'Streak'),
            Tab(text: 'Coins'),
            Tab(text: 'Challenges'),
          ],
        ),
      ),
      body: _isPremium
          ? TabBarView(
              controller: _tabController,
              children: [
                _buildLeaderboardTab('smokeFreeDays', 'days smoke-free'),
                _buildLeaderboardTab('coinBalance', 'QuitCoins'),
                _buildLeaderboardTab('challengesCompleted', 'challenges'),
              ],
            )
          : _buildPremiumGate(),
    );
  }

  Widget _buildLeaderboardTab(String field, String unit) {
    return StreamBuilder<QuerySnapshot>(
      stream: FirebaseFirestore.instance
          .collection('users')
          .orderBy(field, descending: true)
          .limit(50)
          .snapshots(),
      builder: (context, snapshot) {
        if (!snapshot.hasData) {
          return const Center(child: CircularProgressIndicator());
        }
        final docs = snapshot.data!.docs;
        return ListView.builder(
          padding: const EdgeInsets.all(16),
          itemCount: docs.length,
          itemBuilder: (context, index) {
            final data = docs[index].data() as Map<String, dynamic>;
            final isCurrentUser = docs[index].id == _userId;
            return _buildLeaderboardRow(
              rank: index + 1,
              name: data['displayName'] as String? ?? 'Anonymous',
              value: (data[field] as int?) ?? 0,
              unit: unit,
              isCurrentUser: isCurrentUser,
            );
          },
        );
      },
    );
  }

  Widget _buildLeaderboardRow({
    required int rank,
    required String name,
    required int value,
    required String unit,
    required bool isCurrentUser,
  }) {
    Color rankColor = Colors.white54;
    Widget rankWidget = Text(
      '#$rank',
      style: TextStyle(
          color: rankColor, fontWeight: FontWeight.bold, fontSize: 16),
    );

    if (rank == 1) {
      rankColor = const Color(0xFFFFD700);
      rankWidget = const Text('🥇', style: TextStyle(fontSize: 22));
    } else if (rank == 2) {
      rankWidget = const Text('🥈', style: TextStyle(fontSize: 22));
    } else if (rank == 3) {
      rankWidget = const Text('🥉', style: TextStyle(fontSize: 22));
    }

    return AnimatedContainer(
      duration: const Duration(milliseconds: 200),
      margin: const EdgeInsets.only(bottom: 8),
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      decoration: BoxDecoration(
        color: isCurrentUser
            ? const Color(0xFF6C63FF).withOpacity(0.2)
            : const Color(0xFF1A1F2E),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(
          color: isCurrentUser
              ? const Color(0xFF6C63FF)
              : const Color(0xFF2D3561),
        ),
      ),
      child: Row(
        children: [
          SizedBox(width: 36, child: rankWidget),
          const SizedBox(width: 12),
          CircleAvatar(
            radius: 18,
            backgroundColor: const Color(0xFF252A3D),
            child: Text(
              name.isNotEmpty ? name[0].toUpperCase() : '?',
              style: const TextStyle(color: Colors.white),
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  isCurrentUser ? '$name (You)' : name,
                  style: TextStyle(
                    color: isCurrentUser ? const Color(0xFF6C63FF) : Colors.white,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                Text('$value $unit',
                    style: const TextStyle(
                        color: Colors.white54, fontSize: 12)),
              ],
            ),
          ),
          if (rank <= 3)
            Container(
              padding:
                  const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                color: rank == 1
                    ? Colors.amber.withOpacity(0.15)
                    : Colors.white.withOpacity(0.08),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Text(
                rank == 1 ? 'Champion' : rank == 2 ? 'Runner-up' : 'Bronze',
                style: TextStyle(
                    color: rank == 1 ? Colors.amber : Colors.white70,
                    fontSize: 11,
                    fontWeight: FontWeight.bold),
              ),
            ),
        ],
      ),
    );
  }

  Widget _buildPremiumGate() {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(32),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                color: Colors.amber.withOpacity(0.1),
                shape: BoxShape.circle,
              ),
              child: const Icon(Icons.emoji_events,
                  size: 60, color: Colors.amber),
            ),
            const SizedBox(height: 20),
            const Text(
              'Leaderboard is a Pro Feature',
              style: TextStyle(
                  color: Colors.white,
                  fontSize: 22,
                  fontWeight: FontWeight.bold),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 12),
            const Text(
              'Compete with others in the community and see where you rank on the global smoke-free leaderboard.',
              textAlign: TextAlign.center,
              style: TextStyle(color: Colors.white60, fontSize: 14),
            ),
            const SizedBox(height: 28),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton(
                onPressed: () =>
                    Navigator.pushNamed(context, '/subscription_plans'),
                style: ElevatedButton.styleFrom(
                  backgroundColor: const Color(0xFF6C63FF),
                  padding: const EdgeInsets.symmetric(vertical: 14),
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(12)),
                ),
                child: const Text(
                  'Upgrade to Pro',
                  style: TextStyle(
                      color: Colors.white,
                      fontSize: 16,
                      fontWeight: FontWeight.bold),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
