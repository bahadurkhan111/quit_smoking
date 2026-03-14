import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:quit_smoking_app/lib/services/auth_service.dart';
import 'package:quit_smoking_app/lib/services/payment_service.dart';

class SubscriptionPlansScreen extends StatefulWidget {
  @override
  _SubscriptionPlansScreenState createState() =>
      _SubscriptionPlansScreenState();
}

class _SubscriptionPlansScreenState extends State<SubscriptionPlansScreen> {
  final PaymentService _paymentService = PaymentService();
  SubscriptionTier _selectedTier = SubscriptionTier.pro;
  bool _yearlyBilling = false;
  bool _isLoading = false;
  SubscriptionTier _currentTier = SubscriptionTier.free;

  @override
  void initState() {
    super.initState();
    _loadCurrentTier();
  }

  Future<void> _loadCurrentTier() async {
    final auth = Provider.of<AuthService>(context, listen: false);
    final tier = await _paymentService.getUserTier(auth.currentUser!.uid);
    if (mounted) setState(() => _currentTier = tier);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0A0E27),
      appBar: AppBar(
        backgroundColor: Colors.transparent,
        elevation: 0,
        title: const Text('Choose Your Plan',
            style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
        iconTheme: const IconThemeData(color: Colors.white),
      ),
      body: Column(
        children: [
          _buildBillingToggle(),
          Expanded(
            child: ListView.builder(
              padding: const EdgeInsets.all(16),
              itemCount: PaymentService.plans.length,
              itemBuilder: (context, index) {
                final plan = PaymentService.plans[index];
                return _buildPlanCard(plan);
              },
            ),
          ),
          _buildPurchaseButton(),
          const SizedBox(height: 24),
        ],
      ),
    );
  }

  Widget _buildBillingToggle() {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 12),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          const Text('Monthly', style: TextStyle(color: Colors.white70)),
          const SizedBox(width: 8),
          Switch(
            value: _yearlyBilling,
            onChanged: (v) => setState(() => _yearlyBilling = v),
            activeColor: Colors.amber,
          ),
          const SizedBox(width: 8),
          Column(
            children: const [
              Text('Yearly', style: TextStyle(color: Colors.white70)),
              Text('Save 35%',
                  style: TextStyle(
                      color: Colors.amber,
                      fontSize: 10,
                      fontWeight: FontWeight.bold)),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildPlanCard(SubscriptionPlan plan) {
    final isSelected = _selectedTier == plan.tier;
    final isCurrent = _currentTier == plan.tier;
    final isPopular = plan.tier == SubscriptionTier.pro;

    return GestureDetector(
      onTap: () => setState(() => _selectedTier = plan.tier),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 200),
        margin: const EdgeInsets.only(bottom: 12),
        decoration: BoxDecoration(
          gradient: isSelected
              ? const LinearGradient(
                  colors: [Color(0xFF6C63FF), Color(0xFF9B59B6)],
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                )
              : null,
          color: isSelected ? null : const Color(0xFF1A1F3A),
          borderRadius: BorderRadius.circular(16),
          border: Border.all(
            color: isSelected ? Colors.transparent : const Color(0xFF2D3561),
            width: 1.5,
          ),
          boxShadow: isSelected
              ? [
                  BoxShadow(
                    color: const Color(0xFF6C63FF).withOpacity(0.4),
                    blurRadius: 12,
                    spreadRadius: 2,
                  )
                ]
              : null,
        ),
        child: Stack(
          children: [
            Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        plan.name,
                        style: TextStyle(
                          color: Colors.white,
                          fontSize: 20,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Text(
                            _getPrice(plan),
                            style: TextStyle(
                              color: isSelected ? Colors.white : Colors.amber,
                              fontSize: 22,
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                          Text(
                            plan.billingPeriod,
                            style: const TextStyle(
                                color: Colors.white60, fontSize: 11),
                          ),
                        ],
                      ),
                    ],
                  ),
                  const SizedBox(height: 4),
                  Text(
                    plan.description,
                    style: const TextStyle(color: Colors.white60, fontSize: 13),
                  ),
                  const SizedBox(height: 12),
                  ...plan.features.map(
                    (f) => Padding(
                      padding: const EdgeInsets.symmetric(vertical: 3),
                      child: Row(
                        children: [
                          Icon(Icons.check_circle,
                              size: 16,
                              color: isSelected
                                  ? Colors.white
                                  : const Color(0xFF6C63FF)),
                          const SizedBox(width: 8),
                          Text(f,
                              style: const TextStyle(
                                  color: Colors.white70, fontSize: 13)),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
            if (isPopular)
              Positioned(
                top: 12,
                right: 12,
                child: Container(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: Colors.amber,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: const Text('POPULAR',
                      style: TextStyle(
                          color: Colors.black,
                          fontSize: 10,
                          fontWeight: FontWeight.bold)),
                ),
              ),
            if (isCurrent)
              Positioned(
                top: 12,
                right: 12,
                child: Container(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                  decoration: BoxDecoration(
                    color: Colors.green,
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: const Text('CURRENT',
                      style: TextStyle(
                          color: Colors.white,
                          fontSize: 10,
                          fontWeight: FontWeight.bold)),
                ),
              ),
          ],
        ),
      ),
    );
  }

  String _getPrice(SubscriptionPlan plan) {
    if (plan.tier == SubscriptionTier.free ||
        plan.tier == SubscriptionTier.lifetime) {
      return plan.price;
    }
    if (_yearlyBilling) {
      // Apply 35% discount for yearly
      if (plan.tier == SubscriptionTier.basic) return '\$23.28';
      if (plan.tier == SubscriptionTier.pro) return '\$62.28';
    }
    return plan.price;
  }

  Widget _buildPurchaseButton() {
    final selectedPlan =
        PaymentService.plans.firstWhere((p) => p.tier == _selectedTier);
    final isFree = _selectedTier == SubscriptionTier.free;
    final isCurrent = _currentTier == _selectedTier;

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16),
      child: SizedBox(
        width: double.infinity,
        height: 52,
        child: ElevatedButton(
          onPressed: isFree || isCurrent || _isLoading
              ? null
              : () => _handlePurchase(selectedPlan),
          style: ElevatedButton.styleFrom(
            backgroundColor: const Color(0xFF6C63FF),
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(14),
            ),
          ),
          child: _isLoading
              ? const CircularProgressIndicator(color: Colors.white)
              : Text(
                  isCurrent
                      ? 'Current Plan'
                      : isFree
                          ? 'Your Free Plan'
                          : 'Get ${selectedPlan.name}',
                  style: const TextStyle(
                      fontSize: 16,
                      fontWeight: FontWeight.bold,
                      color: Colors.white),
                ),
        ),
      ),
    );
  }

  Future<void> _handlePurchase(SubscriptionPlan plan) async {
    setState(() => _isLoading = true);
    final auth = Provider.of<AuthService>(context, listen: false);
    final productId = _yearlyBilling && plan.tier == SubscriptionTier.pro
        ? PaymentService.proYearlyId
        : plan.id;

    final success = await _paymentService.purchasePlan(
        auth.currentUser!.uid, productId);
    setState(() => _isLoading = false);

    if (success) {
      await _loadCurrentTier();
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('${plan.name} plan activated!'),
          backgroundColor: Colors.green,
        ),
      );
    } else {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Purchase failed. Please try again.'),
          backgroundColor: Colors.red,
        ),
      );
    }
  }
}
