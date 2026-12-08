package com.sammottos.oficina;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.NumberFormat;

public class MainActivity extends Activity {
 static final String SHOP_WHATSAPP="5544998140508";
 final int BG=0xff090b10,PANEL=0xff171c25,ORANGE=0xfffa4054,WHITE=0xfff7f8fb,MUTED=0xffa9b2c2;
 final String[] brands={"Selecione a marca","Honda","Yamaha","Suzuki","Haojue","Shineray","Royal Enfield","BMW","Outra"};
 final String[] models={"Selecione o modelo","CG 160 Fan","CG 160 Titan","Bros 160","Biz 125","Pop 110i","XRE 300","CB 300F","Fazer 150","Factor 150","FZ25","Lander 250","Crosser 150","Neo 125","Outro modelo"};
 final Map<String,String[]> catalog=new LinkedHashMap<>();
 void initCatalog(){catalog.put("Honda",new String[]{"Selecione o modelo","Bros 160","XRE 300","CG 160 Fan","CG 160 Titan","CG 160 Start","Biz 125","Pop 110i","CB 300F","Outro modelo"});catalog.put("Yamaha",new String[]{"Selecione o modelo","Fazer 150","Fazer 250","Factor 150","Lander 250","Crosser 150","Neo 125","Outro modelo"});catalog.put("Suzuki",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Haojue",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Shineray",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Royal Enfield",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("BMW",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Outra",new String[]{"Selecione o modelo","Outro modelo"});}
 void updateModels(){String brandName=String.valueOf(brand.getSelectedItem());String[] options=catalog.containsKey(brandName)?catalog.get(brandName):new String[]{"Selecione a marca primeiro"};ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,options);model.setAdapter(a);}
 String currentModel(){return value(otherModel).isEmpty()?String.valueOf(model.getSelectedItem()):value(otherModel);}
 final String[] issues={"Dificuldade para ligar","Motor falhando","Freio com problema","Troca de óleo","Relação / corrente","Problema elétrico","Barulho no motor","Revisão geral","Vazamento","Outro problema"};
 final String[] keys={"partida","falha","freio","oleo","corrente","eletrica","barulho","revisao","vazamento","outro"};
 android.content.SharedPreferences prefs;
 LinearLayout root,contentBox,issuesBox;
 Spinner brand,model,period;
 BikePreview bikePreview;
 int stage=0; LinearLayout stageHost; TextView progressLabel; Button nextStep; LinearLayout bottomNav;
 EditText year,km,otherModel,description,customer,phone,neighborhood;
 String requestedDate="";
 final String[] components={"Motor e cabeçote","Embreagem","Câmbio","Corrente, coroa e pinhão","Freio dianteiro","Freio traseiro","Suspensão dianteira","Suspensão traseira","Rodas e pneus","Sistema elétrico","Bateria","Injeção eletrônica","Escapamento","Carenagens"};
 final LinkedHashSet<String> selectedComponents=new LinkedHashSet<>();
 final LinkedHashSet<Integer> chosen=new LinkedHashSet<>();
 TextView estimate;
 static final int LOCATION_REQUEST=204;
 boolean rescuePending=false;
 android.graphics.drawable.GradientDrawable rounded(int color,int stroke,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 void section(String name,String helper){LinearLayout card=vertical();card.setPadding(dp(20),dp(20),dp(20),dp(22));card.setBackground(rounded(0xff171c25,0xff374253,24));card.setElevation(dp(3));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(16);contentBox.addView(card,lp);contentBox=card;title(name);if(helper!=null){TextView subtitle=text(helper,12,MUTED,false);subtitle.setPadding(0,0,0,dp(10));contentBox.addView(subtitle);}}
 void endSection(LinearLayout parent){contentBox=parent;}

 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("sam_mottos",MODE_PRIVATE);initCatalog();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);showForm();}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(6),0,dp(6));return t;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void title(String s){TextView t=text(s,17,WHITE,true);t.setLetterSpacing(.045f);t.setGravity(Gravity.CENTER);contentBox.addView(t);space(contentBox,7);}
 EditText edit(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTextSize(15);e.setPadding(dp(16),dp(10),dp(16),dp(10));e.setBackground(rounded(0xff10151e,0xff465264,16));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(48));ep.bottomMargin=dp(10);contentBox.addView(e,ep);return e;}
 Spinner spinner(String[] values){Spinner sp=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);sp.setAdapter(adapter);sp.setPadding(dp(12),0,dp(8),0);sp.setBackground(rounded(0xff10151e,0xff465264,16));LinearLayout.LayoutParams spl=new LinearLayout.LayoutParams(-1,dp(48));spl.bottomMargin=dp(10);contentBox.addView(sp,spl);return sp;}
 Button button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(14);b.setLetterSpacing(.035f);b.setTypeface(null,Typeface.BOLD);android.graphics.drawable.GradientDrawable primary=rounded(0xffe92d49,0xffff6579,17);android.graphics.drawable.RippleDrawable ripple=new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),primary,null);b.setBackground(ripple);b.setElevation(dp(5));b.setOnTouchListener((v,event)->{if(event.getAction()==android.view.MotionEvent.ACTION_DOWN)v.animate().scaleX(.985f).scaleY(.965f).setDuration(90).start();else if(event.getAction()==android.view.MotionEvent.ACTION_UP||event.getAction()==android.view.MotionEvent.ACTION_CANCEL)v.animate().scaleX(1f).scaleY(1f).setDuration(130).start();return false;});b.setOnClickListener(v->click.run());LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(48));bp.bottomMargin=dp(10);contentBox.addView(b,bp);return b;}
 void page(String heading,String subtitle){
  root=vertical();root.setBackgroundColor(BG);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  contentBox=vertical();contentBox.setPadding(dp(16),dp(18),dp(16),dp(28));scroll.addView(contentBox);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER);header.setPadding(dp(8),dp(12),dp(8),dp(12));header.setBackground(rounded(0xff141923,0xff394554,22));
  ImageView emblem=new ImageView(this);emblem.setImageResource(com.sammottos.oficina.R.drawable.sam_mottos_mark);emblem.setScaleType(ImageView.ScaleType.FIT_CENTER);
  header.addView(emblem,new LinearLayout.LayoutParams(dp(54),dp(54)));
  LinearLayout names=vertical();names.setPadding(dp(10),0,0,0);
  TextView name=text("SAM MOTTO'S",19,WHITE,true);
  android.text.SpannableString styled=new android.text.SpannableString("SAM MOTTO'S");
  styled.setSpan(new android.text.style.ForegroundColorSpan(ORANGE),0,3,33);
  styled.setSpan(new android.text.style.ForegroundColorSpan(0xffdce0e6),4,styled.length(),33);
  name.setText(styled);names.addView(name);
  names.addView(text("OFICINA • MECÂNICA • RESGATE",10,MUTED,true));
  header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  
  contentBox.addView(header);space(contentBox,12);
  LinearLayout hero=vertical();hero.setPadding(dp(20),dp(16),dp(20),dp(16));
  android.graphics.drawable.GradientDrawable heroBg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff55202e,0xff282130,0xff111923});
  heroBg.setCornerRadius(dp(28));heroBg.setStroke(dp(1),0xffa34c62);hero.setBackground(heroBg);hero.setElevation(dp(6));hero.setGravity(Gravity.CENTER_HORIZONTAL);
  TextView kicker=text("⚡  ATENDIMENTO RÁPIDO • SAM MOTTO'S",11,0xffff9caa,true);kicker.setLetterSpacing(.08f);kicker.setGravity(Gravity.CENTER);hero.addView(kicker);
  TextView headline=text("SUA MOTO EM\nBOAS MÃOS.",29,WHITE,true);headline.setLineSpacing(0,.96f);headline.setGravity(Gravity.CENTER);hero.addView(headline);
  TextView heroSub=text("Mecânica, manutenção e resgate de motos. Atendimento direto pelo WhatsApp.",14,0xffd7d8de,false);heroSub.setGravity(Gravity.CENTER);hero.addView(heroSub);
  space(hero,5);LinearLayout stat=new LinearLayout(this);stat.setGravity(Gravity.CENTER);
  TextView step=text("01 / 04",14,0xffff5268,true);stat.addView(step);
  TextView tagline=text("    SIMPLES  •  RÁPIDO  •  DIRETO",10,0xffe1e1e6,true);stat.addView(tagline);hero.addView(stat);
  LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.bottomMargin=dp(18);contentBox.addView(hero,hp);
  LinearLayout benefits=new LinearLayout(this);benefits.setGravity(Gravity.CENTER_VERTICAL);benefits.setPadding(dp(12),dp(8),dp(12),dp(8));benefits.setBackground(rounded(0xff131b24,0xff354557,14));
  TextView benefitText=text("✓ Sem cadastro    ✓ Atendimento humano    ✓ WhatsApp",11,0xffc7d5e5,true);benefitText.setGravity(Gravity.CENTER);benefits.addView(benefitText,new LinearLayout.LayoutParams(-1,-2));LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.bottomMargin=dp(18);contentBox.addView(benefits,bl);
  LinearLayout rescue=vertical();rescue.setPadding(dp(18),dp(16),dp(18),dp(16));rescue.setGravity(Gravity.CENTER);rescue.setBackground(rounded(0xff24202a,0xffc84b62,22));
  TextView rescueTitle=text("🏍  PRECISOU DE RESGATE?",18,WHITE,true);rescueTitle.setGravity(Gravity.CENTER);rescue.addView(rescueTitle);
  TextView rescueDesc=text("Sua moto parou? Compartilhe sua localização com a oficina para solicitar atendimento.",13,0xffe6dce3,false);rescueDesc.setGravity(Gravity.CENTER);rescue.addView(rescueDesc);
  LinearLayout saved=contentBox;contentBox=rescue;Button rescueButton=button("📍  PEDIR RESGATE AGORA",this::requestRescue);rescueButton.setBackground(rounded(0xffef3b4f,0xffff9ca9,18));rescueButton.setMinHeight(dp(56));contentBox=saved;
  LinearLayout.LayoutParams rescueLp=new LinearLayout.LayoutParams(-1,-2);rescueLp.bottomMargin=dp(20);contentBox.addView(rescue,rescueLp);
  setContentView(root);
 }
 void showForm(){
  chosen.clear();selectedComponents.clear();stage=0;
  page("Sua moto merece cuidado de verdade.","Solicite uma avaliação com a equipe Sam Motto's em poucos passos.");
  LinearLayout outer=contentBox;
  LinearLayout progress=vertical();progress.setPadding(dp(4),0,dp(4),dp(14));progress.setGravity(Gravity.CENTER);progressLabel=text("ETAPA 1 DE 4",12,0xfff06776,true);progressLabel.setGravity(Gravity.CENTER);progress.addView(progressLabel);
  LinearLayout dots=new LinearLayout(this);for(int i=0;i<4;i++){View dot=new View(this);dot.setTag(i);LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(0,dp(5),1);d.rightMargin=dp(7);dots.addView(dot,d);}progress.addView(dots);outer.addView(progress);
  stageHost=vertical();outer.addView(stageHost,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout stages=stageHost;
  contentBox=stages;
  section("01  •  IDENTIFIQUE SUA MOTO","Escolha a fabricante, modelo e ano.");
  LinearLayout vehicle=contentBox;
  brand=spinner(brands);model=spinner(new String[]{"Selecione a marca primeiro"});brand.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){updateModels();}});otherModel=edit("Outro modelo, se necessário");year=edit("Ano de fabricação");year.setInputType(2);km=edit("Quilometragem (opcional)");km.setInputType(2);
  LinearLayout garageActions=new LinearLayout(this);garageActions.setOrientation(LinearLayout.HORIZONTAL);contentBox.addView(garageActions);LinearLayout beforeGarage=contentBox;contentBox=vertical();Button saveBike=button("＋  SALVAR MOTO",this::saveGarage);saveBike.setBackground(rounded(0xff2a222b,0xff7a3542,13));garageActions.addView(contentBox,new LinearLayout.LayoutParams(0,-2,1));contentBox=vertical();Button garage=button("⌑  MINHA GARAGEM",this::openGarage);garage.setBackground(rounded(0xff252b35,0xff434b59,13));LinearLayout.LayoutParams garagelp=new LinearLayout.LayoutParams(0,-2,1);garagelp.leftMargin=dp(8);garageActions.addView(contentBox,garagelp);contentBox=beforeGarage;
  endSection(stages);
  section("02  •  O QUE ACONTECEU?","Marque os sintomas para orientar o atendimento.");
  LinearLayout defects=contentBox;issuesBox=vertical();contentBox.addView(issuesBox);
  for(int i=0;i<issues.length;i++){final int ix=i;CheckBox check=new CheckBox(this);check.setText(issues[i]);check.setTextColor(WHITE);check.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));check.setTextSize(14);check.setMinHeight(dp(50));check.setPadding(dp(12),dp(5),dp(10),dp(5));check.setBackground(rounded(0xff141b26,0xff354355,15));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);check.setLayoutParams(cp);check.setOnCheckedChangeListener((v,on)->{if(on)chosen.add(ix);else chosen.remove(ix);check.setBackground(rounded(on?0xff492532:0xff141b26,on?ORANGE:0xff354355,15));refreshEstimate();});issuesBox.addView(check);}
  contentBox.addView(text("REGIÕES DA MOTOCICLETA",12,0xfff08a97,true));contentBox.addView(text("Escolha uma região para avaliação. A seleção 3D estará disponível apenas quando houver modelo técnico validado.",12,MUTED,false));
  for(String component:components){CheckBox item=new CheckBox(this);item.setText(component);item.setTextColor(WHITE);item.setMinHeight(dp(46));item.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));item.setOnCheckedChangeListener((v,checked)->{if(checked)selectedComponents.add(component);else selectedComponents.remove(component);});contentBox.addView(item);}
  description=edit("Conte mais detalhes do problema");description.setSingleLine(false);description.setMinLines(3);description.setGravity(Gravity.TOP);endSection(stages);
  section("03  •  COMO FALAMOS COM VOCÊ?","Seus dados para confirmar o orçamento.");
  LinearLayout contacts=contentBox;customer=edit("Seu nome");phone=edit("WhatsApp com DDD");phone.setInputType(3);neighborhood=edit("Bairro (opcional)");period=spinner(new String[]{"Qualquer horário","Manhã","Tarde","Fim do dia"});Button dateButton=button("▦  SOLICITAR DATA DE AGENDAMENTO",()->{java.util.Calendar c=java.util.Calendar.getInstance();new DatePickerDialog(this,(view,y,m,d)->{requestedDate=String.format(java.util.Locale.forLanguageTag("pt-BR"),"%02d/%02d/%04d",d,m+1,y);toast("Data solicitada: "+requestedDate+" — sujeita à confirmação");},c.get(java.util.Calendar.YEAR),c.get(java.util.Calendar.MONTH),c.get(java.util.Calendar.DAY_OF_MONTH)).show();});dateButton.setBackground(rounded(0xff252b35,0xff434b59,14));contentBox.addView(text("A data é uma preferência, não uma reserva confirmada.",12,MUTED,false));endSection(stages);
  section("04  •  REVISE SUA SOLICITAÇÃO","A oficina confirma o valor final após avaliar a moto.");
  LinearLayout review=contentBox;estimate=text("Estimativa: sob avaliação",21,ORANGE,true);contentBox.addView(estimate);
  contentBox.addView(text("Peças não incluídas. Não conduza a moto se houver falha grave nos freios ou vazamento de combustível.",12,MUTED,false));endSection(stages);
  LinearLayout controls=vertical();outer.addView(controls);contentBox=controls;
  nextStep=button("AVANÇAR PARA PRÓXIMA ETAPA  →",this::nextStage);
  Button back=button("←  VOLTAR",()->{if(stage>0){stage--;renderStage();}else new AlertDialog.Builder(this).setMessage("Deseja sair do orçamento?").setPositiveButton("Sim",(d,w)->finish()).setNegativeButton("Não",null).show();});
  back.setTag("back");back.setBackground(rounded(0xff252831,0xff414650,16));
  contentBox=outer;TextView securityNote=text("ATENDIMENTO AO CLIENTE  •  Preços e agendamentos confirmados pela oficina.",11,MUTED,false);securityNote.setGravity(Gravity.CENTER);outer.addView(securityNote);
  bottomNav=new LinearLayout(this);bottomNav.setPadding(dp(8),dp(7),dp(8),dp(7));bottomNav.setBackground(rounded(0xff191c23,0xff373c46,18));LinearLayout.LayoutParams navLp=new LinearLayout.LayoutParams(-1,dp(64));navLp.setMargins(dp(12),0,dp(12),dp(9));root.addView(bottomNav,navLp);
  vehicle.setTag("vehicle");defects.setTag("defects");contacts.setTag("contacts");review.setTag("review");renderStage();
 }
 void renderStage(){
  if(stageHost==null)return;
  for(int i=0;i<stageHost.getChildCount();i++)stageHost.getChildAt(i).setVisibility(i==stage?View.VISIBLE:View.GONE);
  progressLabel.setText("ETAPA "+(stage+1)+" DE 4  •  "+new String[]{"SUA MOTO","O PROBLEMA","SEU CONTATO","CONFIRMAÇÃO"}[stage]);
  LinearLayout dots=(LinearLayout)((LinearLayout)progressLabel.getParent()).getChildAt(1);
  for(int i=0;i<dots.getChildCount();i++)dots.getChildAt(i).setBackground(rounded(i<=stage?ORANGE:0xff343943,0,4));
  if(bottomNav!=null){bottomNav.removeAllViews();String[] tabs={"MOTO","SERVIÇOS","CONTATO","REVISAR"};String[] symbols={"◈","⚒","♙","✓"};for(int i=0;i<4;i++){final int tab=i;LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER);TextView symbol=text(symbols[i],21,i==stage?ORANGE:MUTED,true);symbol.setGravity(Gravity.CENTER);TextView label=text(tabs[i],9,i==stage?WHITE:MUTED,true);label.setGravity(Gravity.CENTER);cell.addView(symbol);cell.addView(label);if(i==stage)cell.setBackground(rounded(0xff30222b,0,12));cell.setOnClickListener(v->{if(tab<=stage){stage=tab;renderStage();}else toast("Continue as etapas para avançar");});bottomNav.addView(cell,new LinearLayout.LayoutParams(0,-1,1));}}
  nextStep.setText(stage==3?"ENVIAR ORÇAMENTO PELO WHATSAPP  ↗":"CONTINUAR  →");
  View back=((LinearLayout)nextStep.getParent()).getChildAt(1);back.setVisibility(stage==0?View.GONE:View.VISIBLE);
  ScrollView scroll=(ScrollView)root.getChildAt(0);scroll.post(()->scroll.smoothScrollTo(0,0));
 }
 void nextStage(){
  if(stage==0&&(brand.getSelectedItemPosition()==0||(model.getSelectedItemPosition()==0&&value(otherModel).isEmpty())||value(year).isEmpty())){toast("Informe marca, modelo e ano");return;}
  if(stage==1&&chosen.isEmpty()&&selectedComponents.isEmpty()&&value(description).isEmpty()){toast("Selecione ou descreva o problema");return;}
  if(stage==2&&(value(customer).isEmpty()||value(phone).replaceAll("\\D","").length()<10)){toast("Informe nome e WhatsApp com DDD");return;}
  if(stage==3){sendQuote();return;}stage++;renderStage();
 }
 String value(EditText e){return e.getText().toString().trim();}
 String money(int cents){return NumberFormat.getCurrencyInstance(new Locale("pt","BR")).format(cents/100.0);}
 void refreshEstimate(){if(estimate!=null)estimate.setText("Estimativa: sob avaliação da oficina");}
 String quote(){
  String moto=brand.getSelectedItem()+" / "+currentModel();
  StringBuilder problems=new StringBuilder();for(int i:chosen)problems.append("• ").append(issues[i]).append("\n");
  return "🏍️ *ORÇAMENTO — SAM MOTTO'S*\n\n*Cliente:* "+value(customer)+"\n*Contato:* "+value(phone)+"\n*Moto:* "+moto+"\n*Ano:* "+value(year)+"\n*Quilometragem:* "+value(km)+"\n*Bairro:* "+value(neighborhood)+"\n*Período:* "+period.getSelectedItem()+"\n*Data solicitada:* "+(requestedDate.isEmpty()?"A combinar":requestedDate)+"\n*Componentes:* "+(selectedComponents.isEmpty()?"Não especificados":android.text.TextUtils.join(", ",selectedComponents))+"\n\n*Problemas:*\n"+problems+"\n*Descrição:* "+value(description)+"\n\n*"+estimate.getText()+"*\n\nValores sujeitos a avaliação técnica e confirmação da oficina. Peças não incluídas, salvo indicação expressa.\n\nGostaria de confirmar o orçamento e agendar uma avaliação.";
 }

 void openRescueWhatsapp(Location location){
  String locationText=location==null?"Localização não disponível automaticamente. Vou compartilhar meu ponto de referência pelo WhatsApp.":"📍 *Minha localização:* https://www.google.com/maps?q="+location.getLatitude()+","+location.getLongitude();
  String message="🆘 *PEDIDO DE RESGATE — SAM MOTTO'S*\\n\\nMinha moto precisa de resgate.\\n"+locationText+"\\n\\n*Situação da moto:* (descreva aqui)\\n*Ponto de referência:* (informe aqui)\\n\\nPor favor, confirme a disponibilidade do resgate.";
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP+"?text="+Uri.encode(message))));}
  catch(Exception e){toast("Não foi possível abrir o WhatsApp.");}
 }
 void requestRescue(){
  new AlertDialog.Builder(this).setTitle("Solicitar resgate de moto")
   .setMessage("O aplicativo pode obter sua localização para incluir um link do Google Maps na mensagem do WhatsApp. A mensagem só será enviada quando você confirmar no WhatsApp.")
   .setPositiveButton("Compartilhar localização",(d,w)->locateRescue())
   .setNeutralButton("Sem localização",(d,w)->openRescueWhatsapp(null))
   .setNegativeButton("Cancelar",null).show();
 }
 void locateRescue(){
  if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
   rescuePending=true;requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},LOCATION_REQUEST);return;
  }
  LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
  if(lm==null){openRescueWhatsapp(null);return;}
  try{
   String provider=lm.isProviderEnabled(LocationManager.GPS_PROVIDER)?LocationManager.GPS_PROVIDER:(lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)?LocationManager.NETWORK_PROVIDER:null);
   if(provider==null){toast("Ative a localização do celular ou envie sem localização.");openRescueWhatsapp(null);return;}
   toast("Buscando sua localização...");
   final boolean[] done={false};
   final LocationListener[] listener={null};
   Handler handler=new Handler(Looper.getMainLooper());
   listener[0]=new LocationListener(){
    @Override public void onLocationChanged(Location loc){if(done[0])return;done[0]=true;lm.removeUpdates(this);openRescueWhatsapp(loc);}
    @Override public void onProviderDisabled(String p){}
    @Override public void onProviderEnabled(String p){}
    @Override public void onStatusChanged(String p,int status,Bundle extras){}
   };
   lm.requestLocationUpdates(provider,0,0,listener[0],Looper.getMainLooper());
   handler.postDelayed(()->{if(done[0])return;done[0]=true;lm.removeUpdates(listener[0]);Location last=null;try{last=lm.getLastKnownLocation(provider);}catch(SecurityException ignored){}if(last==null)toast("Não foi possível obter a localização. Informe seu endereço no WhatsApp.");openRescueWhatsapp(last);},12000);
  }catch(SecurityException e){openRescueWhatsapp(null);}
 }
 @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults);
  if(requestCode==LOCATION_REQUEST&&rescuePending){rescuePending=false;boolean granted=false;for(int result:grantResults)if(result==PackageManager.PERMISSION_GRANTED)granted=true;if(granted)locateRescue();else openRescueWhatsapp(null);}
 }

 void sendQuote(){
  if(brand.getSelectedItemPosition()==0||(model.getSelectedItemPosition()==0&&value(otherModel).isEmpty())||value(year).isEmpty()){toast("Informe marca, modelo e ano da moto");return;}
  if(chosen.isEmpty()&&selectedComponents.isEmpty()&&value(description).isEmpty()){toast("Selecione ou descreva o problema");return;}
  if(value(customer).isEmpty()||value(phone).replaceAll("\\D","").length()<10){toast("Informe nome e WhatsApp com DDD");return;}
  try{
   Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP+"?text="+Uri.encode(quote())));
   startActivity(intent);
   toast("Confira e envie o orçamento pelo WhatsApp.");
  }catch(Exception e){toast("Não foi possível abrir o WhatsApp: "+e.getMessage());}
 }

 class BikePreview extends View{
  android.graphics.Paint paint=new android.graphics.Paint(3);float turn=0,lastX;
  BikePreview(android.content.Context c){super(c);setBackground(rounded(0xff12151a,0xff3c4048,18));setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  void line(android.graphics.Canvas c,int color,float width,float...xy){paint.setColor(color);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(width);paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);android.graphics.Path path=new android.graphics.Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,paint);paint.setStyle(android.graphics.Paint.Style.FILL);}
  @Override protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();canvas.save();canvas.translate(w/2,h/2+dp(6));float scale=Math.min(w/410f,h/210f);canvas.scale(scale,scale);float angle=(float)Math.cos(turn);canvas.scale(.48f+.52f*Math.abs(angle),1);int metal=0xffc7cbd1;paint.setColor(0xff2b3038);canvas.drawOval(-183,65,183,94,paint);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(12);paint.setColor(0xff08090b);canvas.drawCircle(-133,42,47,paint);canvas.drawCircle(132,42,47,paint);paint.setStrokeWidth(5);paint.setColor(metal);canvas.drawCircle(-133,42,37,paint);canvas.drawCircle(132,42,37,paint);paint.setStyle(android.graphics.Paint.Style.FILL);line(canvas,metal,8,-133,42,-62,-18,40,-18,132,42,66,-48,3,-48,-62,-18);line(canvas,ORANGE,12,-62,-18,-5,-66,69,-47,40,-18);line(canvas,metal,6,132,42,91,-78,118,-91);line(canvas,metal,7,91,-78,72,-80);line(canvas,metal,5,-62,-18,-94,-67,-133,42);paint.setColor(0xffb72131);android.graphics.Path tank=new android.graphics.Path();tank.moveTo(-28,-69);tank.lineTo(51,-64);tank.lineTo(65,-41);tank.lineTo(12,-23);tank.lineTo(-55,-32);tank.close();canvas.drawPath(tank,paint);paint.setColor(0xff242830);canvas.drawRoundRect(-110,-78,-22,-64,9,9,paint);canvas.drawRoundRect(-31,-14,38,38,9,9,paint);line(canvas,metal,4,-18,39,25,39);paint.setColor(ORANGE);canvas.drawCircle(-133,42,8,paint);canvas.drawCircle(132,42,8,paint);canvas.restore();paint.setColor(MUTED);paint.setTextSize(dp(12));paint.setTypeface(Typeface.DEFAULT_BOLD);String caption=(brand!=null&&brand.getSelectedItemPosition()>0?brand.getSelectedItem().toString()+" • ":"")+(model!=null&&model.getSelectedItemPosition()>0?model.getSelectedItem().toString():"VISUALIZAÇÃO DA MOTO");canvas.drawText(caption,dp(14),dp(22),paint);}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){lastX=e.getX();return true;}if(e.getAction()==android.view.MotionEvent.ACTION_MOVE){turn+=(e.getX()-lastX)/90f;lastX=e.getX();invalidate();return true;}return true;}
 }
 void saveGarage(){
  if(brand==null||brand.getSelectedItemPosition()==0||value(year).isEmpty()||(model.getSelectedItemPosition()==0&&value(otherModel).isEmpty())){toast("Escolha marca, modelo e ano antes de salvar");return;}
  String label=brand.getSelectedItem()+" • "+currentModel()+" • "+value(year);
  try{org.json.JSONArray list=new org.json.JSONArray(prefs.getString("garage","[]"));for(int i=0;i<list.length();i++)if(label.equals(list.optString(i))){toast("Essa moto já está salva");return;}list.put(label);prefs.edit().putString("garage",list.toString()).apply();toast("Moto salva na garagem");}catch(Exception e){toast("Erro ao salvar garagem");}
 }
 void openGarage(){
  try{org.json.JSONArray arr=new org.json.JSONArray(prefs.getString("garage","[]"));if(arr.length()==0){toast("Sua garagem está vazia");return;}
   String[] options=new String[arr.length()];for(int i=0;i<arr.length();i++)options[i]=arr.getString(i);
   new AlertDialog.Builder(this).setTitle("Minha garagem • motos salvas").setItems(options,(d,which)->{String[] parts=options[which].split(" • ");if(parts.length<3)return;for(int i=0;i<brands.length;i++)if(brands[i].equals(parts[0]))brand.setSelection(i);model.post(()->{boolean found=false;String[] current=catalog.get(parts[0]);if(current!=null)for(int i=0;i<current.length;i++)if(current[i].equals(parts[1])){model.setSelection(i);found=true;break;}if(!found){if(current!=null)model.setSelection(current.length-1);otherModel.setText(parts[1]);}else otherModel.setText("");year.setText(parts[2]);toast("Moto selecionada");});}).setNeutralButton("Limpar garagem",(d,w)->new AlertDialog.Builder(this).setTitle("Apagar garagem?").setPositiveButton("Apagar",(a,b)->{prefs.edit().remove("garage").apply();toast("Garagem apagada");}).setNegativeButton("Cancelar",null).show()).setNegativeButton("Fechar",null).show();
  }catch(Exception e){toast("Não foi possível abrir a garagem");}
 }
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setMessage("Voltar ao orçamento?").setPositiveButton("Sim",(d,w)->showForm()).setNegativeButton("Não",null).show();}
}