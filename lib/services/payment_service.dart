import 'package:in_app_purchase/in_app_purchase.dart';
import 'package:cloud_firestore/cloud_firestore.dart';

/// Subscription tiers
enum SubscriptionTier { free, basic, pro, lifetime }

class SubscriptionPlan {
  final String id;
  final String name;
  final String price;
  final String billingPeriod;
  final String description;
  final List<String> features;
  final SubscriptionTier tier;

  const SubscriptionPlan({
    required this.id,
    required this.name,
    required this.price,
    required this.billingPeriod,
    required this.description,
    required this.features,
    required this.tier,
  });
}

class PaymentService {
  final InAppPurchase _inAppPurchase = InAppPurchase.instance;

  // ── Product IDs ────────────────────────────────────────────────────────────
  static const String basicMonthlyId = 'quitnow_basic_monthly';
  static const String proMonthlyId = 'quitnow_pro_monthly';
  static const String proYearlyId = 'quitnow_pro_yearly';
  static const String lifetimeId = 'quitnow_lifetime';

  // Coin packs (consumable)
  static const String coins100Id = 'quitnow_coins_100';
  static const String coins500Id = 'quitnow_coins_500';
  static const String coins1200Id = 'quitnow_coins_1200';

  static const Set<String> _allProductIds = {
    basicMonthlyId,
    proMonthlyId,
    proYearlyId,
    lifetimeId,
    coins100Id,
    coins500Id,
    coins1200Id,
  };

  // ── Plan catalogue ─────────────────────────────────────────────────────────

  static const List<SubscriptionPlan> plans = [
    SubscriptionPlan(
      id: '',
      name: 'Free',
      price: '\$0',
      billingPeriod: 'Forever',
      description: 'Start your smoke-free journey',
      tier: SubscriptionTier.free,
      features: [
        'Smoke-free day counter',
        'Basic craving diary',
        'Community chat',
        'Daily check-in',
        'Earn QuitCoins',
      ],
    ),
    SubscriptionPlan(
      id: basicMonthlyId,
      name: 'Basic',
      price: '\$2.99',
      billingPeriod: '/month',
      description: 'Boost your willpower',
      tier: SubscriptionTier.basic,
      features: [
        'Everything in Free',
        'Guided breathing exercises',
        'Advanced craving analytics',
        'No banner ads',
        '50 bonus QuitCoins/month',
      ],
    ),
    SubscriptionPlan(
      id: proMonthlyId,
      name: 'Pro',
      price: '\$7.99',
      billingPeriod: '/month',
      description: 'Full quit-smoking toolkit',
      tier: SubscriptionTier.pro,
      features: [
        'Everything in Basic',
        'AI Quit Coach (unlimited)',
        'Leaderboard & streaks',
        'PDF health reports',
        '2× daily coin earnings',
        'Priority community badge',
        '150 bonus QuitCoins/month',
      ],
    ),
    SubscriptionPlan(
      id: lifetimeId,
      name: 'Lifetime',
      price: '\$49.99',
      billingPeriod: 'one-time',
      description: 'Pay once, quit forever',
      tier: SubscriptionTier.lifetime,
      features: [
        'All Pro features forever',
        'Exclusive lifetime badge',
        'Early access to new features',
        '500 bonus QuitCoins immediately',
        'Never pay again',
      ],
    ),
  ];

  // ── Purchase helpers ───────────────────────────────────────────────────────

  Future<bool> purchasePlan(String userId, String productId) async {
    final bool available = await _inAppPurchase.isAvailable();
    if (!available) return false;

    final ProductDetailsResponse response =
        await _inAppPurchase.queryProductDetails({productId});
    if (response.productDetails.isEmpty) return false;

    final PurchaseParam purchaseParam = PurchaseParam(
      productDetails: response.productDetails.first,
    );

    final isConsumable = [coins100Id, coins500Id, coins1200Id].contains(productId);
    bool success;
    if (isConsumable) {
      success = await _inAppPurchase.buyConsumable(purchaseParam);
    } else {
      success = await _inAppPurchase.buyNonConsumable(purchaseParam);
    }

    if (success) {
      await _applyPurchase(userId, productId);
    }
    return success;
  }

  /// Legacy method kept for backwards compatibility.
  Future<bool> purchasePremium(String userId) =>
      purchasePlan(userId, proMonthlyId);

  Future<void> _applyPurchase(String userId, String productId) async {
    final ref = FirebaseFirestore.instance.collection('users').doc(userId);
    switch (productId) {
      case basicMonthlyId:
        await ref.update({'subscriptionTier': 'basic', 'isPremium': true});
        break;
      case proMonthlyId:
        await ref.update({'subscriptionTier': 'pro', 'isPremium': true});
        break;
      case proYearlyId:
        await ref.update({'subscriptionTier': 'pro', 'isPremium': true});
        break;
      case lifetimeId:
        await ref.update({
          'subscriptionTier': 'lifetime',
          'isPremium': true,
          'coinBalance': FieldValue.increment(500),
        });
        break;
      case coins100Id:
        await ref.update({'coinBalance': FieldValue.increment(100)});
        break;
      case coins500Id:
        await ref.update({'coinBalance': FieldValue.increment(500)});
        break;
      case coins1200Id:
        await ref.update({'coinBalance': FieldValue.increment(1200)});
        break;
    }
  }

  Stream<List<PurchaseDetails>> get purchaseUpdates =>
      _inAppPurchase.purchaseStream;

  Future<bool> isPremiumUser(String userId) async {
    var doc = await FirebaseFirestore.instance
        .collection('users')
        .doc(userId)
        .get();
    return doc.data()?['isPremium'] ?? false;
  }

  Future<SubscriptionTier> getUserTier(String userId) async {
    var doc = await FirebaseFirestore.instance
        .collection('users')
        .doc(userId)
        .get();
    final tier = doc.data()?['subscriptionTier'] as String?;
    switch (tier) {
      case 'basic':
        return SubscriptionTier.basic;
      case 'pro':
        return SubscriptionTier.pro;
      case 'lifetime':
        return SubscriptionTier.lifetime;
      default:
        return SubscriptionTier.free;
    }
  }
}
