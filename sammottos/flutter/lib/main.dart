import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const SamMottosApp());
}

const bg = Color(0xFF090B10);
const panel = Color(0xFF181D27);
const red = Color(0xFFE52B3B);
const muted = Color(0xFFA5ADBB);
const shopWhatsApp = '5544998140508';
const instagram = 'https://www.instagram.com/sammottos_/';
const address = 'Rua Universo, Jardim Universo, Maringá, Paraná, Brasil';

const catalog = <String, List<String>>{
  'Honda': ['Bros 160', 'XRE 300', 'CG 160 Fan', 'CG 160 Titan', 'CG 160 Start', 'Biz 125', 'Pop 110i', 'CB 300F', 'Outro modelo'],
  'Yamaha': ['Fazer 150', 'Fazer 250', 'Factor 150', 'Lander 250', 'Crosser 150', 'Neo 125', 'Outro modelo'],
  'Suzuki': ['Outro modelo'], 'Haojue': ['Outro modelo'],
  'Shineray': ['Outro modelo'], 'Royal Enfield': ['Outro modelo'],
  'BMW': ['Outro modelo'], 'Outra': ['Outro modelo'],
};
const issues = ['Dificuldade para ligar', 'Motor falhando', 'Freio com problema', 'Troca de óleo', 'Relação / corrente', 'Problema elétrico', 'Barulho no motor', 'Revisão geral', 'Vazamento', 'Outro problema'];
const components = ['Motor e cabeçote', 'Embreagem', 'Câmbio', 'Corrente, coroa e pinhão', 'Freio dianteiro', 'Freio traseiro', 'Suspensão dianteira', 'Suspensão traseira', 'Rodas e pneus', 'Sistema elétrico', 'Bateria', 'Injeção eletrônica', 'Escapamento', 'Carenagens'];

class SamMottosApp extends StatelessWidget {
  const SamMottosApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    title: "SAM MOTTO'S",
    debugShowCheckedModeBanner: false,
    theme: ThemeData(
      useMaterial3: true,
      brightness: Brightness.dark,
      scaffoldBackgroundColor: bg,
      colorScheme: ColorScheme.fromSeed(seedColor: red, brightness: Brightness.dark),
      inputDecorationTheme: InputDecorationTheme(
        filled: true, fillColor: const Color(0xFF202733),
        border: OutlineInputBorder(borderRadius: BorderRadius.circular(14)),
        contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 15),
      ),
    ),
    home: const HomePage(),
  );
}

Future<void> openExternal(BuildContext context, String url) async {
  final uri = Uri.tryParse(url);
  if (uri == null || !await launchUrl(uri, mode: LaunchMode.externalApplication)) {
    if (context.mounted) ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Não foi possível abrir o link.')));
  }
}
String whatsappLink(String message) => 'https://wa.me/$shopWhatsApp?text=${Uri.encodeComponent(message)}';

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}
class _HomePageState extends State<HomePage> {
  bool quoting = false;
  int step = 0;
  String? brand, model, period = 'Qualquer horário';
  DateTime? preferredDate;
  final year = TextEditingController();
  final km = TextEditingController();
  final otherModel = TextEditingController();
  final description = TextEditingController();
  final customer = TextEditingController();
  final phone = TextEditingController();
  final neighborhood = TextEditingController();
  final rescueReference = TextEditingController();
  final rescueProblem = TextEditingController();
  final selectedIssues = <String>{};
  final selectedComponents = <String>{};
  final garage = <String>[];

  @override
  void dispose() {
    for (final c in [year,km,otherModel,description,customer,phone,neighborhood,rescueReference,rescueProblem]) { c.dispose(); }
    super.dispose();
  }

