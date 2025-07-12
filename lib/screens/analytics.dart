import 'package:flutter/material.dart';
import 'package:quit_smoking_app/lib/services/data_service.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';

class AnalyticsScreen extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final dataService = DataService();
    final userId = authService.currentUser!.uid;

    return Scaffold(
      appBar: AppBar(title: Text('Advanced Analytics')),
      body: FutureBuilder<List<CravingEntry>>(
        future: dataService.getCravingEntries(userId),
        builder: (context, snapshot) {
          if (!snapshot.hasData) return Center(child: CircularProgressIndicator());
          final entries = snapshot.data!;
          // Simple analytics: Count cravings by intensity
          final intensityCounts = {'Low': 0, 'Medium': 0, 'High': 0};
          for (var entry in entries) {
            intensityCounts[entry.intensity] = (intensityCounts[entry.intensity] ?? 0) + 1;
          }
          return ListView(
            padding: EdgeInsets.all(16),
            children: [
              Text('Craving Intensity Breakdown', style: Theme.of(context).textTheme.headlineSmall),
              ...intensityCounts.entries.map((entry) => ListTile(
                    title: Text(entry.key),
                    subtitle: Text('Occurrences: ${entry.value}'),
                  )),
            ],
          );
        },
      ),
    );
  }
}