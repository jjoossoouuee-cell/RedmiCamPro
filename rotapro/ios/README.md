# RotaCam iOS 1.9 (projeto-fonte)

Este projeto usa SwiftUI + WKWebView + Vision OCR + CoreLocation. Reaproveita a interface e a lógica de entregas do Android, com uma ponte nativa para câmera, galeria, GPS e abertura de navegação externa.

## Gerar e executar no Mac
1. Instale Xcode e XcodeGen (por exemplo, `brew install xcodegen`).
2. Na raiz do repositório, execute `sh rotapro/ios/sync-web.sh`.
3. Execute `cd rotapro/ios && xcodegen generate`.
4. Abra `RotaCam.xcodeproj` no Xcode, escolha seu Team de assinatura e execute no iPhone.
5. Configure um ícone iOS AppIcon no catálogo de assets antes de distribuir.

**Limitações atuais:** não foi compilado ou testado em iPhone. A opção de mapa Google interno abre a primeira parada no navegador/Google Maps, não um mapa nativo incorporado. A interface depende da internet para Leaflet, geocodificação e OSRM. O reconhecimento de texto via Vision não garante leitura perfeita de todas as comandas. Distribuição IPA/TestFlight exige assinatura Apple e ambiente macOS/Xcode.
