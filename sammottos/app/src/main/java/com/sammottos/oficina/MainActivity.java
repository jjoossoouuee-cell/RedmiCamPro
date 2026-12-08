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
 final int BG=0xff08090d,PANEL=0xff17191f,ORANGE=0xffed3045,WHITE=0xfff7f7f9,MUTED=0xffa3a9b5;
 final String[] brands={"Selecione a marca","Honda","Yamaha","Suzuki","Haojue","Shineray","Royal Enfield","BMW","Outra"};
 final String[] models={"Selecione o modelo","CG 160 Fan","CG 160 Titan","Bros 160","Biz 125","Pop 110i","XRE 300","CB 300F","Fazer 150","Factor 150","FZ25","Lander 250","Crosser 150","Neo 125","Outro modelo"};
 final String[] issues={"Dificuldade para ligar","Motor falhando","Freio com problema","Troca de óleo","Relação / corrente","Problema elétrico","Barulho no motor","Revisão geral","Vazamento","Outro problema"};
 final String[] keys={"partida","falha","freio","oleo","corrente","eletrica","barulho","revisao","vazamento","outro"};
 android.content.SharedPreferences prefs;
 LinearLayout root,contentBox,issuesBox;
 Spinner brand,model,period;
 BikePreview bikePreview;
 EditText year,km,otherModel,description,customer,phone,neighborhood;
 final LinkedHashSet<Integer> chosen=new LinkedHashSet<>();
 TextView estimate;
 android.graphics.drawable.GradientDrawable rounded(int color,int stroke,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 void section(String name,String helper){LinearLayout card=vertical();card.setPadding(dp(19),dp(18),dp(19),dp(18));card.setBackground(rounded(PANEL,0xff292d36,22));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(16);contentBox.addView(card,lp);contentBox=card;title(name);if(helper!=null)contentBox.addView(text(helper,13,MUTED,false));}
 void endSection(LinearLayout parent){contentBox=parent;}

 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("sam_mottos",MODE_PRIVATE);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);showForm();}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(6),0,dp(6));return t;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void title(String s){TextView t=text(s,18,WHITE,true);t.setLetterSpacing(.045f);contentBox.addView(t);space(contentBox,7);}
 EditText edit(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTextSize(15);e.setPadding(dp(16),dp(10),dp(16),dp(10));e.setBackground(rounded(0xff22252d,0xff353a46,15));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(54));ep.bottomMargin=dp(10);contentBox.addView(e,ep);return e;}
 Spinner spinner(String[] values){Spinner sp=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);sp.setAdapter(adapter);sp.setPadding(dp(12),0,dp(8),0);sp.setBackground(rounded(0xff252932,0xff3a3f4a,15));LinearLayout.LayoutParams spl=new LinearLayout.LayoutParams(-1,dp(54));spl.bottomMargin=dp(10);contentBox.addView(sp,spl);return sp;}
 Button button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(14);b.setLetterSpacing(.035f);b.setTypeface(null,Typeface.BOLD);android.graphics.drawable.GradientDrawable primary=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xffac1929,0xfff23a4c});primary.setCornerRadius(dp(16));b.setBackground(primary);b.setElevation(dp(5));b.setOnTouchListener((v,event)->{if(event.getAction()==android.view.MotionEvent.ACTION_DOWN)v.animate().scaleX(.985f).scaleY(.965f).setDuration(90).start();else if(event.getAction()==android.view.MotionEvent.ACTION_UP||event.getAction()==android.view.MotionEvent.ACTION_CANCEL)v.animate().scaleX(1f).scaleY(1f).setDuration(130).start();return false;});b.setOnClickListener(v->click.run());LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(54));bp.bottomMargin=dp(10);contentBox.addView(b,bp);return b;}
 void page(String heading,String subtitle){
  root=vertical();root.setBackgroundColor(BG);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));contentBox=vertical();contentBox.setPadding(dp(16),dp(30),dp(16),dp(35));scroll.addView(contentBox);
  LinearLayout logoRow=new LinearLayout(this);logoRow.setGravity(Gravity.CENTER_VERTICAL);ImageView monogram=new ImageView(this);monogram.setImageResource(com.sammottos.oficina.R.drawable.sam_mottos_mark);monogram.setScaleType(ImageView.ScaleType.FIT_CENTER);monogram.setBackgroundColor(Color.TRANSPARENT);logoRow.addView(monogram,new LinearLayout.LayoutParams(dp(92),dp(76)));LinearLayout wordmark=vertical();wordmark.setPadding(dp(14),0,0,0);wordmark.addView(text("SAM MOTTO'S",23,WHITE,true));wordmark.addView(text("OFICINA DE MOTOS  •  ORÇAMENTO",10,MUTED,true));logoRow.addView(wordmark);contentBox.addView(logoRow);space(contentBox,24);LinearLayout hero=vertical();hero.setPadding(dp(20),dp(20),dp(20),dp(20));android.graphics.drawable.GradientDrawable heroBg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff34202a,0xff171920,0xff101218});heroBg.setCornerRadius(dp(22));heroBg.setStroke(dp(1),0xff55343e);hero.setBackground(heroBg);TextView eyebrow=text("●  ATENDIMENTO DIGITAL  /  SAM MOTTO\'S",10,0xffff8491,true);eyebrow.setLetterSpacing(.09f);hero.addView(eyebrow);space(hero,6);hero.addView(text(heading,27,WHITE,true));hero.addView(text(subtitle,14,0xffd1d3db,false));space(hero,10);hero.addView(text("01  MOTO     →     02  DEFEITO     →     03  CONTATO",11,0xffffa5af,true));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.bottomMargin=dp(20);contentBox.addView(hero,hp);setContentView(root);
 }
 void showForm(){
  page("Orçamento de motos","Selecione sua moto, conte o problema e envie sua solicitação para a oficina.");
  LinearLayout main=contentBox;section("01  •  SUA MOTO","Escolha a marca e informe os dados do veículo.");brand=spinner(brands);model=spinner(models);bikePreview=new BikePreview(this);contentBox.addView(bikePreview,new LinearLayout.LayoutParams(-1,dp(205)));contentBox.addView(text("↔ Arraste para girar a ilustração • representação genérica, não é foto do modelo",11,MUTED,false));brand.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int p,long id){bikePreview.invalidate();}});model.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int p,long id){bikePreview.invalidate();}});otherModel=edit("Outro modelo, se necessário");year=edit("Ano (ex.: 2022)");year.setInputType(2);km=edit("Quilometragem (opcional)");km.setInputType(2);endSection(main);
  section("02  •  PROBLEMA","Selecione um ou mais sintomas.");
  issuesBox=vertical();contentBox.addView(issuesBox);
  for(int i=0;i<issues.length;i++){final int ix=i;CheckBox check=new CheckBox(this);check.setText(issues[i]);check.setTextColor(WHITE);check.setButtonTintList(android.content.res.ColorStateList.valueOf(ORANGE));check.setTextSize(15);check.setMinHeight(dp(54));check.setPadding(dp(15),dp(9),dp(12),dp(9));check.setBackground(rounded(0xff242730,0xff383d47,14));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(8);check.setLayoutParams(cp);check.setOnCheckedChangeListener((v,on)->{if(on)chosen.add(ix);else chosen.remove(ix);check.setBackground(rounded(on?0xff3d222b:0xff242730,on?ORANGE:0xff383d47,14));refreshEstimate();});issuesBox.addView(check);}
  description=edit("Descreva os sintomas da moto");description.setSingleLine(false);description.setMinLines(3);description.setGravity(Gravity.TOP);endSection(main);
  section("03  •  SEUS DADOS","Para a oficina confirmar o atendimento.");customer=edit("Seu nome");phone=edit("WhatsApp com DDD");phone.setInputType(3);neighborhood=edit("Bairro (opcional)");period=spinner(new String[]{"Qualquer horário","Manhã","Tarde","Fim do dia"});endSection(main);
  section("04  •  PRÉVIA DO ORÇAMENTO","Confira a estimativa antes de enviar.");estimate=text("Estimativa: sob avaliação",19,ORANGE,true);contentBox.addView(estimate);
  contentBox.addView(text("Valores preliminares, sujeitos a inspeção presencial. Peças não incluídas. Problemas graves de freio ou vazamento de combustível exigem avaliação antes de circular.",12,MUTED,false));
  space(contentBox,10);button("✉  SOLICITAR ORÇAMENTO NO WHATSAPP",this::sendQuote);space(contentBox,10);endSection(main);Button settingsButton=button("⚙  Configurações da oficina",this::showSettings);settingsButton.setTextColor(WHITE);settingsButton.setBackground(rounded(0xff272b34,0xff444a56,16));refreshEstimate();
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
 
 class BikePreview extends View{
  android.graphics.Paint paint=new android.graphics.Paint(3);float turn=0,lastX;
  BikePreview(android.content.Context c){super(c);setBackground(rounded(0xff12151a,0xff3c4048,18));setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  void line(android.graphics.Canvas c,int color,float width,float...xy){paint.setColor(color);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(width);paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);android.graphics.Path path=new android.graphics.Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,paint);paint.setStyle(android.graphics.Paint.Style.FILL);}
  @Override protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();canvas.save();canvas.translate(w/2,h/2+dp(6));float scale=Math.min(w/410f,h/210f);canvas.scale(scale,scale);float angle=(float)Math.cos(turn);canvas.scale(.48f+.52f*Math.abs(angle),1);int metal=0xffc7cbd1;paint.setColor(0xff2b3038);canvas.drawOval(-183,65,183,94,paint);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(12);paint.setColor(0xff08090b);canvas.drawCircle(-133,42,47,paint);canvas.drawCircle(132,42,47,paint);paint.setStrokeWidth(5);paint.setColor(metal);canvas.drawCircle(-133,42,37,paint);canvas.drawCircle(132,42,37,paint);paint.setStyle(android.graphics.Paint.Style.FILL);line(canvas,metal,8,-133,42,-62,-18,40,-18,132,42,66,-48,3,-48,-62,-18);line(canvas,ORANGE,12,-62,-18,-5,-66,69,-47,40,-18);line(canvas,metal,6,132,42,91,-78,118,-91);line(canvas,metal,7,91,-78,72,-80);line(canvas,metal,5,-62,-18,-94,-67,-133,42);paint.setColor(0xffb72131);android.graphics.Path tank=new android.graphics.Path();tank.moveTo(-28,-69);tank.lineTo(51,-64);tank.lineTo(65,-41);tank.lineTo(12,-23);tank.lineTo(-55,-32);tank.close();canvas.drawPath(tank,paint);paint.setColor(0xff242830);canvas.drawRoundRect(-110,-78,-22,-64,9,9,paint);canvas.drawRoundRect(-31,-14,38,38,9,9,paint);line(canvas,metal,4,-18,39,25,39);paint.setColor(ORANGE);canvas.drawCircle(-133,42,8,paint);canvas.drawCircle(132,42,8,paint);canvas.restore();paint.setColor(MUTED);paint.setTextSize(dp(12));paint.setTypeface(Typeface.DEFAULT_BOLD);String caption=(brand!=null&&brand.getSelectedItemPosition()>0?brand.getSelectedItem().toString()+" • ":"")+(model!=null&&model.getSelectedItemPosition()>0?model.getSelectedItem().toString():"VISUALIZAÇÃO DA MOTO");canvas.drawText(caption,dp(14),dp(22),paint);}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_DOWN){lastX=e.getX();return true;}if(e.getAction()==android.view.MotionEvent.ACTION_MOVE){turn+=(e.getX()-lastX)/90f;lastX=e.getX();invalidate();return true;}return true;}
 }
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setMessage("Voltar ao orçamento?").setPositiveButton("Sim",(d,w)->showForm()).setNegativeButton("Não",null).show();}
}