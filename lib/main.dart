import 'package:flutter/material.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:provider/provider.dart';
import 'package:flutter/material.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/services/auth_services.dart';
import 'package:quit_smoking_app/screens/auth/login.dart';
import 'package:quit_smoking_app/screens/home.dart';
import 'package:quit_smoking_app/screens/dashboard.dart';
import 'package:quit_smoking_app/screens/premium_features.dart';
import 'package:quit_smoking_app/screens/community_chat.dart';
import 'package:quit_smoking_app/screens/craving_diary.dart';
import 'package:quit_smoking_app/screens/achievements.dart';
import 'package:quit_smoking_app/screens/onboarding.dart';
import 'package:quit_smoking_app/screens/breathing.dart';
import 'package:quit_smoking_app/screens/analytics.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:google_fonts/google_fonts.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Firebase.initializeApp();
  runApp(MyApp());
}

class MyApp extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [Provider(create: (_) => AuthService())],
      child: MaterialApp(
        title: 'QuitNow',
        theme: ThemeData(
          useMaterial3: true,
          colorScheme: ColorScheme.fromSeed(
            seedColor: Colors.blue,
            brightness: Brightness.light,
            primary: Colors.blue,
            secondary: Colors.purple,
          ),
          textTheme: GoogleFonts.poppinsTextTheme(),
          cardTheme: CardTheme(
            elevation: 2,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
            ),
          ),
        ),
        darkTheme: ThemeData(
          useMaterial3: true,
          colorScheme: ColorScheme.fromSeed(
            seedColor: Colors.blue,
            brightness: Brightness.dark,
          ),
          textTheme: GoogleFonts.poppinsTextTheme(),
        ),
        themeMode: ThemeMode.system,
        initialRoute: '/onboarding',
        routes: {
          '/onboarding': (context) => OnboardingScreen(),
          '/login': (context) => LoginScreen(),
          '/home': (context) => HomeScreen(),
          '/dashboard': (context) => DashboardScreen(),
          '/premium': (context) => PremiumFeaturesScreen(),
          '/community': (context) => CommunityChatScreen(),
          '/craving_diary': (context) => CravingDiaryScreen(),
          '/achievements': (context) => AchievementsScreen(),
          '/breathing': (context) => BreathingExerciseScreen(),
          '/analytics': (context) => AnalyticsScreen(),
        },
      ),
    );
  }
}
