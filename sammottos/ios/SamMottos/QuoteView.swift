import SwiftUI
import UIKit

struct QuoteView: View {
 @State private var brand = "Honda"
 @State private var model = ""
 @State private var year = ""
 @State private var name = ""
 @State private var phone = ""
 @State private var notes = ""
 @State private var issues = Set<String>()
 @State private var shopWhats = "5544998140508"
 private let brands = ["Honda","Yamaha","Suzuki","Haojue","Shineray","Royal Enfield","BMW","Outra"]
 private let problems = ["Dificuldade para ligar","Motor falhando","Freio com problema","Troca de óleo","Relação / corrente","Problema elétrico","Barulho no motor","Revisão geral","Vazamento","Outro problema"]
 private let accent = Color(red: 1.0, green: 0.30, blue: 0.37)
 @State private var showRescue = false
 @AppStorage("sam_mottos_ios_garage") private var garageSaved = ""
 private var models: [String] {
  switch brand {
   case "Honda": return ["Bros 160","XRE 300","CG 160 Fan","CG 160 Titan","CG 160 Start","Biz 125","Pop 110i","CB 300F","Outro modelo"]
   case "Yamaha": return ["Fazer 150","Fazer 250","Factor 150","Lander 250","Crosser 150","Neo 125","Outro modelo"]
   default: return ["Outro modelo"]
  }
 }
 var body: some View {
  NavigationStack {
   ScrollView {
    VStack(alignment: .leading, spacing: 20) {
     HStack(spacing: 12) {
      Button { openInstagram() } label: { Text("SM").font(.system(size: 36, weight: .black, design: .rounded)).foregroundStyle(accent) }
      VStack(alignment: .leading) {
       Button("SAM MOTTO'S", action: openInstagram).font(.title2.bold()).foregroundStyle(.white)
       Text("OFICINA DE MOTOS • ORÇAMENTO").font(.caption).foregroundStyle(.secondary)
      }
     }
     Text("SUA MOTO EM BOAS MÃOS.").font(.system(size: 29, weight: .black, design: .rounded)).foregroundStyle(.white)
     HStack(spacing:12) {
      Text("ORÇAMENTO").font(.caption.bold()).foregroundStyle(.white)
      Spacer()
      Button("RESGATE ↗") { showRescue = true }.font(.caption.bold()).foregroundStyle(.white)
     }.padding(16).background(LinearGradient(colors:[accent,Color(red:0.55,green:0.07,blue:0.14)],startPoint:.topLeading,endPoint:.bottomTrailing),in:RoundedRectangle(cornerRadius:16))
     section("01 • SUA MOTO") {
      Picker("Marca", selection: $brand) { ForEach(brands,id: \.self) { Text($0) } }
      Picker("Modelo", selection: $model) {
       Text("Selecione o modelo").tag("")
       ForEach(models,id: \.self) { Text($0).tag($0) }
      }.onChange(of:brand) { _ in model = "" }
      Button("SALVAR MOTO NA GARAGEM") { saveBike() }.font(.caption.bold()).foregroundStyle(accent)
      if !garageSaved.isEmpty {
       Menu("MINHA GARAGEM") {
        ForEach(garageSaved.components(separatedBy:"|").filter { !$0.isEmpty },id: \.self) { item in
         Button(item) {
          let parts=item.components(separatedBy:" • ")
          if parts.count >= 2 { brand=parts[0]; model=parts[1] }
         }
        }
       }.foregroundStyle(.white)
      }
      TextField("Ano", text: $year).keyboardType(.numberPad)
     }
     section("02 • PROBLEMA") {
      ForEach(problems,id: \.self) { issue in
       Button { if issues.contains(issue) { issues.remove(issue) } else { issues.insert(issue) } } label: {
        HStack { Image(systemName: issues.contains(issue) ? "checkmark.square.fill" : "square");Text(issue);Spacer() }
       }.foregroundStyle(issues.contains(issue) ? accent : .primary)
      }
      TextField("Descreva os sintomas", text: $notes, axis: .vertical).lineLimit(3...6)
     }
     section("03 • SEUS DADOS") {
      TextField("Nome", text: $name)
      TextField("WhatsApp com DDD", text: $phone).keyboardType(.phonePad)
     }
     section("04 • ORÇAMENTO") {
      Text("Valor sob avaliação da oficina").font(.headline).foregroundStyle(accent)
      Text("Estimativa depende de inspeção presencial. Peças não incluídas.").font(.caption).foregroundStyle(.secondary)
     }
     Button(action: send) { Text("SOLICITAR PELO WHATSAPP").fontWeight(.bold).frame(maxWidth:.infinity).padding() }
      .buttonStyle(.plain).foregroundStyle(.white).background(accent,in:RoundedRectangle(cornerRadius:14))
      .disabled(model.isEmpty || year.isEmpty || name.isEmpty || phone.isEmpty || (issues.isEmpty && notes.isEmpty) || shopWhats.isEmpty)
     section("CONFIGURAÇÃO DA OFICINA") {
      TextField("WhatsApp comercial: 55 + DDD + número", text: $shopWhats).keyboardType(.phonePad)
      Text("Configuração local. Para publicar, configure um backend seguro.").font(.caption).foregroundStyle(.secondary)
     }
    }.padding(20)
   }.background(LinearGradient(colors:[Color(red:0.06,green:0.08,blue:0.12),Color(red:0.035,green:0.04,blue:0.06)],startPoint:.top,endPoint:.bottom))
    .preferredColorScheme(.dark)
    .navigationBarHidden(true)
    .alert("RESGATE SAM MOTTO'S",isPresented:$showRescue) {
      Button("ABRIR WHATSAPP") { openRescue() }
      Button("CANCELAR",role:.cancel) {}
    } message: { Text("Solicite resgate pelo WhatsApp. Informe sua localização ao atendente.") }
  }
 }
 @ViewBuilder func section<Content:View>(_ title:String,@ViewBuilder content:()->Content)->some View {
  VStack(alignment:.leading,spacing:14) {
   Text(title).font(.headline)
   content()
  }.padding(18).frame(maxWidth:.infinity,alignment:.leading)
   .background(Color(red:0.095,green:0.115,blue:0.15),in:RoundedRectangle(cornerRadius:20))
 }
 func openInstagram() {
  if let url=URL(string:"https://www.instagram.com/sammottos_/") { UIApplication.shared.open(url) }
 }
 func saveBike() {
  guard !model.isEmpty, !year.isEmpty else { return }
  let entry="\(brand) • \(model) • \(year)"
  var items=garageSaved.components(separatedBy:"|").filter { !$0.isEmpty }
  if !items.contains(entry) { items.append(entry) }
  garageSaved=items.joined(separator:"|")
 }
 func openRescue() {
  let message="Olá, SAM MOTTO'S! Preciso de resgate para minha moto. Vou informar minha localização."
  if let encoded=message.addingPercentEncoding(withAllowedCharacters:.urlQueryAllowed),
     let url=URL(string:"https://wa.me/5544998140508?text=\(encoded)") { UIApplication.shared.open(url) }
 }
 func send() {
  let number = shopWhats.filter { $0.isNumber }
  guard number.hasPrefix("55"), (12...13).contains(number.count) else { return }
  let text = """
  🏍️ ORÇAMENTO — SAM MOTTO'S
  Cliente: \(name)
  Contato: \(phone)
  Moto: \(brand) \(model) — \(year)
  Problemas: \(issues.sorted().joined(separator:", "))
  Descrição: \(notes)
  Valor sob avaliação e confirmação da oficina.
  """
  guard let encoded=text.addingPercentEncoding(withAllowedCharacters:.urlQueryAllowed),
   let url=URL(string:"https://wa.me/\(number)?text=\(encoded)") else {return}
  UIApplication.shared.open(url)
 }
}
