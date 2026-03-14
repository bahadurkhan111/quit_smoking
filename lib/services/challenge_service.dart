import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'coins_service.dart';

class DailyChallenge {
  final String id;
  final String title;
  final String description;
  final int coinReward;
  final String type; // 'checkin' | 'breathing' | 'diary' | 'community' | 'streak'
  final IconData? icon;

  const DailyChallenge({
    required this.id,
    required this.title,
    required this.description,
    required this.coinReward,
    required this.type,
    this.icon,
  });
}

class ChallengeService {
  final FirebaseFirestore _firestore = FirebaseFirestore.instance;
  final CoinsService _coinsService = CoinsService();

  /// Returns today's challenges (static catalogue, same for all users).
  List<DailyChallenge> getTodaysChallenges() {
    return const [
      DailyChallenge(
        id: 'daily_checkin',
        title: 'Daily Check-In',
        description: 'Open the app and log your smoke-free status today.',
        coinReward: 10,
        type: 'checkin',
      ),
      DailyChallenge(
        id: 'log_craving',
        title: 'Track a Craving',
        description: 'Record a craving entry in your diary.',
        coinReward: 15,
        type: 'diary',
      ),
      DailyChallenge(
        id: 'breathing_session',
        title: 'Breathing Break',
        description: 'Complete one guided breathing exercise.',
        coinReward: 20,
        type: 'breathing',
      ),
      DailyChallenge(
        id: 'community_post',
        title: 'Community Support',
        description: 'Send an encouraging message in the community chat.',
        coinReward: 15,
        type: 'community',
      ),
      DailyChallenge(
        id: 'no_smoke_day',
        title: 'Smoke-Free Day',
        description: 'Stay smoke-free for the entire day.',
        coinReward: 25,
        type: 'streak',
      ),
    ];
  }

  /// Returns completed challenge IDs for today.
  Future<Set<String>> getCompletedToday(String userId) async {
    final today = DateTime.now().toIso8601String().substring(0, 10);
    final snap = await _firestore
        .collection('users')
        .doc(userId)
        .collection('challenge_completions')
        .where('date', isEqualTo: today)
        .get();
    return snap.docs.map((d) => d['challengeId'] as String).toSet();
  }

  /// Marks a challenge as complete and awards coins. Returns false if already done.
  Future<bool> completeChallenge(String userId, DailyChallenge challenge) async {
    final today = DateTime.now().toIso8601String().substring(0, 10);
    final existing = await _firestore
        .collection('users')
        .doc(userId)
        .collection('challenge_completions')
        .where('date', isEqualTo: today)
        .where('challengeId', isEqualTo: challenge.id)
        .get();

    if (existing.docs.isNotEmpty) return false;

    await _firestore
        .collection('users')
        .doc(userId)
        .collection('challenge_completions')
        .add({
      'challengeId': challenge.id,
      'date': today,
      'timestamp': FieldValue.serverTimestamp(),
      'coinsEarned': challenge.coinReward,
    });

    await _coinsService.addCoins(
      userId,
      challenge.coinReward,
      'Challenge: ${challenge.title}',
    );

    return true;
  }

  /// Returns total challenges completed by the user (all time).
  Future<int> getTotalCompleted(String userId) async {
    final snap = await _firestore
        .collection('users')
        .doc(userId)
        .collection('challenge_completions')
        .count()
        .get();
    return snap.count ?? 0;
  }

  /// Returns total coins earned from challenges.
  Future<int> getTotalCoinsFromChallenges(String userId) async {
    final snap = await _firestore
        .collection('users')
        .doc(userId)
        .collection('challenge_completions')
        .get();
    return snap.docs.fold<int>(
        0, (sum, doc) => sum + ((doc['coinsEarned'] as int?) ?? 0));
  }
}
