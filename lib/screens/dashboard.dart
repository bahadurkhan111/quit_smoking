import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/data_service.dart';
import 'package:quit_smoking_app/lib/models/quit_progress.dart';
import 'package:lottie/lottie.dart';

class DashboardScreen extends StatelessWidget {
  final List<Map<String, dynamic>> healthMilestones = [
    {'days': 1, 'milestone': 'Heart rate and blood pressure begin to normalize'},
    {'days': 2, 'milestone': 'Carbon monoxide levels in blood drop to normal'},
    {'days': 7, 'milestone': 'Lung function improves by up to 30%'},
  ];

  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final dataService = DataService();
    final user = authService.currentUser;

    return Scaffold(
      appBar: AppBar(title: Text('QuitNow Dashboard')),
      floatingActionButton: FloatingActionButton(
        onPressed: () => Navigator.pushNamed(context, '/craving_diary'),
        child: Icon(Icons.add),
        backgroundColor: Theme.of(context).colorScheme.primary,
      ),
      body: FutureBuilder<int>(
        future: dataService.getSmokeFreeDays(user!.uid),
        builder: (context, snapshot) {
          if (!snapshot.hasData) return Center(child: CircularProgressIndicator());
          final smokeFreeDays = snapshot.data!;
          return SingleChildScrollView(
            padding: EdgeInsets.all(16),
            child: Column(
              children: [
                _buildProgressCard(context, 'Smoke-Free Days', '$smokeFreeDays'),
                _buildProgressCard(context, 'Cigarettes Avoided',
                    '${QuitProgress(
                      quitDate: DateTime.now().subtract(Duration(days: smokeFreeDays)),
                      cigarettesPerDay: 10,
                      costPerPack: 7.0,
                      cigarettesPerPack: 20,
                    ).cigarettesAvoided}'),
                _buildProgressCard(context, 'Money Saved',
                    '\$${QuitProgress(
                      quitDate: DateTime.now().subtract(Duration(days: smokeFreeDays)),
                      cigarettesPerDay: 10,
                      costPerPack: 7.0,
                      cigarettesPerPack: 20,
                    ).moneySaved.toStringAsFixed(2)}'),
                SizedBox(height: 16),
                Text('Health Milestones', style: Theme.of(context).textTheme.headlineSmall),
                ...healthMilestones
                    .where((milestone) => smokeFreeDays >= milestone['days'])
                    .map((milestone) => _buildMilestoneCard(context, milestone['milestone'])),
                FutureBuilder<bool>(
                  future: authService.isPremiumUser(user.uid),
                  builder: (context, snapshot) {
                    if (!snapshot.hasData) return SizedBox.shrink();
                    final isPremium = snapshot.data!;
                    return _buildPremiumButton(
                      context,
                      isPremium ? 'Advanced Analytics' : 'Upgrade to Premium',
                      isPremium ? '/analytics' : '/premium',
                    );
                  },
                ),
              ],
            ),
          );
        },
      ),
    );
  }

  Widget _buildProgressCard(BuildContext context, String title, String value) {
    return Card(
      child: Padding(
        padding: EdgeInsets.all(16),
        child: Row(
          children: [
            Lottie.asset('assets/animation_progress.json', width: 50),
            SizedBox(width: 16),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: Theme.of(context).textTheme.titleMedium),
                Text(value, style: Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.bold)),
              ],
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildMilestoneCard(BuildContext context, String milestone) {
    return Card(
      child: ListTile(
        leading: Icon(Icons.check_circle, color: Theme.of(context).colorScheme.primary),
        title: Text(milestone),
      ),
    );
  }

  Widget _buildPremiumButton(BuildContext context, String text, String route) {
    return ElevatedButton(
      onPressed: () => Navigator.pushNamed(context, route),
      style: ElevatedButton.styleFrom(
        backgroundColor: Theme.of(context).color Ascending at line 1, column 1
        backgroundColor: Theme.of(context).colorScheme.primary,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
      ),
      child: Text(text),
    );
  }
}