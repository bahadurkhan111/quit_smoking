import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/coins_service.dart';
import 'package:quit_smoking_app/lib/services/payment_service.dart';

class _StoreItem {
  final String id;
  final String name;
  final String description;
  final int coinCost;
  final String? realPrice;
  final IconData icon;
  final Color color;
  final String category;
  final bool isPremiumOnly;

  const _StoreItem({
    required this.id,
    required this.name,
    required this.description,
    required this.coinCost,
    this.realPrice,
    required this.icon,
    required this.color,
    required this.category,
    this.isPremiumOnly = false,
  });
}

const _storeItems = [
  // ── Streak Protection ────────────────────────────────────────────────────
  _StoreItem(
    id: 'streak_shield_1d',
    name: 'Streak Shield (1 day)',
    description: 'Protect your smoke-free streak from a missed day.',
    coinCost: CoinsService.costStreakShield,
    icon: Icons.shield,
    color: Color(0xFF3A86FF),
    category: 'Protection',
  ),
  _StoreItem(
    id: 'streak_shield_3d',
    name: 'Streak Shield (3 days)',
    description: 'Three-day protection for your streak.',
    coinCost: 130,
    icon: Icons.shield_moon,
    color: Color(0xFF6C63FF),
    category: 'Protection',
  ),

  // ── Themes ───────────────────────────────────────────────────────────────
  _StoreItem(
    id: 'theme_ocean',
    name: 'Ocean Theme',
    description: 'Calm blue ocean colours for your app.',
    coinCost: CoinsService.costThemePack,
    icon: Icons.water,
    color: Color(0xFF0096C7),
    category: 'Themes',
  ),
  _StoreItem(
    id: 'theme_forest',
    name: 'Forest Theme',
    description: 'Fresh green forest palette.',
    coinCost: CoinsService.costThemePack,
    icon: Icons.park,
    color: Color(0xFF40916C),
    category: 'Themes',
  ),
  _StoreItem(
    id: 'theme_sunset',
    name: 'Sunset Theme',
    description: 'Warm sunset gradient theme.',
    coinCost: 200,
    icon: Icons.wb_twilight,
    color: Color(0xFFE76F51),
    category: 'Themes',
  ),

  // ── Premium trial ─────────────────────────────────────────────────────────
  _StoreItem(
    id: 'premium_trial_24h',
    name: 'Pro Trial (24 hours)',
    description: 'Unlock all Pro features for 24 hours.',
    coinCost: CoinsService.costPremiumTrial24h,
    icon: Icons.star,
    color: Color(0xFFFFD700),
    category: 'Premium',
  ),

  // ── Custom reminders ─────────────────────────────────────────────────────
  _StoreItem(
    id: 'custom_reminder',
    name: 'Custom Reminder',
    description: 'Set a personalised motivational reminder notification.',
    coinCost: CoinsService.costCustomReminder,
    icon: Icons.notifications_active,
    color: Color(0xFFFF6B6B),
    category: 'Personalization',
  ),
];

class RewardStoreScreen extends StatefulWidget {
  @override
  _RewardStoreScreenState createState() => _RewardStoreScreenState();
}

