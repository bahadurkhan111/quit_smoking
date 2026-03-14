import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Virtual currency system — users earn QuitCoins through healthy behaviour
/// and spend them in the Reward Store.
class CoinsService {
  final FirebaseFirestore _firestore = FirebaseFirestore.instance;

  // ── Earning events ──────────────────────────────────────────────────────
  static const int coinsPerDailyCheckIn = 10;
  static const int coinsPerChallengeComplete = 25;
  static const int coinsPerMilestone = 50;
  static const int coinsPerReferral = 100;
  static const int coinsPerRewardedAd = 15;

  // ── Store costs ─────────────────────────────────────────────────────────
  static const int costStreakShield = 50;
  static const int costThemePack = 150;
  static const int costCustomReminder = 75;
  static const int costPremiumTrial24h = 200;

  // ── Firestore helpers ────────────────────────────────────────────────────

  Future<int> getBalance(String userId) async {
    final doc = await _firestore.collection('users').doc(userId).get();
    return (doc.data()?['coinBalance'] as int?) ?? 0;
  }

  Stream<int> balanceStream(String userId) {
    return _firestore
        .collection('users')
        .doc(userId)
        .snapshots()
        .map((snap) => (snap.data()?['coinBalance'] as int?) ?? 0);
  }

  Future<void> addCoins(String userId, int amount, String reason) async {
    final ref = _firestore.collection('users').doc(userId);
    await _firestore.runTransaction((tx) async {
      final snap = await tx.get(ref);
      final current = (snap.data()?['coinBalance'] as int?) ?? 0;
      tx.update(ref, {'coinBalance': current + amount});
    });
    // Log transaction
    await _firestore
        .collection('users')
        .doc(userId)
        .collection('coin_transactions')
        .add({
      'amount': amount,
      'reason': reason,
      'timestamp': FieldValue.serverTimestamp(),
      'type': 'earn',
    });
  }

  /// Returns true if the spend was successful (sufficient balance).
  Future<bool> spendCoins(String userId, int amount, String reason) async {
    final ref = _firestore.collection('users').doc(userId);
    bool success = false;
    await _firestore.runTransaction((tx) async {
      final snap = await tx.get(ref);
      final current = (snap.data()?['coinBalance'] as int?) ?? 0;
      if (current >= amount) {
        tx.update(ref, {'coinBalance': current - amount});
        success = true;
      }
    });
    if (success) {
      await _firestore
          .collection('users')
          .doc(userId)
          .collection('coin_transactions')
          .add({
        'amount': -amount,
        'reason': reason,
        'timestamp': FieldValue.serverTimestamp(),
        'type': 'spend',
      });
    }
    return success;
  }

  // ── Daily check-in ───────────────────────────────────────────────────────

  Future<bool> claimDailyCheckIn(String userId) async {
    final prefs = await SharedPreferences.getInstance();
    final key = 'last_checkin_$userId';
    final lastCheckIn = prefs.getString(key);
    final today = DateTime.now().toIso8601String().substring(0, 10);
    if (lastCheckIn == today) return false; // already claimed

    await prefs.setString(key, today);
    await addCoins(userId, coinsPerDailyCheckIn, 'Daily check-in');
    return true;
  }

  Future<bool> hasClaimedTodayCheckIn(String userId) async {
    final prefs = await SharedPreferences.getInstance();
    final key = 'last_checkin_$userId';
    final lastCheckIn = prefs.getString(key);
    final today = DateTime.now().toIso8601String().substring(0, 10);
    return lastCheckIn == today;
  }

  // ── Streak shield ────────────────────────────────────────────────────────

  Future<bool> activateStreakShield(String userId) async {
    final success = await spendCoins(userId, costStreakShield, 'Streak shield');
    if (success) {
      await _firestore.collection('users').doc(userId).update({
        'streakShieldActive': true,
        'streakShieldExpiry': Timestamp.fromDate(
          DateTime.now().add(const Duration(hours: 24)),
        ),
      });
    }
    return success;
  }

  Future<bool> hasActiveStreakShield(String userId) async {
    final doc = await _firestore.collection('users').doc(userId).get();
    final expiry = doc.data()?['streakShieldExpiry'] as Timestamp?;
    if (expiry == null) return false;
    return expiry.toDate().isAfter(DateTime.now());
  }
}
