import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:studymate_pomodoro/main.dart' as app;

void main() {
  testWidgets('Study and break controls', (tester) async {
    app.main();
    await tester.pump();
    Future<void> tap(String label) async {
      await tester.tap(find.text(label));
      await tester.pump();
    }

    Future<void> advance(int seconds, String expected) async {
      await tester.pump(Duration(seconds: seconds));
      expect(find.text(expected), findsOneWidget);
    }

    expect(find.text('Study'), findsOneWidget);
    await advance(1, '25:00');
    await tap('Start');
    await tap('Start');
    await advance(1, '24:59');
    await tap('Pause');
    await advance(3, '24:59');
    await tap('Start');
    await advance(1, '24:58');
    await tap('Reset');
    await advance(2, '25:00');
    await tap('Start');
    await advance(1499, '00:01');
    await advance(1, '05:00');
    expect(find.text('Break'), findsOneWidget);
    await advance(4, '05:00');
    await tap('Start');
    await advance(1, '04:59');
    await tap('Reset');
    await advance(3, '05:00');
    await tap('Start');
    await advance(300, '25:00');
    expect(find.text('Study'), findsOneWidget);
    await advance(5, '25:00');
    await tap('Start');
    await tester.pumpWidget(const SizedBox());
    await tester.pump(const Duration(seconds: 2));
    expect(tester.takeException(), isNull);
  });
}