  void alert(String text) => ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(text)));
  void next() {
    if (step == 0 && (brand == null || (model == null && otherModel.text.trim().isEmpty) || year.text.trim().isEmpty)) {
      alert('Informe marca, modelo e ano da moto.'); return;
    }
    if (step == 1 && selectedIssues.isEmpty && selectedComponents.isEmpty && description.text.trim().isEmpty) {
      alert('Selecione um problema ou descreva o que aconteceu.'); return;
    }
    if (step == 2 && (customer.text.trim().isEmpty || phone.text.trim().isEmpty)) {
      alert('Informe nome e WhatsApp com DDD.'); return;
    }
    if (step < 3) { setState(() => step++); return; }
    final bike = '$brand ${otherModel.text.trim().isNotEmpty ? otherModel.text.trim() : model} — ${year.text}';
    final date = preferredDate == null ? 'A combinar' : '${preferredDate!.day.toString().padLeft(2,'0')}/${preferredDate!.month.toString().padLeft(2,'0')}/${preferredDate!.year}';
    final msg = "🏍️ ORÇAMENTO — SAM MOTTO'S\nCliente: ${customer.text}\nContato: ${phone.text}\nMoto: $bike\nQuilometragem: ${km.text}\nSintomas: ${selectedIssues.join(', ')}\nRegiões: ${selectedComponents.join(', ')}\nDescrição: ${description.text}\nBairro: ${neighborhood.text}\nData preferida: $date\nHorário: $period\nValor sob avaliação e confirmação da oficina.";
    openExternal(context, whatsappLink(msg));
  }

  void saveBike() {
    if (brand == null || (model == null && otherModel.text.trim().isEmpty) || year.text.trim().isEmpty) {
      alert('Preencha marca, modelo e ano para salvar.'); return;
    }
    final bike = '$brand • ${otherModel.text.trim().isNotEmpty ? otherModel.text.trim() : model} • ${year.text.trim()}';
    setState(() { if (!garage.contains(bike)) garage.add(bike); });
    alert('Moto salva nesta sessão.');
  }

  Widget panelCard(Widget child, {EdgeInsets padding = const EdgeInsets.all(18)}) => Container(
    width: double.infinity, padding: padding,
    decoration: BoxDecoration(color: panel, borderRadius: BorderRadius.circular(20), border: Border.all(color: const Color(0xFF343D4A))),
    child: child,
  );
  Widget heading(String text) => Padding(padding: const EdgeInsets.only(bottom: 12), child: Text(text, style: const TextStyle(fontSize: 21, fontWeight: FontWeight.w900)));
  Widget field(TextEditingController c, String hint, {TextInputType? keyboard, int lines = 1}) => Padding(
    padding: const EdgeInsets.only(bottom: 12),
    child: TextField(controller: c, keyboardType: keyboard, maxLines: lines, decoration: InputDecoration(hintText: hint)),
  );
  Widget select(String label, String? value, List<String> options, ValueChanged<String?> change) => Padding(
    padding: const EdgeInsets.only(bottom: 12),
    child: DropdownButtonFormField<String>(
      key: ValueKey('$label-${options.join("|")}'),
      value: value != null && options.contains(value) ? value : null,
      isExpanded: true, dropdownColor: panel,
      decoration: InputDecoration(labelText: label),
      items: options.map((s) => DropdownMenuItem(value: s, child: Text(s, overflow: TextOverflow.ellipsis))).toList(),
      onChanged: change,
    ),
  );
  Widget action(String title, VoidCallback onPressed, {bool secondary = false}) => SizedBox(
    width: double.infinity, height: 52,
    child: FilledButton(
      onPressed: onPressed,
      style: FilledButton.styleFrom(
        backgroundColor: secondary ? const Color(0xFF303A49) : red,
        foregroundColor: Colors.white, shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(15)),
      ),
      child: Text(title, textAlign: TextAlign.center, style: const TextStyle(fontWeight: FontWeight.bold)),
    ),
  );
  Widget multiSelect(List<String> options, Set<String> selection) => Wrap(
    spacing: 8, runSpacing: 8,
    children: options.map((s) => FilterChip(
      label: Text(s), selected: selection.contains(s),
      selectedColor: const Color(0xFF6A2532),
      onSelected: (checked) => setState(() { if (checked) { selection.add(s); } else { selection.remove(s); } }),
    )).toList(),
  );
  Widget quotePage() {
    final stages = ['SUA MOTO', 'O PROBLEMA', 'SEU CONTATO', 'CONFIRMAÇÃO'];
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      Text('ETAPA ${step + 1} DE 4 • ${stages[step]}', style: const TextStyle(color: red, fontWeight: FontWeight.bold)),
      const SizedBox(height: 9),
      LinearProgressIndicator(value: (step + 1) / 4, color: red, backgroundColor: panel, minHeight: 5),
      const SizedBox(height: 18),
      panelCard(Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        heading(['01 • IDENTIFIQUE SUA MOTO', '02 • O QUE ACONTECEU?', '03 • COMO FALAMOS COM VOCÊ?', '04 • REVISE SUA SOLICITAÇÃO'][step]),
        if (step == 0) ...[
          select('Marca', brand, catalog.keys.toList(), (v) => setState(() { brand = v; model = null; })),
          select('Modelo', model, catalog[brand] ?? [], (v) => setState(() => model = v)),
          field(otherModel, 'Outro modelo, se necessário'),
          field(year, 'Ano de fabricação', keyboard: TextInputType.number),
          field(km, 'Quilometragem (opcional)', keyboard: TextInputType.number),
          action('＋ SALVAR MOTO', saveBike, secondary: true),
          if (garage.isNotEmpty) ...[
            const SizedBox(height: 12), const Text('MINHA GARAGEM', style: TextStyle(color: muted)),
            ...garage.map((bike) => ListTile(
              title: Text(bike), trailing: const Icon(Icons.check_circle_outline),
              onTap: () {
                final parts = bike.split(' • ');
                if (parts.length == 3) setState(() { brand = parts[0]; model = (catalog[brand] ?? []).contains(parts[1]) ? parts[1] : null; otherModel.text = model == null ? parts[1] : ''; year.text = parts[2]; });
              },
            )),
          ],
        ],
        if (step == 1) ...[
          const Text('SINTOMAS', style: TextStyle(color: muted)), const SizedBox(height: 10),
          multiSelect(issues, selectedIssues),
          const SizedBox(height: 20),
          const Text('REGIÕES DA MOTO', style: TextStyle(color: muted)), const SizedBox(height: 10),
          multiSelect(components, selectedComponents),
          const SizedBox(height: 16),
          field(description, 'Conte mais detalhes do problema', lines: 3),
        ],
        if (step == 2) ...[
          field(customer, 'Seu nome'),
          field(phone, 'WhatsApp com DDD', keyboard: TextInputType.phone),
          field(neighborhood, 'Bairro (opcional)'),
          select('Preferência de horário', period, ['Qualquer horário','Manhã','Tarde','Fim do dia'], (v) => setState(() => period = v)),
          action(preferredDate == null ? 'ESCOLHER DATA DE PREFERÊNCIA' : 'DATA: ${preferredDate!.day}/${preferredDate!.month}/${preferredDate!.year}', () async {
            final now = DateTime.now();
            final date = await showDatePicker(context: context, initialDate: preferredDate ?? now, firstDate: now, lastDate: DateTime(now.year + 2));
            if (date != null) setState(() => preferredDate = date);
          }, secondary: true),
          const SizedBox(height: 8),
          const Text('A data é uma preferência, não uma reserva confirmada.', style: TextStyle(color: muted, fontSize: 12)),
        ],
        if (step == 3) ...[
          const Text('ESTIMATIVA: SOB AVALIAÇÃO', style: TextStyle(color: red, fontSize: 18, fontWeight: FontWeight.bold)),
          const SizedBox(height: 14),
          Text('Moto: $brand ${otherModel.text.isNotEmpty ? otherModel.text : model} • ${year.text}'),
          Text('Cliente: ${customer.text} • ${phone.text}'),
          Text('Sintomas: ${selectedIssues.join(", ")}'),
          Text('Regiões: ${selectedComponents.join(", ")}'),
          const SizedBox(height: 14),
          const Text('Valor e agendamento sujeitos à confirmação. Peças não incluídas.', style: TextStyle(color: muted)),
        ],
      ])),
      const SizedBox(height: 16),
      action(step == 3 ? 'SOLICITAR PELO WHATSAPP ↗' : 'CONTINUAR →', next),
      const SizedBox(height: 10),
      action(step == 0 ? '← VOLTAR AO INÍCIO' : '← VOLTAR', () => setState(() { if (step == 0) { quoting = false; } else { step--; } }), secondary: true),
    ]);
  }
  Future<void> rescue() async {
    await showModalBottomSheet<void>(
      context: context, isScrollControlled: true, backgroundColor: panel,
      builder: (ctx) => Padding(
        padding: EdgeInsets.fromLTRB(20, 24, 20, MediaQuery.viewInsetsOf(ctx).bottom + 30),
        child: SingleChildScrollView(child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          heading('🛻 RESGATE SAM MOTTO\'S'),
          field(rescueProblem, 'Qual o problema da moto?'),
          field(rescueReference, 'Onde você está? (rua ou referência)'),
          const Text('Compartilhe sua localização diretamente pelo WhatsApp, se desejar.', style: TextStyle(color: muted)),
          const SizedBox(height: 18),
          action('SOLICITAR RESGATE PELO WHATSAPP', () {
            Navigator.pop(ctx);
            openExternal(context, whatsappLink("Olá, SAM MOTTO'S! Preciso de resgate.\nProblema: ${rescueProblem.text}\nLocal/referência: ${rescueReference.text}\nVou confirmar minha localização pelo WhatsApp."));
          }),
        ])),
      ),
    );
  }
  Widget homePage() => Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
    panelCard(Column(children: [
      InkWell(
        onTap: () => openExternal(context, instagram),
        child: const Column(children: [
          Icon(Icons.two_wheeler, size: 72, color: red),
          Text("SAM MOTTO'S", style: TextStyle(fontSize: 30, fontWeight: FontWeight.w900, fontStyle: FontStyle.italic, letterSpacing: 1)),
          SizedBox(height: 5),
          Text('MECÂNICA • PERFORMANCE • RESGATE', style: TextStyle(fontSize: 10, color: muted, letterSpacing: 1)),
        ]),
      ),
    ])),
    const SizedBox(height: 16),
    Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(borderRadius: BorderRadius.circular(22), gradient: const LinearGradient(colors: [Color(0xFF34232D), Color(0xFF151B25)])),
      child: const Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text('● MARINGÁ / PR • OFICINA ESPECIALIZADA', style: TextStyle(color: red, fontSize: 10, fontWeight: FontWeight.bold)),
        SizedBox(height: 8),
        Text('SUA MOTO EM\nBOAS MÃOS.', style: TextStyle(fontSize: 33, fontWeight: FontWeight.w900, height: 1.06)),
        SizedBox(height: 10),
        Text('Diagnóstico, manutenção e resgate. Cuidado de verdade, do motor à estrada.', style: TextStyle(color: muted)),
      ]),
    ),
    const SizedBox(height: 22),
    const Text('ESCOLHA SEU ATENDIMENTO', style: TextStyle(color: muted, fontWeight: FontWeight.bold, letterSpacing: 1)),
    const SizedBox(height: 10),
    LayoutBuilder(builder: (context, constraints) {
      final narrow = constraints.maxWidth < 330;
      final quote = serviceTile(Icons.build, 'ORÇAMENTO ↗', 'Escolha sua moto e descreva o problema', () => setState(() { quoting = true; step = 0; }));
      final help = serviceTile(Icons.local_shipping_outlined, 'RESGATE ↗', 'Peça ajuda e informe sua localização', rescue, highlight: true);
      return narrow ? Column(children: [quote, const SizedBox(height: 10), help]) : Row(children: [Expanded(child: quote), const SizedBox(width: 10), Expanded(child: help)]);
    }),
    const SizedBox(height: 18),
    panelCard(const Text('⚙ MOTOR   •   FREIOS   •   REVISÃO   •   ELÉTRICA', textAlign: TextAlign.center, style: TextStyle(fontSize: 12, color: muted))),
    const SizedBox(height: 26),
    const Text('NOSSA OFICINA', style: TextStyle(color: red, fontWeight: FontWeight.bold, letterSpacing: 2)),
    const SizedBox(height: 8),
    InkWell(
      onTap: () => openExternal(context, 'https://www.google.com/maps/search/?api=1&query=${Uri.encodeComponent(address)}'),
      child: panelCard(const Row(children: [
        Icon(Icons.location_on, color: red, size: 32), SizedBox(width: 12),
        Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text('MARINGÁ • PARANÁ', style: TextStyle(fontWeight: FontWeight.bold)),
          Text('Rua Universo, Jardim Universo', style: TextStyle(color: muted, fontSize: 12)),
          Text('VER NO MAPA ↗', style: TextStyle(color: red, fontSize: 11)),
        ])),
      ])),
    ),
  ]);
  Widget serviceTile(IconData icon, String title, String subtitle, VoidCallback tap, {bool highlight = false}) => InkWell(
    onTap: tap, borderRadius: BorderRadius.circular(18),
    child: Container(
      constraints: const BoxConstraints(minHeight: 155), padding: const EdgeInsets.all(15),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(18),
        gradient: LinearGradient(colors: highlight ? [const Color(0xFFFF4B5E), const Color(0xFF9E1529)] : [const Color(0xFF303A49), panel]),
      ),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Icon(icon, size: 32), const SizedBox(height: 15),
        Text(title, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w900)),
        const SizedBox(height: 5),
        Text(subtitle, style: const TextStyle(fontSize: 11, color: Color(0xFFE2E2E8))),
      ]),
    ),
  );
  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(child: Center(child: ConstrainedBox(
      constraints: const BoxConstraints(maxWidth: 720),
      child: ListView(
        padding: EdgeInsets.symmetric(horizontal: MediaQuery.sizeOf(context).width < 360 ? 12 : 18, vertical: 18),
        children: [if (quoting) quotePage() else homePage(), const SizedBox(height: 30)],
      ),
    ))),
  );
}
