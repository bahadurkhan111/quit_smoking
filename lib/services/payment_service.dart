import 'package:in_app_purchase/in_app_purchase.dart';
import 'package:cloud_firestore/cloud_firestore.dart';

class PaymentService {
  final InAppPurchase _inAppPurchase = InAppPurchase.instance;
  static const String _premiumSubscriptionId = 'premium_monthly';

  Future<bool> purchasePremium(String userId) async {
    final bool available = await _inAppPurchase.isAvailable();
    if (!available) return false;

    final ProductDetailsResponse response = await _inAppPurchase
        .queryProductDetails({_premiumSubscriptionId});
    if (response.productDetails.isEmpty) return false;

    final PurchaseParam purchaseParam = PurchaseParam(
      productDetails: response.productDetails.first,
    );
    bool success = await _inAppPurchase.buyNonConsumable(purchaseParam);
    if (success) {
      await FirebaseFirestore.instance.collection('users').doc(userId).update({
        'isPremium': true,
      });
    }
    return success;
  }

  Stream<List<PurchaseDetails>> get purchaseUpdates =>
      _inAppPurchase.purchaseStream;

  Future<bool> isPremiumUser(String userId) async {
    var doc = await FirebaseFirestore.instance
        .collection('users')
        .doc(userId)
        .get();
    return doc.data()?['isPremium'] ?? false;
  }
}
