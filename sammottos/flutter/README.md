# SAM MOTTO'S — Flutter (Android + iPhone)
Projeto unificado com um único código Dart em `lib/main.dart`. O fluxo atual inclui início responsivo, orçamento em quatro etapas, catálogo de marcas/modelos, seleção de sintomas e peças, preferência de agendamento, WhatsApp, Instagram e mapa da oficina. Resgate solicita local/referência e abre WhatsApp.

## Compilação
O GitHub Actions `.github/workflows/sammottos-flutter.yml` gera o APK Android de debug e o aplicativo iOS **somente para simulador**. Os diretórios `android/` e `ios/` são gerados no CI por `flutter create`, não substituem automaticamente o aplicativo Android Java anterior. Para iPhone físico é necessária assinatura Apple e distribuição adequada. Para publicar, criar builds release assinadas.

## Limitações atuais
Garagem guarda motos apenas durante a sessão (a persistência nativa do app Java ainda precisa ser portada). Não existe visualizador 3D nem reservas confirmadas. Ainda faltam testes em aparelhos reais, validação de compilação, integração completa com as funções Android e personalização do ícone/logo. Não apagar os projetos Android Java e iOS SwiftUI anteriores até concluir a migração.
