import 'package:flutter/material.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:provider/provider.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/ad_service.dart';
import 'package:quit_smoking_app/lib/screens/auth/login.dart';
import 'package:quit_smoking_app/lib/screens/home.dart';
import 'package:quit_smoking_app/lib/screens/dashboard.dart';
import 'package:quit_smoking_app/lib/screens/premium_features.dart';
import 'package:quit_smoking_app/lib/screens/community_chat.dart';
import 'package:quit_smoking_app/lib/screens/craving_diary.dart';
import 'package:quit_smoking_app/lib/screens/achievements.dart';
import 'package:quit_smoking_app/lib/screens/onboarding.dart';
import 'package:quit_smoking_app/lib/screens/breathing.dart';
import 'package:quit_smoking_app/lib/screens/analytics.dart';
import 'package:quit_smoking_app/lib/screens/daily_challenges.dart';
import 'package:quit_smoking_app/lib/screens/leaderboard.dart';
import 'package:quit_smoking_app/lib/screens/reward_store.dart';
import 'package:quit_smoking_app/lib/screens/wellness_shop.dart';
import 'package:quit_smoking_app/lib/screens/subscription_plans.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Firebase.initializeApp();
  await AdService.initialize();
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({Key? key}) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [Provider<AuthService>(create: (_) => AuthService())],
      child: MaterialApp(
        title: 'QuitNow',
        debugShowCheckedModeBanner: false,
        theme: ThemeData(
          useMaterial3: true,
          colorScheme: ColorScheme.fromSeed(
            seedColor: const Color(0xFF6C63FF),
            brightness: Brightness.light,
            primary: const Color(0xFF6C63FF),
            secondary: const Color(0xFF3A86FF),
          ),
          textTheme: GoogleFonts.poppinsTextTheme(),
          cardTheme: CardTheme(
            elevation: 2,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
            ),
          ),
          navigationBarTheme: NavigationBarThemeData(
            indicatorColor:
                const Color(0xFF6C63FF).withOpacity(0.15),
            labelTextStyle: MaterialStateProperty.all(
              const TextStyle(fontSize: 11, fontWeight: FontWeight.w600),
            ),
          ),
        ),
        darkTheme: ThemeData(
          useMaterial3: true,
          colorScheme: ColorScheme.fromSeed(
            seedColor: const Color(0xFF6C63FF),
            brightness: Brightness.dark,
            primary: const Color(0xFF6C63FF),
            secondary: const Color(0xFF3A86FF),
          ),
          textTheme:
              GoogleFonts.poppinsTextTheme(ThemeData.dark().textTheme),
          cardTheme: CardTheme(
            elevation: 2,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
            ),
          ),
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
          // ── New revenue screens ──────────────────────────────────────────
          '/daily_challenges': (context) => DailyChallengesScreen(),
          '/leaderboard': (context) => LeaderboardScreen(),
          '/reward_store': (context) => RewardStoreScreen(),
          '/wellness_shop': (context) => WellnessShopScreen(),
          '/subscription_plans': (context) => SubscriptionPlansScreen(),
        },
      ),
    );
  }
}
