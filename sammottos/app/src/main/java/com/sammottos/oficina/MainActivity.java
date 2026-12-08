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
 final int BG=0xff050607,PANEL=0xff15171a,ORANGE=0xffd60013,ACCENT=0xffff2639,WHITE=0xfff6f7fa,MUTED=0xffa5adbb;
 final String[] brands={"Selecione a marca","Honda","Yamaha","Suzuki","Haojue","Shineray","Royal Enfield","BMW","Outra"};
 final String[] models={"Selecione o modelo","CG 160 Fan","CG 160 Titan","Bros 160","Biz 125","Pop 110i","XRE 300","CB 300F","Fazer 150","Factor 150","FZ25","Lander 250","Crosser 150","Neo 125","Outro modelo"};
 final Map<String,String[]> catalog=new LinkedHashMap<>();
 void initCatalog(){catalog.put("Honda",new String[]{"Selecione o modelo","Bros 160","XRE 300","CG 160 Fan","CG 160 Titan","CG 160 Start","Biz 125","Pop 110i","CB 300F","Outro modelo"});catalog.put("Yamaha",new String[]{"Selecione o modelo","Fazer 150","Fazer 250","Factor 150","Lander 250","Crosser 150","Neo 125","Outro modelo"});catalog.put("Suzuki",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Haojue",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Shineray",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Royal Enfield",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("BMW",new String[]{"Selecione o modelo","Outro modelo"});catalog.put("Outra",new String[]{"Selecione o modelo","Outro modelo"});}
 void updateModels(){String brandName=String.valueOf(brand.getSelectedItem());String[] options=catalog.containsKey(brandName)?catalog.get(brandName):new String[]{"Selecione a marca primeiro"};model.setAdapter(spinnerAdapter(options));}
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
 LinearLayout quoteControls,quoteProgress; TextView quoteFooter; boolean quoteOpen=false;
 String rescueProblem="",rescueReference=""; AlertDialog garageDialog;
 static final int LOCATION_REQUEST=204;
 boolean rescuePending=false;
 android.graphics.drawable.GradientDrawable rounded(int color,int stroke,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 void section(String name,String helper){
  LinearLayout block=vertical();block.setPadding(dp(16),dp(17),dp(16),dp(17));block.setBackground(premiumPanel());block.setElevation(dp(5));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(16);lp.leftMargin=dp(2);lp.rightMargin=dp(2);contentBox.addView(block,lp);
  contentBox=block;
  TextView eyebrow=text("SAM MOTTO'S   /   ATENDIMENTO PREMIUM",10,ACCENT,true);eyebrow.setLetterSpacing(.17f);contentBox.addView(eyebrow);
  TextView heading=text(name,25,WHITE,true);heading.setLetterSpacing(-.015f);contentBox.addView(heading);
  if(helper!=null){TextView hint=text(helper,14,MUTED,false);contentBox.addView(hint);}
  View rule=new View(this);rule.setBackgroundColor(0xff343d4a);LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(-1,dp(1));rl.setMargins(0,dp(12),0,dp(14));contentBox.addView(rule,rl);
 }
 void endSection(LinearLayout parent){contentBox=parent;}
 android.graphics.drawable.GradientDrawable premiumPanel(){android.graphics.drawable.GradientDrawable d=gradient(new int[]{0xff202225,0xff111214,0xff17181b},18);d.setStroke(dp(1),0xff414247);return d;}
 android.graphics.drawable.GradientDrawable premiumField(){android.graphics.drawable.GradientDrawable d=gradient(new int[]{0xff232427,0xff151619},13);d.setStroke(dp(1),0xff515258);return d;}

 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("sam_mottos",MODE_PRIVATE);initCatalog();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(0);showForm();String route=getIntent().getStringExtra("route");if(route!=null){root.post(()->{switch(route){case "quote":openQuote();break;case "rescue":requestRescue();break;case "garage":openGarage();break;case "revision":openRevisionChecklist();break;case "services":openServicesMenu();break;case "parts":openPartsMenu();break;case "location":showLocationPage();break;case "contact":openContactMenu();break;case "notifications":showNotifications();break;case "settings":showSettings();break;case "about":showAbout();break;default:break;}});}}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(6),0,dp(6));return t;}
 LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 void space(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void title(String s){TextView t=text(s,21,WHITE,true);t.setLetterSpacing(.015f);contentBox.addView(t);space(contentBox,7);}
 EditText edit(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setTextSize(15);e.setPadding(dp(18),dp(12),dp(18),dp(12));e.setBackground(premiumField());LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(56));ep.bottomMargin=dp(13);contentBox.addView(e,ep);return e;}
 ArrayAdapter<String> spinnerAdapter(String[] values){
  ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,values){
   @Override public View getView(int position,View convertView,android.view.ViewGroup parent){
    TextView row=(TextView)super.getView(position,convertView,parent);
    row.setTextColor(WHITE);row.setTextSize(15);row.setSingleLine(true);
    row.setEllipsize(android.text.TextUtils.TruncateAt.END);row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(dp(10),0,dp(12),0);return row;
   }
  };
  adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);return adapter;
 }
 void showPicker(Spinner sp,String title){
  if(sp.getAdapter()==null)return;
  android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
  if(keyboard!=null)keyboard.hideSoftInputFromWindow(sp.getWindowToken(),0);
  sp.clearFocus();
  int count=sp.getAdapter().getCount();String[] items=new String[count];
  for(int i=0;i<count;i++)items[i]=String.valueOf(sp.getAdapter().getItem(i));
  AlertDialog dialog=new AlertDialog.Builder(this,AlertDialog.THEME_DEVICE_DEFAULT_DARK)
   .setTitle(title).setSingleChoiceItems(items,sp.getSelectedItemPosition(),(d,which)->{
    sp.setSelection(which);d.dismiss();
   }).setNegativeButton("CANCELAR",(d,w)->d.dismiss()).create();
  dialog.setOnShowListener(d->{
   if(dialog.getWindow()!=null)dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
   if(dialog.getListView()!=null){dialog.getListView().setDividerHeight(dp(1));dialog.getListView().setBackgroundColor(0xff171d27);}
  });
  dialog.show();
 }
 Spinner spinner(String[] values){
  Spinner sp=new Spinner(this);sp.setAdapter(spinnerAdapter(values));sp.setFocusable(false);
  sp.setPadding(dp(12),0,dp(8),0);sp.setBackground(rounded(0xff202733,0xff4a5363,14));
  LinearLayout.LayoutParams spl=new LinearLayout.LayoutParams(-1,dp(52));spl.bottomMargin=dp(10);contentBox.addView(sp,spl);
  sp.setOnTouchListener((v,e)->{
   if(e.getAction()==MotionEvent.ACTION_UP){
    String title=sp==brand?"SELECIONE A MARCA":sp==model?"SELECIONE O MODELO":"PREFERÊNCIA DE HORÁRIO";
    showPicker(sp,title);
   }
   return true;
  });
  return sp;
 }
 Button button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(WHITE);b.setTextSize(14);b.setLetterSpacing(.035f);b.setTypeface(null,Typeface.BOLD);android.graphics.drawable.GradientDrawable primary=gradient(new int[]{0xffff2639,0xffd60013,0xff8d0010},13);android.graphics.drawable.RippleDrawable ripple=new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),primary,null);b.setBackground(ripple);b.setElevation(dp(7));b.setOnTouchListener((v,event)->{if(event.getAction()==android.view.MotionEvent.ACTION_DOWN)v.animate().scaleX(.985f).scaleY(.965f).setDuration(90).start();else if(event.getAction()==android.view.MotionEvent.ACTION_UP||event.getAction()==android.view.MotionEvent.ACTION_CANCEL)v.animate().scaleX(1f).scaleY(1f).setDuration(130).start();return false;});b.setOnClickListener(v->click.run());LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(60));bp.bottomMargin=dp(13);contentBox.addView(b,bp);return b;}
 android.graphics.drawable.GradientDrawable gradient(int[] colors,int radius){
  android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,colors);g.setCornerRadius(dp(radius));return g;
 }
 class BrandMark extends View{
  android.graphics.Paint p=new android.graphics.Paint(3);
  BrandMark(){super(MainActivity.this);}
  @Override protected void onDraw(android.graphics.Canvas c){
   super.onDraw(c);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)*.78f;
   p.setColor(ORANGE);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(3));c.drawCircle(cx,cy,r*.78f,p);
   for(int i=0;i<12;i++){double a=i*Math.PI/6;c.drawLine(cx+(float)Math.cos(a)*r*.8f,cy+(float)Math.sin(a)*r*.8f,cx+(float)Math.cos(a)*r,cy+(float)Math.sin(a)*r,p);}
   p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(WHITE);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextSize(dp(19));p.setTextAlign(android.graphics.Paint.Align.CENTER);c.drawText("SM",cx,cy+dp(7),p);
  }
 }
 void openInstagram(){
  String profile="https://www.instagram.com/sammottos_/";
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(profile)));}
  catch(Exception e){toast("Não foi possível abrir o Instagram.");}
 }
 void openWorkshopMap(){
  String address="Rua Universo, Jardim Universo, Maringá, Paraná, Brasil";
  String uri="https://www.google.com/maps/search/?api=1&query="+Uri.encode(address);
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(uri)));}
  catch(Exception e){toast("Não foi possível abrir o mapa.");}
 }
 boolean tileTouch(View v,android.view.MotionEvent e){if(e.getAction()==android.view.MotionEvent.ACTION_DOWN)v.animate().scaleX(.97f).scaleY(.97f).setDuration(90).start();else if(e.getAction()==android.view.MotionEvent.ACTION_UP||e.getAction()==android.view.MotionEvent.ACTION_CANCEL)v.animate().scaleX(1).scaleY(1).setDuration(150).start();return false;}
 android.graphics.drawable.Drawable redEdgePanel(int radius){
  android.graphics.drawable.GradientDrawable surface=gradient(new int[]{0xff292a2d,0xff080809,0xff1b1b1d},radius);
  surface.setStroke(dp(1),0xffa5a6aa);
  android.graphics.drawable.GradientDrawable glow=gradient(new int[]{0xffed1228,0xff970a1b},radius);
  glow.setStroke(dp(2),0xffff344b);
  android.graphics.drawable.LayerDrawable layers=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{glow,surface});
  layers.setLayerInset(1,dp(2),dp(2),dp(2),dp(2));return layers;
 }
 LinearLayout shortcut(String symbol,String name,Runnable click){LinearLayout c=vertical();c.setGravity(Gravity.CENTER);c.setPadding(dp(4),dp(9),dp(4),dp(9));android.graphics.drawable.GradientDrawable g=gradient(new int[]{0xff1c1c1e,0xff070708,0xff141416},17);g.setStroke(dp(1),0xff485461);c.setBackground(neonPanel(17));TextView icon=text(symbol,27,WHITE,true);icon.setGravity(Gravity.CENTER);c.addView(icon);TextView label=text(name,11,WHITE,true);label.setGravity(Gravity.CENTER);label.setMaxLines(2);c.addView(label);c.setOnClickListener(v->click.run());c.setOnTouchListener((v,e)->tileTouch(v,e));return c;}
 class WorkshopArt extends View {
  final int type;final android.graphics.Paint paint=new android.graphics.Paint(3);
  WorkshopArt(int t){super(MainActivity.this);type=t;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
  @Override protected void onDraw(android.graphics.Canvas c){
   float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;
   paint.setStyle(android.graphics.Paint.Style.FILL);
   paint.setShader(new android.graphics.LinearGradient(0,0,w,h,new int[]{0xff090a0c,0xff242528,0xff08090b},null,android.graphics.Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,paint);paint.setShader(null);
   paint.setStrokeWidth(d*.55f);paint.setColor(0x244e5156);
   for(int i=-25;i<w+h;i+=8*d)c.drawLine(i,0,i-h,h,paint);
   paint.setColor(0xffed0b20);paint.setStrokeWidth(3*d);
   c.drawLine(w*.63f,0,w*.42f,h,paint);
   paint.setShadowLayer(10*d,0,0,0xffed0b20);c.drawLine(w*.64f,0,w*.43f,h,paint);paint.clearShadowLayer();
   float cx=w*.87f,cy=h*.63f,r=Math.min(w*.38f,h*.75f);
   if(type==1){cx=w*.86f;cy=h*.58f;r=Math.min(w*.37f,h*.8f);}
   paint.setStyle(android.graphics.Paint.Style.STROKE);
   for(int j=0;j<5;j++){paint.setColor(j%2==0?0xff8e9299:0xff303339);paint.setStrokeWidth((j==0?12:5)*d);c.drawCircle(cx,cy,r*(1-j*.18f),paint);}
   paint.setColor(0xffb7bbc1);paint.setStrokeWidth(2*d);
   for(int i=0;i<18;i++){double a=i*Math.PI/9;float x=cx+(float)Math.cos(a)*r*.75f,y=cy+(float)Math.sin(a)*r*.75f;c.drawCircle(x,y,3.5f*d,paint);}
   paint.setColor(0xffdd0b22);paint.setStrokeWidth(13*d);c.drawArc(cx-r*.7f,cy-r*.7f,cx+r*.7f,cy+r*.7f,-50,60,false,paint);
   paint.setStyle(android.graphics.Paint.Style.FILL);
  }
 }
 android.graphics.drawable.GradientDrawable neonPanel(int radius){android.graphics.drawable.GradientDrawable g=gradient(new int[]{0xff27282b,0xff08090b,0xff18191c},radius);g.setStroke(dp(1),0xffaeb0b6);return g;}
 void page(String heading,String subtitle){
  root=vertical();root.setBackground(gradient(new int[]{0xff030304,0xff09090a,0xff020203},0));
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  contentBox=vertical();contentBox.setPadding(dp(12),dp(4),dp(12),dp(18));scroll.addView(contentBox);
  LinearLayout top=vertical();top.setGravity(Gravity.CENTER);top.setPadding(dp(12),dp(7),dp(12),dp(8));android.graphics.drawable.GradientDrawable headerSurface=gradient(new int[]{0xff1e2023,0xff101113,0xff08090b},18);headerSurface.setStroke(dp(1),0xff303946);top.setBackgroundColor(0xff08090b);
  ImageView logo=new ImageView(this);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
  int logoId=getResources().getIdentifier("sam_mottos_logo","drawable",getPackageName());
  if(logoId!=0)logo.setImageResource(logoId);else logo.setImageResource(R.drawable.sam_mottos_mark);
  top.addView(logo,new LinearLayout.LayoutParams(-1,dp(118)));
  logo.setContentDescription("Abrir Instagram oficial SAM MOTTO'S");
  logo.setOnClickListener(v->openInstagram());
  TextView brandTitle=text("SAM MOTTO'S",34,WHITE,true);brandTitle.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC));brandTitle.setLetterSpacing(-.025f);brandTitle.setGravity(Gravity.CENTER);
  android.text.SpannableString chromeName=new android.text.SpannableString("SAM MOTTO'S");
  chromeName.setSpan(new android.text.style.ForegroundColorSpan(0xffff303b),0,3,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  chromeName.setSpan(new android.text.style.ForegroundColorSpan(0xffdce1e8),4,11,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  brandTitle.setText(chromeName);brandTitle.setShadowLayer(dp(4),0,dp(2),0xff66181d);top.addView(brandTitle);
  brandTitle.setOnClickListener(v->openInstagram());
  TextView descriptor=text("MECÂNICA DE MOTOS",10,ACCENT,true);descriptor.setGravity(Gravity.CENTER);descriptor.setLetterSpacing(.12f);top.addView(descriptor);
  TextView versionStamp=text("VISUAL 2.0  •  SAM MOTTO'S",9,0xff92959c,true);versionStamp.setGravity(Gravity.CENTER);versionStamp.setLetterSpacing(.09f);versionStamp.setVisibility(View.GONE);
  FrameLayout wrenchMark=new FrameLayout(this);
  TextView wrenchLeft=text("🔧",23,0xffd5d9e0,true);wrenchLeft.setGravity(Gravity.CENTER);wrenchLeft.setRotation(-42f);
  TextView wrenchRight=text("🔧",23,0xffd5d9e0,true);wrenchRight.setGravity(Gravity.CENTER);wrenchRight.setRotation(42f);wrenchRight.setScaleX(-1f);
  FrameLayout.LayoutParams wrenchLp=new FrameLayout.LayoutParams(dp(40),dp(34),Gravity.CENTER);
  wrenchMark.addView(wrenchLeft,wrenchLp);wrenchMark.addView(wrenchRight,new FrameLayout.LayoutParams(dp(45),dp(42),Gravity.CENTER));
  LinearLayout.LayoutParams wrenchRow=new LinearLayout.LayoutParams(-1,dp(23));wrenchRow.topMargin=dp(3);top.addView(wrenchMark,wrenchRow);
  View redRule=new View(this);redRule.setBackgroundColor(0xffe40021);LinearLayout.LayoutParams redRuleLp=new LinearLayout.LayoutParams(dp(126),dp(2));redRuleLp.topMargin=dp(4);top.addView(redRule,redRuleLp);
  LinearLayout.LayoutParams topLp=new LinearLayout.LayoutParams(-1,-2);topLp.bottomMargin=dp(10);contentBox.addView(top,topLp);
  FrameLayout heroFrame=new FrameLayout(this);heroFrame.setBackground(neonPanel(20));heroFrame.setClipToOutline(true);
  heroFrame.addView(new WorkshopArt(1),new FrameLayout.LayoutParams(-1,-1));
  LinearLayout hero=vertical();hero.setPadding(dp(17),dp(13),dp(17),dp(14));hero.setBackground(gradient(new int[]{0xe908090b,0xc6090a0c,0x00000000},0));heroFrame.addView(hero,new FrameLayout.LayoutParams(-1,-1));
  TextView kicker=text("●  MARINGÁ / PR   •   OFICINA ESPECIALIZADA",10,ACCENT,true);kicker.setLetterSpacing(.10f);hero.addView(kicker);
  TextView headline=text("SAM MOTTO'S",26,WHITE,true);headline.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC));headline.setLetterSpacing(.01f);hero.addView(headline);
  hero.addView(text("MECÂNICA DE MOTOS • MARINGÁ",13,0xffd4d6dc,false));
  LinearLayout.LayoutParams heroLp=new LinearLayout.LayoutParams(-1,dp(115));heroLp.bottomMargin=dp(15);contentBox.addView(heroFrame,heroLp);
  
  LinearLayout serviceRow=new LinearLayout(this);serviceRow.setOrientation(LinearLayout.HORIZONTAL);
  LinearLayout quoteTile=vertical();quoteTile.setPadding(dp(14),dp(10),dp(12),dp(10));quoteTile.setGravity(Gravity.CENTER);android.graphics.drawable.GradientDrawable quoteSurface=gradient(new int[]{0xff171719,0xff070708,0xff19191b},19);quoteSurface.setStroke(dp(1),0xff546070);quoteSurface.setStroke(dp(2),0xffe02a38);quoteTile.setBackground(redEdgePanel(19));quoteTile.setElevation(dp(5));
  quoteTile.addView(text("☑",34,WHITE,true));quoteTile.addView(text("Orçamento  ❯",16,WHITE,true));quoteTile.addView(text("Solicite seu serviço",12,WHITE,false));
  LinearLayout rescueTile=vertical();rescueTile.setPadding(dp(14),dp(10),dp(12),dp(10));rescueTile.setGravity(Gravity.CENTER);android.graphics.drawable.GradientDrawable rescueSurface=gradient(new int[]{0xff241012,0xff080809,0xff191013},19);rescueSurface.setStroke(dp(1),0xffa32231);rescueSurface.setStroke(dp(2),0xffe02a38);rescueTile.setBackground(redEdgePanel(19));rescueTile.setElevation(dp(5));
  rescueTile.addView(text("🛻",31,WHITE,true));rescueTile.addView(text("Resgate  ❯",16,WHITE,true));rescueTile.addView(text("Guincho e resgate",12,WHITE,false));
  LinearLayout.LayoutParams tile1=new LinearLayout.LayoutParams(0,-2,1);tile1.rightMargin=dp(10);serviceRow.addView(quoteTile,tile1);serviceRow.addView(rescueTile,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout.LayoutParams sr=new LinearLayout.LayoutParams(-1,dp(100));sr.setMargins(0,dp(5),0,dp(14));contentBox.addView(serviceRow,sr);
  quoteTile.setOnClickListener(v->openQuote());quoteTile.setOnTouchListener((v,e)->tileTouch(v,e));
  rescueTile.setOnClickListener(v->requestRescue());rescueTile.setOnTouchListener((v,e)->tileTouch(v,e));
  LinearLayout shortcuts=new LinearLayout(this);shortcuts.setOrientation(LinearLayout.HORIZONTAL);
  String[] shortcutSymbols={"♧","⚒","▣","⌖"};String[] shortcutLabels={"Minha Moto","Serviços","Peças","Localização"};
  Runnable[] shortcutActions={this::openGarage,this::openServicesMenu,this::openPartsMenu,this::showLocationPage};
  for(int i=0;i<4;i++){LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,dp(77),1);if(i<3)sp.rightMargin=dp(7);shortcuts.addView(shortcut(shortcutSymbols[i],shortcutLabels[i],shortcutActions[i]),sp);}
  LinearLayout.LayoutParams shortcutsLp=new LinearLayout.LayoutParams(-1,-2);shortcutsLp.bottomMargin=dp(16);contentBox.addView(shortcuts,shortcutsLp);
  LinearLayout reviewBanner=new LinearLayout(this);reviewBanner.setGravity(Gravity.CENTER_VERTICAL);reviewBanner.setPadding(dp(15),dp(13),dp(13),dp(13));
  android.graphics.drawable.GradientDrawable reviewBg=gradient(new int[]{0xff281719,0xff070708,0xff151416},18);reviewBg.setStroke(dp(1),0xffa32432);reviewBg.setStroke(dp(2),0xffd61c2d);reviewBanner.setBackground(redEdgePanel(18));
  reviewBanner.addView(text("⚒",27,ACCENT,true));LinearLayout reviewText=vertical();reviewText.setPadding(dp(12),0,0,0);reviewText.addView(text("Revisão Completa",17,WHITE,true));reviewText.addView(text("Mais segurança e desempenho para sua moto.",12,MUTED,false));reviewBanner.addView(reviewText,new LinearLayout.LayoutParams(0,-2,1));reviewBanner.addView(text("›",28,ACCENT,true));reviewBanner.setOnClickListener(v->openRevisionChecklist());
  LinearLayout.LayoutParams reviewLp=new LinearLayout.LayoutParams(-1,dp(83));reviewLp.bottomMargin=dp(16);contentBox.addView(reviewBanner,reviewLp);
  LinearLayout rescueBar=new LinearLayout(this);rescueBar.setGravity(Gravity.CENTER_VERTICAL);rescueBar.setPadding(dp(15),dp(8),dp(12),dp(8));rescueBar.setBackground(rounded(0xff211d26,0xff69404b,16));
  TextView rescueLabel=text("📍  RESGATE COM LOCALIZAÇÃO",12,WHITE,true);rescueBar.addView(rescueLabel,new LinearLayout.LayoutParams(0,-2,1));
  TextView rescueArrow=text("SOLICITAR  ↗",11,ACCENT,true);rescueBar.addView(rescueArrow);
  rescueBar.setOnClickListener(v->requestRescue());rescueBar.setOnTouchListener((v,e)->tileTouch(v,e));LinearLayout.LayoutParams rb=new LinearLayout.LayoutParams(-1,dp(55));rb.bottomMargin=dp(20);contentBox.addView(rescueBar,rb);
  LinearLayout serviceStrip=new LinearLayout(this);serviceStrip.setGravity(Gravity.CENTER);serviceStrip.setPadding(dp(7),dp(12),dp(7),dp(12));serviceStrip.setBackground(rounded(0xff1b222d,0xff3d4655,16));
  TextView services=text("⚙  MOTOR     •     FREIOS     •     REVISÃO     •     ELÉTRICA",10,0xffc7ccd4,true);services.setGravity(Gravity.CENTER);serviceStrip.addView(services);
  LinearLayout.LayoutParams stripLp=new LinearLayout.LayoutParams(-1,-2);stripLp.setMargins(0,dp(8),0,dp(15));contentBox.addView(serviceStrip,stripLp);
  // A oficina fica no rodapé da página, depois das ações de atendimento.
  LinearLayout footer=vertical();footer.setPadding(0,dp(23),0,dp(10));
  TextView locationHeading=text("NOSSA OFICINA",12,ACCENT,true);
  locationHeading.setLetterSpacing(.15f);footer.addView(locationHeading);
  TextView locationHint=text("Atendimento em Maringá, Paraná. Toque para abrir a rota.",12,MUTED,false);
  footer.addView(locationHint);
  LinearLayout locationCard=new LinearLayout(this);locationCard.setGravity(Gravity.CENTER_VERTICAL);locationCard.setPadding(dp(17),dp(18),dp(15),dp(18));
  android.graphics.drawable.GradientDrawable locationSurface=gradient(new int[]{0xff252629,0xff121315},16);locationSurface.setStroke(dp(1),0xff465262);locationCard.setBackground(locationSurface);locationCard.setElevation(dp(3));
  TextView pin=text("📍",26,ACCENT,true);pin.setGravity(Gravity.CENTER);locationCard.addView(pin,new LinearLayout.LayoutParams(dp(39),-2));
  LinearLayout locationText=vertical();locationText.setPadding(dp(10),0,0,0);
  TextView city=text("MARINGÁ  •  PARANÁ",15,WHITE,true);city.setLetterSpacing(.045f);locationText.addView(city);
  locationText.addView(text("Rua Universo, Jardim Universo",13,0xffd4d6dc,false));
  locationText.addView(text("VER ENDEREÇO NO MAPA",10,ACCENT,true));
  locationCard.addView(locationText,new LinearLayout.LayoutParams(0,-2,1));
  TextView directions=text("ROTAS ↗",11,ACCENT,true);directions.setGravity(Gravity.CENTER);locationCard.addView(directions);
  locationCard.setOnClickListener(v->openWorkshopMap());locationCard.setOnTouchListener((v,e)->tileTouch(v,e));
  LinearLayout.LayoutParams locationLp=new LinearLayout.LayoutParams(-1,-2);locationLp.setMargins(0,dp(10),0,dp(12));footer.addView(locationCard,locationLp);
  contentBox.addView(footer);
  LinearLayout homeNav=new LinearLayout(this);homeNav.setOrientation(LinearLayout.HORIZONTAL);homeNav.setPadding(dp(6),dp(7),dp(6),dp(7));android.graphics.drawable.GradientDrawable navBg=gradient(new int[]{0xff1e2023,0xff0e0f11},14);navBg.setStroke(dp(1),0xff414b57);homeNav.setBackground(navBg);
  String[] navLabels={"Início","Serviços","Orçamento","Contato"};String[] navSymbols={"⌂","⚒","☑","✆"};
  Runnable[] navActions={this::showSettings,this::openServicesMenu,this::openQuote,this::openContactMenu};
  for(int i=0;i<4;i++){final int n=i;LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER);TextView ni=text(navSymbols[i],21,i==0?ACCENT:WHITE,true);ni.setGravity(Gravity.CENTER);cell.addView(ni);TextView nl=text(navLabels[i],11,i==0?ACCENT:MUTED,i==0);nl.setGravity(Gravity.CENTER);cell.addView(nl);homeNav.addView(cell,new LinearLayout.LayoutParams(0,dp(60),1));cell.setOnClickListener(v->navActions[n].run());}
  LinearLayout.LayoutParams navLp=new LinearLayout.LayoutParams(-1,dp(86));navLp.setMargins(dp(12),dp(3),dp(12),dp(6));root.addView(homeNav,navLp);
  setContentView(root);
 }
 void showForm(){
  chosen.clear();selectedComponents.clear();stage=0;
  page("Sua moto merece cuidado de verdade.","Solicite uma avaliação com a equipe Sam Motto's em poucos passos.");
  LinearLayout outer=contentBox;
  LinearLayout progress=vertical();progress.setPadding(dp(4),dp(10),dp(4),dp(18));progressLabel=text("ETAPA 1 DE 4",12,0xfff06776,true);progressLabel.setGravity(Gravity.LEFT);progress.addView(progressLabel);
  LinearLayout dots=new LinearLayout(this);for(int i=0;i<4;i++){View dot=new View(this);dot.setTag(i);LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(0,dp(5),1);d.rightMargin=dp(7);dots.addView(dot,d);}progress.addView(dots);outer.addView(progress);quoteProgress=progress;
  stageHost=vertical();outer.addView(stageHost,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout stages=stageHost;
  contentBox=stages;
  section("01  •  IDENTIFIQUE SUA MOTO","Escolha a fabricante, modelo e ano.");
  LinearLayout vehicle=contentBox;
  brand=spinner(brands);model=spinner(new String[]{"Selecione a marca primeiro"});brand.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){updateModels();}});otherModel=edit("Outro modelo, se necessário");year=edit("Ano de fabricação");year.setInputType(2);km=edit("Quilometragem (opcional)");km.setInputType(2);
  LinearLayout garageActions=new LinearLayout(this);garageActions.setOrientation(LinearLayout.HORIZONTAL);contentBox.addView(garageActions);LinearLayout beforeGarage=contentBox;contentBox=vertical();Button saveBike=button("＋  SALVAR MOTO",this::saveGarage);saveBike.setBackground(rounded(0xff2a222b,0xff7a3542,26));garageActions.addView(contentBox,new LinearLayout.LayoutParams(0,-2,1));contentBox=vertical();Button garage=button("⌑  MINHA GARAGEM",this::openGarage);garage.setBackground(rounded(0xff252b35,0xff434b59,26));LinearLayout.LayoutParams garagelp=new LinearLayout.LayoutParams(0,-2,1);garagelp.leftMargin=dp(8);garageActions.addView(contentBox,garagelp);contentBox=beforeGarage;
  endSection(stages);
  section("02  •  O QUE ACONTECEU?","Marque os sintomas para orientar o atendimento.");
  LinearLayout defects=contentBox;issuesBox=vertical();contentBox.addView(issuesBox);
  String[] issueIcons={"⚡","⚙","⛔","◉","⛓","⌁","🔧","✓","◈","＋"};
  for(int i=0;i<issues.length;i++){final int ix=i;
   TextView chip=text(issueIcons[i]+"   "+issues[i]+"    ＋",14,WHITE,true);chip.setGravity(Gravity.CENTER_VERTICAL);chip.setPadding(dp(16),dp(12),dp(12),dp(12));
   chip.setBackground(rounded(0xff1a2029,0xff434956,24));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(9);issuesBox.addView(chip,cp);
   chip.setOnClickListener(v->{if(chosen.contains(ix))chosen.remove(ix);else chosen.add(ix);
    boolean on=chosen.contains(ix);chip.setText(issueIcons[ix]+"   "+issues[ix]+(on?"    ✓":"    ＋"));
    chip.setBackground(rounded(on?0xff50212a:0xff1a2029,on?ACCENT:0xff434956,24));
    chip.animate().scaleX(.98f).scaleY(.98f).setDuration(90).withEndAction(()->chip.animate().scaleX(1).scaleY(1).setDuration(120).start()).start();refreshEstimate();
   });
  }
  contentBox.addView(text("REGIÕES DA MOTOCICLETA",12,0xfff08a97,true));contentBox.addView(text("Escolha uma região para avaliação. Marque as peças ou regiões que precisam de atenção.",12,MUTED,false));
  for(String component:components){
   TextView chip=text("＋   "+component,13,WHITE,false);chip.setPadding(dp(14),dp(10),dp(14),dp(10));chip.setBackground(rounded(0xff171c24,0xff3c4350,22));
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(7);contentBox.addView(chip,cp);
   chip.setOnClickListener(v->{boolean on;if(selectedComponents.contains(component)){selectedComponents.remove(component);on=false;}else{selectedComponents.add(component);on=true;}
    chip.setText((on?"✓   ":"＋   ")+component);chip.setBackground(rounded(on?0xff50212a:0xff171c24,on?ACCENT:0xff3c4350,22));});
  }
  description=edit("Conte mais detalhes do problema");description.setSingleLine(false);description.setMinLines(3);description.setGravity(Gravity.TOP);endSection(stages);
  section("03  •  COMO FALAMOS COM VOCÊ?","Seus dados para confirmar o orçamento.");
  LinearLayout contacts=contentBox;customer=edit("Seu nome");phone=edit("WhatsApp com DDD");phone.setInputType(3);neighborhood=edit("Bairro (opcional)");period=spinner(new String[]{"Qualquer horário","Manhã","Tarde","Fim do dia"});Button dateButton=button("▦  SOLICITAR DATA DE AGENDAMENTO",()->{java.util.Calendar c=java.util.Calendar.getInstance();new DatePickerDialog(this,(view,y,m,d)->{requestedDate=String.format(java.util.Locale.forLanguageTag("pt-BR"),"%02d/%02d/%04d",d,m+1,y);toast("Data solicitada: "+requestedDate+" — sujeita à confirmação");},c.get(java.util.Calendar.YEAR),c.get(java.util.Calendar.MONTH),c.get(java.util.Calendar.DAY_OF_MONTH)).show();});dateButton.setBackground(rounded(0xff252b35,0xff434b59,14));contentBox.addView(text("A data é uma preferência, não uma reserva confirmada.",12,MUTED,false));endSection(stages);
  section("04  •  REVISE SUA SOLICITAÇÃO","A oficina confirma o valor final após avaliar a moto.");
  LinearLayout review=contentBox;estimate=text("Estimativa: sob avaliação",21,ORANGE,true);contentBox.addView(estimate);TextView summary=text("",14,WHITE,false);summary.setTag("quoteSummary");contentBox.addView(summary);
  contentBox.addView(text("Peças não incluídas. Não conduza a moto se houver falha grave nos freios ou vazamento de combustível.",12,MUTED,false));endSection(stages);
  LinearLayout controls=vertical();outer.addView(controls);quoteControls=controls;contentBox=controls;
  nextStep=button("CONTINUAR  →",this::nextStage);
  Button back=button("←  VOLTAR",()->{if(stage>0){stage--;renderStage();}else closeQuote();});
  back.setTag("back");back.setBackground(rounded(0xff252831,0xff414650,16));
  contentBox=outer;TextView securityNote=text("ATENDIMENTO AO CLIENTE  •  Valores e agendamentos sujeitos à confirmação.",11,MUTED,false);securityNote.setGravity(Gravity.CENTER);outer.addView(securityNote);quoteFooter=securityNote;
  bottomNav=new LinearLayout(this);bottomNav.setPadding(dp(8),dp(7),dp(8),dp(7));bottomNav.setBackground(rounded(0xff1a2630,0xff3a4d5c,18));LinearLayout.LayoutParams navLp=new LinearLayout.LayoutParams(-1,dp(64));navLp.setMargins(dp(12),0,dp(12),dp(9));root.addView(bottomNav,navLp);
  vehicle.setTag("vehicle");defects.setTag("defects");contacts.setTag("contacts");review.setTag("review");renderStage();closeQuote();
 }
 void openRevisionChecklist(){
  final String[] revisionItems={"Óleo do motor e filtro","Freios dianteiro e traseiro","Corrente, coroa e pinhão","Pneus e calibragem","Suspensão e amortecedores","Bateria e sistema elétrico","Velas e ignição","Injeção / alimentação","Embreagem e câmbio","Vazamentos e vedação","Luzes e sinalização","Revisão geral da motocicleta"};
  final String[] mappedComponents={"Motor e cabeçote","Freio dianteiro","Corrente, coroa e pinhão","Rodas e pneus","Suspensão dianteira","Bateria","Sistema elétrico","Injeção eletrônica","Embreagem","Motor e cabeçote","Sistema elétrico",null};
  final boolean[] checks=new boolean[revisionItems.length];
  // Pré-seleção sugerida para uma inspeção de segurança e circulação; o cliente pode desmarcar qualquer item.
  final boolean[] essential={true,true,true,true,true,true,true,false,false,true,true,false};
  for(int i=0;i<checks.length;i++)checks[i]=essential[i]||(mappedComponents[i]!=null&&selectedComponents.contains(mappedComponents[i]));
  checks[11]=chosen.contains(7);
  LinearLayout panel=vertical();panel.setPadding(dp(18),dp(14),dp(18),dp(8));
  panel.addView(text("ESCOLHA OS ITENS QUE PRECISAM DE REVISÃO",13,WHITE,true));
  panel.addView(text("Os itens básicos de segurança já vêm marcados. Desmarque os que não deseja solicitar. A avaliação da oficina confirmará o que é necessário.",12,MUTED,false));
  ScrollView scroll=new ScrollView(this);LinearLayout items=vertical();scroll.addView(items);
  for(int i=0;i<revisionItems.length;i++){
   final int index=i;CheckBox option=new CheckBox(this);option.setText(revisionItems[i]);option.setTextColor(WHITE);option.setTextSize(14);option.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));option.setPadding(dp(8),dp(7),dp(8),dp(7));option.setChecked(checks[i]);option.setOnCheckedChangeListener((b,on)->checks[index]=on);
   LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-1,-2);op.bottomMargin=dp(5);items.addView(option,op);
  }
  panel.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(420),getResources().getDisplayMetrics().heightPixels/2)));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("REVISÃO COMPLETA").setView(panel).setPositiveButton("CONTINUAR",(d,w)->{
   boolean any=false;for(boolean checked:checks)if(checked)any=true;
   if(!any){toast("Selecione pelo menos um item para revisão");return;}
   for(int i=0;i<checks.length;i++){if(mappedComponents[i]!=null){if(checks[i])selectedComponents.add(mappedComponents[i]);else selectedComponents.remove(mappedComponents[i]);}}
   if(checks[11])chosen.add(7);else chosen.remove(7);
   if(issuesBox!=null){for(int i=0;i<issuesBox.getChildCount();i++){View child=issuesBox.getChildAt(i);if(child instanceof TextView){TextView chip=(TextView)child;String t=chip.getText().toString();if(t.contains("Revisão geral")){boolean on=chosen.contains(7);chip.setText("🔧   Revisão geral"+(on?"    ✓":"    ＋"));chip.setBackground(rounded(on?0xff50212a:0xff1a2029,on?ACCENT:0xff434956,24));}}}}
   openQuote();toast("Itens de revisão selecionados. Confirme os dados da moto.");
  }).setNegativeButton("CANCELAR",null).create();
  dialog.setOnShowListener(d->{if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawable(rounded(0xff151619,0xff9c2734,18));dialog.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels-dp(28),-2);}});
  dialog.show();
 }
 void openServicesMenu(){
  final String[] names={"Revisão completa","Motor e cabeçote","Troca de óleo e filtro","Freios","Sistema elétrico","Suspensão","Transmissão e relação","Outros serviços"};
  final String[] details={"Checklist de segurança pré-selecionado","Diagnóstico e manutenção","Lubrificação e substituição de filtro","Pastilhas, lonas e fluido","Bateria, fiação e iluminação","Amortecedores e direção","Câmbio, embreagem e relação","Avaliação personalizada"};
  LinearLayout panel=vertical();panel.setPadding(dp(14),dp(8),dp(14),dp(8));
  ScrollView scroll=new ScrollView(this);LinearLayout list=vertical();scroll.addView(list);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("SERVIÇOS").setView(panel).setNegativeButton("FECHAR",null).create();
  for(int i=0;i<names.length;i++){final int index=i;LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(dp(15),dp(9),dp(12),dp(9));line.setBackground(rounded(0xff202124,0xff494b50,14));LinearLayout copy=vertical();copy.addView(text(names[i],15,WHITE,true));copy.addView(text(details[i],12,MUTED,false));line.addView(copy,new LinearLayout.LayoutParams(0,-2,1));line.addView(text("›",25,ACCENT,true));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);list.addView(line,lp);line.setOnClickListener(v->{dialog.dismiss();if(index==0)openRevisionChecklist();else{String[] match={"","Barulho no motor","Troca de óleo","Freio com problema","Problema elétrico","Outro problema","Relação / corrente","Outro problema"};int[] issueIndex={7,6,3,2,5,9,4,9};chosen.add(issueIndex[index]);if(index==1)selectedComponents.add("Motor e cabeçote");if(index==3){selectedComponents.add("Freio dianteiro");selectedComponents.add("Freio traseiro");}if(index==4)selectedComponents.add("Sistema elétrico");if(index==5)selectedComponents.add("Suspensão dianteira");if(index==6)selectedComponents.add("Corrente, coroa e pinhão");if(issuesBox!=null){for(int j=0;j<issuesBox.getChildCount();j++){View issueView=issuesBox.getChildAt(j);if(issueView instanceof TextView&&((TextView)issueView).getText().toString().contains(issues[issueIndex[index]])){issueView.setBackground(rounded(0xff50212a,ACCENT,24));}}}openQuote();toast("Serviço adicionado: "+names[index]);}});}
  panel.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(540),getResources().getDisplayMetrics().heightPixels*2/3)));dialog.show();styleRescueDialog(dialog);
 }
 void openPartsMenu(){
  final String[] parts={"Óleo do motor 10W30","Filtro de óleo","Pastilhas de freio","Kit relação (corrente, coroa e pinhão)","Bateria 12V","Vela de ignição","Filtro de ar","Cabo de embreagem","Lâmpadas e sinalização","Pneus"};
  final String[] groups={"Motor","Motor","Freio","Transmissão","Elétrica","Motor","Motor","Transmissão","Elétrica","Suspensão"};
  LinearLayout shell=vertical();shell.setPadding(dp(12),dp(8),dp(12),dp(10));shell.addView(text("PEÇAS • SAM MOTTO'S",23,WHITE,true));
  TextView hint=text("Consulte disponibilidade e preço para sua moto. Nenhum preço é exibido sem confirmação da oficina.",12,MUTED,false);shell.addView(hint);
  EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Buscar peças...");search.setTextColor(WHITE);search.setHintTextColor(MUTED);search.setPadding(dp(14),dp(9),dp(14),dp(9));search.setBackground(premiumField());shell.addView(search);
  LinearLayout filters=new LinearLayout(this);filters.setOrientation(LinearLayout.HORIZONTAL);shell.addView(filters);
  ScrollView scroll=new ScrollView(this);LinearLayout rows=vertical();scroll.addView(rows);shell.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(dp(510),getResources().getDisplayMetrics().heightPixels*3/5)));
  AlertDialog dlg=new AlertDialog.Builder(this).setView(shell).setNegativeButton("FECHAR",null).create();
  final String[] active={"Todas"};
  final Runnable draw=()->{
   rows.removeAllViews();String term=search.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
   for(int i=0;i<parts.length;i++){if(!active[0].equals("Todas")&&!groups[i].equals(active[0]))continue;if(!parts[i].toLowerCase(java.util.Locale.ROOT).contains(term))continue;final String part=parts[i];
    LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(12),dp(8),dp(12),dp(8));card.setBackground(rounded(0xff1c1d20,0xff4e5056,12));
    LinearLayout info=vertical();info.addView(text(part,14,WHITE,true));info.addView(text("Consultar valor • "+groups[i],11,MUTED,false));card.addView(info,new LinearLayout.LayoutParams(0,-2,1));card.addView(text("❯",20,ACCENT,true));
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(7);rows.addView(card,lp);card.setOnClickListener(v->{dlg.dismiss();try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP+"?text="+Uri.encode("Olá, gostaria de consultar disponibilidade e preço de "+part+" para minha moto."))));}catch(Exception e){toast("Não foi possível abrir o WhatsApp.");}});
   }
   if(rows.getChildCount()==0)rows.addView(text("Nenhuma peça encontrada. Consulte a oficina para outros itens.",13,MUTED,false));
  };
  String[] categories={"Todas","Motor","Freio","Elétrica","Transmissão","Suspensão"};
  HorizontalScrollView filterScroll=new HorizontalScrollView(this);filterScroll.setHorizontalScrollBarEnabled(false);filters.addView(filterScroll);LinearLayout chips=new LinearLayout(this);filterScroll.addView(chips);
  for(String category:categories){TextView chip=text(category,12,WHITE,true);chip.setPadding(dp(11),dp(8),dp(11),dp(8));chip.setBackground(rounded(0xff242528,0xff515258,14));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.setMargins(0,dp(9),dp(7),dp(9));chips.addView(chip,cp);chip.setOnClickListener(v->{active[0]=category;draw.run();});}
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence x,int st,int count,int after){}public void onTextChanged(CharSequence x,int st,int before,int count){draw.run();}public void afterTextChanged(android.text.Editable x){}});
  draw.run();dlg.show();styleRescueDialog(dlg);
 }
 void styledMenu(String title,String subtitle,String[] labels,String[] details,Runnable[] actions){
  LinearLayout wrap=vertical();wrap.setPadding(dp(12),dp(8),dp(12),dp(12));
  TextView h=text(title,23,WHITE,true);h.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC));h.setGravity(Gravity.CENTER);wrap.addView(h);
  View rule=new View(this);rule.setBackground(gradient(new int[]{0xff09090a,0xfffa1b31,0xff09090a},0));LinearLayout.LayoutParams ruleLp=new LinearLayout.LayoutParams(-1,dp(2));ruleLp.setMargins(dp(42),dp(3),dp(42),dp(14));wrap.addView(rule,ruleLp);
  if(subtitle!=null&&!subtitle.isEmpty()){TextView sub=text(subtitle,12,MUTED,false);sub.setGravity(Gravity.CENTER);wrap.addView(sub);}
  ScrollView sc=new ScrollView(this);LinearLayout list=vertical();sc.addView(list);
  AlertDialog dlg=new AlertDialog.Builder(this).setView(wrap).setNegativeButton("FECHAR",null).create();
  for(int i=0;i<labels.length;i++){final int idx=i;LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(13),dp(9),dp(12),dp(9));card.setBackground(rounded(0xff17181b,0xff626367,13));LinearLayout copy=vertical();copy.addView(text(labels[i],15,WHITE,true));if(details!=null&&i<details.length)copy.addView(text(details[i],11,MUTED,false));card.addView(copy,new LinearLayout.LayoutParams(0,-2,1));card.addView(text("❯",19,ACCENT,true));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(7);list.addView(card,cp);card.setOnClickListener(v->{dlg.dismiss();if(actions!=null&&idx<actions.length&&actions[idx]!=null)actions[idx].run();});}
  wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(550),getResources().getDisplayMetrics().heightPixels*2/3)));dlg.show();styleRescueDialog(dlg);
 }
 void showNotifications(){
  styledMenu("Notificações","Avisos e lembretes da sua oficina",new String[]{"Revisões programadas","Solicitações de orçamento","Atendimento e resgate"},new String[]{"Consulte revisões da sua moto","Envie ou acompanhe diretamente com a oficina","Solicite atendimento pelo WhatsApp"},new Runnable[]{this::openGarage,this::openQuote,this::requestRescue});
 }
 void showSettings(){
  LinearLayout panel=vertical();panel.setPadding(dp(18),dp(12),dp(18),dp(10));
  TextView title=text("⚙  Configurações",23,WHITE,true);title.setGravity(Gravity.CENTER);panel.addView(title);
  TextView subtitle=text("Preferências salvas neste aparelho",12,MUTED,false);subtitle.setGravity(Gravity.CENTER);panel.addView(subtitle);
  Switch notify=new Switch(this);notify.setText("Lembretes de revisão");notify.setTextColor(WHITE);notify.setTextSize(15);notify.setPadding(dp(7),dp(15),dp(7),dp(15));notify.setChecked(prefs.getBoolean("revision_reminders",true));notify.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("revision_reminders",checked).apply());panel.addView(notify);
  TextView explain=text("A opção registra sua preferência. Alertas automáticos ainda não estão disponíveis nesta versão.",12,MUTED,false);panel.addView(explain);
  Switch compact=new Switch(this);compact.setText("Animações reduzidas");compact.setTextColor(WHITE);compact.setPadding(dp(7),dp(15),dp(7),dp(15));compact.setChecked(prefs.getBoolean("reduce_motion",false));compact.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("reduce_motion",checked).apply());panel.addView(compact);
  TextView about=text("Sobre o App  ❯",16,WHITE,true);about.setBackground(rounded(0xff1e2023,0xff505158,13));about.setPadding(dp(15),dp(15),dp(15),dp(15));panel.addView(about);about.setOnClickListener(v->showAbout());
  AlertDialog dlg=new AlertDialog.Builder(this).setView(panel).setNegativeButton("FECHAR",null).create();dlg.show();styleRescueDialog(dlg);
 }
 void showAbout(){
  styledMenu("Sobre o App","SAM MOTTO'S • MECÂNICA DE MOTOS",new String[]{"Oficina em Maringá / PR","Solicitar orçamento","Pedir resgate"},new String[]{"Rua Universo, Jardim Universo","Escolha sua moto e o serviço","Atendimento na região"},new Runnable[]{this::openWorkshopMap,this::openQuote,this::requestRescue});
 }
 void showLocationPage(){
  styledMenu("Localização","Rua Universo • Jardim Universo • Maringá / PR",new String[]{"Abrir localização no Google Maps","Falar com a oficina"},new String[]{"Traçar rota até a oficina","Confirmar endereço e horário de atendimento"},new Runnable[]{this::openWorkshopMap,this::openContactMenu});
 }
 void openContactMenu(){
  String[] labels={"WhatsApp da oficina","Ligar para a oficina","Localização no mapa","Instagram oficial"};
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("CONTATO • SAM MOTTO'S").setItems(labels,(d,which)->{
   if(which==0){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP)));}catch(Exception e){toast("Não foi possível abrir o WhatsApp.");}}
   else if(which==1){try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:+"+SHOP_WHATSAPP)));}catch(Exception e){toast("Não foi possível abrir o discador.");}}
   else if(which==2)openWorkshopMap();else openInstagram();
  }).setNegativeButton("FECHAR",null).create();dialog.show();styleRescueDialog(dialog);
 }
 void openQuote(){
  quoteOpen=true;quoteProgress.setVisibility(View.VISIBLE);stageHost.setVisibility(View.VISIBLE);quoteControls.setVisibility(View.VISIBLE);quoteFooter.setVisibility(View.VISIBLE);bottomNav.setVisibility(View.VISIBLE);
  renderStage();ScrollView sc=(ScrollView)root.getChildAt(0);sc.post(()->sc.smoothScrollTo(0,Math.max(0,quoteProgress.getTop()-dp(24))));
 }
 void closeQuote(){
  quoteOpen=false;quoteProgress.setVisibility(View.GONE);stageHost.setVisibility(View.GONE);quoteControls.setVisibility(View.GONE);quoteFooter.setVisibility(View.GONE);bottomNav.setVisibility(View.GONE);
  ScrollView sc=(ScrollView)root.getChildAt(0);sc.post(()->sc.smoothScrollTo(0,0));
 }
 void renderStage(){
  if(stageHost==null)return;
  for(int i=0;i<stageHost.getChildCount();i++)stageHost.getChildAt(i).setVisibility(i==stage?View.VISIBLE:View.GONE);
  progressLabel.setText("ETAPA "+(stage+1)+" DE 4  •  "+new String[]{"SUA MOTO","O PROBLEMA","SEU CONTATO","CONFIRMAÇÃO"}[stage]);
  LinearLayout dots=(LinearLayout)((LinearLayout)progressLabel.getParent()).getChildAt(1);
  for(int i=0;i<dots.getChildCount();i++)dots.getChildAt(i).setBackground(rounded(i<=stage?ORANGE:0xff343943,0,4));
  if(bottomNav!=null){bottomNav.removeAllViews();String[] tabs={"MOTO","SERVIÇOS","CONTATO","REVISAR"};String[] symbols={"◈","⚒","♙","✓"};for(int i=0;i<4;i++){final int tab=i;LinearLayout cell=vertical();cell.setGravity(Gravity.CENTER);TextView symbol=text(symbols[i],21,i==stage?ORANGE:MUTED,true);symbol.setGravity(Gravity.CENTER);TextView label=text(tabs[i],9,i==stage?WHITE:MUTED,true);label.setGravity(Gravity.CENTER);cell.addView(symbol);cell.addView(label);if(i==stage)cell.setBackground(rounded(0xff493126,0,12));cell.setOnClickListener(v->{if(tab<=stage){stage=tab;renderStage();}else toast("Continue as etapas para avançar");});bottomNav.addView(cell,new LinearLayout.LayoutParams(0,-1,1));}}
  if(stage==3){View sv=stageHost.findViewWithTag("quoteSummary");if(sv instanceof TextView){
   StringBuilder details=new StringBuilder("🏍  MOTO\n").append(brand.getSelectedItem()).append(" / ").append(currentModel()).append(" • ").append(value(year));
   details.append("\n\n🔧  PROBLEMAS\n");for(int i:chosen)details.append("• ").append(issues[i]).append("\n");
   if(!selectedComponents.isEmpty())details.append("\nCOMPONENTES\n").append(android.text.TextUtils.join(", ",selectedComponents)).append("\n");
   if(!value(description).isEmpty())details.append("\nOBSERVAÇÕES\n").append(value(description)).append("\n");
   details.append("\n👤  CONTATO\n").append(value(customer)).append(" • ").append(value(phone));
   details.append("\n\n📅  PREFERÊNCIA\n").append(period.getSelectedItem()).append(requestedDate.isEmpty()?"":" • "+requestedDate);
   ((TextView)sv).setText(details.toString());sv.setPadding(dp(18),dp(16),dp(18),dp(16));sv.setBackground(rounded(0xff1b2933,0xff3c5060,17));
  }}
  nextStep.setText(stage==3?"ENVIAR PELO WHATSAPP  ↗":"PRÓXIMA ETAPA  →");
  View back=((LinearLayout)nextStep.getParent()).getChildAt(1);back.setVisibility(stage==0?View.GONE:View.VISIBLE);
  if(quoteOpen){ScrollView scroll=(ScrollView)root.getChildAt(0);scroll.post(()->scroll.smoothScrollTo(0,Math.max(0,quoteProgress.getTop()-dp(20))));}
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
  String locationText=location==null?"📍 *Localização:* Não foi possível obter o GPS. Vou informar meu endereço ou ponto de referência abaixo.":"📍 *Minha localização:* https://www.google.com/maps?q="+location.getLatitude()+","+location.getLongitude();
  String message="🆘 *PEDIDO DE RESGATE — SAM MOTTO'S*\n\nMinha moto precisa de resgate.\n"+locationText+"\n\n*Situação da moto:* "+(rescueProblem.isEmpty()?"A informar":rescueProblem)+"\n*Ponto de referência:* "+(rescueReference.isEmpty()?"A informar":rescueReference)+"\n\nPor favor, confirme a disponibilidade do resgate.";
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP+"?text="+Uri.encode(message))));}
  catch(Exception e){toast("Não foi possível abrir o WhatsApp.");}
 }
 void requestRescue(){
  new AlertDialog.Builder(this).setTitle("Solicitar resgate de moto")
   .setMessage("O aplicativo pode obter sua localização para incluir um link do Google Maps na mensagem do WhatsApp. A mensagem só será enviada quando você confirmar no WhatsApp.")
   .setPositiveButton("Compartilhar localização",(d,w)->rescueGpsDialog())
   .setNeutralButton("Informar endereço",(d,w)->rescueAddressDialog())
   .setNegativeButton("Cancelar",null).show();
 }
 void styleRescueDialog(AlertDialog dialog){
  if(dialog.getWindow()==null)return;
  dialog.getWindow().setBackgroundDrawable(rounded(0xff151619,0xff9c2734,18));
  dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  int width=getResources().getDisplayMetrics().widthPixels-dp(32);
  dialog.getWindow().setLayout(width,WindowManager.LayoutParams.WRAP_CONTENT);
  int[] ids={android.R.id.button1,android.R.id.button2,android.R.id.button3};
  for(int id:ids){View v=dialog.findViewById(id);if(v instanceof Button){Button button=(Button)v;button.setTextColor(id==android.R.id.button1?0xffff737b:0xffc8cbd3);button.setAllCaps(false);button.setTextSize(13);}}
 }
 EditText rescueInput(String hint){
  EditText input=new EditText(this);input.setHint(hint);input.setTextColor(WHITE);input.setHintTextColor(0xff9ea6b4);
  input.setTextSize(14);input.setSingleLine(true);input.setPadding(dp(14),dp(13),dp(14),dp(13));
  input.setBackground(rounded(0xff242a34,0xff4b5362,18));input.setSelectAllOnFocus(false);
  return input;
 }
 void rescueGpsDialog(){
  LinearLayout fields=vertical();fields.setPadding(dp(20),dp(12),dp(20),dp(12));fields.setFocusableInTouchMode(true);
  TextView label=text("O QUE ACONTECEU?",11,ACCENT,true);fields.addView(label);
  EditText issue=rescueInput("Ex.: moto não liga, pneu furado");fields.addView(issue,new LinearLayout.LayoutParams(-1,dp(54)));
  space(fields,14);
  fields.addView(text("PONTO DE REFERÊNCIA",11,ACCENT,true));
  EditText reference=rescueInput("Ex.: próximo ao posto");fields.addView(reference,new LinearLayout.LayoutParams(-1,dp(54)));
  space(fields,9);
  fields.addView(text("Sua localização será incluída no WhatsApp somente após sua autorização.",12,MUTED,false));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("🆘  Solicitar resgate")
   .setView(fields).setNegativeButton("Cancelar",null).setPositiveButton("Continuar com GPS",(d,w)->{
    rescueProblem=issue.getText().toString().trim();rescueReference=reference.getText().toString().trim();locateRescue();
   }).create();
  dialog.getWindow();dialog.show();styleRescueDialog(dialog);fields.requestFocus();
 }
 void rescueAddressDialog(){
  LinearLayout fields=vertical();fields.setPadding(dp(20),dp(12),dp(20),dp(12));fields.setFocusableInTouchMode(true);
  fields.addView(text("ONDE ESTÁ SUA MOTO?",11,ACCENT,true));
  EditText address=rescueInput("Rua, bairro ou ponto de referência");fields.addView(address,new LinearLayout.LayoutParams(-1,dp(54)));
  space(fields,dp(14));fields.addView(text("QUAL O PROBLEMA?",11,ACCENT,true));
  EditText issue=rescueInput("Ex.: moto parou de funcionar");fields.addView(issue,new LinearLayout.LayoutParams(-1,dp(54)));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("📍  Informar endereço").setView(fields).setNegativeButton("Cancelar",null)
   .setPositiveButton("Abrir WhatsApp",(d,w)->{
    String addr=address.getText().toString().trim(),problem=issue.getText().toString().trim();
    String msg="🆘 *RESGATE — SAM MOTTO'S*\\n\\n📍 *Endereço:* "+(addr.isEmpty()?"Vou informar pelo WhatsApp":addr)+"\\n🔧 *Problema:* "+(problem.isEmpty()?"A informar":problem)+"\\n\\nPor favor, confirme a disponibilidade do resgate.";
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+SHOP_WHATSAPP+"?text="+Uri.encode(msg))));}
    catch(Exception e){toast("Não foi possível abrir o WhatsApp.");}
   }).create();
  dialog.show();styleRescueDialog(dialog);fields.requestFocus();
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
 void useSavedBike(String label){
  String[] parts=label.split(" • ",3);if(parts.length<3)return;
  for(int i=0;i<brands.length;i++)if(brands[i].equals(parts[0])){brand.setSelection(i);break;}
  model.post(()->{boolean found=false;String[] current=catalog.get(parts[0]);
   if(current!=null)for(int i=0;i<current.length;i++)if(current[i].equals(parts[1])){model.setSelection(i);found=true;break;}
   if(!found){if(current!=null&&current.length>0)model.setSelection(current.length-1);otherModel.setText(parts[1]);}
   else otherModel.setText("");
   year.setText(parts[2]);toast("Moto selecionada");
  });
 }
 void removeSavedBike(String label){
  new AlertDialog.Builder(this).setTitle("Excluir moto?").setMessage(label)
   .setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(d,w)->{
    try{org.json.JSONArray old=new org.json.JSONArray(prefs.getString("garage","[]")),next=new org.json.JSONArray();
     for(int i=0;i<old.length();i++)if(!label.equals(old.optString(i)))next.put(old.optString(i));
     prefs.edit().putString("garage",next.toString()).apply();toast("Moto excluída");openGarage();
    }catch(Exception e){toast("Não foi possível excluir a moto");}
   }).show();
 }
 void clearGarage(){
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Limpar toda a garagem?")
   .setMessage("Todas as motos salvas serão excluídas deste celular.")
   .setNegativeButton("Cancelar",null).setPositiveButton("Apagar tudo",(d,w)->{
    prefs.edit().remove("garage").apply();toast("Garagem apagada");
   }).create();dialog.show();styleRescueDialog(dialog);
 }
 void openGarage(){
  try{
   org.json.JSONArray arr=new org.json.JSONArray(prefs.getString("garage","[]"));
   if(arr.length()==0){toast("Sua garagem está vazia");return;}
   LinearLayout panel=vertical();panel.setPadding(dp(18),dp(12),dp(18),dp(8));panel.setFocusableInTouchMode(true);
   TextView caption=text("SUAS MOTOS SALVAS",11,ACCENT,true);caption.setLetterSpacing(.12f);panel.addView(caption);
   ScrollView sc=new ScrollView(this);sc.setVerticalScrollBarEnabled(false);LinearLayout cards=vertical();sc.addView(cards);
   int count=arr.length();for(int i=0;i<count;i++){
    final String label=arr.optString(i);
    LinearLayout card=vertical();card.setPadding(dp(16),dp(13),dp(16),dp(12));card.setBackground(rounded(0xff202124,0xff4d4e54,15));
    TextView name=text("🏍  "+label,15,WHITE,true);card.addView(name);
    LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
    TextView use=text("USAR MOTO  ↗",12,ACCENT,true);use.setPadding(dp(9),dp(10),dp(15),dp(8));
    TextView delete=text("EXCLUIR",12,MUTED,true);delete.setPadding(dp(9),dp(10),dp(5),dp(8));
    actions.addView(use);actions.addView(delete);card.addView(actions);
    LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(10);cards.addView(card,cp);
    use.setOnClickListener(v->{useSavedBike(label);if(garageDialog!=null)garageDialog.dismiss();});
    delete.setOnClickListener(v->{if(garageDialog!=null)garageDialog.dismiss();removeSavedBike(label);});
   }
   panel.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(350),count*dp(118))));
   AlertDialog dialog=new AlertDialog.Builder(this).setTitle("🏍  Minha garagem").setView(panel)
    .setNeutralButton("Limpar garagem",(d,w)->clearGarage()).setNegativeButton("Fechar",null).create();
   garageDialog=dialog;dialog.show();styleRescueDialog(dialog);panel.requestFocus();
  }catch(Exception e){toast("Não foi possível abrir a garagem");}
 }
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 @Override public void onBackPressed(){new AlertDialog.Builder(this).setMessage("Voltar ao orçamento?").setPositiveButton("Sim",(d,w)->showForm()).setNegativeButton("Não",null).show();}
}