import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/challenge_service.dart';
import 'package:quit_smoking_app/lib/services/coins_service.dart';
import 'package:quit_smoking_app/lib/services/ad_service.dart';

class DailyChallengesScreen extends StatefulWidget {
  @override
  _DailyChallengesScreenState createState() => _DailyChallengesScreenState();
}

class _DailyChallengesScreenState extends State<DailyChallengesScreen>
    with SingleTickerProviderStateMixin {
  final ChallengeService _challengeService = ChallengeService();
  final CoinsService _coinsService = CoinsService();
  final AdService _adService = AdService();
  late AnimationController _controller;
  Set<String> _completedIds = {};
  int _coinBalance = 0;
  bool _isLoading = true;
  String? _userId;

  @override
  void initState() {
    super.initState();
    _controller =
        AnimationController(vsync: this, duration: const Duration(milliseconds: 600));
    _adService.loadRewardedAd();
    WidgetsBinding.instance.addPostFrameCallback((_) => _loadData());
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  Future<void> _loadData() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    _userId = auth.currentUser!.uid;
    final completed = await _challengeService.getCompletedToday(_userId!);
    final balance = await _coinsService.getBalance(_userId!);
    if (mounted) {
      setState(() {
        _completedIds = completed;
        _coinBalance = balance;
        _isLoading = false;
      });
    }
  }

  Future<void> _completeChallenge(DailyChallenge challenge) async {
    if (_completedIds.contains(challenge.id)) return;
    final success =
        await _challengeService.completeChallenge(_userId!, challenge);
    if (success) {
      final balance = await _coinsService.getBalance(_userId!);
      setState(() {
        _completedIds.add(challenge.id);
        _coinBalance = balance;
      });
      _showRewardAnimation(challenge.coinReward);
    }
  }

  void _showRewardAnimation(int coins) {
    showDialog(
      context: context,
      barrierDismissible: false,
      builder: (context) => _RewardPopup(
        coins: coins,
        onDone: () => Navigator.pop(context),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final challenges = _challengeService.getTodaysChallenges();
    final completed = _completedIds.length;
    final total = challenges.length;

    return Scaffold(
      backgroundColor: const Color(0xFF0D1117),
      appBar: AppBar(
        backgroundColor: const Color(0xFF161B22),
        title: const Text('Daily Challenges',
            style: TextStyle(color: Colors.white)),
        actions: [
          Padding(
            padding: const EdgeInsets.only(right: 16),
            child: Row(
              children: [
                const Icon(Icons.monetization_on, color: Colors.amber),
                const SizedBox(width: 4),
                Text(
                  '$_coinBalance',
                  style: const TextStyle(
                      color: Colors.amber,
                      fontWeight: FontWeight.bold,
                      fontSize: 16),
                ),
              ],
            ),
          ),
        ],
      ),
      body: _isLoading
          ? const Center(child: CircularProgressIndicator())
          : SingleChildScrollView(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _buildProgressHeader(completed, total),
                  const SizedBox(height: 20),
                  _buildStreakBanner(),
                  const SizedBox(height: 20),
                  const Text(
                    "Today's Challenges",
                    style: TextStyle(
                        color: Colors.white,
                        fontSize: 18,
                        fontWeight: FontWeight.bold),
                  ),
                  const SizedBox(height: 12),
                  ...challenges.map((c) => _buildChallengeCard(c)),
                  const SizedBox(height: 20),
                  _buildBonusCoinsSection(),
                ],
              ),
            ),
    );
  }

  Widget _buildProgressHeader(int completed, int total) {
    final progress = total == 0 ? 0.0 : completed / total;
    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          colors: [Color(0xFF6C63FF), Color(0xFF3A86FF)],
        ),
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                '$completed / $total Completed',
                style: const TextStyle(
                    color: Colors.white,
                    fontSize: 22,
                    fontWeight: FontWeight.bold),
              ),
              Text(
                '${(progress * 100).toInt()}%',
                style: const TextStyle(
                    color: Colors.white70,
                    fontSize: 16,
                    fontWeight: FontWeight.bold),
              ),
            ],
          ),
          const SizedBox(height: 12),
          ClipRRect(
            borderRadius: BorderRadius.circular(8),
            child: LinearProgressIndicator(
              value: progress,
              backgroundColor: Colors.white24,
              valueColor:
                  const AlwaysStoppedAnimation<Color>(Colors.amber),
              minHeight: 10,
            ),
          ),
          const SizedBox(height: 8),
          Text(
            completed == total
                ? '🎉 All challenges done! Come back tomorrow!'
                : 'Complete all for a ${total * 15 + 10} coin bonus!',
            style: const TextStyle(color: Colors.white70, fontSize: 12),
          ),
        ],
      ),
    );
  }

  Widget _buildStreakBanner() {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      decoration: BoxDecoration(
        color: const Color(0xFF1E2A38),
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: const Color(0xFF2D4A6B)),
      ),
      child: Row(
        children: [
          const Text('🔥', style: TextStyle(fontSize: 28)),
          const SizedBox(width: 12),
          const Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Daily Streak',
                    style: TextStyle(
                        color: Colors.white, fontWeight: FontWeight.bold)),
                Text('Complete challenges to grow your streak!',
                    style: TextStyle(color: Colors.white54, fontSize: 12)),
              ],
            ),
          ),
          TextButton(
            onPressed: () => Navigator.pushNamed(context, '/leaderboard'),
            child: const Text('View',
                style: TextStyle(color: Color(0xFF6C63FF))),
          ),
        ],
      ),
    );
  }

  Widget _buildChallengeCard(DailyChallenge challenge) {
    final isDone = _completedIds.contains(challenge.id);
    return AnimatedContainer(
      duration: const Duration(milliseconds: 300),
      margin: const EdgeInsets.only(bottom: 10),
      decoration: BoxDecoration(
        color: isDone ? const Color(0xFF1A2E1A) : const Color(0xFF1A1F2E),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: isDone
              ? Colors.green.withOpacity(0.5)
              : const Color(0xFF2D3561),
        ),
      ),
      child: ListTile(
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
        leading: CircleAvatar(
          backgroundColor:
              isDone ? Colors.green.withOpacity(0.2) : const Color(0xFF252A3D),
          child: Icon(
            isDone ? Icons.check : _typeIcon(challenge.type),
            color: isDone ? Colors.green : const Color(0xFF6C63FF),
          ),
        ),
        title: Text(
          challenge.title,
          style: TextStyle(
            color: isDone ? Colors.white54 : Colors.white,
            fontWeight: FontWeight.w600,
            decoration: isDone ? TextDecoration.lineThrough : null,
          ),
        ),
        subtitle: Text(challenge.description,
            style: const TextStyle(color: Colors.white38, fontSize: 12)),
        trailing: isDone
            ? const Icon(Icons.check_circle, color: Colors.green)
            : GestureDetector(
                onTap: () => _completeChallenge(challenge),
                child: Container(
                  padding: const EdgeInsets.symmetric(
                      horizontal: 12, vertical: 6),
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(
                        colors: [Color(0xFF6C63FF), Color(0xFF3A86FF)]),
                    borderRadius: BorderRadius.circular(20),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      const Icon(Icons.monetization_on,
                          size: 14, color: Colors.amber),
                      const SizedBox(width: 4),
                      Text('+${challenge.coinReward}',
                          style: const TextStyle(
                              color: Colors.white,
                              fontSize: 12,
                              fontWeight: FontWeight.bold)),
                    ],
                  ),
                ),
              ),
      ),
    );
  }

  Widget _buildBonusCoinsSection() {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: const Color(0xFF1A1F2E),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: const Color(0xFF2D3561)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Earn More Coins',
              style: TextStyle(
                  color: Colors.white,
                  fontWeight: FontWeight.bold,
                  fontSize: 15)),
          const SizedBox(height: 12),
          _buildBonusRow(
            icon: Icons.play_circle_fill,
            iconColor: Colors.redAccent,
            label: 'Watch a short video ad',
            coins: '+${CoinsService.coinsPerRewardedAd}',
            onTap: () {
              if (_adService.isRewardedAdReady) {
                _adService.showRewardedAd(onRewarded: () async {
                  await _coinsService.addCoins(
                      _userId!, CoinsService.coinsPerRewardedAd, 'Rewarded ad');
                  final balance = await _coinsService.getBalance(_userId!);
                  if (mounted) setState(() => _coinBalance = balance);
                  _showRewardAnimation(CoinsService.coinsPerRewardedAd);
                });
              } else {
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(content: Text('No ad available right now.')),
                );
              }
            },
          ),
          const Divider(color: Color(0xFF2D3561)),
          _buildBonusRow(
            icon: Icons.store,
            iconColor: Colors.amber,
            label: 'Buy a coin pack',
            coins: '100+',
            onTap: () => Navigator.pushNamed(context, '/reward_store'),
          ),
          const Divider(color: Color(0xFF2D3561)),
          _buildBonusRow(
            icon: Icons.people_alt,
            iconColor: Colors.green,
            label: 'Refer a friend',
            coins: '+${CoinsService.coinsPerReferral}',
            onTap: () => Navigator.pushNamed(context, '/wellness_shop'),
          ),
        ],
      ),
    );
  }

  Widget _buildBonusRow({
    required IconData icon,
    required Color iconColor,
    required String label,
    required String coins,
    required VoidCallback onTap,
  }) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(8),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 8),
        child: Row(
          children: [
            Icon(icon, color: iconColor, size: 22),
            const SizedBox(width: 12),
            Expanded(
                child: Text(label,
                    style: const TextStyle(color: Colors.white70))),
            Container(
              padding:
                  const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                color: Colors.amber.withOpacity(0.15),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Text(coins,
                  style: const TextStyle(
                      color: Colors.amber,
                      fontWeight: FontWeight.bold,
                      fontSize: 12)),
            ),
            const SizedBox(width: 8),
            const Icon(Icons.chevron_right, color: Colors.white38, size: 18),
          ],
        ),
      ),
    );
  }

  IconData _typeIcon(String type) {
    switch (type) {
      case 'breathing':
        return Icons.air;
      case 'diary':
        return Icons.book;
      case 'community':
        return Icons.group;
      case 'streak':
        return Icons.local_fire_department;
      default:
        return Icons.check;
    }
  }
}

