import 'package:flutter/material.dart';
import 'package:lottie/lottie.dart';

class BreathingExerciseScreen extends StatefulWidget {
  @override
  _BreathingExerciseScreenState createState() =>
      _BreathingExerciseScreenState();
}

class _BreathingExerciseScreenState extends State<BreathingExerciseScreen>
    with SingleTickerProviderStateMixin {
  AnimationController? _controller;
  String _instruction = 'Inhale for 4 seconds';

  @override
  void initState() {
    super.initState();
    _controller =
        AnimationController(
          vsync: this,
          duration: Duration(seconds: 16), // 4s inhale, 7s hold, 8s exhale
        )..addListener(() {
          setState(() {
            if (_controller!.value < 0.25) {
              _instruction = 'Inhale for 4 seconds';
            } else if (_controller!.value < 0.56) {
              _instruction = 'Hold for 7 seconds';
            } else {
              _instruction = 'Exhale for 8 seconds';
            }
          });
        });
    _controller!.repeat();
  }

  @override
  void dispose() {
    _controller?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text('Breathing Exercise')),
      body: Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Lottie.asset('assets/breathing_animation.json', width: 200),
            SizedBox(height: 16),
            Text(
              _instruction,
              style: Theme.of(context).textTheme.headlineMedium,
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
