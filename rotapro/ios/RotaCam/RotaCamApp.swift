import SwiftUI
import WebKit
import Vision
import CoreLocation
import UIKit

@main
struct RotaCamApp: App {
    var body: some Scene {
        WindowGroup { RotaCamScreen().ignoresSafeArea(edges: .bottom) }
    }
}

struct RotaCamScreen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> RotaCamController { RotaCamController() }
    func updateUIViewController(_ controller: RotaCamController, context: Context) {}
}

final class RotaCamController: UIViewController, WKScriptMessageHandler, UINavigationControllerDelegate, UIImagePickerControllerDelegate, CLLocationManagerDelegate, WKNavigationDelegate {
    private let web = WKWebView(frame: .zero, configuration: {
        let config = WKWebViewConfiguration()
        config.defaultWebpagePreferences.allowsContentJavaScript = true
        config.userContentController.addUserScript(WKUserScript(source: """
        window.Native={
          scan:()=>window.webkit.messageHandlers.native.postMessage({action:'scan'}),
          pick:()=>window.webkit.messageHandlers.native.postMessage({action:'pick'}),
          gps:()=>window.webkit.messageHandlers.native.postMessage({action:'gps'}),
          googleMap:(json)=>window.webkit.messageHandlers.native.postMessage({action:'googleMap',data:json}),
          navigate:(address)=>window.webkit.messageHandlers.native.postMessage({action:'navigate',data:address})
        };
        """, injectionTime: .atDocumentStart, forMainFrameOnly: true))
        return config
    }())
    private let location = CLLocationManager()
    private var lastGPSRequest = false

    override func viewDidLoad() {
        super.viewDidLoad()
        web.configuration.userContentController.add(self, name: "native")
        web.navigationDelegate = self
        web.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(web)
        NSLayoutConstraint.activate([
            web.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor),
            web.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            web.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            web.bottomAnchor.constraint(equalTo: view.bottomAnchor)
        ])
        location.delegate = self
        location.desiredAccuracy = kCLLocationAccuracyBest
        location.distanceFilter = 3
        guard let url = Bundle.main.url(forResource: "index", withExtension: "html", subdirectory: "Web") else {
            show("Arquivo Web/index.html ausente. Execute sync-web.sh antes de compilar.")
            return
        }
        web.loadFileURL(url, allowingReadAccessTo: url.deletingLastPathComponent())
    }

    func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
        guard let body = message.body as? [String: Any], let action = body["action"] as? String else { return }
        switch action {
        case "scan": chooseImage(.camera)
        case "pick": chooseImage(.photoLibrary)
        case "gps": requestGPS()
        case "navigate": navigate(body["data"] as? String ?? "")
        case "googleMap": openRoute(body["data"] as? String ?? "")
        default: break
        }
    }

    private func js(_ call: String, _ value: String) {
        let literal = String(data: try! JSONSerialization.data(withJSONObject: [value], options: [.fragmentsAllowed]), encoding: .utf8)!
        let argument = String(literal.dropFirst().dropLast())
        DispatchQueue.main.async { self.web.evaluateJavaScript("\(call)(\(argument))", completionHandler: nil) }
    }
    private func show(_ message: String) { js("window.scanStatus", message) }

    private func chooseImage(_ source: UIImagePickerController.SourceType) {
        guard UIImagePickerController.isSourceTypeAvailable(source) else {
            show("Esta câmera ou galeria não está disponível.")
            return
        }
        let picker = UIImagePickerController()
        picker.sourceType = source
        picker.delegate = self
        present(picker, animated: true)
    }
    func imagePickerControllerDidCancel(_ picker: UIImagePickerController) { picker.dismiss(animated: true) }
    func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
        let image = info[.originalImage] as? UIImage
        picker.dismiss(animated: true) { [weak self] in if let image { self?.recognize(image) } }
    }

    private func recognize(_ image: UIImage) {
        show("Lendo comanda com reconhecimento de texto do iPhone...")
        guard let cg = image.cgImage else { show("Não foi possível abrir a foto."); return }
        let request = VNRecognizeTextRequest { [weak self] request, error in
            if let error { self?.show("Erro na leitura: \(error.localizedDescription)"); return }
            let observations = (request.results as? [VNRecognizedTextObservation] ?? []).sorted {
                if abs($0.boundingBox.midY - $1.boundingBox.midY) > 0.025 { return $0.boundingBox.midY > $1.boundingBox.midY }
                return $0.boundingBox.minX < $1.boundingBox.minX
            }
            let text = observations.compactMap { $0.topCandidates(1).first?.string }.joined(separator: "\n")
            if text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                self?.show("Não encontrei texto legível. Tire outra foto com boa iluminação.")
            } else {
                self?.js("window.scanResult", text)
            }
        }
        request.recognitionLevel = .accurate
        request.recognitionLanguages = ["pt-BR", "en-US"]
        request.usesLanguageCorrection = true
        DispatchQueue.global(qos: .userInitiated).async {
            do { try VNImageRequestHandler(cgImage: cg).perform([request]) }
            catch { self.show("Falha no reconhecimento: \(error.localizedDescription)") }
        }
    }

    private func requestGPS() {
        lastGPSRequest = true
        switch location.authorizationStatus {
        case .notDetermined: location.requestWhenInUseAuthorization()
        case .authorizedAlways, .authorizedWhenInUse:
            location.startUpdatingLocation()
            location.requestLocation()
        default: js("window.gpsStatus", "Autorize a localização nas Configurações do iPhone.")
        }
    }
    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        if lastGPSRequest && (manager.authorizationStatus == .authorizedAlways || manager.authorizationStatus == .authorizedWhenInUse) { requestGPS() }
    }
    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let fix = locations.last, fix.horizontalAccuracy >= 0, fix.horizontalAccuracy <= 150,
              abs(fix.timestamp.timeIntervalSinceNow) < 30 else { return }
        let lat = fix.coordinate.latitude, lon = fix.coordinate.longitude
        DispatchQueue.main.async { self.web.evaluateJavaScript("window.setGps(\(lat),\(lon))", completionHandler: nil) }
    }
    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        js("window.gpsStatus", "GPS indisponível: \(error.localizedDescription)")
    }

    private func navigate(_ address: String) {
        guard !address.isEmpty, let escaped = address.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed),
              let url = URL(string: "https://www.google.com/maps/dir/?api=1&travelmode=driving&destination=\(escaped)") else { return }
        UIApplication.shared.open(url)
    }
    private func openRoute(_ raw: String) {
        guard let data = raw.data(using: .utf8),
              let payload = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let stops = payload["stops"] as? [[String: Any]],
              let next = stops.first,
              let lat = next["lat"] as? Double, let lon = next["lon"] as? Double,
              let url = URL(string: "https://www.google.com/maps/dir/?api=1&travelmode=driving&destination=\(lat),\(lon)") else {
            js("window.gpsStatus", "Calcule uma rota com paradas antes de abrir o mapa.")
            return
        }
        UIApplication.shared.open(url)
    }
}
