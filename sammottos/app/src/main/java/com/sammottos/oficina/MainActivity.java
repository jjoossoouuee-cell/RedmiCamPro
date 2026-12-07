package com.sammottos.oficina;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.NumberFormat;

public class MainActivity extends Activity {
 final int BG=0xff101419,PANEL=0xff1d242b,ORANGE=0xffff8b35,WHITE=0xfff4f5f7,MUTED=0xffaeb6c0;
 final String[] brands={"Selecione a marca","Honda","Yamaha","Suzuki","Haojue","Shineray","Royal Enfield","BMW","Outra"};
 final String[] models={"Selecione o modelo","CG 160 Fan","CG 160 Titan","Bros 160","Biz 125","Pop 110i","XRE 300","CB 300F","Fazer 150","Factor 150","FZ25","Lander 250","Crosser 150","Neo 125","Outro modelo"};
 final String[] issues={"Dificuldade para ligar","Motor falhando","Freio com problema","Troca de óleo","Relação / corrente","Problema elétrico","Barulho no motor","Revisão geral","Vazamento","Outro problema"};
 final String[] keys={"partida","falha","freio","oleo","corrente","eletrica","barulho","revisao","vazamento","outro"};
 android.content.SharedPreferences prefs;
 LinearLayout root,contentBox,issuesBox;
 Spinner brand,model,period;
 EditText year,km,otherModel,description,customer,phone,neighborhood;
 final LinkedHashSet<Integer> chosen=new LinkedHashSet<>();
 TextView estimate;
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("sam_mottos",MODE_PRIVATE);showForm();}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(6),0,dp(6));return t;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void title(String s){contentBox.addView(text(s,20,WHITE,true));space(contentBox,8);}
 EditText edit(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ORANGE));contentBox.addView(e,new LinearLayout.LayoutParams(-1,dp(55)));return e;}
 Spinner spinner(String[] values){Spinner sp=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);sp.setAdapter(adapter);sp.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ORANGE));contentBox.addView(sp,new LinearLayout.LayoutParams(-1,dp(54)));return sp;}
 Button button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(BG);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ORANGE));b.setOnClickListener(v->click.run());contentBox.addView(b,new LinearLayout.LayoutParams(-1,dp(52)));return b;}
 void page(String heading,String subtitle){
  root=vertical();root.setBackgroundColor(BG);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));contentBox=vertical();contentBox.setPadding(dp(20),dp(24),dp(20),dp(30));scroll.addView(contentBox);
  contentBox.addView(text("SAM MOTTO'S  🏍",27,ORANGE,true));contentBox.addView(text(heading,26,WHITE,true));contentBox.addView(text(subtitle,14,MUTED,false));space(contentBox,16);setContentView(root);
 }
 void showForm(){
  page("Orçamento de motos","Selecione sua moto, conte o problema e envie sua solicitação para a oficina.");
  title("1. Sua moto");brand=spinner(brands);model=spinner(models);otherModel=edit("Outro modelo, se necessário");year=edit("Ano (ex.: 2022)");year.setInputType(2);km=edit("Quilometragem (opcional)");km.setInputType(2);
  space(contentBox,14);title("2. O que está acontecendo?");
  issuesBox=vertical();contentBox.addView(issuesBox);
  for(int i=0;i<issues.length;i++){final int ix=i;CheckBox check=new CheckBox(this);check.setText(issues[i]);check.setTextColor(WHITE);check.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));check.setOnCheckedChangeListener((v,on)->{if(on)chosen.add(ix);else chosen.remove(ix);refreshEstimate();});issuesBox.addView(check);}
  description=edit("Descreva os sintomas da moto");description.setSingleLine(false);description.setMinLines(3);description.setGravity(Gravity.TOP);
  space(contentBox,14);title("3. Seus dados");customer=edit("Seu nome");phone=edit("WhatsApp com DDD");phone.setInputType(3);neighborhood=edit("Bairro (opcional)");period=spinner(new String[]{"Qualquer horário","Manhã","Tarde","Fim do dia"});
  space(contentBox,12);estimate=text("Estimativa: sob avaliação",19,ORANGE,true);contentBox.addView(estimate);
  contentBox.addView(text("Valores preliminares, sujeitos a inspeção presencial. Peças não incluídas. Problemas graves de freio ou vazamento de combustível exigem avaliação antes de circular.",12,MUTED,false));
  space(contentBox,10);button("Enviar orçamento pelo WhatsApp",this::sendQuote);space(contentBox,10);button("⚙ Configurações da oficina",this::showSettings);refreshEstimate();
 }
 String value(EditText e){return e.getText().toString().trim();}
 String money(int cents){return NumberFormat.getCurrencyInstance(new Locale("pt","BR")).format(cents/100.0);}
 void refreshEstimate(){if(estimate==null)return;int min=0,max=0;boolean unpriced=false;for(int i:chosen){int a=prefs.getInt(keys[i]+"_min",-1),b=prefs.getInt(keys[i]+"_max",-1);if(a>=0&&b>=a){min+=a;max+=b;}else unpriced=true;}estimate.setText("Estimativa: "+(chosen.isEmpty()||unpriced?"sob avaliação":money(min)+" a "+money(max)));}
 String quote(){
  String moto=brand.getSelectedItem()+" / "+(value(otherModel).isEmpty()?model.getSelectedItem():value(otherModel));
  StringBuilder problems=new StringBuilder();for(int i:chosen)problems.append("• ").append(issues[i]).append("\n");
  return "🏍️ *ORÇAMENTO — SAM MOTTO'S*\n\n*Cliente:* "+value(customer)+"\n*Contato:* "+value(phone)+"\n*Moto:* "+moto+"\n*Ano:* "+value(year)+"\n*Quilometragem:* "+value(km)+"\n*Bairro:* "+value(neighborhood)+"\n*Período:* "+period.getSelectedItem()+"\n\n*Problemas:*\n"+problems+"\n*Descrição:* "+value(description)+"\n\n*"+estimate.getText()+"*\n\nValores sujeitos a avaliação técnica e confirmação da oficina. Peças não incluídas, salvo indicação expressa.\n\nGostaria de confirmar o orçamento e agendar uma avaliação.";
 }
 void sendQuote(){
  if(brand.getSelectedItemPosition()==0||(model.getSelectedItemPosition()==0&&value(otherModel).isEmpty())||value(year).isEmpty()){toast("Informe marca, modelo e ano da moto");return;}
  if(chosen.isEmpty()&&value(description).isEmpty()){toast("Selecione ou descreva o problema");return;}
  if(value(customer).isEmpty()||value(phone).replaceAll("\\D","").length()<10){toast("Informe nome e WhatsApp com DDD");return;}
  String number=prefs.getString("whatsapp","");if(!number.matches("55\\d{10,11}")){new AlertDialog.Builder(this).setTitle("Configure o WhatsApp da oficina").setMessage("O proprietário precisa configurar o número comercial antes de receber pedidos.").setPositiveButton("Configurar",(d,w)->showSettings()).setNegativeButton("Cancelar",null).show();return;}
  try{Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+number+"?text="+Uri.encode(quote())));startActivity(intent);}catch(Exception e){toast("Não foi possível abrir o WhatsApp: "+e.getMessage());}
 }
 void showSettings(){
  page("Configurações da oficina","Configure o WhatsApp comercial e os preços de mão de obra. As alterações são salvas neste aparelho.");
  EditText whatsapp=edit("WhatsApp: 55 + DDD + telefone");whatsapp.setInputType(3);whatsapp.setText(prefs.getString("whatsapp",""));
  contentBox.addView(text("Tabela de preços por serviço (R$). Deixe vazio para orçamento sob avaliação.",14,MUTED,false));
  EditText[] mins=new EditText[issues.length],maxs=new EditText[issues.length];
  for(int i=0;i<issues.length;i++){contentBox.addView(text(issues[i],15,WHITE,true));mins[i]=edit("Mínimo (R$)");maxs[i]=edit("Máximo (R$)");mins[i].setInputType(8194);maxs[i].setInputType(8194);int a=prefs.getInt(keys[i]+"_min",-1),b=prefs.getInt(keys[i]+"_max",-1);if(a>=0)mins[i].setText(String.format(Locale.US,"%.2f",a/100.0));if(b>=0)maxs[i].setText(String.format(Locale.US,"%.2f",b/100.0));}
  space(contentBox,14);button("Salvar configurações",()->{
   String n=value(whatsapp).replaceAll("\\D","");if(!n.matches("55\\d{10,11}")){toast("Use 55 + DDD + número, apenas dígitos");return;}
   android.content.SharedPreferences.Editor editor=prefs.edit().putString("whatsapp",n);
   try{for(int i=0;i<issues.length;i++){String a=value(mins[i]).replace(",","."),b=value(maxs[i]).replace(",",".");if(a.isEmpty()&&b.isEmpty()){editor.remove(keys[i]+"_min").remove(keys[i]+"_max");continue;}if(a.isEmpty()||b.isEmpty())throw new IllegalArgumentException("Preencha mínimo e máximo de "+issues[i]);int lo=(int)Math.round(Double.parseDouble(a)*100),hi=(int)Math.round(Double.parseDouble(b)*100);if(lo<0||hi<lo||hi>100000000)throw new IllegalArgumentException("Confira os valores de "+issues[i]);editor.putInt(keys[i]+"_min",lo).putInt(keys[i]+"_max",hi);}editor.apply();toast("Configurações salvas");showForm();}catch(Exception ex){toast(ex.getMessage());}
  });button("Voltar ao orçamento",this::showForm);
  contentBox.addView(text("Atenção: este painel é local e não tem autenticação. Antes de publicar para clientes, configure o número e preços no aplicativo distribuído ou implemente um backend seguro.",12,MUTED,false));
 }
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setMessage("Voltar ao orçamento?").setPositiveButton("Sim",(d,w)->showForm()).setNegativeButton("Não",null).show();}
}