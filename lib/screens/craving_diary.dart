import 'package:flutter/material.dart';
import 'package:quit_smoking_app/lib/services/data_service.dart';
import 'package:quit_smoking_app/lib/models/craving_entry.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';

class CravingDiaryScreen extends StatefulWidget {
  @override
  _CravingDiaryScreenState createState() => _CravingDiaryScreenState();
}

class _CravingDiaryScreenState extends State<CravingDiaryScreen> {
  final TextEditingController _triggerController = TextEditingController();
  final TextEditingController _intensityController = TextEditingController();

  @override
  Widget build(BuildContext context) {
    final authService = Provider.of<AuthService>(context);
    final dataService = DataService();
    final userId = authService.currentUser!.uid;

    return Scaffold(
      appBar: AppBar(title: Text('Craving Diary')),
      body: Column(
        children: [
          Padding(
            padding: EdgeInsets.all(16),
            child: Column(
              children: [
                TextField(
                  controller: _triggerController,
                  decoration: InputDecoration(
                    labelText: 'Trigger (e.g., Stress, Social)',
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(12),
                    ),
                  ),
                ),
                SizedBox(height: 16),
                TextField(
                  controller: _intensityController,
                  decoration: InputDecoration(
                    labelText: 'Intensity (Low, Medium, High)',
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(12),
                    ),
                  ),
                ),
                SizedBox(height: 16),
                ElevatedButton(
                  onPressed: () async {
                    final entry = CravingEntry(
                      timestamp: DateTime.now(),
                      trigger: _triggerController.text,
                      intensity: _intensityController.text,
                    );
                    await dataService.logCraving(userId, entry);
                    _triggerController.clear();
                    _intensityController.clear();
                    ScaffoldMessenger.of(
                      context,
                    ).showSnackBar(SnackBar(content: Text('Craving logged')));
                  },
                  child: Text('Log Craving'),
                ),
              ],
            ),
          ),
          Expanded(
            child: FutureBuilder<List<CravingEntry>>(
              future: dataService.getCravingEntries(userId),
              builder: (context, snapshot) {
                if (!snapshot.hasData)
                  return Center(child: CircularProgressIndicator());
                final entries = snapshot.data!;
                return ListView.builder(
                  itemCount: entries.length,
                  itemBuilder: (context, index) {
                    final entry = entries[index];
                    return ListTile(
                      title: Text(entry.trigger),
                      subtitle: Text('${entry.intensity} - ${entry.timestamp}'),
                    );
                  },
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}
