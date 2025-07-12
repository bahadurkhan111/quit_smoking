import 'package:flutter/material.dart';
import 'package:carousel_slider/carousel_slider.dart';
import 'package:quit_smoking_app/lib/services/data_service.dart';
import 'package:quit_smoking_app/lib/models/quit_progress.dart';
import 'package:lottie/lottie.dart';

class OnboardingScreen extends StatefulWidget {
  @override
  _OnboardingScreenState createState() => _OnboardingScreenState();
}

class _OnboardingScreenState extends State<OnboardingScreen> {
  final TextEditingController _cigarettesController = TextEditingController();
  final TextEditingController _costController = TextEditingController();
  DateTime? _quitDate;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: CarouselSlider(
        options: CarouselOptions(
          height: double.infinity,
          viewportFraction: 1.0,
        ),
        items: [
          _buildSlide(
            context,
            title: 'Welcome to QuitNow',
            description: 'Start your journey to a smoke-free life!',
            lottieAsset: 'assets/welcome_animation.json',
          ),
          _buildSlide(
            context,
            title: 'Set Your Quit Date',
            description: 'Choose when you want to quit smoking.',
            child: Column(
              children: [
                ElevatedButton(
                  onPressed: () async {
                    _quitDate = await showDatePicker(
                      context: context,
                      initialDate: DateTime.now(),
                      firstDate: DateTime(2020),
                      lastDate: DateTime.now(),
                    );
                  },
                  child: Text(
                    _quitDate == null
                        ? 'Pick Quit Date'
                        : _quitDate!.toString(),
                  ),
                ),
                TextField(
                  controller: _cigarettesController,
                  decoration: InputDecoration(labelText: 'Cigarettes per Day'),
                  keyboardType: TextInputType.number,
                ),
                TextField(
                  controller: _costController,
                  decoration: InputDecoration(labelText: 'Cost per Pack (\$)'),
                  keyboardType: TextInputType.number,
                ),
              ],
            ),
          ),
          _buildSlide(
            context,
            title: 'Let’s Go!',
            description: 'Save your settings and start quitting.',
            child: ElevatedButton(
              onPressed: () async {
                if (_quitDate != null &&
                    _cigarettesController.text.isNotEmpty &&
                    _costController.text.isNotEmpty) {
                  final progress = QuitProgress(
                    quitDate: _quitDate!,
                    cigarettesPerDay: int.parse(_cigarettesController.text),
                    costPerPack: double.parse(_costController.text),
                    cigarettesPerPack: 20,
                  );
                  await DataService().saveQuitProgress(
                    'userId',
                    progress,
                  ); // Replace with actual userId
                  Navigator.pushReplacementNamed(context, '/home');
                }
              },
              child: Text('Start Now'),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildSlide(
    BuildContext context, {
    required String title,
    required String description,
    Widget? child,
    String? lottieAsset,
  }) {
    return Container(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: [Colors.blue, Colors.purple],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
      ),
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          if (lottieAsset != null) Lottie.asset(lottieAsset, width: 200),
          Text(
            title,
            style: Theme.of(
              context,
            ).textTheme.headlineLarge?.copyWith(color: Colors.white),
          ),
          SizedBox(height: 16),
          Text(description, style: TextStyle(color: Colors.white70)),
          if (child != null) ...[SizedBox(height: 16), child],
        ],
      ),
    );
  }
}
