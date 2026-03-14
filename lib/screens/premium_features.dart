import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/chatbot_service.dart';
import 'package:quit_smoking_app/lib/services/payment_service.dart';

class PremiumFeaturesScreen extends StatefulWidget {
  @override
  _PremiumFeaturesScreenState createState() => _PremiumFeaturesScreenState();
}

class _PremiumFeaturesScreenState extends State<PremiumFeaturesScreen> {
  final PaymentService _paymentService = PaymentService();
  final ChatbotService _chatbotService = ChatbotService();
  final TextEditingController _chatController = TextEditingController();
  SubscriptionTier _currentTier = SubscriptionTier.free;
  bool _isLoading = true;
  String? _userId;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _loadTier());
  }

  @override
  void dispose() {
    _chatController.dispose();
    super.dispose();
  }

  Future<void> _loadTier() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    _userId = auth.currentUser!.uid;
    final tier = await _paymentService.getUserTier(_userId!);
    if (mounted) {
      setState(() {
        _currentTier = tier;
        _isLoading = false;
      });
    }
  }

  bool get _isPremium =>
      _currentTier != SubscriptionTier.free;

  bool get _isPro =>
      _currentTier == SubscriptionTier.pro ||
      _currentTier == SubscriptionTier.lifetime;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Premium'),
        actions: [
          if (_isPremium)
            Padding(
              padding: const EdgeInsets.only(right: 12),
              child: Chip(
                label: Text(
                  _currentTier == SubscriptionTier.lifetime
                      ? '💎 Lifetime'
                      : _currentTier == SubscriptionTier.pro
                          ? '⭐ Pro'
                          : '🔑 Basic',
                  style: const TextStyle(
                      color: Colors.white, fontWeight: FontWeight.bold),
                ),
                backgroundColor: const Color(0xFF6C63FF),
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
                  if (!_isPremium) _buildUpgradeBanner(),
                  if (!_isPremium) const SizedBox(height: 16),
                  Text(
                    'Features',
                    style: Theme.of(context)
                        .textTheme
                        .titleLarge
                        ?.copyWith(fontWeight: FontWeight.bold),
                  ),
                  const SizedBox(height: 12),
                  _buildFeatureCard(
                    icon: Icons.smart_toy,
                    title: 'AI Quit Coach',
                    subtitle: 'Personalised advice to stay smoke-free.',
                    badge: 'Basic+',
                    badgeColor: const Color(0xFF3A86FF),
                    locked: !_isPremium,
                    onTap: _isPremium
                        ? () => _showChatDialog()
                        : () => _showUpgradePrompt('Basic'),
                  ),
                  _buildFeatureCard(
                    icon: Icons.air,
                    title: 'Guided Breathing',
                    subtitle: 'Calm cravings with 4-7-8 exercises.',
                    badge: 'Basic+',
                    badgeColor: const Color(0xFF3A86FF),
                    locked: !_isPremium,
                    onTap: _isPremium
                        ? () => Navigator.pushNamed(context, '/breathing')
                        : () => _showUpgradePrompt('Basic'),
                  ),
                  _buildFeatureCard(
                    icon: Icons.bar_chart,
                    title: 'Advanced Analytics',
                    subtitle: 'Deep insights into your craving patterns.',
                    badge: 'Basic+',
                    badgeColor: const Color(0xFF3A86FF),
                    locked: !_isPremium,
                    onTap: _isPremium
                        ? () => Navigator.pushNamed(context, '/analytics')
                        : () => _showUpgradePrompt('Basic'),
                  ),
                  _buildFeatureCard(
                    icon: Icons.emoji_events,
                    title: 'Leaderboard',
                    subtitle: 'Compete with others globally.',
                    badge: 'Pro',
                    badgeColor: const Color(0xFF6C63FF),
                    locked: !_isPro,
                    onTap: _isPro
                        ? () => Navigator.pushNamed(context, '/leaderboard')
                        : () => _showUpgradePrompt('Pro'),
                  ),
                  _buildFeatureCard(
                    icon: Icons.picture_as_pdf,
                    title: 'PDF Health Report',
                    subtitle: 'Export your progress as a detailed report.',
                    badge: 'Pro',
                    badgeColor: const Color(0xFF6C63FF),
                    locked: !_isPro,
                    onTap: _isPro
                        ? () => Navigator.pushNamed(context, '/analytics')
                        : () => _showUpgradePrompt('Pro'),
                  ),
                  _buildFeatureCard(
                    icon: Icons.shield,
                    title: 'Streak Protection',
                    subtitle: 'Never lose your smoke-free streak.',
                    badge: 'Pro',
                    badgeColor: const Color(0xFF6C63FF),
                    locked: !_isPro,
                    onTap: _isPro
                        ? () =>
                            Navigator.pushNamed(context, '/reward_store')
                        : () => _showUpgradePrompt('Pro'),
                  ),
                  const SizedBox(height: 20),
                  if (!_isPremium || _currentTier == SubscriptionTier.basic)
                    _buildPlanCTASection(),
                ],
              ),
            ),
    );
  }

  Widget _buildUpgradeBanner() {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          colors: [Color(0xFF6C63FF), Color(0xFF9B59B6)],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
        borderRadius: BorderRadius.circular(16),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            '🚀 Unlock Your Full Potential',
            style: TextStyle(
                color: Colors.white,
                fontSize: 18,
                fontWeight: FontWeight.bold),
          ),
          const SizedBox(height: 6),
          const Text(
            'Get AI coaching, analytics, leaderboards, and more.',
            style: TextStyle(color: Colors.white70),
          ),
          const SizedBox(height: 14),
          ElevatedButton(
            onPressed: () =>
                Navigator.pushNamed(context, '/subscription_plans'),
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.white,
              foregroundColor: const Color(0xFF6C63FF),
              shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(10)),
            ),
            child: const Text('See Plans',
                style: TextStyle(fontWeight: FontWeight.bold)),
          ),
        ],
      ),
    );
  }

  Widget _buildFeatureCard({
    required IconData icon,
    required String title,
    required String subtitle,
    required String badge,
    required Color badgeColor,
    required bool locked,
    required VoidCallback onTap,
  }) {
    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      child: ListTile(
        leading: CircleAvatar(
          backgroundColor:
              locked ? Colors.grey.withOpacity(0.1) : badgeColor.withOpacity(0.15),
          child: Icon(icon, color: locked ? Colors.grey : badgeColor),
        ),
        title: Text(title,
            style: TextStyle(
                fontWeight: FontWeight.bold,
                color: locked ? Colors.grey : null)),
        subtitle: Text(subtitle,
            style: TextStyle(color: locked ? Colors.grey : null)),
        trailing: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              padding:
                  const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
              decoration: BoxDecoration(
                color: locked
                    ? Colors.grey.withOpacity(0.2)
                    : badgeColor.withOpacity(0.15),
                borderRadius: BorderRadius.circular(8),
              ),
              child: Text(
                badge,
                style: TextStyle(
                  color: locked ? Colors.grey : badgeColor,
                  fontSize: 11,
                  fontWeight: FontWeight.bold,
                ),
              ),
            ),
            const SizedBox(width: 8),
            Icon(locked ? Icons.lock_outline : Icons.arrow_forward_ios,
                color: locked ? Colors.grey : badgeColor, size: 16),
          ],
        ),
        onTap: onTap,
      ),
    );
  }

  Widget _buildPlanCTASection() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          _currentTier == SubscriptionTier.basic
              ? 'Upgrade to Pro for more features'
              : 'Choose the right plan for you',
          style: Theme.of(context)
              .textTheme
              .titleMedium
              ?.copyWith(fontWeight: FontWeight.bold),
        ),
        const SizedBox(height: 12),
        SizedBox(
          width: double.infinity,
          child: ElevatedButton.icon(
            onPressed: () =>
                Navigator.pushNamed(context, '/subscription_plans'),
            icon: const Icon(Icons.workspace_premium),
            label: Text(_currentTier == SubscriptionTier.basic
                ? 'Upgrade to Pro'
                : 'View All Plans'),
            style: ElevatedButton.styleFrom(
              backgroundColor: const Color(0xFF6C63FF),
              foregroundColor: Colors.white,
              padding: const EdgeInsets.symmetric(vertical: 14),
              shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(12)),
            ),
          ),
        ),
      ],
    );
  }

  void _showChatDialog() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: const Color(0xFF161B22),
      shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(top: Radius.circular(20))),
      builder: (context) => Padding(
        padding: EdgeInsets.only(
          left: 16,
          right: 16,
          top: 16,
          bottom: MediaQuery.of(context).viewInsets.bottom + 16,
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('AI Quit Coach',
                style: TextStyle(
                    color: Colors.white,
                    fontSize: 18,
                    fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            TextField(
              controller: _chatController,
              style: const TextStyle(color: Colors.white),
              decoration: InputDecoration(
                hintText: 'Ask for help with cravings...',
                hintStyle: const TextStyle(color: Colors.white38),
                filled: true,
                fillColor: const Color(0xFF1A1F2E),
                border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(12),
                    borderSide: BorderSide.none),
              ),
            ),
            const SizedBox(height: 12),
            StatefulBuilder(
              builder: (context, setLocalState) => Column(
                children: [
                  Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: const Color(0xFF1A1F2E),
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Text(
                      _chatbotService.getResponse(
                        _chatController.text.isEmpty
                            ? 'help'
                            : _chatController.text,
                      ),
                      style: const TextStyle(color: Colors.white70),
                    ),
                  ),
                  const SizedBox(height: 10),
                  SizedBox(
                    width: double.infinity,
                    child: ElevatedButton(
                      onPressed: () => setLocalState(() {}),
                      style: ElevatedButton.styleFrom(
                        backgroundColor: const Color(0xFF6C63FF),
                        shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(10)),
                      ),
                      child: const Text('Ask',
                          style: TextStyle(color: Colors.white)),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  void _showUpgradePrompt(String requiredPlan) {
    showDialog(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('$requiredPlan Feature'),
        content: Text(
            'This feature requires a $requiredPlan subscription or higher.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel'),
          ),
          ElevatedButton(
            onPressed: () {
              Navigator.pop(context);
              Navigator.pushNamed(context, '/subscription_plans');
            },
            style: ElevatedButton.styleFrom(
                backgroundColor: const Color(0xFF6C63FF)),
            child: const Text('See Plans',
                style: TextStyle(color: Colors.white)),
          ),
        ],
      ),
    );
  }
}
