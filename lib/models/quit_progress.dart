class QuitProgress {
  final DateTime quitDate;
  final int cigarettesPerDay;
  final double costPerPack;
  final int cigarettesPerPack;

  QuitProgress({
    required this.quitDate,
    required this.cigarettesPerDay,
    required this.costPerPack,
    required this.cigarettesPerPack,
  });

  int get cigarettesAvoided {
    final daysQuit = DateTime.now().difference(quitDate).inDays;
    return cigarettesPerDay * daysQuit;
  }

  double get moneySaved {
    final daysQuit = DateTime.now().difference(quitDate).inDays;
    return (cigarettesPerDay * daysQuit * costPerPack) / cigarettesPerPack;
  }

  Map<String, dynamic> toJson() => {
    'quitDate': quitDate.toIso8601String(),
    'cigarettesPerDay': cigarettesPerDay,
    'costPerPack': costPerPack,
    'cigarettesPerPack': cigarettesPerPack,
  };
}
