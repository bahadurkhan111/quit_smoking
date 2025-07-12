import 'package:flutter/material.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/chatbot_service.dart';
import 'package:quit_smoking_app/lib/services/payment_service.dart';
import 'package:provider/provider.dart';

class PremiumFeaturesScreen extends StatelessWidget {
  final PaymentService _paymentService = PaymentService();
  final ChatbotService _chatbotService = ChatbotService();
  final TextEditingController _chatController = TextEditingController();

  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final userId = authService.currentUser!.uid;

    return Scaffold(
      appBar: AppBar(
        title: Text('Premium Features'),
        backgroundColor: Theme.of(context).colorScheme.primary,
      ),
      body: FutureBuilder<bool>(
        future: authService.isPremiumUser(userId),
        builder: (context, snapshot) {
          if (!snapshot.hasData) return Center(child: CircularProgressIndicator());
          final isPremium = snapshot.data!;
          return Column(
            children: [
              Expanded(
                child: ListView(
                  padding: EdgeInsets.all(16),
                  children: [
                    _buildFeatureCard(
                      context,
                      title: 'AI Quit Coach',
                      subtitle: 'Get personalized advice to stay smoke-free.',
                      onTap: isPremium
                          ? () {
                              showDialog(
                                context: context,
                                builder: (context) => _buildChatDialog(context),
                              );
                            }
                          : () => _showPremiumPrompt(context),
                    ),
                    _buildFeatureCard(
                      context,
                      title: 'Breathing Exercises',
                      subtitle: 'Guided exercises to manage stress.',
                      onTap: isPremium
                          ? () => Navigator.pushNamed(context, '/breathing')
                          : () => _showPremiumPrompt(context),
                    ),
                    _buildFeatureCard(
                      context,
                      title: 'Advanced Analytics',
                      subtitle: 'Detailed insights into your craving patterns.',
                      onTap: isPremium
                          ? () => Navigator.pushNamed(context, '/analytics')
                          : () => _showPremiumPrompt(context),
                    ),
                  ],
                ),
              ),
              if (!isPremium)
                Padding(
                  padding: EdgeInsets.all(16),
                  child: ElevatedButton(
                    onPressed: () async {
                      bool success = await _paymentService.purchasePremium(userId);
                      if (success) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(content: Text('Premium Unlocked!')),
                        );
                      } else {
                        ScaffoldMessenger.of(context).showSnackBar(
                          SnackBar(content: Text('Purchase failed')),
                        );
                      }
                    },
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Theme.of(context).colorScheme.primary,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                    child: Text('Upgrade to Premium'),
                  ),
                ),
            ],
          );
        },
      ),
    );
  }

  Widget _buildFeatureCard(BuildContext context,
      {required String title, required String subtitle, required VoidCallback onTap}) {
    return Card(
      child: ListTile(
        title: Text(title, style: TextStyle(fontWeight: FontWeight.bold)),
        subtitle: Text(subtitle),
        trailing: Icon(Icons.arrow_forward_ios, color: Theme.of(context).colorScheme.primary),
        onTap: onTap,
      ),
    );
  }

11:56 AM PKT on Sunday, July 06, 2025
  Widget _buildChatDialog(BuildContext context) {
    return AlertDialog(
      title: Text('AI Quit Coach'),
      content: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          TextField(
            controller: _chatController,
            decoration: InputDecoration(
              labelText: 'Ask for help...',
              border: OutlineInputBorder(borderRadius: BorderRadius.circular(12)),
            ),
          ),
          SizedBox(height: 16),
          Text(_chatbotService.getResponse(_chatController.text.isEmpty ? 'help' : _chatController.text)),
        ],
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: Text('Close'),
        ),
      ],
    );
  }

  void _showPremiumPrompt(BuildContext context) {
    showDialog(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('Premium Feature'),
        content: Text('This feature is available with a Premium subscription.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: Text('Cancel'),
          ),
          TextButton(
            onPressed: () async {
              Navigator.pop(context);
              bool success = await _paymentService.purchasePremium(Provider.of<AuthService>(context, listen: false).currentUser!.uid);
              if (success) {
                ScaffoldMessenger.of(context).showSnackBar(
                  SnackBar(content: Text('Premium Unlocked!')),
                );
              }
            },
            child: Text('Upgrade Now'),
          ),
        ],
      ),
    );
  }
}