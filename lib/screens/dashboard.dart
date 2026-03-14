import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/data_service.dart';
import 'package:quit_smoking_app/lib/services/coins_service.dart';
import 'package:quit_smoking_app/lib/services/challenge_service.dart';
import 'package:quit_smoking_app/lib/models/quit_progress.dart';
import 'package:lottie/lottie.dart';

class DashboardScreen extends StatefulWidget {
  @override
  _DashboardScreenState createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  final CoinsService _coinsService = CoinsService();
  final ChallengeService _challengeService = ChallengeService();
  int _coinBalance = 0;
  int _completedChallenges = 0;
  int _totalChallenges = 0;

  final List<Map<String, dynamic>> healthMilestones = [
    {'days': 1, 'milestone': 'Heart rate and blood pressure begin to normalize'},
    {'days': 2, 'milestone': 'Carbon monoxide levels in blood drop to normal'},
    {'days': 7, 'milestone': 'Lung function improves by up to 30%'},
    {'days': 14, 'milestone': 'Circulation improves significantly'},
    {'days': 30, 'milestone': 'Coughing and shortness of breath decrease'},
    {'days': 90, 'milestone': 'Lung cilia regrow, reducing risk of infection'},
    {'days': 365, 'milestone': 'Heart disease risk cut by half'},
  ];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _loadExtras());
  }

  Future<void> _loadExtras() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    final userId = auth.currentUser?.uid;
    if (userId == null) return;

    final challenges = _challengeService.getTodaysChallenges();
    final completed = await _challengeService.getCompletedToday(userId);
    final balance = await _coinsService.getBalance(userId);

    if (mounted) {
      setState(() {
        _coinBalance = balance;
        _completedChallenges = completed.length;
        _totalChallenges = challenges.length;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final dataService = DataService();
    final user = authService.currentUser;

    return Scaffold(
      appBar: AppBar(
        title: const Text('QuitNow'),
        actions: [
          // Coins balance chip
          GestureDetector(
            onTap: () => Navigator.pushNamed(context, '/reward_store'),
            child: Padding(
              padding: const EdgeInsets.only(right: 8),
              child: Chip(
                avatar: const Icon(Icons.monetization_on,
                    color: Colors.amber, size: 16),
                label: Text(
                  '$_coinBalance',
                  style: const TextStyle(
                      color: Colors.amber, fontWeight: FontWeight.bold),
                ),
                backgroundColor:
                    Colors.amber.withOpacity(0.15),
                padding: EdgeInsets.zero,
              ),
            ),
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => Navigator.pushNamed(context, '/craving_diary'),
        icon: const Icon(Icons.add),
        label: const Text('Log Craving'),
        backgroundColor: Theme.of(context).colorScheme.primary,
      ),
      body: FutureBuilder<int>(
        future: dataService.getSmokeFreeDays(user!.uid),
        builder: (context, snapshot) {
          if (!snapshot.hasData) {
            return const Center(child: CircularProgressIndicator());
          }
          final smokeFreeDays = snapshot.data!;
          final progress = QuitProgress(
            quitDate:
                DateTime.now().subtract(Duration(days: smokeFreeDays)),
            cigarettesPerDay: 10,
            costPerPack: 7.0,
            cigarettesPerPack: 20,
          );
          return RefreshIndicator(
            onRefresh: _loadExtras,
            child: SingleChildScrollView(
              physics: const AlwaysScrollableScrollPhysics(),
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // ── Hero progress card ───────────────────────────────────
                  _buildHeroCard(context, smokeFreeDays),
                  const SizedBox(height: 16),
                  // ── Stats row ────────────────────────────────────────────
                  Row(
                    children: [
                      Expanded(
                        child: _buildStatCard(
                          context,
                          icon: Icons.smoke_free,
                          label: 'Cigarettes Avoided',
                          value: '${progress.cigarettesAvoided}',
                          color: Colors.green,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: _buildStatCard(
                          context,
                          icon: Icons.savings,
                          label: 'Money Saved',
                          value:
                              '\$${progress.moneySaved.toStringAsFixed(2)}',
                          color: Colors.amber,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  // ── Daily challenges teaser ──────────────────────────────
                  _buildChallengeTeaser(context),
                  const SizedBox(height: 16),
                  // ── Health milestones ────────────────────────────────────
                  Text('Health Milestones',
                      style: Theme.of(context)
                          .textTheme
                          .headlineSmall
                          ?.copyWith(fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  ...healthMilestones
                      .map((m) => _buildMilestoneCard(
                            context,
                            milestone: m['milestone'],
                            days: m['days'],
                            reached: smokeFreeDays >= m['days'],
                          )),
                  const SizedBox(height: 16),
                  // ── Quick actions ────────────────────────────────────────
                  _buildQuickActions(context, authService, user.uid),
                  const SizedBox(height: 80),
                ],
              ),
            ),
          );
        },
      ),
    );
  }

  Widget _buildHeroCard(BuildContext context, int days) {
    return Container(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: [
            Theme.of(context).colorScheme.primary,
            Theme.of(context).colorScheme.secondary,
          ],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(20),
        boxShadow: [
          BoxShadow(
            color: Theme.of(context)
                .colorScheme
                .primary
                .withOpacity(0.3),
            blurRadius: 16,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      padding: const EdgeInsets.all(20),
      child: Row(
        children: [
          Lottie.asset('assets/animation_progress.json', width: 80),
          const SizedBox(width: 16),
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Smoke-Free for',
                  style: TextStyle(color: Colors.white70, fontSize: 14)),
              Text(
                '$days',
                style: const TextStyle(
                    color: Colors.white,
                    fontSize: 52,
                    fontWeight: FontWeight.bold,
                    height: 1),
              ),
              const Text('days',
                  style: TextStyle(color: Colors.white70, fontSize: 18)),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildStatCard(
    BuildContext context, {
    required IconData icon,
    required String label,
    required String value,
    required Color color,
  }) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Icon(icon, color: color),
            const SizedBox(height: 8),
            Text(label,
                style:
                    Theme.of(context).textTheme.bodySmall),
            Text(value,
                style: Theme.of(context)
                    .textTheme
                    .titleLarge
                    ?.copyWith(fontWeight: FontWeight.bold, color: color)),
          ],
        ),
      ),
    );
  }

  Widget _buildChallengeTeaser(BuildContext context) {
    final progress =
        _totalChallenges == 0 ? 0.0 : _completedChallenges / _totalChallenges;
    return GestureDetector(
      onTap: () => Navigator.pushNamed(context, '/daily_challenges'),
      child: Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: const Color(0xFF1A1F2E),
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: const Color(0xFF6C63FF).withOpacity(0.4)),
        ),
        child: Row(
          children: [
            const Text('🏆', style: TextStyle(fontSize: 28)),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text('Daily Challenges',
                      style: TextStyle(
                          color: Colors.white, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 4),
                  Text(
                    '$_completedChallenges / $_totalChallenges completed today',
                    style:
                        const TextStyle(color: Colors.white54, fontSize: 12),
                  ),
                  const SizedBox(height: 6),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(4),
                    child: LinearProgressIndicator(
                      value: progress,
                      backgroundColor: Colors.white12,
                      valueColor: const AlwaysStoppedAnimation<Color>(
                          Color(0xFF6C63FF)),
                      minHeight: 6,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            const Icon(Icons.chevron_right, color: Colors.white38),
          ],
        ),
      ),
    );
  }

  Widget _buildMilestoneCard(
    BuildContext context, {
    required String milestone,
    required int days,
    required bool reached,
  }) {
    return AnimatedContainer(
      duration: const Duration(milliseconds: 300),
      margin: const EdgeInsets.only(bottom: 8),
      child: Card(
        color: reached
            ? Theme.of(context).colorScheme.primaryContainer.withOpacity(0.3)
            : null,
        child: ListTile(
          leading: Icon(
            reached ? Icons.check_circle : Icons.radio_button_unchecked,
            color: reached
                ? Theme.of(context).colorScheme.primary
                : Colors.grey,
          ),
          title: Text(
            milestone,
            style: TextStyle(
              color: reached ? null : Colors.grey,
            ),
          ),
          trailing: reached
              ? null
              : Text(
                  'Day $days',
                  style: const TextStyle(color: Colors.grey, fontSize: 12),
                ),
        ),
      ),
    );
  }

  Widget _buildQuickActions(
      BuildContext context, AuthService authService, String userId) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text('Quick Actions',
            style: Theme.of(context)
                .textTheme
                .headlineSmall
                ?.copyWith(fontWeight: FontWeight.bold)),
        const SizedBox(height: 12),
        Row(
          children: [
            Expanded(
              child: _actionButton(
                context,
                icon: Icons.air,
                label: 'Breathe',
                color: const Color(0xFF3A86FF),
                onTap: () => Navigator.pushNamed(context, '/breathing'),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _actionButton(
                context,
                icon: Icons.bar_chart,
                label: 'Analytics',
                color: const Color(0xFF6C63FF),
                onTap: () => Navigator.pushNamed(context, '/analytics'),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _actionButton(
                context,
                icon: Icons.spa,
                label: 'Wellness',
                color: const Color(0xFF40916C),
                onTap: () => Navigator.pushNamed(context, '/wellness_shop'),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _actionButton(
                context,
                icon: Icons.emoji_events,
                label: 'Ranks',
                color: Colors.amber,
                onTap: () => Navigator.pushNamed(context, '/leaderboard'),
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _actionButton(
    BuildContext context, {
    required IconData icon,
    required String label,
    required Color color,
    required VoidCallback onTap,
  }) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 12),
        decoration: BoxDecoration(
          color: color.withOpacity(0.12),
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: color.withOpacity(0.3)),
        ),
        child: Column(
          children: [
            Icon(icon, color: color, size: 22),
            const SizedBox(height: 4),
            Text(label,
                style: TextStyle(
                    color: color,
                    fontSize: 11,
                    fontWeight: FontWeight.bold)),
          ],
        ),
      ),
    );
  }
}