class _RewardPopup extends StatefulWidget {
  final int coins;
  final VoidCallback onDone;

  const _RewardPopup({required this.coins, required this.onDone});

  @override
  __RewardPopupState createState() => __RewardPopupState();
}

class __RewardPopupState extends State<_RewardPopup>
    with SingleTickerProviderStateMixin {
  late AnimationController _anim;
  late Animation<double> _scale;

  @override
  void initState() {
    super.initState();
    _anim = AnimationController(
        vsync: this, duration: const Duration(milliseconds: 500));
    _scale = CurvedAnimation(parent: _anim, curve: Curves.elasticOut);
    _anim.forward();
    Future.delayed(const Duration(seconds: 2), widget.onDone);
  }

  @override
  void dispose() {
    _anim.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Dialog(
      backgroundColor: Colors.transparent,
      child: ScaleTransition(
        scale: _scale,
        child: Container(
          padding: const EdgeInsets.all(32),
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              colors: [Color(0xFF6C63FF), Color(0xFFFFD700)],
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
            ),
            borderRadius: BorderRadius.circular(24),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Text('🎉', style: TextStyle(fontSize: 48)),
              const SizedBox(height: 8),
              const Text('Challenge Complete!',
                  style: TextStyle(
                      color: Colors.white,
                      fontSize: 20,
                      fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  const Icon(Icons.monetization_on,
                      color: Colors.amber, size: 28),
                  const SizedBox(width: 6),
                  Text('+${widget.coins} QuitCoins',
                      style: const TextStyle(
                          color: Colors.white,
                          fontSize: 22,
                          fontWeight: FontWeight.bold)),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
