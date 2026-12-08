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
 @State private var shopWhats = ""
 private let brands = ["Honda","Yamaha","Suzuki","Haojue","Shineray","Royal Enfield","BMW","Outra"]
 private let problems = ["Dificuldade para ligar","Motor falhando","Freio com problema","Troca de óleo","Relação / corrente","Problema elétrico","Barulho no motor","Revisão geral","Vazamento","Outro problema"]
 private let accent = Color(red: 0.85, green: 0.17, blue: 0.23)
 var body: some View {
  NavigationStack {
   ScrollView {
    VStack(alignment: .leading, spacing: 20) {
     HStack(spacing: 12) {
      Text("SM").font(.system(size: 36, weight: .black, design: .rounded)).foregroundStyle(accent)
      VStack(alignment: .leading) {
       Text("SAM MOTTO'S").font(.title2.bold())
       Text("OFICINA DE MOTOS • ORÇAMENTO").font(.caption).foregroundStyle(.secondary)
      }
     }
     Text("Orçamento de motos").font(.largeTitle.bold())
     section("01 • SUA MOTO") {
      Picker("Marca", selection: $brand) { ForEach(brands,id: \.self) { Text($0) } }
      TextField("Modelo da moto", text: $model)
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
   }.background(Color(red:0.055,green:0.06,blue:0.075))
    .preferredColorScheme(.dark)
    .navigationBarHidden(true)
  }
 }
 @ViewBuilder func section<Content:View>(_ title:String,@ViewBuilder content:()->Content)->some View {
  VStack(alignment:.leading,spacing:14) {
   Text(title).font(.headline)
   content()
  }.padding(18).frame(maxWidth:.infinity,alignment:.leading)
   .background(Color(red:0.12,green:0.13,blue:0.16),in:RoundedRectangle(cornerRadius:18))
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
