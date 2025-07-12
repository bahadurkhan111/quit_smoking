import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:your_app/models/quit_progress.dart';
import 'package:your_app/models/craving_entry.dart';

class DataService {
  final FirebaseFirestore _firestore = FirebaseFirestore.instance;

  // Save quit progress
  Future<void> saveQuitProgress(String userId, QuitProgress progress) async {
    await _firestore
        .collection('users')
        .doc(userId)
        .collection('progress')
        .doc('current')
        .set(progress.toJson());
  }

  // Log craving entry
  Future<void> logCraving(String userId, CravingEntry entry) async {
    await _firestore
        .collection('users')
        .doc(userId)
        .collection('cravings')
        .add(entry.toJson());
  }

  // Get smoke-free days
  Future<int> getSmokeFreeDays(String userId) async {
    var doc = await _firestore
        .collection('users')
        .doc(userId)
        .collection('progress')
        .doc('current')
        .get();
    if (!doc.exists) return 0;
    final quitDate = DateTime.parse(doc.data()!['quitDate']);
    return DateTime.now().difference(quitDate).inDays;
  }

  // Get craving entries
  Future<List<CravingEntry>> getCravingEntries(String userId) async {
    var snapshot = await _firestore
        .collection('users')
        .doc(userId)
        .collection('cravings')
        .orderBy('timestamp', descending: true)
        .get();
    return snapshot.docs
        .map((doc) => CravingEntry(
              timestamp: DateTime.parse(doc['timestamp']),
              trigger: doc['trigger'],
              intensity: doc['intensity'],
            ))
        .toList();
  }
}