import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:share_plus/share_plus.dart';

class _WellnessProduct {
  final String id;
  final String name;
  final String brand;
  final String description;
  final String price;
  final double rating;
  final int reviewCount;
  final IconData icon;
  final Color color;
  final String category;
  final String affiliateUrl;
  final String tag; // e.g. '#1 Best Seller'

  const _WellnessProduct({
    required this.id,
    required this.name,
    required this.brand,
    required this.description,
    required this.price,
    required this.rating,
    required this.reviewCount,
    required this.icon,
    required this.color,
    required this.category,
    required this.affiliateUrl,
    this.tag = '',
  });
}

const _products = [
  // ── Nicotine Replacement ─────────────────────────────────────────────────
  _WellnessProduct(
    id: 'nrt_patch_21mg',
    name: 'Nicotine Patch 21mg',
    brand: 'NiQuitin',
    description:
        'Step 1 patch for heavy smokers. 24-hour slow-release formula to reduce cravings all day.',
    price: '\$24.99',
    rating: 4.6,
    reviewCount: 3240,
    icon: Icons.health_and_safety,
    color: Color(0xFF3A86FF),
    category: 'NRT',
    affiliateUrl: 'https://amzn.to/example-nrt-patch',
    tag: '#1 Best Seller',
  ),
  _WellnessProduct(
    id: 'nrt_gum_4mg',
    name: 'Nicotine Gum 4mg',
    brand: 'Nicorette',
    description:
        'Sugar-free gum that delivers fast craving relief. Available in Fresh Mint flavour.',
    price: '\$18.99',
    rating: 4.4,
    reviewCount: 5810,
    icon: Icons.favorite,
    color: Color(0xFFFF6B6B),
    category: 'NRT',
    affiliateUrl: 'https://amzn.to/example-nrt-gum',
  ),
  _WellnessProduct(
    id: 'nrt_inhaler',
    name: 'Nicotine Inhaler',
    brand: 'Nicorette',
    description:
        'Mimics the hand-to-mouth action of smoking. Great for habitual smokers.',
    price: '\$29.99',
    rating: 4.2,
    reviewCount: 1870,
    icon: Icons.air,
    color: Color(0xFF6C63FF),
    category: 'NRT',
    affiliateUrl: 'https://amzn.to/example-nrt-inhaler',
  ),

  // ── Wellness Supplements ─────────────────────────────────────────────────
  _WellnessProduct(
    id: 'vitamin_c',
    name: 'Vitamin C 1000mg',
    brand: 'NOW Foods',
    description:
        'Smoking depletes Vitamin C. Replenish antioxidants to support your body\'s recovery.',
    price: '\$12.49',
    rating: 4.8,
    reviewCount: 9200,
    icon: Icons.local_pharmacy,
    color: Color(0xFFFF9F43),
    category: 'Supplements',
    affiliateUrl: 'https://amzn.to/example-vitc',
    tag: 'Editor\'s Choice',
  ),
  _WellnessProduct(
    id: 'magnesium',
    name: 'Magnesium Glycinate',
    brand: 'Doctor\'s Best',
    description:
        'Reduces anxiety and improves sleep quality during nicotine withdrawal.',
    price: '\$19.99',
    rating: 4.7,
    reviewCount: 6400,
    icon: Icons.bedtime,
    color: Color(0xFF40916C),
    category: 'Supplements',
    affiliateUrl: 'https://amzn.to/example-mag',
  ),

  // ── Stress Relief ─────────────────────────────────────────────────────────
  _WellnessProduct(
    id: 'stress_ball',
    name: 'Fidget Stress Ball Set',
    brand: 'Squeeze Relief',
    description:
        'Keep your hands busy. Scientifically shown to reduce smoking urges.',
    price: '\$9.99',
    rating: 4.5,
    reviewCount: 2110,
    icon: Icons.sports_handball,
    color: Color(0xFFE76F51),
    category: 'Stress Relief',
    affiliateUrl: 'https://amzn.to/example-stress-ball',
  ),
  _WellnessProduct(
    id: 'herbal_tea',
    name: 'Quit Smoking Herbal Tea',
    brand: 'Traditional Medicinals',
    description:
        'Valerian root & passionflower blend to calm nerves and reduce cravings.',
    price: '\$8.99',
    rating: 4.3,
    reviewCount: 880,
    icon: Icons.emoji_food_beverage,
    color: Color(0xFF2EC4B6),
    category: 'Stress Relief',
    affiliateUrl: 'https://amzn.to/example-herbal-tea',
    tag: 'New',
  ),

  // ── Books & Guides ────────────────────────────────────────────────────────
  _WellnessProduct(
    id: 'allen_carr',
    name: 'Easy Way to Stop Smoking',
    brand: 'Allen Carr',
    description:
        'The world\'s best-selling quit smoking book. 14 million copies sold.',
    price: '\$13.99',
    rating: 4.7,
    reviewCount: 42000,
    icon: Icons.menu_book,
    color: Color(0xFF6C63FF),
    category: 'Books',
    affiliateUrl: 'https://amzn.to/example-allen-carr',
    tag: 'Bestseller',
  ),
];

class WellnessShopScreen extends StatefulWidget {
  @override
  _WellnessShopScreenState createState() => _WellnessShopScreenState();
}

