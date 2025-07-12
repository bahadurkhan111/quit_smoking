class CravingEntry {
  final DateTime timestamp;
  final String trigger;
  final String intensity;

  CravingEntry({
    required this.timestamp,
    required this.trigger,
    required this.intensity,
  });

  Map<String, dynamic> toJson() => {
    'timestamp': timestamp.toIso8601String(),
    'trigger': trigger,
    'intensity': intensity,
  };
}
