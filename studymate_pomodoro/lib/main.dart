import 'dart:async';

import 'package:flutter/material.dart';

void main() {
  runApp(
    const MaterialApp(
      title: 'StudyMate Pomodoro',
      debugShowCheckedModeBanner: false,
      home: PomodoroScreen(),
    ),
  );
}

class PomodoroScreen extends StatefulWidget {
  const PomodoroScreen({super.key});

  @override
  State<PomodoroScreen> createState() => _PomodoroScreenState();
}

class _PomodoroScreenState extends State<PomodoroScreen> {
  static const studySeconds = 25 * 60;
  static const breakSeconds = 5 * 60;
  bool isStudy = true;
  int secondsLeft = studySeconds;
  Timer? timer;

  void startTimer() {
    if (timer != null) return;

    timer = Timer.periodic(const Duration(seconds: 1), (_) {
      setState(() {
        secondsLeft--;
        if (secondsLeft == 0) {
          pauseTimer();
          isStudy = !isStudy;
          secondsLeft = isStudy ? studySeconds : breakSeconds;
        }
      });
    });
  }

  void pauseTimer() {
    timer?.cancel();
    timer = null;
  }

  void resetTimer() {
    pauseTimer();
    setState(() {
      secondsLeft = isStudy ? studySeconds : breakSeconds;
    });
  }

  String formatTime() {
    final minutes = secondsLeft ~/ 60;
    final seconds = secondsLeft % 60;
    return '${minutes.toString().padLeft(2, '0')}:${seconds.toString().padLeft(2, '0')}';
  }

  @override
  void dispose() {
    pauseTimer();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('StudyMate Pomodoro')),
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              isStudy ? 'Study' : 'Break',
              style: const TextStyle(fontSize: 28),
            ),
            Text(formatTime(), style: const TextStyle(fontSize: 64)),
            const SizedBox(height: 24),
            ElevatedButton(onPressed: startTimer, child: const Text('Start')),
            ElevatedButton(onPressed: pauseTimer, child: const Text('Pause')),
            ElevatedButton(onPressed: resetTimer, child: const Text('Reset')),
          ],
        ),
      ),
    );
  }
}