class _WellnessShopScreenState extends State<WellnessShopScreen> {
  String _selectedCategory = 'All';
  final List<String> _categories = [
    'All', 'NRT', 'Supplements', 'Stress Relief', 'Books'
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0D1117),
      appBar: AppBar(
        backgroundColor: const Color(0xFF161B22),
        title: const Text('Wellness Shop',
            style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
        actions: [
          IconButton(
            icon: const Icon(Icons.share, color: Colors.white70),
            onPressed: () => Share.share(
              'Check out QuitNow — the best app to quit smoking! 🚭',
            ),
          ),
        ],
      ),
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          _buildHeader(),
          _buildCategoryFilter(),
          Expanded(child: _buildProductList()),
        ],
      ),
    );
  }

  Widget _buildHeader() {
    return Container(
      margin: const EdgeInsets.all(16),
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        gradient: const LinearGradient(
          colors: [Color(0xFF40916C), Color(0xFF3A86FF)],
        ),
        borderRadius: BorderRadius.circular(16),
      ),
      child: Row(
        children: [
          const Icon(Icons.spa, color: Colors.white, size: 32),
          const SizedBox(width: 12),
          const Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Support your quit journey',
                    style: TextStyle(
                        color: Colors.white,
                        fontSize: 15,
                        fontWeight: FontWeight.bold)),
                SizedBox(height: 4),
                Text(
                  'Products recommended by our health experts. We may earn a commission.',
                  style: TextStyle(color: Colors.white70, fontSize: 11),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildCategoryFilter() {
    return SizedBox(
      height: 44,
      child: ListView.builder(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 12),
        itemCount: _categories.length,
        itemBuilder: (context, index) {
          final cat = _categories[index];
          final isSelected = _selectedCategory == cat;
          return GestureDetector(
            onTap: () => setState(() => _selectedCategory = cat),
            child: Container(
              margin: const EdgeInsets.only(right: 8),
              padding:
                  const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
              decoration: BoxDecoration(
                color: isSelected
                    ? const Color(0xFF40916C)
                    : const Color(0xFF1A1F2E),
                borderRadius: BorderRadius.circular(20),
                border: Border.all(
                  color: isSelected
                      ? const Color(0xFF40916C)
                      : const Color(0xFF2D3561),
                ),
              ),
              child: Text(cat,
                  style: TextStyle(
                    color: isSelected ? Colors.white : Colors.white54,
                    fontSize: 12,
                    fontWeight: isSelected
                        ? FontWeight.bold
                        : FontWeight.normal,
                  )),
            ),
          );
        },
      ),
    );
  }

  Widget _buildProductList() {
    final filtered = _selectedCategory == 'All'
        ? _products
        : _products.where((p) => p.category == _selectedCategory).toList();

    return ListView.builder(
      padding: const EdgeInsets.all(16),
      itemCount: filtered.length,
      itemBuilder: (context, index) =>
          _buildProductCard(filtered[index]),
    );
  }

  Widget _buildProductCard(_WellnessProduct product) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      decoration: BoxDecoration(
        color: const Color(0xFF1A1F2E),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: const Color(0xFF2D3561)),
      ),
      child: Stack(
        children: [
          Padding(
            padding: const EdgeInsets.all(16),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Container(
                  width: 56,
                  height: 56,
                  decoration: BoxDecoration(
                    color: product.color.withOpacity(0.15),
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Icon(product.icon,
                      color: product.color, size: 28),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(product.brand,
                          style: TextStyle(
                              color: product.color,
                              fontSize: 11,
                              fontWeight: FontWeight.bold)),
                      Text(
                        product.name,
                        style: const TextStyle(
                            color: Colors.white,
                            fontSize: 15,
                            fontWeight: FontWeight.bold),
                      ),
                      const SizedBox(height: 4),
                      Text(product.description,
                          style: const TextStyle(
                              color: Colors.white54, fontSize: 12),
                          maxLines: 2,
                          overflow: TextOverflow.ellipsis),
                      const SizedBox(height: 8),
                      Row(
                        children: [
                          ...List.generate(
                            5,
                            (i) => Icon(
                              i < product.rating.floor()
                                  ? Icons.star
                                  : Icons.star_border,
                              size: 14,
                              color: Colors.amber,
                            ),
                          ),
                          const SizedBox(width: 4),
                          Text(
                            '${product.rating} (${_formatReviews(product.reviewCount)})',
                            style: const TextStyle(
                                color: Colors.white54, fontSize: 11),
                          ),
                        ],
                      ),
                      const SizedBox(height: 10),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            product.price,
                            style: const TextStyle(
                                color: Colors.white,
                                fontSize: 18,
                                fontWeight: FontWeight.bold),
                          ),
                          ElevatedButton(
                            onPressed: () => _openProduct(product),
                            style: ElevatedButton.styleFrom(
                              backgroundColor: product.color,
                              padding: const EdgeInsets.symmetric(
                                  horizontal: 16, vertical: 8),
                              shape: RoundedRectangleBorder(
                                  borderRadius:
                                      BorderRadius.circular(10)),
                            ),
                            child: const Text('View Deal',
                                style: TextStyle(
                                    color: Colors.white,
                                    fontSize: 12,
                                    fontWeight: FontWeight.bold)),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          if (product.tag.isNotEmpty)
            Positioned(
              top: 12,
              right: 12,
              child: Container(
                padding: const EdgeInsets.symmetric(
                    horizontal: 8, vertical: 3),
                decoration: BoxDecoration(
                  color: Colors.amber,
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(product.tag,
                    style: const TextStyle(
                        color: Colors.black,
                        fontSize: 10,
                        fontWeight: FontWeight.bold)),
              ),
            ),
        ],
      ),
    );
  }

  String _formatReviews(int count) {
    if (count >= 1000) {
      return '${(count / 1000).toStringAsFixed(1)}k';
    }
    return count.toString();
  }

  Future<void> _openProduct(_WellnessProduct product) async {
    final uri = Uri.parse(product.affiliateUrl);
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri, mode: LaunchMode.externalApplication);
    }
  }
}
