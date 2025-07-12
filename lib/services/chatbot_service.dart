import 'package:dialogflow_flutter/dialogflowFlutter.dart';
import 'package:dialogflow_flutter/language.dart';
class ChatbotService {
  String getResponse(String query) {
    query = query.toLowerCase();
    if (query.contains('craving') || query.contains('smoke')) {
      return 'Try a deep breathing exercise or drink a glass of water to distract yourself!';
    } else if (query.contains('motivation') || query.contains('why')) {
      return 'Quitting improves your lung health, saves money, and boosts your energy. Keep going!';
    } else if (query.contains('progress') || query.contains('how am i')) {
      return 'Let me check your progress... You’re doing great! Check your dashboard for details.';
    } else {
      return 'I’m here to help! Try asking about cravings, motivation, or your progress.';
    }
  }
}