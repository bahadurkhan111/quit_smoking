import 'package:google_mobile_ads/google_mobile_ads.dart';
import 'package:flutter/foundation.dart';

/// Manages AdMob banner, interstitial and rewarded ads.
/// Replace the test ad-unit IDs with real ones before releasing.
class AdService {
  // ── Ad unit IDs (test IDs; swap for production) ──────────────────────────
  static const String _bannerAdUnitIdAndroid =
      'ca-app-pub-3940256099942544/6300978111';
  static const String _bannerAdUnitIdIOS =
      'ca-app-pub-3940256099942544/2934735716';

  static const String _interstitialAdUnitIdAndroid =
      'ca-app-pub-3940256099942544/1033173712';
  static const String _interstitialAdUnitIdIOS =
      'ca-app-pub-3940256099942544/4411468910';

  static const String _rewardedAdUnitIdAndroid =
      'ca-app-pub-3940256099942544/5224354917';
  static const String _rewardedAdUnitIdIOS =
      'ca-app-pub-3940256099942544/1712485313';

  BannerAd? _bannerAd;
  InterstitialAd? _interstitialAd;
  RewardedAd? _rewardedAd;

  bool get isBannerLoaded => _bannerAd != null;

  static String get _bannerAdUnitId =>
      defaultTargetPlatform == TargetPlatform.iOS
          ? _bannerAdUnitIdIOS
          : _bannerAdUnitIdAndroid;

  static String get _interstitialAdUnitId =>
      defaultTargetPlatform == TargetPlatform.iOS
          ? _interstitialAdUnitIdIOS
          : _interstitialAdUnitIdAndroid;

  static String get _rewardedAdUnitId =>
      defaultTargetPlatform == TargetPlatform.iOS
          ? _rewardedAdUnitIdIOS
          : _rewardedAdUnitIdAndroid;

  // ── Initialise ────────────────────────────────────────────────────────────

  static Future<void> initialize() async {
    await MobileAds.instance.initialize();
  }

  // ── Banner ad ─────────────────────────────────────────────────────────────

  Future<BannerAd?> loadBannerAd() async {
    _bannerAd = BannerAd(
      adUnitId: _bannerAdUnitId,
      size: AdSize.banner,
      request: const AdRequest(),
      listener: BannerAdListener(
        onAdFailedToLoad: (ad, error) {
          ad.dispose();
          _bannerAd = null;
        },
      ),
    );
    await _bannerAd!.load();
    return _bannerAd;
  }

  BannerAd? get bannerAd => _bannerAd;

  void disposeBanner() {
    _bannerAd?.dispose();
    _bannerAd = null;
  }

  // ── Interstitial ad ───────────────────────────────────────────────────────

  Future<void> loadInterstitialAd() async {
    await InterstitialAd.load(
      adUnitId: _interstitialAdUnitId,
      request: const AdRequest(),
      adLoadCallback: InterstitialAdLoadCallback(
        onAdLoaded: (ad) => _interstitialAd = ad,
        onAdFailedToLoad: (_) => _interstitialAd = null,
      ),
    );
  }

  void showInterstitialAd() {
    _interstitialAd?.show();
    _interstitialAd = null;
  }

  // ── Rewarded ad ───────────────────────────────────────────────────────────

  Future<void> loadRewardedAd() async {
    await RewardedAd.load(
      adUnitId: _rewardedAdUnitId,
      request: const AdRequest(),
      rewardedAdLoadCallback: RewardedAdLoadCallback(
        onAdLoaded: (ad) => _rewardedAd = ad,
        onAdFailedToLoad: (_) => _rewardedAd = null,
      ),
    );
  }

  /// Shows the rewarded ad. Calls [onRewarded] when the user earns the reward.
  void showRewardedAd({required VoidCallback onRewarded}) {
    if (_rewardedAd == null) return;
    _rewardedAd!.fullScreenContentCallback = FullScreenContentCallback(
      onAdDismissedFullScreenContent: (ad) => ad.dispose(),
      onAdFailedToShowFullScreenContent: (ad, _) => ad.dispose(),
    );
    _rewardedAd!.show(
      onUserEarnedReward: (_, __) => onRewarded(),
    );
    _rewardedAd = null;
  }

  bool get isRewardedAdReady => _rewardedAd != null;
}