class _RewardStoreScreenState extends State<RewardStoreScreen>
    with SingleTickerProviderStateMixin {
  final CoinsService _coinsService = CoinsService();
  final PaymentService _paymentService = PaymentService();
  late TabController _tabController;
  int _coinBalance = 0;
  String? _userId;

  final List<String> _categories = [
    'All', 'Protection', 'Themes', 'Premium', 'Personalization'
  ];
  String _selectedCategory = 'All';

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 2, vsync: this);
    WidgetsBinding.instance.addPostFrameCallback((_) => _loadBalance());
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  Future<void> _loadBalance() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    _userId = auth.currentUser!.uid;
    final balance = await _coinsService.getBalance(_userId!);
    if (mounted) setState(() => _coinBalance = balance);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0D1117),
      appBar: AppBar(
        backgroundColor: const Color(0xFF161B22),
        title: const Text('Reward Store',
            style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
        actions: [
          Padding(
            padding: const EdgeInsets.only(right: 16),
            child: Chip(
              backgroundColor: Colors.amber.withOpacity(0.2),
              avatar: const Icon(Icons.monetization_on,
                  color: Colors.amber, size: 18),
              label: Text('$_coinBalance',
                  style: const TextStyle(
                      color: Colors.amber, fontWeight: FontWeight.bold)),
            ),
          ),
        ],
        bottom: TabBar(
          controller: _tabController,
          indicatorColor: const Color(0xFF6C63FF),
          labelColor: Colors.white,
          unselectedLabelColor: Colors.white54,
          tabs: const [
            Tab(text: 'Coin Shop'),
            Tab(text: 'Buy Coins'),
          ],
        ),
      ),
      body: TabBarView(
        controller: _tabController,
        children: [
          _buildCoinShop(),
          _buildBuyCoins(),
        ],
      ),
    );
  }

  Widget _buildCoinShop() {
    final filtered = _selectedCategory == 'All'
        ? _storeItems
        : _storeItems.where((i) => i.category == _selectedCategory).toList();

    return Column(
      children: [
        _buildCategoryFilter(),
        Expanded(
          child: GridView.builder(
            padding: const EdgeInsets.all(16),
            gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
              crossAxisCount: 2,
              crossAxisSpacing: 12,
              mainAxisSpacing: 12,
              childAspectRatio: 0.8,
            ),
            itemCount: filtered.length,
            itemBuilder: (context, index) =>
                _buildStoreItemCard(filtered[index]),
          ),
        ),
      ],
    );
  }

  Widget _buildCategoryFilter() {
    return SizedBox(
      height: 48,
      child: ListView.builder(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
        itemCount: _categories.length,
        itemBuilder: (context, index) {
          final cat = _categories[index];
          final isSelected = _selectedCategory == cat;
          return GestureDetector(
            onTap: () => setState(() => _selectedCategory = cat),
            child: Container(
              margin: const EdgeInsets.only(right: 8),
              padding:
                  const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              decoration: BoxDecoration(
                color: isSelected
                    ? const Color(0xFF6C63FF)
                    : const Color(0xFF1A1F2E),
                borderRadius: BorderRadius.circular(20),
                border: Border.all(
                  color: isSelected
                      ? const Color(0xFF6C63FF)
                      : const Color(0xFF2D3561),
                ),
              ),
              child: Text(cat,
                  style: TextStyle(
                    color: isSelected ? Colors.white : Colors.white54,
                    fontSize: 12,
                    fontWeight: isSelected
                        ? FontWeight.bold
                        : FontWeight.normal,
                  )),
            ),
          );
        },
      ),
    );
  }

  Widget _buildStoreItemCard(_StoreItem item) {
    final canAfford = _coinBalance >= item.coinCost;
    return Container(
      decoration: BoxDecoration(
        color: const Color(0xFF1A1F2E),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: const Color(0xFF2D3561)),
      ),
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: item.color.withOpacity(0.15),
              shape: BoxShape.circle,
            ),
            child: Icon(item.icon, color: item.color, size: 32),
          ),
          const SizedBox(height: 10),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 8),
            child: Text(
              item.name,
              textAlign: TextAlign.center,
              style: const TextStyle(
                  color: Colors.white,
                  fontSize: 13,
                  fontWeight: FontWeight.bold),
              maxLines: 2,
            ),
          ),
          const SizedBox(height: 4),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 8),
            child: Text(
              item.description,
              textAlign: TextAlign.center,
              style:
                  const TextStyle(color: Colors.white38, fontSize: 11),
              maxLines: 2,
            ),
          ),
          const SizedBox(height: 10),
          GestureDetector(
            onTap: canAfford ? () => _purchaseItem(item) : null,
            child: Container(
              padding:
                  const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              decoration: BoxDecoration(
                gradient: canAfford
                    ? LinearGradient(
                        colors: [item.color, item.color.withOpacity(0.6)])
                    : null,
                color: canAfford ? null : Colors.grey.withOpacity(0.3),
                borderRadius: BorderRadius.circular(20),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const Icon(Icons.monetization_on,
                      size: 14, color: Colors.amber),
                  const SizedBox(width: 4),
                  Text(
                    '${item.coinCost}',
                    style: TextStyle(
                      color: canAfford ? Colors.white : Colors.white38,
                      fontSize: 12,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 4),
        ],
      ),
    );
  }

  Future<void> _purchaseItem(_StoreItem item) async {
    final success =
        await _coinsService.spendCoins(_userId!, item.coinCost, item.name);
    if (success) {
      final balance = await _coinsService.getBalance(_userId!);
      setState(() => _coinBalance = balance);
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('${item.name} unlocked!'),
          backgroundColor: Colors.green,
        ),
      );
    } else {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Not enough QuitCoins!'),
          backgroundColor: Colors.red,
        ),
      );
    }
  }

  Widget _buildBuyCoins() {
    final coinPacks = [
      {
        'id': PaymentService.coins100Id,
        'label': '100 Coins',
        'price': '\$0.99',
        'bonus': '',
        'color': const Color(0xFF3A86FF),
        'icon': '🪙',
      },
      {
        'id': PaymentService.coins500Id,
        'label': '500 Coins',
        'price': '\$3.99',
        'bonus': 'Best Value',
        'color': const Color(0xFF6C63FF),
        'icon': '💰',
      },
      {
        'id': PaymentService.coins1200Id,
        'label': '1200 Coins',
        'price': '\$7.99',
        'bonus': '20% Bonus',
        'color': const Color(0xFFFFD700),
        'icon': '💎',
      },
    ];

    return ListView(
      padding: const EdgeInsets.all(20),
      children: [
        const Text(
          'Top up your QuitCoins to unlock rewards faster!',
          style: TextStyle(color: Colors.white60, fontSize: 14),
          textAlign: TextAlign.center,
        ),
        const SizedBox(height: 20),
        ...coinPacks.map((pack) => _buildCoinPackCard(pack)),
        const SizedBox(height: 20),
        Container(
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(
            color: const Color(0xFF1A1F2E),
            borderRadius: BorderRadius.circular(12),
            border: Border.all(color: const Color(0xFF2D3561)),
          ),
          child: Column(
            children: [
              const Icon(Icons.info_outline, color: Colors.white54),
              const SizedBox(height: 8),
              const Text(
                'Coins can also be earned for free by completing daily challenges, watching ads, or referring friends.',
                textAlign: TextAlign.center,
                style: TextStyle(color: Colors.white54, fontSize: 12),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildCoinPackCard(Map pack) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      decoration: BoxDecoration(
        color: const Color(0xFF1A1F2E),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: (pack['color'] as Color).withOpacity(0.4)),
      ),
      child: ListTile(
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
        leading: Text(pack['icon'] as String,
            style: const TextStyle(fontSize: 32)),
        title: Text(
          pack['label'] as String,
          style: const TextStyle(
              color: Colors.white, fontWeight: FontWeight.bold, fontSize: 16),
        ),
        subtitle: pack['bonus'] != ''
            ? Text(pack['bonus'] as String,
                style: TextStyle(
                    color: pack['color'] as Color, fontSize: 12))
            : null,
        trailing: ElevatedButton(
          onPressed: () => _buyCoins(pack['id'] as String),
          style: ElevatedButton.styleFrom(
            backgroundColor: pack['color'] as Color,
            shape:
                RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
          ),
          child: Text(pack['price'] as String,
              style: const TextStyle(
                  color: Colors.white, fontWeight: FontWeight.bold)),
        ),
      ),
    );
  }

  Future<void> _buyCoins(String productId) async {
    final success =
        await _paymentService.purchasePlan(_userId!, productId);
    if (success) {
      await _loadBalance();
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
            content: Text('Coins added!'), backgroundColor: Colors.green),
      );
    }
  }
}
