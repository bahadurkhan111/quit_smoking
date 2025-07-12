import 'package:pdf/widgets.dart' as pw;
import 'package:path_provider/path_provider.dart';
import 'dart:io';
import 'package:your_app/models/quit_progress.dart';

class ExportService {
  Future<void> exportProgressAsPdf(QuitProgress progress) async {
    final pdf = pw.Document();
    pdf.addPage(
      pw.Page(
        build: (pw.Context context) => pw.Center(
          child: pw.Text(
            'Quit Smoking Progress\n\n'
            'Smoke-Free Days: ${DateTime.now().difference(progress.quitDate).inDays}\n'
            'Cigarettes Avoided: ${progress.cigarettesAvoided}\n'
            'Money Saved: \$${progress.moneySaved.toStringAsFixed(2)}',
            style: pw.TextStyle(fontSize: 18),
          ),
        ),
      ),
    );

    final directory = await getApplicationDocumentsDirectory();
    final file = File('${directory.path}/quit_progress.pdf');
    await file.writeAsBytes(await pdf.save());
  }
}
