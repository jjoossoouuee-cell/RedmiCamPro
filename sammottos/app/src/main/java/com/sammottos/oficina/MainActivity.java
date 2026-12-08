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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import com.google.firebase.Timestamp;

public class MainActivity extends Activity {
 static final String SHOP_WHATSAPP="5544998140508";
 final int BG=0xff08090d,PANEL=0xff17191f,ORANGE=0xffed3045,WHITE=0xfff7f7f9,MUTED=0xffa3a9b5;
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
 String orderId="";
 final String[] components={"Motor e cabeçote","Embreagem","Câmbio","Corrente, coroa e pinhão","Freio dianteiro","Freio traseiro","Suspensão dianteira","Suspensão traseira","Rodas e pneus","Sistema elétrico","Bateria","Injeção eletrônica","Escapamento","Carenagens"};
 final LinkedHashSet<String> selectedComponents=new LinkedHashSet<>();
 final LinkedHashSet<Integer> chosen=new LinkedHashSet<>();
 TextView estimate;
 android.graphics.drawable.GradientDrawable rounded(int color,int stroke,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 void section(String name,String helper){LinearLayout card=vertical();card.setPadding(dp(17),dp(17),dp(17),dp(18));card.setBackground(rounded(0xff181b22,0xff353943,20));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(16);contentBox.addView(card,lp);contentBox=card;title(name);if(helper!=null){TextView subtitle=text(helper,12,MUTED,false);subtitle.setPadding(0,0,0,dp(10));contentBox.addView(subtitle);}}
 void endSection(LinearLayout parent){contentBox=parent;}

 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("sam_mottos",MODE_PRIVATE);initCatalog();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);showForm();}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(6),0,dp(6));return t;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void title(String s){TextView t=text(s,17,WHITE,true);t.setLetterSpacing(.045f);contentBox.addView(t);space(contentBox,7);}
 EditText edit(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTextSize(15);e.setPadding(dp(16),dp(10),dp(16),dp(10));e.setBackground(rounded(0xff11141a,0xff3b414b,13));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(48));ep.bottomMargin=dp(10);contentBox.addView(e,ep);return e;}
 Spinner spinner(String[] values){Spinner sp=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);sp.setAdapter(adapter);sp.setPadding(dp(12),0,dp(8),0);sp.setBackground(rounded(0xff11141a,0xff3b414b,13));LinearLayout.LayoutParams spl=new LinearLayout.LayoutParams(-1,dp(48));spl.bottomMargin=dp(10);contentBox.addView(sp,spl);return sp;}
 Button button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(14);b.setLetterSpacing(.035f);b.setTypeface(null,Typeface.BOLD);android.graphics.drawable.GradientDrawable primary=rounded(0xffc92235,0xffec5361,14);android.graphics.drawable.RippleDrawable ripple=new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),primary,null);b.setBackground(ripple);b.setElevation(dp(2));b.setOnTouchListener((v,event)->{if(event.getAction()==android.view.MotionEvent.ACTION_DOWN)v.animate().scaleX(.985f).scaleY(.965f).setDuration(90).start();else if(event.getAction()==android.view.MotionEvent.ACTION_UP||event.getAction()==android.view.MotionEvent.ACTION_CANCEL)v.animate().scaleX(1f).scaleY(1f).setDuration(130).start();return false;});b.setOnClickListener(v->click.run());LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(48));bp.bottomMargin=dp(10);contentBox.addView(b,bp);return b;}
 void page(String heading,String subtitle){
  root=vertical();root.setBackgroundColor(BG);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  contentBox=vertical();contentBox.setPadding(dp(18),dp(12),dp(18),dp(24));scroll.addView(contentBox);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  ImageView emblem=new ImageView(this);emblem.setImageResource(com.sammottos.oficina.R.drawable.sam_mottos_mark);emblem.setScaleType(ImageView.ScaleType.FIT_CENTER);
  header.addView(emblem,new LinearLayout.LayoutParams(dp(54),dp(54)));
  LinearLayout names=vertical();names.setPadding(dp(10),0,0,0);
  TextView name=text("SAM MOTTO'S",19,WHITE,true);
  android.text.SpannableString styled=new android.text.SpannableString("SAM MOTTO'S");
  styled.setSpan(new android.text.style.ForegroundColorSpan(ORANGE),0,3,33);
  styled.setSpan(new android.text.style.ForegroundColorSpan(0xffdce0e6),4,styled.length(),33);
  name.setText(styled);names.addView(name);
  names.addView(text("OFICINA DE MOTOS  /  ATENDIMENTO",10,MUTED,true));
  header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  TextView badge=text("ORÇAMENTO",10,0xffe8d9df,true);badge.setPadding(dp(10),dp(7),dp(10),dp(7));badge.setBackground(rounded(0xff34252d,0xff6a3d4b,30));header.addView(badge);
  contentBox.addView(header);space(contentBox,12);
  LinearLayout hero=vertical();hero.setPadding(dp(20),dp(16),dp(20),dp(16));
  android.graphics.drawable.GradientDrawable heroBg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff311a24,0xff1b1c24,0xff10131a});
  heroBg.setCornerRadius(dp(24));heroBg.setStroke(dp(1),0xff673743);hero.setBackground(heroBg);
  TextView kicker=text("SAM MOTTO'S  /  SERVIÇOS",11,0xffff9caa,true);kicker.setLetterSpacing(.12f);hero.addView(kicker);
  TextView headline=text("OFICINA DIGITAL.\nCUIDADO DE VERDADE.",24,WHITE,true);headline.setLineSpacing(0,.96f);hero.addView(headline);
  hero.addView(text("Escolha sua moto e solicite uma avaliação em poucos passos.",13,0xffd7d8de,false));
  space(hero,5);LinearLayout stat=new LinearLayout(this);stat.setGravity(Gravity.CENTER_VERTICAL);
  TextView step=text("01 / 04",14,0xffff5268,true);stat.addView(step);
  TextView tagline=text("    MOTO  →  SERVIÇOS  →  ORÇAMENTO",10,0xffe1e1e6,true);stat.addView(tagline);hero.addView(stat);
  LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.bottomMargin=dp(18);contentBox.addView(hero,hp);
  setContentView(root);
 }
 void showForm(){
  chosen.clear();selectedComponents.clear();stage=0;
  page("Sua moto merece cuidado de verdade.","Solicite uma avaliação com a equipe Sam Motto's em poucos passos.");
  Button ownerEntry=button("ÁREA DO PROPRIETÁRIO  •  ENTRAR",this::showOwnerLogin);ownerEntry.setBackground(rounded(0xff222630,0xff535c6d,13));
  button("ACOMPANHAR MEU ORÇAMENTO",this::showCustomerStatus).setBackground(rounded(0xff222630,0xff535c6d,13));
  LinearLayout outer=contentBox;
  LinearLayout progress=vertical();progress.setPadding(dp(4),0,dp(4),dp(14));progressLabel=text("ETAPA 1 DE 4",12,0xfff06776,true);progress.addView(progressLabel);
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
  for(int i=0;i<issues.length;i++){final int ix=i;CheckBox check=new CheckBox(this);check.setText(issues[i]);check.setTextColor(WHITE);check.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));check.setTextSize(14);check.setMinHeight(dp(44));check.setPadding(dp(12),dp(5),dp(10),dp(5));check.setBackground(rounded(0xff11141b,0xff373c46,13));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);check.setLayoutParams(cp);check.setOnCheckedChangeListener((v,on)->{if(on)chosen.add(ix);else chosen.remove(ix);check.setBackground(rounded(on?0xff42212b:0xff11141b,on?ORANGE:0xff383d47,14));refreshEstimate();});issuesBox.addView(check);}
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
  nextStep.setText(stage==3?"SOLICITAR ORÇAMENTO  ↗":"AVANÇAR PARA PRÓXIMA ETAPA  →");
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
 void sendQuote(){
  if(brand.getSelectedItemPosition()==0||(model.getSelectedItemPosition()==0&&value(otherModel).isEmpty())||value(year).isEmpty()){toast("Informe marca, modelo e ano da moto");return;}
  if(chosen.isEmpty()&&selectedComponents.isEmpty()&&value(description).isEmpty()){toast("Selecione ou descreva o problema");return;}
  if(value(customer).isEmpty()||value(phone).replaceAll("\\D","").length()<10){toast("Informe nome e WhatsApp com DDD");return;}
  if(orderId.isEmpty())orderId="SM-"+System.currentTimeMillis();
  String number=SHOP_WHATSAPP;if(!number.matches("55\\d{10,11}")){toast("WhatsApp da oficina indisponível");return;}
  saveQuoteAndOpenWhatsapp();
 }

 void showOwnerLogin(){
  page("Área do Proprietário","Acesso exclusivo da oficina. Não existe cadastro de administrador neste aplicativo.");
  title("ACESSO ADMINISTRATIVO");
  contentBox.addView(text("Entre com o e-mail vinculado à sua conta Firebase e sua senha. O nome de usuário personalizado será habilitado depois da configuração do servidor.",13,MUTED,false));
  EditText email=edit("E-mail do administrador");email.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
  EditText password=edit("Senha");password.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
  Button enter=button("ENTRAR COM SEGURANÇA",()->{
   String address=value(email),secret=password.getText().toString();
   if(address.isEmpty()||secret.isEmpty()){toast("Informe e-mail e senha");return;}
   enterLogin(address,secret);
  });
  button("VOLTAR AO ORÇAMENTO",this::showForm).setBackground(rounded(0xff252b35,0xff434b59,13));
 }
 void enterLogin(String email,String password){
  FirebaseAuth.getInstance().signInWithEmailAndPassword(email,password).addOnCompleteListener(this,task->{
   if(!task.isSuccessful()){toast("Não foi possível entrar. Confira suas credenciais.");return;}
   com.google.firebase.auth.FirebaseUser user=FirebaseAuth.getInstance().getCurrentUser();
   if(user==null){toast("Sessão indisponível");return;}
   user.getIdToken(true).addOnCompleteListener(this,tokenTask->{
    if(!tokenTask.isSuccessful()||tokenTask.getResult()==null||!Boolean.TRUE.equals(tokenTask.getResult().getClaims().get("admin"))){
     FirebaseAuth.getInstance().signOut();
     toast("Esta conta não tem permissão de proprietário.");return;
    }
    showOwnerHome();
   });
  });
 }
 void showOwnerHome(){
  page("Área do Proprietário","Sessão autenticada e permissão administrativa confirmada pelo Firebase.");
  title("PAINEL DE ORÇAMENTOS");
  button("VER PEDIDOS RECEBIDOS",this::showOwnerOrders);
  contentBox.addView(text("Pedidos registrados no Firebase. Somente sua conta administrativa pode alterar valores e decisões.",13,MUTED,false));
  button("SAIR DA CONTA",()->{FirebaseAuth.getInstance().signOut();showForm();});
  button("VOLTAR AO APLICATIVO",this::showForm).setBackground(rounded(0xff252b35,0xff434b59,13));
 }


 FirebaseFirestore database(){return FirebaseFirestore.getInstance();}
 void openQuoteWhatsapp(){
  try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP+"?text="+Uri.encode(quote()+"\\n\\n*Pedido:* "+orderId)));startActivity(i);toast("Envie a mensagem no WhatsApp para avisar a oficina.");}
  catch(Exception e){toast("Não foi possível abrir o WhatsApp");}
 }
 void saveQuoteAndOpenWhatsapp(){
  com.google.firebase.auth.FirebaseUser u=FirebaseAuth.getInstance().getCurrentUser();
  if(u==null){FirebaseAuth.getInstance().signInAnonymously().addOnSuccessListener(result->saveQuoteAndOpenWhatsapp()).addOnFailureListener(e->toast("Não foi possível conectar ao Firebase: "+e.getMessage()));return;}
  if(!u.isAnonymous()){toast("Saia da Área do Proprietário para solicitar orçamento como cliente.");return;}
  if(!orderId.isEmpty()&&orderId.startsWith("SM-"))orderId="";
  if(!orderId.isEmpty()){openQuoteWhatsapp();return;}
  java.util.Map<String,Object> data=new java.util.HashMap<>();
  data.put("customerUid",u.getUid());data.put("status","pending");
  data.put("motorcycle",brand.getSelectedItem()+" / "+currentModel()+" / "+value(year));
  java.util.List<String> selectedIssues=new java.util.ArrayList<>();for(int i:chosen)selectedIssues.add(issues[i]);
  data.put("issues",selectedIssues);data.put("components",new java.util.ArrayList<>(selectedComponents));
  data.put("description",value(description));data.put("customerName",value(customer));data.put("customerPhone",value(phone));
  data.put("neighborhood",value(neighborhood));data.put("preferredPeriod",String.valueOf(period.getSelectedItem()));data.put("preferredDate",requestedDate);
  data.put("createdAt",FieldValue.serverTimestamp());data.put("updatedAt",FieldValue.serverTimestamp());
  database().collection("orders").add(data).addOnSuccessListener(ref->{
   orderId=ref.getId();prefs.edit().putString("lastOrderId",orderId).apply();openQuoteWhatsapp();
  }).addOnFailureListener(e->toast("Pedido não salvo: "+e.getMessage()));
 }
 String statusLabel(String s){
  switch(s){case "pending":return "Aguardando avaliação";case "reviewing":return "Em avaliação";case "approved":return "Aprovado";case "rejected":return "Rejeitado";case "scheduled":return "Agendado";case "completed":return "Concluído";case "cancelled":return "Cancelado";default:return s;}
 }
 void showCustomerStatus(){
  String id=prefs.getString("lastOrderId","");
  if(id.isEmpty()){toast("Você ainda não possui um pedido registrado neste aparelho.");return;}
  page("Meu orçamento","Acompanhe o pedido salvo neste aparelho.");
  title("PEDIDO "+id.substring(0,Math.min(10,id.length())));
  TextView status=text("Consultando Firebase...",17,WHITE,true);contentBox.addView(status);
  com.google.firebase.auth.FirebaseUser cu=FirebaseAuth.getInstance().getCurrentUser();
  if(cu==null){status.setText("Sessão do cliente indisponível neste aparelho.");return;}
  database().collection("orders").document(id).get().addOnSuccessListener(d->{
   if(!d.exists()){status.setText("Pedido não encontrado");return;}
   status.setText(statusLabel(d.getString("status"))+"\\n"+(d.getLong("totalCents")==null?"Valor em avaliação":"Total: "+money(d.getLong("totalCents").intValue())));
  }).addOnFailureListener(e->status.setText("Não foi possível consultar o pedido: "+e.getMessage()));
  button("ATUALIZAR SITUAÇÃO",this::showCustomerStatus);
  button("VOLTAR",this::showForm).setBackground(rounded(0xff252b35,0xff434b59,13));
 }
 void showOwnerOrders(){
  com.google.firebase.auth.FirebaseUser user=FirebaseAuth.getInstance().getCurrentUser();
  if(user==null||user.isAnonymous()){showOwnerLogin();return;}
  user.getIdToken(true).addOnSuccessListener(token->{
   if(!Boolean.TRUE.equals(token.getClaims().get("admin"))){toast("Acesso negado");return;}
   page("Pedidos recebidos","Orçamentos enviados pelos clientes");
   TextView loading=text("Carregando pedidos...",14,MUTED,false);contentBox.addView(loading);
   button("ATUALIZAR LISTA",this::showOwnerOrders);
   button("VOLTAR AO PAINEL",this::showOwnerHome).setBackground(rounded(0xff252b35,0xff434b59,13));
   LinearLayout list=vertical();contentBox.addView(list);
   database().collection("orders").limit(100).get().addOnSuccessListener(snapshot->{
    loading.setText(snapshot.isEmpty()?"Nenhum pedido registrado.":"Pedidos encontrados: "+snapshot.size());
    list.removeAllViews();
    java.util.List<DocumentSnapshot> docs=new java.util.ArrayList<>(snapshot.getDocuments());
    docs.sort((a,b)->{Timestamp ta=a.getTimestamp("createdAt"),tb=b.getTimestamp("createdAt");return tb==null? -1:ta==null?1:tb.compareTo(ta);});
    for(DocumentSnapshot doc:docs){
     LinearLayout card=vertical();card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackground(rounded(PANEL,0xff3b414b,15));
     TextView summary=text((doc.getString("customerName")==null?"Cliente":doc.getString("customerName"))+" • "+statusLabel(doc.getString("status")==null?"pending":doc.getString("status"))+"\\n"+doc.getString("motorcycle"),14,WHITE,true);card.addView(summary);
     Button open=new Button(this);open.setText("ABRIR ORÇAMENTO");open.setTextColor(WHITE);open.setBackground(rounded(0xffb92136,0,12));open.setOnClickListener(v->showOwnerOrder(doc.getId()));card.addView(open);
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);list.addView(card,lp);
    }
   }).addOnFailureListener(e->loading.setText("Erro ao carregar: "+e.getMessage()));
  }).addOnFailureListener(e->toast("Não foi possível verificar permissão"));
 }
 void showOwnerOrder(String id){
  database().collection("orders").document(id).get().addOnSuccessListener(d->{
   if(!d.exists()){toast("Pedido não encontrado");showOwnerOrders();return;}
   page("Avaliar orçamento","Pedido "+id);
   title((d.getString("customerName")==null?"Cliente":d.getString("customerName"))+" • "+statusLabel(d.getString("status")==null?"pending":d.getString("status")));
   contentBox.addView(text("Moto: "+d.getString("motorcycle")+"\\nContato: "+d.getString("customerPhone")+"\\nDescrição: "+d.getString("description"),14,WHITE,false));
   contentBox.addView(text("Sintomas: "+String.valueOf(d.get("issues"))+"\\nComponentes: "+String.valueOf(d.get("components")),13,MUTED,false));
   java.util.List<java.util.Map<String,Object>> items=new java.util.ArrayList<>();
   Object raw=d.get("items");if(raw instanceof java.util.List)for(Object obj:(java.util.List<?>)raw)if(obj instanceof java.util.Map)items.add(new java.util.HashMap<>((java.util.Map<String,Object>)obj));
   LinearLayout itemList=vertical();contentBox.addView(itemList);
   Runnable redraw=()->{itemList.removeAllViews();for(int n=0;n<items.size();n++){final int index=n;java.util.Map<String,Object> item=items.get(n);TextView t=text(item.get("name")+" • "+item.get("quantity")+" x "+money(((Number)item.get("unitPriceCents")).intValue()),13,WHITE,false);itemList.addView(t);Button del=new Button(this);del.setText("Remover item");del.setOnClickListener(v->{items.remove(index);showEditEstimate(id,items,d.getLong("laborCents")==null?0:d.getLong("laborCents").intValue());});itemList.addView(del);}};
   redraw.run();
   if("pending".equals(d.getString("status"))||"reviewing".equals(d.getString("status")))button("EDITAR PEÇAS, SERVIÇOS E VALORES",()->showEditEstimate(id,items,d.getLong("laborCents")==null?0:d.getLong("laborCents").intValue()));
   if("pending".equals(d.getString("status")))button("INICIAR AVALIAÇÃO",()->changeOrderStatus(id,"reviewing"));
   if("reviewing".equals(d.getString("status")))button("ACEITAR ORÇAMENTO",()->new AlertDialog.Builder(this).setTitle("Aprovar orçamento?").setMessage("Confirma os valores salvos e a aprovação?").setPositiveButton("Aprovar",(a,b)->changeOrderStatus(id,"approved")).setNegativeButton("Cancelar",null).show());
   if("pending".equals(d.getString("status"))||"reviewing".equals(d.getString("status")))button("NEGAR ORÇAMENTO",()->new AlertDialog.Builder(this).setTitle("Rejeitar orçamento?").setPositiveButton("Rejeitar",(a,b)->changeOrderStatus(id,"rejected")).setNegativeButton("Cancelar",null).show());
   if("approved".equals(d.getString("status"))||"scheduled".equals(d.getString("status")))button("MARCAR COMO FEITO / CONCLUÍDO",()->new AlertDialog.Builder(this).setTitle("Concluir serviço?").setPositiveButton("Concluir",(a,b)->changeOrderStatus(id,"completed")).setNegativeButton("Cancelar",null).show());
   button("VOLTAR AOS PEDIDOS",this::showOwnerOrders).setBackground(rounded(0xff252b35,0xff434b59,13));
  }).addOnFailureListener(e->toast("Erro ao abrir pedido: "+e.getMessage()));
 }
 void showItemEditor(String id,java.util.List<java.util.Map<String,Object>> items,int labor,int index){
  java.util.Map<String,Object> item=items.get(index);
  page("Editar item","Ajuste a peça ou serviço.");
  EditText name=edit("Nome");name.setText(String.valueOf(item.get("name")));
  EditText quantity=edit("Quantidade");quantity.setInputType(2);quantity.setText(String.valueOf(item.get("quantity")));
  EditText price=edit("Preço unitário");price.setInputType(8194);price.setText(String.format(java.util.Locale.US,"%.2f",((Number)item.get("unitPriceCents")).doubleValue()/100));
  button("APLICAR ALTERAÇÕES",()->{
   try{int q=Integer.parseInt(value(quantity)),c=parseCents(value(price));if(value(name).isEmpty()||q<1||q>1000||c<0)throw new Exception();
    item.put("name",value(name));item.put("quantity",q);item.put("unitPriceCents",c);showEditEstimate(id,items,labor);
   }catch(Exception e){toast("Confira os dados do item");}
  });
  button("REMOVER ITEM",()->{items.remove(index);showEditEstimate(id,items,labor);});
  button("VOLTAR",()->showEditEstimate(id,items,labor));
 }
 void showEditEstimate(String id,java.util.List<java.util.Map<String,Object>> items,int labor){
  page("Editar orçamento","Valores em reais, calculados e salvos no Firebase.");
  title("PEÇAS E SERVIÇOS");
  for(int index=0;index<items.size();index++){final int itemIndex=index;java.util.Map<String,Object> i=items.get(index);contentBox.addView(text(i.get("name")+" • "+i.get("quantity")+" x "+money(((Number)i.get("unitPriceCents")).intValue()),13,WHITE,false));button("EDITAR / REMOVER: "+i.get("name"),()->showItemEditor(id,items,labor,itemIndex)).setBackground(rounded(0xff252b35,0xff434b59,13));}
  EditText name=edit("Nome da peça ou serviço");
  Spinner type=spinner(new String[]{"Peça","Serviço"});
  EditText quantity=edit("Quantidade");quantity.setInputType(2);quantity.setText("1");
  EditText price=edit("Preço unitário (ex.: 49,90)");price.setInputType(8194);
  button("ADICIONAR ITEM",()->{
   try{String n=value(name);int q=Integer.parseInt(value(quantity));int c=parseCents(value(price));if(n.isEmpty()||n.length()>120||q<1||q>1000||c<0)throw new Exception();
    java.util.Map<String,Object> item=new java.util.HashMap<>();item.put("name",n);item.put("type",type.getSelectedItemPosition()==0?"part":"service");item.put("quantity",q);item.put("unitPriceCents",c);items.add(item);showEditEstimate(id,items,labor);
   }catch(Exception e){toast("Confira nome, quantidade e preço");}
  });
  EditText laborField=edit("Mão de obra (ex.: 80,00)");laborField.setInputType(8194);laborField.setText(String.format(java.util.Locale.US,"%.2f",labor/100.0));
  EditText notes=edit("Observações para o cliente");
  button("SALVAR ORÇAMENTO",()->{
   try{
    int lc=parseCents(value(laborField));if(lc<0)throw new Exception();
    long total=lc;for(java.util.Map<String,Object> i:items)total+=((Number)i.get("unitPriceCents")).longValue()*((Number)i.get("quantity")).longValue();
    if(total>100000000||total<0||items.size()>60)throw new Exception();
    java.util.Map<String,Object> changes=new java.util.HashMap<>();changes.put("items",items);changes.put("laborCents",lc);changes.put("totalCents",total);changes.put("estimateNotes",value(notes));changes.put("status","reviewing");changes.put("updatedAt",FieldValue.serverTimestamp());
    database().collection("orders").document(id).update(changes).addOnSuccessListener(v->{toast("Valores salvos no Firebase");showOwnerOrder(id);}).addOnFailureListener(e->toast("Não foi possível salvar: "+e.getMessage()));
   }catch(Exception e){toast("Confira os valores informados");}
  });
  button("VOLTAR",()->showOwnerOrder(id)).setBackground(rounded(0xff252b35,0xff434b59,13));
 }
 int parseCents(String value){
  String v=value.trim().replace(".","").replace(",",".");
  java.math.BigDecimal amount=new java.math.BigDecimal(v).movePointRight(2);
  return amount.intValueExact();
 }
 void changeOrderStatus(String id,String status){
  java.util.Map<String,Object> changes=new java.util.HashMap<>();changes.put("status",status);changes.put("updatedAt",FieldValue.serverTimestamp());
  database().collection("orders").document(id).update(changes).addOnSuccessListener(v->{toast("Situação atualizada");showOwnerOrder(id);}).addOnFailureListener(e->toast("Não foi possível alterar: "+e.getMessage()));
 }

 // Administrative pricing requires authenticated server authorization.
 // No administrative editor is shipped in the customer-facing application.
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